# z-mist

> KMS —— 分布式密钥 / 秘密（Secret）管理平台

一人公司基座的机密数据中枢：把数据库口令、API Key、证书这类敏感值集中存储并用主密钥加密，
对内以 **Netty 私有 JSON 协议**（长连接 + 心跳）供客户端 SDK 拉取，对外以 **Spring Boot Starter**
（`z-mist-web` 自动装配 REST 控制器）供业务应用嵌入，并附带 Web 控制台与调度器
（密钥轮换 / 过期告警 / 统计聚合 / Webhook 通知）。

---

## 📋 基本信息

| 字段 | 值 |
|------|-----|
| **仓库** | `z-mist`（Secret Management Platform） |
| **Maven 坐标** | `io.github.yuku123:z-mist:${revision}` |
| **当前版本** | `1.0.5`（根 POM `<revision>`，CI-friendly versions + flatten-maven-plugin `oss` 模式） |
| **父项目** | `io.github.yuku123:z-boot-parent:1.2.6`（`<relativePath/>` 留空，parent 在 repo1 不在磁盘） |
| **Maven Central** | 已发布：`z-mist` / `-common` / `-core` / `-web` / `-client` / `-sdk` 的 `1.0.2`~`1.0.4` 均实测 200 |
| **默认端口** | HTTP `8080`（Spring Boot 默认，未覆盖）· Netty 私有协议 `9085`（`z-mist.server.port`） |
| **运行口径** | Java 17 · Spring Boot 3.3.13（2026-10-30 SB3 火车全量迁移，`javax.*` → `jakarta.*`） |
| **最近更新** | 2026-10-30 |

---

## 🎯 能力清单

能力都能对应到 `z-mist-web/src/main/java/com/zifang/z/mist/web/` 下的类（`z-mist-admin` 为同集合的独立演示启动器）：

| 能力 | 入口 | 说明 |
|------|------|------|
| 密钥 CRUD | `SecretController`（`/api/secret`） | 存 / 改 / 删 / 取密文 / 列表 |
| 密钥运维 | `SecretOperationController`（`/api/secret`） | 明文取回、搜索、历史、回滚、即时轮换、动态密钥生成/取/删 |
| 主密钥 | `MasterKeyController`（`/api/master-key/*`、`/api/bulk/*`） | 历史查询、滚动重加密、信封加解密、批量导入导出 |
| EaaS 加解密 | `EaaSController`（`/api/eaas`） | Encryption-as-a-Service：`/encrypt`、`/decrypt` |
| 应用接入 | `AppController`（`/api/app`） | 应用注册、重置 appSecret |
| 访问控制 | `AclController`（`/api/acl`） | 密钥 ACL 增删改查、鉴权判定 |
| 标签 | `TagController`（`/api/tag`） | 密钥打标、按密钥/关键字检索 |
| 访问审计 | `AccessLogController`（`/api/log`） | 分页 / 最近 / 失败访问日志 |
| 统计 | `StatsController`（`/api/stats`） | 概览、按日、Top 密钥、临期 |
| 轮换策略 | `RotationPolicyController`（`/api/rotation`） | 策略 CRUD、手动触发、轮换历史 |
| 登录鉴权 | `AuthController`（`/api/auth`） | `login` / `logout`（`@PreAuthorize` 方法级） |
| 健康检查 | `MistBaseHealthController`（`/api/mist/health`） | 存活探针 |
| Netty 服务 | `z-mist-core` `MistNettyServer`（`@PostConstruct` 起 `z-mist.server.port`） | 长连接 JSON 协议，供 SDK 拉取 |
| 定时任务 | `z-mist-web/scheduler/` | `RotationScheduler`（60s）、`ExpiringScheduler`（每小时 05 分）、`StatsAggregator`（每日 01:00）、`WebhookNotifier` |

`z-mist-web` 经 `META-INF/spring.factories` 注册 `MistWebAutoConfiguration`
（`@ComponentScan` web 的 api/config/scheduler + `@EnableScheduling`），业务方引 starter 即获得以上 REST 能力。

---

## 🏗️ 项目结构

```
z-mist/
├── pom.xml                # 根聚合 POM：继承 z-boot-parent:1.2.6，<revision> 统一版本，常开 flatten(oss)
├── z-mist-common/         # 协议层 + 共享类型：Netty 编解码/序列化、Message/心跳、Result、密钥与登录 DTO
├── z-mist-core/           # 领域 + 服务端：Z*Mist 实体/Mapper/Service、AES 加解密、MistNettyServer
├── z-mist-web/            # Spring Boot Starter：REST 控制器 + 自动装配 + 模块数据源 + 调度器 + Knife4j/Security
├── z-mist-client/         # 客户端 SDK：MistClient（Netty 长连接）+ ClientBusinessHandler
├── z-mist-sdk/            # 可执行 fat-jar 演示（maven-shade-plugin，Main 为占位入口）
├── z-mist-admin/          # 独立可启动演示应用（在 reactor 内，不上 Maven Central）
├── _frontend/             # z-mist-admin 前端源码：React + Ant Design + Vite（不进 reactor）
├── Dockerfile             # 基于 eclipse-temurin:8-jdk，EXPOSE 8080
└── _doc/                  # 文档，见文末「文档目录」
```

