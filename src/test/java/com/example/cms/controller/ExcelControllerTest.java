package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.service.ExcelService;
import com.example.cms.vo.ExcelFileVO;
import com.example.cms.vo.ImportErrorVO;
import com.example.cms.vo.ImportResultVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Excel 接口集成测试：模板下载、条件导出、multipart 导入与日志导出。
 */
class ExcelControllerTest {

    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private ExcelService excelService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        excelService = Mockito.mock(ExcelService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new ExcelController(excelService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void templateShouldReturnDownloadHeaders() throws Exception {
        ExcelFileVO file = new ExcelFileVO();
        file.setFileName("文章导入模板.xlsx");
        file.setContent(new byte[]{1, 2, 3});
        when(excelService.articleTemplate()).thenReturn(file);

        mockMvc.perform(get("/api/excel/articles/template"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("filename*=UTF-8''")))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().contentType(XLSX))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
    }

    @Test
    void exportShouldPassFiltersToService() throws Exception {
        ExcelFileVO file = new ExcelFileVO();
        file.setFileName("文章列表.xlsx");
        file.setContent(new byte[]{9});
        when(excelService.exportArticles(any())).thenReturn(file);

        mockMvc.perform(get("/api/excel/articles/export")
                        .param("keyword", "Spring")
                        .param("status", "2")
                        .param("categoryId", "1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(XLSX));

        ArgumentCaptor<ArticleQueryDTO> captor = ArgumentCaptor.forClass(ArticleQueryDTO.class);
        verify(excelService).exportArticles(captor.capture());
        assertEquals("Spring", captor.getValue().getKeyword());
        assertEquals(2, captor.getValue().getStatus());
        assertEquals(1L, captor.getValue().getCategoryId());
    }

    @Test
    void importShouldReturnRowErrors() throws Exception {
        ImportResultVO result = new ImportResultVO();
        result.setTotal(2);
        result.setSuccessCount(0);
        result.setFailCount(2);
        result.setMessage("存在校验错误，本次未导入任何数据");
        ImportErrorVO error = new ImportErrorVO();
        error.setRowNo(2);
        error.setColumn("标题");
        error.setMessage("标题不能为空");
        result.setErrors(Arrays.asList(error));
        when(excelService.importArticles(any(), any())).thenReturn(result);

        MockMultipartFile file = new MockMultipartFile(
                "file", "articles.xlsx", XLSX, new byte[]{1, 2});
        mockMvc.perform(multipart("/api/excel/articles/import").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.failCount").value(2))
                .andExpect(jsonPath("$.data.errors[0].rowNo").value(2))
                .andExpect(jsonPath("$.data.errors[0].column").value("标题"));
    }

    @Test
    void exportOperationLogsShouldForceLogTypeOne() throws Exception {
        ExcelFileVO file = new ExcelFileVO();
        file.setFileName("操作日志.xlsx");
        file.setContent(new byte[]{5});
        when(excelService.exportLogs(any())).thenReturn(file);

        mockMvc.perform(get("/api/excel/logs/operation/export").param("keyword", "文章"))
                .andExpect(status().isOk());

        ArgumentCaptor<LogQueryDTO> captor = ArgumentCaptor.forClass(LogQueryDTO.class);
        verify(excelService).exportLogs(captor.capture());
        assertEquals(1, captor.getValue().getLogType());
    }

    @Test
    void exportLoginLogsShouldForceLogTypeTwo() throws Exception {
        ExcelFileVO file = new ExcelFileVO();
        file.setFileName("登录日志.xlsx");
        file.setContent(new byte[]{6});
        when(excelService.exportLogs(any())).thenReturn(file);

        mockMvc.perform(get("/api/excel/logs/login/export"))
                .andExpect(status().isOk());

        ArgumentCaptor<LogQueryDTO> captor = ArgumentCaptor.forClass(LogQueryDTO.class);
        verify(excelService).exportLogs(captor.capture());
        assertEquals(2, captor.getValue().getLogType());
    }
}
