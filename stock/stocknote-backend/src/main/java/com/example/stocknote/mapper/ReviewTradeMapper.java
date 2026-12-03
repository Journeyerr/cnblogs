package com.example.stocknote.mapper;

import com.example.stocknote.entity.ReviewTrade;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ReviewTradeMapper {

    int bind(@Param("reviewId") Long reviewId, @Param("tradeId") Long tradeId);

    int deleteByReviewId(@Param("reviewId") Long reviewId);

    List<Long> selectReviewIdsByTradeId(@Param("tradeId") Long tradeId);

    List<ReviewTrade> selectByReviewIds(@Param("ids") List<Long> ids);
}
