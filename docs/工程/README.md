# 工程组织与开发约定

## 目录

| 入口 | 内容 |
| --- | --- |
| [父工程 POM](../../pom.xml) | 聚合构建、公共版本与编译配置 |
| [app POM](../../missionbook-app/pom.xml) | 模块装配、HTTP 运行环境与打包 |
| [site POM](../../missionbook-site/pom.xml) | 普通业务模块的依赖示例 |
| [分期实施方案](../设计/分期实施方案.md) | 尚待实现的产品能力、约束与验收场景 |

## 模块职责与包名

采用 Maven 多模块组织同一个 Spring Boot 应用。每个子模块拥有独立 `pom.xml` 和 `src` 目录；模块内部仍按 Java 包组织代码。

| 模块 | Java 基础包 | 职责与当前状态 |
| --- | --- | --- |
| `missionbook-app` | `chat.liuxin.missionbook` | 唯一启动入口、应用配置与模块装配 |
| `missionbook-common` | `chat.liuxin.missionbook.common` | 跨模块共享 Java 类型的预留模块；不依赖 Spring、数据库或业务模块 |
| `missionbook-storage` | `chat.liuxin.missionbook.storage` | 文件上传、读取、删除与临时授权的职责骨架 |
| `missionbook-user` | `chat.liuxin.missionbook.user` | 用户、身份、会话、设备与权限的职责骨架 |
| `missionbook-site` | `chat.liuxin.missionbook.site` | 官网配置、介绍、帮助页面与 FAQ 的职责骨架 |
| `missionbook-notification` | `chat.liuxin.missionbook.notification` | 公告、用户消息与已读状态的职责骨架 |
| `missionbook-release` | `chat.liuxin.missionbook.release` | 版本发布、更新检查与安装包的职责骨架 |
| `missionbook-backup` | `chat.liuxin.missionbook.backup` | 完整备份快照的上传、核验、查询与删除职责骨架 |
| `missionbook-sync` | `chat.liuxin.missionbook.sync` | 增量变更、回执、冲突与删除传播的职责骨架 |

每个业务基础包中的 `package-info.java` 保存模块职责，并让尚无业务类的包也能进入版本管理。Controller、Service、数据库访问与具体存储实现尚未建立。AI 和计费属于二期，当前不创建占位应用或接口。

## 依赖关系

以下箭头表示当前 POM 中的实际依赖。所有模块都继承根父工程；继承关系不画入依赖图。

```mermaid
flowchart TD
  APP[missionbook-app] --> USER[user]
  APP --> SITE[site]
  APP --> NOTICE[notification]
  APP --> RELEASE[release]
  APP --> BACKUP[backup]
  APP --> SYNC[sync]
  APP --> COMMON[common]
  USER --> COMMON
  SITE --> COMMON
  NOTICE --> COMMON
  RELEASE --> COMMON
  BACKUP --> COMMON
  SYNC --> COMMON
  SITE --> STORAGE[storage]
  RELEASE --> STORAGE
  BACKUP --> STORAGE
  SYNC --> STORAGE
  STORAGE --> COMMON
```

app 直接依赖全部业务模块，存储模块由需要文件能力的业务模块传递引入。业务模块之间目前无直接依赖；将来确有跨模块调用时，声明单向依赖并经公开 Service 协作，避免直接访问其他模块的持久层。common 不依赖任何内部模块；storage 只依赖 common。

官网内容、公告和版本分别归 site、notification、release 管理。官网前端可以分别请求这三类 API，共用已发布数据。备份保存完整快照，同步交换增量变更，两者共用存储基础能力并分别维护自己的业务规则。

storage 当前只定义职责，未实现或承诺某个供应商、加密方式、存储配额或访问授权。备份归属与下载权限由 backup 判断，安装包是否公开由 release 判断，业务规则不放入 storage。

## 父工程与子模块 POM

| 配置 | 放在哪里 | 作用 |
| --- | --- | --- |
| Spring Boot 父版本、Java 版本、编译配置 | 根 POM | 所有子模块继承统一配置 |
| `<modules>` | 根 POM | 声明一起参与 Maven 构建的子模块 |
| `<dependencyManagement>` | 根 POM | 约定内部模块版本；Spring 依赖版本继承 Boot 的管理 |
| `<dependencies>` | 各子模块 POM | 声明该模块实际使用的依赖 |
| `spring-boot-maven-plugin` | app POM | 生成可执行 Jar；普通业务模块不启用 |

根 POM 的 `packaging` 为 `pom`，没有普通 `<dependencies>`，避免把某个业务模块自动加入所有子模块甚至加入它自身。子模块均使用 `jar`，继承 `chat.liuxin:missionbook:0.0.1-SNAPSHOT`。

业务模块当前显式声明 `spring-web` 与 `spring-context`，用于后续 Controller、Service 等代码。app 声明 `spring-boot-starter-webmvc`，提供运行整个应用的 Web 环境；声明 Actuator 与 MVC 测试依赖。common 保持标准 Java，storage 当前只声明 common。

目前没有使用 Lombok 注解，因此不引入 Lombok 依赖或注解处理器。后续模块实际使用它时，在该模块声明依赖，并为 Java 25 显式配置注解处理器；版本可继续使用 Boot 管理的版本。

