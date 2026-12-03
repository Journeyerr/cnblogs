package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.WatchlistItemVO;
import com.example.stocknote.entity.Instrument;
import com.example.stocknote.entity.Watchlist;
import com.example.stocknote.market.MarketDataFacade;
import com.example.stocknote.market.Quote;
import com.example.stocknote.mapper.WatchlistMapper;
import com.example.stocknote.security.UserContext;
import com.example.stocknote.service.InstrumentService;
import com.example.stocknote.service.WatchlistService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class WatchlistServiceImpl implements WatchlistService {

    private final WatchlistMapper mapper;
    private final InstrumentService instrumentService;
    private final MarketDataFacade marketDataFacade;

    public WatchlistServiceImpl(WatchlistMapper mapper,
                                InstrumentService instrumentService,
                                MarketDataFacade marketDataFacade) {
        this.mapper = mapper;
        this.instrumentService = instrumentService;
        this.marketDataFacade = marketDataFacade;
    }

    @Override
    public List<WatchlistItemVO> list() {
        return mapper.selectList(new LambdaQueryWrapper<Watchlist>()
                        .eq(Watchlist::getUserId, UserContext.currentUserId())
                        .orderByDesc(Watchlist::getCreatedAt))
                .stream().map(w -> {
                    Instrument ins = instrumentService.getById(w.getInstrumentId());
                    if (ins == null) return null;
                    WatchlistItemVO vo = new WatchlistItemVO();
                    vo.setId(w.getId());
                    vo.setCode(ins.getCode());
                    vo.setName(ins.getName());
                    Quote q = marketDataFacade.quote(ins.getCode());
                    vo.setLastPrice(q == null ? null : q.getPrice());
                    vo.setChangePercent(q == null ? null : q.getChangePercent());
                    vo.setStale(q != null && q.isStale());
                    return vo;
                }).filter(Objects::nonNull).collect(Collectors.toList());
    }

    @Override
    public void add(String instrumentCode) {
        Instrument ins = instrumentService.ensureExists(instrumentCode);
        Long userId = UserContext.currentUserId();
        Long count = mapper.selectCount(new LambdaQueryWrapper<Watchlist>()
                .eq(Watchlist::getUserId, userId)
                .eq(Watchlist::getInstrumentId, ins.getId()));
        if (count != null && count > 0) {
            throw new BusinessException(ResultCode.INVALID_BUSINESS, "该标的已在自选中");
        }
        Watchlist w = new Watchlist();
        w.setUserId(userId);
        w.setInstrumentId(ins.getId());
        mapper.insert(w);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        mapper.delete(new LambdaQueryWrapper<Watchlist>()
                .eq(Watchlist::getId, id)
                .eq(Watchlist::getUserId, UserContext.currentUserId()));
    }
}
