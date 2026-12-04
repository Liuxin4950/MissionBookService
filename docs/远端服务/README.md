# 软件更新与任务同步

## 模块入口

| 文件 | 职责 |
| --- | --- |
| [ReleaseController](../../missionbook-release/src/main/java/chat/liuxin/missionbook/release/ReleaseController.java) | 读取正式发布清单，匹配客户端的版本请求 |
| [MissionSyncController](../../missionbook-sync/src/main/java/chat/liuxin/missionbook/sync/MissionSyncController.java) | 验证同步凭据、请求字段与大小，返回分页任务或写入结果 |
| [MissionSyncStore](../../missionbook-sync/src/main/java/chat/liuxin/missionbook/sync/MissionSyncStore.java) | 按账号和任务 ID 存取版本化快照 |
| [建表 SQL](../../missionbook-sync/src/main/resources/db/mission-sync-v1.sql) | PostgreSQL 任务快照和删除标记 |
| [Flutter 接入](../../missionbook-flutter/docs/架构/前端/远端服务/README.md) | 「关于」和「任务同步」的调用链 |

## 发布清单

将正式 APK、Windows 安装包或 Web 新版放在 HTTPS 下载位置。对 APK 和 Windows 安装包计算实际产物的 SHA-256。把发布记录写入 UTF-8 JSON 数组，并将 `MISSIONBOOK_RELEASE_MANIFEST` 指向该文件的绝对路径。下面的示例仅用于核对字段，生产记录使用真实版本、链接与校验值。

```json
[
  {
    "platform": "windows",
    "arch": "x64",
    "channel": "stable",
    "version": "0.2.32",
    "buildNumber": 2034,
    "notes": "改进任务同步体验",
    "downloadUrl": "https://downloads.example.test/MissionBook-Setup.exe",
    "sha256": "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
  }
]
```

`GET /api/v1/releases/check?platform=windows&arch=x64&channel=stable&buildNumber=2033` 按平台、架构和渠道精确匹配，返回该组合中构建号最大的 `release`。只有该构建号高于本机构建号时 `updateAvailable` 才为 `true`。没有发布的组合返回 `release: null`。配置了清单但文件读不到或格式错误时返回 `503`。

安卓使用 `android` 及对应 ABI 映射（例如 `arm64`），Windows 使用 `windows` 及对应架构（例如 `x64`），Web 使用 `web` 和 `any`，可省略 `sha256`。发布与撤回通过在同一目录原子替换清单完成。请求逐次读取文件，成功响应携带 `Cache-Control: no-store`。客户端显示说明与校验值并由用户打开 HTTPS 下载链接，安装由用户完成。

## 启用 PostgreSQL 任务同步

1. 在同步数据库执行[建表 SQL](../../missionbook-sync/src/main/resources/db/mission-sync-v1.sql)。应用数据库角色需要该表的 `SELECT`、`INSERT` 和 `UPDATE` 权限。
2. 为内测账号生成随机凭据。每个凭据由 32 个随机字节经无填充 Base64URL 编码得到。计算该字符串的 SHA-256，把十六进制摘要映射到服务端账号 ID。多个摘要可以映射同一个账号，便于给各设备分别签发凭据。凭据原文只交给对应用户或设备。
3. 将账号文件和数据库配置注入服务进程，公网接口通过 HTTPS 提供。账号文件在启动时加载，变更凭据需要更新配置并重启后端。

| 环境变量 | 值 |
| --- | --- |
| `MISSIONBOOK_SYNC_ACCOUNTS_FILE` | 私有 JSON 文件绝对路径，结构为 `{"<SHA-256 十六进制摘要>": "<账号 ID>"}` |
| `MISSIONBOOK_SYNC_JDBC_URL` | 同步数据库的 PostgreSQL JDBC URL |
| `MISSIONBOOK_SYNC_DB_USER` | 应用数据库角色 |
| `MISSIONBOOK_SYNC_DB_PASSWORD` | 应用数据库密码 |

