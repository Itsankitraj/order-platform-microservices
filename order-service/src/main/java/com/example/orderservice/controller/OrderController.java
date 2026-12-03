package com.example.orderservice.controller;

import com.example.common.dto.ApiResponse;
import com.example.orderservice.dto.PlaceOrderRequest;
import com.example.orderservice.entity.Order;
import com.example.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        Order order = orderService.placeOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(order, "Order placed successfully"));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<ApiResponse<Order>> getOrder(@PathVariable String orderNumber) {
        Order order = orderService.getOrder(orderNumber);
        return ResponseEntity.ok(ApiResponse.ok(order, "Order retrieved"));
    }

    @PutMapping("/{orderNumber}/cancel")
    public ResponseEntity<ApiResponse<Order>> cancelOrder(@PathVariable String orderNumber) {
        Order order = orderService.cancelOrder(orderNumber);
        return ResponseEntity.ok(ApiResponse.ok(order, "Order cancelled successfully"));
    }
}
