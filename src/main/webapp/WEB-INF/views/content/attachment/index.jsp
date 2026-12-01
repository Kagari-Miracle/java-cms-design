<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="附件管理"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>附件管理</h2>
        <span class="hint">附件以 UUID 落盘、按日期分目录；仅允许白名单类型，单个文件不超过 10MB</span>
    </div>
</div>

<div class="card" id="uploadCard">
    <div class="upload-row">
        <div class="upload-field">
            <span>所属文章 ID</span>
            <input type="number" id="uploadArticleId" min="1" placeholder="文章 ID" style="width:140px;">
        </div>
        <div class="upload-field">
            <span>选择文件</span>
            <input type="file" id="uploadFile"
                   accept=".jpg,.jpeg,.png,.gif,.webp,.pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.zip,.txt">
        </div>
        <button class="btn primary" id="uploadBtn" type="button">上传附件</button>
    </div>
    <div class="upload-hint">
        支持类型：jpg / jpeg / png / gif / webp / pdf / doc / docx / xls / xlsx / ppt / pptx / zip / txt
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="number" id="articleId" min="1" placeholder="文章 ID" style="width:130px;">
        <input type="text" id="keyword" placeholder="原始文件名 / 文章标题" style="width:260px;">
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
    </div>

    <table class="data-table">
        <thead>
        <tr>
            <th style="width:60px;">ID</th>
            <th>原始文件名</th>
            <th style="width:180px;">所属文章</th>
            <th style="width:90px;">大小</th>
            <th style="width:140px;">类型</th>
            <th style="width:100px;">上传人</th>
            <th style="width:80px;">下载数</th>
            <th style="width:160px;">上传时间</th>
            <th style="width:160px;">操作</th>
        </tr>
        </thead>
        <tbody id="attachmentRows">
        <tr><td colspan="9" class="empty">加载中…</td></tr>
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

<script>
    (function () {
        var state = {
            pageNum: 1,
            pageSize: 10,
            total: 0,
            records: []
        };

        var canUpload = false;
        var canDownload = false;
        var canDelete = false;

        function buildQuery() {
            var params = ['pageNum=' + state.pageNum, 'pageSize=' + state.pageSize];
            var articleId = document.getElementById('articleId').value.trim();
            var keyword = document.getElementById('keyword').value.trim();
            if (articleId) {
                params.push('articleId=' + articleId);
            }
            if (keyword) {
                params.push('keyword=' + encodeURIComponent(keyword));
            }
            return '/api/attachments?' + params.join('&');
        }

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            document.getElementById('attachmentRows').innerHTML =
                '<tr><td colspan="9" class="empty">加载中…</td></tr>';
            CMS.request(buildQuery()).then(function (page) {
                state.total = page.total;
                state.records = page.records || [];
                renderRows(state.records);
                var pages = Math.max(1, Math.ceil(page.total / state.pageSize));
                document.getElementById('pageInfo').textContent =
                    '共 ' + page.total + ' 条，第 ' + state.pageNum + ' / ' + pages + ' 页';
                document.getElementById('prevBtn').disabled = state.pageNum <= 1;
                document.getElementById('nextBtn').disabled = state.pageNum >= pages;
            }).catch(function (e) {
                document.getElementById('attachmentRows').innerHTML =
                    '<tr><td colspan="9" class="empty">加载失败：' + CMS.escapeHtml(e.message) + '</td></tr>';
                CMS.toast(e.message, true);
            });
        }

        function renderRows(records) {
            if (!records || records.length === 0) {
                document.getElementById('attachmentRows').innerHTML =
                    '<tr><td colspan="9" class="empty">暂无附件，可在上方选择文章并上传</td></tr>';
                return;
            }
            document.getElementById('attachmentRows').innerHTML = records.map(function (file) {
                var name = '<div class="file-name">' + CMS.escapeHtml(file.originalName) + '</div>'
                    + '<div class="file-path">' + CMS.escapeHtml(file.filePath || '') + '</div>';
                var actions = [];
                if (canDownload) {
                    actions.push('<button class="btn small" data-action="download" data-id="'
                        + file.id + '">下载</button>');
                }
                if (canDelete) {
                    actions.push('<button class="btn small danger" data-action="delete" data-id="'
                        + file.id + '">删除</button>');
                }
                return '<tr>'
                    + '<td>' + file.id + '</td>'
                    + '<td>' + name + '</td>'
                    + '<td title="' + CMS.escapeHtml(file.articleTitle || '') + '">'
                    + CMS.escapeHtml(file.articleTitle || '-') + '</td>'
                    + '<td class="nowrap">' + CMS.formatFileSize(file.fileSize) + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(file.contentType || '-') + '</td>'
                    + '<td>' + CMS.escapeHtml(file.uploaderName || '-') + '</td>'
                    + '<td>' + (file.downloadCount == null ? 0 : file.downloadCount) + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(file.createTime) + '</td>'
                    + '<td><div class="row-actions">' + actions.join('') + '</div></td>'
                    + '</tr>';
            }).join('');
        }

        function upload() {
            var articleId = document.getElementById('uploadArticleId').value.trim();
            var fileInput = document.getElementById('uploadFile');
            if (!articleId) {
                CMS.toast('请填写附件所属文章 ID', true);
                return;
            }
            if (!fileInput.files || fileInput.files.length === 0) {
                CMS.toast('请选择要上传的文件', true);
                return;
            }
            var file = fileInput.files[0];
            if (file.size > 10 * 1024 * 1024) {
                CMS.toast('单个附件不能超过 10MB', true);
                return;
            }
            var formData = new FormData();
            formData.append('articleId', articleId);
            formData.append('file', file);
            var button = document.getElementById('uploadBtn');
            button.disabled = true;
            button.textContent = '上传中…';
            CMS.request('/api/attachments', { method: 'POST', body: formData }).then(function () {
                CMS.toast('上传成功');
                fileInput.value = '';
                load(1);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            }).then(function () {
                button.disabled = false;
                button.textContent = '上传附件';
            });
        }

        function download(id) {
            window.open(CMS.ctx + '/api/attachments/' + id + '/download', '_blank');
        }

        function deleteAttachment(id) {
            if (!window.confirm('确认删除该附件？磁盘文件也会一并删除。')) {
                return;
            }
            CMS.request('/api/attachments/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('attachmentRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'download') { download(id); }
            if (action === 'delete') { deleteAttachment(id); }
        });

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('articleId').value = '';
            document.getElementById('keyword').value = '';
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
        document.getElementById('uploadBtn').addEventListener('click', upload);

        CMS.userReady.then(function () {
            canUpload = CMS.hasPermission('attachment:upload');
            canDownload = CMS.hasPermission('attachment:download');
            canDelete = CMS.hasPermission('attachment:delete');
            if (!canUpload) {
                document.getElementById('uploadCard').style.display = 'none';
            }
            load(1);
        });
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
