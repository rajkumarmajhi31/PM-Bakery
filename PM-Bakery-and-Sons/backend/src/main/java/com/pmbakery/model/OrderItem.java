package com.pmbakery.model;

import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    @com.fasterxml.jackson.annotation.JsonIgnore
    public BakeryOrder order;
    public Long productId;
    public String productName;
    public Integer quantity;
    public Integer unitPrice;
    public Integer lineTotal;
    public String cream;
    public String sponge;
    public String filling;
    public String weight;
    public String shape;
    @Column(length = 500)
    public String cakeMessage;
    @Column(length = 1000)
    public String designNotes;
    public String referenceImageUrl;
}
