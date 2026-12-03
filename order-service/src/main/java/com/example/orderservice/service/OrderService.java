package com.example.orderservice.service;

import com.example.common.dto.ApiResponse;
import com.example.common.dto.InventoryCheckResponse;
import com.example.common.dto.OrderItemDto;
import com.example.common.event.OrderCancelledEvent;
import com.example.common.event.OrderPlacedEvent;
import com.example.common.exception.InsufficientStockException;
import com.example.common.exception.ResourceNotFoundException;
import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.dto.PlaceOrderRequest;
import com.example.orderservice.dto.StockReduceRequest;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.entity.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final String ORDER_PLACED_TOPIC = "order-placed-topic";
    private static final String ORDER_CANCELLED_TOPIC = "order-cancelled-topic";

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Transactional
    @CircuitBreaker(name = "inventoryService", fallbackMethod = "placeOrderFallback")
    public Order placeOrder(PlaceOrderRequest request) {
        for (OrderItemDto item : request.getItems()) {
            ApiResponse<InventoryCheckResponse> checkResponse =
                    inventoryClient.checkStock(item.getSkuCode(), item.getQuantity());
            if (checkResponse == null || checkResponse.getData() == null || !checkResponse.getData().isInStock()) {
                throw new InsufficientStockException("Product " + item.getSkuCode() + " is not in stock");
            }
        }

        for (OrderItemDto item : request.getItems()) {
            inventoryClient.reduceStock(new StockReduceRequest(item.getSkuCode(), item.getQuantity()));
        }

        String orderNumber = UUID.randomUUID().toString();
        BigDecimal totalAmount = request.getItems().stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .customerEmail(request.getCustomerEmail())
                .status(OrderStatus.PLACED)
                .totalAmount(totalAmount)
                .createdAt(Instant.now())
                .build();

        List<OrderItem> orderItems = request.getItems().stream()
                .map(dto -> OrderItem.builder()
                        .skuCode(dto.getSkuCode())
                        .quantity(dto.getQuantity())
                        .price(dto.getPrice())
                        .order(order)
                        .build())
                .toList();
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);

        OrderPlacedEvent event = OrderPlacedEvent.builder()
                .orderNumber(savedOrder.getOrderNumber())
                .customerEmail(savedOrder.getCustomerEmail())
                .totalAmount(savedOrder.getTotalAmount())
                .placedAt(savedOrder.getCreatedAt())
                .build();
        kafkaTemplate.send(ORDER_PLACED_TOPIC, savedOrder.getOrderNumber(), event);
        log.info("Order {} placed and OrderPlacedEvent published", savedOrder.getOrderNumber());

        return savedOrder;
    }

    public Order placeOrderFallback(PlaceOrderRequest request, Throwable throwable) {
        if (throwable instanceof InsufficientStockException) {
            throw (InsufficientStockException) throwable;
        }
        log.error("Inventory service unavailable, circuit breaker fallback triggered", throwable);
        throw new IllegalStateException("Inventory service is currently unavailable. Please try again later.");
    }

    @Transactional(readOnly = true)
    public Order getOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
    }

    @Transactional
    public Order cancelOrder(String orderNumber) {
        Order order = getOrder(orderNumber);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return order;
        }

        order.setStatus(OrderStatus.CANCELLED);
        Order savedOrder = orderRepository.save(order);

        List<OrderItemDto> itemDtos = savedOrder.getItems().stream()
                .map(item -> OrderItemDto.builder()
                        .skuCode(item.getSkuCode())
                        .quantity(item.getQuantity())
                        .price(item.getPrice())
                        .build())
                .toList();

        OrderCancelledEvent event = OrderCancelledEvent.builder()
                .orderNumber(savedOrder.getOrderNumber())
                .items(itemDtos)
                .cancelledAt(Instant.now())
                .build();
        kafkaTemplate.send(ORDER_CANCELLED_TOPIC, savedOrder.getOrderNumber(), event);
        log.info("Order {} cancelled and OrderCancelledEvent published", savedOrder.getOrderNumber());

        return savedOrder;
    }
}
