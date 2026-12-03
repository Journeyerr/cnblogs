package com.example.stocknote.dto.response;

import lombok.Data;

@Data
public class PendingTagVO {
    private Long id;
    private String code;
    private String name;
    private String ruleCode;
    private String reason;
}
