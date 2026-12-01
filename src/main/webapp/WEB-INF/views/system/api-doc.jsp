<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="接口文档"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>接口文档</h2>
        <span class="hint">共 <b id="apiTotal">-</b> 个接口，覆盖 <b id="apiModuleCount">-</b> 个模块；
            清单与 OpenAPI 文档由同一份接口元数据生成，可在 Apifox 中直接导入联调</span>
    </div>
    <div class="actions">
        <button class="btn" id="copyUrlBtn" type="button">复制 OpenAPI 地址</button>
        <a class="btn primary"
           href="${pageContext.request.contextPath}/api/api-docs/openapi.json"
           target="_blank" rel="noopener">查看 OpenAPI JSON</a>
    </div>
</div>

<div class="card api-import-card">
    <div class="page-header" style="margin-bottom:8px;">
        <h2 class="card-title">Apifox 导入步骤</h2>
        <span class="hint" id="apiGeneratedAt">生成时间 -</span>
    </div>
    <ol class="api-steps">
        <li>打开 Apifox，进入项目后选择「项目设置 → 导入数据 → OpenAPI / Swagger」。</li>
        <li>选择「URL 导入」，粘贴
            <code class="api-url" id="openApiUrl">${pageContext.request.contextPath}/api/api-docs/openapi.json</code>。
            导入前需在本系统登录，浏览器会带上 <span class="mono">JSESSIONID</span> 会话 Cookie。
        </li>
        <li>导入后按 tag 自动生成模块目录；在 Apifox 环境变量中设置
            <span class="mono">baseUrl = http://localhost:8080${pageContext.request.contextPath}</span>。
        </li>
        <li>先调用「认证 / 用户登录」获取会话，Apifox 会自动保存 Cookie，随后即可调试带权限的接口。</li>
    </ol>
</div>

<div class="card">
    <div class="toolbar api-toolbar">
        <input class="api-search" id="apiSearch" type="search"
               placeholder="搜索接口路径、名称或权限码，例如 article:audit">
        <span class="hint" id="apiSearchHint">输入关键字可过滤接口</span>
    </div>
    <div id="apiModules">
        <div class="empty">接口清单加载中…</div>
    </div>
</div>

