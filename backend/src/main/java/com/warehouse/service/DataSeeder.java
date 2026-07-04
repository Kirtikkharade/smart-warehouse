package com.warehouse.service;

import com.warehouse.model.InventoryItem;
import com.warehouse.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {

    private final InventoryRepository inventoryRepository;
    private final OrderDispatchService orderDispatchService;

    public DataSeeder(InventoryRepository inventoryRepository, OrderDispatchService orderDispatchService) {
        this.inventoryRepository = inventoryRepository;
        this.orderDispatchService = orderDispatchService;
    }

    @Override
    public void run(String... args) {
        if (inventoryRepository.count() == 0) {
            inventoryRepository.save(new InventoryItem("Steel Bolts (M8)", 50, 15));
            inventoryRepository.save(new InventoryItem("Hydraulic Pump Unit", 8, 5));
            inventoryRepository.save(new InventoryItem("Warehouse Pallet Jack", 20, 10));
        }
        // Load whatever is currently in MySQL into the in-memory thread-safe cache
        // that the dispatcher uses for fast, atomic stock checks.
        orderDispatchService.loadStockCache();
    }
}
