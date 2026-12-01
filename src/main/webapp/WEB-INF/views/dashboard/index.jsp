<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="数据看板"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>数据看板</h2>
        <span class="hint" id="generatedAt">数据每 60 秒缓存一次，文章与评论写操作会主动失效</span>
    </div>
    <div class="actions">
        <button class="btn" id="refreshBtn" type="button">刷新数据</button>
    </div>
</div>

<div class="stat-grid" style="margin-bottom:14px;">
    <div class="stat-card">
        <div class="label">文章总数</div>
        <div class="value blue" id="totalArticles">-</div>
        <div class="text-muted card-foot">全部未删除文章</div>
    </div>
    <div class="stat-card">
        <div class="label">已发布</div>
        <div class="value green" id="publishedArticles">-</div>
        <div class="text-muted card-foot">状态为已上架</div>
    </div>
    <div class="stat-card">
        <div class="label">待审核</div>
        <div class="value orange" id="pendingArticles">-</div>
        <div class="text-muted card-foot">等待审核员处理</div>
    </div>
    <div class="stat-card">
        <div class="label">评论总数</div>
        <div class="value blue" id="totalComments">-</div>
        <div class="text-muted card-foot" id="pendingCommentsFoot">待审核 -</div>
    </div>
    <div class="stat-card">
        <div class="label">用户数</div>
        <div class="value" id="totalUsers">-</div>
        <div class="text-muted card-foot" id="enabledUsersFoot">启用 -</div>
    </div>
    <div class="stat-card">
        <div class="label">今日新增文章</div>
        <div class="value orange" id="todayArticles">-</div>
        <div class="text-muted card-foot" id="todayCommentsFoot">今日评论 -</div>
    </div>
</div>

<div class="mini-grid">
    <div class="mini-stat"><span>累计浏览量</span><strong id="totalViews">-</strong></div>
    <div class="mini-stat"><span>草稿</span><strong id="draftArticles">-</strong></div>
    <div class="mini-stat"><span>已下架</span><strong id="offlineArticles">-</strong></div>
    <div class="mini-stat"><span>已驳回</span><strong id="rejectedArticles">-</strong></div>
    <div class="mini-stat"><span>待审评论</span><strong id="pendingComments">-</strong></div>
    <div class="mini-stat"><span>分类</span><strong id="totalCategories">-</strong></div>
    <div class="mini-stat"><span>标签</span><strong id="totalTags">-</strong></div>
    <div class="mini-stat"><span>附件</span><strong id="totalAttachments">-</strong></div>
</div>

<div id="chartDenied" class="card" style="display:none;">
    <p class="text-muted">当前账号没有 <span class="mono">stats:view</span> 权限，仅展示概览卡片。
        如需查看趋势、分类分布与排行榜，请联系管理员在角色授权中勾选“查看统计图表”。</p>
</div>

<div class="chart-row" id="chartRow" style="display:none;">
    <div class="card chart-card">
        <div class="page-header" style="margin-bottom:8px;">
            <h2 class="card-title">近 30 天趋势</h2>
            <span class="legend-inline">
                <i class="legend-dot created"></i>新建
                <i class="legend-dot published"></i>发布
            </span>
        </div>
        <div class="chart-scroll">
            <div class="chart-bars" id="trendChart"></div>
        </div>
    </div>

    <div class="card chart-card">
        <div class="page-header" style="margin-bottom:8px;">
            <h2 class="card-title">文章状态占比</h2>
            <span class="text-muted" style="font-size:12px;">按全部文章统计</span>
        </div>
        <div class="donut-wrap">
            <div class="donut" id="statusDonut"></div>
            <div class="donut-legend" id="statusLegend"></div>
        </div>
    </div>
</div>

