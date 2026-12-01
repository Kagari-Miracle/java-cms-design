<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="分类管理"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>分类管理</h2>
        <span class="hint">parent_id 自关联的多级分类，停用前需先停用子分类，删除前需清空子分类与文章</span>
    </div>
    <div class="actions">
        <button class="btn" id="toggleAllBtn" type="button" aria-controls="categoryRows"
                aria-expanded="true">全部收起</button>
        <button class="btn primary" id="addRootBtn" type="button">+ 新增一级分类</button>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="categoryKeyword" placeholder="搜索分类名称 / 描述" style="width:260px;">
        <button class="btn" id="clearKeywordBtn" type="button">清空</button>
        <span class="hint" id="filterHint"></span>
    </div>
    <table class="data-table">
        <thead>
        <tr>
            <th>分类名称</th>
            <th style="width:100px;">文章数</th>
            <th style="width:80px;">排序号</th>
            <th style="width:90px;">状态</th>
            <th style="width:160px;">更新时间</th>
            <th style="width:360px;">操作</th>
        </tr>
        </thead>
        <tbody id="categoryRows">
        <tr><td colspan="6" class="empty">加载中…</td></tr>
        </tbody>
    </table>
</div>

<div class="modal-mask" id="categoryModal">
    <div class="modal">
        <div class="modal-header">
            <span id="categoryModalTitle">新增分类</span>
            <span class="close" data-close="categoryModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="formId">
            <input type="hidden" id="formVersion">
            <div class="form-row">
                <label>上级分类</label>
                <div class="field">
                    <select id="formParentId" style="width:100%;">
                        <option value="0">顶级分类</option>
                    </select>
                    <div class="field-hint">编辑时不能把上级选择为自身或自身的子分类。</div>
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>名称</label>
                <div class="field">
                    <input type="text" id="formName" maxlength="50" placeholder="同一层级下名称不能重复">
                    <div class="error" id="errName"></div>
                </div>
            </div>
            <div class="form-row">
                <label>描述</label>
                <div class="field">
                    <textarea id="formDescription" rows="3" maxlength="200"
                              placeholder="分类用途说明，最多 200 个字符"></textarea>
                </div>
            </div>
            <div class="form-row">
                <label>排序号</label>
                <div class="field">
                    <input type="number" id="formSort" min="0" max="9999" value="0" style="width:140px;">
                    <div class="field-hint">数值越小越靠前，也可在列表中直接上移 / 下移。</div>
                </div>
            </div>
            <div class="form-row">
                <label>状态</label>
                <div class="field">
                    <select id="formStatus" style="width:140px;">
                        <option value="1">启用</option>
                        <option value="0">停用</option>
                    </select>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="categoryModal">取消</button>
            <button class="btn primary" id="saveCategoryBtn" type="button">保存</button>
        </div>
    </div>
</div>

