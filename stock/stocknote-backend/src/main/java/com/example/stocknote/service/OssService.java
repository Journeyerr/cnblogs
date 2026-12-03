package com.example.stocknote.service;

import org.springframework.web.multipart.MultipartFile;

public interface OssService {
    String upload(MultipartFile file, String objectKey);
    void delete(String objectKey);
}
