package com.pmbakery.controller;

import com.pmbakery.dto.ApiDtos.StatusChange;
import com.pmbakery.model.*;
import com.pmbakery.repo.*;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final OrderRepository orders;
    private final SubscriptionRepository subs;

    public AdminController(OrderRepository o, SubscriptionRepository s) {
        orders = o;
        subs = s;
    }

    @GetMapping("/orders")
    public List<BakeryOrder> orders() {
        return orders.findTop100ByOrderByCreatedAtDesc();
    }

    @PatchMapping("/orders/{id}/status")
    public BakeryOrder update(@PathVariable Long id, @Valid @RequestBody StatusChange req) {
        if (!List.of("PENDING", "CONFIRMED", "PREPARING", "READY", "COMPLETED", "CANCELLED").contains(req.status())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status");
        BakeryOrder o = orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        o.status = req.status();
        return orders.save(o);
    }

    @GetMapping("/subscriptions")
    public List<Subscription> subscriptions() {
        return subs.findTop100ByOrderByCreatedAtDesc();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return Map.of("orders", orders.count(), "productsManaged", "use /api/admin/products", "memberships", subs.count());
    }
}
