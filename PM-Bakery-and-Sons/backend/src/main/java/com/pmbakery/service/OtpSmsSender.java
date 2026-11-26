package com.pmbakery.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.net.http.*;
import java.util.*;

@Service

public class OtpSmsSender {
    private final Environment environment;
    private final ObjectMapper mapper;
    @Value("${app.otp.msg91-auth-key:}") String key;
    @Value("${app.otp.msg91-flow-id:}") String flowId;
    private final HttpClient http = HttpClient.newHttpClient();

    public OtpSmsSender(Environment e, ObjectMapper m) {
        environment = e;
        mapper = m;
    }

    public void send(String phone, String code) {
        if (Arrays.asList(environment.getActiveProfiles()).contains("local")) {
            System.out.println("LOCAL DEV OTP for " + phone + ": " + code + " (never enable local profile on a public server)");
            return;
        }
        if (key.isBlank() || flowId.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "OTP SMS gateway not configured");
        try {
            String body = mapper.writeValueAsString(Map.of("flow_id", flowId, "recipients", List.of(Map.of("mobiles", phone, "otp", code))));
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://control.msg91.com/api/v5/flow/"))
            .header("authkey", key).header("Content-Type", "application/json")
            .timeout(java.time.Duration.ofSeconds(10)).POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OTP SMS provider rejected request");
        } catch (ResponseStatusException e) {
            throw e;
        }
        catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "OTP SMS provider unavailable");
        }
    }
}
