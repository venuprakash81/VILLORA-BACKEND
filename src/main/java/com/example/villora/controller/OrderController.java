
package com.example.villora.controller;

import com.example.villora.dto.CreateOrderRequest;
import com.example.villora.entity.CustomerOrder;
import com.example.villora.service.OrderService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
            CustomerOrder order =
                    orderService.createOrder(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(order);

        } catch (RuntimeException e) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET ALL ORDERS OF PARTICULAR CUSTOMER
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<?> getCustomerOrders(
            @PathVariable Long customerId) {

        try {
            List<CustomerOrder> orders =
                    orderService.getCustomerOrders(customerId);

            return ResponseEntity.ok(orders);

        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // GET PARTICULAR ORDER DETAILS
    @GetMapping("/{orderId}/customer/{customerId}")
    public ResponseEntity<?> getOrderDetails(
            @PathVariable Long orderId,
            @PathVariable Long customerId) {

        try {
            CustomerOrder order =
                    orderService.getOrderDetails(
                        orderId,
                        customerId
                    );

            return ResponseEntity.ok(order);

        } catch (RuntimeException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // CANCEL ORDER
    @PutMapping("/{orderId}/customer/{customerId}/cancel")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long orderId,
            @PathVariable Long customerId) {

        try {
            CustomerOrder order =
                    orderService.cancelOrder(
                        orderId,
                        customerId
                    );

            return ResponseEntity.ok(order);

        } catch (RuntimeException e) {
            return ResponseEntity
                    .badRequest()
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

    } catch (RuntimeException e) {
        return ResponseEntity
                .badRequest()
                .body(Map.of("message", e.getMessage()));
    }
}

}
