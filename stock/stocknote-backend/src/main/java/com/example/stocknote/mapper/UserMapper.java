package com.example.stocknote.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.stocknote.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<User> {
}
