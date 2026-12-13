package com.creditflow.Auth_Service.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.creditflow.Auth_Service.entity.AppUsers;

public interface  AppUserRepository extends JpaRepository<AppUsers,Long>{
    Optional<AppUsers> findByUsername(String username);
    Optional<AppUsers> findByEmail(String email); 
    boolean existsByUsername(String username); 
    boolean existsByEmail(String email);
}
