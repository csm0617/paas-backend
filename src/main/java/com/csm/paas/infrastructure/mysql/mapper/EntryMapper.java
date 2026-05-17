package com.csm.paas.infrastructure.mysql.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csm.paas.infrastructure.mysql.entity.EntryEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface EntryMapper extends BaseMapper<EntryEntity> {}
