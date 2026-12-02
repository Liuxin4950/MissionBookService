# MissionBook 后端架构

## 模块导航

| 领域 | 入口 | 状态 |
| --- | --- | --- |
| 设计 | [分期实施方案](设计/分期实施方案.md) | 2026-11-28 需求与实施提案，尚未实现 |
| 工程 | [工程组织与开发约定](工程/README.md) | 当前模块边界、依赖与包名 |
| 父工程 | [依赖与构建](../pom.xml) | 聚合子模块，统一 Spring Boot 4.2.0、Java 25、内部依赖版本与编译配置 |
| 启动模块 | [app](../missionbook-app/pom.xml) · [应用入口](../missionbook-app/src/main/java/chat/liuxin/missionbook/MissionBookApplication.java) | 唯一启动入口、应用配置与可执行 Jar |
| 公共模块 | [common](../missionbook-common/pom.xml) | 跨模块共享 Java 类型预留模块 |
| 存储模块 | [storage](../missionbook-storage/pom.xml) | 文件与对象存储骨架，供应商尚未接入 |
| 用户模块 | [user](../missionbook-user/pom.xml) | 用户、身份、会话与设备骨架 |
| 官网模块 | [site](../missionbook-site/pom.xml) | 网站配置、介绍与帮助内容骨架 |
| 消息模块 | [notification](../missionbook-notification/pom.xml) | 公告与用户消息骨架 |
| 软件发布模块 | [release](../missionbook-release/pom.xml) | 版本发布、更新检查与安装包骨架 |
| 备份模块 | [backup](../missionbook-backup/pom.xml) | 完整快照的上传、核验、下载与删除骨架 |
| 同步模块 | [sync](../missionbook-sync/pom.xml) | 增量复制、操作回执与冲突处理骨架 |

## 当前源码基线

后端仓库是 `E:\working\missionbook`；Flutter 客户端仓库是 `E:\working\mission_book`。两者是独立工程。

当前父工程统一构建九个子模块，app 组装六个业务模块，文件存储经业务模块的依赖进入应用。已实现健康检查、统一错误响应约定（错误码、统一 JSON 与请求追踪 ID）及对应测试。账号、数据库访问、官网内容接口、公告发布、版本管理、对象存储供应商、备份、同步、AI 代理与计费仍属于规划能力。

## 当前模块结构

```text
missionbook/
├── pom.xml                         父工程，统一构建与版本
├── missionbook-app/                应用装配与唯一启动入口
├── missionbook-common/             公共错误约定
├── missionbook-storage/            存储基础能力骨架
├── missionbook-user/               用户业务骨架
├── missionbook-site/               官网业务骨架
├── missionbook-notification/       公告与消息骨架
├── missionbook-release/            版本发布骨架
├── missionbook-backup/             云备份骨架
└── missionbook-sync/               多端同步骨架
```

模块之间通过 Maven 依赖组装，业务模块均为普通 Jar；只有 app 生成可执行 Jar。具体包名、依赖方向与 POM 写法集中在[工程说明](工程/README.md)。

## 客户端设计依据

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

按 Maven 业务模块组织同一个后端应用，官网和客户端规划共用公告、版本及下载记录。公开接口、用户接口和管理接口分别鉴权；数据库与文件归属必须一致。数据库和对象存储供应商尚未选定。

## 跨模块数据流（规划）

1. 管理员保存内容草稿，发布后生成公开修订；官网读取已发布内容，客户端读取适用的公告和版本。下载链接来自同一份正式发布记录。
2. 用户在客户端离线操作，本地事务保存事实；该设备开启同步后，同事务记录待发送操作，后台推送并按游标拉取远端变更。
3. 用户主动创建云备份，客户端按云端范围生成快照，上传完成并核验后成为可恢复的备份版本。恢复仍走现有客户端校验与替换流程。
4. 二期用户选择平台模型后，请求经过账号鉴权、额度预留、模型网关和实际用量结算；选择自带 Key 时继续由客户端直连配置的服务。

各模块的产品范围、失败处理、开发顺序和验收条件集中在[分期实施方案](设计/分期实施方案.md)，不在入口重复定义。
