
package com.example.villora.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String productName;
    private String category;

    @Column(length = 2000)
    private String description;

    private BigDecimal price;
    private Integer stock;
    private String unit;

    private String imageUrl;

    private String ownerEmail;
    private String shopName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Owner owner;

    public Long getId() { return id; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategory() { return category; }
    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getStock() { return stock; }
    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public String getUnit() { return unit; }
    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) {
        this.ownerEmail = ownerEmail;
    }

    public String getShopName() { return shopName; }
    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public Owner getOwner() { return owner; }
    public void setOwner(Owner owner) {
        this.owner = owner;
    }
}
