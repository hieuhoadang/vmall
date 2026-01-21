package org.vti.dtn2504.shipmentservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class RabbitMQConfig {

    @Value("${queue.exchange}")
    private String exchange;

    @Value("${queue.shipment.queue}")
    private String shipmentQueue;

    @Value("${queue.shipment.routing-key}")
    private String shipmentRoutingKey;

    // Exchange
    @Bean
    public TopicExchange orderEventsExchange() {
        return new TopicExchange(exchange);
    }

    // Queue: Nhận ORDER_CONFIRMED
    @Bean
    public Queue shipmentQueue() {
        return new Queue(shipmentQueue, true);
    }

    @Bean
    public Binding shipmentBinding() {
        return BindingBuilder
                .bind(shipmentQueue())
                .to(orderEventsExchange())
                .with(shipmentRoutingKey);
    }

    // JSON Converter
    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        return factory;
    }
}
