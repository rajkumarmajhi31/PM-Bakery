package com.pmbakery.model;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "bakery_orders", indexes = @Index(name = "idx_order_phone", columnList = "phone"))
public class BakeryOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true)
    public String orderNumber;
    @Column(nullable = false)
    public String customerName;
    @Column(nullable = false)
    public String phone;
    public String email;
    public Long customerId;
    public String method;
    @Column(length = 1000)
    public String address;
    public LocalDate requestedDate;
    public LocalTime requestedTime;
    @Column(length = 1500)
    public String notes;
    public String status = "PENDING";
    public Integer subtotal = 0;
    public Integer discount = 0;
    public Integer total = 0;
    public String paymentStatus = "UNPAID";
    public Instant createdAt = Instant.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    public List<OrderItem> items = new ArrayList<>();
}
