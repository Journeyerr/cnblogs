package com.example.stocknote.service;

import com.example.stocknote.dto.response.BehaviorTagVO;

import java.util.List;

public interface BehaviorTagService {

    List<BehaviorTagVO> list(String direction);

    void validateManualIds(List<Long> tagIds, String direction);

    void validateRequired(String direction, List<Long> tagIds);
}
