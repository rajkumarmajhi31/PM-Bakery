package com.pmbakery.controller;

import com.pmbakery.config.SecurityConfig;
import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.model.*;
import com.pmbakery.repo.CustomerRepository;
import com.pmbakery.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final CustomerRepository users;
    private final PasswordEncoder encoder;
    private final SecurityConfig jwt;
    private final OtpService otp;

    public AuthController(CustomerRepository u, PasswordEncoder e, SecurityConfig j, OtpService o) {
        users = u;
        encoder = e;
        jwt = j;
        otp = o;
    }

    public record MobileLogin(@NotBlank String phone, @NotBlank String password) {
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody MobileLogin r, HttpServletRequest req) {
        String phone = OtpService.normalized(r.phone());
        limit(phone, req);
        Customer c = users.findAllByPhone(phone).stream().filter(u -> u.phoneVerified && u.authProvider == AuthProvider.CUSTOMER_PASSWORD && "CUSTOMER".equals(u.role)).findFirst().orElseThrow(AuthController::invalid);
        check(c, r.password());
        return jwt.response(c);
    }

    @PostMapping("/admin/login")
    public AuthResponse admin(@Valid @RequestBody Login r, HttpServletRequest req) {
        String email = r.email().trim().toLowerCase(java.util.Locale.ROOT);
        limit(email, req);
        Customer c = users.findByEmailIgnoreCase(email).filter(u -> u.authProvider == AuthProvider.ADMIN_PASSWORD && "ADMIN".equals(u.role)).orElseThrow(AuthController::invalid);
        check(c, r.password());
        return jwt.response(c);
    }

    @PostMapping("/legacy/login")
    public AuthResponse legacy(@Valid @RequestBody Login r, HttpServletRequest req) {
        String email = r.email().trim().toLowerCase(java.util.Locale.ROOT);
        limit(email, req);
        Customer c = users.findByEmailIgnoreCase(email).filter(u -> u.authProvider == AuthProvider.LEGACY_PASSWORD && "CUSTOMER".equals(u.role)).orElseThrow(AuthController::invalid);
        check(c, r.password());
        return jwt.response(c);
    }

    private void limit(String id, HttpServletRequest req) {
        otp.limit("login:ip:" + req.getRemoteAddr(), 50, Duration.ofMinutes(15));
        otp.limit("login:id:" + id, 10, Duration.ofMinutes(15));
    }

    private void check(Customer c, String password) {
        if (c.passwordHash == null || password.getBytes(StandardCharsets.UTF_8).length> 72 || !encoder.matches(password, c.passwordHash)) throw invalid();
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    @GetMapping("/me")
    public Customer me(Authentication auth) {
        return SecurityConfig.currentCustomer(users, auth).orElseThrow(AuthController::invalid);
    }
}
