package com.orderflow.inventory;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.orderflow.inventory.InventoryRepository.InventoryItem;

@RestController
public class InventoryController {
    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @GetMapping("/api/inventory")
    public List<InventoryItem> listInventory() {
        return inventoryRepository.findAll();
    }
}
