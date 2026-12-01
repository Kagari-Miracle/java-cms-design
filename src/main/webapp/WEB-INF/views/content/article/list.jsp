<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="文章管理"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>文章管理</h2>
        <span class="hint">支持标题 / 分类 / 状态组合筛选，批量发布与下架，删除为逻辑删除</span>
    </div>
    <div class="actions">
        <button class="btn" id="exportBtn" type="button">导出 Excel</button>
        <button class="btn" id="templateBtn" type="button">下载导入模板</button>
        <button class="btn" id="importBtn" type="button">导入 Excel</button>
        <a class="btn primary" id="addBtn" href="${pageContext.request.contextPath}/content/article/edit">+ 新增文章</a>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="keyword" placeholder="标题 / 摘要 / 作者" style="width:220px;">
        <select id="categoryId" style="width:200px;">
            <option value="">全部分类</option>
        </select>
        <select id="tagId" style="width:160px;">
            <option value="">全部标签</option>
        </select>
        <label class="inline-check">
            <input type="checkbox" id="includeChildren" checked> 包含子分类
        </label>
        <select id="status" style="width:130px;">
            <option value="">全部状态</option>
            <option value="0">草稿</option>
            <option value="1">待审核</option>
            <option value="2">已发布</option>
            <option value="3">已下架</option>
            <option value="4">已驳回</option>
        </select>
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
    </div>

    <div class="toolbar">
        <label class="page-size">
            排序
            <select id="sortBy">
                <option value="createTime">创建时间</option>
                <option value="updateTime">更新时间</option>
                <option value="publishTime">发布时间</option>
                <option value="viewCount">浏览量</option>
                <option value="commentCount">评论数</option>
            </select>
            <select id="sortOrder">
                <option value="desc">降序</option>
                <option value="asc">升序</option>
            </select>
        </label>
        <div class="spacer"></div>
        <span class="selection-info" id="selectionInfo">未选择文章</span>
        <button class="btn" id="batchPublishBtn" type="button" disabled>批量发布</button>
        <button class="btn" id="batchOfflineBtn" type="button" disabled>批量下架</button>
    </div>

    <table class="data-table">
        <thead>
        <tr>
            <th class="check-cell"><input type="checkbox" id="checkAll" title="全选当前页"></th>
            <th style="width:60px;">ID</th>
            <th>标题</th>
            <th style="width:150px;">分类</th>
            <th style="width:150px;">标签</th>
            <th style="width:110px;">作者</th>
            <th style="width:90px;">状态</th>
            <th style="width:80px;">浏览量</th>
            <th style="width:160px;">发布时间</th>
            <th style="width:160px;">更新时间</th>
            <th style="width:220px;">操作</th>
        </tr>
        </thead>
        <tbody id="articleRows">
        <tr><td colspan="11" class="empty">加载中…</td></tr>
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

<div class="modal-mask" id="importModal">
    <div class="modal" style="width:760px;">
        <div class="modal-header">
            <span>导入文章 Excel</span>
            <span class="close" data-close="importModal">×</span>
        </div>
        <div class="modal-body">
            <div class="alert">
                请使用“下载导入模板”生成的 .xlsx 文件，表头顺序为：
                <strong>标题、摘要、正文、分类ID、置顶(0/1)、标签(逗号分隔)</strong>。
                单次最多 200 行；任意一行校验失败时整批不入库，并返回行号与原因。
            </div>
            <div class="upload-row">
                <label class="upload-field">
                    选择文件（仅 .xlsx，最大 5MB）
                    <input type="file" id="importFile" accept=".xlsx">
                </label>
                <button class="btn primary" id="doImportBtn" type="button">开始导入</button>
            </div>
            <div id="importResult" class="import-result" style="display:none;"></div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="importModal">关闭</button>
        </div>
    </div>
</div>

