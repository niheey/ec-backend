package com.example.ec.customer.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CustomerAuthController {
    private final CustomerLoginService customerLoginService;

    public CustomerAuthController(CustomerLoginService customerLoginService) {
        this.customerLoginService = customerLoginService;
    }

    @PostMapping("/customers/login") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    public CustomerLoginResponse login(@Valid @RequestBody CustomerLoginRequest request) {
        CustomerLoginResponse response = customerLoginService.login(request);
        return response;
    }

    @PostMapping("/customers/refresh") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    public CustomerRefreshResponse refresh(@Valid @RequestBody CustomerRefreshRequest request) {
        CustomerRefreshResponse response = customerLoginService.refresh(request);
        return response;
    }

    @PostMapping("/customers/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody CustomerLogoutRequest request) {
        customerLoginService.logout(request);
    }
}
