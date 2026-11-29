package com.example.cms.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void firstStartShouldCreateFileWithDefaults() throws Exception {
        Path file = tempDir.resolve("cms-config.properties");
        ConfigStore store = new ConfigStore(file.toString());
        store.afterPropertiesSet();

        assertTrue(Files.exists(file));
        assertEquals("企业级 CMS 内容管理系统", store.snapshot().get("site.name"));
        assertEquals("90", store.snapshot().get("security.log.retention"));
    }

    @Test
    void savedValuesShouldSurviveReload() throws Exception {
        Path file = tempDir.resolve("nested/cms-config.properties");
        ConfigStore first = new ConfigStore(file.toString());
        first.afterPropertiesSet();

        Map<String, String> values = new LinkedHashMap<>(first.snapshot());
        values.put("site.name", "测试站点");
        values.put("content.max.tags", "8");
        first.save(values);

        ConfigStore second = new ConfigStore(file.toString());
        second.afterPropertiesSet();
        assertEquals("测试站点", second.snapshot().get("site.name"));
        assertEquals("8", second.snapshot().get("content.max.tags"));
    }

    @Test
    void missingKeysShouldBeFilledFromDefaults() throws Exception {
        Path file = tempDir.resolve("partial.properties");
        Files.write(file, java.util.List.of("site.name=已有站点"), StandardCharsets.UTF_8);

        ConfigStore store = new ConfigStore(file.toString());
        store.afterPropertiesSet();

        assertEquals("已有站点", store.snapshot().get("site.name"));
        assertEquals("10", store.snapshot().get("content.page.size"));
    }
}
