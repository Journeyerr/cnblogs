package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.request.UserCreateRequest;
import com.example.stocknote.dto.response.UserVO;
import com.example.stocknote.entity.User;
import com.example.stocknote.mapper.UserMapper;
import com.example.stocknote.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserMapper mapper, PasswordEncoder passwordEncoder) {
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Long create(UserCreateRequest request) {
        String username = request.getUsername().trim();
        Long exist = mapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exist != null && exist > 0) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "用户名已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setTokenVersion(0);
        mapper.insert(user);
        return user.getId();
    }

    @Override
    public List<UserVO> list() {
        return mapper.selectList(new LambdaQueryWrapper<User>().orderByAsc(User::getId))
                .stream().map(u -> {
                    UserVO vo = new UserVO();
                    vo.setId(u.getId());
                    vo.setUsername(u.getUsername());
                    vo.setCreatedAt(u.getCreatedAt());
                    return vo;
                }).collect(Collectors.toList());
    }
}
