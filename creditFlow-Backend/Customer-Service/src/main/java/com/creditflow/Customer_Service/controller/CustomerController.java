package com.creditflow.Customer_Service.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.creditflow.Customer_Service.dto.request.CustomerRequest;
import com.creditflow.Customer_Service.dto.response.CustomerResponse;
import com.creditflow.Customer_Service.service.CustomerService;

@RestController 
@RequestMapping ("/api/customer")
public class CustomerController {

    @Autowired 
    CustomerService CustomerService;

    @PostMapping("/register")
    public CustomerResponse get_register(@RequestBody CustomerRequest customerRequest){
        return CustomerService.get_register(customerRequest);
    }

    @GetMapping("/get-by-id/{id}")
    public CustomerResponse get_by_id(@PathVariable Long id){
        return CustomerService.get_by_id(id);
    }

    @GetMapping("/get-all")
    public List<CustomerResponse> get_all(){
        List<CustomerResponse> list=CustomerService.get_all();
        return list;
    }

    @PutMapping("/update/{id}")
    public CustomerResponse updatedCustomer(@PathVariable Long id,@RequestBody CustomerRequest customerRequest){
        return CustomerService.updatedCustomer(id,customerRequest);
    }

    @GetMapping("/search/{name}")
    public List<CustomerResponse> searchByName(@PathVariable String name){
        List<CustomerResponse> list=CustomerService.searchByName(name);
        return list;
    }

}
