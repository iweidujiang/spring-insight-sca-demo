# spring-insight-sca-demo

独立的 Spring Cloud Alibaba（Nacos）微服务演示工程，通过 Maven 依赖使用开源监测工具 **[Spring Insight](https://github.com/iweidujiang/spring-insight)**。

本 Compose **只起业务微服务**；`insight-server` 请另用 Docker / jar 单独启动。

## 架构

```text
本工程微服务（gateway / order / product / user / loyalty）
        │  依赖：spring-insight-agent-starter（Maven Central 或本地）
        │  配置：spring.insight.server-url → 宿主机上的 Server
        ▼
外部 insight-server:9966   ← 你先单独启动（compose.dev 本地构建 / GHCR / jar）
```

## 前置条件

1. **JDK 21**、Docker Compose v2  
2. **本机已启动 Nacos**（本 Demo **不再**用 compose 拉起 Nacos）  
3. **已单独启动 Spring Insight Server**（本 Demo 不包含 Server）

**开发联调（测本机改过的 Server / sqlite）：** 在 `spring-insight` 仓库根目录：

```bash
mvn -pl insight-server -am package -DskipTests
docker compose -f compose.dev.yaml up -d --build
# 可选：$env:INSIGHT_STORAGE_MODE="file"|"memory"|"sqlite"
curl -sS http://localhost:9966/api/v1/health
```

**已发布镜像：**

```bash
docker run --rm -p 9966:9966 \
  -e SPRING_INSIGHT_SERVER_STORAGE_MODE=file \
  -e SPRING_INSIGHT_SERVER_STORAGE_FILE_PATH=/data/spans.json \
  -v spring-insight-data:/data \
  ghcr.io/iweidujiang/spring-insight-server:1.2.0
```

> 开发测 JVM 曲线时请用本机 `compose.dev.yaml` 起的 Server SNAPSHOT（含 JVM 接收接口），不要用过旧的 GHCR tag。

4. 业务侧解析 `spring-insight-agent-starter:0.9.0-SNAPSHOT`（与 Insight `agent.version` 对齐；含 SQL 语句名、Rabbit 生产/消费追踪）。SNAPSHOT 需先本地 install：

```powershell
# 在 spring-insight 仓库根目录执行
git checkout main
mvn -pl spring-insight-agent-starter -am install "-DskipTests" "-Dskip.ui=true"
```

正式环境可用已发布的 Central 版；联调未发版能力时用本号 SNAPSHOT。  
5. 配置 `.env`：

```bash
cd spring-insight-sca-demo
cp .env.example .env
# 编辑：MAVEN_REPO、DOCKER_NETWORK（默认 my-network）
```

| 变量 | 含义 |
|------|------|
| `MAVEN_REPO` | Maven **localRepository**（构建镜像时注入，解析 Starter） |
| `INSIGHT_SERVER_URL` | 容器内上报地址，默认 `http://host.docker.internal:9966` |
| `INSIGHT_INGEST_TOKEN` | 与 Server `ingest-token` 一致；Server 开启上报鉴权时必填（`compose.dev` 默认 `change-me`） |
| `DOCKER_NETWORK` | 与 Nacos 相同的外部网络（默认 `my-network`） |
| `NACOS_SERVER_ADDR` | 容器内地址（默认 `nacos-standalone:8848`） |

> Windows 路径建议用正斜杠，例如 `D:/path/to/m2`。  
> 若把 Server 容器加入同一 Docker 网并命名为 `insight-server`，可设 `INSIGHT_SERVER_URL=http://insight-server:9966`。

## 一键启动（Docker）

确认 Nacos 与 insight-server 已就绪后，在本工程根目录：

**推荐（端口被占用时会自动换到空闲端口）：**

```powershell
.\scripts\docker-up.ps1 -Build
# 需要造数 profile：
# .\scripts\docker-up.ps1 -Build -Traffic
```

脚本会写入 `.env.ports`（已 gitignore），并打印实际访问地址。仅探测端口：

```powershell
.\scripts\docker-up.ps1 -ResolveOnly
```

也可以直接 Compose：

```bash
docker compose up -d --build
```

停止（**不会**停掉外部 Nacos / insight-server）：

```bash
docker compose down
```

可选持续造数：

```bash
docker compose --env-file .env --env-file .env.ports --profile traffic up -d
```

## 访问地址

| 用途 | URL（默认） |
|------|-----|
| **Insight 控制台**（外部） | http://localhost:9966/ |
| 业务网关 | http://localhost:8080/ |
| 造数 | http://localhost:8080/order/create?userId=1&productId=1 （订单服务日志含同一条链路编号，形如 `traceId=...`） |
| RestTemplate 造数 | http://localhost:8080/order/ping-rt?productId=1 （CLIENT `component=RestTemplate`，`remoteService=sca-product`） |
| RestClient 造数 | http://localhost:8080/order/ping-rc?productId=1 （CLIENT `component=RestClient`；直连时 remoteService 为 host） |
| OkHttp 造数 | http://localhost:8080/order/ping-okhttp?productId=1 （CLIENT `component=OkHttp`；直连商品服务，remoteService 为 host） |
| JDK HttpClient 造数 | http://localhost:8080/order/ping-jdkhttp?productId=1 （CLIENT `component=JdkHttpClient`；直连商品服务，remoteService 为 host） |
| JDBC 慢查询 | http://localhost:8080/call-jdbc-slow?ms=600 （order→user H2；亦支持 `/order/jdbc-slow`） |
| JDBC 错误 | http://localhost:8080/call-jdbc-error （亦支持 `/order/jdbc-error`） |
| JDBC 快查询 | http://localhost:8080/call-jdbc-fast （默认阈值下无 JDBC Span） |
| JDBC 字面量（预览打码） | http://localhost:8080/call-jdbc-literal?name=widget-a （SQL 含引号值；默认预览应显示 `?`） |
| JDBC 语句名（MyBatis） | http://localhost:8080/call-jdbc-mapper?ms=600 （亦支持 `/order/jdbc-mapper`；SQL 链路带 Mapper 方法名） |
| Redis 多命令 | http://localhost:8080/call-redis-mix （order→user Redis；亦支持 `/order/redis-mix`） |
| Redis GET / SET / HGET | http://localhost:8080/call-redis-get 等；错误：http://localhost:8080/call-redis-error |
| Rabbit 生产+消费 | http://localhost:8080/call-rabbit-roundtrip （order 生产 → user Listener；同 Trace） |
| Rabbit 仅生产 / 错误消费 | http://localhost:8080/call-rabbit-publish 、http://localhost:8080/call-rabbit-error |
| Kafka 生产+消费 | http://localhost:8080/call-kafka-roundtrip （order 生产 → user 监听；同 Trace） |
| Kafka 仅生产 / 错误消费 | http://localhost:8080/call-kafka-publish 、http://localhost:8080/call-kafka-error |
| 环境 dev | http://localhost:8080/call-env-dev （网关 + 订单 + 商品，都是 dev） |
| 环境 prod | http://localhost:8080/call-env-prod （网关不带环境；用户 + 积分是 prod） |
| HTTP 失败（告警造数） | http://localhost:8080/call-http-error （sca-order 500，抬高错误率） |
| HTTP 成功（告警恢复） | http://localhost:8080/call-http-ok |
| 告警 Webhook 收件箱 | http://localhost:8080/insight-alert/webhook （网关或 order，POST）；查看：http://localhost:8080/insight-alert/recent |
| 外部 Nacos | http://localhost:38848/nacos |

```bash
curl -sS "http://localhost:9966/api/v1/health"
curl -sS "http://localhost:9966/api/v1/ui/services"
curl -sS "http://localhost:9966/api/v1/ui/dependencies"
```

造数后约等 5 秒（Agent 异步批量上报）再刷新控制台。

### 两个环境（顶栏筛选）

| 服务 | 环境 |
|------|------|
| 网关 | 不带。它的调用只出现在「全部」 |
| 订单、商品 | `dev` |
| 用户、积分 | `prod` |

| 场景 | 地址 | 期望 |
|------|------|------|
| 只看 dev | http://localhost:8080/call-env-dev | 订单调用商品；响应 `env=dev`。顶栏选 dev 能看到这条链路和订单→商品；选 prod 看不到 |
| 只看 prod | http://localhost:8080/call-env-prod | 用户调用积分；响应 `env=prod`。顶栏选 prod 能看到这条链路和用户→积分；选 dev 看不到 |
| 两边都有 | http://localhost:8080/order/create?userId=1&productId=1 | 同一条链路里订单是 dev、用户是 prod，选哪边都会留下它 |

IDE 直连网关时把主机端口换成 `18080`。需要当前代码里的顶栏筛选时，监测中心用本仓开发线启动，不要用已发布的 `2.3.0`。

### JDBC 追踪（sca-user 内置 H2）

本工程父 POM `spring.insight.agent.version=0.9.0-SNAPSHOT`；**sca-user** 开启：

```yaml
spring.insight.jdbc-tracing-enabled: true
spring.insight.jdbc-slow-threshold-ms: 500
```

种子表 `demo_item`（widget-a/b/c，stock 100/50/0）。推荐经网关→order→user，便于看完整瀑布：

| 场景 | 地址 | 期望（user 侧） |
|------|------|----------------|
| 慢 SQL | http://localhost:8080/call-jdbc-slow?ms=600 | CLIENT/`JDBC`，耗时 ≥600ms，`db.slow=true` |
| 错误 | http://localhost:8080/call-jdbc-error | JDBC Span `ERROR` / `SQL_ERROR` |
| 快 SELECT | http://localhost:8080/call-jdbc-fast | **无** JDBC Span（成功且 &lt;500ms） |
| MyBatis 语句名 | http://localhost:8080/call-jdbc-mapper?ms=600 | CLIENT/`JDBC`，标签 `db.mapper=DemoItemMapper.findAllSlow`，另有完整方法路径 |

也可直连 user：`http://localhost:18083/user/jdbc/slow`（IDE 启动时端口）或 Docker 映射后的 order 端口下同路径。  
成功全报：user yml 设 `jdbc-slow-threshold-ms: 0` 后重启再打 `/jdbc-fast`。

拓扑被调方应为短名 `h2:mem:sca_user_demo`（不是整段 `jdbc:h2:mem:…`）。点进该节点会按**外部依赖**展示指向它的 CLIENT Span。  
若链路列表为空：检查筛选是否还停在某个服务/库名上——清空服务筛选即可；仪表盘「链路总数」实际统计的是 Span 条数。

### Redis 追踪（sca-user → Redis）

**sca-user** 依赖 `spring-boot-starter-data-redis`，并开启：

```yaml
spring.insight.redis-tracing-enabled: true
spring.insight.redis-slow-threshold-ms: 0   # 造数时成功命令也上报，便于缓存页「按命令」
```

Compose 服务名为 **`sca-demo-redis`**（宿主机默认 `6380→6379`，避免占本机 6379，也避免与共享网络上其它 `redis` 撞名）。容器内 sca-user 连 `sca-demo-redis:6379`（无密码）。  
IDE 本地默认连 `127.0.0.1:6379`；若本机 Redis 有密码，设环境变量 `SPRING_DATA_REDIS_PASSWORD`。

| 场景 | 地址 | 期望（user 侧） |
|------|------|----------------|
| 多命令 | http://localhost:8080/call-redis-mix | SET / GET / HSET / HGET / INCR / DEL 等多条 REDIS Span |
| GET | http://localhost:8080/call-redis-get | REDIS GET |
| SET | http://localhost:8080/call-redis-set | REDIS SET |
| HGET | http://localhost:8080/call-redis-hget | HSET + HGET |
| 错误 | http://localhost:8080/call-redis-error | HGET WRONGTYPE → ERROR |

约 5 秒后打开控制台 **缓存** 页：KPI 有数据，「按命令」可见 GET/SET/HGET 分布。  
快捷脚本：`scripts/redis-verify.ps1`。

### Rabbit 追踪（order 生产 → user 消费）

**sca-order** / **sca-user** 依赖 `spring-boot-starter-amqp`，并开启：

```yaml
spring.insight.rabbit-tracing-enabled: true
spring.insight.rabbit-slow-threshold-ms: 0   # 生产成功也上报；消费入口始终尝试上报
```

Compose 服务名为 **`sca-demo-rabbitmq`**（宿主机默认 `5673→5672`，管理台 `15673→15672`）。容器内 order/user 连 `sca-demo-rabbitmq:5672`。  
IDE 本地默认连 `127.0.0.1:5673`（与 compose 映射一致）；也可只起 Rabbit：`docker compose up -d sca-demo-rabbitmq`。

| 场景 | 地址 | 期望 |
|------|------|------|
| 生产+消费同 Trace | http://localhost:8080/call-rabbit-roundtrip | order：`CLIENT`/`RABBITMQ`；user：`CONSUMER`/`RABBITMQ`；**同一 TraceId**；响应 `consumed=true` |
| 仅生产 | http://localhost:8080/call-rabbit-publish | order CLIENT；稍后 user CONSUMER；可查 http://localhost:8080/user/rabbit/recent |
| 消费失败 | http://localhost:8080/call-rabbit-error | user CONSUMER 为 ERROR / `RABBIT_ERROR` |

约 5 秒后在 **insight-server（建议 ≥ 2.2.0-SNAPSHOT / 发版后的 2.2.0）** 控制台核对：

| 位置 | 期望 |
|------|------|
| **拓扑** | 只有业务服务；交换机 / 队列不出现在图上 |
| **消息** | KPI 有 Span；「按目的地 / 按操作」与最近列表有数据；可点样例链路 |
| **链路详情** | 该 HTTP Trace 含 order `CLIENT`/`RABBITMQ` 与 user `CONSUMER`/`RABBITMQ`（同 TraceId）；选中消息 Span 可「同类消息」跳回消息页 |

快捷脚本：`scripts/rabbit-verify.ps1`。

### Kafka 追踪（order 生产 → user 消费）

**sca-order** / **sca-user** 依赖 `spring-kafka`，并开启：

```yaml
spring.insight.kafka-tracing-enabled: true
spring.insight.kafka-slow-threshold-ms: 0   # 生产成功也上报；消费入口始终尝试上报
```

主题 `sca.demo.orders`，消费组 `sca-demo-user`。用户服务按单条消息监听，可接上生产端的追踪头。以 `FAIL:` 开头的消息会让消费失败，且不再重试。

Compose 服务名为 **`sca-demo-kafka`**（宿主机默认 `19092`，避免占用本机 `9092`）。容器内 order/user 连 `sca-demo-kafka:9092`。  
IDE 本地默认连 `127.0.0.1:19092`；也可只起 Kafka：`docker compose up -d sca-demo-kafka`。

| 场景 | 地址 | 期望 |
|------|------|------|
| 生产+消费同 Trace | http://localhost:8080/call-kafka-roundtrip | order：`CLIENT` / `KAFKA`（`KAFKA PRODUCE sca.demo.orders`）；user：`CONSUMER` / `KAFKA`（`KAFKA CONSUME sca.demo.orders`）；**同一 TraceId**；响应 `consumed=true` |
| 仅生产 | http://localhost:8080/call-kafka-publish | order CLIENT；稍后 user CONSUMER；可查 http://localhost:8080/user/kafka/recent |
| 消费失败 | http://localhost:8080/call-kafka-error | user CONSUMER 为 ERROR / `KAFKA_ERROR` |

约 5 秒后打开该请求的链路瀑布核对。按 Topic 汇总还在后续控制台能力里，这一步先看瀑布。

快捷脚本：`scripts/kafka-verify.ps1`。

### 告警历史造数（触发 / 恢复 / 冷却结束）

父 POM 已对齐 `spring.insight.agent.version=0.9.0-SNAPSHOT`（与 spring-insight `agent.version` 一致；SNAPSHOT 先在 insight 仓 `mvn install`）。

控制台「设置 → 告警」建议临时：

- 指标：`error_rate`（或 `error_count`），阈值调低（如错误率 `5`、次数 `1`）
- 冷却：`1` 分钟（测冷却结束）；测完改回日常值
- Webhook：`http://host.docker.internal:8081/insight-alert/webhook`（Server 在 Docker、order 映射 8081 时）；本机 IDE 可写 `http://127.0.0.1:18081/insight-alert/webhook`；经网关则用 `http://127.0.0.1:8080/insight-alert/webhook`

| 场景 | 地址 | 期望 |
|------|------|------|
| 抬高错误率 | 连续访问 http://localhost:8080/call-http-error （PowerShell 见下） | 约 1 分钟内告警扫描后出现「触发」；Webhook 收件箱有 JSON |
| 恢复 | 停打 error，可多打几次 http://localhost:8080/call-http-ok ，再等一轮扫描 | 告警历史出现「恢复」 |
| 冷却结束仍异常 | 触发后再持续打 error，等过冷却 | 先「冷却结束」，再第二次「触发」 |
| 核对推送 | http://localhost:8080/insight-alert/recent | `receivedTotal` 与 `recent` 有记录 |

```powershell
# 连续造错（约 20 次）
1..20 | ForEach-Object { try { Invoke-WebRequest "http://localhost:8080/call-http-error" -UseBasicParsing | Out-Null } catch {} ; Start-Sleep -Milliseconds 200 }
```

告警扫描默认约 60 秒一轮；造数后请稍等再刷新「运维 → 告警历史」。

## 端口

| 服务 | 宿主机默认 | 环境变量 | 说明 |
|------|----------|----------|------|
| insight-server（外部） | 9966 | — | 本 compose 不管理 |
| sca-gateway | 8080 | `GATEWAY_HOST_PORT` | 业务入口 |
| sca-order | 8081 | `ORDER_HOST_PORT` | 可直连 |
| sca-demo-redis | 6380 | `REDIS_HOST_PORT` | 容器内 6379、无密码；宿主机默认 6380 |
| sca-demo-rabbitmq | 5673 / 15673 | `RABBITMQ_HOST_PORT` / `RABBITMQ_MGMT_HOST_PORT` | AMQP / 管理台；容器内 5672、15672 |
| sca-demo-kafka | 19092 | `KAFKA_HOST_PORT` | 宿主机外部监听；容器内 order/user 用 `sca-demo-kafka:9092` |
| nacos-standalone（外部） | 38848 等 | — | 本机自行维护 |

容器内端口不变（gateway `18080`、order `18081` 等）；仅映射到本机的端口可换。

## 本机 IDE 启动

1. 确保本机 Maven 已能解析 `spring-insight-agent-starter`  
2. 单独启动 Insight（Docker 或 `java -jar`，端口 9966）  
3. 确保本机 Nacos 已映射到 `127.0.0.1:38848`  
4. 再启动本工程各模块：loyalty → product → user → order → gateway  
5. 造数：http://localhost:18080/order/create?userId=1&productId=1  
6. 打开 http://localhost:9966/

### 验证 Insight ↔ Micrometer（sca-order）

`sca-order` 已加 `actuator` + `micrometer-registry-prometheus`。

造数：http://localhost:8080/order/create?userId=1&productId=1

```powershell
curl -s "http://localhost:8081/actuator/prometheus" | Select-String "spring_insight"
```

期望看到 `spring_insight_spans_accepted_total`、`spring_insight_span_seconds_*`、`spring_insight_reporter_queue_size` 等。  
同时打开 http://localhost:9966/ 应仍有拓扑/链路（与 Prometheus 互补）。

## 业务侧如何接入 Insight（本工程已配置）

```xml
<dependency>
  <groupId>io.github.iweidujiang</groupId>
  <artifactId>spring-insight-agent-starter</artifactId>
  <version>0.9.0-SNAPSHOT</version>
</dependency>
```

```yaml
spring:
  application:
    name: sca-order
  insight:
    server-url: http://localhost:9966
    # Docker profile 默认 host.docker.internal:9966，可由 INSIGHT_SERVER_URL 覆盖
    # JDBC / Redis / Rabbit / Kafka 追踪在真正访问这些资源的服务打开（本工程 user + order）
    rabbit-tracing-enabled: true   # order 生产、user 消费；默认关，Demo 已开
    kafka-tracing-enabled: true    # order 生产、user 消费；默认关，Demo 已开
    jvm-metrics:
      enabled: true   # 上报堆/GC/线程；服务详情页可看曲线
```

无需 `@EnableSpringInsight`。

## 联调测试步骤（Agent SNAPSHOT + 本机 Server）

1. **安装本地 Agent**（见上文 `mvn … install`，版本与父 POM `spring.insight.agent.version` 一致）。  
2. **启动 Server**（含 JVM 接收）：

在 `spring-insight` 仓库根目录：

```powershell
mvn -pl insight-server -am package "-DskipTests"
docker compose -f compose.dev.yaml up -d --build
curl -sS http://localhost:9966/api/v1/health
```

3. **启动 Demo**（Nacos 已就绪）：IDE 按 loyalty → product → user → order → gateway，或 `.\scripts\docker-up.ps1 -Build`。  
4. **造流量**（约等 5～10 秒让 Agent 批量上报）：

- http://localhost:8080/order/create?userId=1&productId=1
- http://localhost:8080/order/ping-rt?productId=1
- http://localhost:8080/order/ping-okhttp?productId=1
- http://localhost:8080/order/ping-jdkhttp?productId=1
- http://localhost:8080/call-jdbc-slow?ms=600
- http://localhost:8080/call-jdbc-mapper?ms=600
- http://localhost:8080/call-redis-mix
- http://localhost:8080/call-rabbit-roundtrip
- http://localhost:8080/call-kafka-roundtrip

5. **控制台核对**：打开 http://localhost:9966/  
   - 仪表盘 / 拓扑有 `sca-order`、`sca-user` 等  
   - 链路列表能打开瀑布  
   - **缓存**页「按命令」可见 GET / SET / HGET 等（需 Redis 已起）  
   - **消息**页有 Rabbit KPI / 按目的地（需 RabbitMQ 已起）；**拓扑**只有业务服务，不出现交换机 / 队列  
   - Rabbit roundtrip 对应 Trace 含 order `CLIENT` 与 user `CONSUMER`（同 TraceId）  
   - Kafka roundtrip 对应 Trace 含 order `CLIENT`/`KAFKA` 与 user `CONSUMER`/`KAFKA`（同 TraceId；需 Kafka 已起）  

6. **JVM 曲线**（需 `jvm-metrics.enabled=true`，本工程各服务已开）：  
   - 控制台进入 **服务详情**（如 `sca-order`）  
   - 应看到「JVM 运行时」堆 / GC / 线程图  
   - 或 API：`curl -sS "http://localhost:9966/api/v1/ui/services/sca-order/jvm-metrics?hours=24"`，`found` 应为 `true`  
7. **可选 Micrometer**：`curl -s "http://localhost:8081/actuator/prometheus" | Select-String "spring_insight"`

## Docker 构建说明

- 构建 context 为本仓库根目录；通用脚本为 `Dockerfile.service`。  
- 通过 Compose `additional_contexts.m2repo` 注入本机 Maven 仓库，从而解析 `spring-insight-agent-starter`。  
- **本 compose 不再包含 insight-server**；开发用 `compose.dev.yaml`，或用 GHCR / jar 单独启动。

## 说明

- **存储只在 insight-server**：不要把 `spring.insight.server.storage.*` 写到各微服务。业务侧只需 `server-url`。  
- 升级 Agent：改 `spring.insight.version` 后本地 `mvn install`，再重建本 Demo 镜像即可。
