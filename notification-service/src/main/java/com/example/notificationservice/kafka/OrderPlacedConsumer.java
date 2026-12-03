package com.example.notificationservice.kafka;

import com.example.common.event.OrderPlacedEvent;
import com.example.notificationservice.entity.Notification;
import com.example.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderPlacedConsumer {

    private final NotificationRepository notificationRepository;

    @KafkaListener(topics = "order-placed-topic", groupId = "notification-group")
    public void handleOrderPlaced(OrderPlacedEvent event) {
        log.info("Received OrderPlacedEvent for order: {}", event.getOrderNumber());

        Notification notification = Notification.builder()
                .orderNumber(event.getOrderNumber())
                .recipientEmail(event.getCustomerEmail())
                .message("Order " + event.getOrderNumber() + " placed successfully for total $" + event.getTotalAmount())
                .sentAt(Instant.now())
                .build();

        notificationRepository.save(notification);
        log.info("Notification saved for order: {}", event.getOrderNumber());
    }
}
