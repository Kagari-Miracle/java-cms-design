package com.example.cms.controller;

import com.example.cms.common.BusinessException;
import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.service.ArticleService;
import com.example.cms.vo.ArticleDetailVO;
import com.example.cms.vo.ArticleVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 文章接口集成测试：覆盖分页、详情、创建校验、提交审核、批量操作、审核与删除。
 */
class ArticleControllerTest {

    private ArticleService articleService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        articleService = Mockito.mock(ArticleService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new ArticleController(articleService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void pageShouldReturnArticlesWithFilters() throws Exception {
        ArticleVO vo = new ArticleVO();
        vo.setId(1L);
        vo.setTitle("Spring 6 全注解整合实践");
        vo.setStatus(2);
        when(articleService.page(any())).thenReturn(
                new PageResult<>(1L, 1L, 10L, Collections.singletonList(vo)));

        mockMvc.perform(get("/api/articles")
                        .param("keyword", "Spring")
                        .param("status", "2")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].title").value("Spring 6 全注解整合实践"))
                .andExpect(jsonPath("$.data.records[0].status").value(2));
    }

    @Test
    void detailShouldReturnContentAndVersion() throws Exception {
        ArticleDetailVO detail = new ArticleDetailVO();
        detail.setId(8L);
        detail.setTitle("多级分类树组装");
        detail.setContent("正文内容");
        detail.setVersion(3);
        when(articleService.detail(8L)).thenReturn(detail);

        mockMvc.perform(get("/api/articles/8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("多级分类树组装"))
                .andExpect(jsonPath("$.data.content").value("正文内容"))
                .andExpect(jsonPath("$.data.version").value(3));
    }

    @Test
    void detailShouldReturn404WhenMissing() throws Exception {
        when(articleService.detail(99L))
                .thenThrow(new BusinessException(ResultCode.NOT_FOUND, "文章不存在"));

        mockMvc.perform(get("/api/articles/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("文章不存在"));
    }

    @Test
    void createShouldValidateAndDelegate() throws Exception {
        when(articleService.create(any(), isNull())).thenReturn(21L);

        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"新文章\",\"content\":\"正文\",\"categoryId\":1,\"isTop\":0,\"tagIds\":[1,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("新增成功"))
                .andExpect(jsonPath("$.data").value(21));

        verify(articleService).create(any(), isNull());
    }

    @Test
    void createShouldRejectMissingTitle() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"正文\",\"categoryId\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("文章标题不能为空"));
    }

    @Test
    void createShouldRejectMissingCategory() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"新文章\",\"content\":\"正文\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择文章分类"));
    }

    @Test
    void updateShouldUseOptimisticLockVersion() throws Exception {
        doNothing().when(articleService).update(any(), isNull());

        mockMvc.perform(put("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"title\":\"修订标题\",\"content\":\"正文\",\"categoryId\":1,\"version\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(articleService).update(any(), isNull());
    }

    @Test
    void updateShouldReturnConflictWhenVersionStale() throws Exception {
        doThrow(new BusinessException(ResultCode.CONFLICT, "文章已被他人修改，请刷新后重试"))
                .when(articleService).update(any(), any());

        mockMvc.perform(put("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":1,\"title\":\"修订标题\",\"content\":\"正文\",\"categoryId\":1,\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("文章已被他人修改，请刷新后重试"));
    }

    @Test
    void submitShouldChangeStatusToPending() throws Exception {
        mockMvc.perform(put("/api/articles/5/submit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("已提交审核"));
        verify(articleService).submit(eq(5L), any());
    }

    @Test
    void batchPublishShouldRequireIds() throws Exception {
        mockMvc.perform(put("/api/articles/batch/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请选择要操作的文章"));
    }

    @Test
    void batchPublishShouldDelegateIds() throws Exception {
        mockMvc.perform(put("/api/articles/batch/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1,2,3]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("发布成功"));
        verify(articleService).batchPublish(eq(java.util.List.of(1L, 2L, 3L)), any());
    }

    @Test
    void batchOfflineShouldDelegateIds() throws Exception {
        mockMvc.perform(put("/api/articles/batch/offline")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1,2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("下架成功"));
        verify(articleService).batchOffline(eq(java.util.List.of(1L, 2L)), any());
    }

    @Test
    void auditShouldRejectMissingResult() throws Exception {
        mockMvc.perform(put("/api/articles/1/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"通过\",\"version\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择审核结果"));
    }

    @Test
    void auditShouldDelegateApprovedResult() throws Exception {
        mockMvc.perform(put("/api/articles/1/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":true,\"remark\":\"内容完整\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("审核完成"));
        verify(articleService).audit(eq(1L), any(), any());
    }

    @Test
    void deleteShouldDelegateToService() throws Exception {
        mockMvc.perform(delete("/api/articles/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(articleService).delete(eq(7L), any());
    }

    @Test
    void malformedJsonShouldReturn400() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请求体格式错误"));
    }
}
