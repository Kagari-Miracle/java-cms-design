package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.common.PageResult;
import com.example.cms.service.AttachmentService;
import com.example.cms.vo.AttachmentFile;
import com.example.cms.vo.AttachmentVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 附件接口集成测试：分页、multipart 上传、流式下载与删除。
 */
class AttachmentControllerTest {

    @TempDir
    Path tempDir;

    private AttachmentService attachmentService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        attachmentService = Mockito.mock(AttachmentService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new AttachmentController(attachmentService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void pageShouldReturnRecords() throws Exception {
        AttachmentVO vo = new AttachmentVO();
        vo.setId(1L);
        vo.setOriginalName("架构图.png");
        vo.setFileSize(2048L);
        when(attachmentService.page(any())).thenReturn(
                new PageResult<>(1L, 1L, 10L, Collections.singletonList(vo)));

        mockMvc.perform(get("/api/attachments").param("articleId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].originalName").value("架构图.png"))
                .andExpect(jsonPath("$.data.records[0].fileSize").value(2048));
    }

    @Test
    void uploadShouldReturnId() throws Exception {
        when(attachmentService.upload(any(), eq(1L), any())).thenReturn(6L);
        MockMultipartFile file = new MockMultipartFile(
                "file", "demo.png", "image/png", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/attachments")
                        .file(file)
                        .param("articleId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("上传成功"))
                .andExpect(jsonPath("$.data").value(6));

        verify(attachmentService).upload(any(), eq(1L), any());
    }

    @Test
    void downloadShouldStreamFileWithEncodedName() throws Exception {
        byte[] bytes = "file-content".getBytes(StandardCharsets.UTF_8);
        Path path = Files.write(tempDir.resolve("stored.png"), bytes);
        when(attachmentService.prepareDownload(3L))
                .thenReturn(new AttachmentFile("截图 1.png", "image/png", bytes.length, path));

        mockMvc.perform(get("/api/attachments/3/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("Content-Disposition",
                        containsString("filename*=UTF-8''")))
                .andExpect(content().bytes(bytes));
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/attachments/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(attachmentService).delete(eq(3L), any());
    }
}
