<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="用户管理"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <h2>用户管理</h2>
    <span class="hint">支持按账号 / 昵称 / 邮箱检索，删除为逻辑删除</span>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="keyword" placeholder="账号 / 昵称 / 邮箱" style="width:220px;">
        <select id="status" style="width:120px;">
            <option value="">全部状态</option>
            <option value="1">启用</option>
            <option value="0">停用</option>
        </select>
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
        <div class="spacer"></div>
        <button class="btn primary" id="addBtn" type="button">新增用户</button>
    </div>

    <table class="data-table">
        <thead>
        <tr>
            <th style="width:60px;">ID</th>
            <th>用户名</th>
            <th>昵称</th>
            <th>角色</th>
            <th>邮箱</th>
            <th>手机号</th>
            <th style="width:80px;">状态</th>
            <th>最后登录</th>
            <th style="width:230px;">操作</th>
        </tr>
        </thead>
        <tbody id="userRows">
        <tr><td colspan="9" class="empty">加载中…</td></tr>
        </tbody>
    </table>

    <div class="pagination">
        <span id="pageInfo">-</span>
        <button class="btn small" id="prevBtn" type="button">上一页</button>
        <button class="btn small" id="nextBtn" type="button">下一页</button>
    </div>
</div>

<div class="modal-mask" id="userModal">
    <div class="modal">
        <div class="modal-header">
            <span id="userModalTitle">新增用户</span>
            <span class="close" data-close="userModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="userId">
            <div class="form-row">
                <label><span class="required">*</span>用户名</label>
                <div class="field">
                    <input type="text" id="formUsername" maxlength="30" placeholder="字母、数字、下划线，3-30 位">
                    <div class="error" id="errUsername"></div>
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>昵称</label>
                <div class="field">
                    <input type="text" id="formNickname" maxlength="30">
                    <div class="error" id="errNickname"></div>
                </div>
            </div>
            <div class="form-row">
                <label id="passwordLabel"><span class="required">*</span>密码</label>
                <div class="field">
                    <input type="password" id="formPassword" maxlength="32" placeholder="6-32 位，编辑时留空表示不修改">
                    <div class="error" id="errPassword"></div>
                </div>
            </div>
            <div class="form-row">
                <label>邮箱</label>
                <div class="field">
                    <input type="email" id="formEmail" maxlength="100">
                </div>
            </div>
            <div class="form-row">
                <label>手机号</label>
                <div class="field">
                    <input type="text" id="formPhone" maxlength="11">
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
            <div class="form-row">
                <label>角色</label>
                <div class="field">
                    <div class="checkbox-list" id="roleOptions">
                        <span class="text-muted">加载中…</span>
                    </div>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="userModal">取消</button>
            <button class="btn primary" id="saveUserBtn" type="button">保存</button>
        </div>
    </div>
</div>

<div class="modal-mask" id="passwordModal">
    <div class="modal" style="width:420px;">
        <div class="modal-header">
            <span>重置密码</span>
            <span class="close" data-close="passwordModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="passwordUserId">
            <div class="form-row">
                <label><span class="required">*</span>新密码</label>
                <div class="field">
                    <input type="password" id="newPassword" maxlength="32" placeholder="6-32 位">
                </div>
            </div>
            <p class="text-muted" style="font-size:12px;">重置后用户需使用新密码重新登录。</p>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="passwordModal">取消</button>
            <button class="btn primary" id="savePasswordBtn" type="button">确认重置</button>
        </div>
    </div>
</div>

