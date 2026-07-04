package com.warehouse.controller;

import com.warehouse.model.InventoryItem;
import com.warehouse.service.OrderDispatchService;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@CrossOrigin(origins = "*")
public class InventoryController {

    private final OrderDispatchService orderDispatchService;

    public InventoryController(OrderDispatchService orderDispatchService) {
        this.orderDispatchService = orderDispatchService;
    }

    @GetMapping
    public List<InventoryItem> getInventory() {
        return orderDispatchService.allInventory();
    }
}
