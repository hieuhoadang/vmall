package org.vti.dtn2504.notificationservice.config;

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

    @Value("${queue.notification.order-placed-queue}")
    private String orderPlacedQueue;

    @Value("${queue.notification.order-placed-routing-key}")
    private String orderPlacedRoutingKey;

    @Value("${queue.notification.order-confirmed-queue}")
    private String orderConfirmedQueue;

    @Value("${queue.notification.order-confirmed-routing-key}")
    private String orderConfirmedRoutingKey;

    @Value("${queue.notification.delivery-queue}")
    private String deliveryQueue;

    @Value("${queue.notification.delivery-routing-key}")
    private String deliveryRoutingKey;

    // Exchange
    @Bean
    public TopicExchange orderEventsExchange() {
        return new TopicExchange(exchange);
    }

    // Queue: ORDER_PLACED
    @Bean
    public Queue orderPlacedQueue() {
        return new Queue(orderPlacedQueue, true);
    }

    @Bean
    public Binding orderPlacedBinding() {
        return BindingBuilder
                .bind(orderPlacedQueue())
                .to(orderEventsExchange())
                .with(orderPlacedRoutingKey);
    }

    // Queue: ORDER_CONFIRMED
    @Bean
    public Queue orderConfirmedQueue() {
        return new Queue(orderConfirmedQueue, true);
    }

    @Bean
    public Binding orderConfirmedBinding() {
        return BindingBuilder
                .bind(orderConfirmedQueue())
                .to(orderEventsExchange())
                .with(orderConfirmedRoutingKey);
    }

    // Queue: SHIPMENT_DELIVERED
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
