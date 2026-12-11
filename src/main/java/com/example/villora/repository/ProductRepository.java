
package com.example.villora.repository;

import com.example.villora.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByOwnerId(Long ownerId);

    List<Product> findByOwnerEmail(String ownerEmail);
}
