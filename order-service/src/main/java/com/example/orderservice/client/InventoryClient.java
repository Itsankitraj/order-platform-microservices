package com.example.orderservice.client;

import com.example.common.dto.ApiResponse;
import com.example.common.dto.InventoryCheckResponse;
import com.example.orderservice.dto.StockReduceRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    @GetMapping("/api/inventory/check")
    ApiResponse<InventoryCheckResponse> checkStock(
            @RequestParam("skuCode") String skuCode,
            @RequestParam("quantity") Integer quantity);

    @PostMapping("/api/inventory/reduce")
    ApiResponse<Object> reduceStock(@RequestBody StockReduceRequest request);
}