后续增加一个 Maven 模块时，依次完成：

1. 在工程根目录创建 `missionbook-业务名`，配置父 POM 与独立 `artifactId`。
2. 根 POM 的 `<modules>` 登记目录，在 `<dependencyManagement>` 管理内部依赖版本。
3. 声明模块自己使用的依赖；需要装配到应用时，在 app 或实际调用模块中添加依赖。
4. 在 `src/main/java/chat/liuxin/missionbook/业务名` 中创建基础包，刷新 IDEA 的根 Maven 工程。

父 POM 的 `artifactId` 是 `missionbook`；子模块自己的 `artifactId` 必须独立，例如 `missionbook-backup`。两者写成相同坐标会导致聚合构建报重复项目。

## 代码放置与配置

例如后续实现官网内容接口时，代码放在：

```text
missionbook-site/
├── pom.xml
└── src/main/java/chat/liuxin/missionbook/site/
    ├── package-info.java        当前已存在的模块职责说明
    ├── controller/              后续 HTTP 请求与参数转换
    ├── service/                 后续业务流程与事务边界
    ├── dto/                     后续请求和响应数据
    ├── domain/                  后续领域规则与业务对象
    └── repository/              后续数据访问，具体实现随持久层选型确定
```

这些内部目录随实际类创建，不预先添加空实现或全部生成接口加 Impl。Controller 负责协议转换，Service 组织业务和事务；不同模块通过明确的公开入口协作。只有实际可复用、含义稳定的基础类型才提取到 common。

应用级 Spring 配置放在 app 的 `chat.liuxin.missionbook.config`；业务专属配置放在所属模块。当前应用配置统一位于 [application.yaml](../../missionbook-app/src/main/resources/application.yaml)，普通业务 Jar 不携带同名应用配置，避免加载顺序冲突。数据库与存储选型落定后再加入相应依赖和配置。

启动类位于 `chat.liuxin.missionbook`，各业务包均在其下。模块经依赖进入 app 的运行类路径后，其中的 Spring 组件可由默认扫描发现；不为每个模块添加启动类。

## 请求与错误处理

公共错误契约位于 `missionbook-common` 的 `common.error` 包：`ApiErrorCode` 绑定稳定错误码、HTTP 状态和安全的默认消息；业务代码通过 `ApiException` 表达可预期错误；`ApiErrorResponse` 是统一响应结构，包含 `code`、`message`、`traceId` 和 `fieldErrors`。common 只依赖标准 Java，不依赖 Spring。

错误响应同时携带请求追踪标识：`RequestTraceIdFilter` 为每次请求生成 UUID，放入 `X-Trace-Id` 响应头、错误响应体和日志 MDC；不信任客户端传入的追踪标识。认证与授权尚未接入，`UNAUTHENTICATED` 和 `FORBIDDEN` 错误码先作为公共契约供后续安全层使用。

`missionbook-app` 的 `ApiExceptionHandler` 按异常类型分流，最具体的处理器优先：

| 异常 | 结果 |
| --- | --- |
| `ApiException` | 按错误码返回对应状态码 |
| `MethodArgumentNotValidException` | 400，附字段错误 |
| 请求体、参数或参数类型无法读取 | 400 |
| 请求方法或 Content-Type 不支持 | 405 / 415 |
| 未匹配到 Controller 或静态资源 | 404 |
| 其他任何异常 | 500，完整异常只记录在服务端日志 |

新增错误时按来源分两类处理：

- 业务代码主动拒绝（如资源不存在、状态冲突）：在 `ApiErrorCode` 增加枚举值，在业务判断处抛出 `ApiException`。处理器无需改动，状态码和消息由枚举决定。
- 框架或中间件抛出的异常（如后续的安全过滤器、数据库约束）：新增 `@ExceptionHandler` 方法，将其映射到已有错误码，保持响应结构一致。

业务模块不要自行拼装 HTTP 错误响应，也不要在 Controller 中捕获异常后手工返回错误 JSON。异常处理器使用 Lombok `@Slf4j` 输出服务端日志。认证与授权尚未接入；接入 Spring Security 后，过滤器链中的 401/403 需要单独接到同一响应格式。

## 构建与验证

构建、运行和 IDEA 启动方式见[项目说明](../../README.md)。从根 POM 重新加载即可导入全部模块。IDEA 的 Maven 主目录应选 Maven 安装目录，命令行的可执行文件才位于其 `bin` 下。

当前验证包括：

- `mvn clean verify`：父工程与九个子模块全部构建成功；app 测试通过。
- [启动与错误契约测试](../../missionbook-app/src/test/java/chat/liuxin/missionbook/MissionBookApplicationTests.java)：真实应用配置可创建上下文；覆盖业务错误、参数校验、404、401/403 与未预期异常的 500 脱敏，并校验 `X-Trace-Id` 与统一 JSON。
- 实际运行打包后的 app：健康检查返回 `UP`，未开放的 Actuator 路径与测试专用接口均不可访问。
- app 包含其余八个内部 Jar；普通模块无启动入口和 `application.yaml`，测试类未进入生产包。

这些结果仅证明当前工程基础可构建与运行。登录、内容发布、真实存储、云备份恢复与双设备同步仍需按分期方案逐项开发和验收。
