package com.creditflow.Auth_Service.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor 
@AllArgsConstructor 
@Setter 
@Getter 
@Builder 
@Entity 
@Table(name="app_users")
public class AppUsers {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) 
    private Long id; 
    
    @Column(name = "username", nullable = false, unique = true, length = 100) 
    private String username; 

    @Column(name = "password_hash", nullable = false, length = 255) 
    private String passwordHash;

     @Column(name = "full_name", nullable = false, length = 100) 
    private String fullName; 
    
    @Column(name = "email", nullable = false, unique = true, length = 150) 
    private String email; @Column(name = "role", nullable = false, length = 20) 
    
    private String role = "ADMIN"; 
    
    @Column(name = "active", nullable = false) 
    private Boolean active = true; 
    
    @Column(name = "created_at", nullable = false, updatable = false) 
    private LocalDateTime createdAt;


}
