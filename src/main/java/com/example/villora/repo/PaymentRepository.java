package com.example.villora.repo;

import com.example.villora.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findAllByOrderByCreatedAtDesc();
    List<Payment> findByOrderCodeOrderByCreatedAtAsc(String orderCode);
    List<Payment> findByOwnerEmailIgnoreCaseOrderByCreatedAtDesc(String ownerEmail);
    List<Payment> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    boolean existsByOrderCodeAndOwnerEmailIgnoreCase(String orderCode, String ownerEmail);
    java.util.Optional<Payment> findByOrderCodeAndOwnerEmailIgnoreCase(String orderCode, String ownerEmail);
}
