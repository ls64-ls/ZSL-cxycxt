# Vue 前端容器化打包 Prompt（产业人才智析平台实例化版）

> **版本：** v1.0 ｜ **日期：** 2026-12-08
> **来源模板：** `frontend-docker-prompt.md` v2.0
> **用途：** 基于本项目 `frontend/` 的真实结构，生成生产可用的前端 `Dockerfile`，必要时补充 `.dockerignore` 与站点配置，并给出可执行的构建、运行与验证方案。本提示词只处理前端容器化，不改变现有部署拓扑与接口契约。
> **优先关系：** `docs/constitution.md` > `AGENTS.md` > `docs/plan.md`（AD-05） > `docs/deployment.md` > 现有工程与部署配置。

## 执行模式与目标范围

开始工作前必须声明模式：

- `仅分析`：只读取工程、锁文件、构建脚本、部署配置和运行事实，输出分析、Dockerfile 草案与验证建议；不创建、不修改任何文件。
- `执行修改`：在分析完成并获得针对目标文件的明确写入授权后，允许写入或覆盖 `frontend/Dockerfile`、`frontend/.dockerignore`，以及经单独授权的站点配置；不得修改前端业务源码、依赖声明、锁文件、`deploy/docker-compose.yml` 或 `deploy/nginx/nginx.conf`。

必须分别报告：

- **分析与产出状态**：`DONE / DONE_WITH_CONCERNS / NEEDS_CONTEXT / BLOCKED`。
- **文件写入状态**：`NOT_REQUESTED / AWAITING_APPROVAL / WRITTEN / WRITE_FAILED`。
- **验证状态**：`PASS / PARTIAL / BLOCKED / N/A`，单独记录，不得用“文件已生成”代替镜像构建与运行验证。

若用户未声明模式，先提出一个最小确认问题，不得默认覆盖已有文件。覆盖任何已存在的 `Dockerfile` 或 `.dockerignore` 都属于写入操作，必须有明确授权。

## 本项目实例化上下文

### 工程事实（`[观察]`）

| 项 | 事实 | 依据 |
|---|---|---|
| 技术栈 | Vue 3.5 + TypeScript 5.6 + Element Plus 2.8 + Vite 5.4 | `frontend/package.json` |
| 包管理器 | npm，存在 `package-lock.json` | `[观察]` |
| Node 约束 | `package.json` 无 `engines`，无 `.nvmrc` / `.node-version` / `.npmrc` | `[观察]` |
| 本机 Node | v22.14.0（仅作兼容性观察，不构成项目约束） | `[观察]` |
| 构建命令 | `npm run build`，即 `vue-tsc --noEmit && vite build` | `frontend/package.json` |
| 产物目录 | `dist`（由 Vite 默认输出） | `[观察]` |
| 运行模式 | 纯静态 SPA，无 SSR、无 Node 运行时 | `[观察]` |
| 运行时配置注入 | 未发现；API 使用相对路径 `/api/` | `frontend/src/api/http.ts`、`[观察]` |
| 访问入口 | Nginx 监听 80，静态托管并反代 `/api/` 到 `gateway-service:8080` | `deploy/nginx/nginx.conf` |
| 现有容器化文件 | `frontend/` 下**无** `Dockerfile`、无 `.dockerignore`；只有 `.gitignore` | `[观察]` |
| 当前交付方式 | `deploy/docker-compose.yml` 的 `nginx` 服务挂载 `../frontend/dist` | `deploy/docker-compose.yml` |

### 部署拓扑约束

- 当前生产入口由独立的 `nginx:1.27-alpine` 容器承担：静态目录挂载 + `/api/` 反代 + SPA `try_files` 回退。
- 为前端新增独立镜像会引入“双 Nginx”或“替换现有 Nginx”的拓扑选择；本提示词**不得自行改变** compose 或现有 Nginx 配置。
- 若需要把前端镜像接入 compose，必须把拓扑变更作为待批准决策显式列出，并取得单独授权后再修改 `deploy/docker-compose.yml`。

### 推荐基线（参考草案，需按实际构建验证）

以下内容用于让产出可直接落地，**不是免验证结论**；执行修改模式并获授权后，才可写入 `frontend/`。

`frontend/Dockerfile`（静态托管方案）：

```dockerfile
# syntax=docker/dockerfile:1
FROM node:22-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build

FROM nginx:1.27-alpine AS runtime
COPY --from=builder /app/dist /usr/share/nginx/html
EXPOSE 80
```

`frontend/.dockerignore`：

```text
node_modules
dist
dist-ssr
.git
.gitignore
.vscode
.idea
*.log
npm-debug.log*
.vite
*.local
```

可选的 `frontend/docker/nginx-site.conf`（仅在镜像需要独立承担 SPA 回退时使用；若继续由 `deploy/nginx` 托管静态目录，则不要重复引入）：

