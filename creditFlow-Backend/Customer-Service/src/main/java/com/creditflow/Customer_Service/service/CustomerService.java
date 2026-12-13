package com.creditflow.Customer_Service.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.creditflow.Customer_Service.dto.request.CustomerRequest;
import com.creditflow.Customer_Service.dto.response.CustomerResponse;
import com.creditflow.Customer_Service.entity.Customer;
import com.creditflow.Customer_Service.repository.CustomerRepository;

@Service 
public class CustomerService {
    @Autowired 
    CustomerRepository customerRepository;

    public CustomerResponse get_register(CustomerRequest customerRequest) {
        if (customerRequest.getEmail() != null && 
            !customerRequest.getEmail().isBlank() && 
            customerRepository.existsByEmail(customerRequest.getEmail())) { 
                throw new RuntimeException("Email already exists"); 
            }
        if (customerRequest.getPhone() != null && 
            !customerRequest.getPhone().isBlank() && 
            customerRepository.existsByPhone(customerRequest.getPhone())) { 
                throw new RuntimeException("Phone number already exists"); 
            }

        Customer customer=new Customer();

        customer.setCustomerName(customerRequest.getCustomerName());
        customer.setAddress(customerRequest.getAddress());
        customer.setEmail(customerRequest.getEmail());
        customer.setPhone(customerRequest.getPhone());
        customer.setCreatedAt(LocalDateTime.now());
        customer.setUpdatedAt(LocalDateTime.now());
        customer.setCustomerCode("TEMP-");

        Customer savedCustomer=customerRepository.saveAndFlush(customer);

        String cuscode=String.format("CUS-%04d", savedCustomer.getId());
        savedCustomer.setCustomerCode(cuscode);

        savedCustomer=customerRepository.save(savedCustomer);

        return CustomerResponse.builder()
        .id(savedCustomer.getId())
        .customerCode(savedCustomer.getCustomerCode())
        .customerName(savedCustomer.getCustomerName())
        .email(savedCustomer.getEmail())
        .phone(savedCustomer.getPhone())
        .address(savedCustomer.getAddress())
        .createdAt(savedCustomer.getCreatedAt())
        .updatedAt(savedCustomer.getUpdatedAt())
        .build();

    }

    public CustomerResponse get_by_id(Long id) {
        Customer savedCustomer=customerRepository.findById(id) .
            orElseThrow(() -> new RuntimeException( "Customer not found with ID: " + id));
        
        return CustomerResponse.builder()
        .id(savedCustomer.getId())
        .customerCode(savedCustomer.getCustomerCode())
        .customerName(savedCustomer.getCustomerName())
        .email(savedCustomer.getEmail())
        .phone(savedCustomer.getPhone())
        .address(savedCustomer.getAddress())
        .createdAt(savedCustomer.getCreatedAt())
        .updatedAt(savedCustomer.getUpdatedAt())
        .build();
    }

    public List<CustomerResponse> get_all() {
        List<CustomerResponse> list=new ArrayList<>();
        List<Customer> customers=customerRepository.findAll();
        for(Customer cus:customers){
            list.add(CustomerResponse.builder()
            .id(cus.getId())
            .customerCode(cus.getCustomerCode())
            .customerName(cus.getCustomerName())
            .email(cus.getEmail())
            .phone(cus.getPhone())
            .address(cus.getAddress())
            .createdAt(cus.getCreatedAt())
            .updatedAt(cus.getUpdatedAt())
            .build());
        }
        return list;
    }

    public CustomerResponse updatedCustomer(Long id, CustomerRequest customerRequest) {
        Customer savedCustomer=customerRepository.findById(id) .
            orElseThrow(() -> new RuntimeException( "Customer not found with ID: " + id));
        
        savedCustomer.setCustomerName(customerRequest.getCustomerName());
        savedCustomer.setAddress(customerRequest.getAddress());
        savedCustomer.setEmail(customerRequest.getEmail());
        savedCustomer.setPhone(customerRequest.getPhone());

        savedCustomer=customerRepository.save(savedCustomer);

        return CustomerResponse.builder()
        .id(savedCustomer.getId())
        .customerCode(savedCustomer.getCustomerCode())
        .customerName(savedCustomer.getCustomerName())
        .email(savedCustomer.getEmail())
        .phone(savedCustomer.getPhone())
        .address(savedCustomer.getAddress())
        .createdAt(savedCustomer.getCreatedAt())
        .updatedAt(savedCustomer.getUpdatedAt())
        .build();
    }

    public List<CustomerResponse> searchByName(String name) {
        List<CustomerResponse> list=new ArrayList<>();
        List<Customer> customers=customerRepository.findByCustomerNameContainingIgnoreCase(name);
        for(Customer cus:customers){
            list.add(CustomerResponse.builder()
            .id(cus.getId())
            .customerCode(cus.getCustomerCode())
            .customerName(cus.getCustomerName())
            .email(cus.getEmail())
            .phone(cus.getPhone())
            .address(cus.getAddress())
            .createdAt(cus.getCreatedAt())
            .updatedAt(cus.getUpdatedAt())
            .build());
        }
        return list;
    }

}
