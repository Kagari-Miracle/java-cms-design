package com.example.cms.apidoc;

import com.example.cms.vo.ApiEndpointVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 接口清单目录。
 * <p>
 * 以代码方式集中维护全部 REST 接口的模块、方法与权限码，页面展示与
 * OpenAPI 文档生成都读取这里，保证交付文档与实际实现同源。
 * 新增控制器接口时需同步在此登记。
 */
@Component
public class ApiDocCatalog {

    private final List<ApiEndpointVO> endpoints;

    public ApiDocCatalog() {
        this.endpoints = Collections.unmodifiableList(build());
    }

    public List<ApiEndpointVO> list() {
        return endpoints;
    }

    private static List<ApiEndpointVO> build() {
        List<ApiEndpointVO> list = new ArrayList<>();

        list.add(e("认证", "用户注册", "POST", "/api/auth/register").open()
                .description("公开接口。校验用户名唯一与两次密码一致，注册成功后默认分配只读访客角色。")
                .json("{\"username\":\"newuser\",\"nickname\":\"新用户\",\"password\":\"New@2026\",\"confirmPassword\":\"New@2026\",\"email\":\"new@example.com\"}"));
        list.add(e("认证", "用户登录", "POST", "/api/auth/login").open()
                .description("公开接口。校验账号密码与启用状态，成功后写入会话 loginUser，并记录登录日志。")
                .json("{\"username\":\"admin\",\"password\":\"Admin@2026\"}"));
        list.add(e("认证", "退出登录", "POST", "/api/auth/logout")
                .description("销毁当前会话并清理登录态。")
                .json("{}"));
        list.add(e("认证", "当前登录用户", "GET", "/api/auth/me")
                .description("返回会话中的用户、角色编码与权限码集合，前端据此渲染菜单与按钮。"));

        list.add(e("用户管理", "用户分页", "GET", "/api/users").permission("user:query")
                .description("按关键字与状态分页查询用户，结果包含角色名称。")
                .query("keyword", "string", false, "用户名或昵称关键字")
                .query("status", "integer", false, "状态：1 启用，0 停用")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10，上限 100"));
        list.add(e("用户管理", "用户详情", "GET", "/api/users/{id}").permission("user:query")
                .description("查询单个用户及其角色。")
                .pathParam("id", "integer", "用户主键"));
        list.add(e("用户管理", "新增用户", "POST", "/api/users").permission("user:add")
                .description("新增用户，密码使用 SHA-256 加盐存储，可同时分配角色。")
                .json("{\"username\":\"editor2\",\"nickname\":\"内容编辑\",\"password\":\"Editor@2026\",\"email\":\"editor2@example.com\",\"phone\":\"13800138000\",\"status\":1,\"roleIds\":[2]}"));
        list.add(e("用户管理", "编辑用户", "PUT", "/api/users").permission("user:edit")
                .description("编辑用户资料与角色；修改密码请使用重置密码接口。")
                .json("{\"id\":2,\"username\":\"editor\",\"nickname\":\"内容编辑\",\"email\":\"editor@example.com\",\"phone\":\"13800138000\",\"status\":1,\"roleIds\":[2]}"));
        list.add(e("用户管理", "删除用户", "DELETE", "/api/users/{id}").permission("user:delete")
                .description("逻辑删除用户，同时改写用户名释放唯一索引；不允许删除自己。")
                .pathParam("id", "integer", "用户主键"));
        list.add(e("用户管理", "重置密码", "PUT", "/api/users/{id}/password").permission("user:resetPwd")
                .description("管理员重置指定用户密码。")
                .pathParam("id", "integer", "用户主键")
                .json("{\"newPassword\":\"Reset@2026\"}"));
        list.add(e("用户管理", "用户角色 ID", "GET", "/api/users/{id}/roles").permission("user:query")
                .description("返回用户已分配的角色主键，供授权弹窗回填。")
                .pathParam("id", "integer", "用户主键"));
        list.add(e("用户管理", "分配角色", "PUT", "/api/users/{id}/roles").permission("user:assignRole")
                .description("整体覆盖用户角色，保存后重新计算会话权限。")
                .pathParam("id", "integer", "用户主键")
                .json("{\"roleIds\":[2,3]}"));

        list.add(e("角色管理", "角色列表", "GET", "/api/roles").permission("role:query")
                .description("返回全部启用角色，按排序号升序。"));
        list.add(e("角色管理", "角色选项", "GET", "/api/roles/options")
                .description("登录即可访问，供用户分配角色下拉框使用。"));
        list.add(e("角色管理", "角色详情", "GET", "/api/roles/{id}").permission("role:query")
                .description("查询单个角色。")
                .pathParam("id", "integer", "角色主键"));
        list.add(e("角色管理", "新增角色", "POST", "/api/roles").permission("role:add")
                .description("角色编码需为大写字母、数字与下划线组合，且全局唯一。")
                .json("{\"roleCode\":\"AUDITOR\",\"roleName\":\"审核员\",\"description\":\"负责文章与评论审核\",\"sort\":2,\"status\":1}"));
        list.add(e("角色管理", "编辑角色", "PUT", "/api/roles").permission("role:edit")
                .description("编辑角色基础信息。")
                .json("{\"id\":3,\"roleCode\":\"AUDITOR\",\"roleName\":\"审核员\",\"description\":\"内容审核\",\"sort\":2,\"status\":1}"));
        list.add(e("角色管理", "删除角色", "DELETE", "/api/roles/{id}").permission("role:delete")
                .description("存在用户引用时拒绝删除。")
                .pathParam("id", "integer", "角色主键"));
        list.add(e("角色管理", "角色权限 ID", "GET", "/api/roles/{id}/permissions").permission("role:query")
                .description("返回角色已授权的权限主键，供权限树回填。")
                .pathParam("id", "integer", "角色主键"));
        list.add(e("角色管理", "分配权限", "PUT", "/api/roles/{id}/permissions").permission("role:assignPerm")
                .description("整体覆盖角色权限，保存后清理菜单缓存，授权即时生效。")
                .pathParam("id", "integer", "角色主键")
                .json("{\"permissionIds\":[1,2,100,101,102]}"));

        list.add(e("权限管理", "权限列表", "GET", "/api/permissions").permission("permission:query")
                .description("返回全部权限节点（平铺）。"));
        list.add(e("权限管理", "权限树", "GET", "/api/permissions/tree").permission("permission:query")
                .description("按父子关系组装权限树，供角色授权使用。"));
        list.add(e("权限管理", "权限详情", "GET", "/api/permissions/{id}").permission("permission:query")
                .description("查询单个权限节点。")
                .pathParam("id", "integer", "权限主键"));
        list.add(e("权限管理", "新增权限", "POST", "/api/permissions").permission("permission:add")
                .description("权限类型：1 目录，2 菜单，3 按钮/接口。")
                .json("{\"parentId\":10,\"permCode\":\"article:export\",\"permName\":\"导出文章\",\"permType\":3,\"path\":\"/api/excel/articles/export\",\"httpMethod\":\"GET\",\"sort\":10,\"visible\":1,\"status\":1}"));
        list.add(e("权限管理", "编辑权限", "PUT", "/api/permissions").permission("permission:edit")
                .description("编辑权限节点；父级不能选择自身或后代。")
                .json("{\"id\":100,\"parentId\":11,\"permCode\":\"article:query\",\"permName\":\"查询文章\",\"permType\":3,\"path\":\"/api/articles\",\"httpMethod\":\"GET\",\"sort\":1,\"visible\":1,\"status\":1}"));
        list.add(e("权限管理", "删除权限", "DELETE", "/api/permissions/{id}").permission("permission:delete")
                .description("存在子节点或角色引用时拒绝删除。")
                .pathParam("id", "integer", "权限主键"));

        list.add(e("菜单", "当前用户菜单树", "GET", "/api/menus/current")
                .description("按当前登录用户的权限过滤可见菜单，返回树形结构，前端据此渲染侧边栏。"));

        list.add(e("文章管理", "文章分页", "GET", "/api/articles").permission("article:query")
                .description("支持关键字、分类（可含子分类）、标签、状态、作者、置顶与时间范围筛选。")
                .query("keyword", "string", false, "标题或摘要关键字")
                .query("categoryId", "integer", false, "分类主键")
                .query("includeChildren", "boolean", false, "是否包含子分类文章")
                .query("tagId", "integer", false, "标签主键")
                .query("status", "integer", false, "状态：0 草稿 1 待审核 2 已发布 3 已下架 4 已驳回")
                .query("authorId", "integer", false, "作者主键")
                .query("isTop", "integer", false, "置顶标记：1 置顶")
                .query("startTime", "string", false, "创建时间起，格式 yyyy-MM-dd HH:mm:ss")
                .query("endTime", "string", false, "创建时间止")
                .query("sortBy", "string", false, "排序字段，默认 createTime")
                .query("sortOrder", "string", false, "asc 或 desc，默认 desc")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10")
                .description("返回值含状态、分类名、作者名、标签与评论数。"));
        list.add(e("文章管理", "文章详情", "GET", "/api/articles/{id}").permission("article:query")
                .description("返回正文、标签与版本号，用于编辑回填。")
                .pathParam("id", "integer", "文章主键"));
        list.add(e("文章管理", "新增文章", "POST", "/api/articles").permission("article:add")
                .description("新增文章，初始状态为草稿，作者取当前登录人。")
                .json("{\"title\":\"Spring 6 全注解整合实践\",\"summary\":\"从零搭建 SSM 工程\",\"content\":\"正文内容……\",\"cover\":\"\",\"categoryId\":1,\"isTop\":0,\"tagIds\":[1,2]}"));
        list.add(e("文章管理", "编辑文章", "PUT", "/api/articles").permission("article:edit")
                .description("使用 version 做乐观锁；非管理员仅能编辑本人文章。")
                .json("{\"id\":1,\"title\":\"Spring 6 全注解整合实践（修订）\",\"summary\":\"补充事务与异常处理\",\"content\":\"正文内容……\",\"categoryId\":1,\"isTop\":0,\"tagIds\":[1],\"version\":0}"));
        list.add(e("文章管理", "提交审核", "PUT", "/api/articles/{id}/submit").permission("article:edit")
                .description("草稿、已下架或已驳回状态可提交审核。")
                .pathParam("id", "integer", "文章主键"));
        list.add(e("文章管理", "批量发布", "PUT", "/api/articles/batch/publish").permission("article:publish")
                .description("仅待审核文章可发布，单次最多 100 篇。")
                .json("{\"ids\":[1,2,3]}"));
        list.add(e("文章管理", "批量下架", "PUT", "/api/articles/batch/offline").permission("article:offline")
                .description("仅已发布文章可下架，单次最多 100 篇。")
                .json("{\"ids\":[1,2]}"));
        list.add(e("文章管理", "审核文章", "PUT", "/api/articles/{id}/audit").permission("article:audit")
                .description("待审核文章审核通过或驳回；驳回必须填写审核意见。")
                .pathParam("id", "integer", "文章主键")
                .json("{\"approved\":true,\"remark\":\"内容完整，准予发布\",\"version\":0}"));
        list.add(e("文章管理", "删除文章", "DELETE", "/api/articles/{id}").permission("article:delete")
                .description("逻辑删除；已发布与待审核文章需先下架或完成审核。")
                .pathParam("id", "integer", "文章主键"));

        list.add(e("分类管理", "分类树", "GET", "/api/categories").permission("category:query")
                .description("一次查询后在内存组装多级树，节点带直接文章数。")
                .query("status", "integer", false, "状态筛选：1 启用，0 停用"));
        list.add(e("分类管理", "分类详情", "GET", "/api/categories/{id}").permission("category:query")
                .description("查询单个分类，供编辑回填。")
                .pathParam("id", "integer", "分类主键"));
        list.add(e("分类管理", "新增分类", "POST", "/api/categories").permission("category:add")
                .description("同层名称唯一，父级为空表示一级分类。")
                .json("{\"parentId\":0,\"name\":\"后端开发\",\"description\":\"Java 与数据库\",\"sort\":1,\"status\":1}"));
        list.add(e("分类管理", "编辑分类", "PUT", "/api/categories").permission("category:edit")
                .description("使用 version 做乐观锁，禁止把父级设为自身或后代。")
                .json("{\"id\":2,\"parentId\":0,\"name\":\"后端开发\",\"description\":\"Java、Spring 与数据库\",\"sort\":1,\"status\":1,\"version\":0}"));
        list.add(e("分类管理", "切换分类状态", "PUT", "/api/categories/{id}/status").permission("category:edit")
                .description("停用前要求子分类全部停用，避免树上出现悬挂节点。")
                .pathParam("id", "integer", "分类主键")
                .query("status", "integer", true, "1 启用，0 停用"));
        list.add(e("分类管理", "分类排序", "PUT", "/api/categories/sort").permission("category:sort")
                .description("整体提交同层排序号，生成新的 sort 值。")
                .json("[{\"id\":1,\"sort\":10},{\"id\":2,\"sort\":20},{\"id\":3,\"sort\":30}]"));
        list.add(e("分类管理", "删除分类", "DELETE", "/api/categories/{id}").permission("category:delete")
                .description("存在子分类或文章引用时拒绝删除。")
                .pathParam("id", "integer", "分类主键"));

        list.add(e("标签管理", "标签分页", "GET", "/api/tags").permission("tag:query")
                .description("分页返回标签及文章使用数。")
                .query("keyword", "string", false, "标签名称关键字")
                .query("status", "integer", false, "状态：1 启用")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));
        list.add(e("标签管理", "标签选项", "GET", "/api/tags/options").permission("tag:query")
                .description("返回启用中的标签，供文章编辑多选。"));
        list.add(e("标签管理", "标签下的文章", "GET", "/api/tags/{id}/articles").permission("tag:query")
                .description("按标签分页查询文章。")
                .pathParam("id", "integer", "标签主键")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));
        list.add(e("标签管理", "新增标签", "POST", "/api/tags").permission("tag:add")
                .description("标签名称全局唯一。")
                .json("{\"name\":\"Spring\",\"color\":\"#2d9d63\",\"description\":\"Spring 框架相关\",\"sort\":0,\"status\":1}"));
        list.add(e("标签管理", "编辑标签", "PUT", "/api/tags").permission("tag:edit")
                .description("使用 version 做乐观锁。")
                .json("{\"id\":1,\"name\":\"Spring\",\"color\":\"#2d9d63\",\"description\":\"Spring 与 Spring MVC\",\"sort\":0,\"status\":1,\"version\":0}"));
        list.add(e("标签管理", "合并标签", "PUT", "/api/tags/{id}/merge").permission("tag:merge")
                .description("把源标签的文章关联迁移到目标标签，再逻辑删除源标签。")
                .pathParam("id", "integer", "源标签主键")
                .json("{\"targetId\":2}"));
        list.add(e("标签管理", "删除标签", "DELETE", "/api/tags/{id}").permission("tag:delete")
                .description("仍被文章使用时拒绝删除，提示先合并。")
                .pathParam("id", "integer", "标签主键"));

