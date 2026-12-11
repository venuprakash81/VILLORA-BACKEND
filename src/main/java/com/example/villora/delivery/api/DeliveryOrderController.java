package com.example.villora.delivery.api;

import com.example.villora.delivery.model.*;
import com.example.villora.delivery.repo.*;
import com.example.villora.service.OrderService;
import com.example.villora.repo.PaymentRepository;
import com.example.villora.model.Payment;
import com.example.villora.model.PaymentStatus;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://localhost:3000"
})
public class DeliveryOrderController {

    private final ShopOrderRepository orders;
    private final NotificationRepository notifications;
    private final OrderService orderService;
    private final PaymentRepository payments;

    public DeliveryOrderController(ShopOrderRepository orders,
                                   NotificationRepository notifications,
                                   OrderService orderService,
                                   PaymentRepository payments) {
        this.orders = orders;
        this.notifications = notifications;
        this.orderService = orderService;
        this.payments = payments;
    }

    public record CreateOrder(
        @NotBlank String orderCode,
        @NotBlank String ownerEmail,
        @NotBlank String ownerName,
        @NotBlank String customerEmail,
        @NotBlank String customerName,
        @NotBlank String productName,
        @NotNull @Min(1) Integer quantity,
        @NotNull @DecimalMin("0.01") BigDecimal totalAmount,
        String deliveryAddress
    ) {}

    public record LocationUpdate(
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
        Double latitude,

        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
        Double longitude
    ) {}

    private ShopOrder get(Long id) {
        return orders.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Order not found"
            ));
    }

    // CREATE ORDER
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public ShopOrder create(@Valid @RequestBody CreateOrder r) {

        ShopOrder o = new ShopOrder();

        o.setOrderCode(r.orderCode());
        o.setOwnerEmail(r.ownerEmail());
        o.setOwnerName(r.ownerName());
        o.setCustomerEmail(r.customerEmail());
        o.setCustomerName(r.customerName());
        o.setProductName(r.productName());
        o.setQuantity(r.quantity());
        o.setTotalAmount(r.totalAmount());
        o.setDeliveryAddress(r.deliveryAddress());
        o.setStatus(OrderStatus.PLACED);

        return orders.save(o);
    }

    // OWNER ORDERS
    @GetMapping("/owner/orders")
    public List<ShopOrder> ownerOrders(@RequestParam @Email String email) {
        return orders.findByOwnerEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    // CUSTOMER ORDERS
    @GetMapping("/customer/orders")
    public List<ShopOrder> customerOrders(@RequestParam @Email String email) {
        return orders.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    // ACCEPT ORDER
    @PostMapping("/owner/orders/{id}/accept")
    public ShopOrder accept(
            @PathVariable Long id,
            @RequestParam @Email String email) {

        ShopOrder o = get(id);

        checkOwner(o, email);

        if (o.getStatus() != OrderStatus.PLACED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Order is not awaiting acceptance"
            );
        }

        o.setStatus(OrderStatus.ACCEPTED);
        orders.save(o);

        notifications.save(new CustomerNotification(
            o.getId(),
            o.getCustomerEmail(),
            "Your order " + o.getOrderCode()
                + " is accepted by " + o.getOwnerName() + "."
        ));

        return o;
    }

    // REJECT ORDER
    @PostMapping("/owner/orders/{id}/reject")
    public ShopOrder reject(
            @PathVariable Long id,
            @RequestParam @Email String email) {

        ShopOrder o = get(id);

        checkOwner(o, email);

        if (o.getStatus() != OrderStatus.PLACED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Order is not awaiting decision"
            );
        }

        o.setStatus(OrderStatus.REJECTED);
        orders.save(o);
        orderService.rejectOrderByCode(o.getOrderCode());

        notifications.save(new CustomerNotification(
            o.getId(),
            o.getCustomerEmail(),
            "Your order " + o.getOrderCode()
                + " was rejected by the shop."
        ));

        return o;
    }

    // START DELIVERY
    @PostMapping("/owner/orders/{id}/start-delivery")
    public ShopOrder start(
            @PathVariable Long id,
            @RequestParam @Email String email) {

        ShopOrder o = get(id);

        checkOwner(o, email);

        if (o.getStatus() != OrderStatus.ACCEPTED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Accept order before starting delivery"
            );
        }

        o.setStatus(OrderStatus.DELIVERING);
        ShopOrder saved = orders.save(o);
        orderService.syncCustomerOrderStatusFromShopOrders(saved.getOrderCode());
        return saved;
    }

    // UPDATE LIVE LOCATION
    @PostMapping("/owner/orders/{id}/location")
    public ShopOrder location(
            @PathVariable Long id,
            @RequestParam @Email String email,
            @Valid @RequestBody LocationUpdate r) {

        ShopOrder o = get(id);

        checkOwner(o, email);

        if (o.getStatus() != OrderStatus.DELIVERING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Delivery has not started"
            );
        }

        o.setLatitude(r.latitude());
        o.setLongitude(r.longitude());

        return orders.save(o);
    }

    // MARK DELIVERED
    @PostMapping("/owner/orders/{id}/delivered")
    public ShopOrder delivered(
            @PathVariable Long id,
            @RequestParam @Email String email) {

        ShopOrder o = get(id);

        checkOwner(o, email);

        if (o.getStatus() != OrderStatus.DELIVERING) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Start delivery first"
            );
        }

        o.setStatus(OrderStatus.DELIVERED);
        orders.save(o);

        boolean allOwnerItemsDelivered = orders.findByOrderCodeOrderByCreatedAtAsc(o.getOrderCode()).stream()
            .filter(item -> item.getOwnerEmail() != null && item.getOwnerEmail().equalsIgnoreCase(email))
            .allMatch(item -> item.getStatus() == OrderStatus.DELIVERED);
        if (allOwnerItemsDelivered) {
            payments.findByOrderCodeAndOwnerEmailIgnoreCase(o.getOrderCode(), email)
                .ifPresent(payment -> {
                    payment.setStatus(PaymentStatus.OWNER_DELIVERED);
                    payments.save(payment);
                });
        }
        orderService.syncCustomerOrderStatusFromShopOrders(o.getOrderCode());

        notifications.save(new CustomerNotification(
            o.getId(),
            o.getCustomerEmail(),
            "Your order " + o.getOrderCode() + " has been delivered."
        ));

        return o;
    }

    // CUSTOMER TRACKING
    @GetMapping("/orders/{id}/tracking")
    public ShopOrder tracking(
            @PathVariable Long id,
            @RequestParam @Email String customerEmail) {

        ShopOrder o = get(id);

        if (!o.getCustomerEmail().equalsIgnoreCase(customerEmail)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Not this customer's order"
            );
        }

        return o;
    }

    // CUSTOMER NOTIFICATIONS
    @GetMapping("/customer/notifications")
    public List<CustomerNotification> notifications(
            @RequestParam @Email String email) {

        return notifications.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email);
    }

    // OWNER VALIDATION
    private void checkOwner(ShopOrder order, String email) {

        if (!order.getOwnerEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Not this owner's order"
            );
        }
    }
}