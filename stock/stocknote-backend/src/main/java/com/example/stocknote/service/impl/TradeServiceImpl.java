package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.PageResult;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.request.TradeQuery;
import com.example.stocknote.dto.request.TradeSaveRequest;
import com.example.stocknote.dto.response.BehaviorTagVO;
import com.example.stocknote.dto.response.PendingTagVO;
import com.example.stocknote.dto.response.RuleHitVO;
import com.example.stocknote.dto.response.ScoreDetailVO;
import com.example.stocknote.dto.response.TradeVO;
import com.example.stocknote.entity.*;
import com.example.stocknote.mapper.TradeBehaviorTagMapper;
import com.example.stocknote.mapper.TradeMapper;
import com.example.stocknote.mapper.TradeRuleHitMapper;
import com.example.stocknote.mapper.TradeScoreDetailMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.*;
import com.example.stocknote.util.CostCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TradeServiceImpl implements TradeService {

    private final TradeMapper tradeMapper;
    private final InstrumentService instrumentService;
    private final AttachmentService attachmentService;
    private final BehaviorTagService behaviorTagService;
    private final TradeBehaviorService tradeBehaviorService;
    private final TradeBehaviorTagMapper tradeTagMapper;
    private final TradeScoreDetailMapper detailMapper;
    private final TradeRuleHitMapper hitMapper;

    public TradeServiceImpl(TradeMapper tradeMapper,
                            InstrumentService instrumentService,
                            AttachmentService attachmentService,
                            BehaviorTagService behaviorTagService,
                            TradeBehaviorService tradeBehaviorService,
                            TradeBehaviorTagMapper tradeTagMapper,
                            TradeScoreDetailMapper detailMapper,
                            TradeRuleHitMapper hitMapper) {
        this.tradeMapper = tradeMapper;
        this.instrumentService = instrumentService;
        this.attachmentService = attachmentService;
        this.behaviorTagService = behaviorTagService;
        this.tradeBehaviorService = tradeBehaviorService;
        this.tradeTagMapper = tradeTagMapper;
        this.detailMapper = detailMapper;
        this.hitMapper = hitMapper;
    }

    @Override
    public PageResult<TradeVO> page(TradeQuery q) {
        Long userId = UserContext.currentUserId();
        Long instrumentId = q.getInstrumentId();
        if (instrumentId == null && q.getInstrumentCode() != null && !q.getInstrumentCode().isBlank()) {
            Instrument ins = instrumentService.getByCode(q.getInstrumentCode().trim());
            if (ins == null) return new PageResult<>(List.of(), 0, q.getPage(), q.getSize());
            instrumentId = ins.getId();
        }

        List<Long> keywordIds = null;
        if (q.getKeyword() != null && !q.getKeyword().isBlank()) {
            keywordIds = instrumentService.findIdsByKeyword(q.getKeyword());
            if (keywordIds.isEmpty()) return new PageResult<>(List.of(), 0, q.getPage(), q.getSize());
        }

        LambdaQueryWrapper<Trade> w = new LambdaQueryWrapper<Trade>()
                .eq(Trade::getUserId, userId)
                .eq(instrumentId != null, Trade::getInstrumentId, instrumentId)
                .in(keywordIds != null, Trade::getInstrumentId, keywordIds)
                .ge(q.getStart() != null, Trade::getTradeTime, q.getStart())
                .le(q.getEnd() != null, Trade::getTradeTime, q.getEnd())
                .eq(q.getDirection() != null, Trade::getDirection, q.getDirection())
                .orderByDesc(Trade::getTradeTime)
                .orderByDesc(Trade::getId);

        Page<Trade> page = tradeMapper.selectPage(new Page<>(q.getPage(), q.getSize()), w);
        return new PageResult<>(toVOList(page.getRecords()), page.getTotal(), q.getPage(), q.getSize());
    }

    @Override
    public TradeVO getById(Long id) {
        return toVOList(List.of(requireTrade(id))).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TradeSaveRequest request) {
        Instrument instrument = instrumentService.ensureExists(request.getInstrumentCode());
        behaviorTagService.validateManualIds(request.getTagIds(), request.getDirection().name());
        behaviorTagService.validateRequired(request.getDirection().name(), request.getTagIds());

        Trade trade = new Trade();
        trade.setUserId(UserContext.currentUserId());
        trade.setInstrumentId(instrument.getId());
        copyRequest(trade, request);
        tradeMapper.insert(trade);

        tradeBehaviorService.apply(trade, request.getTagIds());
        attachmentService.bind("TRADE", trade.getId(), request.getAttachmentIds());
        replay(instrument.getId());
        return trade.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TradeSaveRequest request) {
        Trade trade = requireTrade(id);
        Long oldInstrumentId = trade.getInstrumentId();

        Instrument instrument = instrumentService.ensureExists(request.getInstrumentCode());
        behaviorTagService.validateManualIds(request.getTagIds(), request.getDirection().name());
        behaviorTagService.validateRequired(request.getDirection().name(), request.getTagIds());

        trade.setInstrumentId(instrument.getId());
        copyRequest(trade, request);
        tradeMapper.updateById(trade);

        tradeBehaviorService.apply(trade, request.getTagIds());
        attachmentService.bind("TRADE", id, request.getAttachmentIds());

        replay(instrument.getId());
        if (!Objects.equals(oldInstrumentId, instrument.getId())) replay(oldInstrumentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Trade trade = requireTrade(id);
        Long instrumentId = trade.getInstrumentId();
        tradeBehaviorService.removeAll(id);
        tradeMapper.deleteById(id);
        replay(instrumentId);
    }

    private Trade requireTrade(Long id) {
        Trade trade = tradeMapper.selectOne(new LambdaQueryWrapper<Trade>()
                .eq(Trade::getId, id)
                .eq(Trade::getUserId, UserContext.currentUserId()));
        if (trade == null) throw new BusinessException(ResultCode.NOT_FOUND, "交易记录不存在");
        return trade;
    }

    private void copyRequest(Trade trade, TradeSaveRequest request) {
        trade.setDirection(request.getDirection());
        trade.setTradeTime(request.getTradeTime());
        trade.setPrice(request.getPrice());
        trade.setQuantity(request.getQuantity());
        trade.setFee(request.getFee() == null ? BigDecimal.ZERO : request.getFee());
        trade.setHasStopLoss(Boolean.TRUE.equals(request.getHasStopLoss()));
        trade.setHasTarget(Boolean.TRUE.equals(request.getHasTarget()));
        trade.setHasPositionPlan(Boolean.TRUE.equals(request.getHasPositionPlan()));
        trade.setNote(request.getNote());
    }

    private void replay(Long instrumentId) {
        List<Trade> trades = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                .eq(Trade::getUserId, UserContext.currentUserId())
                .eq(Trade::getInstrumentId, instrumentId)
                .orderByAsc(Trade::getTradeTime)
                .orderByAsc(Trade::getId));

        CostCalculator.State state = new CostCalculator.State();
        for (Trade trade : trades) {
            if (trade.getDirection() == Direction.BUY) {
                CostCalculator.applyBuy(trade, state);
            } else {
                CostCalculator.applySell(trade, state);
            }
            tradeMapper.updateById(trade);
        }
    }

    private List<TradeVO> toVOList(List<Trade> trades) {
        if (trades == null || trades.isEmpty()) return List.of();
        List<Long> ids = trades.stream().map(Trade::getId).collect(Collectors.toList());
        Set<Long> instrumentIds = trades.stream().map(Trade::getInstrumentId).collect(Collectors.toSet());
        Map<Long, Instrument> instruments = instrumentService.mapByIds(instrumentIds);

        Map<Long, List<Long>> attachmentMap = attachmentService.mapIdsByBiz("TRADE", ids);
        Map<Long, List<TradeBehaviorTag>> tagMap = tradeTagMapper.selectByTradeIds(ids).stream()
                .collect(Collectors.groupingBy(TradeBehaviorTag::getTradeId));
        Map<Long, List<TradeScoreDetail>> detailMap = detailMapper.selectByTradeIds(ids).stream()
                .collect(Collectors.groupingBy(TradeScoreDetail::getTradeId));
        Map<Long, List<TradeRuleHit>> hitMap = hitMapper.selectByTradeIds(ids).stream()
                .collect(Collectors.groupingBy(TradeRuleHit::getTradeId));

        return trades.stream().map(t -> {
            TradeVO vo = new TradeVO();
            vo.setId(t.getId());
            Instrument ins = instruments.get(t.getInstrumentId());
            vo.setInstrumentCode(ins == null ? null : ins.getCode());
            vo.setInstrumentName(ins == null ? null : ins.getName());
            vo.setDirection(t.getDirection());
            vo.setTradeTime(t.getTradeTime());
            vo.setPrice(t.getPrice());
            vo.setQuantity(t.getQuantity());
            vo.setFee(t.getFee());
            vo.setHasStopLoss(t.getHasStopLoss());
            vo.setHasTarget(t.getHasTarget());
            vo.setHasPositionPlan(t.getHasPositionPlan());
            vo.setPlanScore(t.getPlanScore());
            vo.setDisciplineScore(t.getDisciplineScore());
            vo.setEmotionScore(t.getEmotionScore());
            vo.setConsistencyScore(t.getConsistencyScore());
            vo.setProcessScore(t.getProcessScore());
            vo.setResultScore(t.getResultScore());
            vo.setNote(t.getNote());
            vo.setRealizedPnl(t.getRealizedPnl());
            vo.setCostBasisAfter(t.getCostBasisAfter());
            vo.setQuantityAfter(t.getQuantityAfter());
            vo.setCreatedAt(t.getCreatedAt());
            vo.setTags(tagMap.getOrDefault(t.getId(), List.of()).stream()
                    .filter(r -> "CONFIRMED".equals(r.getStatus()))
                    .map(r -> {
                        BehaviorTagVO v = new BehaviorTagVO();
                        v.setId(r.getTagId());
                        v.setCode(r.getTagCodeSnapshot());
                        v.setName(r.getTagNameSnapshot());
                        v.setWeight(r.getWeightSnapshot());
                        v.setDimension(r.getDimensionSnapshot());
                        return v;
                    }).collect(Collectors.toList()));
            vo.setScoreDetails(detailMap.getOrDefault(t.getId(), List.of()).stream().map(d -> {
                ScoreDetailVO v = new ScoreDetailVO();
                v.setDimension(d.getDimension());
                v.setItemCode(d.getItemCode());
                v.setItemName(d.getItemName());
                v.setScoreChange(d.getScoreChange());
                v.setSource(d.getSource());
                v.setReason(d.getReason());
                return v;
            }).collect(Collectors.toList()));
            vo.setRuleHits(hitMap.getOrDefault(t.getId(), List.of()).stream().map(h -> {
                RuleHitVO v = new RuleHitVO();
                v.setId(h.getId());
                v.setRuleCode(h.getRuleCode());
                v.setRuleName(h.getRuleName());
                v.setDimension(h.getDimension());
                v.setDeduction(h.getDeduction());
                v.setTagCode(h.getTagCode());
                v.setReason(h.getReason());
                v.setStatus(h.getStatus());
                return v;
            }).collect(Collectors.toList()));
            vo.setPendingTags(tagMap.getOrDefault(t.getId(), List.of()).stream()
                    .filter(r -> "PENDING".equals(r.getStatus()))
                    .map(r -> {
                        PendingTagVO v = new PendingTagVO();
                        v.setId(r.getId());
                        v.setCode(r.getTagCodeSnapshot());
                        v.setName(r.getTagNameSnapshot());
                        v.setRuleCode(r.getRuleCode());
                        v.setReason(r.getReason());
                        return v;
                    }).collect(Collectors.toList()));
            vo.setAttachmentIds(attachmentMap.getOrDefault(t.getId(), List.of()));
            return vo;
        }).collect(Collectors.toList());
    }
}
