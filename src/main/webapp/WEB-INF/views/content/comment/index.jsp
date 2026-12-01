<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="评论管理"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>评论管理</h2>
        <span class="hint">新评论默认待审核；只有审核通过的评论计入文章评论数，存在回复的评论需先删除回复</span>
    </div>
    <div class="actions">
        <button class="btn primary" id="addCommentBtn" type="button">+ 发表评论</button>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="number" id="articleId" min="1" placeholder="文章 ID" style="width:130px;">
        <select id="status" style="width:130px;">
            <option value="">全部状态</option>
            <option value="0">待审核</option>
            <option value="1">已通过</option>
            <option value="2">已拒绝</option>
        </select>
        <input type="text" id="keyword" placeholder="评论内容 / 评论人 / 文章标题" style="width:260px;">
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
    </div>

    <table class="data-table">
        <thead>
        <tr>
            <th style="width:60px;">ID</th>
            <th style="width:180px;">文章</th>
            <th style="width:100px;">评论人</th>
            <th>内容</th>
            <th style="width:90px;">状态</th>
            <th style="width:160px;">审核信息</th>
            <th style="width:160px;">评论时间</th>
            <th style="width:190px;">操作</th>
        </tr>
        </thead>
        <tbody id="commentRows">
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

<div class="modal-mask" id="commentModal">
    <div class="modal">
        <div class="modal-header">
            <span>发表评论 / 回复</span>
            <span class="close" data-close="commentModal">×</span>
        </div>
        <div class="modal-body">
            <div class="form-row">
                <label><span class="required">*</span>文章 ID</label>
                <div class="field">
                    <input type="number" id="formArticleId" min="1" placeholder="仅已发布文章可评论">
                    <div class="error" id="errArticleId"></div>
                </div>
            </div>
            <div class="form-row">
                <label>父评论 ID</label>
                <div class="field">
                    <input type="number" id="formParentId" min="1" placeholder="留空表示发表顶层评论">
                    <div class="field-hint">填写后表示回复该评论，父评论必须属于同一篇文章。</div>
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>内容</label>
                <div class="field">
                    <textarea id="formContent" rows="4" maxlength="1000"
                              placeholder="评论内容，最多 1000 个字符，提交后进入待审核"></textarea>
                    <div class="error" id="errContent"></div>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="commentModal">取消</button>
            <button class="btn primary" id="submitCommentBtn" type="button">提交</button>
        </div>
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

        var canAdd = false;
        var canAudit = false;
        var canDelete = false;

        function truncate(text, limit) {
            var value = text || '';
            return value.length > limit ? value.substring(0, limit) + '…' : value;
        }

        function buildQuery() {
            var params = ['pageNum=' + state.pageNum, 'pageSize=' + state.pageSize];
            var articleId = document.getElementById('articleId').value.trim();
            var status = document.getElementById('status').value;
            var keyword = document.getElementById('keyword').value.trim();
            if (articleId) {
                params.push('articleId=' + articleId);
            }
            if (status !== '') {
                params.push('status=' + status);
            }
            if (keyword) {
                params.push('keyword=' + encodeURIComponent(keyword));
            }
            return '/api/comments?' + params.join('&');
        }

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            document.getElementById('commentRows').innerHTML =
                '<tr><td colspan="8" class="empty">加载中…</td></tr>';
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
                document.getElementById('commentRows').innerHTML =
                    '<tr><td colspan="8" class="empty">加载失败：' + CMS.escapeHtml(e.message) + '</td></tr>';
                CMS.toast(e.message, true);
            });
        }

        function renderRows(records) {
            if (!records || records.length === 0) {
                document.getElementById('commentRows').innerHTML =
                    '<tr><td colspan="8" class="empty">暂无评论</td></tr>';
                return;
            }
            document.getElementById('commentRows').innerHTML = records.map(function (comment) {
                var parent = comment.parentContent
                    ? '<div class="comment-parent">回复：' + CMS.escapeHtml(truncate(comment.parentContent, 40))
                        + '</div>' : '';
                var content = '<div class="comment-content" title="'
                    + CMS.escapeHtml(comment.content || '') + '">'
                    + CMS.escapeHtml(truncate(comment.content, 80)) + '</div>' + parent;
                var auditInfo;
                if (comment.status === 0) {
                    auditInfo = '<span class="text-muted">待审核</span>';
                } else {
                    auditInfo = CMS.escapeHtml(comment.auditUserName || '-')
                        + (comment.auditRemark
                            ? '<div class="comment-meta">' + CMS.escapeHtml(comment.auditRemark) + '</div>'
                            : '');
                }
                var actions = [];
                if (canAudit && comment.status === 0) {
                    actions.push('<button class="btn small" data-action="approve" data-id="'
                        + comment.id + '">通过</button>');
                    actions.push('<button class="btn small danger" data-action="reject" data-id="'
                        + comment.id + '">拒绝</button>');
                }
                if (canDelete) {
                    actions.push('<button class="btn small danger" data-action="delete" data-id="'
                        + comment.id + '">删除</button>');
                }
                return '<tr>'
                    + '<td>' + comment.id + '</td>'
                    + '<td title="' + CMS.escapeHtml(comment.articleTitle || '') + '">'
                    + CMS.escapeHtml(truncate(comment.articleTitle || '-', 16)) + '</td>'
                    + '<td>' + CMS.escapeHtml(comment.userName || '-') + '</td>'
                    + '<td>' + content + '</td>'
                    + '<td>' + CMS.commentStatusTag(comment.status) + '</td>'
                    + '<td>' + auditInfo + '</td>'
                    + '<td class="nowrap">' + CMS.formatTime(comment.createTime) + '</td>'
                    + '<td><div class="row-actions">' + actions.join('') + '</div></td>'
                    + '</tr>';
            }).join('');
        }

        function audit(id, approved) {
            var remark = '';
            if (approved) {
                if (!window.confirm('确认通过该评论？通过后将计入文章评论数。')) {
                    return;
                }
                remark = '审核通过';
            } else {
                var input = window.prompt('请输入拒绝原因（必填）', '');
                if (input === null) {
                    return;
                }
                remark = input.trim();
                if (!remark) {
                    CMS.toast('拒绝评论时必须填写原因', true);
                    return;
                }
            }
            CMS.request('/api/comments/' + id + '/audit', {
                method: 'PUT',
                body: { approved: approved, remark: remark }
            }).then(function () {
                CMS.toast(approved ? '已通过' : '已拒绝');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function deleteComment(id) {
            if (!window.confirm('确认删除该评论？存在回复时会被拒绝。')) {
                return;
            }
            CMS.request('/api/comments/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load(state.pageNum);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openCommentModal() {
            document.getElementById('formArticleId').value =
                document.getElementById('articleId').value.trim();
            document.getElementById('formParentId').value = '';
            document.getElementById('formContent').value = '';
            document.getElementById('errArticleId').textContent = '';
            document.getElementById('errContent').textContent = '';
            CMS.openModal('commentModal');
        }

        function submitComment() {
            var articleId = document.getElementById('formArticleId').value.trim();
            var parentId = document.getElementById('formParentId').value.trim();
            var content = document.getElementById('formContent').value.trim();
            document.getElementById('errArticleId').textContent = '';
            document.getElementById('errContent').textContent = '';
            if (!articleId) {
                document.getElementById('errArticleId').textContent = '请填写文章 ID';
                return;
            }
            if (!content) {
                document.getElementById('errContent').textContent = '评论内容不能为空';
                return;
            }
            var body = {
                articleId: Number(articleId),
                parentId: parentId ? Number(parentId) : null,
                content: content
            };
            CMS.request('/api/comments', { method: 'POST', body: body }).then(function () {
                CMS.closeModal('commentModal');
                CMS.toast('发表成功，等待审核');
                load(1);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('commentRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) {
                return;
            }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'approve') { audit(id, true); }
            if (action === 'reject') { audit(id, false); }
            if (action === 'delete') { deleteComment(id); }
        });

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('articleId').value = '';
            document.getElementById('status').value = '';
            document.getElementById('keyword').value = '';
            load(1);
        });
        document.getElementById('keyword').addEventListener('keydown', function (event) {
            if (event.key === 'Enter') {
                load(1);
            }
        });
        document.getElementById('articleId').addEventListener('keydown', function (event) {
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
        document.getElementById('addCommentBtn').addEventListener('click', openCommentModal);
        document.getElementById('submitCommentBtn').addEventListener('click', submitComment);
        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });

        CMS.userReady.then(function () {
            canAdd = CMS.hasPermission('comment:add');
            canAudit = CMS.hasPermission('comment:audit');
            canDelete = CMS.hasPermission('comment:delete');
            if (!canAdd) {
                document.getElementById('addCommentBtn').style.display = 'none';
            }
            load(1);
        });
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
