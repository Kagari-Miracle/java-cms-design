# AI 交互调试记录

> 项目：企业级 CMS 内容管理系统（课程代码 1960229）
> 用途：记录 AI 参与范围、人工修改内容与修改原因，并与 git 历史互相印证
> 原则：能核实的写证据，核实不了的标「待补」，不虚构对话与数据

## 1. 记录说明

### 1.1 证据来源

| 来源 | 位置 | 能证明什么 |
| --- | --- | --- |
| 提交历史 | `git log --date=short --stat` | 时间线、每次改动的文件与规模 |
| 提交差异 | `git show <hash>` | 具体新增/修改了哪些类、页面、脚本 |
| 数据库脚本演进 | `git show <hash>:sql/cms_init.sql` | 表结构从 8 表扩到 12 表的时点 |
| 设计文档 | `docs/需求分析.md`、`docs/模块与行数预算.md` | 方案取舍、待确认事项、预算口径 |
| 代码注释 | 如 `ConfigStore`、`LocalCache` 类注释 | 实现原因与约束 |
| 测试 | `src/test/java/**`、`mvn clean test` | 改动是否被验证 |

### 1.2 证据强度标记

| 标记 | 含义 |
| --- | --- |
| A | 可直接用 git 命令或文件内容核实 |
| B | 由提交产物与文档推断，缺少当时对话原文 |
| C | 当前无材料，列入待补 |

> 说明：2026-12-01 的三次提交发生在本记录编写时的同一工作会话中，过程可直接说明（标记 A）；更早阶段缺少逐条对话导出，AI 与人工的分工只能依据提交产物与文档推断（标记 B）。

## 2. 时间线总表

| # | 日期 | 提交 | 阶段 | 主要模块 | 规模 | 证据 |
| ---: | --- | --- | --- | --- | --- | --- |
| 1 | 2026-11-27 | `8cf9035` | 阶段一 | 工程骨架、目录占位、8 表脚本、需求与预算文档 | 25 文件，+945 | A |
| 2 | 2026-11-28 | `d6ac73d` | 阶段二 | 认证、RBAC 用户/角色/权限/菜单、日志、公共设施、基础页面 | 93 文件，+7,542 | A |
| 3 | 2026-11-28 | `b3a20a6` | 阶段三 | 文章、分类后端（状态机、批量、乐观锁、逻辑删除） | 23 文件，+2,563 | A |
| 4 | 2026-11-28 | `4e6a6ef` | 阶段三 | 文章列表、文章编辑、分类树页面 | 7 文件，+1,740 | A |
| 5 | 2026-11-28 | `8f11d37` | 阶段三 | 标签、评论、附件；数据库扩到 12 表 | 50 文件，+4,254 | A |
| 6 | 2026-11-29 | `34bd8c1` | 阶段四 | 看板、本地缓存、Excel 导入导出 | 38 文件，+3,925 | A |
| 7 | 2026-11-29 | `64be50b` | 阶段四 | 定时任务、系统配置、属性文件存储 | 29 文件，+2,083 | A |
| 8 | 2026-11-30 | `fc9cedc` | 阶段四 | 接口文档、MockMvc 接口集成测试 | 28 文件，+3,369 | A |
| 9 | 2026-12-01 | `c87a521` | 阶段五 | 响应式与无障碍、部署文档 | 10 文件，+872 / −37 | A |
| 10 | 2026-12-01 | `d2b2837` | 阶段五 | 统一验收表述、清理遗留措辞 | 2 文件，+2 / −2 | A |
| 11 | 2026-12-01 | `3d3ae79` | 阶段五 | 结题报告素材、八节结构 | 1 文件，+351 | A |

合计 11 次提交。当前 `src` 物理行 25,431 行，测试 169 个。

## 3. 分阶段记录

### 3.1 阶段一：工程骨架与设计文档（2026-11-27，`8cf9035`）

**AI 参与（B）**