<script>
    (function () {
        var allEndpoints = [];

        function permissionLabel(endpoint) {
            if (endpoint.open) {
                return '<span class="api-perm open">公开</span>';
            }
            if (!endpoint.permission) {
                return '<span class="api-perm login">登录即可</span>';
            }
            return '<span class="api-perm">' + CMS.escapeHtml(endpoint.permission) + '</span>';
        }

        function renderParameters(parameters) {
            if (!parameters || parameters.length === 0) {
                return '';
            }
            var rows = parameters.map(function (parameter) {
                return '<tr>'
                    + '<td class="mono">' + CMS.escapeHtml(parameter.name) + '</td>'
                    + '<td>' + CMS.escapeHtml(parameter.location) + '</td>'
                    + '<td>' + (parameter.required ? '是' : '否') + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(parameter.type) + '</td>'
                    + '<td>' + CMS.escapeHtml(parameter.description) + '</td>'
                    + '</tr>';
            }).join('');
            return '<div class="api-detail-block">'
                + '<h4>请求参数</h4>'
                + '<div class="table-wrap" tabindex="0" role="region" aria-label="请求参数表格">'
                + '<table class="data-table compact api-param-table">'
                + '<thead><tr><th>名称</th><th>位置</th><th>必填</th><th>类型</th><th>说明</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div></div>';
        }

        function renderBody(endpoint) {
            if (!endpoint.hasBody) {
                return '';
            }
            return '<div class="api-detail-block">'
                + '<h4>请求示例 <span class="mono api-content-type">'
                + CMS.escapeHtml(endpoint.requestType) + '</span></h4>'
                + '<pre class="api-example">' + CMS.escapeHtml(endpoint.requestExample) + '</pre></div>';
        }

        function endpointHtml(endpoint) {
            var method = String(endpoint.method || 'GET').toUpperCase();
            var searchText = [endpoint.path, endpoint.name, endpoint.permission, endpoint.description]
                .join(' ').toLowerCase();
            return '<article class="api-endpoint" data-search="' + CMS.escapeHtml(searchText) + '">'
                + '<div class="api-endpoint-head">'
                + '<span class="method-badge ' + method.toLowerCase() + '">' + method + '</span>'
                + '<span class="api-path mono">' + CMS.escapeHtml(endpoint.path) + '</span>'
                + '<span class="api-name">' + CMS.escapeHtml(endpoint.name) + '</span>'
                + permissionLabel(endpoint)
                + '</div>'
                + '<p class="api-desc">' + CMS.escapeHtml(endpoint.description || '') + '</p>'
                + '<details class="api-details"><summary>查看参数与示例</summary>'
                + renderParameters(endpoint.parameters)
                + renderBody(endpoint)
                + '</details>'
                + '</article>';
        }

        function renderModules(modules) {
            var container = document.getElementById('apiModules');
            if (!modules || modules.length === 0) {
                container.innerHTML = '<div class="empty">暂无接口</div>';
                return;
            }
            container.innerHTML = modules.map(function (module) {
                return '<section class="api-module" data-module="' + CMS.escapeHtml(module.name) + '">'
                    + '<h3 class="api-module-title">' + CMS.escapeHtml(module.name)
                    + '<span class="api-module-count">' + module.endpoints.length + '</span></h3>'
                    + module.endpoints.map(endpointHtml).join('')
                    + '</section>';
            }).join('');
            applyFilter();
        }

        function applyFilter() {
            var keyword = document.getElementById('apiSearch').value.trim().toLowerCase();
            var visible = 0;
            var total = 0;
            Array.prototype.forEach.call(document.querySelectorAll('.api-endpoint'), function (row) {
                total += 1;
                var matched = !keyword || row.getAttribute('data-search').indexOf(keyword) >= 0;
                row.style.display = matched ? '' : 'none';
                if (matched) {
                    visible += 1;
                }
            });
            Array.prototype.forEach.call(document.querySelectorAll('.api-module'), function (module) {
                var hasVisible = Array.prototype.some.call(
                    module.querySelectorAll('.api-endpoint'),
                    function (row) { return row.style.display !== 'none'; });
                module.style.display = hasVisible ? '' : 'none';
            });
            var hint = document.getElementById('apiSearchHint');
            hint.textContent = keyword
                ? '匹配 ' + visible + ' / ' + total + ' 个接口'
                : '共 ' + total + ' 个接口';
        }

        function load() {
            CMS.request('/api/api-docs').then(function (data) {
                allEndpoints = data.modules || [];
                document.getElementById('apiTotal').textContent = data.total;
                document.getElementById('apiModuleCount').textContent = data.moduleCount;
                document.getElementById('apiGeneratedAt').textContent = '生成时间 ' + data.generatedAt;
                renderModules(allEndpoints);
            }).catch(function (error) {
                document.getElementById('apiModules').innerHTML =
                    '<div class="empty">接口清单加载失败：' + CMS.escapeHtml(error.message) + '</div>';
            });
        }

        document.getElementById('apiSearch').addEventListener('input', applyFilter);

        document.getElementById('copyUrlBtn').addEventListener('click', function () {
            var url = window.location.origin + CTX + '/api/api-docs/openapi.json';
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(url).then(function () {
                    CMS.toast('OpenAPI 地址已复制');
                }).catch(function () {
                    CMS.toast('复制失败，请手动选择地址', true);
                });
            } else {
                CMS.toast('当前浏览器不支持一键复制，请手动复制', true);
            }
        });

        CMS.userReady.then(load);
    })();
</script>

<%@ include file="../common/footer.jsp" %>
