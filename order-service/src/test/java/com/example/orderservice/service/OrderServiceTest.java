package com.example.orderservice.service;

import com.example.common.dto.ApiResponse;
import com.example.common.dto.InventoryCheckResponse;
import com.example.common.dto.OrderItemDto;
import com.example.common.event.OrderCancelledEvent;
import com.example.common.event.OrderPlacedEvent;
import com.example.common.exception.InsufficientStockException;
import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.dto.PlaceOrderRequest;
import com.example.orderservice.dto.StockReduceRequest;
import com.example.orderservice.entity.Order;
import com.example.orderservice.entity.OrderItem;
import com.example.orderservice.entity.OrderStatus;
import com.example.orderservice.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private InventoryClient inventoryClient;

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private OrderService orderService;

    @Test
    void placeOrder_WhenInStock_ShouldSaveOrderAndPublishEvent() {
        OrderItemDto itemDto = new OrderItemDto("SKU-100", 2, BigDecimal.valueOf(50));
        PlaceOrderRequest request = new PlaceOrderRequest("user@example.com", List.of(itemDto));

        InventoryCheckResponse checkResponse = InventoryCheckResponse.builder()
                .skuCode("SKU-100")
                .inStock(true)
                .availableQuantity(10)
                .build();

        when(inventoryClient.checkStock("SKU-100", 2))
                .thenReturn(ApiResponse.ok(checkResponse, "OK"));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.placeOrder(request);

        assertNotNull(result);
        assertEquals(OrderStatus.PLACED, result.getStatus());
        assertEquals(BigDecimal.valueOf(100), result.getTotalAmount());
        verify(inventoryClient).reduceStock(any(StockReduceRequest.class));
        verify(kafkaTemplate).send(eq("order-placed-topic"), eq(result.getOrderNumber()), any(OrderPlacedEvent.class));
    }

    @Test
    void placeOrder_WhenOutOfStock_ShouldThrowInsufficientStockException() {
        OrderItemDto itemDto = new OrderItemDto("SKU-100", 5, BigDecimal.valueOf(50));
        PlaceOrderRequest request = new PlaceOrderRequest("user@example.com", List.of(itemDto));

        InventoryCheckResponse checkResponse = InventoryCheckResponse.builder()
                .skuCode("SKU-100")
                .inStock(false)
                .availableQuantity(2)
                .build();

        when(inventoryClient.checkStock("SKU-100", 5))
                .thenReturn(ApiResponse.ok(checkResponse, "Out of stock"));

        assertThrows(InsufficientStockException.class, () -> orderService.placeOrder(request));
        verify(orderRepository, never()).save(any());
        verify(kafkaTemplate, never()).send(any(), any(), any());
    }

    @Test
    void cancelOrder_ShouldUpdateStatusAndPublishCancelledEvent() {
        Order existingOrder = Order.builder()
                .id(1L)
                .orderNumber("ORD-123")
                .customerEmail("user@example.com")
                .status(OrderStatus.PLACED)
                .totalAmount(BigDecimal.valueOf(100))
                .createdAt(Instant.now())
                .items(List.of(OrderItem.builder().skuCode("SKU-100").quantity(2).price(BigDecimal.valueOf(50)).build()))
                .build();

        when(orderRepository.findByOrderNumber("ORD-123")).thenReturn(Optional.of(existingOrder));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Order result = orderService.cancelOrder("ORD-123");

        assertEquals(OrderStatus.CANCELLED, result.getStatus());
        verify(kafkaTemplate).send(eq("order-cancelled-topic"), eq("ORD-123"), any(OrderCancelledEvent.class));
    }
}
