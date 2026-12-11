
package com.example.villora.service;

import com.example.villora.dto.CreateOrderRequest;
import com.example.villora.dto.OrderItemRequest;
import com.example.villora.entity.Customer;
import com.example.villora.entity.CustomerOrder;
import com.example.villora.entity.OrderItem;
import com.example.villora.entity.Product;
import com.example.villora.repository.CustomerRepository;
import com.example.villora.repository.OrderRepository;
import com.example.villora.repository.ProductRepository;
import com.example.villora.delivery.model.ShopOrder;
import com.example.villora.delivery.model.OrderStatus;
import com.example.villora.delivery.model.CustomerNotification;
import com.example.villora.delivery.repo.ShopOrderRepository;
import com.example.villora.delivery.repo.NotificationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final ShopOrderRepository shopOrderRepository;
    private final NotificationRepository notificationRepository;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            ProductRepository productRepository,
            ShopOrderRepository shopOrderRepository,
            NotificationRepository notificationRepository) {

        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.productRepository = productRepository;
        this.shopOrderRepository = shopOrderRepository;
        this.notificationRepository = notificationRepository;
    }

    // -----------------------------------------------------
    // CREATE CUSTOMER ORDER
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder createOrder(CreateOrderRequest request) {

        if (request.getCustomerId() == null) {
            throw new IllegalArgumentException(
                "Please log in before placing an order"
            );
        }

        if (request.getItems() == null ||
                request.getItems().isEmpty()) {
            throw new IllegalArgumentException(
                "Order items cannot be empty"
            );
        }

        Customer customer = customerRepository
            .findById(request.getCustomerId())
            .orElseThrow(() ->
                new IllegalArgumentException("Customer not found")
            );

        if (request.getShippingAddress() == null ||
                request.getShippingAddress().isBlank()) {
            throw new IllegalArgumentException(
                "Shipping address is required"
            );
        }

        CustomerOrder order = new CustomerOrder();

        order.setOrderCode(generateOrderCode());
        order.setCustomer(customer);
        order.setShippingAddress(
            request.getShippingAddress().trim()
        );
        order.setStatus("NEW");
        order.setPaymentStatus("PENDING");

        String method = request.getPaymentMethod();

        order.setPaymentMethod(
            method == null || method.isBlank()
                ? "UPI"
                : method.trim().toUpperCase(Locale.ROOT)
        );

        BigDecimal total = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.getItems()) {

            if (itemRequest.getProductId() == null ||
                    itemRequest.getQuantity() == null ||
                    itemRequest.getQuantity() <= 0) {
                throw new IllegalArgumentException(
                    "Invalid order item"
                );
            }

            Product product = productRepository
                .findById(itemRequest.getProductId())
                .orElseThrow(() ->
                    new IllegalArgumentException("Product not found")
                );

            int quantity = itemRequest.getQuantity();

            if (product.getStock() == null ||
                    product.getStock() < quantity) {
                throw new IllegalArgumentException(
                    "Insufficient stock for " +
                    product.getProductName()
                );
            }

            if (product.getPrice() == null ||
                    product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                    "Invalid product price"
                );
            }

            OrderItem item = new OrderItem();

            item.setProductId(product.getId());
            item.setProductName(product.getProductName());
            item.setImageUrl(product.getImageUrl());
            item.setShopName(product.getShopName());
            item.setQuantity(quantity);
            item.setPrice(product.getPrice());
            item.setUnit(product.getUnit());

            if (product.getOwner() != null) {
                item.setOwnerId(product.getOwner().getId());
                item.setOwnerEmail(product.getOwner().getEmail());
            } else {
                item.setOwnerEmail(product.getOwnerEmail());
            }

            order.addItem(item);

            BigDecimal itemTotal = product.getPrice()
                .multiply(BigDecimal.valueOf(quantity));

            total = total.add(itemTotal);

            product.setStock(product.getStock() - quantity);
            productRepository.save(product);
        }

        order.setTotalAmount(
            total.setScale(2, RoundingMode.HALF_UP)
        );

        CustomerOrder savedOrder = orderRepository.save(order);

        // Create owner-facing delivery records.
        for (OrderItem item : savedOrder.getItems()) {

            if (item.getOwnerEmail() == null ||
                    item.getOwnerEmail().isBlank()) {
                throw new IllegalArgumentException(
                    "A product is missing its registered shop owner email"
                );
            }

            ShopOrder shopOrder = new ShopOrder();

            shopOrder.setOrderCode(savedOrder.getOrderCode());
            shopOrder.setOwnerEmail(item.getOwnerEmail().trim());

            shopOrder.setOwnerName(
                item.getShopName() == null
                    ? "Local Shop"
                    : item.getShopName()
            );

            shopOrder.setCustomerEmail(customer.getEmail());
            shopOrder.setCustomerName(customer.getFullName());
            shopOrder.setProductName(item.getProductName());
            shopOrder.setQuantity(item.getQuantity());

            shopOrder.setTotalAmount(
                item.getPrice().multiply(
                    BigDecimal.valueOf(item.getQuantity())
                )
            );

            shopOrder.setDeliveryAddress(
                savedOrder.getShippingAddress()
            );

            shopOrder.setStatus(OrderStatus.PLACED);

            shopOrderRepository.save(shopOrder);
        }

        return savedOrder;
    }

    // -----------------------------------------------------
    // GENERATE ORDER CODE
    // -----------------------------------------------------

    private String generateOrderCode() {

        return "VIL-" +
            System.currentTimeMillis() +
            "-" +
            UUID.randomUUID()
                .toString()
                .substring(0, 6)
                .toUpperCase(Locale.ROOT);
    }

    // -----------------------------------------------------
    // CUSTOMER ORDERS
    // -----------------------------------------------------

    @Transactional(readOnly = true)
    public List<CustomerOrder> getCustomerOrders(Long customerId) {

        if (!customerRepository.existsById(customerId)) {
            throw new IllegalArgumentException("Customer not found");
        }

        return orderRepository
            .findByCustomer_IdOrderByOrderDateDesc(customerId);
    }

    @Transactional(readOnly = true)
    public CustomerOrder getOrderDetails(
            Long orderId,
            Long customerId) {

        return orderRepository
            .findByIdAndCustomer_Id(orderId, customerId)
            .orElseThrow(() ->
                new IllegalArgumentException("Order not found")
            );
    }

    // -----------------------------------------------------
    // CANCEL ORDER
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder cancelOrder(
            Long orderId,
            Long customerId) {

        CustomerOrder order = orderRepository
            .findByIdAndCustomer_Id(orderId, customerId)
            .orElseThrow(() ->
                new IllegalArgumentException("Order not found")
            );

        if (!"NEW".equals(order.getStatus())) {
            throw new IllegalArgumentException(
                "Only new orders can be cancelled"
            );
        }

        for (OrderItem item : order.getItems()) {

            productRepository.findById(item.getProductId())
                .ifPresent(product -> {
                    product.setStock(
                        product.getStock() + item.getQuantity()
                    );
                    productRepository.save(product);
                });
        }

        order.setStatus("CANCELLED");

        CustomerOrder saved = orderRepository.save(order);

        for (ShopOrder shopOrder :
                shopOrderRepository
                    .findByOrderCodeOrderByCreatedAtAsc(
                        order.getOrderCode()
                    )) {

            if (shopOrder.getStatus() != OrderStatus.DELIVERED) {

                shopOrder.setStatus(OrderStatus.REJECTED);
                shopOrderRepository.save(shopOrder);

                notificationRepository.save(
                    new CustomerNotification(
                        shopOrder.getId(),
                        shopOrder.getCustomerEmail(),
                        "Your order " +
                            shopOrder.getOrderCode() +
                            " was cancelled."
                    )
                );
            }
        }

        return saved;
    }

    // -----------------------------------------------------
    // REJECT ORDER
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder rejectOrderByCode(String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
                )
            );

        return cancelOrder(
            order.getId(),
            order.getCustomer().getId()
        );
    }

    // -----------------------------------------------------
    // VALIDATE PAYMENT AND GET OWNER SUBTOTAL
    // -----------------------------------------------------

    @Transactional(readOnly = true)
    public BigDecimal validatePaymentForOrder(
            String orderCode,
            String customerEmail,
            String ownerEmail,
            BigDecimal requestedAmount) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order code was not found. Place the order before paying."
                )
            );

        if (order.getCustomer() == null ||
                order.getCustomer().getEmail() == null ||
                !order.getCustomer().getEmail()
                    .trim()
                    .equalsIgnoreCase(customerEmail.trim())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Customer email does not match this order"
            );
        }

        if (ownerEmail == null || ownerEmail.isBlank()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Owner email is required"
            );
        }

        String normalizedOwnerEmail =
            ownerEmail.trim().toLowerCase(Locale.ROOT);

        BigDecimal ownerTotal = order.getItems().stream()
            .filter(item ->
                item.getOwnerEmail() != null &&
                item.getOwnerEmail()
                    .trim()
                    .equalsIgnoreCase(normalizedOwnerEmail)
            )
            .map(item ->
                item.getPrice().multiply(
                    BigDecimal.valueOf(item.getQuantity())
                )
            )
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        if (ownerTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "This owner does not belong to the order"
            );
        }

        if (!"NEW".equals(order.getStatus()) &&
                !"ACCEPTED".equals(order.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "This order can no longer accept payment"
            );
        }

        /*
         * The database owner subtotal is authoritative.
         * The requested amount is not used to calculate
         * the payment total.
         *
         * Reject a mismatch rather than silently accepting
         * a different amount from the frontend.
         */
        if (requestedAmount != null &&
                requestedAmount.setScale(2, RoundingMode.HALF_UP)
                    .compareTo(ownerTotal) != 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Payment amount mismatch. Expected owner subtotal: " +
                    ownerTotal
            );
        }

        return ownerTotal;
    }

    // -----------------------------------------------------
    // GET ALL OWNER EMAILS FOR AN ORDER
    // -----------------------------------------------------

    @Transactional(readOnly = true)
    public Set<String> getOwnerEmailsForOrder(String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
                )
            );

        Set<String> emails = new LinkedHashSet<>();

        for (OrderItem item : order.getItems()) {

            if (item.getOwnerEmail() != null &&
                    !item.getOwnerEmail().isBlank()) {

                emails.add(
                    item.getOwnerEmail()
                        .trim()
                        .toLowerCase(Locale.ROOT)
                );
            }
        }

        return emails;
    }

    // -----------------------------------------------------
    // CONFIRM ORDER AFTER PAYMENT
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder confirmOrderByCode(String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found for payment"
                )
            );

        if ("CANCELLED".equals(order.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cancelled orders cannot be confirmed"
            );
        }

        order.setStatus("ACCEPTED");
        order.setPaymentStatus("PAID");

        CustomerOrder saved = orderRepository.save(order);

        for (ShopOrder shopOrder :
                shopOrderRepository
                    .findByOrderCodeOrderByCreatedAtAsc(orderCode)) {

            if (shopOrder.getStatus() == OrderStatus.PLACED) {
                shopOrder.setStatus(OrderStatus.ACCEPTED);
                shopOrderRepository.save(shopOrder);
            }
        }

        return saved;
    }

    // -----------------------------------------------------
    // MARK ORDER OUT FOR DELIVERY
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder markOrderOutForDeliveryByCode(
            String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
                )
            );

        order.setStatus("OUT_FOR_DELIVERY");

        CustomerOrder saved = orderRepository.save(order);

        for (ShopOrder shopOrder :
                shopOrderRepository
                    .findByOrderCodeOrderByCreatedAtAsc(orderCode)) {

            if (shopOrder.getStatus() == OrderStatus.ACCEPTED) {
                shopOrder.setStatus(OrderStatus.DELIVERING);
                shopOrderRepository.save(shopOrder);
            }
        }

        return saved;
    }

    // -----------------------------------------------------
    // MARK ENTIRE ORDER DELIVERED
    // -----------------------------------------------------

    @Transactional
    public CustomerOrder markOrderDeliveredByCode(String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
                )
            );

        order.setStatus("DELIVERED");
        order.setPaymentStatus("PAID");

        CustomerOrder saved = orderRepository.save(order);

        for (ShopOrder shopOrder :
                shopOrderRepository
                    .findByOrderCodeOrderByCreatedAtAsc(orderCode)) {

            if (shopOrder.getStatus() != OrderStatus.REJECTED) {

                shopOrder.setStatus(OrderStatus.DELIVERED);
                shopOrderRepository.save(shopOrder);

                notificationRepository.save(
                    new CustomerNotification(
                        shopOrder.getId(),
                        shopOrder.getCustomerEmail(),
                        "Your order " +
                            shopOrder.getOrderCode() +
                            " has been delivered."
                    )
                );
            }
        }

        return saved;
    }

    // -----------------------------------------------------
    // MARK OWNER'S ORDERS DELIVERED
    // -----------------------------------------------------

    @Transactional
    public void markOwnerOrdersDeliveredByCode(
            String orderCode,
            String ownerEmail) {

        List<ShopOrder> shopOrders =
            shopOrderRepository
                .findByOrderCodeOrderByCreatedAtAsc(orderCode);

        for (ShopOrder shopOrder : shopOrders) {

            if (shopOrder.getOwnerEmail() != null &&
                    shopOrder.getOwnerEmail()
                        .equalsIgnoreCase(ownerEmail) &&
                    shopOrder.getStatus() != OrderStatus.REJECTED) {

                shopOrder.setStatus(OrderStatus.DELIVERED);
                shopOrderRepository.save(shopOrder);
            }
        }

        syncCustomerOrderStatusFromShopOrders(orderCode);
    }

    // -----------------------------------------------------
    // SYNC CUSTOMER ORDER STATUS
    // -----------------------------------------------------

    @Transactional
    public void syncCustomerOrderStatusFromShopOrders(
            String orderCode) {

        CustomerOrder order = orderRepository
            .findByOrderCode(orderCode)
            .orElse(null);

        if (order == null) {
            return;
        }

        List<ShopOrder> shopOrders =
            shopOrderRepository
                .findByOrderCodeOrderByCreatedAtAsc(orderCode);

        if (shopOrders.isEmpty()) {
            return;
        }

        boolean allDelivered = shopOrders.stream()
            .allMatch(item ->
                item.getStatus() == OrderStatus.DELIVERED
            );

        boolean allDispatched = shopOrders.stream()
            .allMatch(item ->
                item.getStatus() == OrderStatus.DELIVERING ||
                item.getStatus() == OrderStatus.DELIVERED
            );

        if (allDelivered) {
            order.setStatus("DELIVERED");
            order.setPaymentStatus("PAID");

        } else if (allDispatched) {
            order.setStatus("OUT_FOR_DELIVERY");
        }

        orderRepository.save(order);
    }
}
