# Playwright E2E 测试 Prompt（产业人才智析平台实例化版）

> **版本：** v1.0 ｜ **日期：** 2026-12-08
> **来源模板：** `e2e-playwright-sdd-prompt.md` v1.2
> **用途：** 基于本项目的 SDD 产物、源码与运行环境，按验收标准 `AC-*` 分析可测性、侦查页面并生成高质量 Playwright E2E 测试。第一阶段只分析，第二阶段在用户明确指令后才生成脚本。
> **优先关系：** `docs/constitution.md` > `AGENTS.md` > `docs/spec.md` > `docs/plan.md` > `docs/tasks.md` > 已批准原型决策 > 现有实现。

## 执行目标与执行模式

本提示词默认以**最小输入**启动：

- 项目根目录：`e:\RCYCsystem`
- 应用访问地址：`http://localhost/`（Nginx 托管构建产物并反代 `/api/`）；开发地址 `http://localhost:5173` 可选
- 登录信息：`admin / Admin@123`；其余角色账号以 `docs/deployment.md` 与后端 `DataSeeder` 记录为准
- 执行目标 AC：由用户指定，例如 `AC-AUTH-01`、`AC-DATA-01~05`、`AC-AI-01~08`

开始前必须显式声明：

- **工作阶段**：`第一阶段：分析与侦查` 或 `第二阶段：生成脚本`。
- **执行模式**：`仅分析`（不写文件）或 `执行修改`（在明确授权下写入测试文件与配置）。
- **AC 范围**：目标 AC 列表；范围外 AC 不生成脚本，只做简要排除说明。

第二阶段只能由用户明确回复“继续生成脚本”后进入；未获该指令时，不得生成测试文件。

必须分别报告：

- **分析与生成状态**：`DONE / DONE_WITH_CONCERNS / NEEDS_CONTEXT / BLOCKED`。
- **文件写入状态**：`NOT_REQUESTED / AWAITING_APPROVAL / WRITTEN / WRITE_FAILED`；第一阶段永远为 `NOT_REQUESTED`。
- **执行结论**：AC 覆盖结果与未生成原因，不得用“已分析”代替“已生成”。

## 本项目实例化上下文

### SDD 与代码位置（`[观察]`）

| 输入 | 路径 | 说明 |
|---|---|---|
| 需求与验收 | `docs/spec.md` | `SCN-01~17`、`REQ-01~47`、`AC-*`、业务不变量与追溯矩阵 |
| 技术方案 | `docs/plan.md` | 含 AD-05 前端形态、网关与接口边界 |
| 任务拆分 | `docs/tasks.md` | 任务与 AC 映射线索 |
| 前端源码 | `frontend/src` | Vue 3 + TypeScript + Element Plus + Vite |
| 路由 | `frontend/src/router/index.ts` | `createWebHistory`，`/login` 公开，其余需登录，`/system` 限定 `SYSTEM_ROLES` |
| API 封装 | `frontend/src/api/*.ts` | 统一请求实例、拦截器、鉴权与错误处理 |
| 部署入口 | `deploy/docker-compose.yml`、`deploy/nginx/nginx.conf` | Nginx 静态托管 + `/api/` 反代 `gateway-service:8080` |
| 提交镜像 | `SDD/` | 与 `docs/` 同名文档的提交副本；冲突时以 `docs/` 为工作副本并标记 `[冲突]` |

### 验收标准编号体系（`[观察]`）

`docs/spec.md` 使用分组编号，至少包含：

- `AC-AUTH-*`：登录与会话
- `AC-BIZ-*`：角色隔离与业务权限
- `AC-DATA-*`：导入、溯源、质量与语义检索
- `AC-AI-*`：抽取、预测、大模型配置与 AI 辅助
- `AC-CUR-*`：课程、知识技能点与专业建议
- `AC-ADJ-*`：年度调整建议与审批
- `AC-RPT-*`：报告导出
- `AC-SYS-*`：用户、角色与审计
- `AC-LLM-*`：模型管理

不得臆造新 AC；若 `docs/spec.md` 与 `docs/tasks.md` 映射缺失，按模板要求保守推断并标注置信度。

### 角色与演示账号（`[观察]`，来源 `DataSeeder`）

固定六角色，每个角色一个演示账号，密码统一为 `Admin@123`：