<div class="chart-row" id="lowerRow" style="display:none;">
    <div class="card chart-card">
        <div class="page-header" style="margin-bottom:8px;">
            <h2 class="card-title">分类文章分布</h2>
            <span class="text-muted" style="font-size:12px;">仅展示有文章的分类</span>
        </div>
        <div class="hbar-list" id="categoryBars"></div>
    </div>

    <div class="card chart-card">
        <div class="page-header" style="margin-bottom:8px;">
            <h2 class="card-title">浏览量 Top 10</h2>
            <span class="text-muted" style="font-size:12px;">仅已发布文章</span>
        </div>
        <table class="data-table compact">
            <thead>
            <tr>
                <th style="width:42px;">#</th>
                <th>标题</th>
                <th style="width:92px;">分类</th>
                <th style="width:66px;">浏览</th>
                <th style="width:66px;">评论</th>
            </tr>
            </thead>
            <tbody id="topRows">
            <tr><td colspan="5" class="empty">加载中…</td></tr>
            </tbody>
        </table>
    </div>
</div>

<div class="card">
    <div class="page-header" style="margin-bottom:10px;">
        <h2 class="card-title">缓存运行状态</h2>
        <button class="btn small" id="clearCacheBtn" type="button" style="display:none;">清理全部缓存</button>
    </div>
    <table class="data-table compact" id="cacheTable">
        <thead>
        <tr>
            <th>命名空间</th>
            <th>条目数</th>
            <th>命中</th>
            <th>未命中</th>
            <th>回源</th>
            <th>淘汰</th>
            <th>命中率</th>
        </tr>
        </thead>
        <tbody id="cacheRows">
        <tr><td colspan="7" class="empty">仅管理员可见缓存指标</td></tr>
        </tbody>
    </table>
</div>

<div class="card">
    <div class="page-header" style="margin-bottom:10px;">
        <h2 class="card-title">快捷入口</h2>
    </div>
    <div class="toolbar" style="margin-bottom:0;">
        <a class="btn" href="${pageContext.request.contextPath}/content/article">文章管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/content/category">分类管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/content/comment">评论管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/system/users">用户管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/system/roles">角色管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/logs/operation">操作日志</a>
        <a class="btn" href="${pageContext.request.contextPath}/logs/login">登录日志</a>
        <a class="btn" href="${pageContext.request.contextPath}/api-docs">接口文档</a>
    </div>
</div>

