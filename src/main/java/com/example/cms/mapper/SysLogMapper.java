package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
 * 日志持久层。
 */
@Mapper
public interface SysLogMapper extends BaseMapper<SysLog> {

    IPage<SysLog> selectLogPage(Page<SysLog> page,
                                @Param("logType") Integer logType,
                                @Param("keyword") String keyword,
                                @Param("startTime") LocalDateTime startTime,
                                @Param("endTime") LocalDateTime endTime);
}
