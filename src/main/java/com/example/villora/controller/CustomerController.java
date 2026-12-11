
package com.example.villora.controller;

import com.example.villora.dto.CustomerRegisterRequest;
import com.example.villora.dto.CustomerUpdateRequest;
import com.example.villora.entity.Customer;
import com.example.villora.service.CustomerService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/customers")
@CrossOrigin(origins = {
        "http://localhost:3000",
        "http://localhost:5173"
})
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // REGISTER

    @PostMapping(value = "/register", consumes = "multipart/form-data")
    public ResponseEntity<?> registerCustomer(
            @RequestPart("customer") CustomerRegisterRequest request,
            @RequestPart(value = "photo", required = false)
            MultipartFile photo) {

        try {
            Customer customer =
                    customerService.registerCustomer(request, photo);

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(customerResponse(customer));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body(Map.of("message", "Registration failed."));
        }
    }

    // SEARCH CUSTOMER BY EMAIL

    @GetMapping("/by-email")
    public ResponseEntity<?> getCustomerByEmail(
            @RequestParam String email) {

        try {
            Customer customer =
                    customerService.getCustomerByEmail(email);

            return ResponseEntity.ok(customerResponse(customer));

        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET CUSTOMER BY ID

    @GetMapping("/{id}")
    public ResponseEntity<?> getCustomerById(
            @PathVariable Long id) {

        try {
            return ResponseEntity.ok(
                    customerResponse(
                            customerService.getCustomerProfile(id)
                    )
            );

        } catch (RuntimeException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET ALL CUSTOMERS

    @GetMapping("/all")
    public ResponseEntity<?> getAllCustomers() {

        List<Map<String, Object>> customers =
                customerService.getAllCustomers()
                        .stream()
                        .map(this::customerResponse)
                        .toList();

        return ResponseEntity.ok(customers);
    }

    // UPDATE CUSTOMER

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    public ResponseEntity<?> updateCustomer(
            @PathVariable Long id,
            @ModelAttribute CustomerUpdateRequest request,
            @RequestParam(value = "photo", required = false)
            MultipartFile photo) {

        try {
            Customer customer =
                    customerService.updateCustomer(id, request, photo);

            return ResponseEntity.ok(customerResponse(customer));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500)
                    .body(Map.of("message", "Profile update failed."));
        }
    }

    // CHANGE PASSWORD

    @PutMapping("/{id}/change-password")
    public ResponseEntity<?> changePassword(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {

        try {
            customerService.changeCustomerPassword(
                    id,
                    body.get("currentPassword"),
                    body.get("newPassword")
            );

            return ResponseEntity.ok(
                    Map.of("message", "Password changed successfully.")
            );

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // SAFE CUSTOMER RESPONSE - NO PASSWORD

    private Map<String, Object> customerResponse(Customer customer) {

        Map<String, Object> data = new HashMap<>();

        data.put("id", customer.getId());
        data.put("fullName", customer.getFullName());
        data.put("email", customer.getEmail());
        data.put("phone", customer.getPhone());
        data.put("address", customer.getAddress());
        data.put("latitude", customer.getLatitude());
        data.put("longitude", customer.getLongitude());
        data.put("photoUrl", customer.getPhotoUrl());
        data.put("createdAt", customer.getCreatedAt());

        return data;
    }
}
