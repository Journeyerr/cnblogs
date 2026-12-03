package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("behavior_rule")
public class BehaviorRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String dimension;
    private BigDecimal deduction;
    private String tagCode;
    private Boolean needConfirm;
    private Boolean implemented;
    private Boolean enabled;
}
