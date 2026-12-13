package com.creditflow.Auth_Service.dto.request;

import lombok.*;

@NoArgsConstructor 
@AllArgsConstructor 
@Setter 
@Getter 
@Builder
public class LoginRequest {
    private String username;
    private String passwordHash;
}
