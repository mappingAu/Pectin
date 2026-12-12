# Pectin Activity 清单与契约

> 原则：默认单 Activity + Compose 导航。新增 Activity 必须先在这里登记，说明为什么 Compose /
> 单 Activity 不划算（对应 ADR-006）。

最后更新：2026-12-12（第 1 轮：只有 1 个 Activity）

## 当前（已实现）

| 组件 | 进程 | launchMode | taskAffinity | exported | Intent | 职责 |
| --- | --- | --- | --- | --- | --- | --- |
| `MainActivity` | 主进程 | `singleTask` | 默认 | true | `MAIN/LAUNCHER`；`VIEW` http/https | 浏览器唯一的常规入口；Compose 承载新标签页 / 浏览 / 标签 / 书签 / 历史 / 下载 / 设置 |

### MainActivity 约定

- **不回传结果**：它是任务根；所有功能通过 Compose 路由完成。
- **onNewIntent**：外部 `VIEW` 深链进入时复用实例，把 URL 交给 `BrowserViewModel`；
  第 1 轮只声明 intent-filter，路由在 P0-I3 实现。
- **启动模式**：`singleTask` 保证从外部反复点链接不会堆叠多个浏览器实例；后续如需
  "每次从分享新建任务"，由独立 `ShareReceiverActivity` 承担，而不是改 MainActivity。
- **配置变更**：不声明 `configChanges`，由 Compose + ViewModel 处理；WebView 由 TabManager
  持有，Activity 重建不销毁。

## 规划中（P0/P1，实现前必须先更新本文件）

| 组件 | 进程 | launchMode | taskAffinity | 触发方式 | 为什么不能用 Compose 路由 | 契约 |
| --- | --- | --- | --- | --- | --- | --- |
| `IncognitoActivity` | `:incognito` | `singleTask` | `dev.pectin.browser.incognito` | 应用内"新建隐身标签" | 隐身需要独立 WebView 数据目录（`setDataDirectorySuffix`），必须独立进程；见 ADR-011 | 启动后清空入参，只接受 `EXTRA_URL`；不返回结果；退出即销毁 |
| `OpenWithActivity` | 主进程 | `singleTop` | `dev.pectin.browser.openwith` | 文件管理器 `ACTION_VIEW`（html/mhtml） | 需要独立任务，避免文件打开行为污染浏览器主任务栈 | 入参 `Intent.data`（content://）；读取后以 `file://`/`content://` 打开；无结果回传 |
| `ShareReceiverActivity` | 主进程 | `singleTop` | `dev.pectin.browser.share` | `ACTION_SEND`（text/plain，含 URL） | 分享接收应在新任务中打开，不覆盖用户当前标签 | 入参 `EXTRA_TEXT`；只提取第一个 URL；无结果回传 |
| `FilePickerFallbackActivity` | 主进程 | `singleTop` | 默认 | 仅 OEM 无 `ACTION_GET_CONTENT` 时 | 文件选择必须拿到 Activity Result，Compose 不能直接接管系统选择器 | 输入 `EXTRA_ACCEPT_TYPES`/`EXTRA_ALLOW_MULTIPLE`；输出 `EXTRA_URIS`（`ArrayList<Uri>`）与 `RESULT_OK/CANCELED` |

### 文件选择器契约（`WebChromeClient.onShowFileChooser`）

1. 正常路径：主 Activity 注册 `ActivityResultContracts.StartActivityForResult`，用
   `ACTION_GET_CONTENT` + `CATEGORY_OPENABLE`，按 `acceptTypes` 设置 MIME；多选按 `mode`。
2. 保存 `ValueCallback<Array<Uri>>` 到 `BrowserViewModel` 的 pending 槽位；回调后立即清空。
3. 取消或异常：回调 `null`，必须 exactly-once，避免页面永久等待。
4. 兜底：仅当 `resolveActivity` 为空时启用 `FilePickerFallbackActivity`（P1 视 OEM 实测决定）。

### 深链 / 分享的任务栈规则

```
外部链接 VIEW → MainActivity(singleTask) → 若已有任务则复用，否则新建
分享 ACTION_SEND → ShareReceiverActivity(taskAffinity=share) → 打开新标签 → 用户返回原应用
文件 VIEW → OpenWithActivity(taskAffinity=openwith) → 打开新标签 → 独立任务
```

任何入口都不得把接收到的 URL 静默塞进用户原有标签栈并覆盖当前页。

## 变更记录

- 2026-12-12：初版。只有 `MainActivity`；其余为 P0/P1 规划。