进入 Maven reactor 的是 6 个模块（`common` / `core` / `web` / `client` / `sdk` / `admin`）；
`_frontend` 不在 `<modules>` 中，仅本地构建；`z-mist-admin` 在 reactor 内，但 central profile 用
`<excludeArtifact>z-mist-admin</excludeArtifact>` 把它挡在发布包外，**不会发布到 Maven Central**。

> 注意 `z-mist-sdk` 的 shade 插件 `<mainClass>` 仍写着迁移前包名 `io.github.yuku123.z.mist.sdk.Main`，
> 而源码已随全仓迁到 `com.zifang.z.mist.sdk.Main`，且 `Main` 目前只打印版本占位，尚未是功能演示。

---

## 🔧 技术栈

| 层级 | 技术（均取自 POM / 源码实测） |
|------|------|
| 语言 / 运行时 | Java 17（SB3 火车口径，class file 61.0） |
| 框架 | Spring Boot 3.3.13（由 `z-boot-parent:1.2.6` 供给） |
| 私有协议 | Netty `netty-all` 4.1.138.Final（JSON 编解码 + 长度字段分帧 + 心跳） |
| 持久层 | MyBatis-Plus 3.5.7 + Druid 1.2.23，数据源走 `ModuleDataSourceTemplate` |
| 数据库 | MySQL（`mysql-connector-j` 刻意钉 8.0.33，与地板 8.4.0 分歧） |
| 加解密 | AES-GCM（主密钥路径 PBKDF2-HMAC-SHA256 派生；三代密文格式并存、存量只读；信封加密走原始数据密钥，详见「密文格式与 KDF」） |
| 定时调度 | cron-utils 9.2.1 + Spring `@Scheduled` |
| HTTP 客户端 | OkHttp 4.12.0（Webhook 通知） |
| 接口文档 | Knife4j / springdoc（`knife4j-openapi3-spring-boot-starter` 4.1.0，启动后 `/doc.html`） |
| 日志 | Log4j2 2.17.2（`spring-boot-starter-logging` 被地板排除，不补 logback） |
| 安全 | Spring Security（仅方法级 `@PreAuthorize`，filter chain `permitAll`） |
| 前端 | React + Ant Design + Vite（`_frontend/`，独立 npm 工程，node v18.17.0） |
| 构建 | Maven（后端）· frontend-maven-plugin（前端）· Docker |

---

## 🔐 密文格式与 KDF（三代并存）

`MistCrypto` 的密文按前缀分流，三代格式并存，**写入只产最新一代**：

| 前缀 | 布局（Base64 解码后） | 密钥派生 | 加解密 | 状态 |
|------|----------------------|----------|--------|------|
| `zm2:` | `salt[16] ‖ nonce[12] ‖ ciphertext‖tag[16]` | `PBKDF2WithHmacSHA256(masterKey, salt, 120000, 256bit)` | AES/GCM/NoPadding | 当前写入格式 |
| `zm1:` | `nonce[12] ‖ ciphertext‖tag[16]` | `MD5(masterKey)` 单趟 16 字节 | AES/GCM/NoPadding | 存量只读 |
| 无前缀 | AES/ECB/PKCS5Padding 密文 | `MD5(masterKey)` 单趟 16 字节 | `Cipher.getInstance("AES")` | 存量只读 |

Base64 字母表不含 `:`，故带前缀的新格式与存量密文无歧义。

- **KDF 升级动机**：旧 `MD5` 单趟无 salt、无迭代，弱口令极易被离线爆破；`zm2:` 每条随机 salt + 120000 次迭代派生 32 字节 AES 密钥，salt 自含于密文、解密无需外部状态。
- **存量不迁移**：旧 `MD5` 派生只保留给 `zm1:` / 无前缀两条解密路径，与新写入路径彻底隔离，因此「改了 KDF 存量就解不开」的旧约束不再成立。存量一条都不用动；需要更强保护时**按需**读出明文再用新格式重加密即可（滚动重加密 / 主密钥轮换时顺带完成）。
- **信封加密不受影响**：`encryptWithKey` / `decryptWithKey` 走原始 16/24/32 字节数据密钥、不经过任何 KDF、产出 `zm1:`，行为逐字节不变。
- **性能**：`zm2:` 每次加解密多一次 PBKDF2（十几万次 HMAC，单次几十毫秒量级），是用计算成本换离线爆破难度；存量 `zm1:`/ECB 解密仍走 MD5，零额外开销。
- **失败语义**：错误密钥、密文/tag 被篡改、未知前缀、畸形 payload 一律抛异常，绝不静默返回明文或空串。

