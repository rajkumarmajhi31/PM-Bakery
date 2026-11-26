package com.pmbakery.config;

import com.pmbakery.model.*;
import com.pmbakery.repo.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.*;

@Configuration

public class SeedData {
    @Bean CommandLineRunner seed(ProductRepository products, CustomerRepository users, PasswordEncoder encoder,
    @Value("${app.admin-email}") String adminEmail, @Value("${app.admin-password}") String adminPassword) {
        return args -> {
            if (products.count() == 0) {
                String cake = "https://images.unsplash.com/photo-1578985545062-69928b1d9587?w=900", red = "https://images.unsplash.com/photo-1586788680434-30d324b2d46f?w=900", vanilla = "https://images.unsplash.com/photo-1464305795204-6f5bbfc7fb81?w=900", momos = "https://images.unsplash.com/photo-1563245372-f21724e3856d?w=900", noodles = "https://images.unsplash.com/photo-1569718212165-3a8278d5f624?w=900";
                products.saveAll(List.of(new Product("Chocolate Truffle", "Rich dark chocolate celebration cake", 599, "CAKE", cake, true, false), new Product("Red Velvet", "Classic red velvet cream cake", 699, "CAKE", red, true, false), new Product("Vanilla Delight", "Soft vanilla layers", 499, "CAKE", vanilla, true, false), new Product("Butterscotch", "Caramel crunch favourite", 549, "CAKE", vanilla, false, false), new Product("Pineapple", "Fresh fruit and cream", 499, "CAKE", vanilla, false, false), new Product("Black Forest", "Chocolate and cherry", 549, "CAKE", cake, false, false), new Product("Steamed Veg Momos", "Fresh momos with chilli chutney", 89, "FAST_FOOD", momos, true, false), new Product("Fried Veg Momos", "Golden crispy momos", 109, "FAST_FOOD", momos, false, false), new Product("Paneer Momos", "Eggless paneer filling", 129, "FAST_FOOD", momos, false, false), new Product("Veg Chowmein", "Street style noodles", 99, "FAST_FOOD", noodles, true, false), new Product("Schezwan Chowmein", "Spicy Schezwan noodles", 119, "FAST_FOOD", noodles, false, false), new Product("Chilli Garlic Noodles", "Garlic and chilli noodles", 119, "FAST_FOOD", noodles, false, false), new Product("Design Your Cake", "Choose cream, sponge, filling and size", 499, "CAKE", red, true, true)));
            }
            if (!users.existsByEmailIgnoreCase(adminEmail)) {
                Customer a = new Customer();
                a.name = "Bakery Owner";
                a.email = adminEmail;
                a.role = "ADMIN";
                a.authProvider = AuthProvider.ADMIN_PASSWORD;
                a.passwordHash = encoder.encode(adminPassword);
                users.save(a);
            }
        };
    }
}
