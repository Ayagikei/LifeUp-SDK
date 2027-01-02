<p align="center">
 <img src="https://github.com/Ayagikei/LifeUp-SDK/raw/main/imgs/01.jpg" style="height:600px" />
 <img src="https://github.com/Ayagikei/LifeUp-SDK/raw/main/imgs/02.jpg" style="height:600px" />
</p>
<h2 align="center" padding="100">LifeUp Cloud (SDKs)</h2>

<p align="center">LifeUp SDK, LAN HTTP bridge, MCP server, and bundled agent skills.</p>

### Installation

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=net.lifeupapp.lifeup.http">
    <img src="https://img.shields.io/static/v1?labelColor=56595b&color=97db99&logo=google-play&logoColor=ffffff&label=google play&style=for-the-badge&message=get"/>
  </a>

  <a href="https://github.com/Ayagikei/LifeUp-SDK/releases">
    <img src="https://img.shields.io/static/v1?labelColor=56595b&color=a6c6ff&logo=github&logoColor=ffffff&label=Github%20Release&style=for-the-badge&message=get"/>
  </a>
</p>

<br/>

### What's it?

**LifeUp Cloud** turns your phone into a **LAN HTTP bridge** for
**[LifeUp: Gamify To-Do & Habit](https://play.google.com/store/apps/details?id=net.sarasarasa.lifeup)**.
Call `lifeup://api/…` from a computer, script, desktop app, or AI agent — complete tasks, query data, reward coins, buy items, and more.

This repo contains:

| Module | What it is |
| --- | --- |
| `http/` | The **LifeUp Cloud** Android app (Ktor/Netty HTTP server) |
| `core/` | Shared SDK: URL-scheme helpers, ContentProvider clients, models |
| `mcp/` | **`@lifeup/mcp`** — MCP server + bundled **`lifeup-cloud`** skills |
| `desktop/` | Pointer to [LifeUp Desktop](https://github.com/Ayagikei/LifeUp-Desktop) |

The bundled MCP client targets **LifeUp 1.106.0+** and **LifeUp Cloud 3.0.1+**. Check `GET /info` after connecting or upgrading. Its `data.capabilities` array lists the features available through that connection. Treat absent features as unavailable. A version number alone cannot tell you which updates are installed on both sides.

### Use cases

| Scenario | For | In one line |
| --- | --- | --- |
| **HTTP + scripts** | Developers, automation | Python, web pages, or shell scripts on your LAN — no Android dev needed |
| **LifeUp Desktop** | Desktop users | Query tasks, shop, history; mutate via `/api/contentprovider` |
| **AI agents (MCP)** | Cursor, Claude, Pi, etc. | One sentence to plan tasks, analyze stats, or build a full RPG theme |
| **QR scanning** | Physical check-ins | Print QR codes for tasks, pomodoro, rewards, or external links |
| **Start / stop shortcuts** | Tasker, NFC, automation | `lifeupcloud://start` / `lifeupcloud://stop` without opening the switch |

**Example (AI):** *"Clear the sample tasks and shop items, then build a complete indie-game-developer theme: task lists, attributes, shop, and achievements."*

### Pair with LifeUp Desktop

With LifeUp Cloud 4.0.0 and LifeUp Desktop 2.0.0, you can fill in the phone address and port by scanning a QR code. Start Cloud on the phone and open **Settings → Pair by QR code** on the computer. On the same trusted local network, scan the code in Cloud, verify the computer address, and tap **Allow once**.

Approval shares the phone address and service port for this connection. The QR code expires after two minutes. If you use an access token, enter it on the computer before connecting. Manual entry and automatic discovery remain available.

### MCP & Skills

Install **`@lifeup/mcp`** once — tools and docs ship together. No separate skill package.

```json
{
  "mcpServers": {
    "lifeup": {
      "command": "npx",
      "args": ["-y", "@lifeup/mcp"]
    }
  }
}
```

From a local clone: `./scripts/install-mcp.sh` (builds MCP and upserts detected clients).

**Flow:** `discover` → `list_tasks` / `list_data` → `complete_task` / `add_task` / `reward` / `call_api`.

When `connect` or `/info` is failing or writes time out ambiguously, use MCP **`get_diagnostics`** (optional `{ host, token }`, does not persist session), HTTP **`GET /diagnostics`**, and MCP **`help`** topic **`diagnostics`** — workflow and schema: [`mcp/skills/lifeup-cloud/references/diagnostics.md`](mcp/skills/lifeup-cloud/references/diagnostics.md).

To troubleshoot a failed data read, Cloud 4 supports `GET /lifeup_status` (MCP `list_data` with `resource=lifeup_status` on an existing connection) with the usual API token. Unlike `/diagnostics`, this read contacts the Android provider. `data.status` is `ready`, `check_authorization` (open Cloud’s Permissions panel and check data access), `not_running`, `not_installed`, or `unknown`. A null cursor suggests checking access; it does not prove that permission was denied. HTTP 401 concerns the Cloud token, not LifeUp’s data grant. Older builds may return 404.

- **Cursor / Claude Desktop:** MCP only — `help` reads bundled skills; do not install a second copy.
- **Claude Code / Pi / custom agents:** copy [`mcp/skills/lifeup-cloud/`](mcp/skills/lifeup-cloud/) or point your skill path at it.

Details: [`mcp/README.md`](mcp/README.md) · [Wiki: MCP & Skills (EN)](https://docs.lifeupapp.fun/en/#/guide/api_mcp) · [Wiki (ZH)](https://docs.lifeupapp.fun/zh-cn/guide/api_mcp.md)

### MCP client and Cloud

`@lifeup/mcp` uses one timeout budget per HTTP request to **LifeUp Cloud** (headers and body share that budget). Optional env `LIFEUP_TIMEOUT_MS` is a **1**–**120000** ms inclusive integer; invalid values make the MCP process exit at startup without altering saved connection details — see [`mcp/README.md`](mcp/README.md). Cloud runs blocking ContentProvider query/call work on **`Dispatchers.IO`**. MCP opts into admission control with `X-LifeUp-Concurrency: limited`. On supporting servers, heavy reads (4) and commands (2) wait up to 20 seconds for a slot. Light reads bypass the queue. Only HTTP 503 with body code `10003` confirms that admission timed out before execution. URLs inside one `call_api_batch` execute **sequentially**; the same app locks/transactions still apply. A client timeout or disconnect is **not** proof that a write was cancelled or that LifeUp stopped processing. HTTP **503** responses may still appear for **other** reasons. Agents can read the condensed table in [`mcp/skills/lifeup-cloud/references/basics.md`](mcp/skills/lifeup-cloud/references/basics.md).

### Data & events

**Read lists** over HTTP: tasks, history, shop, skills, achievements, feelings, pomodoro records, coin/exp/inventory journals, statistics, step history, and more. Grant **Read LifeUp Data** in LifeUp Cloud first.

Use `POST /api/contentprovider` for actions with a receipt. Send one encoded LifeUp URL under `url`, or use `urls` for a list. Use `/api` when an Android UI needs to open. Older clients can continue using their existing request format.

- With `cloud.batch_results`, opt in to `detailed: true` for indexed replies. Check each returned command’s result and read back unknown outcomes before acting. Never replay the whole batch.
- Use `edit_task.clear_repeat_end` to remove a schedule limit and `achievement.claim_only` to claim without unlocking. Older phones may ignore these flags and still process the rest of a command.
- With `pomodoro.client_record_id`, preserve the original session ID, timestamps, task and reward choice across a retry. Use `pomodoro.link_only` to change a link separately.
- Check `backup.options` before relying on account exclusion. Backups include sensitive account information by default. The phone grants access to the verified caller.
- Use `.lfbak` for transfers. Check `backup.import_legacy` before offering old `.db` or `.zip` files. Keep Cloud in the foreground and complete the restore prompt on the phone. HTTP 422 means LifeUp could not open the file.

**Events:** enable *Experimental → Broadcast events* in LifeUp. Cloud exposes `GET /events` and `WS /events` for task completion, rewards, and other app broadcasts.

<p align="center">
 <img src="https://github.com/Ayagikei/LifeUp-Desktop/raw/master/imgs/cloud.png"/>
</p>

### Documentation

| Topic | Link |
| --- | --- |
| LifeUp URL APIs | [docs.lifeupapp.fun — api](https://docs.lifeupapp.fun/en/#/guide/api) |
| LifeUp Cloud setup | [Setup and permissions](https://docs.lifeupapp.fun/en/#/guide/api_cloud) |
| LifeUp Cloud HTTP | [Parameters, response models and examples](https://docs.lifeupapp.fun/en/#/guide/api-reference) |
| MCP & Skills | [docs.lifeupapp.fun — api_mcp](https://docs.lifeupapp.fun/en/#/guide/api_mcp) |
| SDK entry (`LifeUpApiDef`) | [core/.../LifeUpApiDef.kt](core/src/main/java/net/lifeupapp/lifeup/api/LifeUpApiDef.kt) |
| HTTP routes (source of truth) | [http/.../KtorService.kt](http/src/main/java/net/lifeupapp/lifeup/http/service/KtorService.kt) |
| MCP package | [mcp/README.md](mcp/README.md) |
| Agent notes | [AGENTS.md](AGENTS.md) |

Wiki pages may lag; **`KtorService.kt`** and **`mcp/skills/lifeup-cloud/`** are the live contracts.

<br/>

### Contribution

Pull requests welcome. Use [Conventional Commits](https://www.conventionalcommits.org/) with an emoji after the scope (see recent history). No special process beyond that.

### License

[MIT + NO CLAUDE (MITNC-1.0)](LICENSE) is a source-available license, not standard MIT. It excludes Anthropic and the other parties defined in Section 2(a). Under Section 2(c), independent users may choose their own tools for their own non-Anthropic purposes.

Third-party materials retain their respective licenses.
