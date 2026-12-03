package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.request.PositionClearRequest;
import com.example.stocknote.dto.request.TradeSaveRequest;
import com.example.stocknote.dto.response.PositionVO;
import com.example.stocknote.entity.Direction;
import com.example.stocknote.entity.Instrument;
import com.example.stocknote.entity.Trade;
import com.example.stocknote.market.MarketDataFacade;
import com.example.stocknote.market.Quote;
import com.example.stocknote.mapper.TradeMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.InstrumentService;
import com.example.stocknote.service.PositionService;
import com.example.stocknote.service.TradeService;
import com.example.stocknote.util.CostCalculator;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PositionServiceImpl implements PositionService {

    private final TradeMapper tradeMapper;
    private final InstrumentService instrumentService;
    private final MarketDataFacade marketDataFacade;
    private final TradeService tradeService;

    public PositionServiceImpl(TradeMapper tradeMapper,
                               InstrumentService instrumentService,
                               MarketDataFacade marketDataFacade,
                               TradeService tradeService) {
        this.tradeMapper = tradeMapper;
        this.instrumentService = instrumentService;
        this.marketDataFacade = marketDataFacade;
        this.tradeService = tradeService;
    }

    @Override
    public List<PositionVO> list() {
        List<Trade> trades = tradeMapper.selectList(new LambdaQueryWrapper<Trade>()
                .eq(Trade::getUserId, UserContext.currentUserId())
                .orderByAsc(Trade::getInstrumentId)
                .orderByAsc(Trade::getTradeTime)
                .orderByAsc(Trade::getId));
        if (trades.isEmpty()) return new ArrayList<>();

        Map<Long, List<Trade>> byInstrument = trades.stream().collect(Collectors.groupingBy(
                Trade::getInstrumentId, LinkedHashMap::new, Collectors.toList()));
        Map<Long, Instrument> instruments = instrumentService.mapByIds(byInstrument.keySet());

        List<PositionVO> result = new ArrayList<>();
        for (Map.Entry<Long, List<Trade>> entry : byInstrument.entrySet()) {
            CostCalculator.State state = new CostCalculator.State();
            BigDecimal realizedPnl = BigDecimal.ZERO;
            LocalDateTime firstBuyTime = null;
            LocalDateTime lastTradeTime = null;

            for (Trade trade : entry.getValue()) {
                if (trade.getDirection() == Direction.BUY) {
                    if (firstBuyTime == null) firstBuyTime = trade.getTradeTime();
                    CostCalculator.applyBuy(trade, state);
                } else {
                    CostCalculator.applySell(trade, state);
                    if (trade.getRealizedPnl() != null) realizedPnl = realizedPnl.add(trade.getRealizedPnl());
                }
                lastTradeTime = trade.getTradeTime();
            }

            if (state.quantity <= 0) continue;

            Instrument ins = instruments.get(entry.getKey());
            if (ins == null) continue;

            PositionVO vo = new PositionVO();
            vo.setInstrumentId(ins.getId());
            vo.setInstrumentCode(ins.getCode());
            vo.setInstrumentName(ins.getName());
            vo.setQuantity(state.quantity);
            BigDecimal costBasis = state.quantity == 0 ? BigDecimal.ZERO
                    : state.costAmount.divide(BigDecimal.valueOf(state.quantity), 4, RoundingMode.HALF_UP);
            vo.setCostBasis(costBasis.setScale(4, RoundingMode.HALF_UP));
            vo.setCostAmount(state.costAmount.setScale(2, RoundingMode.HALF_UP));
            vo.setRealizedPnl(realizedPnl.setScale(2, RoundingMode.HALF_UP));
            if (firstBuyTime != null) {
                vo.setHoldDays((int) java.time.temporal.ChronoUnit.DAYS.between(
                        firstBuyTime.toLocalDate(), java.time.LocalDate.now()) + 1);
            } else {
                vo.setHoldDays(0);
            }
            vo.setFirstBuyTime(firstBuyTime);
            vo.setLastTradeTime(lastTradeTime);

            BigDecimal lastPrice = null;
            try {
                Quote q = marketDataFacade.quote(ins.getCode());
                if (q != null && q.getPrice() != null && q.getPrice().compareTo(BigDecimal.ZERO) > 0) {
                    lastPrice = q.getPrice();
                    vo.setStale(q.isStale());
                } else {
                    vo.setStale(true);
                }
            } catch (Exception e) {
                vo.setStale(true);
            }
            vo.setLastPrice(lastPrice);
            if (lastPrice != null) {
                BigDecimal marketValue = lastPrice.multiply(BigDecimal.valueOf(state.quantity))
                        .setScale(2, RoundingMode.HALF_UP);
                vo.setMarketValue(marketValue);
                vo.setFloatingPnl(marketValue.subtract(vo.getCostAmount()).setScale(2, RoundingMode.HALF_UP));
            }
            result.add(vo);
        }

        result.sort(Comparator.comparing(PositionVO::getLastTradeTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    @Override
    public PositionVO getByInstrumentId(Long instrumentId) {
        return list().stream()
                .filter(p -> instrumentId.equals(p.getInstrumentId()))
                .findFirst().orElse(null);
    }

    @Override
    public Long clear(Long instrumentId, PositionClearRequest request) {
        PositionVO position = getByInstrumentId(instrumentId);
        if (position == null || position.getQuantity() == null || position.getQuantity() <= 0) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "当前标的没有可清仓的持仓");
        }
        if (request.getTradeTime().isBefore(position.getLastTradeTime())) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "清仓时间不能早于最后一笔交易时间");
        }

        TradeSaveRequest trade = new TradeSaveRequest();
        trade.setInstrumentCode(position.getInstrumentCode());
        trade.setDirection(Direction.SELL);
        trade.setQuantity(position.getQuantity());
        trade.setPrice(request.getPrice());
        trade.setTradeTime(request.getTradeTime());
        trade.setFee(request.getFee() == null ? BigDecimal.ZERO : request.getFee());
        trade.setNote(request.getNote());
        trade.setTagIds(request.getTagIds());
        trade.setHasStopLoss(request.getHasStopLoss());
        trade.setHasTarget(request.getHasTarget());
        trade.setHasPositionPlan(request.getHasPositionPlan());
        return tradeService.create(trade);
    }
}