<div class="modal-mask" id="previewModal">
    <div class="modal" style="width:780px;">
        <div class="modal-header">
            <span>文章预览</span>
            <span class="close" data-close="previewModal">×</span>
        </div>
        <div class="modal-body">
            <h3 id="previewTitle" class="preview-title"></h3>
            <div class="preview-meta" id="previewMeta"></div>
            <div class="article-preview" id="previewContent"></div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="previewModal">关闭</button>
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
            categories: [],
            tags: []
        };

        var canEdit = false;
        var canPublish = false;
        var canOffline = false;
        var canDelete = false;
        var canExport = false;
        var canImport = false;

        function loadCategories() {
            return CMS.request('/api/categories').then(function (tree) {
                state.categories = tree || [];
                var select = document.getElementById('categoryId');
                select.innerHTML = '<option value="">全部分类</option>'
                    + CMS.categoryOptions(state.categories, '', null, '');
                return state.categories;
            });
        }

        function loadTags() {
            return CMS.request('/api/tags/options').then(function (tags) {
                state.tags = tags || [];
                document.getElementById('tagId').innerHTML = '<option value="">全部标签</option>'
                    + state.tags.map(function (tag) {
                        return '<option value="' + tag.id + '">' + CMS.escapeHtml(tag.name)
                            + '</option>';
                    }).join('');
                return state.tags;
            });
        }

        function renderTags(tagNames) {
            if (!tagNames) {
                return '<span class="text-muted">-</span>';
            }
            return '<div class="tag-chips">' + String(tagNames).split(',').map(function (name) {
                return '<span class="tag-chip">' + CMS.escapeHtml(name) + '</span>';
            }).join('') + '</div>';
        }

        function statusActions(article) {
            var html = '';
            var status = article.status;
            if (canEdit && (status === 0 || status === 3 || status === 4)) {
                html += '<button class="btn small" data-action="submit" data-id="' + article.id + '">提交审核</button>';
            }
            if (status === 1 && canPublish) {
                html += '<button class="btn small" data-action="publish" data-id="' + article.id + '">发布</button>';
            }
            if (status === 2 && canOffline) {
                html += '<button class="btn small" data-action="offline" data-id="' + article.id + '">下架</button>';
            }
            if (canDelete && (status === 0 || status === 3 || status === 4)) {
                html += '<button class="btn small danger" data-action="delete" data-id="' + article.id + '">删除</button>';
            }
            return html;
        }

        function renderRows(records) {
            var tbody = document.getElementById('articleRows');
            if (!records || records.length === 0) {
                tbody.innerHTML = '<tr><td colspan="11" class="empty">暂无文章，点击右上角“新增文章”开始创作</td></tr>';
                return;
            }
            tbody.innerHTML = records.map(function (article) {
                var topTag = article.isTop === 1 ? '<span class="tag orange">置顶</span>' : '';
                var summary = article.summary
                    ? '<div class="title-sub">' + CMS.escapeHtml(article.summary) + '</div>' : '';
                var actions = [];
                actions.push('<button class="btn small" data-action="preview" data-id="'
                    + article.id + '">预览</button>');
                if (canEdit) {
                    actions.push('<a class="btn small" href="' + CMS.ctx + '/content/article/edit?id='
                        + article.id + '">编辑</a>');
                }
                actions.push(statusActions(article));
                return '<tr>'
                    + '<td class="check-cell"><input type="checkbox" class="row-check" value="'
                    + article.id + '"></td>'
                    + '<td>' + article.id + '</td>'
                    + '<td class="title-cell"><div class="title-main">' + topTag
                    + CMS.escapeHtml(article.title) + '</div>' + summary + '</td>'
                    + '<td>' + CMS.escapeHtml(article.categoryName || '-') + '</td>'
                    + '<td>' + renderTags(article.tagNames) + '</td>'
                    + '<td>' + CMS.escapeHtml(article.authorName || '-') + '</td>'
                    + '<td>' + CMS.articleStatusTag(article.status) + '</td>'
                    + '<td>' + (article.viewCount == null ? 0 : article.viewCount) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(article.publishTime) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(article.updateTime) + '</td>'
                    + '<td><div class="row-actions">' + actions.join('') + '</div></td>'
                    + '</tr>';
            }).join('');
        }

        /** 列表与导出共用的筛选参数，导出时复用当前筛选条件。 */
        function filterParams() {
            var params = [];
            var keyword = document.getElementById('keyword').value.trim();
            var categoryId = document.getElementById('categoryId').value;
            var tagId = document.getElementById('tagId').value;
            var includeChildren = document.getElementById('includeChildren').checked;
            var status = document.getElementById('status').value;
            var sortBy = document.getElementById('sortBy').value;
            var sortOrder = document.getElementById('sortOrder').value;
            if (keyword) {
                params.push('keyword=' + encodeURIComponent(keyword));
            }
            if (categoryId) {
                params.push('categoryId=' + categoryId);
                params.push('includeChildren=' + (includeChildren ? 'true' : 'false'));
            }
            if (tagId) {
                params.push('tagId=' + tagId);
            }
            if (status !== '') {
                params.push('status=' + status);
            }
            params.push('sortBy=' + sortBy);
            params.push('sortOrder=' + sortOrder);
            return params;
        }

        function buildQuery() {
            var params = ['pageNum=' + state.pageNum, 'pageSize=' + state.pageSize].concat(filterParams());
            return '/api/articles?' + params.join('&');
        }

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            document.getElementById('articleRows').innerHTML =
                '<tr><td colspan="11" class="empty">加载中…</td></tr>';
            CMS.request(buildQuery()).then(function (page) {
                state.total = page.total;
                state.records = page.records || [];
                renderRows(state.records);
                resetSelection();
                var pages = Math.max(1, Math.ceil(page.total / state.pageSize));
                document.getElementById('pageInfo').textContent =
                    '共 ' + page.total + ' 条，第 ' + state.pageNum + ' / ' + pages + ' 页';
                document.getElementById('prevBtn').disabled = state.pageNum <= 1;
                document.getElementById('nextBtn').disabled = state.pageNum >= pages;
            }).catch(function (e) {
                document.getElementById('articleRows').innerHTML =
                    '<tr><td colspan="11" class="empty">加载失败：' + CMS.escapeHtml(e.message) + '</td></tr>';
                CMS.toast(e.message, true);
            });
        }

        function previewOne(id) {
            CMS.request('/api/articles/' + id).then(function (article) {
                document.getElementById('previewTitle').textContent = article.title;
                document.getElementById('previewMeta').innerHTML =
                    CMS.articleStatusTag(article.status) + '&nbsp; 分类：'
                    + CMS.escapeHtml(article.categoryName || '-') + '&nbsp; 作者：'
                    + CMS.escapeHtml(article.authorName || '-') + '&nbsp; 发布时间：'
                    + CMS.formatTime(article.publishTime) + '&nbsp; 浏览：'
                    + (article.viewCount == null ? 0 : article.viewCount);
                document.getElementById('previewContent').innerHTML =
                    article.content || '<p class="text-muted">暂无正文</p>';
                CMS.openModal('previewModal');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function selectedIds() {            return Array.prototype.slice.call(document.querySelectorAll('.row-check:checked'))
                .map(function (item) { return Number(item.value); });
        }

        function resetSelection() {
            var all = document.getElementById('checkAll');
            if (all) {
                all.checked = false;
            }
            updateSelectionInfo();
        }

        function updateSelectionInfo() {
            var ids = selectedIds();
            document.getElementById('selectionInfo').innerHTML = ids.length === 0
                ? '未选择文章'
                : '已选 <strong>' + ids.length + '</strong> 篇';
            var publishBtn = document.getElementById('batchPublishBtn');
            var offlineBtn = document.getElementById('batchOfflineBtn');
            publishBtn.disabled = ids.length === 0 || !canPublish;
            offlineBtn.disabled = ids.length === 0 || !canOffline;
        }

        function findByStatus(ids, status) {
            var map = {};
            state.records.forEach(function (article) { map[article.id] = article; });
            return ids.filter(function (id) {
                return map[id] && map[id].status === status;
            });
        }

        function batchPublish() {
            var ids = selectedIds();
            if (ids.length === 0) {
                return;
            }
            if (findByStatus(ids, 1).length !== ids.length) {
                CMS.toast('批量发布只能选择“待审核”文章', true);
                return;
            }
            if (!window.confirm('确认发布选中的 ' + ids.length + ' 篇文章？')) {
                return;
            }
            CMS.request('/api/articles/batch/publish', { method: 'PUT', body: { ids: ids } })
                .then(function () {
                    CMS.toast('已发布 ' + ids.length + ' 篇');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function batchOffline() {
            var ids = selectedIds();
            if (ids.length === 0) {
                return;
            }
            if (findByStatus(ids, 2).length !== ids.length) {
                CMS.toast('批量下架只能选择“已发布”文章', true);
                return;
            }
            if (!window.confirm('确认下架选中的 ' + ids.length + ' 篇文章？')) {
                return;
            }
            CMS.request('/api/articles/batch/offline', { method: 'PUT', body: { ids: ids } })
                .then(function () {
                    CMS.toast('已下架 ' + ids.length + ' 篇');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function submitOne(id) {
            if (!window.confirm('确认提交该文章进入审核？')) {
                return;
            }
            CMS.request('/api/articles/' + id + '/submit', { method: 'PUT' })
                .then(function () {
                    CMS.toast('已提交审核');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function publishOne(id) {
            if (!window.confirm('确认发布该文章？')) {
                return;
            }
            CMS.request('/api/articles/batch/publish', { method: 'PUT', body: { ids: [id] } })
                .then(function () {
                    CMS.toast('发布成功');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function offlineOne(id) {
            if (!window.confirm('确认下架该文章？')) {
                return;
            }
            CMS.request('/api/articles/batch/offline', { method: 'PUT', body: { ids: [id] } })
                .then(function () {
                    CMS.toast('已下架');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function deleteOne(id) {
            if (!window.confirm('确认删除该文章？删除后进入逻辑删除状态。')) {
                return;
            }
            CMS.request('/api/articles/' + id, { method: 'DELETE' })
                .then(function () {
                    CMS.toast('已删除');
                    load(state.pageNum);
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        function exportExcel() {
            var params = filterParams();
            window.location.href = CMS.ctx + '/api/excel/articles/export?'
                + (params.length ? params.join('&') : '');
        }

        function downloadTemplate() {
            window.location.href = CMS.ctx + '/api/excel/articles/template';
        }

        function renderImportResult(result) {
            var box = document.getElementById('importResult');
            box.style.display = '';
            if (result.failCount === 0) {
                box.innerHTML = '<div class="alert">' + CMS.escapeHtml(result.message || '导入成功') + '</div>';
                document.getElementById('importFile').value = '';
                return;
            }
            var rows = (result.errors || []).map(function (item) {
                return '<tr><td>' + item.rowNo + '</td><td>' + CMS.escapeHtml(item.column)
                    + '</td><td>' + CMS.escapeHtml(item.message) + '</td></tr>';
            }).join('');
            box.innerHTML = '<div class="alert red">' + CMS.escapeHtml(result.message)
                + '（共校验 ' + result.total + ' 行）</div>'
                + '<table class="data-table compact import-errors"><thead><tr>'
                + '<th style="width:70px;">行号</th><th style="width:140px;">列</th><th>错误原因</th>'
                + '</tr></thead><tbody>' + rows + '</tbody></table>';
        }

        function doImport() {
            var input = document.getElementById('importFile');
            if (!input.files || input.files.length === 0) {
                CMS.toast('请选择要导入的 .xlsx 文件', true);
                return;
            }
            var formData = new FormData();
            formData.append('file', input.files[0]);
            var button = document.getElementById('doImportBtn');
            button.disabled = true;
            button.textContent = '导入中…';
            CMS.request('/api/excel/articles/import', { method: 'POST', body: formData })
                .then(function (result) {
                    renderImportResult(result);
                    if (result.successCount > 0) {
                        CMS.toast('成功导入 ' + result.successCount + ' 篇文章');
                        load(1);
                    } else {
                        CMS.toast('存在校验错误，整批未入库', true);
                    }
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                }).then(function () {
                    button.disabled = false;
                    button.textContent = '开始导入';
                });
        }

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('keyword').value = '';
            document.getElementById('categoryId').value = '';
            document.getElementById('tagId').value = '';
            document.getElementById('status').value = '';
            document.getElementById('includeChildren').checked = true;
            document.getElementById('sortBy').value = 'createTime';
            document.getElementById('sortOrder').value = 'desc';
            load(1);
        });
        document.getElementById('keyword').addEventListener('keydown', function (e) {
            if (e.key === 'Enter') {
                load(1);
            }
        });
        document.getElementById('prevBtn').addEventListener('click', function () { load(state.pageNum - 1); });
        document.getElementById('nextBtn').addEventListener('click', function () { load(state.pageNum + 1); });
        document.getElementById('pageSize').addEventListener('change', function () {
            state.pageSize = Number(this.value);
            load(1);
        });
        document.getElementById('batchPublishBtn').addEventListener('click', batchPublish);
        document.getElementById('batchOfflineBtn').addEventListener('click', batchOffline);
        document.getElementById('exportBtn').addEventListener('click', exportExcel);
        document.getElementById('templateBtn').addEventListener('click', downloadTemplate);
        document.getElementById('importBtn').addEventListener('click', function () {
            document.getElementById('importResult').style.display = 'none';
            CMS.openModal('importModal');
        });
        document.getElementById('doImportBtn').addEventListener('click', doImport);

        document.getElementById('checkAll').addEventListener('change', function () {
            var checked = this.checked;
            Array.prototype.forEach.call(document.querySelectorAll('.row-check'), function (item) {
                item.checked = checked;
            });
            updateSelectionInfo();
        });

        document.getElementById('articleRows').addEventListener('change', function (event) {
            if (event.target.classList.contains('row-check')) {
                updateSelectionInfo();
            }
        });

        document.getElementById('articleRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'preview') { previewOne(id); }
            if (action === 'submit') { submitOne(id); }
            if (action === 'publish') { publishOne(id); }
            if (action === 'offline') { offlineOne(id); }
            if (action === 'delete') { deleteOne(id); }
        });

        /** 支持从分类管理页携带 categoryId / status 等参数直接跳转筛选。 */
        function applyUrlFilters() {
            var params = new URLSearchParams(window.location.search);
            var keyword = params.get('keyword');
            var categoryId = params.get('categoryId');
            var tagId = params.get('tagId');
            var status = params.get('status');
            var includeChildren = params.get('includeChildren');
            if (keyword) {
                document.getElementById('keyword').value = keyword;
            }
            if (categoryId) {
                document.getElementById('categoryId').value = categoryId;
            }
            if (tagId) {
                document.getElementById('tagId').value = tagId;
            }
            if (status !== null && status !== '') {
                document.getElementById('status').value = status;
            }
            if (includeChildren === 'false') {
                document.getElementById('includeChildren').checked = false;
            }
        }

        function start() {
            canEdit = CMS.hasPermission('article:edit');
            canPublish = CMS.hasPermission('article:publish');
            canOffline = CMS.hasPermission('article:offline');
            canDelete = CMS.hasPermission('article:delete');
            canExport = CMS.hasPermission('article:export');
            canImport = CMS.hasPermission('article:import');
            if (!canEdit) {
                document.getElementById('addBtn').style.display = 'none';
            }
            if (!canExport) {
                document.getElementById('exportBtn').style.display = 'none';
            }
            if (!canImport) {
                document.getElementById('importBtn').style.display = 'none';
                document.getElementById('templateBtn').style.display = 'none';
            }
            document.getElementById('batchPublishBtn').disabled = !canPublish;
            document.getElementById('batchOfflineBtn').disabled = !canOffline;
            // 标签筛选依赖 tag:query，无权限时忽略，不阻塞文章列表
            loadTags().catch(function () {
                return null;
            }).then(function () {
                return loadCategories();
            }).then(function () {
                applyUrlFilters();
                load(1);
            }).catch(function (e) {
                CMS.toast(e.message, true);
                load(1);
            });
        }

        CMS.userReady.then(start);

        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