<script>
    (function () {
        var state = {
            tree: [],
            collapsed: {},
            byId: {},
            canAdd: false,
            canEdit: false,
            canDelete: false,
            canSort: false
        };

        function indexNodes(nodes, parent) {
            (nodes || []).forEach(function (node) {
                node._parentId = parent ? parent.id : null;
                state.byId[node.id] = node;
                indexNodes(node.children || [], node);
            });
        }

        function renderRows(nodes, depth) {
            var forceExpand = !!state.keyword;
            var html = '';
            (nodes || []).forEach(function (node) {
                var hasChildren = node.children && node.children.length > 0;
                var collapsed = !forceExpand && !!state.collapsed[node.id];
                var indent = '<span class="tree-indent" style="width:' + (depth * 18) + 'px;"></span>';
                var toggle = hasChildren && !forceExpand
                    ? '<button class="tree-toggle" type="button" data-action="toggle" data-id="'
                        + node.id + '" aria-expanded="' + (!collapsed) + '" aria-label="'
                        + (collapsed ? '展开' : '收起') + CMS.escapeHtml(node.name) + '的子分类">'
                        + (collapsed ? '&#9656;' : '&#9662;') + '</button>'
                    : '<span class="tree-toggle placeholder" aria-hidden="true">&#9662;</span>';
                var desc = node.description
                    ? '<div class="category-desc">' + CMS.escapeHtml(node.description) + '</div>' : '';
                var count = '<a class="category-count' + (node.articleCount ? '' : ' zero') + '" href="'
                    + CMS.ctx + '/content/article?categoryId=' + node.id
                    + '&includeChildren=true" title="查看该分类下的文章">'
                    + (node.articleCount || 0) + ' 篇</a>';
                var actions = [];
                if (state.canAdd) {
                    actions.push('<button class="btn small" data-action="child" data-id="'
                        + node.id + '">加子级</button>');
                }
                if (state.canEdit) {
                    actions.push('<button class="btn small" data-action="edit" data-id="'
                        + node.id + '">编辑</button>');
                }
                if (state.canSort) {
                    actions.push('<button class="btn small" data-action="up" data-id="'
                        + node.id + '">上移</button>');
                    actions.push('<button class="btn small" data-action="down" data-id="'
                        + node.id + '">下移</button>');
                }
                if (state.canEdit) {
                    actions.push('<button class="btn small" data-action="status" data-id="' + node.id
                        + '" data-status="' + (node.status === 1 ? 0 : 1) + '">'
                        + (node.status === 1 ? '停用' : '启用') + '</button>');
                }
                if (state.canDelete) {
                    actions.push('<button class="btn small danger" data-action="delete" data-id="'
                        + node.id + '">删除</button>');
                }
                html += '<tr>'
                    + '<td><div class="category-name">' + indent + toggle
                    + CMS.escapeHtml(node.name) + '</div>' + desc + '</td>'
                    + '<td>' + count + '</td>'
                    + '<td>' + (node.sort == null ? 0 : node.sort) + '</td>'
                    + '<td>' + CMS.statusTag(node.status) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(node.updateTime) + '</td>'
                    + '<td><div class="row-actions">' + actions.join('') + '</div></td>'
                    + '</tr>';
                if (hasChildren && !collapsed) {
                    html += renderRows(node.children, depth + 1);
                }
            });
            return html;
        }

        function matchNode(node, keyword) {
            var name = (node.name || '').toLowerCase();
            var desc = (node.description || '').toLowerCase();
            return name.indexOf(keyword) >= 0 || desc.indexOf(keyword) >= 0;
        }

        /** 关键字过滤：命中父节点时保留整棵子树，仅命中子节点时保留其祖先路径。 */
        function filterTree(nodes, keyword) {
            var result = [];
            (nodes || []).forEach(function (node) {
                var children = filterTree(node.children || [], keyword);
                if (matchNode(node, keyword)) {
                    result.push(Object.assign({}, node, { children: node.children || [] }));
                } else if (children.length > 0) {
                    result.push(Object.assign({}, node, { children: children }));
                }
            });
            return result;
        }

        function render() {
            state.keyword = document.getElementById('categoryKeyword').value.trim().toLowerCase();
            var nodes = state.keyword ? filterTree(state.tree, state.keyword) : state.tree;
            var hint = document.getElementById('filterHint');
            hint.textContent = state.keyword ? '筛选结果仅展示匹配分类及其上级' : '';
            var emptyText = state.keyword ? '未找到匹配的分类' : '暂无分类，点击右上角新增';
            document.getElementById('categoryRows').innerHTML = renderRows(nodes, 0)
                || '<tr><td colspan="6" class="empty">' + emptyText + '</td></tr>';
        }

        function load() {
            document.getElementById('categoryRows').innerHTML =
                '<tr><td colspan="6" class="empty">加载中…</td></tr>';
            CMS.request('/api/categories').then(function (tree) {
                state.tree = tree || [];
                state.byId = {};
                indexNodes(state.tree, null);
                render();
            }).catch(function (e) {
                document.getElementById('categoryRows').innerHTML =
                    '<tr><td colspan="6" class="empty">加载失败：' + CMS.escapeHtml(e.message) + '</td></tr>';
                CMS.toast(e.message, true);
            });
        }

        function findSiblings(nodes, id) {
            for (var i = 0; i < nodes.length; i++) {
                if (nodes[i].id === id) {
                    return nodes;
                }
                if (nodes[i].children && nodes[i].children.length > 0) {
                    var found = findSiblings(nodes[i].children, id);
                    if (found) {
                        return found;
                    }
                }
            }
            return null;
        }

        function collectSubtreeIds(node) {
            var ids = [node.id];
            (node.children || []).forEach(function (child) {
                ids = ids.concat(collectSubtreeIds(child));
            });
            return ids;
        }

        function fillParentOptions(selectedParentId, excludeIds) {
            var select = document.getElementById('formParentId');
            select.innerHTML = '<option value="0">顶级分类</option>'
                + CMS.categoryOptions(state.tree, selectedParentId, excludeIds || [], '');
        }

        function openForm(id, parentId) {
            var node = id ? state.byId[id] : null;
            document.getElementById('categoryModalTitle').textContent = node ? '编辑分类' : '新增分类';
            document.getElementById('formId').value = node ? node.id : '';
            document.getElementById('formVersion').value = node && node.version != null ? node.version : '';
            document.getElementById('formName').value = node ? node.name : '';
            document.getElementById('formDescription').value = node ? (node.description || '') : '';
            document.getElementById('formSort').value = node && node.sort != null ? node.sort : 0;
            document.getElementById('formStatus').value = node ? String(node.status) : '1';
            document.getElementById('errName').textContent = '';
            var excludeIds = node ? collectSubtreeIds(node) : [];
            var selectedParent = node ? (node.parentId || 0) : (parentId || 0);
            fillParentOptions(selectedParent, excludeIds);
            document.getElementById('formParentId').value = String(selectedParent);
            CMS.openModal('categoryModal');
        }

        function saveCategory() {
            var id = document.getElementById('formId').value;
            var name = document.getElementById('formName').value.trim();
            var sortValue = document.getElementById('formSort').value;
            if (!name) {
                document.getElementById('errName').textContent = '分类名称不能为空';
                return;
            }
            if (sortValue === '' || Number(sortValue) < 0) {
                CMS.toast('排序号不能小于 0', true);
                return;
            }
            var body = {
                id: id ? Number(id) : null,
                parentId: Number(document.getElementById('formParentId').value || 0),
                name: name,
                description: document.getElementById('formDescription').value.trim(),
                sort: Number(sortValue),
                status: Number(document.getElementById('formStatus').value),
                version: id ? Number(document.getElementById('formVersion').value) : null
            };
            var method = id ? 'PUT' : 'POST';
            CMS.request('/api/categories', { method: method, body: body }).then(function () {
                CMS.closeModal('categoryModal');
                CMS.toast('保存成功');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function move(id, direction) {
            var siblings = findSiblings(state.tree, id);
            if (!siblings) {
                return;
            }
            var index = siblings.findIndex(function (item) { return item.id === id; });
            var target = direction === 'up' ? index - 1 : index + 1;
            if (index < 0 || target < 0 || target >= siblings.length) {
                return;
            }
            var temp = siblings[index];
            siblings[index] = siblings[target];
            siblings[target] = temp;
            // 同层重新编号为 0,10,20…，避免原排序号重复导致移动后顺序不稳定
            var items = siblings.map(function (item, position) {
                return { id: item.id, sort: position * 10 };
            });
            CMS.request('/api/categories/sort', { method: 'PUT', body: items }).then(function () {
                CMS.toast('排序已更新');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
                load();
            });
        }

        function changeStatus(id, status) {
            var action = status === 1 ? '启用' : '停用';
            if (!window.confirm('确认' + action + '该分类？')) {
                return;
            }
            CMS.request('/api/categories/' + id + '/status?status=' + status, { method: 'PUT' })
                .then(function () {
                    CMS.toast(action + '成功');
                    load();
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function deleteCategory(id) {
            if (!window.confirm('确认删除该分类？存在子分类或文章时会被拒绝。')) {
                return;
            }
            CMS.request('/api/categories/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function toggle(id) {
            state.collapsed[id] = !state.collapsed[id];
            render();
        }

        function toggleAll() {
            var button = document.getElementById('toggleAllBtn');
            var collapse = button.textContent.indexOf('收起') >= 0;
            state.collapsed = {};
            if (collapse) {
                Object.keys(state.byId).forEach(function (id) {
                    state.collapsed[id] = true;
                });
            }
            button.textContent = collapse ? '全部展开' : '全部收起';
            button.setAttribute('aria-expanded', collapse ? 'false' : 'true');
            render();
        }

        document.getElementById('categoryRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'toggle') { toggle(id); }
            if (action === 'child') { openForm(null, id); }
            if (action === 'edit') { openForm(id, null); }
            if (action === 'up') { move(id, 'up'); }
            if (action === 'down') { move(id, 'down'); }
            if (action === 'status') { changeStatus(id, Number(btn.getAttribute('data-status'))); }
            if (action === 'delete') { deleteCategory(id); }
        });

        document.getElementById('saveCategoryBtn').addEventListener('click', saveCategory);
        document.getElementById('addRootBtn').addEventListener('click', function () { openForm(null, 0); });
        document.getElementById('toggleAllBtn').addEventListener('click', toggleAll);
        document.getElementById('categoryKeyword').addEventListener('input', function () {
            if (state.tree.length > 0) {
                render();
            }
        });
        document.getElementById('clearKeywordBtn').addEventListener('click', function () {
            document.getElementById('categoryKeyword').value = '';
            render();
        });
        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });
        document.getElementById('formName').addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                saveCategory();
            }
        });

        CMS.userReady.then(function () {
            state.canAdd = CMS.hasPermission('category:add');
            state.canEdit = CMS.hasPermission('category:edit');
            state.canDelete = CMS.hasPermission('category:delete');
            state.canSort = CMS.hasPermission('category:sort');
            if (!state.canAdd) {
                document.getElementById('addRootBtn').style.display = 'none';
            }
            load();
        });
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