<script>
    (function () {
        var state = { pageNum: 1, pageSize: 10, total: 0 };
        var roles = [];

        function loadRoles() {
            return CMS.request('/api/roles/options').then(function (data) {
                roles = data || [];
                return roles;
            });
        }

        function roleCheckboxes(selected) {
            var selectedIds = (selected || []).map(String);
            return roles.map(function (role) {
                var checked = selectedIds.indexOf(String(role.id)) >= 0 ? ' checked' : '';
                return '<label><input type="checkbox" class="role-check" value="' + role.id + '"' + checked + '>'
                    + CMS.escapeHtml(role.roleName) + '</label>';
            }).join('') || '<span class="text-muted">暂无可分配角色</span>';
        }

        function renderRows(records) {
            var tbody = document.getElementById('userRows');
            if (!records || records.length === 0) {
                tbody.innerHTML = '<tr><td colspan="9" class="empty">暂无数据</td></tr>';
                return;
            }
            tbody.innerHTML = records.map(function (user) {
                var roleNames = (user.roleNames || []).map(function (name) {
                    return '<span class="tag gray">' + CMS.escapeHtml(name) + '</span>';
                }).join(' ') || '<span class="text-muted">未分配</span>';
                return '<tr>'
                    + '<td>' + user.id + '</td>'
                    + '<td>' + CMS.escapeHtml(user.username) + '</td>'
                    + '<td>' + CMS.escapeHtml(user.nickname) + '</td>'
                    + '<td>' + roleNames + '</td>'
                    + '<td>' + CMS.escapeHtml(user.email || '-') + '</td>'
                    + '<td>' + CMS.escapeHtml(user.phone || '-') + '</td>'
                    + '<td>' + CMS.statusTag(user.status) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(user.lastLoginTime) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn small" data-action="edit" data-id="' + user.id + '">编辑</button> '
                    + '<button class="btn small" data-action="pwd" data-id="' + user.id + '">重置密码</button> '
                    + '<button class="btn small danger" data-action="delete" data-id="' + user.id + '">删除</button>'
                    + '</td>'
                    + '</tr>';
            }).join('');
        }

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            var keyword = document.getElementById('keyword').value.trim();
            var status = document.getElementById('status').value;
            var url = '/api/users?pageNum=' + state.pageNum + '&pageSize=' + state.pageSize;
            if (keyword) {
                url += '&keyword=' + encodeURIComponent(keyword);
            }
            if (status !== '') {
                url += '&status=' + status;
            }
            CMS.request(url).then(function (page) {
                state.total = page.total;
                renderRows(page.records);
                var pages = Math.max(1, Math.ceil(page.total / state.pageSize));
                document.getElementById('pageInfo').textContent =
                    '共 ' + page.total + ' 条，第 ' + state.pageNum + ' / ' + pages + ' 页';
                document.getElementById('prevBtn').disabled = state.pageNum <= 1;
                document.getElementById('nextBtn').disabled = state.pageNum >= pages;
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openCreate() {
            document.getElementById('userModalTitle').textContent = '新增用户';
            document.getElementById('userId').value = '';
            document.getElementById('formUsername').value = '';
            document.getElementById('formUsername').disabled = false;
            document.getElementById('formNickname').value = '';
            document.getElementById('formPassword').value = '';
            document.getElementById('formEmail').value = '';
            document.getElementById('formPhone').value = '';
            document.getElementById('formStatus').value = '1';
            document.getElementById('roleOptions').innerHTML = roleCheckboxes([]);
            CMS.openModal('userModal');
        }

        function openEdit(id) {
            CMS.request('/api/users/' + id).then(function (user) {
                document.getElementById('userModalTitle').textContent = '编辑用户';
                document.getElementById('userId').value = user.id;
                document.getElementById('formUsername').value = user.username;
                document.getElementById('formUsername').disabled = true;
                document.getElementById('formNickname').value = user.nickname || '';
                document.getElementById('formPassword').value = '';
                document.getElementById('formEmail').value = user.email || '';
                document.getElementById('formPhone').value = user.phone || '';
                document.getElementById('formStatus').value = String(user.status);
                document.getElementById('roleOptions').innerHTML = roleCheckboxes(user.roleIds);
                CMS.openModal('userModal');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function collectRoleIds() {
            return Array.prototype.slice.call(document.querySelectorAll('.role-check:checked'))
                .map(function (item) { return Number(item.value); });
        }

        function saveUser() {
            var id = document.getElementById('userId').value;
            var body = {
                id: id ? Number(id) : null,
                username: document.getElementById('formUsername').value.trim(),
                nickname: document.getElementById('formNickname').value.trim(),
                password: document.getElementById('formPassword').value,
                email: document.getElementById('formEmail').value.trim(),
                phone: document.getElementById('formPhone').value.trim(),
                status: Number(document.getElementById('formStatus').value),
                roleIds: collectRoleIds()
            };
            if (!body.username || !body.nickname) {
                CMS.toast('用户名和昵称为必填项', true);
                return;
            }
            if (!id && !body.password) {
                CMS.toast('新增用户必须设置密码', true);
                return;
            }
            var method = id ? 'PUT' : 'POST';
            CMS.request('/api/users', { method: method, body: body }).then(function () {
                CMS.closeModal('userModal');
                CMS.toast('保存成功');
                load(id ? state.pageNum : 1);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function deleteUser(id) {
            if (!window.confirm('确认删除该用户？删除后账号将进入逻辑删除状态。')) {
                return;
            }
            CMS.request('/api/users/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openPassword(id) {
            document.getElementById('passwordUserId').value = id;
            document.getElementById('newPassword').value = '';
            CMS.openModal('passwordModal');
        }

        function savePassword() {
            var id = document.getElementById('passwordUserId').value;
            var pwd = document.getElementById('newPassword').value;
            if (!pwd || pwd.length < 6) {
                CMS.toast('密码至少 6 位', true);
                return;
            }
            CMS.request('/api/users/' + id + '/password', {
                method: 'PUT',
                body: { newPassword: pwd }
            }).then(function () {
                CMS.closeModal('passwordModal');
                CMS.toast('密码已重置');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('keyword').value = '';
            document.getElementById('status').value = '';
            load(1);
        });
        document.getElementById('addBtn').addEventListener('click', openCreate);
        document.getElementById('saveUserBtn').addEventListener('click', saveUser);
        document.getElementById('savePasswordBtn').addEventListener('click', savePassword);
        document.getElementById('prevBtn').addEventListener('click', function () { load(state.pageNum - 1); });
        document.getElementById('nextBtn').addEventListener('click', function () { load(state.pageNum + 1); });
        document.getElementById('keyword').addEventListener('keydown', function (e) {
            if (e.key === 'Enter') { load(1); }
        });

        document.getElementById('userRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) { return; }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'edit') { openEdit(id); }
            if (action === 'pwd') { openPassword(id); }
            if (action === 'delete') { deleteUser(id); }
        });

        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });

        Promise.all([loadRoles()]).then(function () { load(1); }).catch(function (e) {
            CMS.toast(e.message, true);
        });
    })();
</script>

<%@ include file="../common/footer.jsp" %>
