package com.example.stocknote.controller;

import com.example.stocknote.common.R;
import com.example.stocknote.dto.response.AttachmentVO;
import com.example.stocknote.service.AttachmentService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping("/upload")
    public R<AttachmentVO> upload(@RequestParam("file") MultipartFile file,
                                  @RequestParam("bizType") String bizType,
                                  @RequestParam("bizId") Long bizId) {
        return R.ok(attachmentService.upload(file, bizType, bizId));
    }

    @GetMapping
    public R<List<AttachmentVO>> list(@RequestParam("bizType") String bizType,
                                      @RequestParam("bizId") Long bizId) {
        return R.ok(attachmentService.list(bizType, bizId));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        attachmentService.delete(id);
        return R.ok();
    }
}
