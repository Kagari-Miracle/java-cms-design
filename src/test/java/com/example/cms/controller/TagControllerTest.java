package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.common.PageResult;
import com.example.cms.service.TagService;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.TagVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;
import java.util.Collections;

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
 * 标签接口集成测试：分页、选项、标签文章、合并与删除。
 */
class TagControllerTest {

    private TagService tagService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        tagService = Mockito.mock(TagService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new TagController(tagService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void pageShouldReturnTagUsage() throws Exception {
        TagVO vo = new TagVO();
        vo.setId(1L);
        vo.setName("Spring");
        vo.setArticleCount(8L);
        when(tagService.page(any())).thenReturn(new PageResult<>(1L, 1L, 10L, Collections.singletonList(vo)));

        mockMvc.perform(get("/api/tags").param("keyword", "Spring"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[0].name").value("Spring"))
                .andExpect(jsonPath("$.data.records[0].articleCount").value(8));
    }

    @Test
    void optionsShouldReturnEnabledTags() throws Exception {
        TagVO first = new TagVO();
        first.setId(1L);
        first.setName("Spring");
        TagVO second = new TagVO();
        second.setId(2L);
        second.setName("MyBatis");
        when(tagService.options()).thenReturn(Arrays.asList(first, second));

        mockMvc.perform(get("/api/tags/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[1].name").value("MyBatis"));
    }

    @Test
    void articlesShouldDelegatePaging() throws Exception {
        ArticleVO article = new ArticleVO();
        article.setId(5L);
        article.setTitle("标签文章");
        when(tagService.articlesByTag(1L, 2L, 20L))
                .thenReturn(new PageResult<>(1L, 2L, 20L, Collections.singletonList(article)));

        mockMvc.perform(get("/api/tags/1/articles").param("pageNum", "2").param("pageSize", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageNum").value(2))
                .andExpect(jsonPath("$.data.records[0].title").value("标签文章"));
    }

    @Test
    void createShouldValidateAndReturnId() throws Exception {
        when(tagService.create(any())).thenReturn(9L);

        mockMvc.perform(post("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Spring\",\"color\":\"#2d9d63\",\"description\":\"Spring 框架\",\"sort\":0,\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("新增成功"))
                .andExpect(jsonPath("$.data").value(9));
    }

    @Test
    void createShouldRejectBlankName() throws Exception {
        mockMvc.perform(post("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"color\":\"#2d9d63\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("标签名称不能为空"));
    }

    @Test
    void updateShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/tags")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"name\":\"Spring\",\"color\":\"#2d9d63\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(tagService).update(any());
    }

    @Test
    void mergeShouldRequireTarget() throws Exception {
        mockMvc.perform(put("/api/tags/1/merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择要合并到的目标标签"));
    }

    @Test
    void mergeShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/tags/1/merge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"targetId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("合并成功"));
        verify(tagService).merge(1L, 2L);
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/tags/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(tagService).delete(eq(4L));
    }
}
