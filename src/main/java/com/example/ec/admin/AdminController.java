package com.example.ec.admin;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController // 受付係として登録し、戻り値をJSONにして返す
public class AdminController {

    private final AdminLoginService adminLoginService;

    public AdminController(AdminLoginService adminLoginService) {

        this.adminLoginService = adminLoginService;
    }

    @PostMapping("/admins/login") // POSTでこのURLに来たら、下のメソッドを呼ぶ
    public AdminLoginResponse login(@Valid @RequestBody AdminLoginRequest request) {
        AdminLoginResponse response = adminLoginService.login(request);
        return response;
    }
}
