package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.UserFormDTO;
import com.example.cms.dto.UserQueryDTO;
import com.example.cms.dto.UserVO;

import java.util.List;

/**
 * 用户管理服务。
 */
public interface UserService {

    PageResult<UserVO> page(UserQueryDTO query);

    UserVO detail(Long id);

    Long create(UserFormDTO dto);

    void update(UserFormDTO dto);

    void delete(Long id, Long currentUserId);

    void resetPassword(Long id, String newPassword);

    List<Long> roleIds(Long userId);

    void assignRoles(Long userId, List<Long> roleIds);
}
