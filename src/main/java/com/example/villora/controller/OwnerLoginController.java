
package com.example.villora.controller;

import com.example.villora.dto.LoginRequest;
import com.example.villora.entity.Owner;
import com.example.villora.service.OwnerService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/owners")
@CrossOrigin(origins = {
    "http://localhost:3000",
    "http://localhost:5173"
})
public class OwnerLoginController {

    private final OwnerService ownerService;

    public OwnerLoginController(OwnerService ownerService) {
        this.ownerService = ownerService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {

        try {
            Owner owner = ownerService.login(
                request.getEmail(),
                request.getMobile(),
                request.getPassword()
            );

            Map<String, Object> result = new HashMap<>();

            result.put("ownerId", owner.getId());
            result.put("ownerName", owner.getOwnerName());
            result.put("shopName", owner.getShopName());
            result.put("email", owner.getEmail());
            result.put("mobile", owner.getMobile());
            result.put("shopAddress", owner.getShopAddress());
            result.put("profileImage", owner.getProfileImage());

            return ResponseEntity.ok(result);

        } catch (RuntimeException e) {
            return ResponseEntity.status(401)
                .body(Map.of("message", "Invalid email or password"));
        }
    }
}
