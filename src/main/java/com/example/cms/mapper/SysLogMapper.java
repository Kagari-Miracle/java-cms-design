package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.entity.SysLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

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

    /** 导出查询：与分页查询同条件，最多返回 5000 条。 */
    List<SysLog> selectLogList(@Param("logType") Integer logType,
                               @Param("keyword") String keyword,
                               @Param("startTime") LocalDateTime startTime,
                               @Param("endTime") LocalDateTime endTime);

    /** 物理删除指定时间之前的日志，批量执行避免长事务锁表。 */
    int deleteBefore(@Param("before") LocalDateTime before, @Param("limit") int limit);
}
