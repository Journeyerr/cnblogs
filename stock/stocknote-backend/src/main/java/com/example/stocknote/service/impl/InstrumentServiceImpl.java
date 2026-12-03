package com.example.stocknote.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.stocknote.common.BusinessException;
import com.example.stocknote.common.ResultCode;
import com.example.stocknote.dto.response.InstrumentVO;
import com.example.stocknote.dto.response.KlinePointVO;
import com.example.stocknote.dto.response.KlineVO;
import com.example.stocknote.entity.Instrument;
import com.example.stocknote.market.adapter.EastmoneySymbolSearchAdapter;
import com.example.stocknote.market.MarketDataFacade;
import com.example.stocknote.market.Quote;
import com.example.stocknote.mapper.InstrumentMapper;
import com.example.stocknote.service.InstrumentService;
import com.example.stocknote.util.SymbolNormalizer;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class InstrumentServiceImpl implements InstrumentService {

    private final InstrumentMapper mapper;
    private final MarketDataFacade marketDataFacade;
    private final EastmoneySymbolSearchAdapter symbolSearchAdapter;

    public InstrumentServiceImpl(InstrumentMapper mapper, MarketDataFacade marketDataFacade,
                                 EastmoneySymbolSearchAdapter symbolSearchAdapter) {
        this.mapper = mapper;
        this.marketDataFacade = marketDataFacade;
        this.symbolSearchAdapter = symbolSearchAdapter;
    }

    @Override
    public Instrument ensureExists(String code) {
        SymbolNormalizer.validate(code);
        Instrument found = getByCode(code);
        if (found != null) return found;
        Instrument i = new Instrument();
        i.setCode(code);
        i.setName(code);
        i.setMarket(SymbolNormalizer.inferMarket(code));
        i.setType(SymbolNormalizer.inferType(code));
        i.setEnabled(1);
        mapper.insert(i);
        fillNameFromNetwork(i);
        return i;
    }

    private void fillNameFromNetwork(Instrument i) {
        List<EastmoneySymbolSearchAdapter.SymbolHit> hits = symbolSearchAdapter.search(i.getCode(), 5);
        for (EastmoneySymbolSearchAdapter.SymbolHit hit : hits) {
            if (hit.getCode().equals(i.getCode())) {
                i.setName(hit.getName());
                mapper.updateById(i);
                return;
            }
        }
    }

    @Override
    public Instrument getById(Long id) { return mapper.selectById(id); }

    @Override
    public Instrument getByCode(String code) {
        return mapper.selectOne(new LambdaQueryWrapper<Instrument>()
                .eq(Instrument::getCode, code));
    }

    @Override
    public Map<Long, Instrument> mapByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<Long, Instrument> result = new HashMap<>();
        for (Instrument i : mapper.selectBatchIds(ids)) result.put(i.getId(), i);
        return result;
    }

    @Override
    public List<InstrumentVO> search(String keyword, int limit) {
        if (keyword == null || keyword.isBlank()) return List.of();
        String kw = keyword.trim();

        List<Instrument> list = new java.util.ArrayList<>();
        List<EastmoneySymbolSearchAdapter.SymbolHit> hits = symbolSearchAdapter.search(kw, limit);
        if (!hits.isEmpty()) {
            for (EastmoneySymbolSearchAdapter.SymbolHit hit : hits) {
                Instrument i = ensureExists(hit.getCode());
                if (i.getName() == null || i.getName().isBlank() || i.getName().equals(i.getCode())) {
                    i.setName(hit.getName());
                    mapper.updateById(i);
                }
                list.add(i);
            }
        } else {
            if (kw.matches("\\d{6}")) {
                Instrument i = getByCode(kw);
                if (i == null) i = ensureExists(kw);
                list.add(i);
            } else {
                list.addAll(mapper.selectList(new LambdaQueryWrapper<Instrument>()
                        .like(Instrument::getName, kw)
                        .or().likeRight(Instrument::getCode, kw)
                        .last("LIMIT " + limit)));
            }
        }

        return list.stream().limit(limit).map(i -> {
            InstrumentVO vo = new InstrumentVO();
            vo.setId(i.getId());
            vo.setCode(i.getCode());
            vo.setName(i.getName());
            vo.setMarket(i.getMarket());
            vo.setType(i.getType());
            fillQuote(vo, marketDataFacade.quote(i.getCode()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<Long> findIdsByKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();
        String kw = keyword.trim();
        return mapper.selectList(new LambdaQueryWrapper<Instrument>()
                .like(Instrument::getCode, kw)
                .or().like(Instrument::getName, kw))
                .stream().map(Instrument::getId).collect(Collectors.toList());
    }

    @Override
    public InstrumentVO detail(String code) {
        Instrument i = getByCode(code);
        if (i == null) {
            if (code == null || !code.matches("\\d{6}")) {
                throw new BusinessException(ResultCode.NOT_FOUND, "标的不存在");
            }
            i = ensureExists(code);
        }
        InstrumentVO vo = new InstrumentVO();
        vo.setId(i.getId());
        vo.setCode(i.getCode());
        vo.setName(i.getName());
        vo.setMarket(i.getMarket());
        vo.setType(i.getType());
        fillQuote(vo, marketDataFacade.quote(code));
        return vo;
    }

    @Override
    public KlineVO klines(String code, int limit) {
        KlineVO vo = new KlineVO();
        vo.setCode(code);
        Instrument i = getByCode(code);
        vo.setName(i == null ? code : i.getName());
        List<com.example.stocknote.market.KlinePoint> src = marketDataFacade.klines(code, limit);
        vo.setStale(src.isEmpty());
        vo.setPoints(src.stream().map(p -> {
            KlinePointVO v = new KlinePointVO();
            v.setDate(p.getDate());
            v.setOpen(p.getOpen());
            v.setHigh(p.getHigh());
            v.setLow(p.getLow());
            v.setClose(p.getClose());
            v.setVolume(p.getVolume());
            v.setMa5(p.getMa5());
            v.setMa10(p.getMa10());
            v.setMa20(p.getMa20());
            return v;
        }).collect(Collectors.toList()));
        return vo;
    }

    private void fillQuote(InstrumentVO vo, Quote q) {
        if (q == null) { vo.setStale(true); return; }
        vo.setLastPrice(q.getPrice());
        vo.setChangePercent(q.getChangePercent());
        vo.setVolume(q.getVolume());
        vo.setStale(q.isStale());
        vo.setFetchedAt(q.getFetchedAt());
    }
}
