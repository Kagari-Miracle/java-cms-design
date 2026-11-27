package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cms.entity.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 角色持久层。
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    List<SysRole> selectByUserId(@Param("userId") Long userId);

    List<Long> selectPermissionIds(@Param("roleId") Long roleId);

    int countUsers(@Param("roleId") Long roleId);

    List<SysRole> selectAllEnabled();
}