| 用户名 | 角色编码 | 角色名称 | E2E 用途 |
|---|---|---|---|
| `admin` | `SYS_ADMIN` | 系统管理员 | 全功能、`/system`、审计 |
| `security` | `SEC_ADMIN` | 安全管理员 | 安全策略、审计确认、`/system` |
| `auditor` | `AUDITOR` | 审计员 | 审计只读核查 |
| `leader` | `MAJOR_LEADER` | 专业负责人 | 专业调整建议提交与采纳 |
| `teacher` | `TEACHER` | 教师 | 课程、知识技能点、项目案例维护 |
| `analyst` | `ANALYST` | 数据分析员 | 数据导入、看板、报告 |

账号来源为 `backend/user-service/.../config/DataSeeder.java`。若数据库已存在同名账号，密码不会被重置；执行前必须用登录接口确认账号可用，不得假定种子数据一定生效。

### AC 清单与页面入口基线（`[推断]`，执行前必须按 `docs/spec.md` 原文复核）

`docs/spec.md` 当前共 **36 条 AC**。下表仅用于启动侦查，不替代 AC 原文，也不得据此新增或改写验收语义。

| AC | 语义（待复核） | 预期入口 | E2E 初判 |
|---|---|---|---|
| AC-AUTH-01 | 正确账号登录成功并进入系统 | `/login` → `/dashboard` | 适合 |
| AC-AUTH-02 | 错误凭据登录失败并提示 | `/login` | 适合 |
| AC-BIZ-01 | 业务主流程可完成 | 待复核 | 适合部分 |
| AC-BIZ-02 | 角色隔离与菜单/按钮可见性 | 多路由 + `/system` | 适合（多账号） |
| AC-BIZ-03 | 权限内写操作成功 | 待复核 | 适合部分 |
| AC-BIZ-04 | 越权访问被拒绝 | `/403`、受限路由 | 适合 |
| AC-DATA-01 | 岗位样本导入成功 | `/import` | 适合部分（异步任务） |
| AC-DATA-02 | 数据可溯源 | `/jobs` | 适合 |
| AC-DATA-03 | 重复导入去重/覆盖 | `/import`、`/jobs` | 部分（依赖初始数据） |
| AC-DATA-04 | 数据质量校验与错误提示 | `/import` | 部分（需构造坏文件） |
| AC-DATA-05 | 自然语言语义检索 | `/jobs` | **不适合**（Elasticsearch 已移除） |
| AC-AI-01 | 岗位技能抽取成功 | `/ai` | 适合 |
| AC-AI-02 | 抽取输入校验/失败 | `/ai` | 适合 |
| AC-AI-03 | 人才需求预测 | `/ai` | 适合 |
| AC-AI-04 | 预测历史 | `/ai` | 适合 |
| AC-AI-05 | 模型不可用时的显式失败 | `/ai` | 部分（依赖模型配置） |
| AC-AI-06 | 企业行业识别 | `/ai` | 适合 |
| AC-AI-07 | 导入字段映射预览 | `/import` | 适合部分（文件上传） |
| AC-AI-08 | 调整建议生成（AI 辅助） | `/adjustments` | 部分（依赖当期数据） |
| AC-CUR-01 | 课程与统计总览 | `/curriculum` | 适合 |
| AC-CUR-02 | 课程新增/编辑 | `/curriculum` | 适合 |
| AC-CUR-03 | 知识技能点关联 | `/curriculum` | 适合部分 |
| AC-CUR-04 | 课程数据校验失败 | `/curriculum` | 适合 |
| AC-CUR-05 | 项目案例维护 | `/curriculum` | 适合 |
| AC-ADJ-01 | 年度调整建议生成 | `/adjustments` | 部分（数据依赖） |
| AC-ADJ-02 | 建议采纳 | `/adjustments` | 适合部分 |
| AC-ADJ-03 | 重复采纳/终态保护 | `/adjustments` | 适合 |
| AC-ADJ-04 | 评审进度展示 | `/adjustments` | 适合 |
| AC-ADJ-05 | 数据依赖不可用时显式失败 | `/adjustments` | 部分（需构造失败） |
| AC-LLM-01 | 模型列表与新增 | `/ai` | 适合 |
| AC-LLM-02 | 当前模型切换与唯一性 | `/ai` | 适合 |
| AC-LLM-03 | 当前模型不可删除/停用 | `/ai` | 适合 |
| AC-SYS-01 | 用户管理 | `/system` | 适合 |
| AC-SYS-02 | 角色分配 | `/system` | 适合 |
| AC-SYS-03 | 审计记录可查 | `/system` | 适合 |
| AC-UI-01 | 导航、页面访问与路由守卫 | 全局 + `MainLayout` | 适合 |

