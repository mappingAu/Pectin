# Pectin 架构

> 状态：v0.1（第 1 轮）。本文先于代码定稿，后续每轮随实现更新。
> 目标不是"能加载网页"，而是让普通用户把 Pectin 当作日常浏览器使用一周。

## 1. 原则

1. **单 Activity + Compose 导航**是默认形态。只有原生契约（文件选择器兜底、`ACTION_VIEW`
   多文档、`ACTION_SEND`、下载完成预览）才允许独立 Activity，且必须先在
   `docs/ACTIVITIES.md` 登记理由与回传契约。
2. **WebView 只出现在 `AndroidView` 的 `factory` 中**，绝不进入 `LazyColumn` / 普通 `Column`。
   WebView 的创建、复用、销毁由 `TabManager` 独占，Compose 只负责"把当前 tab 的 WebView 挂到
   容器里"。
3. **单向数据流**：WebView / 服务 → `Flow` / 事件 → ViewModel（`StateFlow<UiState>`）→ Compose。
   UI 不持有 WebView 引用，ViewModel 不持有 Activity Context。
4. **主线程纪律**：规则解析、规则匹配、DataStore 写入、文件 IO 全部在 IO 线程；主线程只做
   视图挂载和 `WebView` 的 UI 线程调用。
5. **失败可恢复**：渲染进程崩溃、进程被杀、OOM、下载失败都必须有明确的恢复路径，而不是白屏。

## 2. 模块图

```mermaid
graph TD
    app[:app<br/>Activity / Compose UI / 导航 / 手动 DI]
    browser[:core:browser<br/>TabManager / WebViewEngine / WebViewClient / ChromeClient]
    adblock[:core:adblock<br/>过滤规则解析 / 匹配 / cosmetic / scriptlet 资产]
    data[:core:data<br/>Room / DataStore / 仓库]
    designsystem[:core:designsystem<br/>MaterialExpressiveTheme / 组件 / 动效]
    common[:core:common<br/>协程调度 / 结果类型 / URL 工具]

    app --> browser
    app --> data
    app --> designsystem
    browser --> adblock
    browser --> data
    browser --> common
    adblock --> common
    data --> common
    designsystem --> common
```

已落地 `:app`、`:core:designsystem`、`:core:adblock`、`:core:data`。`:core:data` 目前承载
DataStore 设置仓库（`quickDialEnabled` 默认 false，ADR-018），后续加入 Room 历史/书签/下载。
`browser` / `common` 在后续轮次按上图的契约拆出，避免一次性铺 8 个空模块。

### 2.1 包结构（目标态）

```
dev.pectin.browser
├── PectinApplication.kt          # 进程级 DI 容器（AppGraph）
├── MainActivity.kt               # 唯一常规 Activity
├── navigation/                   # 类型安全路由（kotlinx.serialization）
├── ui/
│   ├── browser/                  # 主浏览界面：地址栏、工具栏、标签切换
│   ├── tabs/                     # 标签列表 / 标签组
│   ├── newtab/                   # 纯 Compose 新标签页
│   ├── bookmarks/ history/ downloads/ settings/
│   └── common/                   # 错误页、空状态、通用对话框
└── di/                           # 手工构造的依赖图（无 Hilt，编译期零反射）

dev.pectin.core.browser
├── TabManager.kt                 # 标签生命周期与 WebView 池
├── BrowserTab.kt                 # 不可变 UI 状态 + 内部 WebView 引用
├── WebViewEngine.kt              # 全局 WebSettings / 多窗口 / 权限
├── PectinWebViewClient.kt        # 请求拦截、错误分型、SSL
├── PectinWebChromeClient.kt      # 进度、标题、图标、文件选择、全屏、JS 弹窗
├── darkmode/                     # algorithmic darkening + CSS fallback
├── findinpage/                   # 页内查找
└── download/                     # 下载嗅探与前台下载服务

dev.pectin.core.adblock
├── FilterManifest.kt             # assets 清单（已有）
├── FilterListParser.kt           # uBO 语法 → 内部规则
├── FilterEngine.kt               # token 预筛 + domain 索引 + 正则缓存
├── CosmeticInjector.kt           # document-start CSS / scriptlet
└── SubscriptionUpdater.kt        # 差量下载 / 原子替换 / 回滚

dev.pectin.core.data
├── db/                           # Room：history / bookmarks / downloads / tabs
├── datastore/                    # Settings DataStore<BrowserSettings> + 迁移
└── repository/                   # 对 UI 暴露 Flow 的仓库
```

## 3. 数据流

### 3.1 一次地址栏导航

