package com.pmbakery.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;

public class ApiDtos {
    public record Register(@NotBlank String name, @Email @NotBlank String email, @NotBlank @Size(min = 8) String password, String phone) {
    }

    public record OtpSend(@NotBlank String phone) {
    }

    public record OtpVerify(@NotBlank String phone, @NotBlank String challengeId, @NotBlank @Pattern(regexp = "[0-9]{6}") String otp) {
    }

    public record OtpSent(String challengeId, int expiresInSeconds, int resendAfterSeconds, String message) {
    }

    public record Login(@Email @NotBlank String email, @NotBlank String password) {
    }

    public record AuthResponse(String token, String name, String email, String role, String phone, boolean phoneVerified, String authProvider) {
    }

    public record OrderLine(@NotNull Long productId, @NotNull @Min(1) @Max(50) Integer quantity, String cream, String sponge, String filling, String weight, String shape, String cakeMessage, String designNotes, String referenceImageUrl) {
    }

    public record OrderCreate(@NotBlank String customerName, @NotBlank @Pattern(regexp = "[0-9+() -]{10,18}") String phone, String email, @NotBlank String method, String address, @NotNull LocalDate requestedDate, @NotNull LocalTime requestedTime, String notes, @Valid @NotEmpty List<OrderLine> items) {
    }

    public record TrackRequest(@NotBlank String orderNumber, @NotBlank String phone) {
    }

    public record SubscriptionStart(@NotBlank String name, @Email String email, @NotBlank String phone) {
    }

    public record SubscriptionStartResponse(String subscriptionId, String razorpayKeyId, String status, String message) {
    }

    public record StatusChange(@NotBlank String status) {
    }
}
