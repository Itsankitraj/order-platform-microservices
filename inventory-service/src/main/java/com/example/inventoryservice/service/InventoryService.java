package com.example.inventoryservice.service;

import com.example.common.dto.InventoryCheckResponse;
import com.example.common.exception.InsufficientStockException;
import com.example.common.exception.ResourceNotFoundException;
import com.example.inventoryservice.entity.Inventory;
import com.example.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    @Transactional(readOnly = true)
    public InventoryCheckResponse checkStock(String skuCode, Integer quantity) {
        Inventory inventory = inventoryRepository.findBySkuCode(skuCode)
                .orElse(Inventory.builder().skuCode(skuCode).quantity(0).build());

        boolean inStock = inventory.getQuantity() >= quantity;
        return InventoryCheckResponse.builder()
                .skuCode(skuCode)
                .inStock(inStock)
                .availableQuantity(inventory.getQuantity())
                .build();
    }

    @Transactional
    public Inventory addStock(String skuCode, Integer quantity) {
        Inventory inventory = inventoryRepository.findBySkuCode(skuCode)
                .orElse(Inventory.builder().skuCode(skuCode).quantity(0).build());
        inventory.setQuantity(inventory.getQuantity() + quantity);
        log.info("Added {} units to SKU {}. New quantity: {}", quantity, skuCode, inventory.getQuantity());
        return inventoryRepository.save(inventory);
    }

    @Transactional
    public Inventory reduceStock(String skuCode, Integer quantity) {
        Inventory inventory = inventoryRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> new ResourceNotFoundException("SKU not found: " + skuCode));

        if (inventory.getQuantity() < quantity) {
            throw new InsufficientStockException("Insufficient stock for SKU: " + skuCode
                    + ". Available: " + inventory.getQuantity() + ", Requested: " + quantity);
        }

        inventory.setQuantity(inventory.getQuantity() - quantity);
        log.info("Reduced {} units from SKU {}. Remaining: {}", quantity, skuCode, inventory.getQuantity());
        return inventoryRepository.save(inventory);
    }
}
