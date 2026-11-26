package com.pmbakery.controller;

import com.pmbakery.model.Product;
import com.pmbakery.repo.ProductRepository;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController

public class ProductController {
    private final ProductRepository repo;

    public ProductController(ProductRepository p) {
        repo = p;
    }

    @GetMapping("/api/products")
    public List<Product> list() {
        return repo.findByActiveTrueOrderByIdAsc();
    }

    @GetMapping("/api/admin/products")
    public List<Product> all() {
        return repo.findAll();
    }

    @PostMapping("/api/admin/products")
    public Product create(@Valid @RequestBody Product p) {
        p.id = null;
        return repo.save(p);
    }

    @PutMapping("/api/admin/products/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody Product p) {
        Product existing = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        existing.name = p.name;
        existing.description = p.description;
        existing.price = p.price;
        existing.category = p.category;
        existing.imageUrl = p.imageUrl;
        existing.active = p.active;
        existing.featured = p.featured;
        existing.customizable = p.customizable;
        return repo.save(existing);
    }
}
