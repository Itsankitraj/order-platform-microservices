package com.example.inventoryservice.controller;

import com.example.inventoryservice.dto.StockUpdateRequest;
import com.example.inventoryservice.repository.InventoryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.kafka.listener.auto-startup=false"
})
@AutoConfigureMockMvc
class InventoryControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        inventoryRepository.deleteAll();
    }

    @Test
    void addCheckAndReduceStock_ShouldSucceed() throws Exception {
        StockUpdateRequest addRequest = new StockUpdateRequest("SKU-100", 50);

        mockMvc.perform(post("/api/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.quantity").value(50));

        mockMvc.perform(get("/api/inventory/check")
                        .param("skuCode", "SKU-100")
                        .param("quantity", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inStock").value(true))
                .andExpect(jsonPath("$.data.availableQuantity").value(50));

        StockUpdateRequest reduceRequest = new StockUpdateRequest("SKU-100", 20);
        mockMvc.perform(post("/api/inventory/reduce")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reduceRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(30));
    }

    @Test
    void reduceStock_WhenInsufficient_ShouldReturnBadRequest() throws Exception {
        StockUpdateRequest addRequest = new StockUpdateRequest("SKU-200", 5);
        mockMvc.perform(post("/api/inventory")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(addRequest)))
                .andExpect(status().isOk());

        StockUpdateRequest reduceRequest = new StockUpdateRequest("SKU-200", 10);
        mockMvc.perform(post("/api/inventory/reduce")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reduceRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }
}
