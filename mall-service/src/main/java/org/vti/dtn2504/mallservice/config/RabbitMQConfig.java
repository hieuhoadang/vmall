package org.vti.dtn2504.mallservice.config;


import org.springframework.amqp.core.*;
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

    @Value("${queue.shipment-created.queue}")
    private String shipmentCreatedQueue;

    @Value("${queue.shipment-created.routing-key}")
    private String shipmentCreatedRoutingKey;

    @Value("${queue.delivery.queue}")
    private String deliveryQueue;

    @Value("${queue.delivery.routing-key}")
    private String deliveryRoutingKey;

    // Exchange
    @Bean
    public TopicExchange orderEventsExchange() {
        return new TopicExchange(exchange);
    }

    // Queue: Nhận SHIPMENT_CREATED
    @Bean
    public Queue shipmentCreatedQueue() {
        return new Queue(shipmentCreatedQueue, true);
    }

    @Bean
    public Binding shipmentCreatedBinding() {
        return BindingBuilder
                .bind(shipmentCreatedQueue())
                .to(orderEventsExchange())
                .with(shipmentCreatedRoutingKey);
    }

    // Queue: Nhận SHIPMENT_DELIVERED
    @Bean
    public Queue deliveryQueue() {
        return new Queue(deliveryQueue, true);
    }

    @Bean
    public Binding deliveryBinding() {
        return BindingBuilder
                .bind(deliveryQueue())
                .to(orderEventsExchange())
                .with(deliveryRoutingKey);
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
