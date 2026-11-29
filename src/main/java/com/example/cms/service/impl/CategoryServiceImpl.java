package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.dto.CategoryArticleCount;
import com.example.cms.dto.CategoryFormDTO;
import com.example.cms.dto.CategorySortDTO;
import com.example.cms.entity.SysCategory;
import com.example.cms.mapper.SysCategoryMapper;
import com.example.cms.service.CategoryService;
import com.example.cms.vo.CategoryTreeVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 多级分类实现。树在内存中一次性组装，避免逐层递归查库。
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_DISABLED = 0;
    private static final int MAX_NAME_LENGTH = 50;

    private final SysCategoryMapper categoryMapper;
    private final CmsCacheManager cacheManager;

    public CategoryServiceImpl(SysCategoryMapper categoryMapper, CmsCacheManager cacheManager) {
        this.categoryMapper = categoryMapper;
        this.cacheManager = cacheManager;
    }

    @Override
    public List<CategoryTreeVO> tree(Integer status) {
        if (status != null && status != STATUS_ENABLED && status != STATUS_DISABLED) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类状态只能为 0 或 1");
        }
        // 全量树读多写少，按状态维度缓存；写操作调用 evictTreeCache 主动失效
        String cacheKey = status == null ? "all" : String.valueOf(status);
        return cacheManager.getCategoryTree(cacheKey, () -> loadTree(status));
    }

    private List<CategoryTreeVO> loadTree(Integer status) {
        List<SysCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<SysCategory>()
                .eq(status != null, SysCategory::getStatus, status)
                .orderByAsc(SysCategory::getSort)
                .orderByAsc(SysCategory::getId));
        if (categories.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Long> articleCounts = loadArticleCounts();
        Map<Long, CategoryTreeVO> nodeMap = new LinkedHashMap<>();
        for (SysCategory category : categories) {
            nodeMap.put(category.getId(), toNode(category, articleCounts));
        }
        List<CategoryTreeVO> roots = new ArrayList<>();
        for (SysCategory category : categories) {
            CategoryTreeVO node = nodeMap.get(category.getId());
            CategoryTreeVO parent = category.getParentId() == null ? null : nodeMap.get(category.getParentId());
            // 父分类被状态条件过滤掉时，子分类上浮为根节点，保证结果不丢数据
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    @Override
    public CategoryTreeVO detail(Long id) {
        SysCategory category = requireCategory(id);
        return toNode(category, Map.of(category.getId(), categoryMapper.countArticles(category.getId())));
    }

    @Override
    @Transactional
    public Long create(CategoryFormDTO dto) {
        String name = normalizeName(dto.getName());
        Long parentId = normalizeParentId(dto.getParentId());
        if (parentId != null) {
            SysCategory parent = requireCategory(parentId);
            if (parent.getStatus() == null || parent.getStatus() != STATUS_ENABLED) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "父分类已停用，不能新增子分类");
            }
        }
        ensureNameUnique(parentId, name, null);

        SysCategory category = new SysCategory();
        category.setParentId(parentId);
        category.setName(name);
        category.setDescription(trimToNull(dto.getDescription()));
        category.setSort(dto.getSort() == null ? 0 : dto.getSort());
        category.setStatus(dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus());
        try {
            categoryMapper.insert(category);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.CONFLICT, "同层级下已存在同名分类");
        }
        evictTreeCache();
        return category.getId();
    }

    @Override
    @Transactional
    public void update(CategoryFormDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类 ID 不能为空");
        }
        if (dto.getVersion() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "缺少版本号，请刷新后重试");
        }
        SysCategory category = requireCategory(dto.getId());
        String name = normalizeName(dto.getName());
        Long parentId = normalizeParentId(dto.getParentId());
        if (parentId != null) {
            if (parentId.equals(category.getId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "父分类不能选择自己");
            }
            // 目标父分类若在自己的子树中，会形成环
            if (selfAndDescendantIds(category.getId()).contains(parentId)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "父分类不能选择当前分类的子分类");
            }
            requireCategory(parentId);
        }
        ensureNameUnique(parentId, name, category.getId());
        int newStatus = dto.getStatus() == null ? category.getStatus() : dto.getStatus();
        if (newStatus == STATUS_DISABLED) {
            ensureNoEnabledChildren(category.getId());
        }

        category.setParentId(parentId);
        category.setName(name);
        category.setDescription(trimToNull(dto.getDescription()));
        category.setSort(dto.getSort() == null ? category.getSort() : dto.getSort());
        category.setStatus(newStatus);
        category.setVersion(dto.getVersion());
        int rows;
        try {
            rows = categoryMapper.updateById(category);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.CONFLICT, "同层级下已存在同名分类");
        }
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分类已被他人修改，请刷新后重试");
        }
        evictTreeCache();
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysCategory category = requireCategory(id);
        long childCount = categoryMapper.selectCount(new LambdaQueryWrapper<SysCategory>()
                .eq(SysCategory::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "存在子分类，请先删除子分类");
        }
        long articleCount = categoryMapper.countArticles(id);
        if (articleCount > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "该分类下仍有 " + articleCount + " 篇文章，无法删除");
        }
        int rows = categoryMapper.logicDeleteWithRename(id, deletedName(category.getName()));
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分类已被删除或不存在");
        }
        evictTreeCache();
    }

    @Override
    @Transactional
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_ENABLED && status != STATUS_DISABLED)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类状态只能为 0 或 1");
        }
        SysCategory category = requireCategory(id);
        if (status == STATUS_DISABLED) {
            ensureNoEnabledChildren(category.getId());
        }
        if (status.equals(category.getStatus())) {
            return;
        }
        int rows = categoryMapper.updateStatus(id, status);
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分类已被删除或不存在");
        }
        evictTreeCache();
    }

    @Override
    @Transactional
    public void sort(List<CategorySortDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "排序数据不能为空");
        }
        Set<Long> ids = new LinkedHashSet<>();
        for (CategorySortDTO item : items) {
            if (item == null || item.getId() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "分类 ID 不能为空");
            }
            if (item.getSort() == null || item.getSort() < 0) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "排序号不能为空且不能小于 0");
            }
            if (!ids.add(item.getId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "排序数据中存在重复分类");
            }
        }
        List<SysCategory> existing = categoryMapper.selectBatchIds(ids);
        if (existing.size() != ids.size()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "部分分类不存在或已删除");
        }
        for (CategorySortDTO item : items) {
            int rows = categoryMapper.updateSort(item.getId(), item.getSort());
            if (rows == 0) {
                throw new BusinessException(ResultCode.CONFLICT, "分类已被删除，排序失败");
            }
        }
        evictTreeCache();
    }

    @Override
    public List<Long> selfAndDescendantIds(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类 ID 不能为空");
        }
        // 只取 id 与 parentId，避免把描述等大字段读进内存
        List<SysCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<SysCategory>()
                .select(SysCategory::getId, SysCategory::getParentId));
        boolean exists = all.stream().anyMatch(category -> categoryId.equals(category.getId()));
        if (!exists) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (SysCategory category : all) {
            if (category.getParentId() != null) {
                childrenMap.computeIfAbsent(category.getParentId(), key -> new ArrayList<>())
                        .add(category.getId());
            }
        }
        List<Long> result = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(categoryId);
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            if (!visited.add(current)) {
                continue;
            }
            result.add(current);
            queue.addAll(childrenMap.getOrDefault(current, List.of()));
        }
        return result;
    }

    @Override
    public String categoryPath(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        // 分类量级较小，一次全量读取后在内存中向上回溯
        List<SysCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<SysCategory>()
                .select(SysCategory::getId, SysCategory::getParentId, SysCategory::getName));
        Map<Long, SysCategory> categoryMap = all.stream()
                .collect(Collectors.toMap(SysCategory::getId, category -> category, (left, right) -> left));
        SysCategory current = categoryMap.get(categoryId);
        if (current == null) {
            return null;
        }
        LinkedList<String> names = new LinkedList<>();
        Set<Long> visited = new HashSet<>();
        // visited 防御脏数据造成的环，避免死循环
        while (current != null && visited.add(current.getId())) {
            names.addFirst(current.getName());
            current = current.getParentId() == null ? null : categoryMap.get(current.getParentId());
        }
        return String.join(" / ", names);
    }

    /** 同层级名称唯一：parent_id 为 NULL 时用 IS NULL 比较。 */
    private void ensureNameUnique(Long parentId, String name, Long excludeId) {
        LambdaQueryWrapper<SysCategory> wrapper = new LambdaQueryWrapper<SysCategory>()
                .eq(SysCategory::getName, name);
        if (parentId == null) {
            wrapper.isNull(SysCategory::getParentId);
        } else {
            wrapper.eq(SysCategory::getParentId, parentId);
        }
        if (excludeId != null) {
            wrapper.ne(SysCategory::getId, excludeId);
        }
        if (categoryMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "同层级下已存在同名分类");
        }
    }

    /** 停用父分类前，要求所有子分类已停用，避免出现“启用子分类挂在停用父分类下”。 */
    private void ensureNoEnabledChildren(Long id) {
        long enabledChildren = categoryMapper.selectCount(new LambdaQueryWrapper<SysCategory>()
                .eq(SysCategory::getParentId, id)
                .eq(SysCategory::getStatus, STATUS_ENABLED));
        if (enabledChildren > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "存在启用的子分类，请先停用子分类");
        }
    }

    private SysCategory requireCategory(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类 ID 不能为空");
        }
        SysCategory category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        return category;
    }

    /**
     * 分类树缓存失效。事务中先清一次，提交后再清一次：
     * 防止并发读在事务提交前用旧数据回填缓存，导致最长 5 分钟的脏读。
     */
    private void evictTreeCache() {
        cacheManager.evictCategoryTree();
        // 分类总数与分类文章分布属于看板指标，一并失效
        cacheManager.evictDashboard();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheManager.evictCategoryTree();
                    cacheManager.evictDashboard();
                }
            });
        }
    }

    private Map<Long, Long> loadArticleCounts() {
        return categoryMapper.selectArticleCounts().stream()
                .filter(item -> item.getCategoryId() != null)
                .collect(Collectors.toMap(CategoryArticleCount::getCategoryId,
                        item -> item.getArticleCount() == null ? 0L : item.getArticleCount(),
                        (left, right) -> left));
    }

    private CategoryTreeVO toNode(SysCategory category, Map<Long, Long> articleCounts) {
        CategoryTreeVO node = new CategoryTreeVO();
        node.setId(category.getId());
        node.setParentId(category.getParentId());
        node.setName(category.getName());
        node.setDescription(category.getDescription());
        node.setSort(category.getSort());
        node.setStatus(category.getStatus());
        node.setArticleCount(articleCounts.getOrDefault(category.getId(), 0L));
        node.setCreateTime(category.getCreateTime());
        node.setUpdateTime(category.getUpdateTime());
        node.setVersion(category.getVersion());
        return node;
    }

    private String normalizeName(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类名称不能为空");
        }
        if (value.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类名称不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }
        return value;
    }

    /** parent_id 传 0 时按一级分类处理，统一转为 NULL。 */
    private Long normalizeParentId(Long parentId) {
        return parentId == null || parentId == 0L ? null : parentId;
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }

    /** 逻辑删除时为名称追加后缀，避免同层唯一索引挡住以后创建同名分类。 */
    private String deletedName(String name) {
        String suffix = "_d" + (System.currentTimeMillis() % 1000000L);
        String base = name == null ? "分类" : name;
        if (base.length() + suffix.length() > MAX_NAME_LENGTH) {
            base = base.substring(0, MAX_NAME_LENGTH - suffix.length());
        }
        return base + suffix;
    }
}
