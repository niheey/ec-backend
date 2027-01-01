package com.example.ec.customer;

public record CustomerResponse(Long id, String email, String name) {

    static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getEmail(),
                customer.getName());
    }
}