package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.AttachmentVO;
import com.example.stocknote.entity.Attachment;
import com.example.stocknote.mapper.AttachmentMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.AttachmentService;
import com.example.stocknote.service.OssService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttachmentServiceImpl implements AttachmentService {

    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_BIZ = Set.of("TRADE", "REVIEW");

    private final AttachmentMapper mapper;
    private final OssService ossService;

    public AttachmentServiceImpl(AttachmentMapper mapper, OssService ossService) {
        this.mapper = mapper;
        this.ossService = ossService;
    }

    @Override
    public AttachmentVO upload(MultipartFile file, String bizType, Long bizId) {
        if (!ALLOWED_BIZ.contains(bizType)) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "bizType 仅支持 TRADE / REVIEW");
        }
        if (file.isEmpty()) {
            throw new BusinessException(ResultCode.VALIDATION_ERROR, "文件为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ResultCode.FILE_TOO_LARGE);
        }

        String original = Optional.ofNullable(file.getOriginalFilename()).orElse("file");
        String ext = original.contains(".")
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "";
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "仅允许 jpg/jpeg/png/webp 图片");
        }
        String mime = Optional.ofNullable(file.getContentType()).orElse("");
        if (!mime.startsWith("image/")) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "仅允许图片格式");
        }

        String ym = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String objectKey = "stocknote/" + ym + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String url = ossService.upload(file, objectKey);

        Attachment a = new Attachment();
        a.setUserId(UserContext.currentUserId());
        a.setBizType(bizType);
        a.setBizId(bizId);
        a.setFileName(original);
        a.setStoredName(objectKey);
        a.setFilePath(url);
        a.setMimeType(mime);
        a.setSize(file.getSize());
        mapper.insert(a);
        return toVO(a);
    }

    @Override
    public void bind(String bizType, Long bizId, List<Long> attachmentIds) {
        Long userId = UserContext.currentUserId();
        Set<Long> incoming = attachmentIds == null ? Set.of() : new HashSet<>(attachmentIds);
        List<Attachment> existing = mapper.selectList(new LambdaQueryWrapper<Attachment>()
                .eq(Attachment::getUserId, userId)
                .eq(Attachment::getBizType, bizType)
                .eq(Attachment::getBizId, bizId));
        for (Attachment a : existing) {
            if (!incoming.contains(a.getId())) {
                ossService.delete(a.getStoredName());
                mapper.deleteById(a.getId());
            }
        }
        if (incoming.isEmpty()) return;
        mapper.update(new LambdaUpdateWrapper<Attachment>()
                .in(Attachment::getId, incoming)
                .eq(Attachment::getUserId, userId)
                .eq(Attachment::getBizType, bizType)
                .set(Attachment::getBizId, bizId));
    }

    @Override
    public List<Long> listIds(String bizType, Long bizId) {
        return mapper.selectList(new LambdaQueryWrapper<Attachment>()
                        .select(Attachment::getId)
                        .eq(Attachment::getUserId, UserContext.currentUserId())
                        .eq(Attachment::getBizType, bizType)
                        .eq(Attachment::getBizId, bizId))
                .stream().map(Attachment::getId).collect(Collectors.toList());
    }

    @Override
    public List<AttachmentVO> list(String bizType, Long bizId) {
        return mapper.selectList(new LambdaQueryWrapper<Attachment>()
                        .eq(Attachment::getUserId, UserContext.currentUserId())
                        .eq(Attachment::getBizType, bizType)
                        .eq(Attachment::getBizId, bizId)
                        .orderByAsc(Attachment::getId))
                .stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public Map<Long, List<Long>> mapIdsByBiz(String bizType, Collection<Long> bizIds) {
        if (bizIds == null || bizIds.isEmpty()) return Map.of();
        return mapper.selectList(new LambdaQueryWrapper<Attachment>()
                        .eq(Attachment::getUserId, UserContext.currentUserId())
                        .eq(Attachment::getBizType, bizType)
                        .in(Attachment::getBizId, bizIds))
                .stream()
                .collect(Collectors.groupingBy(Attachment::getBizId,
                        Collectors.mapping(Attachment::getId, Collectors.toList())));
    }

    @Override
    public void delete(Long id) {
        Attachment a = mapper.selectOne(new LambdaQueryWrapper<Attachment>()
                .eq(Attachment::getId, id)
                .eq(Attachment::getUserId, UserContext.currentUserId()));
        if (a == null) throw new BusinessException(ResultCode.NOT_FOUND, "附件不存在");
        ossService.delete(a.getStoredName());
        mapper.deleteById(id);
    }

    private AttachmentVO toVO(Attachment a) {
        return new AttachmentVO(a.getId(), a.getFilePath(), a.getFileName(),
                a.getMimeType(), a.getSize());
    }
}
