# MissionBook 后端

为 MissionBook 客户端与官网提供服务。当前工程只有 Spring Boot 启动入口、Actuator 与基础测试；业务能力按分期计划实施。

- [架构与源码基线](docs/README.md)：当前实现、系统边界和跨端数据流。
- [分期实施方案](docs/设计/分期实施方案.md)：一期官网、消息、更新、账号、云备份与同步，以及二期平台 AI 服务。

当前工程配置见 [pom.xml](pom.xml)，应用配置见 [application.yaml](src/main/resources/application.yaml)。本文不把规划模块视为已实现接口。