<script>
    (function () {
        var overview = null;
        var canStats = false;
        var canClearCache = false;
        var trendDays = 30;

        function setText(id, value) {
            var el = document.getElementById(id);
            if (el) {
                el.textContent = value === null || value === undefined ? '-' : value;
            }
        }

        function renderOverview(data) {
            overview = data || {};
            setText('totalArticles', overview.totalArticles);
            setText('publishedArticles', overview.publishedArticles);
            setText('pendingArticles', overview.pendingArticles);
            setText('totalComments', overview.totalComments);
            setText('totalUsers', overview.totalUsers);
            setText('todayArticles', overview.todayArticles);
            setText('pendingCommentsFoot', '待审核 ' + (overview.pendingComments || 0));
            setText('enabledUsersFoot', '启用 ' + (overview.enabledUsers || 0));
            setText('todayCommentsFoot', '今日评论 ' + (overview.todayComments || 0));
            setText('totalViews', overview.totalViews);
            setText('draftArticles', overview.draftArticles);
            setText('offlineArticles', overview.offlineArticles);
            setText('rejectedArticles', overview.rejectedArticles);
            setText('pendingComments', overview.pendingComments);
            setText('totalCategories', overview.totalCategories);
            setText('totalTags', overview.totalTags);
            setText('totalAttachments', overview.totalAttachments);
            renderStatusDonut(overview);
        }

        function maxOf(list, field) {
            var max = 0;
            (list || []).forEach(function (item) {
                max = Math.max(max, Number(item[field]) || 0);
            });
            return max;
        }

        function renderTrend(list) {
            var container = document.getElementById('trendChart');
            if (!list || list.length === 0) {
                container.innerHTML = '<div class="empty-chart">暂无趋势数据</div>';
                return;
            }
            var max = Math.max(maxOf(list, 'created'), maxOf(list, 'published'), 1);
            container.innerHTML = list.map(function (point, index) {
                var createdHeight = Math.max(2, Math.round((point.created || 0) * 100 / max));
                var publishedHeight = Math.max(2, Math.round((point.published || 0) * 100 / max));
                var showLabel = index === 0 || index === list.length - 1 || index % 5 === 0;
                var title = point.date + ' 新建 ' + (point.created || 0)
                    + ' / 发布 ' + (point.published || 0) + ' / 评论 ' + (point.comments || 0);
                return '<div class="bar-item" role="img" aria-label="' + CMS.escapeHtml(title)
                    + '" title="' + CMS.escapeHtml(title) + '">'
                    + '<div class="bar-col" aria-hidden="true">'
                    + '<div class="bar created" style="height:' + createdHeight + '%"></div>'
                    + '<div class="bar published" style="height:' + publishedHeight + '%"></div>'
                    + '</div>'
                    + '<div class="bar-label" aria-hidden="true">'
                    + (showLabel ? CMS.escapeHtml(point.date.substring(5)) : '') + '</div>'
                    + '</div>';
            }).join('');
        }

        function statusItems(data) {
            var total = data.totalArticles || 0;
            return [
                {name: '已发布', count: data.publishedArticles || 0, color: '#2d9d63'},
                {name: '待审核', count: data.pendingArticles || 0, color: '#e0a13c'},
                {name: '草稿', count: data.draftArticles || 0, color: '#98a4b3'},
                {name: '已下架', count: data.offlineArticles || 0, color: '#6b7785'},
                {name: '已驳回', count: data.rejectedArticles || 0, color: '#d64545'}
            ].map(function (item) {
                item.percent = total === 0 ? 0 : item.count * 100 / total;
                return item;
            });
        }

        function renderStatusDonut(data) {
            var items = statusItems(data).filter(function (item) { return item.count > 0; });
            var donut = document.getElementById('statusDonut');
            var legend = document.getElementById('statusLegend');
            var total = data.totalArticles || 0;
            if (total === 0) {
                donut.style.background = '#eef1f6';
                donut.innerHTML = '<span class="donut-center">暂无数据</span>';
                donut.setAttribute('role', 'img');
                donut.setAttribute('aria-label', '文章状态占比：暂无数据');
                legend.innerHTML = '';
                return;
            }
            var cursor = 0;
            var stops = items.map(function (item) {
                var start = cursor;
                cursor += item.percent;
                return item.color + ' ' + start.toFixed(2) + '% ' + cursor.toFixed(2) + '%';
            });
            donut.style.background = 'conic-gradient(' + stops.join(',') + ')';
            donut.innerHTML = '<span class="donut-center">' + total + '<small>篇文章</small></span>';
            donut.setAttribute('role', 'img');
            donut.setAttribute('aria-label', '文章状态占比：' + items.map(function (item) {
                return item.name + ' ' + item.count + ' 篇 ' + item.percent.toFixed(1) + '%';
            }).join('，'));
            legend.innerHTML = items.map(function (item) {
                return '<div class="legend-row"><i class="legend-dot" style="background:' + item.color
                    + '"></i><span>' + item.name + '</span><strong>' + item.count
                    + '</strong><em>' + item.percent.toFixed(1) + '%</em></div>';
            }).join('');
        }

        function renderCategories(list) {
            var container = document.getElementById('categoryBars');
            if (!list || list.length === 0) {
                container.innerHTML = '<div class="empty-chart">暂无分类文章数据</div>';
                return;
            }
            var max = maxOf(list, 'articleCount');
            container.innerHTML = list.map(function (item) {
                var width = max === 0 ? 0 : Math.max(2, Math.round(item.articleCount * 100 / max));
                var label = item.categoryName + ' 文章 ' + item.articleCount + ' 篇，占比 '
                    + Number(item.percent || 0).toFixed(1) + '%';
                return '<div class="hbar-row" role="img" aria-label="' + CMS.escapeHtml(label) + '">'
                    + '<div class="hbar-name" aria-hidden="true" title="' + CMS.escapeHtml(item.categoryName) + '">'
                    + CMS.escapeHtml(item.categoryName) + '</div>'
                    + '<div class="hbar-track" aria-hidden="true"><div class="hbar-fill" style="width:'
                    + width + '%"></div></div>'
                    + '<div class="hbar-value" aria-hidden="true">' + item.articleCount
                    + '<span>' + Number(item.percent || 0).toFixed(1) + '%</span></div>'
                    + '</div>';
            }).join('');
        }

        function renderTop(list) {
            var tbody = document.getElementById('topRows');
            if (!list || list.length === 0) {
                tbody.innerHTML = '<tr><td colspan="5" class="empty">暂无已发布文章</td></tr>';
                return;
            }
            tbody.innerHTML = list.map(function (item, index) {
                return '<tr>'
                    + '<td>' + (index + 1) + '</td>'
                    + '<td class="title-cell"><div class="title-main">' + CMS.escapeHtml(item.title)
                    + '</div></td>'
                    + '<td>' + CMS.escapeHtml(item.categoryName || '-') + '</td>'
                    + '<td>' + (item.viewCount || 0) + '</td>'
                    + '<td>' + (item.commentCount || 0) + '</td>'
                    + '</tr>';
            }).join('');
        }

        function renderCache(list) {
            var tbody = document.getElementById('cacheRows');
            if (!list || list.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" class="empty">暂无缓存指标</td></tr>';
                return;
            }
            tbody.innerHTML = list.map(function (item) {
                return '<tr>'
                    + '<td class="mono">' + CMS.escapeHtml(item.namespace) + '</td>'
                    + '<td>' + item.size + '</td>'
                    + '<td>' + item.hits + '</td>'
                    + '<td>' + item.misses + '</td>'
                    + '<td>' + item.loads + '</td>'
                    + '<td>' + item.evictions + '</td>'
                    + '<td>' + Number(item.hitRate || 0).toFixed(2) + '%</td>'
                    + '</tr>';
            }).join('');
        }

        function loadOverview() {
            return CMS.request('/api/dashboard/overview').then(renderOverview);
        }

        function loadCharts() {
            return CMS.request('/api/dashboard/trend?days=' + trendDays).then(renderTrend)
                .then(function () {
                    return CMS.request('/api/dashboard/categories');
                }).then(renderCategories)
                .then(function () {
                    return CMS.request('/api/dashboard/top?limit=10');
                }).then(renderTop);
        }

        function loadCacheStats() {
            if (!canClearCache) {
                return Promise.resolve();
            }
            return CMS.request('/api/cache/stats').then(renderCache).catch(function () {
                return null;
            });
        }

        function loadAll() {
            var tasks = [loadOverview().catch(function (e) {
                CMS.toast(e.message, true);
            })];
            if (canStats) {
                tasks.push(loadCharts().catch(function (e) {
                    CMS.toast(e.message, true);
                }));
            }
            tasks.push(loadCacheStats());
            return Promise.all(tasks);
        }

        function start() {
            canStats = CMS.hasPermission('stats:view');
            canClearCache = CMS.hasPermission('cache:clear');
            document.getElementById('chartRow').style.display = canStats ? '' : 'none';
            document.getElementById('lowerRow').style.display = canStats ? '' : 'none';
            document.getElementById('chartDenied').style.display = canStats ? 'none' : '';
            document.getElementById('clearCacheBtn').style.display = canClearCache ? '' : 'none';
            loadAll().then(function () {
                document.getElementById('generatedAt').textContent =
                    '数据生成于 ' + CMS.formatTime(new Date().toISOString())
                    + '，缓存 60 秒，写操作自动失效';
            });
        }

        document.getElementById('refreshBtn').addEventListener('click', function () {
            CMS.toast('正在刷新数据…');
            loadAll();
        });

        document.getElementById('clearCacheBtn').addEventListener('click', function () {
            if (!window.confirm('确认清理全部分类树、看板与菜单缓存？')) {
                return;
            }
            CMS.request('/api/cache/clear', { method: 'POST' }).then(function () {
                CMS.toast('缓存已清理');
                return loadAll();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        });

        CMS.userReady.then(start);
    })();
</script>

<%@ include file="../common/footer.jsp" %>
