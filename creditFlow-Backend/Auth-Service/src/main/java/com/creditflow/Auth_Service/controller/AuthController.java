package com.creditflow.Auth_Service.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.creditflow.Auth_Service.dto.request.LoginRequest;
import com.creditflow.Auth_Service.dto.request.RegisterRequest;
import com.creditflow.Auth_Service.dto.response.RegisterResponse;
import com.creditflow.Auth_Service.service.AuthService;

@RestController 
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired 
    AuthService AuthService;

    @PostMapping("/register")
    public RegisterResponse get_register(@RequestBody RegisterRequest registerRequest){
        return AuthService.get_register(registerRequest);
    }

    @PostMapping("/login")
    public String login(@RequestBody LoginRequest loginRequest) {
        return AuthService.login(loginRequest);
    }


}
