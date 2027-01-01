package com.example.ec.customer;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController // 受付係として登録し、戻り値をJSONにして返す
public class CustomerController {

    private final CustomerService customerService;
    private final CustomerLoginService customerLoginService;

    public CustomerController(CustomerService customerService, CustomerLoginService customerLoginService) {
        this.customerService = customerService;
        this.customerLoginService = customerLoginService;
    }

    @PostMapping("/customers") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    @ResponseStatus(HttpStatus.CREATED) // 成功したら201を返す
    public CustomerResponse create(@Valid @RequestBody CustomerCreateRequest request) {
        CustomerResponse customer = customerService.create(request);
        return customer;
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

    @GetMapping("/customers/me")
    public CustomerResponse me(@AuthenticationPrincipal Jwt jwt) {
        Long id = Long.valueOf(jwt.getSubject());
        return customerService.findById(id);
    }
}
