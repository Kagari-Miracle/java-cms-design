package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.CategoryService;
import com.example.cms.vo.CategoryTreeVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 分类接口集成测试：树结构、表单校验、排序与引用删除。
 */
class CategoryControllerTest {

    private CategoryService categoryService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        categoryService = Mockito.mock(CategoryService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new CategoryController(categoryService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void treeShouldReturnNestedChildren() throws Exception {
        CategoryTreeVO parent = new CategoryTreeVO();
        parent.setId(1L);
        parent.setName("技术");
        parent.setStatus(1);
        CategoryTreeVO child = new CategoryTreeVO();
        child.setId(2L);
        child.setParentId(1L);
        child.setName("Java");
        child.setArticleCount(6L);
        parent.setChildren(Arrays.asList(child));
        when(categoryService.tree(1)).thenReturn(Arrays.asList(parent));

        mockMvc.perform(get("/api/categories").param("status", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].name").value("技术"))
                .andExpect(jsonPath("$.data[0].children[0].name").value("Java"))
                .andExpect(jsonPath("$.data[0].children[0].articleCount").value(6));
    }

    @Test
    void treeShouldAllowEmptyStatus() throws Exception {
        when(categoryService.tree(null)).thenReturn(Arrays.asList());
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        verify(categoryService).tree(null);
    }

    @Test
    void detailShouldReturnCategory() throws Exception {
        CategoryTreeVO vo = new CategoryTreeVO();
        vo.setId(9L);
        vo.setName("数据库");
        vo.setVersion(2);
        when(categoryService.detail(9L)).thenReturn(vo);

        mockMvc.perform(get("/api/categories/9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("数据库"))
                .andExpect(jsonPath("$.data.version").value(2));
    }

    @Test
    void createShouldValidateAndReturnId() throws Exception {
        when(categoryService.create(any())).thenReturn(18L);

        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":0,\"name\":\"后端开发\",\"description\":\"Java 与数据库\",\"sort\":1,\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("新增成功"))
                .andExpect(jsonPath("$.data").value(18));
    }

    @Test
    void createShouldRejectBlankName() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":0,\"name\":\"  \",\"sort\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("分类名称不能为空"));
    }

    @Test
    void createShouldRejectSlashInName() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":0,\"name\":\"Java/Spring\",\"sort\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("分类名称不能包含斜杠"));
    }

    @Test
    void createShouldRejectSortBelowZero() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":0,\"name\":\"后端\",\"sort\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("排序号不能小于 0"));
    }

    @Test
    void updateShouldDelegateWithVersion() throws Exception {
        mockMvc.perform(put("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":2,\"parentId\":0,\"name\":\"后端开发\",\"sort\":1,\"status\":1,\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(categoryService).update(any());
    }

    @Test
    void changeStatusShouldRequireStatusParam() throws Exception {
        mockMvc.perform(put("/api/categories/2/status"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求参数不合法"));
    }

    @Test
    void changeStatusShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/categories/2/status").param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(categoryService).changeStatus(2L, 0);
    }

    @Test
    void sortShouldAcceptBatchItems() throws Exception {
        mockMvc.perform(put("/api/categories/sort")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"id\":1,\"sort\":10},{\"id\":2,\"sort\":20}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(categoryService).sort(any());
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/categories/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(categoryService).delete(eq(3L));
    }
}
