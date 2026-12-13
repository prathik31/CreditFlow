package com.creditflow.Customer_Service.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Setter 
@Getter 
@Builder 
@Entity 
@Table(name="customers")
public class Customer {

    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY) 
    private Long id;

    @Column(name = "customer_code", nullable = false, unique = true, length = 30) 
    private String customerCode; 

    @Column(name = "customer_name", nullable = false, length = 150) 
    private String customerName; 
    
    @Column(name = "email", length = 150) 
    private String email; 
    
    @Column(name = "phone", length = 20) 
    private String phone; 
    
    @Column(name = "address", length = 500) 
    private String address; 
    
    @CreationTimestamp 
    @Column(name = "created_at", nullable = false, updatable = false, insertable = false) 
    private LocalDateTime createdAt; 
    
    @UpdateTimestamp 
    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false) 
    private LocalDateTime updatedAt;
}
