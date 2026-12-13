package com.creditflow.Auth_Service.dto.response;
import lombok.*;

@NoArgsConstructor 
@AllArgsConstructor 
@Setter 
@Getter 
@Builder
public class RegisterResponse {
    private long id;
    private String username;
    private String fullName;
    private String email;
    private String role;
    private Boolean active;
    private String message;

}
