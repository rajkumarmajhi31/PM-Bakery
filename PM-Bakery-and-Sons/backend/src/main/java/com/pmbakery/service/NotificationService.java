package com.pmbakery.service;

import com.pmbakery.model.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service

public class NotificationService {
    @Value("${app.notifications.enabled:false}") boolean enabled;
    @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl;
    @Value("${app.notifications.owner-phone:}") String owner;
    @Value("${app.notifications.whatsapp-token:}") String token;
    @Value("${app.notifications.whatsapp-phone-number-id:}") String phoneId;
    @Value("${app.notifications.whatsapp-template:pm_new_order}") String template;
    @Value("${app.notifications.whatsapp-language:en}") String language;
    @Value("${app.notifications.msg91-auth-key:}") String smsKey;
    @Value("${app.notifications.msg91-flow-id:}") String flowId;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newHttpClient();

    public NotificationService(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    private String summary(BakeryOrder o) {
        StringJoiner j = new StringJoiner("; ");
        for (OrderItem x : o.items) j.add(x.quantity + "x " + x.productName + (x.sponge == null ? "" : " [cream " + x.cream + ", sponge " + x.sponge + ", filling " + x.filling + ", " + x.weight + "]") + (x.referenceImageUrl == null ? "" : " [ref: " + publicBaseUrl + x.referenceImageUrl + "]"));
        return j.toString();
    }

    @Async
    public void notifyOwner(BakeryOrder o) {
        if (!enabled || owner.isBlank()) return;
        String list = summary(o) + (o.address == null || o.address.isBlank() ? "" : "; ADDRESS: " + o.address) + (o.notes == null || o.notes.isBlank() ? "" : "; NOTES: " + o.notes);
        String due = o.requestedDate + " " + o.requestedTime + " (" + o.method + ")";
        String amt = "INR " + o.total;
        String number = owner.replaceAll("[^0-9]", "");
        if (!token.isBlank() && !phoneId.isBlank()) try {
            // Create and approve WhatsApp utility template with exactly SIX body placeholders in this sequence.
            List<Map<String, Object>> params = List.of(o.orderNumber, o.customerName, o.phone, list, due, amt).stream().map(v -> Map.<String, Object> of("type", "text", "text", v.length()> 950 ? v.substring(0, 950) : v)).toList();
            Map<String, Object> payload = Map.of("messaging_product", "whatsapp", "to", number, "type", "template", "template", Map.of("name", template, "language", Map.of("code", language), "components", List.of(Map.of("type", "body", "parameters", params))));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://graph.facebook.com/v23.0/" + phoneId + "/messages")).header("Authorization", "Bearer " + token).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload))).build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) System.err.println("WhatsApp notification failed: HTTP " + response.statusCode());
        } catch (Exception e) {
            System.err.println("WhatsApp request failed: " + e.getClass().getSimpleName());
        }
        if (!smsKey.isBlank() && !flowId.isBlank()) try {
            Map<String, Object> payload = Map.of("flow_id", flowId, "sender", "PMBAKE", "recipients", List.of(Map.of("mobiles", number, "order_id", o.orderNumber, "customer", o.customerName, "phone", o.phone, "items", list.substring(0, Math.min(150, list.length())), "due", due, "total", amt)));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://control.msg91.com/api/v5/flow/")).header("authkey", smsKey).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload))).build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) System.err.println("SMS notification failed: HTTP " + response.statusCode());
        } catch (Exception e) {
            System.err.println("SMS request failed: " + e.getClass().getSimpleName());
        }
    }
}
