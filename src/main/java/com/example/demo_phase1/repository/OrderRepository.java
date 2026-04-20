package com.example.demo_phase1.repository;

import com.example.demo_phase1.entity.Order;
import com.example.demo_phase1.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUser(User user);
}
