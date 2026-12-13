package com.creditflow.Customer_Service.dto.request;
import lombok.*;

@NoArgsConstructor
@AllArgsConstructor
@Setter 
@Getter 
@Builder
public class CustomerRequest {

    private String customerName; 
    private String email; 
    private String phone; 
    private String address;
}
