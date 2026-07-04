package com.warehouse.repository;

import com.warehouse.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findTop50ByOrderByIdDesc();
}
