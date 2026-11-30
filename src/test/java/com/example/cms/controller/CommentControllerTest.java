package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.common.PageResult;
import com.example.cms.service.CommentService;
import com.example.cms.vo.CommentVO;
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
import static org.mockito.ArgumentMatchers.anyString;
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
 * 评论接口集成测试：分页、发表校验、审核与删除。
 */
class CommentControllerTest {

    private CommentService commentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        commentService = Mockito.mock(CommentService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new CommentController(commentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void pageShouldReturnComments() throws Exception {
        CommentVO vo = new CommentVO();
        vo.setId(3L);
        vo.setArticleId(1L);
        vo.setContent("写得很清楚");
        vo.setStatus(0);
        when(commentService.page(any())).thenReturn(
                new PageResult<>(1L, 1L, 10L, Collections.singletonList(vo)));

        mockMvc.perform(get("/api/comments").param("status", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].content").value("写得很清楚"))
                .andExpect(jsonPath("$.data.records[0].status").value(0));
    }

    @Test
    void createShouldPassClientIpAndReturnId() throws Exception {
        when(commentService.create(any(), any(), anyString())).thenReturn(12L);

        mockMvc.perform(post("/api/comments")
                        .header("X-Forwarded-For", "203.0.113.8, 10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"articleId\":1,\"content\":\"写得很好，学习了。\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("发表成功，等待审核"))
                .andExpect(jsonPath("$.data").value(12));

        verify(commentService).create(any(), any(), eq("203.0.113.8"));
    }

    @Test
    void createShouldRejectMissingArticle() throws Exception {
        mockMvc.perform(post("/api/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"没有指定文章\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择评论的文章"));
    }

    @Test
    void createShouldRejectBlankContent() throws Exception {
        mockMvc.perform(post("/api/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"articleId\":1,\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("评论内容不能为空"));
    }

    @Test
    void createShouldRejectTooLongContent() throws Exception {
        String content = "评".repeat(1001);
        mockMvc.perform(post("/api/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"articleId\":1,\"content\":\"" + content + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("评论内容不能超过 1000 个字符"));
    }

    @Test
    void auditShouldRejectMissingApproved() throws Exception {
        mockMvc.perform(put("/api/comments/3/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remark\":\"通过\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请选择审核结果"));
    }

    @Test
    void auditShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/comments/3/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"approved\":false,\"remark\":\"包含广告内容\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("审核完成"));
        verify(commentService).audit(eq(3L), any(), any());
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/comments/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(commentService).delete(eq(3L), any());
    }
}
