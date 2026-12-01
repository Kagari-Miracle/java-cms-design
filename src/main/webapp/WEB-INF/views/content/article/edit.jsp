<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="文章编辑"/>
<%@ include file="../../common/head.jsp" %>
<%@ include file="../../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2 id="pageHeading">新建文章</h2>
        <span class="hint" id="pageHint">保存为草稿后可继续修改，提交审核后进入待审核状态</span>
    </div>
    <div class="actions">
        <span id="statusBox"></span>
        <a class="btn" href="${pageContext.request.contextPath}/content/article">返回列表</a>
    </div>
</div>

<div id="noticeBox"></div>

<div class="card editor-card">
    <input type="hidden" id="articleId">
    <input type="hidden" id="articleVersion">

    <div class="form-row">
        <label><span class="required">*</span>标题</label>
        <div class="field">
            <input type="text" id="title" maxlength="200" placeholder="请输入文章标题，最多 200 个字符">
            <div class="error" id="errTitle"></div>
            <div class="char-count" id="titleCount">0 / 200</div>
        </div>
    </div>

    <div class="form-row">
        <label><span class="required">*</span>分类</label>
        <div class="field">
            <select id="categoryId" style="width:320px;">
                <option value="">请选择分类</option>
            </select>
            <div class="error" id="errCategory"></div>
            <div class="field-hint" id="categoryPath"></div>
        </div>
    </div>

    <div class="form-row">
        <label>标签</label>
        <div class="field">
            <div class="tag-option-list" id="tagOptions">
                <span class="text-muted">加载中…</span>
            </div>
            <div class="error" id="errTags"></div>
            <div class="field-hint">最多选择 10 个标签；没有合适标签时可先到标签管理新增。</div>
        </div>
    </div>

    <div class="form-row">
        <label>摘要</label>
        <div class="field">
            <textarea id="summary" rows="3" maxlength="500"
                      placeholder="文章摘要，用于列表展示，最多 500 个字符"></textarea>
            <div class="error" id="errSummary"></div>
            <div class="char-count" id="summaryCount">0 / 500</div>
        </div>
    </div>

    <div class="form-row">
        <label>封面图</label>
        <div class="field">
            <input type="text" id="cover" maxlength="300" placeholder="封面图地址，例如 /static/images/cover.jpg">
            <div class="error" id="errCover"></div>
            <div class="field-hint">仅保存图片地址，留空则不展示封面。</div>
            <div class="cover-preview" id="coverPreview">暂无封面预览</div>
        </div>
    </div>

    <div class="form-row">
        <label>置顶</label>
        <div class="field">
            <label class="checkbox-line">
                <input type="checkbox" id="isTop"> 在文章列表中置顶展示
            </label>
        </div>
    </div>

    <div class="form-row">
        <label><span class="required">*</span>正文</label>
        <div class="field">
            <div class="editor-toolbar" id="editorToolbar">
                <button class="btn small" type="button" data-tag="h2">标题</button>
                <button class="btn small" type="button" data-tag="strong">加粗</button>
                <button class="btn small" type="button" data-tag="em">斜体</button>
                <button class="btn small" type="button" data-tag="blockquote">引用</button>
                <button class="btn small" type="button" data-tag="link">链接</button>
                <button class="btn small" type="button" data-tag="hr">分隔线</button>
                <span class="spacer"></span>
                <button class="btn small" id="previewToggleBtn" type="button">预览</button>
            </div>
            <textarea id="content" class="editor-content"
                      placeholder="请输入正文内容，支持 HTML 片段，可使用上方工具栏快速插入标签"></textarea>
            <div class="article-preview" id="contentPreview" style="display:none;"></div>
            <div class="error" id="errContent"></div>
            <div class="char-count" id="contentCount">0 字</div>
        </div>
    </div>

    <div class="form-footer">
        <a class="btn" href="${pageContext.request.contextPath}/content/article">取消</a>
        <button class="btn" id="saveBtn" type="button">保存草稿</button>
        <button class="btn primary" id="submitBtn" type="button">提交审核</button>
    </div>
