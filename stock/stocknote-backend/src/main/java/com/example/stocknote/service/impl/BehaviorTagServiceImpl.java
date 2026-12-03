package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.BehaviorTagVO;
import com.example.stocknote.entity.BehaviorTag;
import com.example.stocknote.mapper.BehaviorTagMapper;
import com.example.stocknote.service.BehaviorTagService;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class BehaviorTagServiceImpl implements BehaviorTagService {

    private final BehaviorTagMapper mapper;

    public BehaviorTagServiceImpl(BehaviorTagMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<BehaviorTagVO> list(String direction) {
        LambdaQueryWrapper<BehaviorTag> w = new LambdaQueryWrapper<BehaviorTag>()
                .eq(BehaviorTag::getEnabled, 1)
                .orderByAsc(BehaviorTag::getSortOrder);
        if (direction != null && !direction.isEmpty()) {
            w.and(q -> q.eq(BehaviorTag::getDirection, direction).or().eq(BehaviorTag::getDirection, "BOTH"));
        }
        return mapper.selectList(w).stream().map(this::toVO).collect(Collectors.toList());
    }

    @Override
    public void validateManualIds(List<Long> tagIds, String direction) {
        if (tagIds == null || tagIds.isEmpty()) return;
        List<Long> distinct = tagIds.stream().distinct().collect(Collectors.toList());
        List<BehaviorTag> tags = mapper.selectBatchIds(distinct);
        if (tags.size() != distinct.size()) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "存在无效的行为标签 ID");
        }
        for (BehaviorTag t : tags) {
            if (t.getEnabled() == null || t.getEnabled() != 1) {
                throw new BusinessException(ResultCode.INVALID_BUSINESS, "标签【" + t.getName() + "】已停用");
            }
            if (!"BOTH".equals(t.getDirection()) && !t.getDirection().equals(direction)) {
                throw new BusinessException(ResultCode.INVALID_BUSINESS, "标签【" + t.getName() + "】不适用于当前交易方向");
            }
        }
        Map<String, Long> countByGroup = tags.stream()
                .collect(Collectors.groupingBy(BehaviorTag::getTagGroup, Collectors.counting()));
        if (countByGroup.values().stream().anyMatch(c -> c > 2)) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "同一分类下最多选择 2 个标签");
        }
    }

    @Override
    public void validateRequired(String direction, List<Long> tagIds) {
        List<Long> ids = tagIds == null ? List.of() : tagIds;
        if (ids.isEmpty()) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "请至少选择一组行为标签");
        }
        List<BehaviorTag> tags = mapper.selectBatchIds(ids);
        Set<String> groups = tags.stream().map(BehaviorTag::getTagGroup).collect(Collectors.toSet());
        List<String> required = new ArrayList<>(List.of("DECISION", "EXECUTION", "EMOTION"));
        if ("SELL".equals(direction)) required.add("SELL_REASON");
        for (String g : required) {
            if (!groups.contains(g)) {
                String name = "DECISION".equals(g) ? "决策依据"
                        : "EXECUTION".equals(g) ? "执行质量"
                        : "EMOTION".equals(g) ? "情绪状态" : "卖出原因";
                throw new BusinessException(ResultCode.INVALID_BUSINESS, "缺少必选标签分组：" + name);
            }
        }
    }

    private BehaviorTagVO toVO(BehaviorTag t) {
        BehaviorTagVO vo = new BehaviorTagVO();
        vo.setId(t.getId());
        vo.setCode(t.getCode());
        vo.setName(t.getName());
        vo.setTagGroup(t.getTagGroup());
        vo.setDirection(t.getDirection());
        vo.setWeight(t.getWeight());
        vo.setDimension(t.getDimension());
        vo.setDescription(t.getDescription());
        vo.setSortOrder(t.getSortOrder());
        return vo;
    }
}
