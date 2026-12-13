package com.creditflow.Auth_Service.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.creditflow.Auth_Service.dto.request.LoginRequest;
import com.creditflow.Auth_Service.dto.request.RegisterRequest;
import com.creditflow.Auth_Service.dto.response.RegisterResponse;
import com.creditflow.Auth_Service.entity.AppUsers;
import com.creditflow.Auth_Service.repository.AppUserRepository;

@Service 
public class AuthService {
    @Autowired 
	AppUserRepository AppUserRepository;

	@Autowired 
	PasswordEncoder passwordEncoder;

	@Autowired
	JwtService jwtService;

    public RegisterResponse get_register(RegisterRequest registerRequest) {

		if(AppUserRepository.existsByUsername(registerRequest.getUsername())){
			throw new RuntimeException("User Alredy Exists");
		}

		// Create the user entity
		AppUsers appUsers=new AppUsers();
		appUsers.setUsername(registerRequest.getUsername());
		appUsers.setEmail(registerRequest.getEmail());
		appUsers.setFullName(registerRequest.getFullName());
		appUsers.setRole("ADMIN");
		appUsers.setActive(true);
		appUsers.setPasswordHash(passwordEncoder.encode(registerRequest.getPasswordHash()));
		appUsers.setCreatedAt(LocalDateTime.now());

		// Save the user in MySQL
		AppUsers saved_user=AppUserRepository.save(appUsers);

		// return response ENTITY --> ResponseDTO

		return RegisterResponse.builder()
		.id(saved_user.getId())
		.username(saved_user.getUsername())
		.fullName(saved_user.getFullName())
		.email(saved_user.getEmail())
		.role(saved_user.getRole())
		.active(saved_user.getActive())
		.message("User Register Sucessfully!!")
		.build();

    }

	public String login(LoginRequest loginRequest) {
		AppUsers appUsers=AppUserRepository.findByUsername(loginRequest.getUsername()).
			orElseThrow(()->new RuntimeException("Invalid User"));
		if (!appUsers.getActive()) { 
			throw new RuntimeException("Account is inactive"); 
		}
		if(!passwordEncoder.matches(loginRequest.getPasswordHash(), appUsers.getPasswordHash())){
			throw new RuntimeException("Invalid Password");
		}
		String token = jwtService.generateToken(appUsers.getUsername(), appUsers.getRole(), appUsers.getId());
		return token;
	}
}
