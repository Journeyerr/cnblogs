package com.example.stocknote.mapper;

import com.example.stocknote.dto.response.DashboardSummaryVO;
import com.example.stocknote.dto.response.MonthlyPnlVO;
import com.example.stocknote.dto.response.PnlByInstrumentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DashboardMapper {

    DashboardSummaryVO summary(@Param("userId") Long userId);

    List<MonthlyPnlVO> monthlyPnl(@Param("userId") Long userId, @Param("year") Integer year);

    List<PnlByInstrumentVO> pnlByInstrument(@Param("userId") Long userId);
}
