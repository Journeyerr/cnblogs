package com.example.stocknote.service;

import com.example.stocknote.dto.response.WatchlistItemVO;
import java.util.List;

public interface WatchlistService {
    List<WatchlistItemVO> list();
    void add(String instrumentCode);
    void remove(Long id);
}
