package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.dto.UserRoleSummary;
import com.example.cms.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户持久层。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    SysUser selectByUsername(@Param("username") String username);

    IPage<SysUser> selectUserPage(Page<SysUser> page,
                                  @Param("keyword") String keyword,
                                  @Param("status") Integer status);

    int updateLoginInfo(@Param("id") Long id,
                        @Param("lastLoginTime") LocalDateTime lastLoginTime,
                        @Param("lastLoginIp") String lastLoginIp);

    int logicDeleteWithRename(@Param("id") Long id,
                              @Param("username") String username,
                              @Param("nickname") String nickname);

    int updatePassword(@Param("id") Long id,
                       @Param("password") String password,
                       @Param("salt") String salt);

    List<UserRoleSummary> selectRoleSummaries(@Param("userIds") List<Long> userIds);
}