---

## 🚀 快速开始

### 编译（reactor 6 模块 + 装本地仓）

```bash
mvn clean install -DskipTests
```

若解析不到 `io.github.yuku123:z-boot-parent:1.2.6`，先确认本地/镜像能拉到该 parent；第三方版本一律由父链供给，
模块 POM 不应再出现字面版本钉。

### 本地跑起 admin 演示

```bash
# 先 export 环境变量（不要写进任何 yml / 提交文件）
export Z_MIST_DB_HOST=127.0.0.1 Z_MIST_DB_PORT=3306 Z_MIST_DB_NAME=z_mist \
       Z_MIST_DB_USER=<你的账号> Z_MIST_DB_PASSWORD=<你的口令> \
       Z_MIST_MASTER_KEY=<你的主密钥>

mvn -pl z-mist-admin spring-boot:run
```

> `z-mist-admin` 已在 reactor 内，可直接 `mvn -pl z-mist-admin spring-boot:run`；其 `spring-boot-maven-plugin`
> 的 `repackage` 被设为 `skip=true`（输出普通 library jar），因此走 `spring-boot:run` 而非 `java -jar`。
> HTTP 监听 `8080`（无 context-path），Knife4j 文档 `http://localhost:8080/doc.html`。

### 数据源与密钥配置

数据源由 `z-mist-web` 的 `MistModuleDataSource`（`buildDataSource(env, "mist")`）按模块模板装配，
读取 `z.base.db.mist.*`；`spring.datasource` 在 admin 配置里被显式排除为死配置（避免自动装配抢跑注册第二个 DataSource）。
**所有凭据必须经环境变量注入，禁止写进 yml/jar/镜像层**：

| 配置前缀 / 键 | 环境变量 | 用途 |
|------|----------|------|
| `z.base.db.mist.host` | `Z_MIST_DB_HOST` | 数据库主机 |
| `z.base.db.mist.port` | `Z_MIST_DB_PORT` | 端口（默认 3306） |
| `z.base.db.mist.database` | `Z_MIST_DB_NAME` | 库名（默认 `z_mist`） |
| `z.base.db.mist.username` | `Z_MIST_DB_USER` | 账号 |
| `z.base.db.mist.password` | `Z_MIST_DB_PASSWORD` | 口令（生产必须注入） |
| `z-mist.server.port` | — | Netty 私有协议端口（默认 9085） |
| `z-mist.master-key` | `Z_MIST_MASTER_KEY` | 主密钥；也可用 JVM 参数 `-Dz-mist.master-key` 注入。代码留有 dev 兜底值，生产必须覆盖 |

本地真实值建议放 gitignore 掉的 `application-local.yml`（`.gitignore` 已屏蔽 `.env` 与 `**/application-{local,dev,prod}.yml`）；
仓库内不含任何明文凭证。

---

## 🔌 API 一览

HTTP 默认端口 `8080`，无 context-path；路径与上表控制器一致（节选）：

| 路径 | 说明 |
|------|------|
| `POST/PUT/DELETE /api/secret`、`GET /api/secret/get`、`GET /api/secret/list` | 密钥 CRUD |
| `GET /api/secret/plain`、`/search`、`/history/list`、`POST /rotate`、`/rollback`、`/dynamic/*` | 密钥运维 |
| `GET /api/master-key/list`、`POST /api/master-key/rotate`、`/envelope`、`/unenvelope` | 主密钥 |
| `POST /api/bulk/import`、`GET /api/bulk/export` | 批量导入导出 |
| `POST /api/eaas/encrypt`、`/decrypt` | EaaS 加解密 |
| `/api/app`、`/api/acl`、`/api/tag`、`/api/log`、`/api/stats`、`/api/rotation` | 应用 / ACL / 标签 / 审计 / 统计 / 轮换 |
| `POST /api/auth/login`、`/logout` | 登录鉴权 |
| `GET /api/mist/health` | 健康检查 |

启动后可用 Knife4j 浏览完整 OpenAPI：`http://localhost:8080/doc.html`。

---

## 🧪 测试

```bash
mvn test
```

reactor 内 `z-mist-common` / `z-mist-core` / `z-mist-web` / `z-mist-admin` 四个模块都有单测，根 `mvn test`
一并执行、全绿（对齐前基线为 39 项）。注意：

- `z-mist-admin` 在 reactor 内，其 `SecretControllerTest`（`@SpringBootTest`，用 mock 桩件、不连真实 MySQL）会随根 `mvn test` 一并执行。
- `z-mist-client` 的 `SecretsPreloader` 是示例/预置类而非断言用例。
- 组织口径对 Mockito / `@SpringBootTest` 有限制（见 `_doc/003_script/对齐前_基线.txt` 体检记录），后续重构需按 9 步对齐收敛。

