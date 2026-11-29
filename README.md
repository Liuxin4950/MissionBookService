# MissionBook 后端

为 MissionBook 客户端与官网提供服务。采用 Maven 多模块组织同一个 Spring Boot 应用：六个一期业务模块，加上 app、common 与 storage，共九个子模块。

- [架构与源码基线](docs/README.md)：当前实现、系统边界和跨端数据流。
- [软件更新与任务同步](docs/远端服务/README.md)：发布清单、同步数据库、接口与 Flutter 联调步骤。
- [工程组织与开发约定](docs/工程/README.md)：模块依赖、包名、POM 分工、异常处理与验证方式。
- [分期实施方案](docs/设计/分期实施方案.md)：一期官网、消息、更新、账号、云备份与同步，以及二期平台 AI 服务。

父工程配置见 [pom.xml](pom.xml)，唯一启动入口见 [MissionBookApplication.java](missionbook-app/src/main/java/chat/liuxin/missionbook/MissionBookApplication.java)，应用配置见 [application.yaml](missionbook-app/src/main/resources/application.yaml)。

在项目根目录构建并运行：

```powershell
mvn clean verify
java -jar missionbook-app/target/missionbook-app-0.0.1-SNAPSHOT.jar
```

启动后可使用 [test.http](missionbook-app/test.http) 请求 `/actuator/health`，服务默认使用 8080 端口。在 IDEA 中导入或重新加载根目录 `pom.xml`，运行 `MissionBookApplication.main()` 即可启动全部模块组成的应用。

当前实现模块装配、健康检查、发布查询和独立自选任务的手动同步。同步使用 PostgreSQL 和运维预配的账号凭据，配置方式集中在[远端服务文档](docs/远端服务/README.md)。官网内容、正式登录、云备份、完整领域同步、AI 与计费按分期方案推进。
# MissionBookService
