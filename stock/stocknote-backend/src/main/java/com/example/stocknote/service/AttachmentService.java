package com.example.stocknote.service;

import com.example.stocknote.dto.response.AttachmentVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface AttachmentService {
    AttachmentVO upload(MultipartFile file, String bizType, Long bizId);
    void bind(String bizType, Long bizId, List<Long> attachmentIds);
    List<Long> listIds(String bizType, Long bizId);
    List<AttachmentVO> list(String bizType, Long bizId);
    Map<Long, List<Long>> mapIdsByBiz(String bizType, Collection<Long> bizIds);
    void delete(Long id);
}
