package com.example.stocknote.dto.response;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BehaviorTagVO {
    private Long id;
    private String code;
    private String name;
    private String tagGroup;
    private String direction;
    private BigDecimal weight;
    private String dimension;
    private String description;
    private Integer sortOrder;
}
