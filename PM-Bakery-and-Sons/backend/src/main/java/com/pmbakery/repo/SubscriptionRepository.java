package com.pmbakery.repo;

import com.pmbakery.model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.*;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    Optional<Subscription> findByProviderSubscriptionId(String id);
    boolean existsByCustomerIdAndStatusAndActiveUntilAfter(Long customerId, String status, Instant moment);
    List<Subscription> findTop100ByOrderByCreatedAtDesc();
}
