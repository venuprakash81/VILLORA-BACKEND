
package com.example.villora.controller;

import com.example.villora.dto.CustomerLoginRequest;
import com.example.villora.entity.Customer;
import com.example.villora.service.CustomerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = "https://villora-venuprakash.vercel.app")
public class CustomerLoginController {

    private final CustomerService customerService;

    public CustomerLoginController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody CustomerLoginRequest request) {

        try {
            Customer customer = customerService.loginCustomer(
                    request.getEmail(),
                    request.getPassword()
            );

            Map<String, Object> response = new HashMap<>();

            response.put("message", "Login successful");
            response.put("customerId", customer.getId());
            response.put("fullName", customer.getFullName());
            response.put("email", customer.getEmail());
            response.put("phone", customer.getPhone());
            response.put("address", customer.getAddress());
            response.put("photoUrl", customer.getPhotoUrl());

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {

            Map<String, String> error = new HashMap<>();
            error.put("message", e.getMessage());

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(error);
        }
    }
}
