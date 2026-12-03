package com.example.stocknote.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class RecentVO {
    private List<TradeVO> trades;
    private List<ReviewVO> reviews;
}
