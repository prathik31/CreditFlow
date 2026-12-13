package com.creditflow.Customer_Service.dto.response;
import java.time.LocalDateTime;

import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Setter 
@Getter 
@Builder
public class CustomerResponse {

    private Long id;
    private String customerCode; 
    private String customerName; 
    private String email; 
    private String phone;
    private String address;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
