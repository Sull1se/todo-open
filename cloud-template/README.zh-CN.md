[English](README.md)

# 可选 Todo 云服务模板

这是单用户示例，包含通行密钥登录、SQLite 存储、设备同步、提醒投递和 MCP 接口。请保留同级的 [web 目录](../web/)，模板会复用其中的样式、图标和待办模型。离线客户端不会启动此服务，也不会自动上传本机数据。

## 本机试用

使用带 npm 的 Node.js 22.13 或更高版本。准备一个至少 32 个字符的随机初始验证码。在仓库根目录打开 PowerShell 7，运行以下命令。在终端和网页中输入同一个初始验证码。

```powershell
cd cloud-template
npm ci --ignore-scripts
npm test
$env:TODO_DB = ':memory:'
$env:TODO_SETUP = Read-Host -MaskInput 'One-time setup value (32+ random characters)'
npm start
```

打开[本地服务](http://localhost:4317/)，注册通行密钥，创建清单并添加待办。服务只监听本机回环地址。按 Ctrl+C 停止服务。内存模式下，退出后数据和注册记录都会丢失。如需持久保存，将 `TODO_DB` 设置为静态资源目录之外的私有 SQLite 文件路径。完成注册后移除 `TODO_SETUP`，下次登录时保持访问地址一致。

## 接口和示例

| 功能 | 入口 | 行为 |
| --- | --- | --- |
| [登录和会话](identity.mjs) | GET `/api/v1/session`，POST `/api/v1/options`、`/api/v1/verify`、`/api/v1/logout` | 首次注册须输入初始验证码，后续使用 WebAuthn 通行密钥登录。 |
| [设备接入](android-example/TodoApi.kt) | POST `/api/v1/code`、`/api/v1/pair`、`/api/v1/revoke`，GET `/api/v1/devices` | 登录后生成五分钟有效的一次性配对码，设备配对后使用设备令牌。 |
| [同步](sync.mjs) | GET `/api/v1/snapshot`、`/api/v1/trash`，POST `/api/v1/sync` | 读取并保留原始快照，修改副本后提交 `{id, base, next}`。重试时沿用请求 UUID，遇到 409 冲突时核对最新快照。 |
| [提醒](delivery.mjs) | POST `/api/v1/schedule`，GET `/api/v1/delivery` | 接收设备定时回执，查询投递状态。可选接入通用通知。 |
| [MCP](mcp.mjs) 与 [OAuth](oauth.mjs) | `/authorize`、`/oauth/token`、POST `/mcp`、`/confirm` | 公开客户端采用 PKCE S256，经本人授权后默认只读。删除和批量操作须先预览，再由本人在网页确认。 |

[网页示例](client/app.mjs) 包含请求、冲突核对和授权交互。[HTTP 测试](tests/http.test.mjs) 使用模拟会话和设备。[Kotlin 示例](android-example/TodoApi.kt) 需要显式指定 HTTPS 地址，使用 Android JSON API 和 Kotlin 协程。示例只实现网络传输，位于 Gradle 工程外。开发联网版本时仍需接入账号界面、凭据存储、本地 ID 映射和调度。

## 可选配置

- `TODO_PORT` 默认为 4317，`TODO_ORIGIN` 默认为相应端口的 HTTP localhost 地址。接入受信任的反向代理时，可设置为不带结尾斜杠的完整 HTTPS 来源地址。
- `TODO_MCP_CLIENTS` 接收 JSON 数组，列出公开客户端和精确的 HTTPS 回调地址。默认列表为空。请将下方占位示例替换为自己的注册信息。MCP 资源地址为来源地址加 `/mcp`，可用权限为 `todo.read` 和 `todo.write`。

```json
[{"id":"sample","platform":"Example client","redirects":["https://client.example/callback"]}]
```

- 同时配置 `TODO_NTFY_ENDPOINT` 与 `TODO_NTFY_TOPIC` 才启用 ntfy 投递。服务端点和应用来源均需 HTTPS。私有主题名长度为 32–64 个字符，允许英文字母、数字、下划线和连字符。通知只包含通用提示、提醒页链接和可选优先级，不发送待办正文。

私有值在运行时提供。示例不含托管、TLS、备份或账号恢复配置。测试使用内存数据库、本机回环请求和模拟通知投递。
