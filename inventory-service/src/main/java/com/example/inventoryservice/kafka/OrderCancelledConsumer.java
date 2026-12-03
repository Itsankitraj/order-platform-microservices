package com.example.inventoryservice.kafka;

import com.example.common.event.OrderCancelledEvent;
import com.example.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCancelledConsumer {

    private final InventoryService inventoryService;

    @KafkaListener(topics = "order-cancelled-topic", groupId = "inventory-group")
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info("Received OrderCancelledEvent for order: {}", event.getOrderNumber());
        if (event.getItems() != null) {
            event.getItems().forEach(item ->
                    inventoryService.addStock(item.getSkuCode(), item.getQuantity())
            );
        }
    }
}
