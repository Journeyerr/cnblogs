package com.example.stocknote.dto.request;

import javax.validation.constraints.Pattern;
import lombok.Data;

@Data
public class WatchlistAddRequest {
    @Pattern(regexp = "^\\d{6}$")
    private String instrumentCode;
}