未配置账号文件和 JDBC URL 时同步端点返回 `503`，发布查询仍可用。正式账号、登录和设备管理以后接入 `missionbook-user`。当前为支持内测，服务端通过预配 Bearer 凭据解析账号。

下面的 PowerShell 示例生成一枚内测凭据，以及对应的账号文件。文件保存在用户目录，凭据通过私有渠道交给设备操作者。

```powershell
$random = [byte[]]::new(32)
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($random) } finally { $rng.Dispose() }
$syncToken = [Convert]::ToBase64String($random).TrimEnd('=').Replace('+', '-').Replace('/', '_')
$sha = [Security.Cryptography.SHA256]::Create()
try { $bytes = $sha.ComputeHash([Text.Encoding]::ASCII.GetBytes($syncToken)) } finally { $sha.Dispose() }
$digest = [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
$accounts = @{}
$accounts[$digest] = 'pilot-account'
$env:MISSIONBOOK_SYNC_ACCOUNTS_FILE = Join-Path $env:USERPROFILE 'missionbook-sync-accounts.json'
if (Test-Path -LiteralPath $env:MISSIONBOOK_SYNC_ACCOUNTS_FILE) { throw '请在现有账号文件中合并新摘要' }
[IO.File]::WriteAllText($env:MISSIONBOOK_SYNC_ACCOUNTS_FILE, ($accounts | ConvertTo-Json))
```

## 同步协议

| 请求 | 结果 |
| --- | --- |
| `GET /api/v1/sync/missions` | 按任务 ID 升序返回 `account`、`missions`、`nextAfter`。每页至多 12 项。下一页传 `after=nextAfter`，每轮手动同步从首页开始 |
| `PUT /api/v1/sync/missions/{id}` | 请求发送 `baseRevision` 和完整 `task`。第一次上传使用版本 0，更新或删除使用最近确认的版本。成功返回 `{id, revision, task}` |

两种请求均携带 `Authorization: Bearer …`，本机可用[接口示例](../../missionbook-app/test.http)验证。`task` 为空且基线版本大于零表示永久删除。同内容重试返回现存版本，过期版本提交不同内容得到 `409`。删除标记随分页返回，同一 ID 的旧副本无法重新创建。`401` 表示缺少有效凭据，`400` 表示参数或任务快照不符合协议，`413` 表示单条请求超过 2 MiB。

首版同步独立自选任务的当前计划，只接受「仅自报」或「可选材料」且尚未执行的任务，支持取消与删除传播。目标关系、固定日程、强制材料、执行历史、附件与助手数据继续由本地工作区维护。拉取按 ID 分页，分页期间跨设备变更可能在下一轮出现。冲突保留本机内容与云端副本，由用户核对。

## 客户端联调

配置好后端后，用编译参数 `MISSIONBOOK_API_BASE_URL` 指向 HTTPS 服务根地址。渠道默认为 `stable`，可用 `MISSIONBOOK_RELEASE_CHANNEL` 指定。原生运行使用安装包的实际版本和构建号。Web 发布需传 `MISSIONBOOK_WEB_VERSION` 和正整数 `MISSIONBOOK_WEB_BUILD_NUMBER`，由同源网关将 `/api/` 转发后端。Windows 调试可直连本机 HTTP 服务。

```powershell
cd E:\missionbook\missionbook-flutter
flutter run -d windows --dart-define=MISSIONBOOK_API_BASE_URL=http://127.0.0.1:8080
```

「我的 → 设置 → 关于」展开后点「刷新」。测试发布清单替换时，可先查询当前版本，再加入同平台、架构和渠道且构建号更大的记录。

「我的 → 设置 → 数据 → 任务同步」输入预配凭据，再点「上传并同步」。可用同一账号的两份独立工作区，从另一份工作区拉取刚上传的独立自选任务，再检查改期、取消与删除。每轮由用户启动，凭据原文仅在输入期间使用。
