package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.config.JwtProperties;
import com.example.stocknote.dto.request.LoginRequest;
import com.example.stocknote.dto.response.LoginVO;
import com.example.stocknote.entity.User;
import com.example.stocknote.mapper.UserMapper;
import com.example.stocknote.security.JwtTokenProvider;
import com.example.stocknote.security.LoginRateLimiter;
import com.example.stocknote.security.SecurityUser;
import com.example.stocknote.service.AuthService;
import io.jsonwebtoken.Claims;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
public class AuthServiceImpl implements AuthService {

    private static final String ACCESS_KEY = "stocknote:access:";
    private static final String REFRESH_KEY = "stocknote:refresh:";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final LoginRateLimiter rateLimiter;
    private final JwtProperties jwtProperties;
    private final StringRedisTemplate redis;

    public AuthServiceImpl(UserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider tokenProvider,
                           LoginRateLimiter rateLimiter,
                           JwtProperties jwtProperties,
                           StringRedisTemplate redis) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.rateLimiter = rateLimiter;
        this.jwtProperties = jwtProperties;
        this.redis = redis;
    }

    @Override
    public LoginVO login(LoginRequest request, String clientIp) {
        String key = clientIp + "|" + request.getUsername();
        rateLimiter.check(key);

        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            rateLimiter.recordFailure(key);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号或密码错误");
        }
        rateLimiter.clear(key);

        String access = tokenProvider.createAccessToken(
                user.getId(), user.getUsername(), user.getTokenVersion());
        String refresh = tokenProvider.createRefreshToken(
                user.getId(), user.getUsername(), user.getTokenVersion());

        redisSet(accessKey(user.getId()), access, jwtProperties.getAccessTtlSeconds());
        redisSet(refreshKey(user.getId()), refresh, jwtProperties.getRefreshTtlSeconds());

        return new LoginVO(access, "Bearer", jwtProperties.getAccessTtlSeconds(), refresh);
    }

    @Override
    public LoginVO refresh(String refreshToken) {
        Claims claims = tokenProvider.parse(refreshToken, "refresh");
        Long userId = Long.valueOf(claims.getSubject());
        User user = userMapper.selectById(userId);
        if (user == null || !tokenProvider.versionMatches(claims, user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "refresh token 已失效，请重新登录");
        }

        String cached = redisGet(refreshKey(userId));
        if (cached == null || !cached.equals(refreshToken)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "refresh token 已失效，请重新登录");
        }

        String access = tokenProvider.createAccessToken(
                user.getId(), user.getUsername(), user.getTokenVersion());
        redisSet(accessKey(userId), access, jwtProperties.getAccessTtlSeconds());

        return new LoginVO(access, "Bearer", jwtProperties.getAccessTtlSeconds(), refreshToken);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityUser) {
            SecurityUser principal = (SecurityUser) auth.getPrincipal();
            User user = userMapper.selectById(principal.getUserId());
            if (user != null) {
                user.setTokenVersion(user.getTokenVersion() + 1);
                userMapper.updateById(user);
                redisDelete(accessKey(user.getId()), refreshKey(user.getId()));
            }
        }
    }

    private String accessKey(Long userId) { return ACCESS_KEY + userId; }

    private String refreshKey(Long userId) { return REFRESH_KEY + userId; }

    private void redisSet(String key, String value, long ttlSeconds) {
        try {
            redis.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.REDIS_ERROR, "Redis 写入失败");
        }
    }

    private String redisGet(String key) {
        try {
            return redis.opsForValue().get(key);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.REDIS_ERROR, "Redis 读取失败");
        }
    }

    private void redisDelete(String... keys) {
        try {
            for (String key : keys) redis.delete(key);
        } catch (Exception e) {
            throw new BusinessException(ResultCode.REDIS_ERROR, "Redis 删除失败");
        }
    }
}