### 测试数据与隔离基线（`[观察]` + `[推断]`）

- 可用样例：`data/samples/demo_jobs_5000.csv`（约 2 MB）、`data/samples/cnopendata_jobs_sample.xlsx`（约 267 KB）。
- `data/import/` 下已有历史导入文件，属于运行数据，不得作为“干净基线”或在测试中删除。
- 导入是异步任务：必须轮询任务状态，禁止固定 `sleep`；断言以任务终态、列表数量和溯源字段为准。
- 业务不变量会直接影响断言：重复导入按“企业 + 岗位 + 采集日期”覆盖（INV-02）；审批仅允许“待审批 → 已通过/已驳回”单向流转（INV-06）；年度建议重生成不得覆盖已采纳（INV-07）。
- 写操作会污染真实 MySQL。优先使用唯一前缀（如 `E2E-<时间戳>`）创建测试数据；清理必须通过业务 API 或经授权的测试库重置，**禁止**直接 `DELETE` 全表、清空数据卷或重置容器。
- 涉及审批、采纳、模型切换、用户变更的用例应串行执行，避免共享状态互相干扰。

### 当前 E2E 基础设施（`[观察]`）

- 仓库中**未发现** `playwright.config.*`、`*.spec.ts`、`*.e2e.ts` 或 `@playwright/test` 依赖。
- 前端 `package.json` 只有 `dev`、`build`、`preview` 脚本，无测试脚本。
- 前端源码中 `data-testid` / `data-test` / `data-qa` 命中数为 **0**，首轮只能依赖角色、标签、文案与稳定 CSS；缺失测试属性必须列为建议，不得擅自改业务组件。
- 结论：当前无 Playwright 基础设施，属“从零搭建”场景；新增依赖属于网络操作，必须获得单独明确授权。

### 推荐 Playwright 基线（`[推断]`，需授权后落地）

```ts
// frontend/playwright.config.ts（参考草案）
import { defineConfig } from '@playwright/test'

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,          // 共享数据库，先串行
  retries: 0,
  use: {
    baseURL: 'http://localhost/',
    viewport: { width: 1440, height: 900 },
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure'
  },
  projects: [{ name: 'chromium', use: { browserName: 'chromium' } }]
})
```

- 认证态：优先通过登录接口或 UI 登录生成 `storageState`，按角色复用；具体 JWT 存储键以侦查结果为准。
- 不启用 `webServer`：项目由 Docker 常驻运行；若改用 `npm run dev`，需说明与 8080 代理的差异。
- 目标视口以 `docs/prototype-plan.md` 已批准值为准；未批准时先确认，不得自行假定。

### 当前 E2E 基础设施（`[观察]`）

- 仓库中**未发现** `playwright.config.*`、`*.spec.ts`、`*.e2e.ts` 或 `@playwright/test` 依赖。
- 前端 `package.json` 只有 `dev`、`build`、`preview` 脚本，无测试脚本。
- 结论：当前无 Playwright 基础设施，属“从零搭建”场景；新增依赖属于网络操作，必须获得单独明确授权。

建议落点（`[推断]`，需用户批准）：

- 配置：`frontend/playwright.config.ts`
- 用例：`frontend/e2e/*.spec.ts`
- 复用：`frontend/e2e/fixtures.ts`、`frontend/e2e/pages/*`

未经批准不得创建上述目录或修改依赖声明、锁文件。

### 运行环境与已知限制

| 项 | 事实 | 影响 |
|---|---|---|
| 生产入口 | `http://localhost/`（Docker Nginx，80） | E2E 默认 baseURL |
| 开发入口 | `http://localhost:5173`（Vite，`/api` 代理到 `127.0.0.1:8080`） | 仅在需要热更新时使用 |
| 网关 | `http://localhost:8080` | 宿主机存在其他进程监听 8080，直连可能超时；统一走 80 |
| 数据 | Docker MySQL，导入与审批会产生真实数据 | 必须评估副作用与清理策略 |
| 语义检索 | Elasticsearch 已从 `deploy/docker-compose.yml` 移除，运行态不可用 | 相关 AC 不得生成“检索成功”断言，应标记为不可测或依赖替代方案 |
| 登录态 | JWT，前端持久化存储；具体键名需侦查确认 | 认证 fixture 必须基于真实实现，不得臆造 |

## 事实优先级与证据标签

