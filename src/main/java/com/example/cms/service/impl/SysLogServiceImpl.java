package com.example.cms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.common.PageResult;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.entity.SysLog;
import com.example.cms.mapper.SysLogMapper;
import com.example.cms.service.SysLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 日志服务实现。日志写入失败不影响业务流程。
 */
@Service
public class SysLogServiceImpl implements SysLogService {

    private static final Logger log = LoggerFactory.getLogger(SysLogServiceImpl.class);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysLogMapper sysLogMapper;

    public SysLogServiceImpl(SysLogMapper sysLogMapper) {
        this.sysLogMapper = sysLogMapper;
    }

    @Override
    public void recordQuietly(SysLog sysLog) {
        try {
            if (sysLog.getCreateTime() == null) {
                sysLog.setCreateTime(LocalDateTime.now());
            }
            sysLogMapper.insert(sysLog);
        } catch (Exception ex) {
            log.warn("日志落库失败: {}", ex.getMessage());
        }
    }

    @Override
    public PageResult<SysLog> page(LogQueryDTO query) {
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        Page<SysLog> page = new Page<>(pageNum, pageSize);
        LocalDateTime start = parse(query.getStartTime(), false);
        LocalDateTime end = parse(query.getEndTime(), true);
        return PageResult.of(sysLogMapper.selectLogPage(page, query.getLogType(),
                trim(query.getKeyword()), start, end));
    }

    private LocalDateTime parse(String value, boolean endOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        try {
            if (text.length() <= 10) {
                LocalDate date = LocalDate.parse(text);
                return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            if (text.contains("T")) {
                return LocalDateTime.parse(text);
            }
            return LocalDateTime.parse(text, DATE_TIME);
        } catch (Exception ex) {
            return null;
        }
    }

    private String trim(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