- 生成 Maven 骨架、分层目录与 `.gitkeep` 占位；
- 生成 `docs/需求分析.md`、`docs/模块与行数预算.md` 初稿；
- 生成 `sql/cms_init.sql` 的八表方案与种子数据骨架。

**人工修改与决策（A/B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 确定八表方案 | 课程要求先按八表落地，标签、评论、附件等表需评审后追加 | `docs/需求分析.md` 8.4 节「待扩展表（不在本阶段脚本内）」 |
| 明确行数口径待确认 | 物理行与有效行差异大，需向任课教师确认 | `docs/需求分析.md` 11 节待确认事项第 1 条 |
| 前端形态选择 JSP + JSTL | 贴合 war 部署与 SSM 课程要求 | `docs/需求分析.md` 11 节待确认事项第 3 条 |

**待补（C）**：阶段一的提示词与对话导出。

### 3.2 阶段二：认证与 RBAC（2026-11-28，`d6ac73d`）

**AI 参与（B）**

- 新增 7 个 Controller：认证、用户、角色、权限、菜单、日志、页面路由；
- 新增公共设施：`Result`、`PageResult`、`GlobalExceptionHandler`、`PermissionAspect`、`LogOperation`、`RequestLogAspect`、`LoginInterceptor`；
- 新增 6 个实体、12 个 DTO、6 个 Service 与实现；
- 新增登录、注册、用户、角色、权限、日志 7 个 JSP；
- 同批新增 9 个测试类（认证、用户、菜单、权限、密码、拦截器等）。

**人工修改与决策（B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 固定 Spring 6 适配版本 | MyBatis-Plus 3.5.9 需搭配 mybatis-spring 3.0.3，避免 Jakarta 命名空间不兼容 | `pom.xml` 版本属性；`docs/需求分析.md` 7 节技术约束 |
| 口令改为加盐哈希 | 不能存明文，也不能只做无盐摘要 | `PasswordUtil` 与 `sql/cms_init.sql` 中 `SHA2(CONCAT(salt, 明文), 256)` |
| 权限做接口层校验 | 页面隐藏按钮不能替代接口鉴权 | `PermissionAspect` + `@RequirePermission` |

**待补（C）**：本阶段对话记录、pom 版本调整前的报错截图。

### 3.3 阶段三之一：文章与分类后端（2026-11-28，`b3a20a6`）

**AI 参与（B）**

- 新增 `ArticleStatus` 状态枚举、文章与分类的 Controller/Service/ServiceImpl；
- 新增 7 个 DTO/VO，覆盖审核、批量、查询、排序、分类计数；
- 新增文章与分类 Mapper XML。

**人工修改与决策（B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 五态状态机集中校验 | 非法流转要返回 409，Controller 不写业务分支 | `ArticleStatus`、`ArticleServiceImpl` |
| 乐观锁与逻辑删除 | 并发编辑不能静默覆盖，删除要能进回收站 | 实体 `version`/`deleted` 字段；`RootConfig` 注册乐观锁插件 |
| 批量操作逐条校验 | 一条失败不能整批回滚且无明细 | `ArticleBatchDTO` 与 Service 汇总逻辑 |

### 3.4 阶段三之二：内容页面（2026-11-28，`4e6a6ef`）

**AI 参与（B）**

- 生成 `content/article/list.jsp`、`content/article/edit.jsp`、`content/category/index.jsp`；
- 增量补充 `app.css` 与 `app.js` 的文章列表、编辑器、分类树样式与脚本。

**人工修改与决策（B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 页面统一走公共请求封装 | 401 跳登录、错误提示、权限判断不能各写一套 | 三个 JSP 均调用 `CMS.request`、`CMS.toast` |
| 分类树用缩进与折叠，不用第三方组件 | 减少前端依赖，保持 JSP 一致风格 | `category/index.jsp` 内 `renderRows` |