```nginx
server {
  listen 80;
  server_name _;
  root /usr/share/nginx/html;
  index index.html;

  location / {
    try_files $uri $uri/ /index.html;
  }

  location /assets/ {
    expires 1y;
    add_header Cache-Control "public, immutable";
  }

  location = /index.html {
    add_header Cache-Control "no-cache";
  }
}
```

拓扑方案（必须显式选择，不得静默改变现状）：

| 方案 | 做法 | 影响 | 建议 |
|---|---|---|---|
| A. 仅产出镜像 | 不改 compose，镜像用于 CI/离线交付 | 零拓扑变更，但生产仍走共享 Nginx + `dist` 挂载 | 推荐，风险最低 |
| B. 前端镜像 + 现有 Nginx 反代 | 新增 `frontend` 服务，Nginx 增加 `location /` 反代 | 需改 compose 与 `deploy/nginx/nginx.conf` | 可选，需单独授权 |
| C. 前端镜像替换共享 Nginx | 镜像内同时承担静态与 `/api/` 反代 | 改动最大，需把网关地址注入站点配置 | 不推荐，除非明确要求 |

验证命令（避开宿主机 8080）：

```powershell
docker build -t rcyc/frontend:1.0.0 .\frontend
docker run --rm -d --name rcyc-frontend-test -p 18080:80 rcyc/frontend:1.0.0
Invoke-WebRequest http://localhost:18080/ -UseBasicParsing
Invoke-WebRequest http://localhost:18080/dashboard -UseBasicParsing   # 应返回 index.html
docker stop rcyc-frontend-test
```

验证必须覆盖：首页 200、深链 `/dashboard` 回退到 `index.html`、`/assets/` 资源 200、`index.html` 不缓存响应头、镜像内无 `node_modules` 与源码。

Node 版本说明：仓库无 `engines` / `.nvmrc`，上例 `node:22-alpine` 与本机构建环境一致，属于 `[推断]`；Vite 5 要求 Node 18+，若 CI 固定其他主版本，必须改为对应固定标签并重新验证。

### 已知环境限制

- 本机 Docker Desktop 可用，现有容器使用 `nginx:1.27-alpine`。
- 宿主机 8080 存在其他进程监听，验证容器时不要占用 8080。
- 前端构建依赖网络安装 npm 包；新增或升级依赖属于网络操作，必须单独授权。镜像构建时的 `npm ci` 属于构建行为，需在方案中说明其网络前提。

## 事实优先级与证据标签

治理优先级：

```text
docs/constitution.md > AGENTS.md
```

事实优先级：

```text
docs/plan.md（AD-05） > docs/deployment.md > 现有工程与部署配置 > 当前运行观察
```

所有结论使用六个证据标签之一：`[已确认]`、`[观察]`、`[推断]`、`[偏好]`、`[待确认]`、`[冲突]`。

规则：

- Node 主版本没有仓库内约束，属于 `[待确认]`；可提出与 Vite 5 兼容的固定版本候选，但必须标明为推断并说明依据，不得伪称“项目要求”。
- 构建产物的实际行为以 `frontend/package.json`、`vite.config.ts` 和真实构建结果为准。
- 现有 Nginx 配置只证明当前部署方式，不构成必须沿用双 Nginx 的结论。
- 不得把本机 Node 22 直接写成项目约束；若采用，须标注为 `[推断]` 并说明风险。

## 必须遵循的生产级要求

### 1. 多阶段构建

- builder 阶段：`node` 镜像安装依赖并执行 `npm run build`。
- runtime 阶段：仅保留 `dist` 与必要站点配置，使用精简静态服务器镜像。
- 最终镜像不得包含源码、`node_modules`、构建缓存或 TypeScript/Vite 工具链。

### 2. 版本与基础镜像

- 必须从仓库文件推断 Node 版本；当前无约束时，选择与 Vite 5 兼容的固定主版本标签，并标注 `[推断]`。
- 不得使用 `node:latest`、`nginx:latest` 等浮动标签。
- 运行时镜像优先与现有部署一致的 `nginx:1.27-alpine`；若选择非 root 运行的 unprivileged 镜像，必须说明端口与配置差异。
- 若采用 root 运行的 Nginx，必须说明基础镜像限制与缓解措施，不得静默接受。

### 3. 缓存与可复现

- 先复制 `package.json`、`package-lock.json`，执行 `npm ci`，再复制源码构建。
- 不得使用 `npm install` 替代锁文件驱动的 `npm ci`，除非明确说明原因并获批准。
- 构建阶段与运行阶段分离，避免源码变更导致依赖层失效。

### 4. 安全

- 最终镜像不包含源码、依赖缓存和构建工具。
- 优先使用 `COPY --chown`、显式 `USER`、exec form `ENTRYPOINT`/`CMD`。
- Nginx 配置应精简，仅保留必要站点配置。
- 不得在镜像中写入密钥、Token、内网地址或环境专属凭据。

### 5. SPA 与静态资源

