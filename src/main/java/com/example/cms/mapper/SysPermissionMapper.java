package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cms.entity.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 权限持久层。
 */
@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

    List<SysPermission> selectByUserId(@Param("userId") Long userId);

    List<SysPermission> selectAllOrdered();

    int countChildren(@Param("parentId") Long parentId);

    int countRoleRefs(@Param("permissionId") Long permissionId);
}
