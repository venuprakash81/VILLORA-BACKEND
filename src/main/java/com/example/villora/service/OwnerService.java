
package com.example.villora.service;

import com.example.villora.entity.Owner;
import com.example.villora.repository.OwnerRepository;
import com.example.villora.dto.OwnerProfileDTO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class OwnerService {

    private final OwnerRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final FileStorageService fileStorageService;

    public OwnerService(
            OwnerRepository repository,
            PasswordEncoder passwordEncoder,
            FileStorageService fileStorageService) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.fileStorageService = fileStorageService;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Owner findOwnerByEmail(String email) {
        return repository.findByEmail(normalizeEmail(email))
                .orElseThrow(() ->
                        new IllegalArgumentException("Owner not found"));
    }

    private OwnerProfileDTO convertToDTO(Owner owner) {

        return new OwnerProfileDTO(
                owner.getId(),
                owner.getOwnerName(),
                owner.getShopName(),
                owner.getShopAddress(),
                owner.getLatitude(),
                owner.getLongitude(),
                owner.getMobile(),
                owner.getEmail(),
                imageUrl(owner.getProfileImage()),
                owner.getUpiId(),
                imageUrl(owner.getPaymentQr()),
                owner.getOpeningTime(),
                owner.getClosingTime(),
                owner.getOpeningDays(),
                owner.getShopOpen()
        );
    }

    private String imageUrl(String filename) {
        return filename == null || filename.isBlank()
                ? null
                : "/uploads/owners/" + filename;
    }

    private void validateCoordinates(Double latitude, Double longitude) {
        if (latitude == null || longitude == null ||
                latitude < -90 || latitude > 90 ||
                longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Invalid shop coordinates");
        }
    }

    private void validateShopHours(
            String openingTime,
            String closingTime) {

        if (openingTime == null || closingTime == null) {
            throw new IllegalArgumentException("Shop timings are required");
        }

        LocalTime opening;
        LocalTime closing;

        try {
            opening = LocalTime.parse(openingTime);
            closing = LocalTime.parse(closingTime);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid shop timings");
        }

        if (opening.equals(closing)) {
            throw new IllegalArgumentException(
                    "Opening and closing times cannot be the same");
        }
    }

    private void validateUpi(String upiId) {
        if (upiId == null ||
                !upiId.trim().matches(
                        "^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Enter a valid UPI ID");
        }
    }

    private void validateDays(String openingDays) {
        List<String> allowed = List.of(
                "Monday", "Tuesday", "Wednesday",
                "Thursday", "Friday", "Saturday", "Sunday"
        );

        if (openingDays == null || openingDays.isBlank()) {
            throw new IllegalArgumentException("Select opening days");
        }

        for (String day : openingDays.split(",")) {
            if (!allowed.contains(day.trim())) {
                throw new IllegalArgumentException("Invalid opening day");
            }
        }
    }

    // OWNER REGISTRATION

    @Transactional
    public Owner register(
            Owner owner,
            MultipartFile profileImage,
            MultipartFile paymentQr,
            String upiId,
            String openingTime,
            String closingTime,
            String openingDays,
            Boolean shopOpen) throws IOException {

        if (owner.getOwnerName() == null ||
                owner.getOwnerName().isBlank()) {
            throw new IllegalArgumentException("Owner name is required");
        }

        if (owner.getShopName() == null ||
                owner.getShopName().isBlank()) {
            throw new IllegalArgumentException("Shop name is required");
        }

        if (owner.getShopAddress() == null ||
                owner.getShopAddress().isBlank()) {
            throw new IllegalArgumentException("Shop address is required");
        }

        String email = normalizeEmail(owner.getEmail());

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Enter a valid email");
        }

        if (owner.getMobile() == null ||
                !owner.getMobile().matches("[0-9]{10}")) {
            throw new IllegalArgumentException("Invalid mobile number");
        }

        if (owner.getPassword() == null ||
                owner.getPassword().length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters");
        }

        validateCoordinates(owner.getLatitude(), owner.getLongitude());

        if (repository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }

        if (repository.existsByMobile(owner.getMobile())) {
            throw new IllegalArgumentException("Mobile already registered");
        }

        if (profileImage == null || profileImage.isEmpty()) {
            throw new IllegalArgumentException("Profile image is required");
        }

        owner.setEmail(email);
        owner.setPassword(passwordEncoder.encode(owner.getPassword()));
        owner.setProfileImage(fileStorageService.saveImage(profileImage));

        // Payment details are optional at registration.
        if (upiId != null && !upiId.isBlank()) {
            validateUpi(upiId);
            owner.setUpiId(upiId.trim());
        }

        if (paymentQr != null && !paymentQr.isEmpty()) {
            owner.setPaymentQr(fileStorageService.saveImage(paymentQr));
        }

        if (openingTime != null && closingTime != null) {
            validateShopHours(openingTime, closingTime);
            owner.setOpeningTime(LocalTime.parse(openingTime));
            owner.setClosingTime(LocalTime.parse(closingTime));
        }

        if (openingDays != null && !openingDays.isBlank()) {
            validateDays(openingDays);
            owner.setOpeningDays(openingDays);
        }

        owner.setShopOpen(shopOpen == null ? true : shopOpen);

        return repository.save(owner);
    }

    // OWNER LOGIN

    public Owner login(String email, String mobile, String password) {

        Owner owner;

        if (email != null && !email.isBlank()) {
            owner = repository.findByEmail(normalizeEmail(email))
                    .orElseThrow(() ->
                            new IllegalArgumentException("Invalid email or password"));

        } else if (mobile != null && !mobile.isBlank()) {
            owner = repository.findByMobile(mobile.trim())
                    .orElseThrow(() ->
                            new IllegalArgumentException("Invalid mobile or password"));
        } else {
            throw new IllegalArgumentException("Enter email or mobile number");
        }

        if (password == null ||
                !passwordEncoder.matches(password, owner.getPassword())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        return owner;
    }

    // GET PROFILE

    public OwnerProfileDTO getProfileByEmail(String email) {
        return convertToDTO(findOwnerByEmail(email));
    }

    // UPDATE PROFILE

    @Transactional
    public OwnerProfileDTO updateProfileByEmail(
            String email,
            String ownerName,
            String shopName,
            String shopAddress,
            Double latitude,
            Double longitude,
            String mobile,
            String newEmail,
            MultipartFile profileImage) throws IOException {

        Owner owner = findOwnerByEmail(email);

        if (ownerName == null || ownerName.isBlank() ||
                shopName == null || shopName.isBlank() ||
                shopAddress == null || shopAddress.isBlank()) {
            throw new IllegalArgumentException("All profile details are required");
        }

        if (mobile == null || !mobile.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("Invalid mobile number");
        }

        validateCoordinates(latitude, longitude);

        String normalizedEmail = normalizeEmail(newEmail);

        if (!normalizedEmail.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            throw new IllegalArgumentException("Invalid email");
        }

        if (repository.existsByEmailAndIdNot(normalizedEmail, owner.getId())) {
            throw new IllegalArgumentException("Email already exists");
        }

        if (repository.existsByMobileAndIdNot(mobile, owner.getId())) {
            throw new IllegalArgumentException("Mobile already exists");
        }

        owner.setOwnerName(ownerName.trim());
        owner.setShopName(shopName.trim());
        owner.setShopAddress(shopAddress.trim());
        owner.setLatitude(latitude);
        owner.setLongitude(longitude);
        owner.setMobile(mobile);
        owner.setEmail(normalizedEmail);

        if (profileImage != null && !profileImage.isEmpty()) {
            owner.setProfileImage(fileStorageService.saveImage(profileImage));
        }

        return convertToDTO(repository.save(owner));
    }

    // UPDATE PAYMENT, QR AND SHOP HOURS

    @Transactional
    public OwnerProfileDTO updateShopPaymentDetails(
            String email,
            String upiId,
            MultipartFile paymentQr,
            String openingTime,
            String closingTime,
            String openingDays,
            Boolean shopOpen) throws IOException {

        Owner owner = findOwnerByEmail(email);

        validateUpi(upiId);
        validateShopHours(openingTime, closingTime);
        validateDays(openingDays);

        owner.setUpiId(upiId.trim());
        owner.setOpeningTime(LocalTime.parse(openingTime));
        owner.setClosingTime(LocalTime.parse(closingTime));
        owner.setOpeningDays(openingDays);
        owner.setShopOpen(shopOpen != null ? shopOpen : true);

        if (paymentQr != null && !paymentQr.isEmpty()) {
            owner.setPaymentQr(fileStorageService.saveImage(paymentQr));
        }

        if (owner.getPaymentQr() == null) {
            throw new IllegalArgumentException("Please upload your UPI QR code");
        }

        return convertToDTO(repository.save(owner));
    }

    // CHANGE PASSWORD

    @Transactional
    public void changePasswordByEmail(
            String email,
            String currentPassword,
            String newPassword) {

        Owner owner = findOwnerByEmail(email);

        if (currentPassword == null ||
                !passwordEncoder.matches(currentPassword, owner.getPassword())) {
            throw new IllegalArgumentException("Current password is incorrect");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException(
                    "New password must contain at least 8 characters");
        }

        owner.setPassword(passwordEncoder.encode(newPassword));
        repository.save(owner);
    }

    // GET ALL OWNERS

    public List<OwnerProfileDTO> getAllOwners() {
        return repository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    // DELETE OWNER

    @Transactional
    public void deleteOwner(Long id) {
        Owner owner = repository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Owner not found"));

        repository.delete(owner);
    }
}
