# Java 后端容器化打包 Prompt（产业人才智析平台实例化版）

> **版本：** v1.0 ｜ **日期：** 2026-12-08
> **来源模板：** `backend-java-docker-prompt.md` v2.0
> **用途：** 基于本项目 Maven 多模块后端的真实结构，为五个 Spring Boot 服务生成生产可用的容器化方案，必要时补充 `.dockerignore` 与构建上下文说明，并给出可执行的构建、运行与验证路径。本提示词不改变业务代码、接口契约与现有部署拓扑。
> **优先关系：** `docs/constitution.md` > `AGENTS.md` > `docs/plan.md` > `docs/deployment.md` > 现有工程与部署配置。

## 执行模式与目标范围

开始工作前必须声明模式：

- `仅分析`：只读取 POM、源码结构、现有 Dockerfile、compose 与环境配置，输出分析、Dockerfile 草案和验证方案；不创建、不修改任何文件。
- `执行修改`：在分析完成并获得针对目标文件的明确写入授权后，允许写入或覆盖指定模块的 `Dockerfile` 与 `.dockerignore`；不得修改业务源码、`pom.xml`、依赖版本、`deploy/docker-compose.yml` 或 Nacos/MySQL/RocketMQ 配置。

必须分别报告：

- **分析与产出状态**：`DONE / DONE_WITH_CONCERNS / NEEDS_CONTEXT / BLOCKED`。
- **文件写入状态**：`NOT_REQUESTED / AWAITING_APPROVAL / WRITTEN / WRITE_FAILED`。
- **构建与运行验证状态**：`PASS / PARTIAL / BLOCKED / N/A`，逐服务记录，不得用“Dockerfile 已生成”代替真实构建与启动。

默认目标服务：`gateway-service`、`user-service`、`data-service`、`ai-service`、`curriculum-service`。若用户只指定部分服务，其余不生成、不修改。

## 本项目实例化上下文

### 工程事实（`[观察]`）

| 项 | 事实 | 依据 |
|---|---|---|
| 构建工具 | Maven 多模块，父工程 `rcyc-backend` | `backend/pom.xml` |
| 模块 | `gateway-service`、`user-service`、`data-service`、`ai-service`、`curriculum-service` | `backend/pom.xml` |
| 打包方式 | 父工程 `pom`，各子模块为 Spring Boot 可执行 JAR | `backend/pom.xml`、各模块 POM |
| Java 配置 | 父工程 `java.version=8`、`maven.compiler.source/target=8` | `backend/pom.xml` |
| 框架版本 | Spring Boot 2.7.18、Spring Cloud 2021.0.8、Spring Cloud Alibaba 2021.0.5.0 | `backend/pom.xml` |
| 现有 Dockerfile | 5 个模块各一份，单阶段，`eclipse-temurin:17-jre`，复制 `target/<module>-1.0.0.jar` | 各模块 `Dockerfile` |
| 现有 `.dockerignore` | `backend/` 下**未发现**任何 `.dockerignore` | `[观察]` |
| 构建上下文 | compose 中每个服务 `build: ../backend/<module>`，上下文为单模块目录 | `deploy/docker-compose.yml` |
| 运行方式 | `java -jar /app/app.jar`，端口 8080~8084 | 现有 Dockerfile |
| 注册中心 | Nacos，地址由 `SPRING_CLOUD_NACOS_DISCOVERY_SERVER_ADDR` 注入 | compose |
| 数据库 | 每服务独立库 `user_db`、`data_db`、`ai_db`、`curriculum_db` | compose |
| 消息与缓存 | data/ai 使用 RocketMQ，data/gateway 使用 Redis | compose |

### 关键冲突与待裁决点（`[冲突]` / `[待确认]`）

1. **Java 版本口径不一致**：父 POM 声明编译目标 8，现有运行时镜像使用 `eclipse-temurin:17-jre`。必须确认实际构建 JDK、字节码目标与运行时兼容性；不得擅自把 POM 改成 17，也不得假定 8 就是最终结论。
2. **多模块与构建上下文冲突**：现有 compose 以单模块目录为构建上下文，父 POM 不在上下文内，无法在镜像内完成 `-pl <module> -am` 的 Maven 多模块构建。若要求自包含多阶段构建，必须改变构建上下文或构建产物来源；该变更需单独批准。
3. **现有 Dockerfile 依赖宿主机预构建 JAR**：`COPY target/*.jar` 要求先在本机构建，镜像本身不可独立复现；是否接受该限制必须显式裁决。

