<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="定时任务"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>定时任务</h2>
        <span class="hint">任务由 Spring @Scheduled 触发，启停与执行状态保存在内存注册表，重启后恢复默认</span>
    </div>
    <div class="actions">
        <button class="btn" id="refreshBtn" type="button">刷新状态</button>
    </div>
</div>

<div class="card">
    <table class="data-table job-table">
        <thead>
        <tr>
            <th style="width:170px;">任务</th>
            <th>说明</th>
            <th style="width:110px;">周期</th>
            <th style="width:80px;">状态</th>
            <th style="width:150px;">最近开始</th>
            <th style="width:80px;">耗时</th>
            <th style="width:90px;">结果</th>
            <th style="width:110px;">成功 / 失败</th>
            <th style="width:170px;">操作</th>
        </tr>
        </thead>
        <tbody id="jobRows">
        <tr><td colspan="9" class="empty">加载中…</td></tr>
        </tbody>
    </table>
</div>

<div class="card">
    <div class="page-header" style="margin-bottom:8px;">
        <h2 class="card-title">执行说明</h2>
    </div>
    <ul class="job-notes">
        <li>看板缓存预热：每 5 分钟刷新分类树与看板概览，降低首屏回源压力。</li>
        <li>历史日志清理：每天 03:30 物理删除超过「日志保留天数」的日志，单次最多 2 万条。</li>
        <li>待审核超时扫描：每 30 分钟统计超过 24 小时未审核的文章，并写入操作日志备查。</li>
        <li>手动执行不受启停状态限制，便于演示与排障；同一任务不允许并发执行。</li>
    </ul>
</div>

<script>
    (function () {
        var canEdit = false;
        var canRun = false;

        function resultHtml(job) {
            if (job.lastResult === 'SUCCESS') {
                return '<span class="status-pill success">成功</span>';
            }
            if (job.lastResult === 'FAILED') {
                return '<span class="status-pill danger">失败</span>';
            }
            return '<span class="status-pill muted">未执行</span>';
        }

        function renderRows(jobs) {
            var tbody = document.getElementById('jobRows');
            if (!jobs || jobs.length === 0) {
                tbody.innerHTML = '<tr><td colspan="9" class="empty">暂无任务</td></tr>';
                return;
            }
            tbody.innerHTML = jobs.map(function (job) {
                var actions = '';
                if (canEdit) {
                    actions += '<button class="btn small" data-toggle="' + CMS.escapeHtml(job.id)
                        + '" data-enabled="' + (job.enabled ? 'false' : 'true') + '">'
                        + (job.enabled ? '停用' : '启用') + '</button>';
                }
                if (canRun) {
                    actions += ' <button class="btn small primary" data-run="' + CMS.escapeHtml(job.id) + '"'
                        + (job.running ? ' disabled' : '') + '>手动执行</button>';
                }
                return '<tr>'
                    + '<td><div class="job-name">' + CMS.escapeHtml(job.name) + '</div>'
                    + '<div class="mono job-id">' + CMS.escapeHtml(job.id) + '</div></td>'
                    + '<td class="job-desc">' + CMS.escapeHtml(job.description || '')
                    + (job.lastMessage ? '<div class="job-message">最近：'
                        + CMS.escapeHtml(job.lastMessage) + '</div>' : '') + '</td>'
                    + '<td>' + CMS.escapeHtml(job.schedule) + '</td>'
                    + '<td>' + (job.running
                        ? '<span class="status-pill warning">执行中</span>'
                        : (job.enabled
                            ? '<span class="status-pill success">已启用</span>'
                            : '<span class="status-pill muted">已停用</span>')) + '</td>'
                    + '<td class="mono">' + (job.lastStartTime || '-') + '</td>'
                    + '<td>' + (job.lastEndTime ? job.lastDurationMs + ' ms' : '-') + '</td>'
                    + '<td>' + resultHtml(job) + '</td>'
                    + '<td>' + job.runCount + ' / ' + job.failCount + '</td>'
                    + '<td class="job-actions">' + (actions || '<span class="text-muted">无权限</span>') + '</td>'
                    + '</tr>';
            }).join('');
            bindActions();
        }

        function bindActions() {
            document.querySelectorAll('[data-toggle]').forEach(function (button) {
                button.addEventListener('click', function () {
                    toggle(button.getAttribute('data-toggle'),
                        button.getAttribute('data-enabled') === 'true');
                });
            });
            document.querySelectorAll('[data-run]').forEach(function (button) {
                button.addEventListener('click', function () {
                    run(button.getAttribute('data-run'));
                });
            });
        }

        function load() {
            CMS.request('/api/jobs').then(renderRows).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function toggle(id, enabled) {
            CMS.request('/api/jobs/' + encodeURIComponent(id) + '/status', {
                method: 'PUT',
                body: JSON.stringify({ enabled: enabled })
            }).then(function () {
                CMS.toast(enabled ? '任务已启用' : '任务已停用');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function run(id) {
            CMS.toast('正在执行任务…');
            CMS.request('/api/jobs/' + encodeURIComponent(id) + '/run', { method: 'POST' })
                .then(function (job) {
                    if (job.lastResult === 'FAILED') {
                        CMS.toast(job.lastMessage, true);
                    } else {
                        CMS.toast('执行完成：' + job.lastMessage);
                    }
                    load();
                }).catch(function (e) {
                    CMS.toast(e.message, true);
                });
        }

        document.getElementById('refreshBtn').addEventListener('click', load);

        CMS.userReady.then(function () {
            canEdit = CMS.hasPermission('job:edit');
            canRun = CMS.hasPermission('job:run');
            load();
            // 页面停留时每 30 秒刷新一次运行状态
            window.setInterval(function () {
                if (!document.hidden) {
                    load();
                }
            }, 30000);
        });
    })();
</script>

<%@ include file="../common/footer.jsp" %>
