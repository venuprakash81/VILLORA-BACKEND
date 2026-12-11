
package com.example.villora.controller;

import com.example.villora.entity.Owner;
import com.example.villora.repository.OwnerRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/owners")
@CrossOrigin(origins = "*")
public class OwnerDashboardController {

    private final OwnerRepository ownerRepository;

    public OwnerDashboardController(OwnerRepository ownerRepository) {
        this.ownerRepository = ownerRepository;
    }

    @GetMapping("/{ownerId}/dashboard")
    public ResponseEntity<?> getOwnerDashboard(
            @PathVariable Long ownerId) {

        return ownerRepository.findById(ownerId)
                .map(owner -> {
                    Map<String, Object> result = new HashMap<>();

                    result.put("ownerId", owner.getId());
                    result.put("ownerName", owner.getOwnerName());
                    result.put("shopName", owner.getShopName());
                    result.put("email", owner.getEmail());
                    result.put("mobile", owner.getMobile());
                    result.put("shopAddress", owner.getShopAddress());
                    result.put("profileImage", owner.getProfileImage());

                    result.put("newOrders", 0);
                    result.put("preparingOrders", 0);
                    result.put("outForDelivery", 0);
                    result.put("deliveredToday", 0);
                    result.put("todaySales", 0);

                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
