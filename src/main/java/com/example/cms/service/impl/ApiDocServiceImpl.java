package com.example.cms.service.impl;

import com.example.cms.apidoc.ApiDocCatalog;
import com.example.cms.apidoc.OpenApiDocumentBuilder;
import com.example.cms.service.ApiDocService;
import com.example.cms.vo.ApiDocPageVO;
import com.example.cms.vo.ApiEndpointVO;
import com.example.cms.vo.ApiModuleVO;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 接口文档服务实现。清单来自 {@link ApiDocCatalog}，文档由
 * {@link OpenApiDocumentBuilder} 生成，二者共用同一份接口元数据。
 */
@Service
public class ApiDocServiceImpl implements ApiDocService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ApiDocCatalog catalog;
    private final OpenApiDocumentBuilder documentBuilder;

    public ApiDocServiceImpl(ApiDocCatalog catalog, OpenApiDocumentBuilder documentBuilder) {
        this.catalog = catalog;
        this.documentBuilder = documentBuilder;
    }

    @Override
    public ApiDocPageVO page() {
        Map<String, List<ApiEndpointVO>> grouped = new LinkedHashMap<>();
        for (ApiEndpointVO endpoint : catalog.list()) {
            grouped.computeIfAbsent(endpoint.getModule(), key -> new ArrayList<>()).add(endpoint);
        }
        List<ApiModuleVO> modules = new ArrayList<>();
        grouped.forEach((name, endpoints) -> modules.add(new ApiModuleVO(name, endpoints)));
        return new ApiDocPageVO(catalog.list().size(), modules.size(), modules,
                LocalDateTime.now().format(TIME_FORMAT));
    }

    @Override
    public ObjectNode openApi() {
        return documentBuilder.build(catalog.list());
    }
}