端到端脚本：`bash _doc/003_script/demo.sh`（存→取→列表→限流→审计落库，默认 `MIST_HOST=http://localhost:8080`）、
`bash _doc/003_script/e2e-mist.sh [BASE_URL]`（依赖 curl + jq）。

---

## 🐳 部署

根目录 [`Dockerfile`](Dockerfile) 基于 `eclipse-temurin:8-jdk`，`EXPOSE 8080`，
`HEALTHCHECK` 访问 `http://127.0.0.1:8080/doc.html`，`ENTRYPOINT java -jar app.jar`。

> ⚠️ 现状偏差（如实记录）：Dockerfile 里 `COPY z-mist-admin/target/z-mist-admin-1.0.0-SNAPSHOT.jar app.jar`
> 仍指向历史快照名（当前版本为 `1.0.5`），且 admin 的 `repackage` 被 skip（输出非可执行 jar）。
> 直接 `docker build` 前需修正 jar 名与启动方式，勿据此假设镜像开箱可用。

Maven Central 发布脚本见 [`_doc/003_script/deploy_maven_center.sh`](_doc/003_script/deploy_maven_center.sh)、
[`_doc/003_script/install-settings.sh`](_doc/003_script/install-settings.sh)（发布凭据经环境变量 / GPG 注入，不入库）。

---

## 📄 License

MIT License，见根 [`LICENSE`](LICENSE)。

---

## 文档目录

本项目文档统一收口在 `_doc/` 下：

- [`_doc/001_arch/`](_doc/001_arch/) — 架构文档：
  - [`00-overview.md`](_doc/001_arch/00-overview.md)
- [`_doc/002_deploy/`](_doc/002_deploy/) — 部署：
  - [`init.sql`](_doc/002_deploy/init.sql) — 建库建表初始化 SQL
  - [`01-deploy-runbook.md`](_doc/002_deploy/01-deploy-runbook.md) — admin 演示应用部署说明
- [`_doc/003_script/`](_doc/003_script/) — 运维脚本与基线记录：
  - [`build.sh`](_doc/003_script/build.sh)
  - [`demo.sh`](_doc/003_script/demo.sh)
  - [`deploy_maven_center.sh`](_doc/003_script/deploy_maven_center.sh)
  - [`e2e-mist.sh`](_doc/003_script/e2e-mist.sh)
  - [`install-settings.sh`](_doc/003_script/install-settings.sh)
  - [`migrate_package.py`](_doc/003_script/migrate_package.py) — 包名迁移到 `com.zifang.z.mist.*` 的脚本
  - [`package.sh`](_doc/003_script/package.sh)
  - [`对齐前_基线.txt`](_doc/003_script/对齐前_基线.txt) — 对齐 z-boot 家族标准前的构建/测试/体检基线
- `_doc/004_skill/` — AI skill 定义（目前为空目录，暂无 skill）

_Maintained by the z-opc-foundation organization._

---

<!-- z-opc-foundation-sibling-registry:v1 -->
<!-- z-opc-foundation-sibling-registry:v1 -->
## 🔗 兄弟仓全景（z-opc-foundation 组织）

