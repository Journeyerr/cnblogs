package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.Instrument;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface InstrumentMapper extends BaseMapper<Instrument> {
}
