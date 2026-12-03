package com.example.stocknote.service;

import com.example.stocknote.dto.request.UserCreateRequest;
import com.example.stocknote.dto.response.UserVO;

import java.util.List;

public interface UserService {
    Long create(UserCreateRequest request);
    List<UserVO> list();
}
