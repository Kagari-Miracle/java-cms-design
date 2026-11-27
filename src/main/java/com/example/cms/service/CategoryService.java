package com.example.cms.service;

import com.example.cms.dto.CategoryFormDTO;
import com.example.cms.dto.CategorySortDTO;
import com.example.cms.vo.CategoryTreeVO;

import java.util.List;

/**
 * 多级分类服务。
 */
public interface CategoryService {

    /** 查询分类树，status 为空时返回全部；节点带直接文章数。 */
    List<CategoryTreeVO> tree(Integer status);

    /** 查询单个分类，供编辑回填。 */
    CategoryTreeVO detail(Long id);

    /** 新增分类，返回主键。 */
    Long create(CategoryFormDTO dto);

    /** 编辑分类，使用 version 做乐观锁。 */
    void update(CategoryFormDTO dto);

    /** 删除分类：存在子分类或仍有文章时拒绝。 */
    void delete(Long id);

    /** 启用 / 停用分类；停用前要求子分类已全部停用。 */
    void changeStatus(Long id, Integer status);

    /** 批量提交排序号。 */
    void sort(List<CategorySortDTO> items);

    /** 返回分类自身及全部后代 ID，用于“包含子分类”的文章查询与循环引用校验。 */
    List<Long> selfAndDescendantIds(Long categoryId);

    /** 返回从一级分类到当前分类的名称路径，如“技术 / 后端 / Java”。 */
    String categoryPath(Long categoryId);
}
