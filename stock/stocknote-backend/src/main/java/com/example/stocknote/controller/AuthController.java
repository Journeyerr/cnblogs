package com.example.stocknote.controller;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.R;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.request.LoginRequest;
import com.example.stocknote.dto.response.LoginVO;
import com.example.stocknote.service.AuthService;
import javax.servlet.http.HttpServletRequest;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public R<LoginVO> login(@Valid @RequestBody LoginRequest request,
                            @RequestHeader(value = "X-Forwarded-For", required = false) String forwardedFor,
                            HttpServletRequest httpRequest) {
        String ip = forwardedFor != null && !forwardedFor.isBlank()
                ? forwardedFor.split(",")[0].trim()
                : httpRequest.getRemoteAddr();
        return R.ok(authService.login(request, ip));
    }

    @PostMapping("/refresh")
    public R<LoginVO> refresh(
            @RequestHeader(value = "X-Refresh-Token", required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "缺少 refresh token");
        }
        return R.ok(authService.refresh(refreshToken));
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        authService.logout();
        return R.ok();
    }
}
