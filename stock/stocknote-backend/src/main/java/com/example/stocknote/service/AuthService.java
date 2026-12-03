package com.example.stocknote.service;

import com.example.stocknote.dto.request.LoginRequest;
import com.example.stocknote.dto.response.LoginVO;

public interface AuthService {
    LoginVO login(LoginRequest request, String clientIp);
    LoginVO refresh(String refreshToken);
    void logout();
}
