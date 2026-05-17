package com.csm.paas.infrastructure.mysql.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csm.paas.infrastructure.mysql.entity.ServiceReleaseSeqEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ServiceReleaseSeqMapper extends BaseMapper<ServiceReleaseSeqEntity> {
    @Select("SELECT service_id, next_seq, updated_at FROM service_release_seq WHERE service_id = #{serviceId} FOR UPDATE")
    ServiceReleaseSeqEntity selectForUpdate(String serviceId);
}

