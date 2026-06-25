package com.mycare.assessment.service;

import com.mycare.assessment.event.AppointmentCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AppointmentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(AppointmentEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String createdRoutingKey;

    public AppointmentEventPublisher(RabbitTemplate rabbitTemplate,
                                     @Value("${mycare.rabbit.exchange}") String exchange,
                                     @Value("${mycare.rabbit.created-routing-key}") String createdRoutingKey) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.createdRoutingKey = createdRoutingKey;
    }

    public void publishCreated(AppointmentCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(exchange, createdRoutingKey, event);
        } catch (RuntimeException ex) {
            log.warn("Appointment created but event publish failed for appointment {}", event.appointmentId(), ex);
        }
    }
}
