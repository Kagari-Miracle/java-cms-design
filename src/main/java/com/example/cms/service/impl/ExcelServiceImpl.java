package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.ArticleStatus;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.common.UnauthorizedException;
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
import com.example.cms.service.CategoryService;
import com.example.cms.service.ExcelService;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.ExcelFileVO;
import com.example.cms.vo.ImportErrorVO;
import com.example.cms.vo.ImportResultVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Excel 导入导出实现。
 * <p>
 * 导出：复用文章 / 日志查询条件，最多 5000 行；
 * 导入：校验表头、必填项、分类与标签有效性，错误按行号返回，整批事务入库。
 */
@Service
public class ExcelServiceImpl implements ExcelService {

    private static final int MAX_EXPORT_ROWS = 5000;
    private static final int MAX_IMPORT_ROWS = 200;
    private static final int MAX_TAGS_PER_ARTICLE = 10;
    private static final long MAX_IMPORT_FILE_BYTES = 5L * 1024 * 1024;
    private static final int CATEGORY_ENABLED = 1;
    private static final int TAG_ENABLED = 1;

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Set<String> SORT_FIELDS =
            Set.of("createTime", "updateTime", "publishTime", "viewCount", "commentCount");

    private static final List<String> ARTICLE_HEADERS = List.of(
            "ID", "标题", "分类", "作者", "状态", "浏览量", "评论数", "置顶", "创建时间", "更新时间", "发布时间");

    private static final List<String> LOG_HEADERS = List.of(
            "时间", "类型", "用户", "模块", "操作", "方法", "URI", "IP", "耗时(ms)", "结果码", "结果信息");

    private static final List<String> IMPORT_HEADERS = List.of(
            "标题", "摘要", "正文", "分类ID", "置顶(0/1)", "标签(逗号分隔)");

    private final SysArticleMapper articleMapper;
    private final SysLogMapper logMapper;
    private final SysCategoryMapper categoryMapper;
    private final SysTagMapper tagMapper;
    private final SysArticleTagMapper articleTagMapper;
    private final CategoryService categoryService;
    private final CmsCacheManager cacheManager;

    public ExcelServiceImpl(SysArticleMapper articleMapper,
                            SysLogMapper logMapper,
                            SysCategoryMapper categoryMapper,
                            SysTagMapper tagMapper,
                            SysArticleTagMapper articleTagMapper,
                            CategoryService categoryService,
                            CmsCacheManager cacheManager) {
        this.articleMapper = articleMapper;
        this.logMapper = logMapper;
        this.categoryMapper = categoryMapper;
        this.tagMapper = tagMapper;
        this.articleTagMapper = articleTagMapper;
        this.categoryService = categoryService;
        this.cacheManager = cacheManager;
    }

    @Override
    public ExcelFileVO exportArticles(ArticleQueryDTO query) {
        ArticleQueryDTO actualQuery = query == null ? new ArticleQueryDTO() : query;
        normalizeArticleQuery(actualQuery);
        List<Long> categoryIds = null;
        if (actualQuery.getCategoryId() != null) {
            List<Long> scope = categoryService.selfAndDescendantIds(actualQuery.getCategoryId());
            categoryIds = actualQuery.isIncludeChildren() ? scope : List.of(scope.get(0));
        }
        LocalDateTime beginTime = parseTime(actualQuery.getStartTime(), false);
        LocalDateTime endTime = parseTime(actualQuery.getEndTime(), true);

        List<ArticleVO> articles = articleMapper.selectArticleExportList(
                actualQuery, categoryIds, beginTime, endTime);
        if (articles.size() > MAX_EXPORT_ROWS) {
            articles = articles.subList(0, MAX_EXPORT_ROWS);
        }
        List<List<Object>> rows = new ArrayList<>();
        for (ArticleVO article : articles) {
            rows.add(Arrays.asList(
                    article.getId(),
                    text(article.getTitle()),
                    text(article.getCategoryName()),
                    text(article.getAuthorName()),
                    ArticleStatus.labelOf(article.getStatus()),
                    number(article.getViewCount()),
                    number(article.getCommentCount()),
                    article.getIsTop() != null && article.getIsTop() == 1 ? "是" : "否",
                    time(article.getCreateTime()),
                    time(article.getUpdateTime()),
                    time(article.getPublishTime())
            ));
        }
        return file("文章导出_" + LocalDateTime.now().format(FILE_TIME) + ".xlsx",
                SimpleXlsxWriter.write("文章列表", ARTICLE_HEADERS, rows));
    }

