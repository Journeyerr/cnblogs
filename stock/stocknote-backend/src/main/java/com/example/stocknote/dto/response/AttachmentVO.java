package com.example.stocknote.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttachmentVO {
    private Long id;
    private String url;
    private String fileName;
    private String mimeType;
    private Long size;
}
