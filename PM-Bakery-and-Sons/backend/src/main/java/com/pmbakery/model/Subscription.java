package com.pmbakery.model;

import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(name = "subscriptions", indexes = @Index(name = "idx_subscription_phone", columnList = "phone"))
public class Subscription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(name = "customer_id")
    public Long customerId;
    @Column(nullable = false)
    public String phone;
    public String email;
    public String customerName;
    @Column(unique = true)
    public String providerSubscriptionId;
    public String status = "PENDING";
    // PENDING, ACTIVE, CANCELLED, EXPIRED
    public Instant activeUntil;
    public Instant createdAt = Instant.now();
}
