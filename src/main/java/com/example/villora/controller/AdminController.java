
package com.example.villora.controller;

import com.example.villora.entity.Admin;
import com.example.villora.service.AdminService;
import com.example.villora.repository.AdminRepository;
import com.example.villora.repository.CustomerRepository;
import com.example.villora.repository.OwnerRepository;
import com.example.villora.repository.ProductRepository;
import com.example.villora.repository.OrderRepository;
import com.example.villora.delivery.repo.ShopOrderRepository;
import com.example.villora.repo.PaymentRepository;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "https://villora-venuprakash.vercel.app")
public class AdminController {

    private final AdminService service;
    private final AdminRepository repository;

    private final CustomerRepository customerRepository;
    private final OwnerRepository ownerRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ShopOrderRepository shopOrderRepository;
    private final PaymentRepository paymentRepository;

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    public AdminController(
            AdminService service,
            AdminRepository repository,
            CustomerRepository customerRepository,
            OwnerRepository ownerRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            ShopOrderRepository shopOrderRepository,
            PaymentRepository paymentRepository) {

        this.service = service;
        this.repository = repository;
        this.customerRepository = customerRepository;
        this.ownerRepository = ownerRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.shopOrderRepository = shopOrderRepository;
        this.paymentRepository = paymentRepository;
    }

    // ADMIN REGISTRATION
    @PostMapping(
        value = "/register",
        consumes = "multipart/form-data"
    )
    public ResponseEntity<?> register(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String mobile,
            @RequestParam MultipartFile image) {

        try {
            Admin admin = service.register(
                    name, email, password, mobile, image
            );

            return ResponseEntity.ok(Map.of(
                    "message", "Admin registered successfully",
                    "id", admin.getId(),
                    "name", admin.getName(),
                    "email", admin.getEmail(),
                    "mobile", admin.getMobile(),
                    "image", admin.getImage()
            ));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // ADMIN LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> request) {

        try {
            String email = request.get("email");
            String password = request.get("password");

            if (email == null || password == null) {
                return ResponseEntity.badRequest().body(
                        Map.of(
                            "message",
                            "Email and password required"
                        )
                );
            }

            Admin admin = repository.findByEmail(email)
                    .orElseThrow(() ->
                            new RuntimeException("Admin not found")
                    );

            if (!encoder.matches(password, admin.getPassword())) {
                throw new RuntimeException("Invalid password");
            }

            return ResponseEntity.ok(Map.of(
                    "message", "Login successful",
                    "id", admin.getId(),
                    "name", admin.getName(),
                    "email", admin.getEmail(),
                    "mobile", admin.getMobile(),
                    "image", admin.getImage()
            ));

        } catch (Exception e) {
            return ResponseEntity.status(401).body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // ADMIN DASHBOARD - LIVE DATABASE COUNTS
    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Long>> dashboard() {

        Map<String, Long> counts = new LinkedHashMap<>();

        counts.put(
                "customers",
                customerRepository.count()
        );

        counts.put(
                "owners",
                ownerRepository.count()
        );

        counts.put(
                "products",
                productRepository.count()
        );

        // Customer-level orders from customer_orders
        counts.put(
                "orders",
                orderRepository.count()
        );

        // Individual shop orders from vilora_shop_orders
        counts.put(
                "shopOrders",
                shopOrderRepository.count()
        );

        // Payment records from vilora_payments
        counts.put(
                "payments",
                paymentRepository.count()
        );

        // No delivery-partner entity/repository exists in this ZIP.
        counts.put(
                "deliveryPartners",
                0L
        );

        return ResponseEntity.ok(counts);
    }
}
