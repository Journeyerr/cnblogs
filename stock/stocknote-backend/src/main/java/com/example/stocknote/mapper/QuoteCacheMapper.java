package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.QuoteCache;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface QuoteCacheMapper extends BaseMapper<QuoteCache> {
}
