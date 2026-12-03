package com.example.stocknote.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class RuleHitVO {
    private Long id;
    private String ruleCode;
    private String ruleName;
    private String dimension;
    private BigDecimal deduction;
    private String tagCode;
    private String reason;
    private String status;
}
