package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.TradeScoreDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TradeScoreDetailMapper extends BaseMapper<TradeScoreDetail> {

    int deleteByTradeId(@Param("tradeId") Long tradeId);

    List<TradeScoreDetail> selectByTradeId(@Param("tradeId") Long tradeId);

    List<TradeScoreDetail> selectByTradeIds(@Param("tradeIds") List<Long> tradeIds);
}
