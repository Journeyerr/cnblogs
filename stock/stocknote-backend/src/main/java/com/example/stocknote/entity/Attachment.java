package com.example.stocknote.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("attachment")
public class Attachment {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("user_id")
    private Long userId;
    @TableField("biz_type")
    private String bizType;
    @TableField("biz_id")
    private Long bizId;
    @TableField("file_name")
    private String fileName;
    @TableField("stored_name")
    private String storedName;
    @TableField("file_path")
    private String filePath;
    @TableField("mime_type")
    private String mimeType;
    private Long size;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
