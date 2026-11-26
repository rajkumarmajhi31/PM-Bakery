package com.pmbakery.service;

import com.fasterxml.jackson.databind.*;
import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.model.Subscription;
import com.pmbakery.model.Customer;
import com.pmbakery.repo.SubscriptionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

@Service

public class SubscriptionService {
    private final SubscriptionRepository subs;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();
    @Value("${app.razorpay.key-id:}")
    private String keyId;
    @Value("${app.razorpay.key-secret:}")
    private String secret;
    @Value("${app.razorpay.plan-id:}")
    private String planId;
    @Value("${app.razorpay.webhook-secret:}")
    private String webhookSecret;

    public SubscriptionService(SubscriptionRepository s, ObjectMapper m) {
        subs = s;
        mapper = m;
    }

    public SubscriptionStartResponse start(SubscriptionStart req, Customer user) {
        if (keyId.isBlank() || secret.isBlank() || planId.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Membership payments not configured yet. Please contact bakery.");
        try {
            Subscription s = new Subscription();
            s.customerName = req.name();
            s.email = req.email();
            s.phone = user.phone;
            s.customerId = user.id;
            subs.save(s);
            Map<String, Object> body = Map.of("plan_id", planId, "total_count", 120, "quantity", 1, "customer_notify", 0, "notes", Map.of("internal_subscription_id", s.id.toString()));
            String basic = Base64.getEncoder().encodeToString((keyId + ":" + secret).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.razorpay.com/v1/subscriptions")).header("Authorization", "Basic " + basic).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
            var result = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (result.statusCode() / 100 != 2) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment provider declined subscription creation");
            JsonNode response = mapper.readTree(result.body());
            s.providerSubscriptionId = response.path("id").asText();
            subs.save(s);
            return new SubscriptionStartResponse(s.providerSubscriptionId, keyId, "PENDING", "Complete Razorpay checkout to activate PM Club");
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not connect to subscription provider");
        }
    }

    private boolean valid(String raw, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expect = mac.doFinal(raw.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expect, HexFormat.of().parseHex(signature));
        } catch (Exception e) {
            return false;
        }
    }

    public void webhook(String raw, String signature, String eventId) {
        if (webhookSecret.isBlank() || !valid(raw, signature)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid signature");
        try {
            JsonNode data = mapper.readTree(raw);
            String event = data.path("event").asText();
            JsonNode entity = data.path("payload").path("subscription").path("entity");
            String providerId = entity.path("id").asText();
            if (providerId.isBlank()) return;
            Optional<Subscription> found = subs.findByProviderSubscriptionId(providerId);
            if (found.isEmpty()) return;
            Subscription s = found.get();
            if (event.equals("subscription.activated") || event.equals("subscription.charged") || event.equals("subscription.resumed")) {
                s.status = "ACTIVE";
                long end = entity.path("current_end").asLong(0);
                s.activeUntil = end> 0 ? Instant.ofEpochSecond(end) : Instant.now().plus(Duration.ofDays(30));
            } else if (event.equals("subscription.cancelled") || event.equals("subscription.halted") || event.equals("subscription.completed") || event.equals("subscription.expired")) {
                s.status = event.equals("subscription.cancelled") ? "CANCELLED" : "EXPIRED";
            } else return;
            subs.save(s);
        } catch (Exception e) {
            if (e instanceof ResponseStatusException ex) throw ex;
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook body");
        }
    }
}
