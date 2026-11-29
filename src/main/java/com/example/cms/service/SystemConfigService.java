package com.example.cms.service;

import com.example.cms.dto.ConfigSaveDTO;
import com.example.cms.vo.ConfigPageVO;

/**
 * 系统配置服务。读取走 LocalCache，保存后写属性文件并主动失效缓存。
 */
public interface SystemConfigService {

    ConfigPageVO page(String group);

    String get(String key, String defaultValue);

    int getInt(String key, int defaultValue);

    boolean getBoolean(String key, boolean defaultValue);

    ConfigPageVO save(ConfigSaveDTO dto);
}
