package com.example.cms.service.impl;

import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.config.ConfigDefinition;
import com.example.cms.config.ConfigStore;
import com.example.cms.dto.ConfigItemDTO;
import com.example.cms.dto.ConfigSaveDTO;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.ConfigGroupVO;
import com.example.cms.vo.ConfigItemVO;
import com.example.cms.vo.ConfigPageVO;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统配置实现。
 * <p>
 * 配置值保存在 war 之外的属性文件中；读取时经 LocalCache 缓存 300 秒，
 * 保存成功后写盘并清理缓存，保证同进程内立即生效。
 */
@Service
public class SystemConfigServiceImpl implements SystemConfigService {

    /** 敏感值回显占位符；提交该值表示“保持原值不变”。 */
    public static final String MASK = "******";

    private final ConfigStore configStore;
    private final CmsCacheManager cacheManager;

    public SystemConfigServiceImpl(ConfigStore configStore, CmsCacheManager cacheManager) {
        this.configStore = configStore;
        this.cacheManager = cacheManager;
    }

    @Override
    public ConfigPageVO page(String group) {
        Map<String, String> values = rawValues();
        Map<String, ConfigGroupVO> groups = new LinkedHashMap<>();
        for (ConfigDefinition definition : ConfigDefinition.values()) {
            if (group != null && !group.isBlank() && !definition.getGroup().equals(group)) {
                continue;
            }
            ConfigGroupVO groupVO = groups.computeIfAbsent(definition.getGroup(), key -> {
                ConfigGroupVO vo = new ConfigGroupVO();
                vo.setGroup(key);
                vo.setGroupLabel(definition.getGroupLabel());
                return vo;
            });
            groupVO.getItems().add(toItem(definition, values.get(definition.getKey())));
        }
        ConfigPageVO page = new ConfigPageVO();
        page.setFilePath(configStore.getFilePath());
        page.setLoadedAt(configStore.getLoadedAt());
        page.setGroups(new ArrayList<>(groups.values()));
        return page;
    }

    @Override
    public String get(String key, String defaultValue) {
        String value = rawValues().get(key);
        return value == null ? defaultValue : value;
    }

    @Override
    public int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(get(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key, String.valueOf(defaultValue));
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        return defaultValue;
    }

    @Override
    public ConfigPageVO save(ConfigSaveDTO dto) {
        if (dto == null || dto.getItems().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请至少提交一项配置");
        }
        Map<String, String> updated = new LinkedHashMap<>(rawValues());
        for (ConfigItemDTO item : dto.getItems()) {
            ConfigDefinition definition = ConfigDefinition.of(item.getKey());
            if (definition == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "未知配置项：" + item.getKey());
            }
            String value = item.getValue();
            if (definition.isSensitive() && MASK.equals(value)) {
                continue;
            }
            updated.put(definition.getKey(), normalize(definition, value));
        }
        try {
            configStore.save(updated);
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "配置写盘失败：" + ex.getMessage());
        }
        cacheManager.evictConfig();
        return page(null);
    }

    /** 按定义类型做基础校验与归一化，避免把非法值写进配置文件。 */
    private String normalize(ConfigDefinition definition, String value) {
        String text = value == null ? "" : value;
        switch (definition.getType()) {
            case "number" -> {
                int number;
                try {
                    number = Integer.parseInt(text.trim());
                } catch (NumberFormatException ex) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            definition.getLabel() + "必须为整数");
                }
                if (number < 0) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            definition.getLabel() + "不能小于 0");
                }
                if ("content.page.size".equals(definition.getKey())
                        && (number < 1 || number > 100)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            "默认每页条数必须在 1 到 100 之间");
                }
                if ("content.max.tags".equals(definition.getKey())
                        && (number < 1 || number > 20)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            "单篇最大标签数必须在 1 到 20 之间");
                }
                if ("security.log.retention".equals(definition.getKey())
                        && (number < 1 || number > 3650)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            "日志保留天数必须在 1 到 3650 之间");
                }
                return String.valueOf(number);
            }
            case "boolean" -> {
                String normalized = text.trim().toLowerCase();
                if (!"true".equals(normalized) && !"false".equals(normalized)) {
                    throw new BusinessException(ResultCode.BAD_REQUEST,
                            definition.getLabel() + "只能为 true 或 false");
                }
                return normalized;
            }
            default -> {
                String trimmed = text.trim();
                if ("site.name".equals(definition.getKey()) && trimmed.isEmpty()) {
                    throw new BusinessException(ResultCode.BAD_REQUEST, "站点名称不能为空");
                }
                return trimmed;
            }
        }
    }

    private ConfigItemVO toItem(ConfigDefinition definition, String rawValue) {
        ConfigItemVO item = new ConfigItemVO();
        item.setGroup(definition.getGroup());
        item.setGroupLabel(definition.getGroupLabel());
        item.setKey(definition.getKey());
        item.setLabel(definition.getLabel());
        item.setType(definition.getType());
        item.setDescription(definition.getDescription());
        item.setSensitive(definition.isSensitive());
        String value = rawValue == null ? definition.getDefaultValue() : rawValue;
        if (definition.isSensitive() && !value.isEmpty()) {
            item.setValue(MASK);
        } else {
            item.setValue(value);
        }
        return item;
    }

    /** 配置读取统一走缓存，避免每个请求都读文件或遍历 Properties。 */
    private Map<String, String> rawValues() {
        Map<String, String> values = cacheManager.getConfig("values",
                () -> Collections.unmodifiableMap(configStore.snapshot()));
        return values == null ? Collections.emptyMap() : values;
    }
}
