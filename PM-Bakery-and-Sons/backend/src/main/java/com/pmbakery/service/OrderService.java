package com.pmbakery.service;

import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.model.*;
import com.pmbakery.repo.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;

@Service

public class OrderService {
    private final ProductRepository products;
    private final OrderRepository orders;
    private final SubscriptionRepository subs;
    @org.springframework.beans.factory.annotation.Value("${app.shop-time-zone:Asia/Kolkata}")
    private String shopTimeZone;

    public OrderService(ProductRepository p, OrderRepository o, SubscriptionRepository s) {
        products = p;
        orders = o;
        subs = s;
    }

    private int cakePrice(int base, String weight) {
        return switch (weight == null ? "0.5 kg" : weight) {
            case "0.5 kg" -> base;
            case "1 kg" -> base * 2 - 99;
            case "1.5 kg" -> base * 3 - 198;
            case "2 kg" -> base * 4 - 297;
            case "3 kg" -> base * 6 - 495;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cake weight");
        };
    }

    private String clean(String s, int max) {
        return s == null ? "" : s.strip().substring(0, Math.min(max, s.strip().length()));
    }

    @Transactional
    public BakeryOrder place(OrderCreate req, Customer verifiedCustomer) {
        LocalDate today = LocalDate.now(ZoneId.of(shopTimeZone));
        LocalTime now = LocalTime.now(ZoneId.of(shopTimeZone));
        if (req.requestedDate().isBefore(today)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a current/future date");
        if (req.requestedDate().equals(today) && req.requestedTime().isBefore(now.plusMinutes(30))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please allow at least 30 minutes for today's orders");
        if (!List.of("PICKUP", "DELIVERY").contains(req.method())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose pickup or delivery");
        if (req.method().equals("DELIVERY") && clean(req.address(), 1000).isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery address required");
        String phone = req.phone().replaceAll("[^0-9]", "");
        if (phone.length()<10 || phone.length()> 13) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid phone number");
        BakeryOrder o = new BakeryOrder();
        o.customerName = clean(req.customerName(), 200);
        o.phone = phone;
        o.email = clean(req.email(), 200);
        o.method = req.method();
        o.address = clean(req.address(), 1000);
        o.notes = clean(req.notes(), 1500);
        o.requestedDate = req.requestedDate();
        o.requestedTime = req.requestedTime();
        int subtotal = 0;
        if (req.items().size()> 50) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many line items");
        for (OrderLine line : req.items()) {
            Product p = products.findById(line.productId()).filter(x -> x.active).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product unavailable: " + line.productId()));
            if (line.quantity()<1 || line.quantity()> 50) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid quantity");
            OrderItem i = new OrderItem();
            i.order = o;
            i.productId = p.id;
            i.productName = p.name;
            i.quantity = line.quantity();
            if (p.customizable) {
                if (line.cream() == null || line.sponge() == null || line.filling() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose cake cream, sponge and filling");
                if (!List.of("Vanilla", "Chocolate", "Butterscotch", "Strawberry", "Pineapple", "Red Velvet", "Black Forest").contains(line.cream())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid cream");
                if (!List.of("Chocolate", "Vanilla", "Red Velvet", "Butterscotch", "Pineapple", "Marble Chocolate & Vanilla", "Alternating Chocolate & Vanilla").contains(line.sponge())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sponge");
                if (!List.of("Vanilla Cream", "Chocolate Ganache", "Chocolate Cream", "Butterscotch Cream", "Strawberry Cream", "Fruit Filling").contains(line.filling())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filling");
                i.cream = line.cream();
                i.sponge = line.sponge();
                i.filling = line.filling();
                i.weight = line.weight();
                i.shape = clean(line.shape(), 60);
                i.cakeMessage = clean(line.cakeMessage(), 500);
                i.designNotes = clean(line.designNotes(), 1000);
                if (line.referenceImageUrl() != null && !line.referenceImageUrl().isBlank()) {
                    if (!line.referenceImageUrl().matches("/api/uploads/cake-reference/[a-f0-9-]{36}\\.(jpg|png|webp)")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid uploaded reference URL");
                    i.referenceImageUrl = line.referenceImageUrl();
                }
                i.unitPrice = cakePrice(p.price, line.weight());
            } else {
                i.unitPrice = p.price;
            }
            i.lineTotal = i.unitPrice * i.quantity;
            if (i.lineTotal> 1_000_000 || subtotal> 1_000_000 - i.lineTotal) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order total too large");
            subtotal += i.lineTotal;
            o.items.add(i);
        }
        o.subtotal = subtotal;
        o.discount = (verifiedCustomer != null && verifiedCustomer.phoneVerified && matchesVerifiedPhone(verifiedCustomer, phone) && subs.existsByCustomerIdAndStatusAndActiveUntilAfter(verifiedCustomer.id, "ACTIVE", Instant.now())) ? (int) Math.round(subtotal * .15) : 0;
        o.total = o.subtotal - o.discount;
        BakeryOrder saved = orders.saveAndFlush(o);
        saved.orderNumber = "PM-" + String.format("%06d", saved.id);
        return orders.save(saved);
    }

    private boolean matchesVerifiedPhone(Customer c, String phone) {
        try {
            return "CUSTOMER".equals(c.role) && c.authProvider == com.pmbakery.model.AuthProvider.CUSTOMER_PASSWORD && OtpService.normalized(phone).equals(c.phone);
        } catch (ResponseStatusException e) {
            return false;
        }
    }
}
