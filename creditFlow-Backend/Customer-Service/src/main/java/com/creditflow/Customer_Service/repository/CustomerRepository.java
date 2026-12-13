package com.creditflow.Customer_Service.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.creditflow.Customer_Service.entity.Customer;

@Repository 
public interface CustomerRepository extends JpaRepository<Customer,Long>{

    Optional<Customer> findByCustomerCode(String customerCode);
    boolean existsByCustomerCode(String customerCode);
    boolean existsByEmail(String email); 
    boolean existsByPhone(String phone);

    List<Customer> findByCustomerNameContainingIgnoreCase(String name);
    
}
