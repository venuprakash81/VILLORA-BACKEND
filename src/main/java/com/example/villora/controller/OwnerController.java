
package com.example.villora.controller;

import com.example.villora.entity.Owner;
import com.example.villora.service.OwnerService;
import com.example.villora.dto.OwnerProfileDTO;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/owners")
@CrossOrigin(origins = {
        "http://localhost:3000",
        "http://localhost:5173"
})
public class OwnerController {

    private final OwnerService service;

    public OwnerController(OwnerService service) {
        this.service = service;
    }

    // 1. OWNER REGISTRATION

    @PostMapping(value = "/register", consumes = "multipart/form-data")
    public ResponseEntity<?> register(
            @RequestParam String ownerName,
            @RequestParam String shopName,
            @RequestParam String shopAddress,
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam String mobile,
            @RequestParam String email,
            @RequestParam String password,

            @RequestParam("profileImage")
            MultipartFile profileImage,

            @RequestParam(required = false)
            MultipartFile paymentQr,

            @RequestParam(required = false)
            String upiId,

            @RequestParam(required = false)
            String openingTime,

            @RequestParam(required = false)
            String closingTime,

            @RequestParam(required = false)
            String openingDays,

            @RequestParam(defaultValue = "true")
            Boolean shopOpen
    ) {
        try {
            Owner owner = new Owner();

            owner.setOwnerName(ownerName);
            owner.setShopName(shopName);
            owner.setShopAddress(shopAddress);
            owner.setLatitude(latitude);
            owner.setLongitude(longitude);
            owner.setMobile(mobile);
            owner.setEmail(email);
            owner.setPassword(password);

            Owner saved = service.register(
                    owner,
                    profileImage,
                    paymentQr,
                    upiId,
                    openingTime,
                    closingTime,
                    openingDays,
                    shopOpen
            );

            Map<String, Object> response = new LinkedHashMap<>();

            response.put("message", "Shop registered successfully");
            response.put("ownerId", saved.getId());
            response.put("id", saved.getId());
            response.put("ownerName", saved.getOwnerName());
            response.put("shopName", saved.getShopName());
            response.put("email", saved.getEmail());
            response.put("mobile", saved.getMobile());
            response.put("shopAddress", saved.getShopAddress());
            response.put("latitude", saved.getLatitude());
            response.put("longitude", saved.getLongitude());
            response.put("profileImage",
                    saved.getProfileImage() == null ? null :
                            "/uploads/owners/" + saved.getProfileImage());

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to register shop"));
        }
    }

    // 2. OWNER PROFILE

    @GetMapping("/profile/email/{email:.+}")
    public ResponseEntity<?> getProfileByEmail(
            @PathVariable String email) {

        try {
            return ResponseEntity.ok(
                    service.getProfileByEmail(email));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to fetch owner profile"));
        }
    }

    // 3. UPDATE OWNER PROFILE

    @PutMapping(
            value = "/profile/email/{email:.+}",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<?> updateProfileByEmail(
            @PathVariable String email,
            @RequestParam String ownerName,
            @RequestParam String shopName,
            @RequestParam String shopAddress,
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam String mobile,
            @RequestParam String newEmail,

            @RequestParam(value = "profileImage", required = false)
            MultipartFile profileImage
    ) {
        try {
            OwnerProfileDTO updated = service.updateProfileByEmail(
                    email,
                    ownerName,
                    shopName,
                    shopAddress,
                    latitude,
                    longitude,
                    mobile,
                    newEmail,
                    profileImage
            );

            return ResponseEntity.ok(updated);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to update owner profile"));
        }
    }

    // 4. UPDATE PAYMENT QR, UPI AND SHOP HOURS

    @PutMapping(
            value = "/payment-settings/email/{email:.+}",
            consumes = "multipart/form-data"
    )
    public ResponseEntity<?> updatePaymentSettings(
            @PathVariable String email,
            @RequestParam String upiId,

            @RequestParam(value = "paymentQr", required = false)
            MultipartFile paymentQr,

            @RequestParam String openingTime,
            @RequestParam String closingTime,
            @RequestParam String openingDays,

            @RequestParam(defaultValue = "true")
            Boolean shopOpen
    ) {
        try {
            OwnerProfileDTO updated =
                    service.updateShopPaymentDetails(
                            email,
                            upiId,
                            paymentQr,
                            openingTime,
                            closingTime,
                            openingDays,
                            shopOpen
                    );

            return ResponseEntity.ok(updated);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to update payment settings"));
        }
    }

    // 5. CHANGE PASSWORD

    @PutMapping("/change-password/email/{email:.+}")
    public ResponseEntity<?> changePasswordByEmail(
            @PathVariable String email,
            @RequestBody Map<String, String> request) {

        try {
            service.changePasswordByEmail(
                    email,
                    request.get("currentPassword"),
                    request.get("newPassword")
            );

            return ResponseEntity.ok(
                    Map.of("message", "Password changed successfully"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to change password"));
        }
    }

    // 6. ALL OWNERS

    @GetMapping("/all")
    public ResponseEntity<?> getAllOwners() {
        try {
            return ResponseEntity.ok(service.getAllOwners());

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to fetch owners"));
        }
    }

    // 7. DELETE OWNER

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteOwner(@PathVariable Long id) {
        try {
            service.deleteOwner(id);

            return ResponseEntity.ok(
                    Map.of("message", "Owner deleted successfully"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Unable to delete owner"));
        }
    }
}
