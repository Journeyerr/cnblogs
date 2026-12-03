package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.TradeRuleHit;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TradeRuleHitMapper extends BaseMapper<TradeRuleHit> {

    int deleteByTradeId(@Param("tradeId") Long tradeId);

    List<TradeRuleHit> selectByTradeId(@Param("tradeId") Long tradeId);

    List<TradeRuleHit> selectByTradeIds(@Param("tradeIds") List<Long> tradeIds);

    List<TradeRuleHit> selectConfirmedByUserId(@Param("userId") Long userId);
}
