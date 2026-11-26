package com.pmbakery.service;

import com.pmbakery.dto.ApiDtos.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Duration;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service

public class OtpService {
    private final StringRedisTemplate redis;
    private final OtpSmsSender sms;
    private final SecureRandom random = new SecureRandom();
    @Value("${app.otp.hash-secret}") String secret;
    public OtpService(StringRedisTemplate redis, OtpSmsSender sms) {
        this.redis = redis;
        this.sms = sms;
    }

    public static String normalized(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[^0-9]", "");
        if (digits.length() == 10 && digits.matches("[6-9][0-9]{9}")) return "91" + digits;
        if (digits.length() == 12 && digits.matches("91[6-9][0-9]{9}")) return digits;
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a valid Indian mobile number");
    }

    private String digest(String id, String phone, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal((id + ":" + phone + ":" + code).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("OTP hashing failed", e);
        }
    }

    private long bump(String key, Duration expiry) {
        Long n = redis.execute(new DefaultRedisScript<Long>("local n=redis.call('INCR',KEYS[1]); if n==1 then redis.call('EXPIRE',KEYS[1],ARGV[1]) end; return n", Long.class), List.of(key), Long.toString(expiry.toSeconds()));
        return n == null ? Long.MAX_VALUE : n;
    }

    public void limit(String key, int max, Duration ttl) {
        if (bump("auth:v2:limit:" + key, ttl)> max) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many requests; try later");
    }

    public OtpSent send(String phone, String ip, String scope, boolean eligible) {
        limit("otp:ip:" + ip, 20, Duration.ofMinutes(10));
        limit("otp:phone:" + phone, 6, Duration.ofHours(1));
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent("auth:v2:cooldown:" + phone, "1", Duration.ofSeconds(60)))) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait before requesting another code");
        String id = UUID.randomUUID().toString(), code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        if (eligible) {
            String current = "auth:v2:current:" + scope + ":" + phone;
            redis.opsForValue().set("auth:v2:challenge:" + id, scope + ":" + phone + ":" + digest(id, phone, code), Duration.ofMinutes(5));
            redis.opsForValue().set(current, id, Duration.ofMinutes(5));
            sms.send(phone, code);
        }
        return new OtpSent(id, 300, 60, "If eligible, a verification code has been requested.");
    }

    public String verify(String phone, String id, String code, String scope) {
        if (!id.matches("[a-f0-9-]{36}") || !code.matches("[0-9]{6}")) throw invalid();
        String lua = "if redis.call('GET',KEYS[3])~=ARGV[2] then return 0 end; local v=redis.call('GET',KEYS[1]); if not v then return 0 end; if tonumber(redis.call('GET',KEYS[2]) or '0')>=5 then return 0 end; if v==ARGV[1] then redis.call('DEL',KEYS[1],KEYS[2],KEYS[3]); return 1 end; local n=redis.call('INCR',KEYS[2]); if n==1 then redis.call('EXPIRE',KEYS[2],300) end; return 0";
        Long result = redis.execute(new DefaultRedisScript<Long>(lua, Long.class), List.of("auth:v2:challenge:" + id, "auth:v2:attempts:" + id, "auth:v2:current:" + scope + ":" + phone), scope + ":" + phone + ":" + digest(id, phone, code), id);
        if (!Long.valueOf(1).equals(result)) throw invalid();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        redis.opsForValue().set("auth:v2:grant:" + digest("grant", scope, token), scope + ":" + phone, Duration.ofMinutes(5));
        return token;
    }

    public void consume(String phone, String scope, String token) {
        if (token == null || !token.matches("[a-f0-9]{64}")) throw invalid();
        Long result = redis.execute(new DefaultRedisScript<Long>("if redis.call('GET',KEYS[1])==ARGV[1] then redis.call('DEL',KEYS[1]); return 1 end; return 0", Long.class), List.of("auth:v2:grant:" + digest("grant", scope, token)), scope + ":" + phone);
        if (!Long.valueOf(1).equals(result)) throw invalid();
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired verification; request a new code");
    }
}