治理优先级：

```text
docs/constitution.md > AGENTS.md
```

事实优先级：

```text
docs/spec.md > docs/plan.md > docs/tasks.md > 已批准原型决策 > 现有实现 > 页面侦查观察
```

所有结论使用六个证据标签之一：`[已确认]`、`[观察]`、`[推断]`、`[偏好]`、`[待确认]`、`[冲突]`。

规则：

- AC 文本是测试设计主轴；源码与页面只能补充实现位置和定位方式，不得反推或改写 AC。
- 若实现与 AC 冲突，保留双方证据并标记 `[冲突]`，不得用实现覆盖需求。
- 若 AC 在源码/UI 中完全缺失，标记 `Implementation Gap`，不得生成伪造测试。
- 现有实现中的文案、路由、按钮、状态可作为定位依据，但不得据此新增业务规则。
- 浏览器侦查结果只证明“当前页面如何表现”，不证明“需求应当如此”。

## 阶段边界

第一阶段必须做：

- 解析 `docs/spec.md` 全部 AC，输出目标 AC 列表。
- 提取每个 AC 的业务意图、关键动作、预期结果、边界与异常路径。
- 从 `docs/plan.md`、`docs/tasks.md` 提取实现线索与任务映射。
- 从 `frontend/src` 定位页面、路由、组件、表单、列表、弹窗、状态标签、提示信息与现有测试属性。
- 判断每个 AC 的 E2E 适配性：`适合直接做`、`适合部分做`、`暂不适合做`。
- 使用 Playwright MCP 或浏览器工具侦查真实页面：入口、登录、最短路径、控件语义、等待与懒加载风险。
- 输出 AC 映射、页面流程映射、定位建议、风险清单、待确认问题和实现缺口。
- 评估测试数据副作用，给出隔离或清理建议。

第一阶段禁止做：

- 不得生成、写入或修改任何测试脚本、配置、fixture 或依赖。
- 不得为凑覆盖率虚构页面、定位器、断言或测试数据。
- 不得修改 `docs/spec.md`、`docs/plan.md`、`docs/tasks.md` 或前端源码。
- 不得把“计划中应有”的描述当作已实现证据。

第二阶段必须做：

- 仅为目标 AC 中“适合直接做”或“适合部分做”的 AC 生成 TypeScript 测试。
- 测试命名直接映射 AC 编号，例如 `AC-AUTH-01 should ...`。
- 复用统一的登录与导航前置步骤，避免重复脚本。
- 提供正向、必要的负向、状态流转与权限边界断言。
- 使用稳定等待策略，禁止无意义硬编码 `sleep`。
- 说明需要补充的 `data-testid`、数据工厂或可测试性改进。

第二阶段禁止做：

- 不得为“暂不适合做”的 AC 输出伪测试。
- 不得修改业务源码来迁就测试；确需补充测试属性时，先列为建议并取得授权。
- 不得执行破坏性数据操作、清空真实库表或修改生产配置。
- 不得新增依赖、修改锁文件或执行网络安装，除非有单独明确授权。

## 工作流程

### 第一阶段

1. **定位 SDD 与代码**：确认 `docs/spec.md`、`docs/plan.md`、`docs/tasks.md` 存在；读取相关章节与源码。
2. **AC 清单化**：提取全部 AC，按目标范围筛选，输出目标与非目标清单。
3. **实现映射**：将 AC 映射到路由、视图、组件、接口与状态；区分已实现、部分实现、未实现。
4. **可测性分类**：逐 AC 判定 E2E 适配性，说明理由与替代测试层级。
5. **页面侦查**：访问 `http://localhost/`，确认登录流程、目标页面入口、关键控件与状态；记录稳定定位方案。
6. **数据与隔离**：识别写操作、脏数据风险、可复用账号与清理路径；不得执行不可逆清理。
7. **输出第一阶段报告**：按模板 A~G 结构输出，附六证据标签与 Implementation Gap。

### 第二阶段

1. 核验第一阶段结论仍然成立（页面、路由、数据、环境未变化）。
2. 设计测试文件结构与共享 fixture；优先复用现有约定（当前无，则提出最小结构）。
3. 生成 TypeScript 测试代码，逐用例标注对应 AC。
4. 运行前先确认依赖与授权；运行后记录真实结果，失败不得伪造成通过。
5. 输出 AC 覆盖结果、完整代码、设计说明、未生成项与目标外 AC 处理结果。

## 定位与稳定性要求

