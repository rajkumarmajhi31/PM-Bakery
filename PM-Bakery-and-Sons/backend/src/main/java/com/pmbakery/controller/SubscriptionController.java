package com.pmbakery.controller;

import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.config.SecurityConfig;
import com.pmbakery.model.AuthProvider;
import com.pmbakery.service.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import com.pmbakery.repo.CustomerRepository;
import com.pmbakery.service.OtpService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController

public class SubscriptionController {
    private final SubscriptionService svc;
    private final CustomerRepository users;

    public SubscriptionController(SubscriptionService s, CustomerRepository u) {
        svc = s;
        users = u;
    }

    @PostMapping("/api/subscriptions/start")
    public SubscriptionStartResponse start(@Valid @RequestBody SubscriptionStart r, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in first");
        var user = SecurityConfig.currentCustomer(users, auth).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!"CUSTOMER".equals(user.role) || user.authProvider != AuthProvider.CUSTOMER_PASSWORD || !user.phoneVerified || !OtpService.normalized(r.phone()).equals(user.phone)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Verify your phone before purchasing membership");
        return svc.start(r, user);
    }

    @PostMapping("/api/webhooks/razorpay")
    public ResponseEntity<Void> webhook(@RequestBody String raw, @RequestHeader(value = "X-Razorpay-Signature", defaultValue = "") String signature, @RequestHeader(value = "x-razorpay-event-id", defaultValue = "") String eventId) {
        svc.webhook(raw, signature, eventId);
        return ResponseEntity.ok().build();
    }
}
