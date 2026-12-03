package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.request.UserCreateRequest;
import com.example.stocknote.dto.response.UserVO;
import com.example.stocknote.service.UserService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public R<List<UserVO>> list() {
        return R.ok(userService.list());
    }

    @PostMapping
    public R<Long> create(@Valid @RequestBody UserCreateRequest request) {
        return R.ok(userService.create(request));
    }
}