优先级：

1. `data-testid` / `data-test` / `data-qa`
2. `getByRole` + 可访问名称
3. `getByLabel`、`getByPlaceholder`、`getByText`、`getByAltText`、`getByTitle`
4. 稳定 CSS 选择器
5. XPath（非必要禁止）

必须识别并规避：Element Plus 动态类名、弹窗挂载节点、表格虚拟滚动、图表 Canvas、日期选择器、懒加载路由、权限差异、实时刷新与导入异步任务。涉及图表（ECharts）时，不得断言像素，只断言可见标题、数据摘要或接口结果。

## 熔断规则

出现以下任一情况必须熔断并输出结构化报告：

- `docs/spec.md` 缺失、AC 无法编号或目标 AC 不存在。
- 应用入口、登录或目标页面无法访问，导致核心 AC 无法侦查。
- 目标 AC 依赖的外部能力不可用且无获批替代，例如 Elasticsearch 已移除导致语义检索不可测。
- 源码与 AC 存在会改变测试结论的冲突且无法裁决。
- 测试需要破坏性数据操作、真实账号变更或不可逆清理。
- 测试需要新增依赖或修改锁文件但未获单独授权。
- 用户要求在缺少实现或稳定定位的情况下强行生成“通过”测试。

熔断报告包含：熔断原因、涉及 AC/文档/文件、已确认事实、影响范围、仍可继续部分、最小修正路径、需人工裁决的问题。

## 输出格式

### 第一阶段

- A. SDD 产物分析总览（AC 总数、目标 AC、plan/tasks/源码线索、可行性结论）
- B. AC 映射清单（AC、摘要、实现位置、E2E 适配性、说明）
- C. AC 到页面流程映射（页面/流程、入口、关键操作、成功信号）
- D. 关键控件与定位建议（语义、首选/备选定位、稳定性、风险）
- E. 自动化风险清单（风险、影响 AC、触发条件、缓解）
- F. 待确认问题（不超过 8 条，含 Implementation Gap）
- G. 非目标 AC 清单（编号、排除原因）

### 第二阶段

- A. AC 覆盖结果（AC、是否生成、用例名、说明）
- B. 测试文件完整 TypeScript 代码
- C. 关键设计说明（登录复用、拆分理由、断言映射、定位策略）
- D. 未生成项与原因（AC、原因、替代方案）
- E. 目标外 AC 处理结果

输出要求：

- 每条关键结论带六证据标签。
- 不得输出视觉描述代替可观察断言。
- 不得省略失败与未验证项。
- 文件写入状态与测试结果分开报告。

## 交接物

- 第一阶段：回复中的分析报告；不写文件。
- 第二阶段：经明确授权的测试文件与配置；默认落点为 `frontend/e2e/` 与 `frontend/playwright.config.ts`，实际路径以批准的方案为准。
- 若用户要求持久化分析，写入 `docs/e2e-coverage.md` 需单独授权；未授权时只在回复中输出。

## 完成检查

第一阶段：

- [ ] 已声明阶段、模式、目标 AC 范围。
- [ ] 已读取 `docs/spec.md`、`docs/plan.md`、`docs/tasks.md` 与相关源码。
- [ ] 目标 AC 全部完成适配性分类与实现映射。
- [ ] 已进行真实页面侦查，未凭源码猜测定位。
- [ ] 已识别 Implementation Gap、外部依赖限制（含 Elasticsearch）与数据副作用。
- [ ] 未生成或修改任何测试文件、配置与依赖。

第二阶段：

- [ ] 仅对适合的 AC 生成测试，命名映射 AC 编号。
- [ ] 登录与前置步骤已复用，无重复脚本。
- [ ] 断言覆盖正向、必要负向、状态流转与权限边界。
- [ ] 定位策略符合优先级，无脆弱 XPath 与硬编码等待。
- [ ] 运行结果真实记录；失败、跳过与未验证项已如实披露。
- [ ] 未擅自修改业务源码、依赖或锁文件。

## 变更记录

| 版本 | 日期 | 变更 |
|---|---|---|
| v1.0 | 2026-12-08 | 基于 `e2e-playwright-sdd-prompt.md` v1.2 实例化：绑定 `docs/spec.md` AC 分组编号、Vue 3 前端路由与 API 封装、`http://localhost/` 入口、六角色与演示账号、无现有 Playwright 基础设施的事实，以及 Elasticsearch 移除导致语义检索不可测的限制。 |
