
package com.example.villora.service;

import com.example.villora.dto.CustomerRegisterRequest;
import com.example.villora.dto.CustomerUpdateRequest;
import com.example.villora.entity.Customer;
import com.example.villora.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private static final Path UPLOAD_PATH =
            Paths.get("uploads/customer-photos")
                    .toAbsolutePath()
                    .normalize();

    private static final Set<String> ALLOWED_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of(".jpg", ".jpeg", ".png", ".webp");

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    // REGISTER CUSTOMER

    public Customer registerCustomer(
            CustomerRegisterRequest request,
            MultipartFile photo) throws IOException {

        if (request.getFullName() == null ||
                request.getFullName().trim().length() < 3) {
            throw new RuntimeException("Enter a valid full name.");
        }

        String email = normalizeEmail(request.getEmail());
        String phone = request.getPhone() == null
                ? "" : request.getPhone().trim();

        if (!phone.matches("[6-9][0-9]{9}")) {
            throw new RuntimeException("Enter valid 10-digit phone number.");
        }

        if (request.getPassword() == null ||
                request.getPassword().length() < 8) {
            throw new RuntimeException("Password must contain at least 8 characters.");
        }

        validateAddress(
                request.getAddress(),
                request.getLatitude(),
                request.getLongitude()
        );

        if (customerRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered.");
        }

        if (customerRepository.existsByPhone(phone)) {
            throw new RuntimeException("Phone number already registered.");
        }

        Customer customer = new Customer();

        customer.setFullName(request.getFullName().trim());
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setPassword(
                passwordEncoder.encode(request.getPassword())
        );
        customer.setAddress(request.getAddress().trim());
        customer.setLatitude(request.getLatitude());
        customer.setLongitude(request.getLongitude());

        if (photo != null && !photo.isEmpty()) {
            customer.setPhotoUrl(savePhoto(photo));
        }

        return customerRepository.save(customer);
    }

    // LOGIN WITH EMAIL

    public Customer loginCustomer(String email, String password) {

        if (password == null || password.isBlank()) {
            throw new RuntimeException("Password is required.");
        }

        Customer customer = customerRepository
                .findByEmail(normalizeEmail(email))
                .orElseThrow(() ->
                        new RuntimeException("Invalid email or password."));

        checkPassword(customer, password);

        return customer;
    }

    // LOGIN WITH EMAIL OR MOBILE

    public Customer login(
            String email,
            String mobile,
            String password) {

        Customer customer;

        if (email != null && !email.isBlank()) {

            customer = customerRepository
                    .findByEmail(normalizeEmail(email))
                    .orElseThrow(() ->
                            new RuntimeException("Invalid email or password."));

        } else if (mobile != null && !mobile.isBlank()) {

            customer = customerRepository
                    .findByPhone(mobile.trim())
                    .orElseThrow(() ->
                            new RuntimeException("Invalid email or password."));

        } else {
            throw new RuntimeException("Enter email or mobile number.");
        }

        checkPassword(customer, password);

        return customer;
    }

    private void checkPassword(Customer customer, String password) {
        if (password == null ||
                !passwordEncoder.matches(password, customer.getPassword())) {
            throw new RuntimeException("Invalid email or password.");
        }
    }

    // FIND CUSTOMER USING EMAIL ID

    public Customer getCustomerByEmail(String email) {

        String normalizedEmail = normalizeEmail(email);

        return customerRepository.findByEmail(normalizedEmail)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Customer not found with this email."));
    }

    // FIND CUSTOMER USING ID

    public Customer getCustomerProfile(Long id) {

        return customerRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Customer not found."));
    }

    // GET ALL CUSTOMERS

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    // UPDATE CUSTOMER DETAILS

    public Customer updateCustomer(
            Long id,
            CustomerUpdateRequest request,
            MultipartFile photo) throws IOException {

        Customer customer = getCustomerProfile(id);

        if (request.getFullName() == null ||
                request.getFullName().trim().length() < 3) {
            throw new RuntimeException("Enter a valid full name.");
        }

        String email = normalizeEmail(request.getEmail());

        String phone = request.getPhone() == null
                ? "" : request.getPhone().trim();

        if (!phone.matches("[6-9][0-9]{9}")) {
            throw new RuntimeException("Enter a valid phone number.");
        }

        if (customerRepository.existsByEmailAndIdNot(email, id)) {
            throw new RuntimeException("Email already registered.");
        }

        if (customerRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new RuntimeException("Phone number already registered.");
        }

        validateAddress(
                request.getAddress(),
                request.getLatitude(),
                request.getLongitude()
        );

        customer.setFullName(request.getFullName().trim());
        customer.setEmail(email);
        customer.setPhone(phone);
        customer.setAddress(request.getAddress().trim());
        customer.setLatitude(request.getLatitude());
        customer.setLongitude(request.getLongitude());

        if (photo != null && !photo.isEmpty()) {
            customer.setPhotoUrl(savePhoto(photo));
        }

        return customerRepository.save(customer);
    }

    // CHANGE PASSWORD

    public void changeCustomerPassword(
            Long id,
            String currentPassword,
            String newPassword) {

        Customer customer = getCustomerProfile(id);

        checkPassword(customer, currentPassword);

        if (newPassword == null || newPassword.length() < 8) {
            throw new RuntimeException(
                    "New password must contain at least 8 characters.");
        }

        if (passwordEncoder.matches(
                newPassword, customer.getPassword())) {
            throw new RuntimeException(
                    "Choose a different password.");
        }

        customer.setPassword(
                passwordEncoder.encode(newPassword)
        );

        customerRepository.save(customer);
    }

    // SAVE PROFILE PHOTO

    private String savePhoto(MultipartFile photo) throws IOException {

        if (photo.getSize() > 5 * 1024 * 1024) {
            throw new RuntimeException("Photo must be smaller than 5 MB.");
        }

        if (photo.getContentType() == null ||
                !ALLOWED_TYPES.contains(photo.getContentType())) {
            throw new RuntimeException(
                    "Only JPG, PNG and WEBP images are allowed.");
        }

        String originalName = StringUtils.cleanPath(
                photo.getOriginalFilename() == null
                        ? "photo"
                        : photo.getOriginalFilename()
        );

        String extension = originalName.contains(".")
                ? originalName.substring(
                        originalName.lastIndexOf(".")).toLowerCase()
                : "";

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new RuntimeException("Invalid photo extension.");
        }

        Files.createDirectories(UPLOAD_PATH);

        String filename = UUID.randomUUID() + extension;

        Path destination = UPLOAD_PATH.resolve(filename).normalize();

        if (!destination.startsWith(UPLOAD_PATH)) {
            throw new RuntimeException("Invalid photo path.");
        }

        Files.copy(
                photo.getInputStream(),
                destination,
                StandardCopyOption.REPLACE_EXISTING
        );

        return "/uploads/customer-photos/" + filename;
    }

    // VALIDATE ADDRESS

    private void validateAddress(
            String address,
            Double latitude,
            Double longitude) {

        if (address == null || address.isBlank()) {
            throw new RuntimeException("Please enter your address.");
        }

        if (latitude == null || longitude == null ||
                !Double.isFinite(latitude) ||
                !Double.isFinite(longitude) ||
                latitude < -90 || latitude > 90 ||
                longitude < -180 || longitude > 180) {

            throw new RuntimeException("Select a valid location.");
        }
    }

    // NORMALIZE EMAIL

    private String normalizeEmail(String email) {

        if (email == null ||
                !email.trim().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new RuntimeException("Enter a valid email address.");
        }

        return email.trim().toLowerCase();
    }
}
