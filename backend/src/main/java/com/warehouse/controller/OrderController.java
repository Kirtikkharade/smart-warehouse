package com.warehouse.controller;

import com.warehouse.dto.OrderRequest;
import com.warehouse.model.Order;
import com.warehouse.service.OrderDispatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = "*")
public class OrderController {

    private final OrderDispatchService orderDispatchService;

    public OrderController(OrderDispatchService orderDispatchService) {
        this.orderDispatchService = orderDispatchService;
    }

    @PostMapping
    public ResponseEntity<?> createOrder(@Valid @RequestBody OrderRequest request) {
        try {
            Order order = orderDispatchService.submitOrder(
                    request.getItemId(), request.getQuantity(), request.getCustomerType());
            return ResponseEntity.status(HttpStatus.CREATED).body(order);
        } catch (OrderDispatchService.NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Order could not be processed: " + e.getMessage()));
        }
    }

    @GetMapping
    public List<Order> recentOrders() {
        return orderDispatchService.recentOrders();
    }
}