本仓隶属于 [z-opc-foundation](https://github.com/orgs/z-opc-foundation/repositories) 组织——一人公司基座的全部自研件（现存 93 仓，含私有仓；口径 2026-12-30 实读 lead 兄弟仓清单）。
> 产品成线后迁出本组织的仓（z-biz-erp / z-biz-rpa 迁入 [z-biz](https://github.com/orgs/z-biz) 组织）不在本清单内；已退役仓（z-agent-proxy / z-kb / z-ontology）迁至 [z-trash](https://github.com/z-trash) 组织 archived 只读。总清单权威持有处在 [z-opc-foundation-lead](https://github.com/z-opc-foundation/z-opc-foundation-lead) `008_组织规范/005_兄弟仓清单.md`。

| 仓 | 一句话说明 |
|---|---|
| [z-agent](https://github.com/z-opc-foundation/z-agent) | 云端 Agent 平台的库与 starter——ReAct/Plan 实现 + 注册中心 + REST 网关 + 只读控制面 |
| [z-agent-kernel](https://github.com/z-opc-foundation/z-agent-kernel) | Agent 框架基座——消息/工具/记忆/provider/会话 SPI + 轻量默认实现（纯 POJO 无 Spring） |
| [z-arthas](https://github.com/z-opc-foundation/z-arthas) | 纯 z-util 生态的 Java 在线诊断工具（对标 Arthas；原名 arthas，2026-12-24 正名）——attach 运行中 JVM，watch/trace/stack/monitor/tt/jad/dump/redefine/mc/ext；1.5.0 纯反射接入 z-jvm guest VM |
| [z-asset](https://github.com/z-opc-foundation/z-asset) | 企业资产台账——实物设备全生命周期 + 域名/证书/许可到期提醒 |
| [z-beat](https://github.com/z-opc-foundation/z-beat) | 轻量服务端日志采集代理（Z-BEAT）——按 z-observer 帧协议采集上报，配 z-observer / z-olap 消费 |
| [z-biz](https://github.com/z-opc-foundation/z-biz) | 商务外壳域——客户/合同/票据/对账四聚合 |
| [z-boot](https://github.com/z-opc-foundation/z-boot) | Spring Boot Starter 聚合仓 + 版本权威（火车制）——唯一消费入口 z-boot-parent |
| [z-bot](https://github.com/z-opc-foundation/z-bot) | 本地 agent 应用——终端 CLI + HTTP/SSE web 控制台 + 多通道 gateway（飞书/钉钉/webhook） |
| [z-cache](https://github.com/z-opc-foundation/z-cache) | RESP2 协议兼容的分布式内存缓存——Java 8 + Netty，Redis 客户端零修改直连 |
| [z-camuda](https://github.com/z-opc-foundation/z-camuda) | 【已退役·归档】基于 Camunda 的工作流封装层（原 z-wf 改名，与现行 z-wf 无共同历史） |
| [z-chaos](https://github.com/z-opc-foundation/z-chaos) | 纯 z-util 生态的 Java 混沌工程/故障注入工具（对标 ChaosBlade 的 JVM 方法级注入面）——attach 运行中 JVM，不改代码不重启，对指定类/方法注入延迟/异常/返回空值/比例抽样故障，destroy/reset 秒级回滚字节码 |
| [z-cognition](https://github.com/z-opc-foundation/z-cognition) | 业务认知域/认知舱——术语/概念/证据链 + memory/kb/ontology 渐进式模块 |
| [z-community](https://github.com/z-opc-foundation/z-community) | 社区线——技术社区/学习专栏/市场资源（自 z-team-org-community 独立成仓） |
| [z-config](https://github.com/z-opc-foundation/z-config) | 分布式配置中心 + 服务注册中心（类 Nacos）——Netty 长连接推送 + React 控制台 |
| [z-coord](https://github.com/z-opc-foundation/z-coord) | 分布式协调基础层（Raft 共识 + MVCC KV + Lease + Watch + Txn + 选主/锁/服务注册 recipe）——对标 etcd/ZooKeeper 内核，z-opcs/z-rpc 已依赖 |
| [z-crm](https://github.com/z-opc-foundation/z-crm) | 客户关系管理（CRM）——客户/联系人/商机/跟进/线索/合同/回款/任务/工单 9 表 + 总览统计，一个依赖拿到全套 `/api/crm/**` 与 `/z-crm/*` 前端面 |
| [z-ctc](https://github.com/z-opc-foundation/z-ctc) | 4A 中心——认证/授权/账户/审计，多租户 JWT + SSO 跨子域 |
| [z-db](https://github.com/z-opc-foundation/z-db) | 自研 Java 17 嵌入式关系型数据库——SQL/索引/事务/WAL+快照持久化 + JDBC 驱动 |
| [z-depot](https://github.com/z-opc-foundation/z-depot) | 自研制品仓库——Maven/npm/OCI 镜像与通用制品托管，替代外部 Nexus（2026-12-30 建仓并推送骨架） |
| [z-dms](https://github.com/z-opc-foundation/z-dms) | 数据源管控底座——统一登记、统一建池、统一探活、变更统一推送 |
| [z-docdb](https://github.com/z-opc-foundation/z-docdb) | 轻量嵌入式文档数据库（JSON 文档 + 过滤器 + 更新算子 + 二级索引 + 聚合）——存储引擎复用 z-util-kv，零第三方运行时依赖 |
| [z-env](https://github.com/z-opc-foundation/z-env) | 本地中间件与基础设施环境——31 个 docker-compose 场景 + make 一键运维 |
| [z-erp](https://github.com/z-opc-foundation/z-erp) | 进销存（ERP）全栈独立仓——物料/供应商/仓库/库存/采购/销售/退货/调拨/盘点 17 表 + 总览，出入库校验库存走事务回滚（⚠ 2026-11-18 旧 z-erp 迁入 z-biz 更名 z-biz-erp；本仓为 2026-12-19 同名重建新仓，与旧仓无共同历史） |
| [z-etl](https://github.com/z-opc-foundation/z-etl) | ETL 引擎——DataX 式线性作业 + Flink 式 DAG 流管道（键控状态/水位/窗口） |
| [z-ext](https://github.com/z-opc-foundation/z-ext) | Java 扩展点框架——@ExtPoint/@ExtImpl 运行期选实现，五档侵入方式 |
| [z-fms](https://github.com/z-opc-foundation/z-fms) | 新制造财务管理系统（FMS）——总账/凭证/科目/账簿/结账/应收应付/往来/资金/费用/成本/固定资产/工资/预算/发票税务/报表/分析/驾驶舱 16 域 + z-meta 元数据仓，`/api/fms/**` 与 `/z-fms/*` |
| [z-frontend-chart](https://github.com/z-opc-foundation/z-frontend-chart) | 平台共享图表包 @yuku123/z-frontend-chart——自研零依赖 Canvas 2D 引擎（16 类图型）+ ECharts 适配层 + ChartOption 契约（2026-12-19 自 z-frontend-render 隔离；0.3.0 图型大扩展） |
| [z-frontend-common](https://github.com/z-opc-foundation/z-frontend-common) | 全仓共享前端基座——AppLayout/LoginPage 等前端规范的唯一承载 |
| [z-frontend-markdown](https://github.com/z-opc-foundation/z-frontend-markdown) | Markdown 通用共享组件包（npm）——MarkdownLiveEditor/NoteMarkdown/MermaidBlock 单一真源 |
| [z-frontend-render](https://github.com/z-opc-foundation/z-frontend-render) | 平台共享前端渲染引擎——后端 schema 是唯一事实源，报表与低代码共用 |
| [z-graph](https://github.com/z-opc-foundation/z-graph) | 独立图数据库——MVCC 版本链存储 + OpenCypher 子集 + Bolt 风格协议 + React 控制台 |
| [z-gw](https://github.com/z-opc-foundation/z-gw) | 自研高性能 API 网关——Netty 手写运行时，Route/Predicate/Filter 模型可嵌 Spring Boot |
| [z-indexer](https://github.com/z-opc-foundation/z-indexer) | 【已抛弃·不克隆】代码索引服务——仓库注册表 + 定时重建索引 + 符号/调用链查询（CEO 2026-12-16 口径已抛弃，能力归 z-cognition 承接） |
| [z-introduce](https://github.com/z-opc-foundation/z-introduce) | 组织仓库展示站——全仓实测元数据汇总成可搜索静态站点 |
| [z-jvm](https://github.com/z-opc-foundation/z-jvm) | 用 Java 写的迷你 JVM——自研类加载 + 字节码解释器 + 宿主互操作；1.1.0 带 guest 诊断桥（可被 z-arthas attach 观测与热替换） |
| [z-kv](https://github.com/z-opc-foundation/z-kv) | 自研 Java 17 嵌入式有序 KV 引擎——LSM-Tree/WAL/SSTable/Bloom 过滤/快照/写批/分级压缩，零第三方运行时依赖（2026-12-30 建仓并推送；此前本地无 .git） |
| [z-laya](https://github.com/z-opc-foundation/z-laya) | 本地决策模型服务与语料/训练管理台——Jev 兼容的结构化判定（choice/score/noul 带概率），自养语料与模型（2026-12-30 建仓并推送；此前本地无 .git） |
| [z-lc](https://github.com/z-opc-foundation/z-lc) | 低代码平台——DB 驱动通用 CRUD 引擎 + 报表/模型设计框架 |
| [z-llm-agent](https://github.com/z-opc-foundation/z-llm-agent) | CLI Agent 服务化——把本机 CLI agent（CC/Hermes/Qoder 等）暴露成 OpenAI 兼容对话 API |
| [z-llm-gateway](https://github.com/z-opc-foundation/z-llm-gateway) | LLM 网关——OpenAI/Anthropic 双协议面 + 多 vendor 凭据池、限流与 token 记账 |
| [z-llm-msghub](https://github.com/z-opc-foundation/z-llm-msghub) | msgHub 中心消息路由——WebSocket 中心枢纽 + Agent 侧客户端 SDK |
| [z-mcp](https://github.com/z-opc-foundation/z-mcp) | MCP 服务端 + 上游聚合网关——Java 8 手写协议层，Spring Boot 自动装配 |
| [z-meta](https://github.com/z-opc-foundation/z-meta) | 元数据管理平台——租户/应用/接口清单登记 + @BizModel 业务模型采集 |
| [z-mill](https://github.com/z-opc-foundation/z-mill) | 资料磨坊——全格式文档转 Markdown/JSON/纯文本/HTML（对标 MinerU） |
| [z-mist](https://github.com/z-opc-foundation/z-mist) | KMS 分布式密钥/秘密管理平台——集中加密存储 + Netty 协议 + starter 嵌入 **（本仓）** |
| [z-mq](https://github.com/z-opc-foundation/z-mq) | 自研分布式消息队列——NameServer+Broker+Store，形状对标 RocketMQ、自有 Netty 协议 |
| [z-msg](https://github.com/z-opc-foundation/z-msg) | 多通道消息 + WebSocket 实时下发基础设施——短信/邮件/站内信/Webhook/IM 平台 |
| [z-observer](https://github.com/z-opc-foundation/z-observer) | 可观测性域——指标/日志/链路 + 告警引擎 |
| [z-olap](https://github.com/z-opc-foundation/z-olap) | 自研 Java 17 嵌入式列式分析与日志数仓——时间分区/WAL/列式压缩段 + SQL 分析查询 + 保留与压缩 |
| [z-opc](https://github.com/z-opc-foundation/z-opc) | 一人公司统一后端+统一前端——单 JVM all-in-one 承载协作/Agent/RPA/交易/资产等业务域与自研中间件 |
| [z-opc-foundation-lead](https://github.com/z-opc-foundation/z-opc-foundation-lead) | 组织治理大脑——事实表、强制规范、跨仓工具集、新机器恢复钥匙（本清单权威持有处） |
| [z-opcs](https://github.com/z-opc-foundation/z-opcs) | 任务撮合/服务市场——用户付费发布诉求，持有者接单完成，金额自动瓜分 |
| [z-ops](https://github.com/z-opc-foundation/z-ops) | 个人公司运维平台——部署单元/镜像构建/WebShell/K8s 巡检 + Ops Agent 执行器 |
| [z-oss](https://github.com/z-opc-foundation/z-oss) | 对象存储服务——自持 local 后端 + aliyun/s3 对接层，starter 注入 OssTemplate |
| [z-product](https://github.com/z-opc-foundation/z-product) | 产品设计信息汇总仓（开发域 PM 工件） |
| [z-qa](https://github.com/z-opc-foundation/z-qa) | 步骤式 API 链路测试平台——用例/计划/执行/报告/质量看板（对标 TestRail·MeterSphere） |
| [z-rpc](https://github.com/z-opc-foundation/z-rpc) | Java 8 + Netty RPC 框架——微内核 + SPI 插件化，形状参照 Dubbo/gRPC |
| [z-rtc](https://github.com/z-opc-foundation/z-rtc) | 生产级实时音视频基础层（WebRTC 信令 + SDP/ICE 协商 + SFU 房间转发 + 媒体轨道模型）——对标 LiveKit/Janus 传输面，JDK 17 + Netty，与 z-voice-demo（ASR/TTS 对话）分工不重叠 |
| [z-schedule](https://github.com/z-opc-foundation/z-schedule) | 分布式任务调度中枢（对标 XXL-Job）——选主 + 时间环排期，starter 嵌入宿主 |
| [z-script](https://github.com/z-opc-foundation/z-script) | 多 DSL 脚本平台 + Mock 平台——沙箱执行/版本灰度/可注册 MCP Tool，starter 内嵌 |
| [z-search](https://github.com/z-opc-foundation/z-search) | 自研 Java 17 全文检索与分析引擎——ES 风格 REST API + 控制台 |
| [z-security](https://github.com/z-opc-foundation/z-security) | 安全线缝合层（原名 z-biz-security，2026-12-15 正名）——场景化策略注册 + 四段流水线缝合与拦截判定 |
| [z-security-audit](https://github.com/z-opc-foundation/z-security-audit) | 审计与合规留痕（数据安全线留痕段）——事件模型 + 哈希链 + 事件出口 SPI + 留存期策略（原 z-audit，2026-12-21 核实 org 内已更名） |
| [z-security-baseline](https://github.com/z-opc-foundation/z-security-baseline) | 终端基线合规引擎（终端安全线预防面）——规则库 + 只读探针 + 判定 + 评分 + 报告 + CLI |
| [z-security-cloud](https://github.com/z-opc-foundation/z-security-cloud) | 云安全态势与权限治理工作台（安全线云原生面）——CSPM 配置检查 + CIEM 权限治理 + 暴露路径 |
| [z-security-compliance](https://github.com/z-opc-foundation/z-security-compliance) | 安全合规与治理工作台（安全线编排系统）——等保2.0/ISO27001 控制项 → 跨仓证据 → 四态评估 + 差距分析 |
| [z-security-detect](https://github.com/z-opc-foundation/z-security-detect) | 端点检测引擎（终端安全线判别面）——规则库 + 条件求值 + 窗口阈值 + 告警抑制 |
| [z-security-forensics](https://github.com/z-opc-foundation/z-security-forensics) | 终端取证引擎（终端安全线复盘面）——证据链 + 时间线 + 可核验取证包 |
| [z-security-llm](https://github.com/z-opc-foundation/z-security-llm) | LLM 应用安全守卫与评测工作台（安全线 AI 攻击面）——四点位护栏 + 工具分级策略 + 红队评测 |
| [z-security-mask](https://github.com/z-opc-foundation/z-security-mask) | 脱敏与遮蔽引擎（数据安全线脱敏段）——按敏感命中位置遮蔽，策略即数据（原 z-mask，2026-12-21 核实已更名） |
| [z-security-network](https://github.com/z-opc-foundation/z-security-network) | 网络安全策略审计台（安全线网络面）——规则表审计 + 遮蔽/冗余 + 推断暴露面 + 分段合规 |
| [z-security-redteam](https://github.com/z-opc-foundation/z-security-redteam) | 紫队与检测覆盖度工作台（安全线红队侧）——威胁画像 + 假设 + 覆盖度 + 检测工程待办 |
| [z-security-response](https://github.com/z-opc-foundation/z-security-response) | 响应处置引擎（终端安全线动手面）——剧本 + 审批闸 + 执行器 + 回滚 |
| [z-security-secret](https://github.com/z-opc-foundation/z-security-secret) | 凭据泄露检测台（安全线 secret 扫描面）——规则 + 掩码指纹 + 白名单 + 准入闸（不存原文不验活） |
| [z-security-sense](https://github.com/z-opc-foundation/z-security-sense) | 敏感识别与分类分级引擎（数据安全线底座）——规则目录 + 可插拔识别器 + 分类分级（原 z-sense，2026-12-21 核实已更名） |
| [z-security-supplychain](https://github.com/z-opc-foundation/z-security-supplychain) | 软件供应链安全与准入工作台（安全线供应链面）——SBOM + 依赖漏洞 + 许可证 + 制品验签 + 准入闸 |
| [z-security-telemetry](https://github.com/z-opc-foundation/z-security-telemetry) | 终端采集与遥测引擎（终端安全线事实来源）——事件模型 + 5 类探测器 + 编排 + 去重 + NDJSON 导出 |
| [z-security-threatintel](https://github.com/z-opc-foundation/z-security-threatintel) | 威胁情报与狩猎工作台（终端安全线情报面）——IOC 库 + 导入校验 + 指标比对 + 狩猎 |
| [z-security-threatmodel](https://github.com/z-opc-foundation/z-security-threatmodel) | 威胁建模与风险评估工作台（安全线设计期）——DFD + STRIDE + 攻击树 + DREAD + 覆盖矩阵 |
| [z-security-vuln](https://github.com/z-opc-foundation/z-security-vuln) | 脆弱性管理工作台（安全线处置闭环）——漏洞/资产目录 + 状态机 + SLA + 例外到期 + 逾期复测 |
| [z-security-watermark](https://github.com/z-opc-foundation/z-security-watermark) | 水印引擎（数据安全线水印段）——显式文字/图片隐写/盲水印，三种技术成对「打+验」（原 z-watermark，2026-12-21 核实已更名） |
| [z-skill](https://github.com/z-opc-foundation/z-skill) | Skill 平台聚合器——归一化各家 Skill 形状，再按各家 API 形状发回 |
| [z-surl](https://github.com/z-opc-foundation/z-surl) | 短网址服务——短码生成/解析/命中统计，starter 一行集成 |
| [z-task](https://github.com/z-opc-foundation/z-task) | 任务协作平台——项目空间/看板/任务卡片（看板范式，对标 Trello·Teambition） |
| [z-team](https://github.com/z-opc-foundation/z-team) | 数字员工协同域——全栈独立仓，自 z-opc 毕业 |
| [z-trade](https://github.com/z-opc-foundation/z-trade) | 交易域独立仓——自 z-opc reactor 迁出 |
| [z-training](https://github.com/z-opc-foundation/z-training) | 培训线——课程/路径/考试/素材/视频/积分（自 z-team-org-learning 独立成仓并更名 training） |
| [z-tsdb](https://github.com/z-opc-foundation/z-tsdb) | 自研 Java 17 嵌入式时序数据库——标签索引/时间分区/WAL/列式压缩段 + 降采样聚合 |
| [z-util](https://github.com/z-opc-foundation/z-util) | 底层 Java 工具库——89 个模块 POM，Java 8/17 口径，按需引用按需升级 |
| [z-vector](https://github.com/z-opc-foundation/z-vector) | 自研 Java 向量数据库——嵌入式+可独立部署，ANN+Payload 过滤，兼容 Qdrant REST |
| [z-voice-demo](https://github.com/z-opc-foundation/z-voice-demo) | 语音链路 demo——流式识别→kernel LLM→流式 TTS→可打断 的契约验证实现 |
| [z-webide](https://github.com/z-opc-foundation/z-webide) | 企业级 WebIDE 后端——Git 仓/共享目录秒变 code-server 实例，全生命周期管理 |
| [z-wf](https://github.com/z-opc-foundation/z-wf) | 自研流程引擎——不依赖 Camunda/Flowable，定义层与运行时全自研 |