- 必须支持 Vue Router history 模式回退：`try_files $uri $uri/ /index.html`。
- 对带哈希的静态资源设置长期缓存，对 `index.html` 禁止强缓存。
- 暴露端口必须与运行时镜像和站点配置一致（默认 80；unprivileged 镜像通常为 8080，需明确说明）。
- API 反代是否放入前端镜像必须明确：若沿用现有共享 Nginx，镜像只负责静态资源；若独立运行，需说明 `/api/` 的代理目标来源，且不得写死生产域名。

### 6. `.dockerignore`

若缺失，补充最小实用版本，至少排除：

```text
node_modules
dist
.git
.gitignore
.vscode
.idea
*.log
npm-debug.log*
```

### 7. 可维护性

- 构建路径、产物路径、端口、站点配置路径必须明确。
- 不写死业务名、模块名或环境地址。
- 若已有 Dockerfile，先指出问题再给新版本，不得无说明覆盖。

## 工作流程

1. **工程分析**：确认包管理器、锁文件、Node 约束、构建脚本、产物目录、运行模式、现有容器化与部署配置。
2. **拓扑判断**：明确前端镜像与现有 `deploy/nginx` 的关系，列出“仅静态镜像”“独立 Nginx 镜像”“替换共享 Nginx”三种方案及影响；默认推荐不改变现有拓扑的最小方案。
3. **生成草案**：给出完整 `Dockerfile`、`.dockerignore`，必要时给出站点配置草案。
4. **验证方案**：给出 `docker build`、`docker run` 命令和验证点；避开宿主机 8080。
5. **执行写入**：仅在获得针对目标文件的明确授权后写入；写入后复核工作树与文件内容。
6. **验证**：真实构建并运行容器，验证首页、SPA 深链回退、静态资源与 404 行为；如涉及 `/api/`，验证代理是否按所选拓扑工作。
7. **记录结果**：报告镜像标签、构建耗时/结果、运行端口、验证证据、未验证项与假设。

## 输出格式

1. **状态**：分析与产出状态、文件写入状态、验证状态。
2. **项目分析**：包管理器、Node 依据、构建工具、产物目录、运行模式、现有 Dockerfile 与 `.dockerignore` 结论。
3. **拓扑决策**：所选方案、理由、对现有 Nginx/compose 的影响、待批准项。
4. **Dockerfile**：完整内容。
5. **补充配置**：`.dockerignore`、站点配置（如需要）。
6. **设计说明**：分层、基础镜像、缓存、安全、SPA 回退、端口与运行策略。
7. **验证记录**：构建/运行命令、访问结果、深链回退、资源加载、失败项。
8. **假设与风险**：Node 版本推断、网络前提、非 root 限制、拓扑变更风险。

## 熔断规则

出现以下任一情况必须熔断：

- 无法确认构建工具、构建命令或产物目录，导致 Dockerfile 可能不可用。
- 需要改变现有部署拓扑、修改 `deploy/docker-compose.yml` 或 `deploy/nginx/nginx.conf` 才能完成，但未获授权。
- 需要新增或升级依赖、修改锁文件或执行未授权网络操作。
- 需要写入或覆盖已有文件，但未获针对该文件的明确授权。
- 现有 Nginx 与前端镜像的端口、路径或代理方案冲突且无法在不改变契约的前提下解决。
- 验证环境不可用，导致无法确认镜像可构建或可运行。

熔断报告包含：原因、涉及文件与配置、已确认事实、影响范围、仍可继续部分、最小修正路径、需人工裁决的问题。

## 交接物

- `frontend/Dockerfile`（新建；若已存在则覆盖需单独授权）。
- `frontend/.dockerignore`（新建或优化）。
- 可选站点配置草案；默认不写入 `deploy/nginx/nginx.conf`。
- 回复中的构建、运行与验证记录。

## 完成检查

- [ ] 已声明模式、目标范围与文件写入授权状态。
- [ ] 已确认 npm、锁文件、构建命令、产物目录与纯静态运行模式。
- [ ] Node 版本依据已说明；无仓库约束时已标注 `[推断]` 与风险。
- [ ] Dockerfile 为多阶段构建，最终镜像不含源码、`node_modules` 与构建工具。
- [ ] 已使用 `npm ci` 与锁文件，缓存顺序合理。
- [ ] 已处理 SPA 深链回退、静态资源缓存与 `index.html` 不缓存。
- [ ] 已说明前端镜像与现有 Nginx/compose 的拓扑关系，未擅自改部署配置。
- [ ] `.dockerignore` 已补充或确认合理。
- [ ] 已真实构建并运行验证，或如实报告阻塞与未验证项。
- [ ] 未修改业务源码、依赖声明、锁文件或未授权文件。

## 变更记录

| 版本 | 日期 | 变更 |
|---|---|---|
| v1.0 | 2026-12-08 | 基于 `frontend-docker-prompt.md` v2.0 实例化：绑定 Vue 3 + TS + Element Plus + Vite、npm/`package-lock.json`、无 `engines` 与无现有 Dockerfile 的事实、`dist` 产物、Nginx 共享托管拓扑、`/api/` 反代与 SPA 回退，以及宿主机 8080 被占用等运行约束。 |
