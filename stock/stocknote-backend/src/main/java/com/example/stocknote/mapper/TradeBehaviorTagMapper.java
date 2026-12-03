package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.TradeBehaviorTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TradeBehaviorTagMapper extends BaseMapper<TradeBehaviorTag> {

    int deleteByTradeId(@Param("tradeId") Long tradeId);

    int deleteManualByTradeId(@Param("tradeId") Long tradeId);

    int deleteRuleByTradeId(@Param("tradeId") Long tradeId);

    List<TradeBehaviorTag> selectConfirmedByUserId(@Param("userId") Long userId);

    List<TradeBehaviorTag> selectByTradeId(@Param("tradeId") Long tradeId);

    List<TradeBehaviorTag> selectByTradeIds(@Param("tradeIds") List<Long> tradeIds);
}
