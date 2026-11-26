package com.pmbakery.repo;

import com.pmbakery.model.BakeryOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface OrderRepository extends JpaRepository<BakeryOrder, Long> {
    Optional<BakeryOrder> findByOrderNumberAndPhone(String orderNumber, String phone);
    List<BakeryOrder> findTop100ByOrderByCreatedAtDesc();
    List<BakeryOrder> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
}
