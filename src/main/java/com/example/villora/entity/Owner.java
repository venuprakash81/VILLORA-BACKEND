
package com.example.villora.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "owners")
public class Owner {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String ownerName;
    private String shopName;

    @Column(length = 1000)
    private String shopAddress;

    private Double latitude;
    private Double longitude;

    @Column(unique = true)
    private String mobile;

    @Column(unique = true)
    private String email;

    private String password;
    private String profileImage;

    // Payment details
    @Column(name = "upi_id")
    private String upiId;

    @Column(name = "payment_qr")
    private String paymentQr;

    // Shop opening details
    private LocalTime openingTime;
    private LocalTime closingTime;

    @Column(length = 255)
    private String openingDays;

    private Boolean shopOpen = true;

    public Owner() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) { this.shopName = shopName; }

    public String getShopAddress() { return shopAddress; }
    public void setShopAddress(String shopAddress) { this.shopAddress = shopAddress; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getMobile() { return mobile; }
    public void setMobile(String mobile) { this.mobile = mobile; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }

    public String getUpiId() { return upiId; }
    public void setUpiId(String upiId) { this.upiId = upiId; }

    public String getPaymentQr() { return paymentQr; }
    public void setPaymentQr(String paymentQr) { this.paymentQr = paymentQr; }

    public LocalTime getOpeningTime() { return openingTime; }
    public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }

    public LocalTime getClosingTime() { return closingTime; }
    public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }

    public String getOpeningDays() { return openingDays; }
    public void setOpeningDays(String openingDays) { this.openingDays = openingDays; }

    public Boolean getShopOpen() { return shopOpen; }
    public void setShopOpen(Boolean shopOpen) { this.shopOpen = shopOpen; }
}
