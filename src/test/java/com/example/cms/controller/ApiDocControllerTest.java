package com.example.cms.controller;

import com.example.cms.apidoc.ApiDocCatalog;
import com.example.cms.apidoc.OpenApiDocumentBuilder;
import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.impl.ApiDocServiceImpl;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口文档接口集成测试：使用真实的目录与 OpenAPI 生成器，校验交付物可直接导入 Apifox。
 */
class ApiDocControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        ApiDocServiceImpl service = new ApiDocServiceImpl(new ApiDocCatalog(), new OpenApiDocumentBuilder());
        mockMvc = MockMvcBuilders.standaloneSetup(new ApiDocController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void catalogShouldGroupAllEndpointsByModule() throws Exception {
        mockMvc.perform(get("/api/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(greaterThanOrEqualTo(70)))
                .andExpect(jsonPath("$.data.moduleCount").value(greaterThanOrEqualTo(15)))
                .andExpect(jsonPath("$.data.modules[0].name").isNotEmpty())
                .andExpect(jsonPath("$.data.modules[0].endpoints[0].method").isNotEmpty());
    }

    @Test
    void catalogShouldContainArticleAuditEndpoint() throws Exception {
        mockMvc.perform(get("/api/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.modules[*].endpoints[*].path")
                        .value(org.hamcrest.Matchers.hasItem("/api/articles/{id}/audit")));
    }

    @Test
    void openApiShouldExposeVersionAndPaths() throws Exception {
        mockMvc.perform(get("/api/api-docs/openapi.json"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.openapi").value("3.0.3"))
                .andExpect(jsonPath("$.info.title").value("CMS 内容管理系统接口文档"))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.summary").value("用户登录"))
                .andExpect(jsonPath("$.paths['/api/articles/{id}/audit'].put['x-cms-permission']")
                        .value("article:audit"))
                .andExpect(jsonPath("$.components.schemas.Result.properties.code.type").value("integer"));
    }

    @Test
    void openApiShouldMarkPublicAndProtectedEndpoints() throws Exception {
        mockMvc.perform(get("/api/api-docs/openapi.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/articles'].get.security[0].cookieAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/articles'].get.responses['401']").exists())
                .andExpect(jsonPath("$.paths['/api/articles'].get.responses['403']").exists());
    }
}
