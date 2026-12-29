package com.example.ec.customer;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service // 処理係としてSpringに登録する
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerService(CustomerRepository customerRepository, PasswordEncoder passwordEncoder) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CustomerResponse create(CustomerCreateRequest request) {
        if (customerRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException();
        }
        String passwordHash = passwordEncoder.encode(request.password());
        try {
            Customer saved = customerRepository.save(new Customer(request.email(), passwordHash));
            return CustomerResponse.from(saved);
        } catch (DataIntegrityViolationException e) {
            if (e.getMessage().contains("customers_email_key")) {
                throw new EmailAlreadyExistsException();
            }
            throw e; // それ以外の理由なら、そのまま投げ直す
        }
    }
}
