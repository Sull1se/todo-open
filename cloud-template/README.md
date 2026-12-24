[简体中文](README.zh-CN.md)

# Optional Todo service

This single-owner example combines a passkey-protected web app, SQLite storage, device sync, reminder delivery and an MCP endpoint. Keep the sibling [web directory](../web/) in place for shared styles, icons and task models. The offline clients never start this server or upload their data to it.

## Try it locally

Use Node.js 22.13 or newer with npm. The example below starts in the repository root using PowerShell 7. Have a fresh random setup value ready. Enter it in the terminal and again in the browser.

```powershell
cd cloud-template
npm ci --ignore-scripts
npm test
$env:TODO_DB = ':memory:'
$env:TODO_SETUP = Read-Host -MaskInput 'One-time setup value (32+ random characters)'
npm start
```

Open [localhost](http://localhost:4317/), register a passkey, create a list and add a task. The server listens on loopback. Press Ctrl+C to stop. The in-memory example loses all data and registrations at shutdown. For persistence, set `TODO_DB` to a private SQLite file outside the served directories. Remove `TODO_SETUP` after enrollment. Keep the same origin for subsequent logins.

## Interfaces and examples

| Feature | Entry points | Behavior |
| --- | --- | --- |
| [Passkeys and sessions](identity.mjs) | GET `/api/v1/session`, POST `/api/v1/options`, `/api/v1/verify`, `/api/v1/logout` | The initial setup value gates registration. Later logins use WebAuthn. |
| [Device access](android-example/TodoApi.kt) | POST `/api/v1/code`, `/api/v1/pair`, `/api/v1/revoke`, GET `/api/v1/devices` | An authenticated owner issues a single-use code valid for five minutes. The paired client uses a device token. |
| [Sync](sync.mjs) | GET `/api/v1/snapshot`, `/api/v1/trash`, POST `/api/v1/sync` | Read a snapshot, preserve the base, edit a copy, then send `{id, base, next}`. Reuse the request UUID for retries. Review the current snapshot on a 409 conflict. |
| [Reminders](delivery.mjs) | POST `/api/v1/schedule`, GET `/api/v1/delivery` | A device reports its schedule. An optional publisher delivers generic notifications. |
| [MCP](mcp.mjs) and [OAuth](oauth.mjs) | `/authorize`, `/oauth/token`, POST `/mcp`, `/confirm` | Public clients use PKCE S256 and owner consent. Read access is the default. Destructive and batch actions require a preview and browser confirmation. |

The [web example](client/app.mjs) shows requests, conflict review and authorization. [HTTP tests](tests/http.test.mjs) exercise a synthetic owner's session and device. The Kotlin example takes an explicit HTTPS origin and uses Android JSON APIs and Kotlin coroutines. It is a transport sample outside the Gradle project. A connected app would also need its own account UI, credential storage, local ID mapping and scheduling.

## Optional configuration

- `TODO_PORT` defaults to 4317. `TODO_ORIGIN` defaults to the matching HTTP localhost origin. Use an exact HTTPS origin without a trailing slash when adapting the service behind a trusted proxy.
- `TODO_MCP_CLIENTS` accepts a JSON array of public clients and exact HTTPS callback URLs. It defaults to an empty list. Replace the example below with your own registration. The MCP resource is the origin plus `/mcp`. The available scopes are `todo.read` and `todo.write`.

```json
[{"id":"sample","platform":"Example client","redirects":["https://client.example/callback"]}]
```

- Set both `TODO_NTFY_ENDPOINT` and `TODO_NTFY_TOPIC` to enable ntfy delivery. The publisher requires an HTTPS endpoint, an HTTPS app origin and a private topic of 32–64 letters, digits, underscores or hyphens. The payload includes a generic message, a link to the reminders page and optional priority. Task text stays out of the payload.

Use runtime configuration for private values. This example does not provision hosting, TLS, backups or account recovery. The tests use in-memory databases, loopback requests and simulated notification delivery.
