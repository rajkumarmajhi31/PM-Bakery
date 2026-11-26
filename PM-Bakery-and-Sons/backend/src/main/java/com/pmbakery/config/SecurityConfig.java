package com.pmbakery.config;

import com.pmbakery.model.Customer;
import com.pmbakery.repo.CustomerRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.Authentication;
import com.pmbakery.dto.ApiDtos.AuthResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Value("${app.jwt-secret}")
    private String jwtSecret;
    @Value("${app.frontend-url}")
    private String frontendUrl;
    @Bean PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    public SecretKey signingKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String token(Customer c) {
        return Jwts.builder().subject("customer:" + c.id).claim("provider", c.authProvider.name()).claim("role", c.role).claim("ver", c.tokenVersion).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + 86400000L)).signWith(signingKey()).compact();
    }

    @Bean SecurityFilterChain security(HttpSecurity http, CustomerRepository users) throws Exception {
        var jwtFilter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
                String h = req.getHeader("Authorization");
                if (h != null && h.startsWith("Bearer ")) try {
                    var claims = Jwts.parser().verifyWith(signingKey()).build().parseSignedClaims(h.substring(7)).getPayload();
                    String subject = claims.getSubject();
                    if (subject != null && subject.startsWith("customer:")) {
                        Long id = Long.valueOf(subject.substring("customer:".length()));
                        users.findById(id).filter(u -> u.authProvider != null && u.authProvider.name().equals(claims.get("provider", String.class)) && claims.get("ver") instanceof Number && ((Number) claims.get("ver")).longValue() == u.tokenVersion && u.authProvider != com.pmbakery.model.AuthProvider.OTP).ifPresent(u -> {
                            var auth = new UsernamePasswordAuthenticationToken(u.id.toString(), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.role)));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
                    }
                } catch (Exception ignored) {
                }
                chain.doFilter(req, response);
            }
        };
        http.csrf(x -> x.disable()).cors(x -> {
        }).sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(a -> a.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll().requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
        .requestMatchers("/api/admin/**").hasRole("ADMIN")
        .requestMatchers("/api/auth/me", "/api/orders/mine", "/api/subscriptions/start", "/api/auth/change-password/**", "/api/auth/link-phone/**").authenticated()
        .requestMatchers("/api/auth/**", "/api/uploads/cake-reference/**", "/api/products/**", "/api/orders", "/api/orders/track", "/api/webhooks/razorpay", "/actuator/health").permitAll()
        .anyRequest().denyAll())
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    public AuthResponse response(Customer c) {
        return new AuthResponse(token(c), c.name, c.email, c.role, c.phone, c.phoneVerified, c.authProvider.name());
    }

    public static Optional<Customer> currentCustomer(CustomerRepository users, Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) return Optional.empty();
        try {
            return users.findById(Long.valueOf(auth.getName()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    @Bean CorsConfigurationSource corsSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(frontendUrl.split(",")));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var s = new UrlBasedCorsConfigurationSource();
        s.registerCorsConfiguration("/**", c);
        return s;
    }
}
