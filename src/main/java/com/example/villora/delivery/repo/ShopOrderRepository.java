package com.example.villora.delivery.repo;

import com.example.villora.delivery.model.ShopOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
    List<ShopOrder> findByOwnerEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<ShopOrder> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    List<ShopOrder> findByOrderCodeOrderByCreatedAtAsc(String orderCode);
}
