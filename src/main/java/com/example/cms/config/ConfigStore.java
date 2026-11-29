package com.example.cms.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 系统配置属性文件存储。
 * <p>
 * 文件默认放在 war 之外的可写目录：
 * <ul>
 *     <li>优先使用 JVM 参数 -Dcms.config.file=...</li>
 *     <li>Tomcat 环境使用 ${catalina.base}/cms-config/cms-config.properties</li>
 *     <li>普通环境使用 ${user.home}/cms-config/cms-config.properties</li>
 * </ul>
 * 启动时加载，缺少的键自动补默认值；保存时先写临时文件再原子替换，避免写坏配置。
 */
@Component
public class ConfigStore implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(ConfigStore.class);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path file;
    private final Properties properties = new Properties();
    private final Object writeLock = new Object();
    private volatile LocalDateTime loadedAt;

    public ConfigStore(@Value("${cms.config.file:}") String configFile) {
        this.file = resolveFile(configFile);
    }

    @Override
    public void afterPropertiesSet() {
        load();
    }

    public String getFilePath() {
        return file.toAbsolutePath().toString();
    }

    public String getLoadedAt() {
        LocalDateTime time = loadedAt;
        return time == null ? "" : time.format(DATE_TIME);
    }

    /**
     * 返回全部已定义配置项的当前值，按枚举声明顺序排列。
     * 文件缺失的键用默认值补齐，保证调用方永远拿到完整配置。
     */
    public synchronized Map<String, String> snapshot() {
        Map<String, String> values = new LinkedHashMap<>();
        for (ConfigDefinition definition : ConfigDefinition.values()) {
            values.put(definition.getKey(), valueOrDefault(definition));
        }
        return values;
    }

    /**
     * 覆盖写入全部配置。调用方负责校验键与值，这里只做文件与内存同步。
     */
    public synchronized void save(Map<String, String> values) throws IOException {
        Properties backup = new Properties();
        backup.putAll(properties);
        for (ConfigDefinition definition : ConfigDefinition.values()) {
            String value = values.get(definition.getKey());
            properties.setProperty(definition.getKey(), value == null ? definition.getDefaultValue() : value);
        }
        try {
            persist();
        } catch (IOException ex) {
            // 写盘失败时回滚内存值，避免出现“页面显示已生效、重启后丢失”的假成功
            properties.clear();
            properties.putAll(backup);
            throw ex;
        }
        loadedAt = LocalDateTime.now();
    }

    private void load() {
        synchronized (this) {
            boolean created = false;
            if (Files.exists(file)) {
                try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    properties.load(reader);
                } catch (IOException ex) {
                    log.warn("系统配置文件读取失败，将使用默认配置: {}", ex.getMessage());
                }
            } else {
                created = true;
            }
            boolean changed = false;
            for (ConfigDefinition definition : ConfigDefinition.values()) {
                if (!properties.containsKey(definition.getKey())) {
                    properties.setProperty(definition.getKey(), definition.getDefaultValue());
                    changed = true;
                }
            }
            loadedAt = LocalDateTime.now();
            if (created || changed) {
                try {
                    persist();
                } catch (IOException ex) {
                    log.warn("系统配置文件初始化失败（配置仍可在内存中使用）: {}", ex.getMessage());
                }
            }
            log.info("系统配置已加载：{}，共 {} 项", file.toAbsolutePath(), ConfigDefinition.values().length);
        }
    }

    private void persist() throws IOException {
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temporary = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            properties.store(writer, "CMS system configuration");
        }
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String valueOrDefault(ConfigDefinition definition) {
        String value = properties.getProperty(definition.getKey());
        return value == null ? definition.getDefaultValue() : value;
    }

    private static Path resolveFile(String configured) {
        if (configured != null && !configured.isBlank()) {
            return Paths.get(configured.trim());
        }
        String base = System.getProperty("catalina.base");
        if (base == null || base.isBlank()) {
            base = System.getProperty("user.home");
        }
        return Paths.get(base, "cms-config", "cms-config.properties");
    }
}
