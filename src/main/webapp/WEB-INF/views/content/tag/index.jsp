<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="标签管理"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>标签管理</h2>
        <span class="hint">标签与文章多对多；删除前需先合并或解除关联，合并会把源标签的文章关联迁移到目标标签</span>
    </div>
    <div class="actions">
        <button class="btn primary" id="addBtn" type="button">+ 新增标签</button>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="keyword" placeholder="标签名称 / 说明" style="width:240px;">
        <select id="status" style="width:130px;">
            <option value="">全部状态</option>
            <option value="1">启用</option>
            <option value="0">停用</option>
        </select>
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
    </div>
    <table class="data-table">
        <thead>
        <tr>
            <th style="width:60px;">ID</th>
            <th style="width:180px;">标签</th>
            <th>说明</th>
            <th style="width:100px;">文章数</th>
            <th style="width:80px;">排序</th>
            <th style="width:90px;">状态</th>
            <th style="width:160px;">更新时间</th>
            <th style="width:220px;">操作</th>
        </tr>
        </thead>
        <tbody id="tagRows">
        <tr><td colspan="8" class="empty">加载中…</td></tr>
        </tbody>
    </table>
    <div class="pagination">
        <label class="page-size">
            每页
            <select id="pageSize">
                <option value="10">10</option>
                <option value="20">20</option>
                <option value="50">50</option>
            </select>
            条
        </label>
        <div class="spacer"></div>
        <span id="pageInfo">-</span>
        <button class="btn small" id="prevBtn" type="button">上一页</button>
        <button class="btn small" id="nextBtn" type="button">下一页</button>
    </div>
</div>

<div class="modal-mask" id="tagFormModal">
    <div class="modal">
        <div class="modal-header">
            <span id="tagFormTitle">新增标签</span>
            <span class="close" data-close="tagFormModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="formId">
            <input type="hidden" id="formVersion">
            <div class="form-row">
                <label><span class="required">*</span>名称</label>
                <div class="field">
                    <input type="text" id="formName" maxlength="50" placeholder="标签名称全局唯一，最多 50 个字符">
                    <div class="error" id="errName"></div>
                </div>
            </div>
            <div class="form-row">
                <label>颜色</label>
                <div class="field">
                    <input type="color" id="formColor" class="color-input" value="#2d6cdf">
                    <div class="field-hint">用于列表中的标签色点，默认蓝色。</div>
                </div>
            </div>
            <div class="form-row">
                <label>说明</label>
                <div class="field">
                    <textarea id="formDescription" rows="3" maxlength="200"
                              placeholder="标签用途说明，最多 200 个字符"></textarea>
                </div>
            </div>
            <div class="form-row">
                <label>排序号</label>
                <div class="field">
                    <input type="number" id="formSort" min="0" max="9999" value="0" style="width:140px;">
                    <div class="field-hint">数值越小越靠前。</div>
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
            <button class="btn" type="button" data-close="tagFormModal">取消</button>
            <button class="btn primary" id="saveTagBtn" type="button">保存</button>
        </div>
    </div>
</div>

<div class="modal-mask" id="mergeModal">
    <div class="modal">
        <div class="modal-header">
            <span>合并标签</span>
            <span class="close" data-close="mergeModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="mergeSourceId">
            <div class="tag-merge-source" id="mergeSourceInfo"></div>
            <div class="form-row">
                <label><span class="required">*</span>目标标签</label>
                <div class="field">
                    <select id="mergeTargetId" style="width:100%;"></select>
                    <div class="field-hint">源标签下的文章关联会迁移到目标标签，随后源标签被删除。</div>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="mergeModal">取消</button>
            <button class="btn primary" id="confirmMergeBtn" type="button">确认合并</button>
        </div>
    </div>
</div>

