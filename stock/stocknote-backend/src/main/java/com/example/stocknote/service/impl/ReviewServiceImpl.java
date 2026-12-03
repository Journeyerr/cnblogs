package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.PageResult;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.request.ReviewQuery;
import com.example.stocknote.dto.request.ReviewSaveRequest;
import com.example.stocknote.dto.response.AiReviewResult;
import com.example.stocknote.dto.response.AttachmentVO;
import com.example.stocknote.dto.response.ReviewVO;
import com.example.stocknote.entity.*;
import com.example.stocknote.mapper.*;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Autowired
    private ReviewTradeMapper reviewTradeMapper;
    @Autowired
    private TradeMapper tradeMapper;
    @Autowired
    private AttachmentService attachmentService;
    @Autowired
    private DeepSeekService deepSeekService;

    @Override
    public PageResult<ReviewVO> page(ReviewQuery q) {
        Long userId = UserContext.currentUserId();
        LambdaQueryWrapper<Review> w = new LambdaQueryWrapper<Review>()
                .eq(Review::getUserId, userId)
                .ge(q.getDateStart() != null, Review::getReviewDate, q.getDateStart())
                .le(q.getDateEnd() != null, Review::getReviewDate, q.getDateEnd())
                .orderByDesc(Review::getReviewDate)
                .orderByDesc(Review::getId);
        IPage<Review> p = super.page(new Page<>(q.getPage(), q.getSize()), w);
        return new PageResult<>(toVOList(p.getRecords()), p.getTotal(), q.getPage(), q.getSize());
    }

    @Override
    public ReviewVO getById(Long id) {
        return toVOList(List.of(requireReview(id))).get(0);
    }

    @Override
    public List<ReviewVO> listByTradeId(Long tradeId) {
        List<Long> ids = reviewTradeMapper.selectReviewIdsByTradeId(tradeId);
        if (ids.isEmpty()) return List.of();
        List<Review> reviews = super.list(new LambdaQueryWrapper<Review>()
                .in(Review::getId, ids)
                .eq(Review::getUserId, UserContext.currentUserId()));
        return toVOList(reviews);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ReviewSaveRequest request) {
        validateRelations(request);
        Review review = new Review();
        review.setUserId(UserContext.currentUserId());
        copyRequest(review, request);
        super.save(review);
        saveRelations(review.getId(), request);
        List<String> urls = saveImageUrls(review, request.getAttachmentIds());
        generateAiSummary(review, request, urls);
        return review.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ReviewSaveRequest request) {
        Review review = requireReview(id);
        validateRelations(request);
        copyRequest(review, request);
        super.updateById(review);
        saveRelations(id, request);
        List<String> urls = saveImageUrls(review, request.getAttachmentIds());
        generateAiSummary(review, request, urls);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        requireReview(id);
        reviewTradeMapper.deleteByReviewId(id);
        super.removeById(id);
    }

    private Review requireReview(Long id) {
        Review r = super.getOne(new LambdaQueryWrapper<Review>()
                .eq(Review::getId, id)
                .eq(Review::getUserId, UserContext.currentUserId()));
        if (r == null) throw new BusinessException(ResultCode.NOT_FOUND, "复盘不存在");
        return r;
    }

    private void validateRelations(ReviewSaveRequest request) {
        if (request.getTradeIds() != null && !request.getTradeIds().isEmpty()) {
            List<Trade> trades = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                    .in(Trade::getId, request.getTradeIds())
                    .eq(Trade::getUserId, UserContext.currentUserId()));
            Set<Long> validIds = trades.stream().map(Trade::getId).collect(Collectors.toSet());
            List<Long> filtered = request.getTradeIds().stream()
                    .filter(validIds::contains).distinct().collect(Collectors.toList());
            request.setTradeIds(filtered);
        }
    }

    private void copyRequest(Review review, ReviewSaveRequest request) {
        review.setReviewDate(request.getReviewDate());
        review.setTitle(request.getTitle());
        review.setContent(request.getContent());
        review.setImprovement(request.getImprovement());
        review.setEmotionScore(request.getEmotionScore());
        review.setExecutionScore(request.getExecutionScore());
    }

    private void saveRelations(Long reviewId, ReviewSaveRequest request) {
        reviewTradeMapper.deleteByReviewId(reviewId);
        if (request.getTradeIds() != null) {
            for (Long tradeId : request.getTradeIds()) reviewTradeMapper.bind(reviewId, tradeId);
        }
        attachmentService.bind("REVIEW", reviewId, request.getAttachmentIds());
    }

    private List<String> saveImageUrls(Review review, List<Long> attachmentIds) {
        List<String> urls = new ArrayList<>();
        if (attachmentIds != null && !attachmentIds.isEmpty()) {
            List<AttachmentVO> attachments = attachmentService.list("REVIEW", review.getId());
            urls = attachments.stream().map(AttachmentVO::getUrl).collect(Collectors.toList());
        }
        try {
            super.update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Review>()
                    .eq(Review::getId, review.getId())
                    .set(Review::getImageUrls, MAPPER.writeValueAsString(urls)));
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(ReviewServiceImpl.class)
                    .warn("保存 image_urls 失败（可能迁移未执行）: {}", e.getMessage());
        }
        return urls;
    }

    private void generateAiSummary(Review review, ReviewSaveRequest request, List<String> imageUrls) {
        try {
            AiReviewResult result = deepSeekService.summarizeReview(
                    request.getTitle(), request.getContent(), request.getImprovement(),
                    request.getEmotionScore(), request.getExecutionScore(), imageUrls);
            if (result == null) return;
            String summary = result.getSummary() == null || result.getSummary().isBlank() ? null : result.getSummary();
            String comment = result.getTradeComment() == null || result.getTradeComment().isBlank() ? null : result.getTradeComment();
            super.update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Review>()
                    .eq(Review::getId, review.getId())
                    .set(Review::getAiSummary, summary)
                    .set(Review::getAiTradeRating, result.getTradeRating())
                    .set(Review::getAiTradeComment, comment));
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(ReviewServiceImpl.class)
                    .warn("生成 AI 总结失败（不影响复盘保存）: {}", e.getMessage());
        }
    }

    private List<ReviewVO> toVOList(List<Review> reviews) {
        if (reviews == null || reviews.isEmpty()) return List.of();
        List<Long> ids = reviews.stream().map(Review::getId).collect(Collectors.toList());

        Map<Long, List<Long>> tradeIdsByReview = reviewTradeMapper.selectByReviewIds(ids).stream()
                .collect(Collectors.groupingBy(ReviewTrade::getReviewId,
                        Collectors.mapping(ReviewTrade::getTradeId, Collectors.toList())));
        Map<Long, List<Long>> attachmentMap = attachmentService.mapIdsByBiz("REVIEW", ids);

        List<ReviewVO> result = new ArrayList<>();
        for (Review r : reviews) {
            ReviewVO vo = new ReviewVO();
            vo.setId(r.getId());
            vo.setReviewDate(r.getReviewDate());
            vo.setTradeIds(tradeIdsByReview.getOrDefault(r.getId(), List.of()));
            vo.setTitle(r.getTitle());
            vo.setContent(r.getContent());
            vo.setImprovement(r.getImprovement());
            vo.setEmotionScore(r.getEmotionScore());
            vo.setExecutionScore(r.getExecutionScore());
            vo.setAttachmentIds(attachmentMap.getOrDefault(r.getId(), List.of()));
            vo.setImageUrls(parseImageUrls(r.getImageUrls()));
            vo.setAiSummary(r.getAiSummary());
            vo.setAiTradeRating(r.getAiTradeRating());
            vo.setAiTradeComment(r.getAiTradeComment());
            result.add(vo);
        }
        return result;
    }

    private List<String> parseImageUrls(String json) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return MAPPER.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}
