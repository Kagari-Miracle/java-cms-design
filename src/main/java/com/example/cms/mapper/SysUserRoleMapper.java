package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cms.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户-角色关联持久层。
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
}
