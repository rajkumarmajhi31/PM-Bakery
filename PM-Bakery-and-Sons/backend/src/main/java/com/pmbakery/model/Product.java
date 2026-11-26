package com.pmbakery.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @NotBlank
    public String name;
    @Column(length = 1500)
    public String description;
    @NotNull
    @Min(1)
    public Integer price;
    @NotBlank
    public String category;
    // CAKE, FAST_FOOD
    @Column(length = 600)
    public String imageUrl;
    public boolean active = true;
    public boolean featured = false;
    public boolean customizable = false;

    public Product() {
    }

    public Product(String name, String description, int price, String category, String imageUrl, boolean featured, boolean customizable) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.imageUrl = imageUrl;
        this.featured = featured;
        this.customizable = customizable;
    }
}
