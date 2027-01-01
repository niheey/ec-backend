package com.example.ec.customer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController // 受付係として登録し、戻り値をJSONにして返す
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping("/customers") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    @ResponseStatus(HttpStatus.CREATED) // 成功したら201を返す
    public CustomerResponse create(@Valid @RequestBody CustomerCreateRequest request) {
        CustomerResponse customer = customerService.create(request);
        return customer;
    }

    @GetMapping("/customers/me")
    public CustomerResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long id = Long.valueOf(jwt.getSubject());
        return customerService.findById(id);
    }

    @PutMapping("/customers/me")
    public CustomerResponse update(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CustomerUpdateRequest request) {
        Long id = Long.valueOf(jwt.getSubject());
        return customerService.rename(id, request);
    }
}
