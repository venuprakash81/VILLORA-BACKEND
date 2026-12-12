
package com.example.villora.repository;

import com.example.villora.entity.CustomerOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findByCustomer_IdOrderByOrderDateDesc(Long customerId);

    Optional<CustomerOrder> findByIdAndCustomer_Id(
            Long orderId,
            Long customerId
    );

    Optional<CustomerOrder> findByOrderCode(String orderCode);
}
