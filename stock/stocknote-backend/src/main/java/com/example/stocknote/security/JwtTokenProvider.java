package com.example.stocknote.security;

import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.config.JwtProperties;
import com.example.stocknote.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final JwtProperties props;
    private final SecretKey key;

    public JwtTokenProvider(JwtProperties props) {
        this.props = props;
        this.key = Keys.hmacShaKeyFor(props.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Long userId, String username, int version) {
        return create(userId, username, version, "access", props.getAccessTtlSeconds());
    }

    public String createRefreshToken(Long userId, String username, int version) {
        return create(userId, username, version, "refresh", props.getRefreshTtlSeconds());
    }

    private String create(Long userId, String username, int version, String typ, long ttlSeconds) {
        Date now = new Date();
        JwtBuilder builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("ver", version)
                .claim("typ", typ)
                .issuer(props.getIssuer())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ttlSeconds * 1000));
        if ("refresh".equals(typ)) {
            builder.claim("jti", UUID.randomUUID().toString());
        }
        return builder.signWith(key, Jwts.SIG.HS256).compact();
    }

    public Claims parse(String token, String expectedTyp) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(props.getIssuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            if (!expectedTyp.equals(claims.get("typ", String.class))) {
                throw new BusinessException(ResultCode.UNAUTHORIZED, "token 类型不匹配");
            }
            return claims;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "token 无效或已过期");
        }
    }

    public boolean versionMatches(Claims claims, User user) {
        Integer ver = claims.get("ver", Integer.class);
        return user != null && ver != null && user.getTokenVersion() != null
                && ver.intValue() == user.getTokenVersion().intValue();
    }
}
