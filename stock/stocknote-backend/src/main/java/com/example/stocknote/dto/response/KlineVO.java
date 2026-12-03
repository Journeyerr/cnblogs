package com.example.stocknote.dto.response;

import lombok.Data;
import java.util.List;

@Data
public class KlineVO {
    private String code;
    private String name;
    private boolean stale;
    private List<KlinePointVO> points;
}
