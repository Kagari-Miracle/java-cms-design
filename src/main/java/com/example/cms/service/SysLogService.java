package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.entity.SysLog;

/**
 * 日志服务。
 */
public interface SysLogService {

    void recordQuietly(SysLog sysLog);

    PageResult<SysLog> page(LogQueryDTO query);
}
