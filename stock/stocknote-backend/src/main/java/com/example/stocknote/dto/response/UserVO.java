package com.example.stocknote.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserVO {
    private Long id;
    private String username;
    private LocalDateTime createdAt;
}
