package com.creditflow.remainder_service.repository;

import com.creditflow.remainder_service.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
}