    @Override
    public ExcelFileVO articleTemplate() {
        return file("文章导入模板.xlsx",
                SimpleXlsxWriter.write("文章导入", IMPORT_HEADERS, new ArrayList<>()));
    }

    @Override
    @Transactional
    public ImportResultVO importArticles(MultipartFile file, LoginUser current) {
        requireLogin(current);
        List<List<String>> rows = readRows(file);
        if (rows.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件内容为空，请使用导入模板填写");
        }
        checkHeaders(rows.get(0));

        List<List<String>> dataRows = rows.subList(1, rows.size());
        List<List<String>> effectiveRows = dataRows.stream()
                .filter(this::notBlank)
                .collect(Collectors.toList());
        if (effectiveRows.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "没有可导入的数据行");
        }
        if (effectiveRows.size() > MAX_IMPORT_ROWS) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "单次最多导入 " + MAX_IMPORT_ROWS + " 行，请拆分文件后重试");
        }

        Map<Long, SysCategory> categories = categoryMapper.selectList(
                        new LambdaQueryWrapper<SysCategory>())
                .stream().collect(Collectors.toMap(SysCategory::getId, item -> item));
        Map<String, SysTag> tags = tagMapper.selectList(new LambdaQueryWrapper<SysTag>())
                .stream().collect(Collectors.toMap(SysTag::getName, item -> item, (left, right) -> left));

        List<ImportErrorVO> errors = new ArrayList<>();
        List<ImportArticle> pending = new ArrayList<>();
        Set<Integer> failedRows = new HashSet<>();
        for (int i = 0; i < dataRows.size(); i++) {
            List<String> row = dataRows.get(i);
            if (notBlank(row)) {
                parseRow(row, i + 2, categories, tags, pending, errors, failedRows, current.getUserId());
            }
        }

        ImportResultVO result = new ImportResultVO();
        result.setTotal(effectiveRows.size());
        result.setErrors(errors);
        if (!errors.isEmpty()) {
            result.setSuccessCount(0);
            result.setFailCount(failedRows.size());
            result.setMessage("存在 " + failedRows.size() + " 行校验错误，为保证数据一致，整批未入库");
            return result;
        }

        for (ImportArticle item : pending) {
            articleMapper.insert(item.article);
            if (!item.tagIds.isEmpty()) {
                articleTagMapper.insertBatch(item.article.getId(), item.tagIds);
            }
        }
        cacheManager.evictDashboard();
        result.setSuccessCount(pending.size());
        result.setFailCount(0);
        result.setMessage("导入成功 " + pending.size() + " 篇，均为草稿状态，请继续编辑后提交审核");
        return result;
    }

    @Override
    public ExcelFileVO exportLogs(LogQueryDTO query) {
        LogQueryDTO actualQuery = query == null ? new LogQueryDTO() : query;
        if (actualQuery.getLogType() == null
                || (actualQuery.getLogType() != 1 && actualQuery.getLogType() != 2)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "日志类型只能为 1（操作）或 2（登录）");
        }
        actualQuery.setKeyword(trimToNull(actualQuery.getKeyword()));
        LocalDateTime beginTime = parseTime(actualQuery.getStartTime(), false);
        LocalDateTime endTime = parseTime(actualQuery.getEndTime(), true);
        List<SysLog> logs = logMapper.selectLogList(actualQuery.getLogType(),
                actualQuery.getKeyword(), beginTime, endTime);

        List<List<Object>> rows = new ArrayList<>();
        for (SysLog log : logs) {
            rows.add(Arrays.asList(
                    time(log.getCreateTime()),
                    log.getLogType() != null && log.getLogType() == 1 ? "操作" : "登录",
                    text(log.getUsername()),
                    text(log.getModule()),
                    text(log.getOperation()),
                    text(log.getHttpMethod()),
                    text(log.getUri()),
                    text(log.getIp()),
                    number(log.getDurationMs()),
                    number(log.getResultCode()),
                    text(log.getResultMsg())
            ));
        }
        String prefix = actualQuery.getLogType() == 1 ? "操作日志_" : "登录日志_";
        return file(prefix + LocalDateTime.now().format(FILE_TIME) + ".xlsx",
                SimpleXlsxWriter.write("日志", LOG_HEADERS, rows));
    }

    /** 解析一行并收集错误；只有该行完全合法时才加入待入库列表。 */
    private void parseRow(List<String> row, int rowNo,
                          Map<Long, SysCategory> categories,
                          Map<String, SysTag> tags,
                          List<ImportArticle> pending,
                          List<ImportErrorVO> errors,
                          Set<Integer> failedRows,
                          Long authorId) {
        int before = errors.size();
        String title = cell(row, 0);
        if (title.isEmpty()) {
            errors.add(new ImportErrorVO(rowNo, "标题", "标题不能为空"));
        } else if (title.length() > 200) {
            errors.add(new ImportErrorVO(rowNo, "标题", "标题不能超过 200 个字符"));
        }
        String summary = cell(row, 1);
        if (summary.length() > 500) {
            errors.add(new ImportErrorVO(rowNo, "摘要", "摘要不能超过 500 个字符"));
        }
        String content = cell(row, 2);
        if (content.isEmpty()) {
            errors.add(new ImportErrorVO(rowNo, "正文", "正文不能为空"));
        } else if (content.length() > 60000) {
            errors.add(new ImportErrorVO(rowNo, "正文", "正文过长，请拆分为多篇文章"));
        }
        String categoryText = cell(row, 3);
        SysCategory category = null;
        if (categoryText.isEmpty()) {
            errors.add(new ImportErrorVO(rowNo, "分类ID", "分类ID不能为空"));
        } else {
            try {
                Long categoryId = Long.valueOf(categoryText);
                category = categories.get(categoryId);
                if (category == null) {
                    errors.add(new ImportErrorVO(rowNo, "分类ID", "分类不存在或已删除：" + categoryText));
                } else if (category.getStatus() == null || category.getStatus() != CATEGORY_ENABLED) {
                    errors.add(new ImportErrorVO(rowNo, "分类ID", "分类已停用：" + category.getName()));
                    category = null;
                }
            } catch (NumberFormatException ex) {
                errors.add(new ImportErrorVO(rowNo, "分类ID", "分类ID必须为数字：" + categoryText));
            }
        }
        Integer isTop = parseTop(cell(row, 4), rowNo, errors);
        List<Long> tagIds = parseTags(cell(row, 5), rowNo, tags, errors);

        if (errors.size() > before) {
            failedRows.add(rowNo);
            return;
        }
        SysArticle article = new SysArticle();
        article.setTitle(title);
        article.setSummary(summary.isEmpty() ? null : summary);
        article.setContent(content);
        article.setCategoryId(category == null ? null : category.getId());
        article.setAuthorId(authorId);
        article.setStatus(ArticleStatus.DRAFT.getCode());
        article.setViewCount(0);
        article.setCommentCount(0);
        article.setIsTop(isTop);
        pending.add(new ImportArticle(article, tagIds));
    }

    private Integer parseTop(String text, int rowNo, List<ImportErrorVO> errors) {
        if (text.isEmpty() || "0".equals(text) || "否".equals(text) || "FALSE".equalsIgnoreCase(text)) {
            return 0;
        }
        if ("1".equals(text) || "是".equals(text) || "TRUE".equalsIgnoreCase(text)) {
            return 1;
        }
        errors.add(new ImportErrorVO(rowNo, "置顶(0/1)", "置顶只能填写 0 或 1"));
        return 0;
    }

    private List<Long> parseTags(String text, int rowNo, Map<String, SysTag> tags,
                                 List<ImportErrorVO> errors) {
        if (text.isEmpty()) {
            return new ArrayList<>();
        }
        Set<String> names = new LinkedHashSet<>();
        for (String item : text.split("[,，、]")) {
            String name = item.trim();
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        if (names.size() > MAX_TAGS_PER_ARTICLE) {
            errors.add(new ImportErrorVO(rowNo, "标签(逗号分隔)",
                    "单篇文章最多绑定 " + MAX_TAGS_PER_ARTICLE + " 个标签"));
            return new ArrayList<>();
        }
        List<Long> ids = new ArrayList<>();
        for (String name : names) {
            SysTag tag = tags.get(name);
            if (tag == null) {
                errors.add(new ImportErrorVO(rowNo, "标签(逗号分隔)", "标签不存在：" + name));
            } else if (tag.getStatus() == null || tag.getStatus() != TAG_ENABLED) {
                errors.add(new ImportErrorVO(rowNo, "标签(逗号分隔)", "标签已停用：" + name));
            } else {
                ids.add(tag.getId());
            }
        }
        return ids;
    }

    private List<List<String>> readRows(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择要导入的 Excel 文件");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || !fileName.toLowerCase().endsWith(".xlsx")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持 .xlsx 格式，请使用下载的模板");
        }
        if (file.getSize() > MAX_IMPORT_FILE_BYTES) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "导入文件不能超过 5MB");
        }
        try {
            return SimpleXlsxReader.read(new ByteArrayInputStream(file.getBytes()));
        } catch (IOException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "读取上传文件失败");
        } catch (IllegalStateException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "Excel 解析失败：" + ex.getMessage());
        }
    }

    /** 前四列为必填列，必须与模板一致；后两列可省略。 */
    private void checkHeaders(List<String> header) {
        if (header == null || header.size() < 4) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "表头不完整，请使用下载的导入模板");
        }
        for (int i = 0; i < 4; i++) {
            if (!normalizeHeader(IMPORT_HEADERS.get(i)).equals(normalizeHeader(header.get(i)))) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "第 " + (i + 1) + " 列表头应为「" + IMPORT_HEADERS.get(i) + "」，请使用导入模板");
            }
        }
    }

    private String normalizeHeader(String value) {
        return value == null ? "" : value.replace("*", "").replace("＊", "").trim();
    }

    private void normalizeArticleQuery(ArticleQueryDTO query) {
        if (query.getStatus() != null && ArticleStatus.of(query.getStatus()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章状态不合法");
        }
        query.setKeyword(trimToNull(query.getKeyword()));
        String sortBy = query.getSortBy();
        if (sortBy == null || sortBy.isBlank()) {
            query.setSortBy("createTime");
        } else if (!SORT_FIELDS.contains(sortBy)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的排序字段：" + sortBy);
        }
        String sortOrder = query.getSortOrder();
        if (sortOrder == null || sortOrder.isBlank()) {
            query.setSortOrder("desc");
        } else if ("asc".equalsIgnoreCase(sortOrder)) {
            query.setSortOrder("asc");
        } else if ("desc".equalsIgnoreCase(sortOrder)) {
            query.setSortOrder("desc");
        } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "排序方向只能为 asc 或 desc");
        }
    }

    private LocalDateTime parseTime(String text, boolean endOfDay) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim();
        try {
            if (value.length() <= 10) {
                LocalDate date = LocalDate.parse(value, DATE);
                return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(value.replace('T', ' '), DATE_TIME);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    (endOfDay ? "结束" : "开始") + "时间格式不正确，应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }

    private void requireLogin(LoginUser current) {
        if (current == null || current.getUserId() == null) {
            throw new UnauthorizedException();
        }
    }

    private boolean notBlank(List<String> row) {
        if (row == null) {
            return false;
        }
        for (String value : row) {
            if (value != null && !value.trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private String cell(List<String> row, int index) {
        if (row == null || index >= row.size() || row.get(index) == null) {
            return "";
        }
        return row.get(index).trim();
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private Object number(Number value) {
        return value == null ? "" : value;
    }

    private String time(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        return text.isEmpty() ? null : text;
    }

    private ExcelFileVO file(String fileName, byte[] content) {
        ExcelFileVO file = new ExcelFileVO();
        file.setFileName(fileName);
        file.setContent(content);
        return file;
    }

    /** 待入库文章与标签的临时组合。 */
    private static final class ImportArticle {
        private final SysArticle article;
        private final List<Long> tagIds;

        private ImportArticle(SysArticle article, List<Long> tagIds) {
            this.article = article;
            this.tagIds = tagIds;
        }
    }
}