### 3.5 阶段三之三：标签、评论、附件与扩表（2026-11-28，`8f11d37`）

**AI 参与（B）**

- 新增标签、评论、附件三套 Controller/Service/实现、DTO/VO 与 5 个 Mapper XML；
- 新增三个页面：`content/tag/index.jsp`、`content/comment/index.jsp`、`content/attachment/index.jsp`；
- 同批修改 `sql/cms_init.sql`，增加标签、文章标签、评论、附件四张表。

**人工修改与决策（A）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 数据库从 8 表扩到 12 表 | 八表无法承载标签、评论、附件 | `git show 8f11d37:sql/cms_init.sql` 可见 `CREATE TABLE` 从 8 个变为 12 个；`docs/模块与行数预算.md` 风险表已预判 |
| 附件落盘目录移出 webapps | 避免上传文件被 URL 直接访问 | `AttachmentServiceImpl` 默认 `${user.home}/cms-uploads` |
| 上传白名单与 UUID 重命名 | 防止伪造扩展名与重名覆盖 | `AttachmentServiceImpl` 白名单校验与 `UUID` 命名 |

### 3.6 阶段四之一：看板、缓存与 Excel（2026-11-29，`34bd8c1`）

**AI 参与（B）**

- 新增看板、缓存、Excel 三个 Controller 与对应 Service；
- 新增 `LocalCache`、`CmsCacheManager`，提供命中率、回源、淘汰指标；
- 新增自研 `SimpleXlsxReader`、`SimpleXlsxWriter`；
- 新增 9 个 VO 与 4 个测试类。

**人工修改与决策（A/B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 不引入 Apache POI，自研轻量 XLSX | 只处理简单表格，减少依赖体积 | `pom.xml` 无 POI；`excel` 包仅有自研读写类 |
| 缓存按命名空间隔离 | 写操作只失效相关数据，避免全量清空 | `CmsCacheManager`、`LocalCache` 类注释 |
| 看板缓存 60 秒 | 兼顾首屏性能与数据新鲜度 | `DashboardServiceImpl` 与页面提示文案 |

### 3.7 阶段四之二：定时任务与系统配置（2026-11-29，`64be50b`）

**AI 参与（B）**

- 新增 `JobTaskService`、`SystemConfigService`、`ConfigStore`、`ScheduledJobTasks`；
- 新增任务页与配置页；
- 新增 3 个测试类。

**人工修改与决策（A）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 配置写 war 外目录 | 重新部署 war 不能丢配置 | `ConfigStore` 类注释：优先 `${catalina.base}/cms-config` |
| 先写临时文件再原子替换 | 防止写盘中断导致配置文件损坏 | `ConfigStore.persist()` 使用临时文件与 `ATOMIC_MOVE` |
| 定时任务线程池设为 2 | 预热与清理同时触发时不排队 | `RootConfig.taskScheduler()` 注释 |

### 3.8 阶段四之三：接口文档与接口测试（2026-11-30，`fc9cedc`）

**AI 参与（B）**

- 新增 `ApiDocCatalog`、`OpenApiDocumentBuilder`、`ApiDocController`、`ApiDocService`；
- 新增接口文档页，支持搜索与 OpenAPI 3.0.3 导出；
- 新增 14 个 MockMvc 接口测试类，覆盖全部 Controller。

**人工修改与决策（B）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 接口契约用 MockMvc 固化 | 统一返回结构、状态码、权限码需要可重复验证 | `src/test/java/com/example/cms/controller/**` |
| 文档增加权限码扩展字段 | 前端与联调需要知道每个接口的最小权限 | `x-cms-permission`，见 `docs/接口文档.md` |

### 3.9 阶段五：响应式、无障碍与交付文档（2026-12-01，`c87a521`）

**AI 参与（A）**

本阶段的改动在本工作会话内完成，过程可直接核对：

