package com.example.cms.service;

import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysArticle;
import com.example.cms.entity.SysCategory;
import com.example.cms.entity.SysLog;
import com.example.cms.entity.SysTag;
import com.example.cms.excel.SimpleXlsxReader;
import com.example.cms.excel.SimpleXlsxWriter;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysArticleTagMapper;
import com.example.cms.mapper.SysCategoryMapper;
import com.example.cms.mapper.SysLogMapper;
import com.example.cms.mapper.SysTagMapper;
import com.example.cms.service.impl.ExcelServiceImpl;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.ExcelFileVO;
import com.example.cms.vo.ImportResultVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExcelServiceImplTest {

    private static final List<String> IMPORT_HEADERS = List.of(
            "标题", "摘要", "正文", "分类ID", "置顶(0/1)", "标签(逗号分隔)");

    private SysArticleMapper articleMapper;
    private SysLogMapper logMapper;
    private SysCategoryMapper categoryMapper;
    private SysTagMapper tagMapper;
    private SysArticleTagMapper articleTagMapper;
    private CategoryService categoryService;
    private ExcelServiceImpl service;

    @BeforeEach
    void setUp() {
        articleMapper = Mockito.mock(SysArticleMapper.class);
        logMapper = Mockito.mock(SysLogMapper.class);
        categoryMapper = Mockito.mock(SysCategoryMapper.class);
        tagMapper = Mockito.mock(SysTagMapper.class);
        articleTagMapper = Mockito.mock(SysArticleTagMapper.class);
        categoryService = Mockito.mock(CategoryService.class);
        service = new ExcelServiceImpl(articleMapper, logMapper, categoryMapper, tagMapper,
                articleTagMapper, categoryService, new CmsCacheManager());
    }

    @Test
    void validImportShouldInsertDraftAndBindTags() {
        when(categoryMapper.selectList(any())).thenReturn(List.of(category(1L, "技术", 1)));
        when(tagMapper.selectList(any())).thenReturn(List.of(tag(5L, "Java", 1)));
        when(articleMapper.insert(any(SysArticle.class))).thenAnswer(invocation -> {
            SysArticle article = invocation.getArgument(0);
            article.setId(100L);
            return 1;
        });

        ImportResultVO result = service.importArticles(fileWith(row(
                "Spring 实战", "摘要", "正文内容", "1", "1", "Java")), loginUser());

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getSuccessCount());
        assertEquals(0, result.getFailCount());
        verify(articleMapper).insert(any(SysArticle.class));
        verify(articleTagMapper).insertBatch(eq(100L), anyList());
    }

    @Test
    void invalidRowShouldReportErrorsAndSkipWholeBatch() {
        when(categoryMapper.selectList(any())).thenReturn(List.of(category(1L, "技术", 1)));
        when(tagMapper.selectList(any())).thenReturn(List.of(tag(5L, "Java", 1)));

        ImportResultVO result = service.importArticles(fileWith(row(
                "", "摘要", "", "999", "2", "不存在的标签")), loginUser());

        assertEquals(0, result.getSuccessCount());
        assertTrue(result.getFailCount() >= 1);
        assertTrue(result.getErrors().size() >= 4);
        assertEquals(2, result.getErrors().get(0).getRowNo());
        verify(articleMapper, never()).insert(any(SysArticle.class));
    }

    @Test
    void wrongHeaderShouldBeRejected() {
        byte[] content = SimpleXlsxWriter.write("文章导入",
                Arrays.asList("A", "B", "C", "D"), List.of());
        MockMultipartFile file = new MockMultipartFile("file", "bad.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", content);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.importArticles(file, loginUser()));
        assertTrue(ex.getMessage().contains("表头"));
    }

    @Test
    void nonXlsxFileShouldBeRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "data.csv",
                "text/csv", "a,b".getBytes());
        assertThrows(BusinessException.class, () -> service.importArticles(file, loginUser()));
    }

    @Test
    void exportArticlesShouldGenerateReadableWorkbook() {
        ArticleVO article = new ArticleVO();
        article.setId(1L);
        article.setTitle("导出文章");
        article.setCategoryName("技术");
        article.setAuthorName("管理员");
        article.setStatus(2);
        article.setViewCount(12);
        article.setCommentCount(3);
        article.setIsTop(1);
        article.setCreateTime(LocalDateTime.of(2026, 11, 1, 9, 30));
        when(articleMapper.selectArticleExportList(any(), any(), any(), any()))
                .thenReturn(List.of(article));

        ExcelFileVO file = service.exportArticles(new ArticleQueryDTO());
        assertTrue(file.getFileName().endsWith(".xlsx"));

        List<List<String>> rows = SimpleXlsxReader.read(new ByteArrayInputStream(file.getContent()));
        assertEquals("ID", rows.get(0).get(0));
        assertEquals("导出文章", rows.get(1).get(1));
        assertEquals("已发布", rows.get(1).get(4));
        assertEquals("是", rows.get(1).get(7));
    }

    @Test
    void exportLogsShouldIncludeLogTypeLabel() {
        SysLog log = new SysLog();
        log.setLogType(1);
        log.setUsername("admin");
        log.setModule("文章管理");
        log.setOperation("新增文章");
        log.setResultCode(200);
        log.setCreateTime(LocalDateTime.of(2026, 11, 2, 10, 0));
        when(logMapper.selectLogList(eq(1), any(), any(), any())).thenReturn(List.of(log));

        LogQueryDTO query = new LogQueryDTO();
        query.setLogType(1);
        ExcelFileVO file = service.exportLogs(query);

        List<List<String>> rows = SimpleXlsxReader.read(new ByteArrayInputStream(file.getContent()));
        assertEquals("操作", rows.get(1).get(1));
        assertEquals("admin", rows.get(1).get(2));
    }

    private MockMultipartFile fileWith(List<Object>... rows) {
        byte[] content = SimpleXlsxWriter.write("文章导入", IMPORT_HEADERS, Arrays.asList(rows));
        return new MockMultipartFile("file", "articles.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", content);
    }

    private List<Object> row(String title, String summary, String content,
                             String categoryId, String isTop, String tags) {
        return Arrays.asList(title, summary, content, categoryId, isTop, tags);
    }

    private LoginUser loginUser() {
        LoginUser user = new LoginUser();
        user.setUserId(9L);
        user.setUsername("editor");
        return user;
    }

    private SysCategory category(Long id, String name, int status) {
        SysCategory category = new SysCategory();
        category.setId(id);
        category.setName(name);
        category.setStatus(status);
        return category;
    }

    private SysTag tag(Long id, String name, int status) {
        SysTag tag = new SysTag();
        tag.setId(id);
        tag.setName(name);
        tag.setStatus(status);
        return tag;
    }
}
