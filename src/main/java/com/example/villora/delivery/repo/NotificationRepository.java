package com.example.villora.delivery.repo;
import com.example.villora.delivery.model.CustomerNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface NotificationRepository extends JpaRepository<CustomerNotification,Long>{
 List<CustomerNotification> findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(String email);
}