```mermaid
sequenceDiagram
    participant U as 用户
    participant UI as AddressBar (Compose)
    participant VM as BrowserViewModel
    participant TM as TabManager
    participant WV as WebView (main thread)

    U->>UI: 输入并回车
    UI->>UI: UrlClassifier.classify(input) → UrlOrSearch
    UI->>VM: submit(input)
    VM->>VM: 记录搜索建议点击 / 历史
    VM->>TM: navigate(activeTabId, target)
    TM->>WV: loadUrl(target)（仅主线程）
    WV-->>TM: onPageStarted / onProgressChanged / onReceivedTitle
    TM-->>VM: TabState(progress, title, url, canGoBack, canGoForward)
    VM-->>UI: StateFlow<BrowserUiState> 更新
```

* 地址栏是**非受控编辑**：编辑中不把 `tab.url` 回写输入框，避免光标重排；仅当用户未聚焦或
  提交后才同步。
* 错误页不是 WebView 内部 `data:` 页面，而是 Compose 覆盖层：`WebViewClient.onReceivedError`
  产出一个 `PageError`（类型：offline / dns / ssl / http / renderer），覆盖层按类型渲染，重试
  调用 `reload()`。

### 3.2 拦截请求（网络层）

```mermaid
sequenceDiagram
    participant WV as WebView
    participant WVC as shouldInterceptRequest(IO)
    participant FE as FilterEngine
    participant DM as Redirect/CSP 处理
    participant NET as 网络栈

    WV->>WVC: request(url, pageUrl, resourceType)
    WVC->>FE: match(request)
    alt 命中 block
        FE-->>WVC: Block
        WVC-->>WV: empty 204/200 空响应
    else 命中 redirect / removeparam
        FE-->>DM: Rewrite
        DM->>NET: 发起重写后的请求
        NET-->>WVC: 响应
        WVC-->>WV: WebResourceResponse
    else 未命中
        WVC->>NET: 原请求（或 null 交给 WebView）
    end
```

`shouldInterceptRequest` 本身在 WebView 的后台线程被调用，**禁止**访问 UI 或做磁盘 IO 以外的
阻塞；规则引擎是常驻内存的不可变索引。

### 3.3 下载

```mermaid
graph LR
    A[WebView DownloadListener / 长按菜单] --> B{scheme}
    B -->|http/https| C[DownloadRepository.enqueue]
    B -->|blob:| D[document-start fetch 桥 → Base64]
    B -->|data:| E[直接解码]
    B -->|magnet:| F[交给外部 Intent]
    C --> G[Room 队列 + 并发上限 3]
    G --> H[DownloadService 前台服务]
    H --> I[OkHttp Range 断点续传]
    I --> J[MediaStore Downloads/Pectin]
    H --> K[进度通知 / 完成点击预览]
```

### 3.4 设置

`SettingsRepository` 暴露 `StateFlow<BrowserSettings>`；UI 只读，写入走 `suspend update {}`。
DataStore 使用 kotlinx.serialization JSON 序列化**整个对象**，带 `schemaVersion` 字段做迁移；
禁止在 Compose 组合期间直接读 DataStore。

## 4. WebView 生命周期时序

### 4.1 创建与挂载

```mermaid
sequenceDiagram
    participant VM as BrowserViewModel
    participant TM as TabManager
    participant UI as Compose BrowserPane
    participant AV as AndroidView
    participant WV as WebView

    VM->>TM: openTab(url, incognito=false)
    TM->>TM: 分配 tabId；创建/复用 WebView（ApplicationContext）
    TM-->>VM: tabs 更新，activeTabId 更新
    VM-->>UI: 渲染 AndroidView
    UI->>AV: factory { tab.webView }
    AV-->>WV: 挂到视图树
    Note over AV,WV: update 回调只切换可见性/焦点<br/>绝不 loadUrl，绝不重建
    UI->>WV: 恢复滚动 / 请求焦点（可选）
```

### 4.2 切换标签（不重建）

* WebView 实例保存在 `TabManager` 内，切标签时把旧的 WebView 从容器 detach，把新的 attach。
* AndroidView 的 `factory` 只在首次组合时执行；切换 tab 通过 `key(tabId) { AndroidView(factory =
  { tab.webView }) }` 或 `update` 换父容器实现。**禁止**在 `update` 中调用 `loadUrl`。
* 页面滚动位置、历史由 WebView 自身保留；切走后不销毁。

### 4.3 后台回收与恢复

| 事件 | 行为 |
| --- | --- |
| 切到后台 | 保留当前 tab 的 WebView；`onTrimMemory(TRIM_MEMORY_UI_HIDDEN)` 记录快照 |
| `TRIM_MEMORY_RUNNING_LOW` | 销毁非活动 tab 的 WebView（保留 URL/标题/滚动快照，标记 `needsReload`） |
| `TRIM_MEMORY_COMPLETE` / 进程被杀 | 把 tab URL 列表 + activeId 写 DataStore（`SessionSnapshot`），下次启动恢复 |
| `onRenderProcessGone` | 当前 tab 标记 `crashed`，展示可重试错误层；`WebView.destroy()` 后重建一个新实例 |
| Activity destroy | 只在 `isFinishing` 时销毁全部 WebView；配置变更不销毁 |

