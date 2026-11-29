package com.example.cms.service;

import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.config.ConfigStore;
import com.example.cms.dto.ConfigItemDTO;
import com.example.cms.dto.ConfigSaveDTO;
import com.example.cms.service.impl.SystemConfigServiceImpl;
import com.example.cms.vo.ConfigGroupVO;
import com.example.cms.vo.ConfigItemVO;
import com.example.cms.vo.ConfigPageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SystemConfigServiceImplTest {

    @TempDir
    Path tempDir;

    private SystemConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        ConfigStore store = new ConfigStore(tempDir.resolve("cms-config.properties").toString());
        store.afterPropertiesSet();
        service = new SystemConfigServiceImpl(store, new CmsCacheManager());
    }

    @Test
    void pageShouldGroupAllDefinitions() {
        ConfigPageVO page = service.page(null);
        assertEquals(5, page.getGroups().size());
        assertNotNull(page.getFilePath());
        assertTrue(page.getFilePath().endsWith("cms-config.properties"));

        ConfigItemVO comment = find(page, "content.comment.enabled");
        assertEquals("true", comment.getValue());
        assertEquals("boolean", comment.getType());
    }

    @Test
    void saveShouldUpdateValuesAndRefreshCache() {
        ConfigSaveDTO dto = single("site.name", "新站点名称");
        service.page(null);
        service.save(dto);

        assertEquals("新站点名称", service.get("site.name", ""));
        assertEquals("新站点名称", service.page(null).getGroups().get(0).getItems().get(0).getValue());

        ConfigSaveDTO invalid = single("content.page.size", "0");
        assertThrows(BusinessException.class, () -> service.save(invalid));
    }

    @Test
    void sensitiveValueShouldBeMaskedAndPreserved() {
        service.save(single("mail.password", "secret-token"));
        assertEquals("secret-token", service.get("mail.password", ""));

        ConfigItemVO password = find(service.page(null), "mail.password");
        assertEquals(SystemConfigServiceImpl.MASK, password.getValue());

        service.save(single("mail.password", SystemConfigServiceImpl.MASK));
        assertEquals("secret-token", service.get("mail.password", ""));
    }

    @Test
    void unknownKeyShouldBeRejected() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.save(single("unknown.key", "value")));
        assertTrue(ex.getMessage().contains("未知配置项"));
    }

    @Test
    void booleanHelperShouldFallbackOnIllegalValue() {
        assertTrue(service.getBoolean("content.audit.enabled", false));
        assertFalse(service.getBoolean("mail.enabled", true));
        assertEquals(10, service.getInt("content.page.size", 20));
    }

    private ConfigSaveDTO single(String key, String value) {
        ConfigItemDTO item = new ConfigItemDTO();
        item.setKey(key);
        item.setValue(value);
        List<ConfigItemDTO> items = new ArrayList<>();
        items.add(item);
        ConfigSaveDTO dto = new ConfigSaveDTO();
        dto.setItems(items);
        return dto;
    }

    private ConfigItemVO find(ConfigPageVO page, String key) {
        for (ConfigGroupVO group : page.getGroups()) {
            for (ConfigItemVO item : group.getItems()) {
                if (key.equals(item.getKey())) {
                    return item;
                }
            }
        }
        throw new AssertionError("配置项不存在：" + key);
    }
}
