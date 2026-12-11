package com.example.villora.delivery.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity
@Table(name="vilora_shop_orders")
public class ShopOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String orderCode;
 @Column(nullable=false) private String ownerEmail;
 @Column(nullable=false) private String ownerName;
 @Column(nullable=false) private String customerEmail;
 @Column(nullable=false) private String customerName;
 @Column(nullable=false) private String productName;
 private Integer quantity;
 @Column(precision=12,scale=2) private BigDecimal totalAmount;
 @Column(length=1000) private String deliveryAddress;
 @Enumerated(EnumType.STRING) private OrderStatus status=OrderStatus.PLACED;
 private Double latitude;
 private Double longitude;
 private LocalDateTime createdAt;
 private LocalDateTime updatedAt;
 @PrePersist void create(){createdAt=LocalDateTime.now();updatedAt=createdAt;}
 @PreUpdate void update(){updatedAt=LocalDateTime.now();}
 public Long getId(){return id;}
 public String getOrderCode(){return orderCode;} public void setOrderCode(String v){orderCode=v;}
 public String getOwnerEmail(){return ownerEmail;} public void setOwnerEmail(String v){ownerEmail=v;}
 public String getOwnerName(){return ownerName;} public void setOwnerName(String v){ownerName=v;}
 public String getCustomerEmail(){return customerEmail;} public void setCustomerEmail(String v){customerEmail=v;}
 public String getCustomerName(){return customerName;} public void setCustomerName(String v){customerName=v;}
 public String getProductName(){return productName;} public void setProductName(String v){productName=v;}
 public Integer getQuantity(){return quantity;} public void setQuantity(Integer v){quantity=v;}
 public BigDecimal getTotalAmount(){return totalAmount;} public void setTotalAmount(BigDecimal v){totalAmount=v;}
 public String getDeliveryAddress(){return deliveryAddress;} public void setDeliveryAddress(String v){deliveryAddress=v;}
 public OrderStatus getStatus(){return status;} public void setStatus(OrderStatus v){status=v;}
 public Double getLatitude(){return latitude;} public void setLatitude(Double v){latitude=v;}
 public Double getLongitude(){return longitude;} public void setLongitude(Double v){longitude=v;}
 public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
