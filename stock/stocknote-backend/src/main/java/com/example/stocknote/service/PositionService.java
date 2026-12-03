package com.example.stocknote.service;

import com.example.stocknote.dto.response.PositionVO;

import java.util.List;

public interface PositionService {
    List<PositionVO> list();
    PositionVO getByInstrumentId(Long instrumentId);
    Long clear(Long instrumentId, com.example.stocknote.dto.request.PositionClearRequest request);
}
