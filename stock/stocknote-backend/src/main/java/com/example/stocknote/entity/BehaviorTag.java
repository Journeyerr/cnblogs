package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("behavior_tag")
public class BehaviorTag {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    @TableField("tag_group")
    private String tagGroup;
    private String direction;
    private BigDecimal weight;
    private String dimension;
    private String description;
    @TableField("sort_order")
    private Integer sortOrder;
    private Integer enabled;
}
