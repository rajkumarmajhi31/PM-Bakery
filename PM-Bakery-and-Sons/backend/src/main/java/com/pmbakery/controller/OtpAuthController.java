package com.pmbakery.controller;

import com.pmbakery.config.SecurityConfig;
import com.pmbakery.dto.ApiDtos.*;
import com.pmbakery.model.*;
import com.pmbakery.repo.CustomerRepository;
import com.pmbakery.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class OtpAuthController {
    private final OtpService otp;
    private final CustomerRepository users;
    private final SecurityConfig jwt;
    private final PasswordEncoder encoder;

    public OtpAuthController(OtpService o, CustomerRepository u, SecurityConfig j, PasswordEncoder e) {
        otp = o;
        users = u;
        jwt = j;
        encoder = e;
    }

    public record Grant(String verificationToken) {
    }

    public record Signup(@NotBlank String phone, @NotBlank String verificationToken, @NotBlank @Size(max = 100) String name, @Email @Size(max = 255) String email, @NotBlank String password, @NotBlank String confirmPassword) {
    }

    public record Reset(@NotBlank String phone, @NotBlank String verificationToken, @NotBlank String password, @NotBlank String confirmPassword) {
    }

    public record Current(@NotBlank String currentPassword) {
    }

    public record Change(@NotBlank String verificationToken, @NotBlank String password, @NotBlank String confirmPassword) {
    }

    public record LinkSend(@NotBlank String phone, @NotBlank String currentPassword) {
    }

    public record LinkComplete(@NotBlank String phone, @NotBlank String verificationToken) {
    }

    private Customer account(String phone) {
        var list = users.findAllByPhone(phone);
        return list.size() == 1 ? list.getFirst() : null;
    }

    private Customer recoverable(String phone) {
        Customer c = account(phone);
        return c != null && c.phoneVerified && "CUSTOMER".equals(c.role) && (c.authProvider == AuthProvider.OTP || c.authProvider == AuthProvider.CUSTOMER_PASSWORD) ? c : null;
    }

    private Customer current(Authentication auth, AuthProvider provider) {
        Customer c = SecurityConfig.currentCustomer(users, auth).orElseThrow(OtpAuthController::invalid);
        if (!"CUSTOMER".equals(c.role) || c.authProvider != provider) throw invalid();
        return c;
    }

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    private Customer lock(Customer c) {
        entityManager.refresh(c, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        return c;
    }

    private String scope(String purpose, Customer c) {
        return purpose + ":" + c.id + ":" + c.tokenVersion;
    }

    private void checkCurrent(Customer c, String password, HttpServletRequest req) {
        otp.limit("current:" + c.id, 10, Duration.ofMinutes(15));
        if (c.passwordHash == null || password.getBytes(StandardCharsets.UTF_8).length> 72 || !encoder.matches(password, c.passwordHash)) throw invalid();
    }

    private String hash(String password, String confirm) {
        if (!password.equals(confirm) || password.length()<8 || password.getBytes(StandardCharsets.UTF_8).length> 72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Passwords must match and be at least 8 characters and at most 72 UTF-8 bytes");
        return encoder.encode(password);
    }

    private Customer save(Customer c) {
        try {
            return users.saveAndFlush(c);
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account already exists or could not be updated; request a fresh code");
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials or verification");
    }

    @PostMapping("/signup/send-otp")
    public OtpSent sendSignup(@Valid @RequestBody OtpSend r, HttpServletRequest req) {
        String phone = OtpService.normalized(r.phone());
        return otp.send(phone, req.getRemoteAddr(), "signup", account(phone) == null && users.findAllByPhone(phone).isEmpty());
    }

    @PostMapping("/signup/verify-otp")
    public Grant verifySignup(@Valid @RequestBody OtpVerify r) {
        return new Grant(otp.verify(OtpService.normalized(r.phone()), r.challengeId(), r.otp(), "signup"));
    }

    @Transactional
    @PostMapping("/signup/complete")
    public AuthResponse signup(@Valid @RequestBody Signup r) {
        String phone = OtpService.normalized(r.phone());
        String hashed = hash(r.password(), r.confirmPassword());
        otp.consume(phone, "signup", r.verificationToken());
        if (!users.findAllByPhone(phone).isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Account already exists");
        Customer c = new Customer();
        c.name = r.name().trim();
        c.phone = phone;
        c.phoneVerified = true;
        c.email = r.email() == null || r.email().isBlank() ? null : r.email().trim();
        c.passwordHash = hashed;
        c.authProvider = AuthProvider.CUSTOMER_PASSWORD;
        return jwt.response(save(c));
    }

    @PostMapping("/forgot-password/send-otp")
    public OtpSent sendReset(@Valid @RequestBody OtpSend r, HttpServletRequest req) {
        String phone = OtpService.normalized(r.phone());
        Customer c = recoverable(phone);
        return otp.send(phone, req.getRemoteAddr(), c == null ? "reset:none" : scope("reset", c), c != null);
    }

    @PostMapping("/forgot-password/verify-otp")
    public Grant verifyReset(@Valid @RequestBody OtpVerify r) {
        String phone = OtpService.normalized(r.phone());
        Customer c = recoverable(phone);
        if (c == null) throw invalid();
        return new Grant(otp.verify(phone, r.challengeId(), r.otp(), scope("reset", c)));
    }

    @Transactional
    @PostMapping("/forgot-password/reset")
    public void reset(@Valid @RequestBody Reset r) {
        String phone = OtpService.normalized(r.phone());
        Customer found = recoverable(phone);
        if (found == null) throw invalid();
        Customer c = lock(found);
        if (!phone.equals(c.phone) || !c.phoneVerified || !"CUSTOMER".equals(c.role) || (c.authProvider != AuthProvider.OTP && c.authProvider != AuthProvider.CUSTOMER_PASSWORD)) throw invalid();
        String hashed = hash(r.password(), r.confirmPassword());
        otp.consume(phone, scope("reset", c), r.verificationToken());
        c.passwordHash = hashed;
        c.authProvider = AuthProvider.CUSTOMER_PASSWORD;
        c.tokenVersion++;
        save(c);
    }

    @PostMapping("/change-password/send-otp")
    public OtpSent sendChange(@Valid @RequestBody Current r, Authentication a, HttpServletRequest req) {
        Customer c = current(a, AuthProvider.CUSTOMER_PASSWORD);
        checkCurrent(c, r.currentPassword(), req);
        return otp.send(c.phone, req.getRemoteAddr(), scope("change", c), c.phoneVerified);
    }

    @PostMapping("/change-password/verify-otp")
    public Grant verifyChange(@Valid @RequestBody OtpVerify r, Authentication a) {
        Customer c = current(a, AuthProvider.CUSTOMER_PASSWORD);
        return new Grant(otp.verify(c.phone, r.challengeId(), r.otp(), scope("change", c)));
    }

    @Transactional
    @PostMapping("/change-password/complete")
    public void change(@Valid @RequestBody Change r, Authentication a) {
        Customer found = current(a, AuthProvider.CUSTOMER_PASSWORD);
        Customer c = lock(found);
        if (c.authProvider != AuthProvider.CUSTOMER_PASSWORD || !c.phoneVerified) throw invalid();
        String hashed = hash(r.password(), r.confirmPassword());
        otp.consume(c.phone, scope("change", c), r.verificationToken());
        c.passwordHash = hashed;
        c.tokenVersion++;
        save(c);
    }

    @PostMapping("/link-phone/send-otp")
    public OtpSent linkSend(@Valid @RequestBody LinkSend r, Authentication a, HttpServletRequest req) {
        Customer c = current(a, AuthProvider.LEGACY_PASSWORD);
        checkCurrent(c, r.currentPassword(), req);
        String phone = OtpService.normalized(r.phone());
        return otp.send(phone, req.getRemoteAddr(), scope("link", c), users.findAllByPhone(phone).stream().allMatch(u -> u.id.equals(c.id)));
    }

    @PostMapping("/link-phone/verify-otp")
    public Grant linkVerify(@Valid @RequestBody OtpVerify r, Authentication a) {
        Customer c = current(a, AuthProvider.LEGACY_PASSWORD);
        return new Grant(otp.verify(OtpService.normalized(r.phone()), r.challengeId(), r.otp(), scope("link", c)));
    }

    @Transactional
    @PostMapping("/link-phone/complete")
    public AuthResponse link(@Valid @RequestBody LinkComplete r, Authentication a) {
        Customer c = lock(current(a, AuthProvider.LEGACY_PASSWORD));
        if (c.authProvider != AuthProvider.LEGACY_PASSWORD) throw invalid();
        String phone = OtpService.normalized(r.phone());
        otp.consume(phone, scope("link", c), r.verificationToken());
        c.phone = phone;
        c.phoneVerified = true;
        c.authProvider = AuthProvider.CUSTOMER_PASSWORD;
        c.tokenVersion++;
        return jwt.response(save(c));
    }
}
