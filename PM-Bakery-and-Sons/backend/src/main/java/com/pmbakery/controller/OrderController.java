package com.pmbakery.controller;

import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.config.SecurityConfig;
import com.pmbakery.model.BakeryOrder;
import com.pmbakery.repo.OrderRepository;
import com.pmbakery.repo.CustomerRepository;
import com.pmbakery.service.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;
    private final OrderRepository repo;
    private final NotificationService notifier;
    private final CustomerRepository users;

    public OrderController(OrderService s, OrderRepository r, NotificationService n, CustomerRepository u) {
        service = s;
        repo = r;
        notifier = n;
        users = u;
    }

    @PostMapping
    public ResponseEntity<BakeryOrder> place(@Valid @RequestBody OrderCreate r, Authentication auth) {
        var user = SecurityConfig.currentCustomer(users, auth).filter(u -> "CUSTOMER".equals(u.role)).orElse(null);
        BakeryOrder o = service.place(r, user);
        if (user != null) {
            o.customerId = user.id;
            repo.save(o);
        }
        notifier.notifyOwner(o);
        return ResponseEntity.status(HttpStatus.CREATED).body(o);
    }

    @PostMapping("/track")
    public BakeryOrder track(@Valid @RequestBody TrackRequest r) {
        String phone = r.phone().replaceAll("[^0-9]", "");
        return repo.findByOrderNumberAndPhone(r.orderNumber().trim(), phone).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found for these details"));
    }

    @GetMapping("/mine")
    public List<BakeryOrder> mine(Authentication auth) {
        return SecurityConfig.currentCustomer(users, auth).map(u -> repo.findByCustomerIdOrderByCreatedAtDesc(u.id)).orElse(List.of());
    }
}
