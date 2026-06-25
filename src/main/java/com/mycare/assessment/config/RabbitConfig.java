package com.mycare.assessment.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    DirectExchange appointmentExchange(@Value("${mycare.rabbit.exchange}") String exchange) {
        return new DirectExchange(exchange, true, false);
    }

    @Bean
    Queue appointmentCreatedQueue(@Value("${mycare.rabbit.created-queue}") String queue) {
        return new Queue(queue, true);
    }

    @Bean
    Binding appointmentCreatedBinding(
            Queue appointmentCreatedQueue,
            DirectExchange appointmentExchange,
            @Value("${mycare.rabbit.created-routing-key}") String routingKey) {
        return BindingBuilder.bind(appointmentCreatedQueue).to(appointmentExchange).with(routingKey);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