<script>
    (function () {
        var state = {
            pageNum: 1,
            pageSize: 10,
            total: 0,
            records: [],
            byId: {}
        };

        var canAdd = false;
        var canEdit = false;
        var canDelete = false;
        var canMerge = false;

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            document.getElementById('tagRows').innerHTML =
                '<tr><td colspan="8" class="empty">加载中…</td></tr>';
            var params = ['pageNum=' + state.pageNum, 'pageSize=' + state.pageSize];
            var keyword = document.getElementById('keyword').value.trim();
            var status = document.getElementById('status').value;
            if (keyword) {
                params.push('keyword=' + encodeURIComponent(keyword));
            }
            if (status !== '') {
                params.push('status=' + status);
            }
            CMS.request('/api/tags?' + params.join('&')).then(function (page) {
                state.total = page.total;
                state.records = page.records || [];
                state.byId = {};
                state.records.forEach(function (tag) {
                    state.byId[tag.id] = tag;
                });
                renderRows(state.records);
                var pages = Math.max(1, Math.ceil(page.total / state.pageSize));
                document.getElementById('pageInfo').textContent =
                    '共 ' + page.total + ' 条，第 ' + state.pageNum + ' / ' + pages + ' 页';
                document.getElementById('prevBtn').disabled = state.pageNum <= 1;
                document.getElementById('nextBtn').disabled = state.pageNum >= pages;
            }).catch(function (e) {
                document.getElementById('tagRows').innerHTML =
                    '<tr><td colspan="8" class="empty">加载失败：' + CMS.escapeHtml(e.message) + '</td></tr>';
                CMS.toast(e.message, true);
            });
        }

        function renderRows(records) {
            if (!records || records.length === 0) {
                document.getElementById('tagRows').innerHTML =
                    '<tr><td colspan="8" class="empty">暂无标签，点击右上角新增</td></tr>';
                return;
            }
            document.getElementById('tagRows').innerHTML = records.map(function (tag) {
                var color = tag.color ? CMS.escapeHtml(tag.color) : '#2d6cdf';
                var name = '<span class="tag-name-cell"><span class="tag-dot" style="background:'
                    + color + '"></span>' + CMS.escapeHtml(tag.name) + '</span>';
                var count = '<a class="category-count' + (tag.articleCount ? '' : ' zero') + '" href="'
                    + CMS.ctx + '/content/article?tagId=' + tag.id + '" title="查看该标签下的文章">'
                    + (tag.articleCount || 0) + ' 篇</a>';
                var actions = [];
                if (canEdit) {
                    actions.push('<button class="btn small" data-action="edit" data-id="'
                        + tag.id + '">编辑</button>');
                }
                if (canMerge) {
                    actions.push('<button class="btn small" data-action="merge" data-id="'
                        + tag.id + '">合并</button>');
                }
                if (canDelete) {
                    actions.push('<button class="btn small danger" data-action="delete" data-id="'
                        + tag.id + '">删除</button>');
                }
                return '<tr>'
                    + '<td>' + tag.id + '</td>'
                    + '<td>' + name + '</td>'
                    + '<td>' + (tag.description ? CMS.escapeHtml(tag.description) : '<span class="text-muted">-</span>') + '</td>'
                    + '<td>' + count + '</td>'
                    + '<td>' + (tag.sort == null ? 0 : tag.sort) + '</td>'
                    + '<td>' + CMS.statusTag(tag.status) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(tag.updateTime) + '</td>'
                    + '<td><div class="row-actions">' + actions.join('') + '</div></td>'
                    + '</tr>';
            }).join('');
        }

        function openForm(id) {
            var tag = id ? state.byId[id] : null;
            document.getElementById('tagFormTitle').textContent = tag ? '编辑标签' : '新增标签';
            document.getElementById('formId').value = tag ? tag.id : '';
            document.getElementById('formVersion').value = tag && tag.version != null ? tag.version : '';
            document.getElementById('formName').value = tag ? tag.name : '';
            document.getElementById('formColor').value = tag && tag.color ? tag.color : '#2d6cdf';
            document.getElementById('formDescription').value = tag ? (tag.description || '') : '';
            document.getElementById('formSort').value = tag && tag.sort != null ? tag.sort : 0;
            document.getElementById('formStatus').value = tag ? String(tag.status) : '1';
            document.getElementById('errName').textContent = '';
            CMS.openModal('tagFormModal');
        }

        function saveTag() {
            var id = document.getElementById('formId').value;
            var name = document.getElementById('formName').value.trim();
            if (!name) {
                document.getElementById('errName').textContent = '标签名称不能为空';
                return;
            }
            if (name.length > 50) {
                document.getElementById('errName').textContent = '标签名称不能超过 50 个字符';
                return;
            }
            document.getElementById('errName').textContent = '';
            var body = {
                id: id ? Number(id) : null,
                name: name,
                color: document.getElementById('formColor').value,
                description: document.getElementById('formDescription').value.trim(),
                sort: Number(document.getElementById('formSort').value || 0),
                status: Number(document.getElementById('formStatus').value),
                version: id ? Number(document.getElementById('formVersion').value) : null
            };
            var method = id ? 'PUT' : 'POST';
            CMS.request('/api/tags', { method: method, body: body }).then(function () {
                CMS.closeModal('tagFormModal');
                CMS.toast('保存成功');
                load(id ? state.pageNum : 1);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openMerge(id) {
            var tag = state.byId[id];
            if (!tag) {
                return;
            }
            document.getElementById('mergeSourceId').value = id;
            document.getElementById('mergeSourceInfo').textContent =
                '源标签：' + tag.name + '（当前关联 ' + (tag.articleCount || 0) + ' 篇文章）';
            CMS.request('/api/tags/options').then(function (list) {
                var options = ['<option value="">请选择目标标签</option>'];
                (list || []).forEach(function (item) {
                    if (item.id !== id) {
                        options.push('<option value="' + item.id + '">' + CMS.escapeHtml(item.name)
                            + '</option>');
                    }
                });
                document.getElementById('mergeTargetId').innerHTML = options.join('');
                CMS.openModal('mergeModal');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function confirmMerge() {
            var sourceId = document.getElementById('mergeSourceId').value;
            var targetId = document.getElementById('mergeTargetId').value;
            if (!targetId) {
                CMS.toast('请选择目标标签', true);
                return;
            }
            if (!window.confirm('确认把源标签合并到目标标签？源标签将被删除。')) {
                return;
            }
            CMS.request('/api/tags/' + sourceId + '/merge', {
                method: 'PUT',
                body: { targetId: Number(targetId) }
            }).then(function () {
                CMS.closeModal('mergeModal');
                CMS.toast('合并成功');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function deleteTag(id) {
            if (!window.confirm('确认删除该标签？仍被文章使用时会被拒绝。')) {
                return;
            }
            CMS.request('/api/tags/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('tagRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'edit') { openForm(id); }
            if (action === 'merge') { openMerge(id); }
            if (action === 'delete') { deleteTag(id); }
        });

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('keyword').value = '';
            document.getElementById('status').value = '';
            load(1);
        });
        document.getElementById('keyword').addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                load(1);
            }
        });
        document.getElementById('pageSize').addEventListener('change', function () {
            state.pageSize = Number(this.value);
            load(1);
        });
        document.getElementById('prevBtn').addEventListener('click', function () { load(state.pageNum - 1); });
        document.getElementById('nextBtn').addEventListener('click', function () { load(state.pageNum + 1); });
        document.getElementById('addBtn').addEventListener('click', function () { openForm(null); });
        document.getElementById('saveTagBtn').addEventListener('click', saveTag);
        document.getElementById('confirmMergeBtn').addEventListener('click', confirmMerge);
        document.getElementById('formName').addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                saveTag();
            }
        });
        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });

        CMS.userReady.then(function () {
            canAdd = CMS.hasPermission('tag:add');
            canEdit = CMS.hasPermission('tag:edit');
            canDelete = CMS.hasPermission('tag:delete');
            canMerge = CMS.hasPermission('tag:merge');
            if (!canAdd) {
                document.getElementById('addBtn').style.display = 'none';
            }
            load(1);
        });
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
