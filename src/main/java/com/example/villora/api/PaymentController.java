
package com.example.villora.api;

import com.example.villora.model.*;
import com.example.villora.repo.*;
import com.example.villora.service.OrderService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = {
    "https://villora-venuprakash.vercel.app"
})
public class PaymentController {

    private final PaymentRepository payments;
    private final PaymentSettingsRepository settings;
    private final OrderService orderService;

    @Value("${app.admin-api-key:}")
    private String adminKey;

    public PaymentController(
            PaymentRepository payments,
            PaymentSettingsRepository settings,
            OrderService orderService) {

        this.payments = payments;
        this.settings = settings;
        this.orderService = orderService;
    }

    public record CreatePaymentRequest(
        @NotBlank String orderCode,
        @NotBlank String customerName,
        @Email @NotBlank String customerEmail,
        @NotBlank String ownerName,
        @Email @NotBlank String ownerEmail,
        @NotBlank String ownerUpiId,
        @NotNull @DecimalMin("1.00") BigDecimal orderAmount,
        @NotBlank String customerTransactionId
    ) {}

    public record SettingsRequest(
        @NotBlank String adminUpiId,
        String adminQrImage,
        String payeeName
    ) {}

    public record PayoutRequest(
        @NotBlank String transactionId
    ) {}

    // ADMIN AUTHENTICATION

    private void requireAdmin(String key) {

        if (key == null || key.isBlank() ||
            adminKey == null || adminKey.isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Admin authentication failed"
            );
        }

        byte[] suppliedKey =
            key.trim().getBytes(StandardCharsets.UTF_8);

