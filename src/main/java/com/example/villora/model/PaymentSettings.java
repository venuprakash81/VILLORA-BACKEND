package com.example.villora.model;

import jakarta.persistence.*;

@Entity
@Table(name = "payment_settings")
public class PaymentSettings {
    @Id
    private Long id = 1L;

    private String adminUpiId = "";

    @Lob
    @Column(name = "admin_qr_image", columnDefinition = "LONGTEXT")
    private String adminQrImage = "";

    private String payeeName = "VILORA Admin";

    public Long getId() { return id; }
    public String getAdminUpiId() { return adminUpiId; }
    public void setAdminUpiId(String v) { adminUpiId = v; }
    public String getAdminQrImage() { return adminQrImage; }
    public void setAdminQrImage(String v) { adminQrImage = v; }
    public String getPayeeName() { return payeeName; }
    public void setPayeeName(String v) { payeeName = v; }
}
