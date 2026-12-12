
package com.example.villora.controller;

import com.example.villora.dto.CreateOrderRequest;
import com.example.villora.entity.CustomerOrder;
import com.example.villora.service.OrderService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@CrossOrigin(origins = {
        "https://villora-venuprakash.vercel.app"
})
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // CREATE ORDER

    @PostMapping("/create")
    public ResponseEntity<?> createOrder(
            @RequestBody CreateOrderRequest request) {

        try {
            return ResponseEntity.ok(
                    orderService.createOrder(request)
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET CUSTOMER ORDERS

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<CustomerOrder>> getCustomerOrders(
            @PathVariable Long customerId) {

        return ResponseEntity.ok(
                orderService.getCustomerOrders(customerId)
        );
    }

    // GET ORDER DETAILS

    @GetMapping("/{orderId}/customer/{customerId}")
    public ResponseEntity<?> getOrderDetails(
            @PathVariable Long orderId,
            @PathVariable Long customerId) {

        try {
            return ResponseEntity.ok(
                    orderService.getOrderDetails(orderId, customerId)
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // CANCEL ORDER

    @PutMapping("/{orderId}/customer/{customerId}/cancel")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long orderId,
            @PathVariable Long customerId) {

        try {
            return ResponseEntity.ok(
                    orderService.cancelOrder(orderId, customerId)
            );
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // CUSTOMER CONFIRMS ORDER RECEIVED

    @PutMapping("/{orderId}/customer/{customerId}/received")
    public ResponseEntity<?> confirmOrderReceived(
            @PathVariable Long orderId,
            @PathVariable Long customerId) {

        try {
            CustomerOrder order =
                    orderService.confirmOrderReceived(
                            orderId,
                            customerId
                    );

            return ResponseEntity.ok(order);

        } catch (ResponseStatusException e) {
            return ResponseEntity
                    .status(e.getStatusCode())
                    .body(Map.of("message", e.getReason()));

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }
}
