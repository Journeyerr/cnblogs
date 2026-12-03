package com.example.stocknote.service;

import com.example.stocknote.dto.response.InstrumentVO;
import com.example.stocknote.dto.response.KlineVO;
import com.example.stocknote.entity.Instrument;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface InstrumentService {
    Instrument ensureExists(String code);
    Instrument getById(Long id);
    Instrument getByCode(String code);
    Map<Long, Instrument> mapByIds(Collection<Long> ids);
    List<InstrumentVO> search(String keyword, int limit);
    List<Long> findIdsByKeyword(String keyword);
    InstrumentVO detail(String code);
    KlineVO klines(String code, int limit);
}
