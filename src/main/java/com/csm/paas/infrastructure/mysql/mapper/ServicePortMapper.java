package com.csm.paas.infrastructure.mysql.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csm.paas.infrastructure.mysql.entity.ServicePortEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ServicePortMapper extends BaseMapper<ServicePortEntity> {}