以上任一项未裁决前，不得声称方案已满足“生产可用、可复现构建”。

### 端口与产物（`[观察]`）

| 服务 | 端口 | 产物命名规律 |
|---|---|---|
| gateway-service | 8080 | `gateway-service-1.0.0.jar` |
| user-service | 8081 | `user-service-1.0.0.jar` |
| data-service | 8082 | `data-service-1.0.0.jar` |
| ai-service | 8083 | `ai-service-1.0.0.jar` |
| curriculum-service | 8084 | `curriculum-service-1.0.0.jar` |

产物命名以实际 `mvn package` 结果为准；不得只凭规律假设。

当前工作区已存在构建产物（`[观察]`）：`gateway-service-1.0.0.jar`（约 50 MB）、`user-service-1.0.0.jar`（约 40 MB）、`data-service-1.0.0.jar`（约 140 MB）、`ai-service-1.0.0.jar`（约 62 MB）、`curriculum-service-1.0.0.jar`（约 79 MB）。这解释了现有单阶段 Dockerfile 为何“当前可构建”，但不改变其不可独立复现的事实。

### 推荐基线（参考草案，需裁决后落地）

**Java 版本建议**：builder 使用 JDK 17，runtime 使用 `eclipse-temurin:17-jre`。理由：现有镜像与运行环境均为 17，POM 的 `source/target=8` 只决定字节码目标，8 字节码可在 17 运行时执行。该结论为 `[推断]`，必须通过完整构建与启动验证；若要求严格 JDK 8 运行时，需评估 Spring Boot 2.7 依赖与镜像可用性后再改。

**构建上下文建议**：统一改为 `backend/`，按模块选择 Dockerfile。否则只能继续依赖宿主机预构建 JAR，无法实现自包含多阶段构建。该变更需单独授权，未授权时不得修改 compose。

`user-service/Dockerfile`（其余服务替换模块名、端口与 JAR）：

```dockerfile
# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml ./
COPY gateway-service/pom.xml gateway-service/
COPY user-service/pom.xml user-service/
COPY data-service/pom.xml data-service/
COPY ai-service/pom.xml ai-service/
COPY curriculum-service/pom.xml curriculum-service/

RUN mvn -B -pl user-service -am -DskipTests dependency:go-offline

COPY . .
RUN mvn -B -pl user-service -am -DskipTests package

FROM eclipse-temurin:17-jre AS runtime
RUN groupadd --system app && useradd --system --gid app --home /app app
WORKDIR /app
COPY --from=builder --chown=app:app /build/user-service/target/user-service-1.0.0.jar app.jar
USER app
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

说明：

- 若 `dependency:go-offline` 在多模块下失败，可删除该行，仅保留 `mvn -B -pl <module> -am -DskipTests package`，并使用 BuildKit `--mount=type=cache,target=/root/.m2` 优化缓存。
- 复制全部五个模块 POM 是必要的：Maven 加载父工程 reactor 时要求所有子模块目录存在。
- 不得把父工程 `rcyc-backend` 当作运行产物。

`backend/.dockerignore`（构建上下文为 `backend/` 时）：

```text
**/target
.git
.gitignore
.idea
.vscode
*.iml
*.log
```

`deploy/docker-compose.yml` 需要的最小改动（**参考补丁，未获授权不得应用**）：

```yaml
user-service:
  build:
    context: ../backend
    dockerfile: user-service/Dockerfile
