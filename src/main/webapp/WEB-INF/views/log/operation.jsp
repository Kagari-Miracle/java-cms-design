<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="操作日志"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>操作日志</h2>
        <span class="hint">记录写操作的操作人、参数（已脱敏）、耗时与结果码</span>
    </div>
    <div class="actions">
        <button class="btn" id="exportLogBtn" type="button" style="display:none;">导出 Excel</button>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="keyword" placeholder="账号 / 操作 / URI / IP" style="width:240px;">
        <input type="datetime-local" id="startTime">
        <span class="text-muted">至</span>
        <input type="datetime-local" id="endTime">
        <button class="btn primary" id="searchBtn" type="button">查询</button>
        <button class="btn" id="resetBtn" type="button">重置</button>
    </div>
    <table class="data-table">
        <thead>
        <tr>
            <th style="width:160px;">时间</th>
            <th style="width:100px;">操作人</th>
            <th style="width:100px;">模块</th>
            <th style="width:120px;">操作</th>
            <th style="width:70px;">方法</th>
            <th>URI</th>
            <th style="width:120px;">IP</th>
            <th style="width:70px;">耗时</th>
            <th style="width:80px;">结果</th>
        </tr>
        </thead>
        <tbody id="logRows">
        <tr><td colspan="9" class="empty">加载中…</td></tr>
        </tbody>
    </table>
    <div class="pagination">
        <span id="pageInfo">-</span>
        <button class="btn small" id="prevBtn" type="button">上一页</button>
        <button class="btn small" id="nextBtn" type="button">下一页</button>
    </div>
</div>

<script>
    (function () {
        var state = { pageNum: 1, pageSize: 10 };

        function resultTag(code) {
            if (code === 200) { return '<span class="tag green">成功</span>'; }
            if (code === 401 || code === 403) { return '<span class="tag red">' + code + '</span>'; }
            return '<span class="tag orange">' + (code == null ? '-' : code) + '</span>';
        }

        /** 列表与导出共用筛选参数。 */
        function logParams() {
            var params = [];
            var keyword = document.getElementById('keyword').value.trim();
            var start = document.getElementById('startTime').value;
            var end = document.getElementById('endTime').value;
            if (keyword) { params.push('keyword=' + encodeURIComponent(keyword)); }
            if (start) { params.push('startTime=' + encodeURIComponent(start.replace('T', ' ') + ':00')); }
            if (end) { params.push('endTime=' + encodeURIComponent(end.replace('T', ' ') + ':59')); }
            return params;
        }

        function load(pageNum) {
            state.pageNum = pageNum || state.pageNum;
            var params = ['pageNum=' + state.pageNum, 'pageSize=' + state.pageSize].concat(logParams());
            var url = '/api/logs/operation?' + params.join('&');
            CMS.request(url).then(function (page) {
                var tbody = document.getElementById('logRows');
                if (!page.records || page.records.length === 0) {
                    tbody.innerHTML = '<tr><td colspan="9" class="empty">暂无数据</td></tr>';
                } else {
                    tbody.innerHTML = page.records.map(function (row) {
                        return '<tr>'
                            + '<td class="nowrap">' + CMS.formatTime(row.createTime) + '</td>'
                            + '<td>' + CMS.escapeHtml(row.username || '-') + '</td>'
                            + '<td>' + CMS.escapeHtml(row.module || '-') + '</td>'
                            + '<td>' + CMS.escapeHtml(row.operation || '-') + '</td>'
                            + '<td class="mono">' + CMS.escapeHtml(row.httpMethod || '-') + '</td>'
                            + '<td class="mono" title="' + CMS.escapeHtml(row.uri || '') + '">'
                            + CMS.escapeHtml(row.uri || '-') + '</td>'
                            + '<td class="mono">' + CMS.escapeHtml(row.ip || '-') + '</td>'
                            + '<td>' + (row.durationMs == null ? '-' : row.durationMs + ' ms') + '</td>'
                            + '<td>' + resultTag(row.resultCode) + '</td>'
                            + '</tr>';
                    }).join('');
                }
                var pages = Math.max(1, Math.ceil(page.total / state.pageSize));
                document.getElementById('pageInfo').textContent =
                    '共 ' + page.total + ' 条，第 ' + state.pageNum + ' / ' + pages + ' 页';
                document.getElementById('prevBtn').disabled = state.pageNum <= 1;
                document.getElementById('nextBtn').disabled = state.pageNum >= pages;
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('searchBtn').addEventListener('click', function () { load(1); });
        document.getElementById('resetBtn').addEventListener('click', function () {
            document.getElementById('keyword').value = '';
            document.getElementById('startTime').value = '';
            document.getElementById('endTime').value = '';
            load(1);
        });
        document.getElementById('prevBtn').addEventListener('click', function () { load(state.pageNum - 1); });
        document.getElementById('nextBtn').addEventListener('click', function () { load(state.pageNum + 1); });

        CMS.userReady.then(function () {
            if (!CMS.hasPermission('log:operation:export')) {
                return;
            }
            var button = document.getElementById('exportLogBtn');
            button.style.display = '';
            button.addEventListener('click', function () {
                var params = logParams();
                window.location.href = CMS.ctx + '/api/excel/logs/operation/export'
                    + (params.length ? '?' + params.join('&') : '');
            });
        });

        load(1);
    })();
</script>

<%@ include file="../common/footer.jsp" %>