| 改动 | 文件 | 说明 |
| --- | --- | --- |
| 三档响应式断点、抽屉侧栏、表格横向滚动、表单单列 | `src/main/webapp/static/css/app.css` | 新增约 350 行样式 |
| 跳转链接、菜单按钮、地标与 `aria` | `views/common/head.jsp`、`views/common/sidebar.jsp` | 侧栏增加 `id`、`aria-label`、`aria-expanded` |
| 弹窗焦点循环、Esc 关闭、抽屉开合、菜单 `aria-current` | `static/js/app.js` | 公共脚本新增约 220 行 |
| 图表与分类树可读标签 | `views/dashboard/index.jsp`、`views/content/category/index.jsp` | 柱状图、环形图、横向条、树节点补 `aria` |
| 登录注册补 `autocomplete`、`required` | `views/auth/login.jsp`、`views/auth/register.jsp` | 键盘与密码管理器可用 |
| 部署文档 | `docs/部署文档.md` | 环境、建库、配置、部署、验证、排障、回滚 |

**人工修改与决策（A）**

| 改动 | 原因 | 证据 |
| --- | --- | --- |
| 交付物只保留评分表实际要求的内容 | 评分表未要求额外的过程材料，避免交付物与要求不一致 | 该提交曾包含过程材料，后改写为 `c87a521` 并移除；本地 `git reflog` 可查改写前哈希 `a0265f4` |
| 过程材料转为结题报告素材 | 报告要求八个小节，素材需按报告结构组织 | 见 `3d3ae79` |
| 统一验收表述 | 文档中旧的表述与评分表不符 | 见 `d2b2837`，改动 `docs/需求分析.md` 与 `LocalCache.java` 注释 |

**待补（C）**：本阶段 AI 对话原文与逐条提示词。

### 3.10 阶段五收尾：措辞清理与结题报告素材（2026-12-01）

| 提交 | AI 参与 | 人工改动 | 原因 | 证据 |
| --- | --- | --- | --- | --- |
| `d2b2837` | 执行文字替换 | 指定替换目标与范围 | 评分表无该环节要求，统一为「验收形式」 | `git show d2b2837` |
| `3d3ae79` | 按八节结构重组素材，标注待补 | 要求删除旧框架、只保留报告可用内容 | 结题报告需要八个小节 | `git show 3d3ae79 --stat` |

## 4. 人工修改痕迹索引

| # | 人工介入点 | 体现位置 | 可核实方式 |
| ---: | --- | --- | --- |
| 1 | 八表方案与扩表决策 | `sql/cms_init.sql`、`docs/需求分析.md` 8.4 | `git show 8f11d37:sql/cms_init.sql` 对比 `8cf9035` |
| 2 | 行数口径与预算控制 | `docs/模块与行数预算.md` | 文档第 2、8、9 节 |
| 3 | 权限双层校验 | `PermissionAspect`、`@RequirePermission` | `git show d6ac73d` |
| 4 | 状态机与乐观锁 | `ArticleStatus`、`sys_article.version` | `git show b3a20a6` |
| 5 | 配置文件原子写 | `ConfigStore.persist()` | 代码与注释 |
| 6 | 附件目录与白名单 | `AttachmentServiceImpl` | 代码与默认路径 |
| 7 | 交付物与评分表对齐 | `c87a521`、`d2b2837` | `git log`、`git show` |
| 8 | 结题报告八节结构 | `docs/结题报告素材.md` | `git show 3d3ae79` |

## 5. 可复现的核查命令

```bash
# 时间线
git log --date=short --pretty=format:'%h|%ad|%s' --stat

# 单次提交的全部改动
git show --stat c87a521
git show d6ac73d -- src/main/java/com/example/cms/aspect

# 表结构演进（8 表 → 12 表）
git show 8cf9035:sql/cms_init.sql | grep -c "CREATE TABLE"
git show 8f11d37:sql/cms_init.sql | grep -c "CREATE TABLE"

# 测试与代码规模
mvn clean test
find src -name "*.java" -o -name "*.jsp" -o -name "*.css" -o -name "*.js" -o -name "*.xml" | xargs wc -l

# 提交改写记录（本地）
git reflog | grep a0265f4
```

