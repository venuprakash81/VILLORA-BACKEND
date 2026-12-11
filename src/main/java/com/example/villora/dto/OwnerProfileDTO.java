
package com.example.villora.dto;

import java.time.LocalTime;

public class OwnerProfileDTO {

    private Long id;
    private String ownerName;
    private String shopName;
    private String shopAddress;
    private Double latitude;
    private Double longitude;
    private String mobile;
    private String email;
    private String profileImage;

    private String upiId;
    private String paymentQr;

    private LocalTime openingTime;
    private LocalTime closingTime;
    private String openingDays;
    private Boolean shopOpen;

    public OwnerProfileDTO(
            Long id,
            String ownerName,
            String shopName,
            String shopAddress,
            Double latitude,
            Double longitude,
            String mobile,
            String email,
            String profileImage,
            String upiId,
            String paymentQr,
            LocalTime openingTime,
            LocalTime closingTime,
            String openingDays,
            Boolean shopOpen
    ) {
        this.id = id;
        this.ownerName = ownerName;
        this.shopName = shopName;
        this.shopAddress = shopAddress;
        this.latitude = latitude;
        this.longitude = longitude;
        this.mobile = mobile;
        this.email = email;
        this.profileImage = profileImage;
        this.upiId = upiId;
        this.paymentQr = paymentQr;
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.openingDays = openingDays;
        this.shopOpen = shopOpen;
    }

    public Long getId() { return id; }
    public String getOwnerName() { return ownerName; }
    public String getShopName() { return shopName; }
    public String getShopAddress() { return shopAddress; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public String getMobile() { return mobile; }
    public String getEmail() { return email; }
    public String getProfileImage() { return profileImage; }
    public String getUpiId() { return upiId; }
    public String getPaymentQr() { return paymentQr; }
    public LocalTime getOpeningTime() { return openingTime; }
    public LocalTime getClosingTime() { return closingTime; }
    public String getOpeningDays() { return openingDays; }
    public Boolean getShopOpen() { return shopOpen; }
}