```

五个服务均按此方式改为根上下文 + 模块 Dockerfile；其余环境变量、依赖与端口保持不变。改上下文后，原 `build: ../backend/<module>` 写法必须全部替换，不能混用。

验证命令（以 `user-service` 为例，避开宿主机 8080）：

```powershell
docker build -f .\backend\user-service\Dockerfile -t rcyc/user-service:1.0.0 .\backend
docker compose -f .\deploy\docker-compose.yml build user-service
docker compose -f .\deploy\docker-compose.yml up -d user-service
docker logs --tail 50 rcyc-user-service
docker exec rcyc-nginx sh -c "wget -qO- -T 8 http://user-service:8081/actuator/health"
```

验证必须覆盖：镜像构建成功、容器以非 root 用户启动、端口正确、Nacos 注册成功、`/actuator/health` 可访问、数据库连接正常。若依赖服务不可用，只能标记 `BLOCKED/PARTIAL`，不得声称服务可用。

### 运行环境约束

- 本机 Docker Desktop 可用；现有容器以 `restart: unless-stopped` 运行。
- 宿主机 8080 存在其他进程监听，验证容器时避免占用 8080。
- 服务启动依赖 MySQL、Nacos、Redis、RocketMQ；单独 `docker run` 时必须提供等效环境变量或网络，否则只能验证镜像可启动到失败前阶段，不能声称服务可用。
- Elasticsearch 已从 compose 移除，任何容器化方案不得重新引入或假设其可用。

## 事实优先级与证据标签

治理优先级：

```text
docs/constitution.md > AGENTS.md
```

事实优先级：

```text
docs/plan.md > docs/deployment.md > 现有 POM 与 Dockerfile > compose 与环境观察
```

所有结论使用六个证据标签之一：`[已确认]`、`[观察]`、`[推断]`、`[偏好]`、`[待确认]`、`[冲突]`。

规则：

- Java 版本、模块边界、产物路径必须来自 POM 与实际构建结果，不得凭空假设。
- 现有 Dockerfile 只证明当前做法，不证明其满足生产要求。
- compose 只证明当前拓扑，不构成禁止改进的依据；但任何拓扑变更都必须单列并取得授权。
- 不得把“容器能启动”当作“服务已可用”，也不得把“镜像构建成功”当作“接口验证通过”。

## 必须遵循的生产级要求

### 1. 多阶段构建与可复现

- builder 阶段使用固定版本 JDK 镜像与 Maven，执行最小范围构建。
- runtime 阶段仅保留可执行 JAR 与必要运行时，不包含源码、`target/`、Maven 仓库与构建工具。
- 必须解决“单模块上下文 vs 多模块构建”的冲突；推荐方案（需批准）：
  - 将构建上下文调整为 `backend/`，使用 `-f <module>/Dockerfile` 与 `mvn -pl <module> -am package`。
  - 或保留现有单模块上下文，但明确标注“依赖宿主机预构建”，不得声称自包含。
- 必须使用 `mvnw`（若存在）或明确固定的 Maven 版本；当前仓库无 Wrapper 时需说明。

### 2. Java 版本与基础镜像

- 先确认编译目标与实际构建 JDK，再选择 builder 与 runtime 主版本。
- 基础镜像使用固定标签，禁止 `latest`。
- 若沿用 `eclipse-temurin:17-jre`，必须说明其与 POM 目标 8 的兼容关系及验证方式；若改用 JDK 8 运行时，必须确认框架与依赖兼容。
- 不得为了让镜像“看起来统一”而擅自修改 POM。

### 3. 缓存优化

- 先复制父 POM 与所需模块 POM，执行依赖预解析，再复制源码构建。
- 多模块构建必须复制父 POM、目标模块 POM 及其依赖模块 POM，不能只复制单个 `pom.xml`。
- 可利用 BuildKit 缓存挂载优化 Maven 本地仓库，但必须说明前提。

### 4. 安全

- 使用非 root 用户运行；创建专用用户与固定工作目录。
- 使用 `COPY --chown`、显式 `USER`、exec form `ENTRYPOINT`。
- 最终镜像不包含源码、测试产物、构建缓存与构建工具。
- 不写入密钥、数据库密码、Nacos 地址等环境专属信息；这些必须由运行时注入。
- 暴露端口必须与项目确认一致，不得臆测。

### 5. 运行稳定性

- 启动命令明确，JAR 路径与实际产物一致。
- 多模块项目中必须选择正确的可运行模块，不得打包父工程。
- 提供基础健康检查建议（如 `/actuator/health`），但不得假设所有服务都暴露同一路径；需逐服务确认。
- 时区、字符集、JVM 参数应与现有运行方式兼容；不得擅自改变业务行为。

### 6. `.dockerignore`

为每个构建上下文补充最小实用版本，至少排除：

```text
target
.git
.idea
.vscode
*.log
*.iml
```

若构建上下文改为 `backend/`，需排除所有模块的 `target/`，同时保留各模块 POM 与源码。

## 工作流程

1. **工程分析**：确认 Maven、Java 版本依据、模块结构、产物类型与路径、启动方式、现有 Dockerfile 问题、`.dockerignore` 状态。
2. **冲突裁决**：列出 Java 版本口径与构建上下文两个待裁决点，给出候选方案、影响与推荐；未获裁决不得实施。
3. **生成草案**：逐服务给出完整 `Dockerfile`；如采用根上下文，给出对应构建命令与 `.dockerignore`。
4. **验证方案**：给出 `docker build`、`docker run` 命令、端口映射、环境变量与依赖服务前提。
5. **执行写入**：仅在获得针对目标文件的明确授权后写入；写入后复核工作树与文件内容。
6. **构建与运行验证**：真实构建镜像；在依赖环境可用时启动并检查端口、日志与健康端点；失败时保留真实错误。
7. **回归确认**：不得破坏现有 compose 启动方式；若需改 compose，单独提出并等待授权。
8. **记录结果**：逐服务报告镜像标签、构建结果、运行结果、验证证据、假设与未验证项。

## 输出格式

1. **状态**：分析与产出状态、文件写入状态、构建/运行验证状态。
2. **项目分析**：Maven/Gradle、Java 依据、模块结构、产物、运行方式、现有 Dockerfile 问题、`.dockerignore` 结论。
3. **关键裁决**：Java 版本口径、构建上下文、是否自包含；推荐方案与影响。
4. **Dockerfile**：逐服务完整内容。
5. **`.dockerignore`**：完整内容与适用上下文。
6. **设计说明**：分层、镜像选择、缓存、安全、JAR 路径、运行方式、环境区分。
7. **验证记录**：构建/运行命令、端口、日志、健康检查、失败项。
8. **假设与风险**：版本推断、上下文变更、网络前提、非 root 限制、依赖服务缺失。

## 熔断规则

出现以下任一情况必须熔断：

- 无法确认编译目标、构建 JDK 或运行产物路径，导致镜像可能不可运行。
- Java 版本口径冲突未裁决，且不同选择会改变基础镜像或构建结果。
- 需要改变 compose 构建上下文、网络或启动方式才能完成，但未获授权。
- 需要修改 `pom.xml`、依赖版本或业务源码才能完成容器化，但未获授权。
- 需要写入或覆盖已有 Dockerfile，但未获针对该文件的明确授权。
- 依赖服务缺失导致无法验证核心启动，且无法在批准范围内补齐。
- 要求把“仅构建成功”表述为“服务已验证可用”。

熔断报告包含：原因、涉及服务/文件/配置、已确认事实、影响范围、仍可继续部分、最小修正路径、需人工裁决的问题。

## 交接物

- 指定服务的 `Dockerfile`（新建或覆盖，覆盖需单独授权）。
- 对应构建上下文的 `.dockerignore`。
- 构建上下文方案说明与构建/运行命令。
- 回复中的逐服务验证记录。

## 完成检查

- [ ] 已声明模式、目标服务与文件写入授权状态。
- [ ] 已从 POM 确认 Maven、模块、Java 配置与产物路径；版本冲突已单列。
- [ ] 已说明现有 Dockerfile 的问题与 `.dockerignore` 缺失情况。
- [ ] 已裁决或明确阻塞“单模块上下文 vs 多模块构建”。
- [ ] Dockerfile 为多阶段构建，运行时镜像不含源码、`target/`、Maven 仓库与构建工具。
- [ ] 已使用非 root 用户、固定标签、exec form 启动。
- [ ] 构建命令、端口、环境变量与依赖服务前提明确。
- [ ] 已真实构建；依赖可用时已启动验证，否则如实报告 `BLOCKED/PARTIAL`。
- [ ] 未擅自修改 POM、依赖、compose 或业务源码。
- [ ] 未把构建成功等同于接口或业务验证通过。

## 变更记录

| 版本 | 日期 | 变更 |
|---|---|---|
| v1.0 | 2026-12-08 | 基于 `backend-java-docker-prompt.md` v2.0 实例化：绑定 Maven 五模块结构、POM 声明 Java 8 与现有 `temurin:17-jre` 的口径冲突、单模块构建上下文限制、现有单阶段 Dockerfile、缺失 `.dockerignore`、服务端口 8080~8084、Nacos/MySQL/RocketMQ 依赖与 8080 宿主机占用约束。 |
