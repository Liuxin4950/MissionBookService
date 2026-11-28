# MissionBook 后端

为 MissionBook 客户端与官网提供服务。采用 Maven 多模块组织同一个 Spring Boot 应用：六个一期业务模块，加上 app、common 与 storage，共九个子模块。

- [架构与源码基线](docs/README.md)：当前实现、系统边界和跨端数据流。
- [工程组织与开发约定](docs/工程/README.md)：模块依赖、包名、POM 分工、异常处理与验证方式。
- [分期实施方案](docs/设计/分期实施方案.md)：一期官网、消息、更新、账号、云备份与同步，以及二期平台 AI 服务。

父工程配置见 [pom.xml](pom.xml)，唯一启动入口见 [MissionBookApplication.java](missionbook-app/src/main/java/chat/liuxin/missionbook/MissionBookApplication.java)，应用配置见 [application.yaml](missionbook-app/src/main/resources/application.yaml)。

在项目根目录构建并运行：

```powershell
mvn clean verify
java -jar missionbook-app/target/missionbook-app-0.0.1-SNAPSHOT.jar
```

启动后可使用 [test.http](missionbook-app/test.http) 请求 `/actuator/health`，服务默认使用 8080 端口。在 IDEA 中导入或重新加载根目录 `pom.xml`，运行 `MissionBookApplication.main()` 即可启动全部模块组成的应用。

当前已实现模块装配与健康检查；HTTP 错误状态和公共异常约定尚未确定。业务模块已具备基础包和依赖声明。官网内容、登录、文件存储、备份、同步、AI 与计费接口仍按分期方案开发，数据库和存储供应商尚未选定。
