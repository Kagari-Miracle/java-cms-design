package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.ArticleStatus;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.ArticleAuditDTO;
import com.example.cms.dto.ArticleFormDTO;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysArticle;
import com.example.cms.entity.SysCategory;
import com.example.cms.entity.SysTag;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysArticleTagMapper;
import com.example.cms.mapper.SysCategoryMapper;
import com.example.cms.mapper.SysTagMapper;
import com.example.cms.service.ArticleService;
import com.example.cms.service.CategoryService;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.ArticleDetailVO;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.TagVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 文章内容服务实现。
 * 状态流转：草稿(0) -> 待审核(1) -> 已发布(2) / 已驳回(4)，已发布可下架(3)，下架后可重新提交审核。
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Set<String> SORT_FIELDS =
            Set.of("createTime", "updateTime", "publishTime", "viewCount", "commentCount");
    private static final int MAX_BATCH_SIZE = 100;
    private static final int MAX_TAGS = 10;
    private static final int TAG_ENABLED = 1;

    private final SysArticleMapper articleMapper;
    private final SysCategoryMapper categoryMapper;
    private final SysTagMapper tagMapper;
    private final SysArticleTagMapper articleTagMapper;
    private final CategoryService categoryService;
    private final CmsCacheManager cacheManager;
    private final SystemConfigService configService;

    public ArticleServiceImpl(SysArticleMapper articleMapper,
                              SysCategoryMapper categoryMapper,
                              SysTagMapper tagMapper,
                              SysArticleTagMapper articleTagMapper,
                              CategoryService categoryService,
                              CmsCacheManager cacheManager,
                              SystemConfigService configService) {
        this.articleMapper = articleMapper;
        this.categoryMapper = categoryMapper;
        this.tagMapper = tagMapper;
        this.articleTagMapper = articleTagMapper;
        this.categoryService = categoryService;
        this.cacheManager = cacheManager;
        this.configService = configService;
    }

    @Override
    public PageResult<ArticleVO> page(ArticleQueryDTO query) {
        if (query == null) {
            query = new ArticleQueryDTO();
        }
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        validateQuery(query);
        normalizeSort(query);
        query.setKeyword(trimToNull(query.getKeyword()));
        LocalDateTime beginTime = parseTime(query.getStartTime(), false);
        LocalDateTime endTime = parseTime(query.getEndTime(), true);

        List<Long> categoryIds = null;
        if (query.getCategoryId() != null) {
            // 一次取回自身 + 后代，顺便校验分类是否存在
            List<Long> scope = categoryService.selfAndDescendantIds(query.getCategoryId());
            categoryIds = query.isIncludeChildren() ? scope : List.of(scope.get(0));
        }

        Page<ArticleVO> page = new Page<>(pageNum, pageSize);
        IPage<ArticleVO> result = articleMapper.selectArticlePage(page, query, categoryIds, beginTime, endTime);
        result.getRecords().forEach(record -> record.setStatusText(ArticleStatus.labelOf(record.getStatus())));
        return PageResult.of(result);
    }

    @Override
    public ArticleDetailVO detail(Long id) {
        ArticleDetailVO detail = articleMapper.selectDetailById(id);
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        detail.setStatusText(ArticleStatus.labelOf(detail.getStatus()));
        detail.setCategoryPath(categoryService.categoryPath(detail.getCategoryId()));
        List<TagVO> tags = tagMapper.selectTagsByArticleId(detail.getId());
        detail.setTagIds(tags.stream().map(TagVO::getId).collect(Collectors.toList()));
        detail.setTagNames(tags.stream().map(TagVO::getName).collect(Collectors.joining(",")));
        return detail;
    }

    @Override
    @Transactional
    public Long create(ArticleFormDTO dto, LoginUser current) {
        requireLogin(current);
        SysCategory category = requireCategory(dto.getCategoryId());
        if (category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所选分类已停用，不能用于新增文章");
        }
        SysArticle article = new SysArticle();
        article.setTitle(requireText(dto.getTitle(), "文章标题不能为空"));
        article.setSummary(trimToNull(dto.getSummary()));
        article.setContent(requireText(dto.getContent(), "文章正文不能为空"));
        article.setCover(trimToNull(dto.getCover()));
        article.setCategoryId(category.getId());
        article.setAuthorId(current.getUserId());
        article.setStatus(ArticleStatus.DRAFT.getCode());
        article.setViewCount(0);
        article.setCommentCount(0);
        article.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        articleMapper.insert(article);
        saveTags(article.getId(), dto.getTagIds());
        evictDashboardCache();
        return article.getId();
    }

    @Override
    @Transactional
    public void update(ArticleFormDTO dto, LoginUser current) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章 ID 不能为空");
        }
        if (dto.getVersion() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "缺少版本号，请刷新后重试");
        }
        SysArticle article = requireArticle(dto.getId());
        checkOwner(article, current);
        if (!current.isSuperAdmin()) {
            int status = article.getStatus() == null ? -1 : article.getStatus();
            boolean editable = status == ArticleStatus.DRAFT.getCode()
                    || status == ArticleStatus.OFFLINE.getCode()
                    || status == ArticleStatus.REJECTED.getCode();
            if (!editable) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "待审核或已发布文章不可直接编辑");
            }
        }
        SysCategory category = requireCategory(dto.getCategoryId());
        boolean categoryChanged = !category.getId().equals(article.getCategoryId());
        if (categoryChanged && (category.getStatus() == null || category.getStatus() != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "所选分类已停用，不能用于编辑文章");
        }

        article.setTitle(requireText(dto.getTitle(), "文章标题不能为空"));
        article.setSummary(trimToNull(dto.getSummary()));
        article.setContent(requireText(dto.getContent(), "文章正文不能为空"));
        article.setCover(trimToNull(dto.getCover()));
        article.setCategoryId(category.getId());
        article.setIsTop(dto.getIsTop() == null ? article.getIsTop() : dto.getIsTop());
        article.setVersion(dto.getVersion());
        if (articleMapper.updateById(article) == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "文章已被他人修改，请刷新后重试");
        }
        saveTags(article.getId(), dto.getTagIds());
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void submit(Long id, LoginUser current) {
        SysArticle article = requireArticle(id);
        checkOwner(article, current);
        int status = article.getStatus() == null ? -1 : article.getStatus();
        boolean submittable = status == ArticleStatus.DRAFT.getCode()
                || status == ArticleStatus.OFFLINE.getCode()
                || status == ArticleStatus.REJECTED.getCode();
        if (!submittable) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅草稿、已下架或已驳回文章可提交审核");
        }
        // 分类可能已被删除或停用，提交审核前再确认一次归属仍然有效
        SysCategory category = categoryMapper.selectById(article.getCategoryId());
        if (category == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章所属分类已不存在，请先重新选择分类");
        }
        if (category.getStatus() == null || category.getStatus() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章所属分类已停用，无法提交审核");
        }
        if (articleMapper.submitForAudit(id) == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "文章状态已变更，请刷新后重试");
        }
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void batchPublish(List<Long> ids, LoginUser current) {
        requireLogin(current);
        List<Long> targetIds = normalizeIds(ids);
        List<SysArticle> articles = articleMapper.selectBatchIds(targetIds);
        if (articles.size() != targetIds.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "部分文章不存在或已删除");
        }
        List<String> invalidTitles = articles.stream()
                .filter(article -> article.getStatus() == null
                        || article.getStatus() != ArticleStatus.PENDING.getCode())
                .map(SysArticle::getTitle)
                .collect(Collectors.toList());
        if (!invalidTitles.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "以下文章不是待审核状态，无法发布：" + joinTitles(invalidTitles));
        }
        int rows = articleMapper.batchPublish(targetIds, current.getUserId(), "批量发布");
        if (rows != targetIds.size()) {
            throw new BusinessException(ResultCode.CONFLICT, "部分文章状态已变更，请刷新后重试");
        }
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void batchOffline(List<Long> ids, LoginUser current) {
        requireLogin(current);
        List<Long> targetIds = normalizeIds(ids);
        List<SysArticle> articles = articleMapper.selectBatchIds(targetIds);
        if (articles.size() != targetIds.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "部分文章不存在或已删除");
        }
        List<String> invalidTitles = articles.stream()
                .filter(article -> article.getStatus() == null
                        || article.getStatus() != ArticleStatus.PUBLISHED.getCode())
                .map(SysArticle::getTitle)
                .collect(Collectors.toList());
        if (!invalidTitles.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "以下文章不是已发布状态，无法下架：" + joinTitles(invalidTitles));
        }
        int rows = articleMapper.batchOffline(targetIds);
        if (rows != targetIds.size()) {
            throw new BusinessException(ResultCode.CONFLICT, "部分文章状态已变更，请刷新后重试");
        }
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void audit(Long id, ArticleAuditDTO dto, LoginUser current) {
        requireLogin(current);
        SysArticle article = requireArticle(id);
        if (article.getStatus() == null || article.getStatus() != ArticleStatus.PENDING.getCode()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待审核文章可以审核");
        }
        boolean approved = Boolean.TRUE.equals(dto.getApproved());
        String remark = trimToNull(dto.getRemark());
        if (!approved && remark == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "驳回时必须填写审核意见");
        }
        if (approved && remark == null) {
            remark = "审核通过";
        }
        int status = approved ? ArticleStatus.PUBLISHED.getCode() : ArticleStatus.REJECTED.getCode();
        LocalDateTime publishTime = approved ? LocalDateTime.now() : null;
        int rows = articleMapper.auditWithVersion(id, dto.getVersion(), status,
                current.getUserId(), remark, publishTime);
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "文章已被他人修改，请刷新后重试");
        }
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void delete(Long id, LoginUser current) {
        SysArticle article = requireArticle(id);
        checkOwner(article, current);
        int status = article.getStatus() == null ? -1 : article.getStatus();
        if (status == ArticleStatus.PUBLISHED.getCode()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "已发布文章请先下架再删除");
        }
        if (status == ArticleStatus.PENDING.getCode()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "待审核文章不可删除，请等待审核结束");
        }
        if (articleMapper.logicDelete(id) == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "文章已被删除或状态已变更");
        }
        evictDashboardCache();
    }

    /**
     * 文章写操作后清理看板缓存。事务提交后再清一次，
     * 避免并发请求在提交前用旧快照回填，导致看板 60 秒内数字失真。
     */
    private void evictDashboardCache() {
        cacheManager.evictDashboard();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheManager.evictDashboard();
                }
            });
        }
    }

    /**
     * 重建文章标签关联。tagIds 为空表示清空标签；
     * 校验标签存在且启用，避免文章绑定到已停用标签。
     */
    private void saveTags(Long articleId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            articleTagMapper.deleteByArticleId(articleId);
            return;
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (Long tagId : tagIds) {
            if (tagId != null) {
                distinct.add(tagId);
            }
        }
        if (distinct.isEmpty()) {
            articleTagMapper.deleteByArticleId(articleId);
            return;
        }
        int maxTags = configService.getInt("content.max.tags", MAX_TAGS);
        if (distinct.size() > maxTags) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "单篇文章最多选择 " + maxTags + " 个标签");
        }
        List<SysTag> tags = tagMapper.selectBatchIds(distinct);
        if (tags.size() != distinct.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "部分标签不存在或已删除");
        }
        for (SysTag tag : tags) {
            if (tag.getStatus() == null || tag.getStatus() != TAG_ENABLED) {
                throw new BusinessException(ResultCode.BAD_REQUEST,
                        "标签「" + tag.getName() + "」已停用，请重新选择");
            }
        }
        articleTagMapper.deleteByArticleId(articleId);
        articleTagMapper.insertBatch(articleId, new ArrayList<>(distinct));
    }

    /** 分页条件合法性校验：状态、置顶标记只接受表结构定义内的取值。 */
    private void validateQuery(ArticleQueryDTO query) {
        if (query.getStatus() != null && ArticleStatus.of(query.getStatus()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章状态不合法");
        }
        if (query.getIsTop() != null && query.getIsTop() != 0 && query.getIsTop() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "置顶标记只能为 0 或 1");
        }
    }

    /** 排序字段与方向做白名单校验，具体列名在 XML 中用 choose 输出，杜绝拼接注入。 */
    private void normalizeSort(ArticleQueryDTO query) {
        String sortBy = query.getSortBy();
        if (sortBy == null || sortBy.isBlank()) {
            query.setSortBy("createTime");
        } else if (!SORT_FIELDS.contains(sortBy)) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "不支持的排序字段，可选：" + String.join("/", SORT_FIELDS));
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

    /**
     * 解析查询时间。只传日期时，开始时间补 00:00:00，结束时间补 23:59:59，保证“当天”包含整天。
     */
    private LocalDateTime parseTime(String text, boolean endOfDay) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim();
        try {
            if (value.length() <= 10) {
                LocalDate date = LocalDate.parse(value, DATE_FORMATTER);
                return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    (endOfDay ? "结束" : "开始") + "时间格式不正确，应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }

    /** 批量 ID 去重并限制数量，保持前端选择顺序。 */
    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择要操作的文章");
        }
        Set<Long> distinct = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "文章 ID 不能为空");
            }
            distinct.add(id);
        }
        if (distinct.size() > MAX_BATCH_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "单次最多操作 " + MAX_BATCH_SIZE + " 篇文章");
        }
        return new ArrayList<>(distinct);
    }

    /** 错误提示中最多列出 5 篇文章标题，避免响应体过长。 */
    private String joinTitles(List<String> titles) {
        List<String> limited = titles.stream().limit(5).collect(Collectors.toList());
        String joined = String.join("、", limited);
        return titles.size() > limited.size() ? joined + " 等 " + titles.size() + " 篇" : joined;
    }

    private void requireLogin(LoginUser current) {
        if (current == null || current.getUserId() == null) {
            throw new UnauthorizedException();
        }
    }

    /** 非超级管理员只能操作自己创建的文章。 */
    private void checkOwner(SysArticle article, LoginUser current) {
        requireLogin(current);
        if (current.isSuperAdmin()) {
            return;
        }
        if (!current.getUserId().equals(article.getAuthorId())) {
            throw new ForbiddenException("只能操作自己创建的文章");
        }
    }

    private SysArticle requireArticle(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文章 ID 不能为空");
        }
        SysArticle article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        return article;
    }

    private SysCategory requireCategory(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择文章分类");
        }
        SysCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        return category;
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }

    private String requireText(String text, String message) {
        String value = text == null ? "" : text.trim();
        if (value.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
        return value;
    }
}
