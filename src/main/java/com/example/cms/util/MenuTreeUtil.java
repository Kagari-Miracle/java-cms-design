package com.example.cms.util;

import com.example.cms.entity.SysPermission;
import com.example.cms.vo.MenuVO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜单树构建：一次遍历建节点，再一次遍历挂父子，避免递归查库造成 N+1。
 */
public final class MenuTreeUtil {

    private MenuTreeUtil() {
    }

    public static List<MenuVO> build(List<SysPermission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysPermission> sorted = new ArrayList<>(permissions);
        sorted.sort(Comparator.comparing(SysPermission::getSort, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(SysPermission::getId, Comparator.nullsLast(Long::compareTo)));

        Map<Long, MenuVO> nodeMap = new HashMap<>();
        for (SysPermission permission : sorted) {
            MenuVO node = new MenuVO();
            node.setId(permission.getId());
            node.setParentId(permission.getParentId());
            node.setName(permission.getPermName());
            node.setPath(permission.getPath());
            node.setIcon(permission.getIcon());
            node.setSort(permission.getSort());
            nodeMap.put(permission.getId(), node);
        }

        List<MenuVO> roots = new ArrayList<>();
        for (SysPermission permission : sorted) {
            MenuVO node = nodeMap.get(permission.getId());
            Long parentId = permission.getParentId();
            MenuVO parent = parentId == null ? null : nodeMap.get(parentId);
            if (parent == null) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }
}
