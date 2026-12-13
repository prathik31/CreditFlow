package com.creditflow.Auth_Service.dto.request;

import lombok.*;

@NoArgsConstructor 
@AllArgsConstructor 
@Setter 
@Getter 
@Builder
public class RegisterRequest {
    private String username;
    private String passwordHash;
    private String fullName;
    private String email;

}