**WebView 池策略（ADR-003）**：默认每 tab 一个实例，最多同时保留 6 个；超出按 LRU 销毁最久
未用的后台实例。销毁后 tab 保留状态并在激活时重建、`loadUrl` 当前 URL。

### 4.4 进程被杀后的恢复粒度

* 持久化：tab 列表（URL、标题、favicon key、是否隐身）、activeTabId、每个 tab 的滚动比例。
* 不持久化：WebView 自身历史栈（无法跨进程序列化）、表单内容、登录态（依赖 Cookie 存储）。
* 恢复策略：只重建当前 tab；后台 tab 懒加载。隐身 tab 不写盘，进程被杀后不恢复。

## 5. 线程与调度

| 工作 | 调度器 |
| --- | --- |
| WebView API / 视图操作 | Main |
| 规则解析、规则匹配 | Dispatchers.Default（不可变索引，读无锁） |
| DataStore / Room / 文件 | Dispatchers.IO |
| 下载 | OkHttp + 前台服务自己的线程池 |
| 图片 / favicon | Coil（后续轮次引入） |

不使用 `GlobalScope`、`runBlocking` 包网络、`LiveData` 作为唯一状态源。

## 6. 导航

* `Navigation Compose` + `kotlinx.serialization` 类型安全路由。
* 主路由：`Browser` / `NewTab` / `Tabs` / `Bookmarks` / `History` / `Downloads` / `Settings`。
* 新标签页不是独立 WebView，也不是独立 Activity；它是 `Browser` 路由内 activeTab 为空的
  纯 Compose 状态（ADR-007）。

## 7. 主题与设计系统

* `MaterialExpressiveTheme` + `MotionScheme.expressive()`；动效强度设置映射到
  Full/Reduced/Off。
* 颜色全部走 M3 color roles；形状走 `MaterialTheme.shapes` 与 `MaterialShapes` 的 morph；
  不使用散落的 magic dp（必要的组件尺寸统一在 design system 内）。
* 字体：Google Sans Flex（OFL）由 `scripts/fetch-fonts.sh` 生成 `opsz=48` 的 Display 家族与
  `opsz=14` 的 Text 家族；display/headline 使用前者，title/body/label 使用后者。WebView 不注入
  字体，网页保持站点自身字体（ADR-016）。
* 动效偏好通过 `LocalMotionLevel` 下发；`MotionLevel.Off` 时背景漂移与逐项入场退化。新增
  Expressive 动效（搜索按压、齿轮旋转、Quick dial 开关、orb 弹簧入场）见 ADR-020。
* 设置：`:core:data` 的 `SettingsRepository` 从 `PectinApplication` 注入；Compose 通过
  `collectAsStateWithLifecycle` 读取，写入走 `DataStore.updateData`，禁止主线程阻塞读。
* 新标签页组合：`LargeFlexibleTopAppBar`（横屏紧凑 `TopAppBar`）+ 渐变搜索 + `ButtonGroup`
  快捷入口 + 径向渐变快捷拨号 orb + `HorizontalFloatingToolbar` + `MaterialShapes` 背景；
  纯 Compose，零 WebView（ADR-017）。
* `:core:designsystem` 不依赖浏览器/数据层，可被任何 feature 复用。

## 8. 测试策略

* JVM 单元测试：URL 分类、规则解析/匹配、书签 HTML 编解码、下载状态机。
* Robolectric（后续）：DataStore 迁移、ViewModel 状态机。
* 仪器测试（后续）：WebView 加载、标签切换不重建。
* 手测清单：`docs/TESTPLAN.md`，每轮按清单跑并记录。

## 9. 演进顺序

1. 第 1 轮：工程骨架 + Expressive 空壳 + 文档 + 规则资产流水线。
2. 第 2 轮：首页 Expressive 改版（Google Sans、径向渐变 orb、FloatingToolbar/ButtonGroup/
   MaterialShapes）+ 真机验证 + 字体资产流水线。
3. 第 3 轮：Quick dial 默认关闭 + DataStore 设置 + 无字母 launcher 图标 + 更多动效。
4. 第 4 轮：真实 WebView 浏览、地址栏、错误分型、多标签、会话恢复。
5. 第 5 轮：拦截引擎与 cosmetic/scriptlet、站点白名单、计数面板。
6. 第 6 轮：下载服务、书签/历史、新标签页数据、设置全量。
7. 第 7 轮：强制暗色、性能与稳定性、无痕、导入导出、发布构建。
8. 之后：P1（页内查找、桌面版、分享/PDF/打印、阅读模式、每站点设置、标签栏/手势、书签文件夹、同步占位）。