        byte[] configuredKey =
            adminKey.trim().getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(
                suppliedKey,
                configuredKey)) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid admin key"
            );
        }
    }

    // FIND PAYMENT

    private Payment getPayment(Long id) {

        return payments.findById(id).orElseThrow(() ->
            new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Payment not found"
            )
        );
    }

    // PAYMENT SETTINGS

    @GetMapping("/payment-settings")
    public PaymentSettings getSettings() {

        return settings.findById(1L)
            .orElseGet(() -> settings.save(new PaymentSettings()));
    }

    @PutMapping("/admin/payment-settings")
    public PaymentSettings updateSettings(
            @RequestHeader(
                value = "X-Admin-Key",
                required = false
            ) String key,
            @Valid @RequestBody SettingsRequest request) {

        requireAdmin(key);

        PaymentSettings s = getSettings();

        s.setAdminUpiId(request.adminUpiId().trim());

        s.setAdminQrImage(
            request.adminQrImage() == null
                ? ""
                : request.adminQrImage()
        );

        s.setPayeeName(
            request.payeeName() == null ||
            request.payeeName().isBlank()
                ? "VILORA Admin"
                : request.payeeName().trim()
        );

        return settings.save(s);
    }

    // CREATE CUSTOMER PAYMENT

    @PostMapping({
        "/payments",
        "/payments/create-order"
    })
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Payment create(
            @Valid @RequestBody CreatePaymentRequest request) {

        String orderCode = request.orderCode().trim();

        String customerEmail =
            request.customerEmail().trim().toLowerCase(Locale.ROOT);

        String ownerEmail =
            request.ownerEmail().trim().toLowerCase(Locale.ROOT);

        BigDecimal amount =
            request.orderAmount().setScale(
                2,
                RoundingMode.HALF_UP
            );

        orderService.validatePaymentForOrder(
            orderCode,
            customerEmail,
            ownerEmail,
            amount
        );

        var existingPayment =
            payments.findByOrderCodeAndOwnerEmailIgnoreCase(
                orderCode,
                ownerEmail
            );

        if (existingPayment.isPresent()) {

            Payment existing = existingPayment.get();

            if (existing.getCustomerTransactionId() != null &&
                existing.getCustomerTransactionId()
                    .equalsIgnoreCase(
                        request.customerTransactionId().trim()
                    )) {

                return existing;
            }

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "A different payment reference is already submitted for this owner and order"
            );
        }

        Payment p = new Payment();

        p.setOrderCode(orderCode);
        p.setCustomerName(request.customerName().trim());
        p.setCustomerEmail(customerEmail);
        p.setOwnerName(request.ownerName().trim());
        p.setOwnerEmail(ownerEmail);
        p.setOwnerUpiId(request.ownerUpiId().trim());

        // Original order amount.
        p.setOrderAmount(amount);

        // Owner receives original order amount.
        p.setOwnerAmount(amount);

        p.setCustomerTransactionId(
            request.customerTransactionId().trim()
        );

        p.setPaymentStatus("PENDING");
        p.setSplitStatus("PENDING");

        p.setStatus(
            PaymentStatus.WAITING_ADMIN_VERIFICATION
        );

        return payments.save(p);
    }

    // VALIDATION ERRORS

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<List<String>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        List<String> errors =
            ex.getBindingResult().getFieldErrors().stream()
                .map(error ->
                    error.getField() + ": " +
                    error.getDefaultMessage()
                )
                .toList();

        return ResponseEntity.badRequest().body(errors);
    }

    // ADMIN: VIEW ALL PAYMENTS

    @GetMapping("/admin/payments")
    public List<Payment> adminPayments(
            @RequestHeader(
                value = "X-Admin-Key",
                required = false
            ) String key) {

        requireAdmin(key);

        return payments.findAllByOrderByCreatedAtDesc();
    }

    // ADMIN: VERIFY CUSTOMER PAYMENT

    @Transactional
    @PostMapping("/admin/payments/{id}/verify")
    public Payment verifyCustomerPayment(
            @RequestHeader(
                value = "X-Admin-Key",
                required = false
            ) String key,
            @PathVariable Long id) {

        requireAdmin(key);

        Payment p = getPayment(id);

        if (p.getStatus() !=
            PaymentStatus.WAITING_ADMIN_VERIFICATION) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Payment is not awaiting verification"
            );
        }

        p.setPaymentStatus("PAID");
        p.setStatus(PaymentStatus.ORDER_CONFIRMED);

        Payment saved = payments.save(p);

        List<Payment> orderPayments =
            payments.findByOrderCodeOrderByCreatedAtAsc(
                p.getOrderCode()
            );

        Set<String> expectedOwners =
            orderService.getOwnerEmailsForOrder(
                p.getOrderCode()
            );

        boolean everyOwnerPaid =
            !expectedOwners.isEmpty() &&
            expectedOwners.stream().allMatch(ownerEmail ->
                orderPayments.stream().anyMatch(row ->
                    row.getOwnerEmail() != null &&
                    row.getOwnerEmail().equalsIgnoreCase(ownerEmail) &&
                    "PAID".equalsIgnoreCase(row.getPaymentStatus())
                )
            );

        if (everyOwnerPaid) {
            orderService.confirmOrderByCode(p.getOrderCode());
        }

        return saved;
    }

    // OWNER: MARK DELIVERED

    @Transactional
    @PostMapping("/owner/payments/{id}/delivered")
    public Payment delivered(
            @PathVariable Long id,
            @RequestParam @Email String ownerEmail) {

        Payment p = getPayment(id);

        if (p.getOwnerEmail() == null ||
            !p.getOwnerEmail().equalsIgnoreCase(ownerEmail.trim())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Owner email does not match this payment"
            );
        }

        if (p.getStatus() != PaymentStatus.ORDER_CONFIRMED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Order must be confirmed first"
            );
        }

        p.setStatus(PaymentStatus.OWNER_DELIVERED);

        Payment saved = payments.save(p);

        orderService.markOwnerOrdersDeliveredByCode(
            p.getOrderCode(),
            ownerEmail.trim()
        );

        return saved;
    }

    // CUSTOMER: CONFIRM ORDER RECEIVED

    @Transactional
    @PostMapping("/customer/payments/{id}/received")
    public Payment received(
            @PathVariable Long id,
            @RequestParam @Email String email) {

        Payment p = getPayment(id);

        if (email == null ||
            p.getCustomerEmail() == null ||
            !p.getCustomerEmail().equalsIgnoreCase(email.trim())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Customer email does not match"
            );
        }

        boolean deliveredOrPaid =
            p.getStatus() == PaymentStatus.OWNER_DELIVERED ||
            p.getStatus() == PaymentStatus.OWNER_PAID ||
            p.getStatus() == PaymentStatus.OWNER_MONEY_RECEIVED;

        if (!deliveredOrPaid) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Owner must mark the order delivered first"
            );
        }

        if (p.getStatus() == PaymentStatus.OWNER_DELIVERED) {
            p.setStatus(PaymentStatus.CUSTOMER_RECEIVED);
        }

        Payment saved = payments.save(p);

        List<Payment> allocations =
            payments.findByOrderCodeOrderByCreatedAtAsc(
                p.getOrderCode()
            );

        boolean allReceivedOrPaid =
            !allocations.isEmpty() &&
            allocations.stream().allMatch(row ->
                row.getStatus() == PaymentStatus.CUSTOMER_RECEIVED ||
                row.getStatus() == PaymentStatus.OWNER_PAID ||
                row.getStatus() == PaymentStatus.OWNER_MONEY_RECEIVED
            );

        if (allReceivedOrPaid) {
            orderService.markOrderDeliveredByCode(p.getOrderCode());
        }

        return saved;
    }

    // ADMIN: PAY OWNER

    @Transactional
    @PostMapping("/admin/payments/{id}/payout")
    public Payment payout(
            @RequestHeader(
                value = "X-Admin-Key",
                required = false
            ) String key,
            @PathVariable Long id,
            @Valid @RequestBody PayoutRequest request) {

        requireAdmin(key);

        Payment p = getPayment(id);

        if (p.getStatus() != PaymentStatus.OWNER_DELIVERED) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Owner must deliver this order before admin payout"
            );
        }

        if (p.getOwnerEmail() == null ||
            p.getOwnerEmail().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Owner email is missing for this order"
            );
        }

        if (p.getOwnerUpiId() == null ||
            p.getOwnerUpiId().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Owner UPI ID is missing for this order"
            );
        }

        if (p.getOwnerAmount() == null ||
            p.getOwnerAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Owner payout amount is invalid"
            );
        }

        if (p.getOwnerPayoutTransactionId() != null &&
            !p.getOwnerPayoutTransactionId().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Payout has already been recorded"
            );
        }

        p.setOwnerPayoutTransactionId(
            request.transactionId().trim()
        );

        p.setSplitStatus("COMPLETED");
        p.setStatus(PaymentStatus.OWNER_PAID);

        return payments.save(p);
    }

    // OWNER: CONFIRM MONEY RECEIVED

    @Transactional
    @PostMapping("/owner/payments/{id}/money-received")
    public Payment ownerMoneyReceived(
            @PathVariable Long id,
            @RequestParam @Email String ownerEmail) {

        Payment p = getPayment(id);

        if (p.getOwnerEmail() == null ||
            !p.getOwnerEmail().equalsIgnoreCase(ownerEmail.trim())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Owner email does not match this payment"
            );
        }

        if (p.getStatus() != PaymentStatus.OWNER_PAID) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Admin must record the owner payout before you confirm money received"
            );
        }

        p.setStatus(PaymentStatus.OWNER_MONEY_RECEIVED);

        return payments.save(p);
    }

    // OWNER: VIEW PAYMENTS

    @GetMapping("/owner/payments")
    public List<Payment> ownerPayments(
            @RequestParam @Email String ownerEmail) {

        return payments.findByOwnerEmailIgnoreCaseOrderByCreatedAtDesc(
            ownerEmail.trim()
        );
    }

    // CUSTOMER: VIEW PAYMENTS

    @GetMapping("/customer/payments")
    public List<Payment> customerPayments(
            @RequestParam @Email String email) {

        return payments.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(
            email.trim()
        );
    }
}