        list.add(e("评论管理", "评论分页", "GET", "/api/comments").permission("comment:query")
                .description("支持按文章、审核状态与内容关键字筛选。")
                .query("articleId", "integer", false, "文章主键")
                .query("keyword", "string", false, "评论内容关键字")
                .query("status", "integer", false, "状态：0 待审核 1 已通过 2 已拒绝")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));
        list.add(e("评论管理", "发表评论", "POST", "/api/comments").permission("comment:add")
                .description("新评论默认待审核；parentId 非空表示回复。")
                .json("{\"articleId\":1,\"parentId\":null,\"content\":\"写得很清楚，受益了。\"}"));
        list.add(e("评论管理", "审核评论", "PUT", "/api/comments/{id}/audit").permission("comment:audit")
                .description("通过或拒绝评论；拒绝必须填写原因。")
                .pathParam("id", "integer", "评论主键")
                .json("{\"approved\":true,\"remark\":\"内容合规\"}"));
        list.add(e("评论管理", "删除评论", "DELETE", "/api/comments/{id}").permission("comment:delete")
                .description("存在回复时拒绝删除；删除后同步文章评论数。")
                .pathParam("id", "integer", "评论主键"));

        list.add(e("附件管理", "附件分页", "GET", "/api/attachments").permission("attachment:query")
                .description("按所属文章与文件名关键字筛选。")
                .query("articleId", "integer", false, "文章主键")
                .query("keyword", "string", false, "原始文件名关键字")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));
        list.add(e("附件管理", "上传附件", "POST", "/api/attachments").permission("attachment:upload")
                .description("multipart 上传，校验扩展名白名单与大小上限，UUID 重命名并按日期分目录。")
                .multipart("file=@demo.png; articleId=1"));
        list.add(e("附件管理", "下载附件", "GET", "/api/attachments/{id}/download").permission("attachment:download")
                .description("流式返回文件；非管理员只能下载自己文章下的附件。")
                .pathParam("id", "integer", "附件主键"));
        list.add(e("附件管理", "删除附件", "DELETE", "/api/attachments/{id}").permission("attachment:delete")
                .description("逻辑删除记录并尽量清理磁盘文件。")
                .pathParam("id", "integer", "附件主键"));

        list.add(e("日志中心", "操作日志分页", "GET", "/api/logs/operation").permission("log:operation:query")
                .description("按关键字、时间范围分页查询操作日志，返回耗时与结果码。")
                .query("keyword", "string", false, "模块、操作或用户名关键字")
                .query("startTime", "string", false, "开始时间，格式 yyyy-MM-dd HH:mm:ss")
                .query("endTime", "string", false, "结束时间")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));
        list.add(e("日志中心", "登录日志分页", "GET", "/api/logs/login").permission("log:login:query")
                .description("查询登录成功与失败记录，含 IP、UA 与失败原因。")
                .query("keyword", "string", false, "用户名或 IP 关键字")
                .query("startTime", "string", false, "开始时间")
                .query("endTime", "string", false, "结束时间")
                .query("pageNum", "integer", false, "页码，默认 1")
                .query("pageSize", "integer", false, "每页条数，默认 10"));

        list.add(e("数据看板", "概览卡片", "GET", "/api/dashboard/overview").permission("dashboard:view")
                .description("文章、评论、用户与今日新增等概览指标，缓存 60 秒。"));
        list.add(e("数据看板", "30 天趋势", "GET", "/api/dashboard/trend").permission("stats:view")
                .description("按天统计新建与发布文章数。")
                .query("days", "integer", false, "统计天数，默认 30，范围 7-90"));
        list.add(e("数据看板", "分类文章分布", "GET", "/api/dashboard/categories").permission("stats:view")
                .description("按分类统计已发布文章占比。"));
        list.add(e("数据看板", "浏览量排行", "GET", "/api/dashboard/top").permission("stats:view")
                .description("已发布文章按浏览量倒序。")
                .query("limit", "integer", false, "返回条数，默认 10"));
        list.add(e("数据看板", "首屏聚合", "GET", "/api/dashboard/all").permission("stats:view")
                .description("一次返回概览、趋势、分类分布与排行榜，减少首屏请求数。")
                .query("days", "integer", false, "趋势天数，默认 30")
                .query("limit", "integer", false, "排行条数，默认 10"));

        list.add(e("缓存管理", "缓存指标", "GET", "/api/cache/stats").permission("cache:clear")
                .description("各命名空间的条目数、命中率、回源与淘汰次数。"));
        list.add(e("缓存管理", "清理全部缓存", "POST", "/api/cache/clear").permission("cache:clear")
                .description("清空菜单树、分类树、配置与看板缓存，下次访问回源重建。")
                .json("{}"));

        list.add(e("Excel 导入导出", "文章导入模板", "GET", "/api/excel/articles/template").permission("article:import")
                .description("下载仅含表头的 xlsx 模板，供批量导入使用。"));
        list.add(e("Excel 导入导出", "导出文章", "GET", "/api/excel/articles/export").permission("article:export")
                .description("按列表筛选条件导出 xlsx 文件流。")
                .query("keyword", "string", false, "标题关键字")
                .query("status", "integer", false, "文章状态")
                .query("categoryId", "integer", false, "分类主键"));
        list.add(e("Excel 导入导出", "导入文章", "POST", "/api/excel/articles/import").permission("article:import")
                .description("整批校验后入库，任意行不合法则全部不导入，并返回逐行错误。")
                .multipart("file=@articles.xlsx"));
        list.add(e("Excel 导入导出", "导出操作日志", "GET", "/api/excel/logs/operation/export").permission("log:operation:export")
                .description("按日志查询条件导出操作日志 xlsx。")
                .query("keyword", "string", false, "关键字")
                .query("startTime", "string", false, "开始时间")
                .query("endTime", "string", false, "结束时间"));
        list.add(e("Excel 导入导出", "导出登录日志", "GET", "/api/excel/logs/login/export").permission("log:login:export")
                .description("按日志查询条件导出登录日志 xlsx。")
                .query("keyword", "string", false, "关键字")
                .query("startTime", "string", false, "开始时间")
                .query("endTime", "string", false, "结束时间"));

        list.add(e("定时任务", "任务列表", "GET", "/api/jobs").permission("job:query")
                .description("返回任务周期、启停状态、最近执行时间与成功失败次数。"));
        list.add(e("定时任务", "启停任务", "PUT", "/api/jobs/{id}/status").permission("job:edit")
                .description("任务 ID：dashboardCacheWarmup、logCleanup、pendingArticleScan。")
                .pathParam("id", "string", "任务标识")
                .json("{\"enabled\":false}"));
        list.add(e("定时任务", "手动执行", "POST", "/api/jobs/{id}/run").permission("job:run")
                .description("立即执行一次，不受启停状态限制，同一任务不允许并发执行。")
                .pathParam("id", "string", "任务标识"));

        list.add(e("系统配置", "配置分组查询", "GET", "/api/configs").permission("config:query")
                .description("按分组返回配置项；敏感项脱敏展示。")
                .query("group", "string", false, "配置分组，留空返回全部分组"));
        list.add(e("系统配置", "批量保存配置", "PUT", "/api/configs").permission("config:edit")
                .description("写入 war 外属性文件，保存后立即刷新配置缓存。")
                .json("{\"items\":[{\"key\":\"site.name\",\"value\":\"CMS 内容管理系统\"},{\"key\":\"site.icp\",\"value\":\"京ICP备00000000号\"}]}"));

        list.add(e("接口文档", "接口清单", "GET", "/api/api-docs")
                .description("返回本文档页面使用的接口清单、模块分组与总数，登录即可访问。"));
        list.add(e("接口文档", "OpenAPI 文档", "GET", "/api/api-docs/openapi.json")
                .description("输出 OpenAPI 3.0.3 JSON，可直接在 Apifox / Postman 中通过 URL 导入。"));

        return list;
    }

    private static ApiEndpointVO e(String module, String name, String method, String path) {
        return new ApiEndpointVO(module, name, method, path);
    }
}