</div>

<script>
    (function () {
        var state = {
            id: null,
            version: null,
            status: 0,
            categories: [],
            tags: [],
            dirty: false,
            readOnly: false
        };

        var isSuperAdmin = false;

        function text(id) {
            return document.getElementById(id).value;
        }

        function setText(id, value) {
            document.getElementById(id).value = value == null ? '' : value;
        }

        function countText() {
            document.getElementById('titleCount').textContent =
                document.getElementById('title').value.length + ' / 200';
            document.getElementById('summaryCount').textContent =
                document.getElementById('summary').value.length + ' / 500';
            document.getElementById('contentCount').textContent =
                document.getElementById('content').value.length + ' 字';
        }

        function updateCoverPreview() {
            var box = document.getElementById('coverPreview');
            var url = text('cover').trim();
            if (!url) {
                box.innerHTML = '暂无封面预览';
                return;
            }
            box.innerHTML = '<img src="' + CMS.escapeHtml(url) + '" alt="封面预览">';
            var img = box.querySelector('img');
            img.addEventListener('error', function () {
                box.innerHTML = '封面地址无法加载';
            });
        }

        function loadCategories() {
            return CMS.request('/api/categories').then(function (tree) {
                state.categories = tree || [];
                document.getElementById('categoryId').innerHTML =
                    '<option value="">请选择分类</option>'
                    + CMS.categoryOptions(state.categories, '', null, '');
            });
        }

        function loadTags() {
            return CMS.request('/api/tags/options').then(function (tags) {
                state.tags = tags || [];
                renderTagOptions([]);
            });
        }

        /** 渲染标签多选框，selectedIds 为已绑定标签，供编辑回填。 */
        function renderTagOptions(selectedIds) {
            var box = document.getElementById('tagOptions');
            if (!state.tags.length) {
                box.innerHTML = '<span class="text-muted">暂无可用标签，可先到标签管理新增</span>';
                return;
            }
            var selected = {};
            (selectedIds || []).forEach(function (id) {
                selected[String(id)] = true;
            });
            box.innerHTML = state.tags.map(function (tag) {
                var checked = selected[String(tag.id)] ? ' checked' : '';
                return '<label class="tag-option"><input type="checkbox" class="tag-check" value="'
                    + tag.id + '"' + checked + '>' + CMS.escapeHtml(tag.name) + '</label>';
            }).join('');
            if (state.readOnly) {
                box.querySelectorAll('.tag-check').forEach(function (input) {
                    input.disabled = true;
                });
            }
        }

        function selectedTagIds() {
            return Array.prototype.slice.call(document.querySelectorAll('.tag-check:checked'))
                .map(function (input) {
                    return Number(input.value);
                });
        }

        function markReadOnly(reason) {
            state.readOnly = true;
            var box = document.getElementById('noticeBox');
            box.innerHTML = '<div class="alert warn">' + CMS.escapeHtml(reason) + '</div>';
            ['title', 'categoryId', 'summary', 'cover', 'isTop', 'content'].forEach(function (id) {
                document.getElementById(id).disabled = true;
            });
            document.querySelectorAll('.tag-check').forEach(function (input) {
                input.disabled = true;
            });
            document.getElementById('saveBtn').disabled = true;
            document.getElementById('submitBtn').disabled = true;
            document.querySelectorAll('#editorToolbar button[data-tag]').forEach(function (btn) {
                btn.disabled = true;
            });
        }

        function fillDetail(article) {
            state.version = article.version;
            state.status = article.status;
            setText('title', article.title);
            setText('summary', article.summary);
            setText('content', article.content);
            setText('cover', article.cover);
            document.getElementById('isTop').checked = article.isTop === 1;
            document.getElementById('categoryId').value = article.categoryId == null
                ? '' : String(article.categoryId);
            document.getElementById('categoryPath').textContent = article.categoryPath
                ? '分类路径：' + article.categoryPath : '';
            renderTagOptions(article.tagIds || []);
            document.getElementById('statusBox').innerHTML = CMS.articleStatusTag(article.status);
            document.getElementById('pageHeading').textContent = '编辑文章';
            document.getElementById('pageHint').textContent = '文章 ID：' + article.id
                + '，更新时间：' + CMS.formatTime(article.updateTime);
            document.getElementById('articleVersion').value = article.version == null
                ? '' : article.version;
            if (article.status === 4 && article.auditRemark) {
                document.getElementById('noticeBox').innerHTML =
                    '<div class="alert red">审核驳回：' + CMS.escapeHtml(article.auditRemark)
                    + '</div>';
            }
            var editable = article.status === 0 || article.status === 3 || article.status === 4
                || isSuperAdmin;
            if (!editable) {
                markReadOnly('当前文章为“' + (article.statusText || '该')
                    + '”状态，非管理员不可直接编辑。可等待审核结束，或由管理员操作。');
            }
            countText();
            updateCoverPreview();
        }

        function loadDetail(id) {
            return CMS.request('/api/articles/' + id).then(function (article) {
                fillDetail(article);
                return article;
            });
        }

        function setError(id, message) {
            document.getElementById(id).textContent = message || '';
        }

        function validate() {
            setError('errTitle', '');
            setError('errCategory', '');
            setError('errSummary', '');
            setError('errCover', '');
            setError('errContent', '');
            setError('errTags', '');
            var valid = true;
            if (selectedTagIds().length > 10) {
                setError('errTags', '单篇文章最多选择 10 个标签');
                valid = false;
            }
            var title = text('title').trim();
            var summary = text('summary').trim();
            var cover = text('cover').trim();
            if (!title) {
                setError('errTitle', '文章标题不能为空');
                valid = false;
            } else if (title.length > 200) {
                setError('errTitle', '文章标题不能超过 200 个字符');
                valid = false;
            }
            if (!text('categoryId')) {
                setError('errCategory', '请选择文章分类');
                valid = false;
            }
            if (summary.length > 500) {
                setError('errSummary', '摘要不能超过 500 个字符');
                valid = false;
            }
            if (cover.length > 300) {
                setError('errCover', '封面地址不能超过 300 个字符');
                valid = false;
            }
            if (!text('content').trim()) {
                setError('errContent', '文章正文不能为空');
                valid = false;
            }
            return valid;
        }

        function collectBody() {
            return {
                id: state.id,
                title: text('title').trim(),
                summary: text('summary').trim(),
                content: text('content'),
                cover: text('cover').trim(),
                categoryId: Number(text('categoryId')),
                isTop: document.getElementById('isTop').checked ? 1 : 0,
                tagIds: selectedTagIds(),
                version: state.version
            };
        }

        function save() {
            if (state.readOnly) {
                return Promise.reject(new Error('当前状态不可编辑'));
            }
            if (!validate()) {
                CMS.toast('请检查表单必填项', true);
                return Promise.reject(new Error('表单校验未通过'));
            }
            var body = collectBody();
            var id = state.id;
            var request = id
                ? CMS.request('/api/articles', { method: 'PUT', body: body })
                : CMS.request('/api/articles', { method: 'POST', body: body });
            return request.then(function (data) {
                state.dirty = false;
                if (!id) {
                    state.id = data;
                    return { id: data, created: true };
                }
                return { id: id, created: false };
            });
        }

        function saveDraft() {
            save().then(function (result) {
                CMS.toast('保存成功');
                if (result.created) {
                    window.location.href = CMS.ctx + '/content/article/edit?id=' + result.id;
                } else {
                    loadDetail(result.id).then(function () {
                        state.dirty = false;
                    }).catch(function (e) {
                        CMS.toast(e.message, true);
                    });
                }
            }).catch(function (e) {
                if (e.message !== '表单校验未通过' && e.message !== '当前状态不可编辑') {
                    CMS.toast(e.message, true);
                }
            });
        }

        function submitAudit() {
            save().then(function (result) {
                return CMS.request('/api/articles/' + result.id + '/submit', { method: 'PUT' })
                    .then(function () {
                        CMS.toast('已提交审核');
                        setTimeout(function () {
                            window.location.href = CMS.ctx + '/content/article';
                        }, 600);
                    });
            }).catch(function (e) {
                if (e.message !== '表单校验未通过' && e.message !== '当前状态不可编辑') {
                    CMS.toast(e.message, true);
                }
            });
        }

        /** 在正文光标处插入 HTML 标签，选中文本时包裹选中内容。 */
        function insertSnippet(tag) {
            if (state.readOnly) {
                return;
            }
            var area = document.getElementById('content');
            var start = area.selectionStart;
            var end = area.selectionEnd;
            var selected = area.value.substring(start, end);
            var before = '<' + tag + '>';
            var after = '</' + tag + '>';
            var text = selected || '内容';
            if (tag === 'hr') {
                before = '\n<hr>\n';
                after = '';
                text = '';
            } else if (tag === 'link') {
                var url = window.prompt('请输入链接地址', 'https://');
                if (!url) {
                    return;
                }
                before = '<a href="' + url + '">';
                after = '</a>';
                text = selected || '链接文字';
            }
            area.value = area.value.substring(0, start) + before + text + after
                + area.value.substring(end);
            var cursor = start + before.length + text.length;
            area.focus();
            area.setSelectionRange(cursor, cursor);
            area.dispatchEvent(new Event('input'));
        }

        /** 正文编辑 / 渲染预览切换。 */
        function togglePreview() {
            var area = document.getElementById('content');
            var preview = document.getElementById('contentPreview');
            var button = document.getElementById('previewToggleBtn');
            var previewing = preview.style.display === 'none';
            if (previewing) {
                preview.innerHTML = area.value.trim()
                    ? area.value : '<p class="text-muted">暂无正文</p>';
                preview.style.display = 'block';
                area.style.display = 'none';
                button.textContent = '返回编辑';
            } else {
                preview.style.display = 'none';
                area.style.display = '';
                button.textContent = '预览';
            }
        }

        function bindDirty() {
            ['title', 'summary', 'content', 'cover'].forEach(function (id) {
                document.getElementById(id).addEventListener('input', function () {
                    state.dirty = true;
                    countText();
                    if (id === 'cover') {
                        updateCoverPreview();
                    }
                });
            });
            ['categoryId', 'isTop'].forEach(function (id) {
                document.getElementById(id).addEventListener('change', function () {
                    state.dirty = true;
                });
            });
            document.getElementById('tagOptions').addEventListener('change', function (event) {
                if (event.target.classList.contains('tag-check')) {
                    state.dirty = true;
                }
            });
            window.addEventListener('beforeunload', function (event) {
                if (state.dirty) {
                    event.preventDefault();
                    event.returnValue = '';
                }
            });
        }

        function init() {
            var params = new URLSearchParams(window.location.search);
            var id = params.get('id');
            state.id = id ? Number(id) : null;
            document.getElementById('articleId').value = state.id || '';
            bindDirty();
            countText();
            updateCoverPreview();
            // 等 /api/auth/me 返回后再判断是否超级管理员，避免异步未完成时误判只读
            CMS.userReady.then(function (user) {
                isSuperAdmin = !!(user && user.superAdmin);
                // 先加载分类与标签下拉，再回填文章，避免选项尚未渲染时回填失效
                loadTags().catch(function () {
                    return null;
                }).then(function () {
                    return loadCategories();
                }).then(function () {
                    if (state.id) {
                        return loadDetail(state.id);
                    }
                    return null;
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
            });
        }

        document.getElementById('saveBtn').addEventListener('click', saveDraft);
        document.getElementById('submitBtn').addEventListener('click', submitAudit);
        document.getElementById('editorToolbar').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-tag]');
            if (btn) {
                insertSnippet(btn.getAttribute('data-tag'));
            }
        });
        document.getElementById('previewToggleBtn').addEventListener('click', togglePreview);

        init();
    })();
</script>

<%@ include file="../../common/footer.jsp" %>
