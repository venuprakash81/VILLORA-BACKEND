package com.example.villora.delivery.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="vilora_notifications")
public class CustomerNotification {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 private Long orderId;
 private String customerEmail;
 private String message;
 private boolean readFlag=false;
 private LocalDateTime createdAt=LocalDateTime.now();
 public CustomerNotification(){}
 public CustomerNotification(Long orderId,String email,String message){this.orderId=orderId;this.customerEmail=email;this.message=message;}
 public Long getId(){return id;} public Long getOrderId(){return orderId;}
 public String getCustomerEmail(){return customerEmail;} public String getMessage(){return message;}
 public boolean isReadFlag(){return readFlag;} public void setReadFlag(boolean v){readFlag=v;}
 public LocalDateTime getCreatedAt(){return createdAt;}
}
