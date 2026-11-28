package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.common.BusinessException;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.TagFormDTO;
import com.example.cms.dto.TagQueryDTO;
import com.example.cms.entity.SysTag;
import com.example.cms.mapper.SysArticleTagMapper;
import com.example.cms.mapper.SysTagMapper;
import com.example.cms.service.ArticleService;
import com.example.cms.service.TagService;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.TagVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 标签服务实现。合并标签在事务内完成“迁移关联 → 删除源关联 → 逻辑删除源标签”。
 */
@Service
public class TagServiceImpl implements TagService {

    private static final int MAX_NAME_LENGTH = 50;
    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_DISABLED = 0;

    private final SysTagMapper tagMapper;
    private final SysArticleTagMapper articleTagMapper;
    private final ArticleService articleService;

    public TagServiceImpl(SysTagMapper tagMapper,
                          SysArticleTagMapper articleTagMapper,
                          ArticleService articleService) {
        this.tagMapper = tagMapper;
        this.articleTagMapper = articleTagMapper;
        this.articleService = articleService;
    }

    @Override
    public PageResult<TagVO> page(TagQueryDTO query) {
        if (query == null) {
            query = new TagQueryDTO();
        }
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        if (query.getStatus() != null
                && query.getStatus() != STATUS_ENABLED
                && query.getStatus() != STATUS_DISABLED) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签状态只能为 0 或 1");
        }
        query.setKeyword(trimToNull(query.getKeyword()));
        Page<TagVO> page = new Page<>(pageNum, pageSize);
        return PageResult.of(tagMapper.selectTagPage(page, query));
    }

    @Override
    public List<TagVO> options() {
        return tagMapper.selectTagOptions();
    }

    @Override
    @Transactional
    public Long create(TagFormDTO dto) {
        String name = normalizeName(dto.getName());
        ensureNameUnique(name, null);

        SysTag tag = new SysTag();
        tag.setName(name);
        tag.setColor(normalizeColor(dto.getColor()));
        tag.setDescription(trimToNull(dto.getDescription()));
        tag.setSort(dto.getSort() == null ? 0 : dto.getSort());
        tag.setStatus(dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus());
        try {
            tagMapper.insert(tag);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.CONFLICT, "已存在同名标签");
        }
        return tag.getId();
    }

    @Override
    @Transactional
    public void update(TagFormDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签 ID 不能为空");
        }
        if (dto.getVersion() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "缺少版本号，请刷新后重试");
        }
        SysTag tag = requireTag(dto.getId());
        String name = normalizeName(dto.getName());
        ensureNameUnique(name, tag.getId());

        tag.setName(name);
        tag.setColor(normalizeColor(dto.getColor()));
        tag.setDescription(trimToNull(dto.getDescription()));
        tag.setSort(dto.getSort() == null ? tag.getSort() : dto.getSort());
        tag.setStatus(dto.getStatus() == null ? tag.getStatus() : dto.getStatus());
        tag.setVersion(dto.getVersion());
        int rows;
        try {
            rows = tagMapper.updateById(tag);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(ResultCode.CONFLICT, "已存在同名标签");
        }
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "标签已被他人修改，请刷新后重试");
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysTag tag = requireTag(id);
        long used = articleTagMapper.countByTagId(id);
        if (used > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "该标签已被 " + used + " 篇文章使用，请先合并到其他标签后再删除");
        }
        int rows = tagMapper.logicDeleteWithRename(id, deletedName(tag.getName()));
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "标签已被删除或不存在");
        }
    }

    @Override
    @Transactional
    public void merge(Long sourceId, Long targetId) {
        if (sourceId == null || targetId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择源标签与目标标签");
        }
        if (sourceId.equals(targetId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能把标签合并到自身");
        }
        SysTag source = requireTag(sourceId);
        SysTag target = requireTag(targetId);
        if (target.getStatus() == null || target.getStatus() != STATUS_ENABLED) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "目标标签已停用，不能作为合并目标");
        }
        articleTagMapper.migrateTag(sourceId, targetId);
        articleTagMapper.deleteByTagId(sourceId);
        int rows = tagMapper.logicDeleteWithRename(sourceId, deletedName(source.getName()));
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "源标签已被删除或不存在");
        }
    }

    @Override
    public PageResult<ArticleVO> articlesByTag(Long tagId, long pageNum, long pageSize) {
        if (tagId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签 ID 不能为空");
        }
        requireTag(tagId);
        ArticleQueryDTO query = new ArticleQueryDTO();
        query.setTagId(tagId);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return articleService.page(query);
    }

    /** 标签名称全局唯一，编辑时排除自身。 */
    private void ensureNameUnique(String name, Long excludeId) {
        LambdaQueryWrapper<SysTag> wrapper = new LambdaQueryWrapper<SysTag>()
                .eq(SysTag::getName, name);
        if (excludeId != null) {
            wrapper.ne(SysTag::getId, excludeId);
        }
        if (tagMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "已存在同名标签");
        }
    }

    private SysTag requireTag(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签 ID 不能为空");
        }
        SysTag tag = tagMapper.selectById(id);
        if (tag == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "标签不存在");
        }
        return tag;
    }

    private String normalizeName(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标签名称不能为空");
        }
        if (value.length() > MAX_NAME_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "标签名称不能超过 " + MAX_NAME_LENGTH + " 个字符");
        }
        return value;
    }

    private String normalizeColor(String color) {
        String value = trimToNull(color);
        return value != null && value.length() > 20 ? value.substring(0, 20) : value;
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }

    /** 逻辑删除时为名称追加后缀，避免唯一索引挡住以后创建同名标签。 */
    private String deletedName(String name) {
        String suffix = "_d" + (System.currentTimeMillis() % 1000000L);
        String base = name == null ? "标签" : name;
        if (base.length() + suffix.length() > MAX_NAME_LENGTH) {
            base = base.substring(0, MAX_NAME_LENGTH - suffix.length());
        }
        return base + suffix;
    }
}
