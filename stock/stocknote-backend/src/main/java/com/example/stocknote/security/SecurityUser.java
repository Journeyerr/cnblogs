package com.example.stocknote.security;

import lombok.AllArgsConstructor;
import lombok.Data;
import java.io.Serializable;

@Data
@AllArgsConstructor
public class SecurityUser implements Serializable {
    private Long userId;
    private String username;
}