## 6. 还缺的截图清单

| # | 截图内容 | 对应模块 | 用途 | 建议文件名 |
| ---: | --- | --- | --- | --- |
| 1 | AI 对话窗口：阶段一需求拆解与表设计 | 全流程 | 证明 AI 参与起点 | `01-需求拆解.png` |
| 2 | AI 对话窗口：状态机与权限方案讨论 | 文章、RBAC | 证明关键方案有 AI 参与 | `02-状态机与权限.png` |
| 3 | AI 对话窗口：前端响应式与无障碍改造 | 前端公共 | 对应 `c87a521` | `03-响应式改造.png` |
| 4 | AI 生成后被人工修改的 diff（IDE 对比视图） | 文章、附件、配置 | 证明人工校验痕迹 | `04-人工修改diff.png` |
| 5 | `git log --stat` 终端输出 | 全流程 | 与本文时间线互相印证 | `05-提交历史.png` |
| 6 | `mvn clean test` 结果（169 用例全绿） | 测试 | 证明改动经过验证 | `06-测试结果.png` |
| 7 | 文章状态流转操作前后对比（草稿→待审→发布→下架→回收站） | 文章管理 | 证明状态机真实可用 | `07-文章状态流转.png` |
| 8 | `admin` 与 `viewer` 菜单/403 对比 | RBAC | 证明权限即时生效 | `08-权限对比-admin.png`、`08-权限对比-viewer.png`、`08-权限对比-viewer菜单.png` |
| 9 | 看板概览、趋势、状态占比、Top10 | 数据看板 | 证明统计功能 | `09-数据看板.png` |
| 10 | 附件上传成功页与落盘目录（日期分层、UUID 文件名） | 附件管理 | 证明上传策略 | `10-附件落盘.png`（页面部分；目录树需另截） |
| 11 | Excel 导入错误报告（含行号与原因） | Excel | 证明逐行校验 | `11-Excel导入错误.png` |
| 12 | 定时任务页：三个任务与最近执行记录 | 定时任务 | 证明任务可观测 | `12-定时任务.png` |
| 13 | 系统配置页与 `cms-config.properties` 文件路径 | 系统配置 | 证明配置落 war 外 | `13-配置落盘.png` |
| 14 | 接口文档页搜索与 OpenAPI 导入 Apifox | 接口文档 | 证明接口交付 | `14-接口文档.png` |
| 15 | 375px 窄屏侧栏抽屉、Tab 焦点框、Esc 关闭弹窗 | 前端公共 | 对应无障碍改造 | `15-响应式无障碍.png`、`15-焦点框.png`、`15-Esc关闭抽屉.png` |
| 16 | Tomcat 启动日志与登录成功页 | 部署 | 证明 war 可启动 | `16-登录页.png`（启动日志需另截） |

截图保存建议：统一放在 `docs/screenshots/`，文件名与上表一致；若仓库不便存图，可放在报告附录并注明对应提交。

## 7. 待补与风险说明

| 项 | 状态 | 说明 |
| --- | --- | --- |
| 阶段一至四的 AI 对话原文 | 待补 | 当前仅有提交与文档，无法还原逐条提示词 |
| 每阶段提示词清单 | 待补 | 建议按「阶段—目标—产出文件」整理 |
| 人工修改前后对比截图 | 待补 | 见第 6 节第 4 项 |
| 性能实测数据 | 待补 | 预算文档要求的前后对比尚未采集 |
| 文档版本号 | 待补 | `docs/需求分析.md` 仍为 v0.1，未随阶段更新，验收前应统一 |

> 说明：本文不把「推断」写成「事实」。标记 B 的条目用于说明分工，若需要更强的过程证据，请按第 6 节补齐截图与对话导出。
