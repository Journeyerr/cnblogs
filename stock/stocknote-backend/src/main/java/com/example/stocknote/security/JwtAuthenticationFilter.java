package com.example.stocknote.security;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.entity.User;
import com.example.stocknote.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String ACCESS_KEY = "stocknote:access:";

    private final JwtTokenProvider provider;
    private final UserMapper userMapper;
    private final StringRedisTemplate redis;

    public JwtAuthenticationFilter(JwtTokenProvider provider,
                                   UserMapper userMapper,
                                   StringRedisTemplate redis) {
        this.provider = provider;
        this.userMapper = userMapper;
        this.redis = redis;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = provider.parse(token, "access");
                User user = userMapper.selectById(Long.valueOf(claims.getSubject()));
                if (user == null || !provider.versionMatches(claims, user)) {
                    throw new BusinessException(ResultCode.UNAUTHORIZED);
                }
                String cached = redis.opsForValue().get(ACCESS_KEY + user.getId());
                if (cached == null || !cached.equals(token)) {
                    throw new BusinessException(ResultCode.UNAUTHORIZED);
                }
                SecurityUser principal = new SecurityUser(user.getId(), user.getUsername());
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
