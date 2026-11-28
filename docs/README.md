# MissionBook 后端架构

## 模块导航

| 领域 | 入口 | 状态 |
| --- | --- | --- |
| 设计 | [分期实施方案](设计/分期实施方案.md) | 2026-11-28 需求与实施提案，尚未实现 |
| 当前工程 | [应用入口](../src/main/java/chat/liuxin/missionbook/MissionbookApplication.java) | Spring Boot 自动配置与启动 |
| 当前工程 | [应用配置](../src/main/resources/application.yaml) | 仅配置应用名称 |
| 当前工程 | [依赖与构建](../pom.xml) | Spring Boot 4.2.0、Java 25、Web MVC、Lombok、Actuator |
| 当前工程 | [启动测试](../src/test/java/chat/liuxin/missionbook/MissionbookApplicationTests.java) · [手工请求](../test.http) | 启动测试与健康检查请求；本轮未运行 |

## 当前源码基线

后端仓库是 `E:\working\missionbook`；Flutter 客户端仓库是 `E:\working\mission_book`。两者是独立工程。

当前后端没有账号、数据库访问、官网内容、公告发布、版本管理、对象存储、备份、同步、AI 代理或计费实现。已存在的构建与配置改动保留，本轮仅建立设计文档。

跨端设计依据已核对的客户端代码：

| 入口 | 已有行为与后端影响 |
| --- | --- |
| [本地数据库](../../mission_book/lib/data/local/app_database.dart) | Drift/SQLite，当前 schemaVersion 19；后端协议独立版本化 |
| [备份契约](../../mission_book/lib/application/backup/backup_service.dart) | 现有导出默认选择助手设置（含 API Key）和本机偏好；云端导出须另设范围 |
| [备份导出](../../mission_book/lib/data/backup/database_backup_service.dart) · [恢复](../../mission_book/lib/data/backup/database_backup_restorer.dart) | 完整快照与校验后替换，不能作为增量同步入口 |
| [执行事件](../../mission_book/lib/data/local/tables/execution_events.dart) | 稳定事件 ID、任务内 sequence 和动作约束；并发分支不能只做集合合并 |
| [助手会话](../../mission_book/lib/data/local/tables/assistant_sessions.dart) | 会话记录以 sessionId + sequence 为主键，写租约属于本机运行状态 |
| [模型目录](../../mission_book/lib/application/assistant/assistant_provider_catalog.dart) | 已有 Provider、模型、协议与凭据引用；平台服务可作为一种 Provider 接入 |

客户端旧[云端设计](../../mission_book/docs/设计/后端与云端能力设计.md)仍是参考提案，其中 schema 18 等基线已经过时。涉及当前源码的事实以上表为准；本轮新增官网与云备份要求见分期实施方案。

## 目标架构（规划）

```mermaid
flowchart LR
  APP[客户端] --> LOCAL[(已有：本地数据库与附件)]
  SITE[规划：官网] -.公开内容与下载.-> PUBLIC
  APP -.公告与更新.-> PUBLIC
  APP -.用户开启后：备份与同步.-> PRIVATE
  ADMIN[规划：管理入口] -.认证后编辑和发布.-> MANAGE
  subgraph SERVER[规划：同一个 Spring Boot 应用]
    PUBLIC[公开查询接口]
    PRIVATE[账号与私有数据接口]
    MANAGE[管理接口]
    AI[二期：AI 接入与计费]
  end
  PUBLIC -.-> DB[(规划：关系数据库)]
  PRIVATE -.-> DB
  MANAGE -.-> DB
  PRIVATE -.-> STORE[(规划：私有备份与附件存储)]
  PUBLIC -.发布资源.-> ASSETS[(规划：官网媒体与安装包)]
  APP -.用户选择平台模型.-> AI
  AI -.-> GATEWAY[二期：模型网关与供应商]
```

按业务模块组织单体应用，官网和客户端共用公告、版本及下载记录。公开接口、用户接口和管理接口分别鉴权；数据库与文件归属必须一致。数据库和对象存储供应商尚未选定。

## 跨模块数据流（规划）

1. 管理员保存内容草稿，发布后生成公开修订；官网读取已发布内容，客户端读取适用的公告和版本。下载链接来自同一份正式发布记录。
2. 用户在客户端离线操作，本地事务保存事实；该设备开启同步后，同事务记录待发送操作，后台推送并按游标拉取远端变更。
3. 用户主动创建云备份，客户端按云端范围生成快照，上传完成并核验后成为可恢复的备份版本。恢复仍走现有客户端校验与替换流程。
4. 二期用户选择平台模型后，请求经过账号鉴权、额度预留、模型网关和实际用量结算；选择自带 Key 时继续由客户端直连配置的服务。

各模块的产品范围、失败处理、开发顺序和验收条件集中在[分期实施方案](设计/分期实施方案.md)，不在入口重复定义。
