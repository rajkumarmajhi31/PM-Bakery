package com.pmbakery.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "customers", uniqueConstraints = {
    @UniqueConstraint(columnNames = "email"), @UniqueConstraint(name = "uk_customer_phone", columnNames = "phone")
}) public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(nullable = false)
    public String name;
    @Column(unique = true)
    public String email;
    @JsonIgnore
    public String passwordHash;
    public String phone;
    @Column(nullable = false)
    public boolean phoneVerified = false;
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "auth_provider", nullable = false, length = 32)
    public AuthProvider authProvider = AuthProvider.OTP;
    @Column(nullable = false)
    public String role = "CUSTOMER";
    @Column(nullable = false)
    public long tokenVersion = 0;

    public Customer() {
    }
}
