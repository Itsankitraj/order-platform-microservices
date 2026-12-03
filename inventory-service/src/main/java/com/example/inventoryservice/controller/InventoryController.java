package com.example.inventoryservice.controller;

import com.example.common.dto.ApiResponse;
import com.example.common.dto.InventoryCheckResponse;
import com.example.inventoryservice.dto.StockUpdateRequest;
import com.example.inventoryservice.entity.Inventory;
import com.example.inventoryservice.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/check")
    public ResponseEntity<ApiResponse<InventoryCheckResponse>> checkStock(
            @RequestParam String skuCode,
            @RequestParam Integer quantity) {
        InventoryCheckResponse response = inventoryService.checkStock(skuCode, quantity);
        return ResponseEntity.ok(ApiResponse.ok(response, "Stock check completed"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Inventory>> addStock(@Valid @RequestBody StockUpdateRequest request) {
        Inventory updated = inventoryService.addStock(request.getSkuCode(), request.getQuantity());
        return ResponseEntity.ok(ApiResponse.ok(updated, "Stock added successfully"));
    }

    @PostMapping("/reduce")
    public ResponseEntity<ApiResponse<Inventory>> reduceStock(@Valid @RequestBody StockUpdateRequest request) {
        Inventory updated = inventoryService.reduceStock(request.getSkuCode(), request.getQuantity());
        return ResponseEntity.ok(ApiResponse.ok(updated, "Stock reduced successfully"));
    }
}
