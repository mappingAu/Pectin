# Pectin 决策记录（ADR）

> 规则：每个影响架构/体验的裁决都写在这里，包含「问题 → 选项 → 裁决 → 代价」。
> 后续轮次可以推翻旧 ADR，但必须新增一条 Supersedes 记录，不能静默改口。

---

## ADR-001 广告拦截引擎：纯 Kotlin 规则引擎（路线 B）

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：WebView 没有扩展运行时，`.crx`/MV3 不可用。"内嵌 uBO"必须变成自带规则资产 + 自带匹配语义。实现有两条路线：`adblock-rust`（MPL-2.0，JNI/UniFFI）与纯 Kotlin。
- **选项**：
  - A：adblock-rust + UniFFI。语义最接近 uBO，`$csp`/`$redirect` 等白送；代价是 NDK 交叉编译、包体 +3~6 MB、CI 复杂度、JNI 调试与崩溃归因。
  - B：纯 Kotlin。自建 token 预筛（Aho–Corasick）+ 域名索引 + 正则缓存，自己实现 `@@`/`$badfilter`/`$important`/`$domain` 优先级；工作量更大，语义覆盖约 80–95%。
- **裁决**：**路线 B**。原因：本项目从零起步，工具链必须可复现；引入 Rust/NDK 会把首轮风险从"产品做不完"变成"构建都跑不起来"。纯 Kotlin 引擎可以做确定性单元测试与基准，便于把性能预算写死；同时避免 JNI 崩溃污染浏览器主进程。
- **代价 / 兜底**：需要自己维护语义矩阵。若基准显示单请求 P95 > 40 µs，或用真实站点回归发现 EasyList 语义覆盖 < 85%，则在后续 ADR 中重新评估路线 A；届时引擎接口（`FilterEngine.match`）保持不变，可替换实现。
- **必须覆盖**：`$script $image $stylesheet $xmlhttprequest $document $subdocument $media $font $ping $websocket $third-party $domain $important $redirect $csp $removeparam @@ $badfilter`。
- **许可**：规则列表以数据资产形式引用（GPL 允许的边界，见 §2.5）。不复制 uBO 的 JS 源码；scriptlet 使用自写的 Apache-2.0 子集实现。

---

## ADR-002 强制暗色：算法压暗优先，CSS 注入兜底，二者互斥

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：网页内容暗色必须与 Pectin 自身主题模式正交；不同 WebView 版本能力不同；粗暴反色会破坏图片、视频、打印样式。
- **选项**：
  - A：只用 `WebSettingsCompat.setAlgorithmicDarkeningAllowed(true)`。
  - B：只用 document-start CSS 反色。
  - C：能力探测 + A/B 分级。
- **裁决**：**C**。三档产品语义：
  - `OFF`：不处理网页。
  - `AUTO`：`WebViewFeature.isFeatureSupported(ALGORITHMIC_DARKENING)` 且站点未声明暗色时，启用算法压暗；不支持则保持原样（不贸然注入）。
  - `FORCE`：document-start 注入 CSS：根元素 `filter: invert(1) hue-rotate(180deg)` + 对 `img/video/canvas/svg/picture` 二次反色 + 背景色覆盖；触发前用 `matchMedia('(prefers-color-scheme: dark)')` 探测，已声明暗色的站点跳过。
- **互斥规则**：AUTO 与 FORCE 不会同时生效；同一次加载只允许一条路径。与广告拦截的 cosmetic 规则分开注入（不同 `<style>` 节点），避免二次压暗。
- **例外**：每站点三档覆盖；`@media print` 规则强制还原；不处理 PDF / 下载的 HTML 离线文件（交给查看器）。
- **代价**：CSS 方案对固定定位层、`backdrop-filter`、内联背景图有明显副作用；产品上默认 AUTO 而非 FORCE，FORCE 需用户显式选择。WebView 内核版本差异需要设备实测。

---

## ADR-003 多标签内存策略：每 tab 一个 WebView，上限 6，LRU 销毁

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：10 个标签长时间浏览不能 OOM；后台 30 分钟回来不能白屏；切换标签必须快。
- **选项**：
  - A：单 WebView 重建（切 tab 重新 loadUrl）。内存最省，但丢失页面状态、切换慢、视频/表单被毁。
  - B：每 tab 常驻 WebView，不回收。体验最好，10+ 标签在 2 GB 机器上必 OOM。
  - C：每 tab 一个实例，但设置保留上限，超出按 LRU 销毁后台实例并保留元数据。
- **裁决**：**C**。同时保留最多 **6 个** WebView 实例（含当前页）；后台超过阈值时销毁最久未用的实例，记录 URL/标题/滚动比例，`needsReload=true`。收到 `onTrimMemory(UI_HIDDEN)` 时把上限降到 1（只留当前页）；`TRIM_MEMORY_COMPLETE` 前把会话快照写入 DataStore。
- **恢复**：重建被回收的 tab 时 `loadUrl` 上次 URL，并恢复滚动比例；WebView 自身历史栈不跨进程保留。`onRenderProcessGone` 单独走"渲染器崩溃"错误层，销毁实例后重建。
- **代价**：被回收标签重新激活时有短暂白屏/重载；后台标签的 JS 定时器会暂停（对省电有利）。隐身标签不写入快照。
- **实现（v0.4）**：`BrowserEngine` 持有每 tab 的 WebView，Compose 只通过 `AndroidView(factory)` 挂载；
  `onTrimMemory(RUNNING_LOW)` 保留最多 6 个 WebView，`COMPLETE` 只留当前页。见 ADR-021。

---

## ADR-004 下载器：自研前台服务（OkHttp），不用系统 DownloadManager

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：下载必须覆盖 `Content-Disposition`、`blob:`、`data:`、`magnet:`，支持并发上限 3、暂停/续传/重试/取消、进度通知、完成后打开，保存到 `Download/Pectin`。
- **选项**：
  - A：`DownloadManager`。系统负责通知/续传/Scoped Storage，代码少；但无法拿到 WebView 的 Cookie/Referer、无法可控并发、无法处理 blob/data、查询进度粗糙、暂停语义受系统限制。
  - B：自研前台服务 + OkHttp + Room 队列。
- **裁决**：**B**。下载项在 Room 中持久化；`DownloadService` 前台服务持有 3 个 OkHttp 并发槽；`Range` + `ETag/Last-Modified` 实现续传；进度写库并限频更新通知（≥500 ms）。API 29+ 通过 MediaStore 写入 `Downloads/Pectin`；26–28 使用 `WRITE_EXTERNAL_STORAGE` + 公共目录（分版本实现）。
- **代价**：通知、前台服务生命周期、存储权限、失败重试都要自己写；服务被系统杀死后要能恢复队列。`blob:` 下载需要在 document-start 注入一段受控桥接脚本，把 blob 转 Base64 分块回传（后续轮次实现）。
- **不接管**：`magnet:`/`mailto:`/`intent:` 交给系统解析；外部下载器开关打开时把 http(s) 链接交给 `ACTION_VIEW`。

---

## ADR-005 设置存储：DataStore + kotlinx.serialization JSON + schemaVersion

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：设置项多且会持续增加，需要原子写、迁移、导入导出。
- **选项**：
  - A：Preferences DataStore（逐 key）。简单，但类型不安全、迁移分散、导入导出要拼接。
  - B：Proto DataStore + protobuf 代码生成。类型安全、向前兼容；但新增 protobuf 插件与生成链，首轮成本高。
  - C：DataStore<BrowserSettings> + 自定义 JSON Serializer。
- **裁决**：**C**。`BrowserSettings` 是单一不可变 data class，自带 `schemaVersion`；升级时用纯函数 `migrate(oldJson)` 逐版本改写。写入使用 `dataStore.updateData {}`，全量对象很小（< 16 KB），不存在性能问题。导出/导入直接复用同一 JSON。
- **代价**：整体重写而非局部写入；小对象下可忽略。JSON 迁移必须写单测，否则历史用户配置会丢。

---

## ADR-006 单 Activity + 受控的多 Activity 边界

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：哪些能力必须离开主 Activity？
- **裁决**：默认 **1 个 MainActivity**（`singleTask`），浏览/标签/设置/书签/历史/下载全部 Compose 路由。允许且仅允许以下独立 Activity，且每个都必须在 `docs/ACTIVITIES.md` 登记 launchMode、intent-filter、回传契约：
  1. `IncognitoActivity`（`process=":incognito"`，API 28+ 用 `WebView.setDataDirectorySuffix` 隔离数据域；见 ADR-011）。
  2. `OpenWithActivity`（`ACTION_VIEW` 多文档：从文件管理器打开 html/mhtml；`taskAffinity` 独立，避免污染用户原任务栈）。
  3. `ShareReceiverActivity`（`ACTION_SEND`：分享 URL 进来；独立任务；不把收到的 URL 塞进用户已有标签栈）。
  4. `FilePickerFallbackActivity`（仅 OEM 无 `ACTION_GET_CONTENT` 时的兜底；用 `ACTION_OPEN_DOCUMENT`/`ACTION_GET_CONTENT` 组合，正常情况下不启用）。
- **代价**：多进程/多任务的状态同步（例如隐身会话不能出现在主任务最近标签里）需要显式设计；文件选择器正常路径仍走 Activity Result API，不额外开 Activity。

---

## ADR-007 新标签页与浏览器主界面的 Composable 边界

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：新标签页放 WebView 里（HTML）还是 Compose？
- **裁决**：**纯 Compose**，作为 `Browser` 路由在 `activeTab == null` 或无页面时的内容；零 WebView。快捷拨号、最近书签、常访问、拦截计数都从仓库读；入场动效使用 expressive spring。
- **代价**：不能复用网页版的快捷拨号生态；所有 UI 与交互要自己实现。收益是启动快、可主题化、可访问性可控。
- **更新（v0.2）**：视觉组合由 ADR-017 定义；新标签页仍为纯 Compose，无 WebView。

---

## ADR-008 状态恢复粒度：会话 URL 列表 + 滚动比例，不恢复 WebView 历史栈

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：进程被杀后恢复到什么程度？
- **选项**：完整恢复 WebView 历史（不可行，无跨进程序列化）；只恢复首页（体验差）；恢复 URL 列表 + 活动索引（折中）。
- **裁决**：持久化 tab 的 `url/title/faviconKey/isIncognito/scrollRatio` 与 `activeTabId`；只懒加载当前 tab，后台 tab 首次激活时再加载。表单内容、POST 结果、JS 状态不恢复。隐身 tab 不落盘。
- **代价**：杀进程后无法前进/后退到旧历史；对"日常浏览器"可接受，且比白屏好。保存节流：页面停止加载/切后台时写，避免每帧写盘。
- **实现（v0.4）**：`:core:data` 的 `SessionRepository` 用 DataStore JSON 保存 URL/title/activeIndex；
  `BrowserViewModel` 对 URL/title/active 变化 debounce 350 ms 后写盘，启动时 restore 并懒加载活动 tab。

---

## ADR-009 规则资产默认集与争议边界

- **日期**：2026-12-12
- **状态**：Accepted
- **默认启用**：EasyList、EasyPrivacy、uBO filters、uBO badware、uBO quick-fixes、uBO unbreak。
- **默认关闭**：uBO annoyances（社媒按钮、cookie 提示、newsletter 弹层）。原因：误杀和站点功能破坏概率高，普通用户默认开启会先感受到"网页坏了"。设置中可一键开启。
- **争议裁决**：
  - **第一方广告**：不做启发式特殊拦截，只按规则匹配；避免把站点自身内容误杀。
  - **YouTube**：不写站点专用脚本；WebView 内 YouTube 的贴片广告取决于规则与播放器行为，不承诺 100% 去广告。禁止为此引入 GPL 源码。
  - **dark mode 规则**：不引入 uBO annoyances 里的 dark-mode 专用规则，强制暗色统一走 ADR-002，避免二次压暗。
- **代价**：默认配置比 uBO 保守，部分站点广告仍会出现；可在自定义规则与列表开关中补齐。
- **资产约束**：所有列表在构建期下载、sha256 校验、随 APK 打包；附上游 LICENSE 与来源清单；不允许运行时静默下载可执行代码。

---

## ADR-010 依赖与工具链锁定

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：版本从 Google Maven / Maven Central 的 `maven-metadata.xml` 实际解析后写入 `gradle/libs.versions.toml`，禁用 `latest.release` 与动态版本。当前锁定：
  - Gradle `9.9.4`，AGP `9.5.3`（AGP 9.5 要求 Gradle ≥ 9.6，使用内置 Kotlin）
  - Kotlin / Compose compiler `2.4.21`（通过 `org.jetbrains.kotlin.plugin.compose` 对齐内置 KGP）
  - Compose BOM `2026.12.00` → Compose `1.13.1`、Material3 `1.5.0`（Expressive 组件稳定）
  - compileSdk `37` + `compileSdkMinor = 2`（Compose 1.13.1 的 AAR 要求 API 37.1+；平台装的是 `android-37.2`），targetSdk `37`，minSdk `26`
  - JDK 25（Fedora `java-25-openjdk-devel`；AGP 9 需要完整 JDK，JRE-only 会报 `JAVA_COMPILER` 缺失）
  - WebKit `1.18.0`、Navigation `2.10.2`、Lifecycle `2.11.1`、DataStore `1.3.0`
- **构建网络**：`settings.gradle.kts` 把阿里云 Google/Public/Gradle-Plugin 镜像放在官方仓库之前，作为中国大陆网络的加速；官方仓库保留为回退。Gradle 发行版在 CI 首次运行由 wrapper 下载。
- **代价**：AGP 9 的内置 Kotlin 与 KGP 插件版本必须保持兼容；升级前先在分支跑 `assembleDebug` + `lint` + 单测。工具链没有 Android Studio 时以 CLI 为准。

---

## ADR-011 隐身模式：独立进程 + 独立 WebView 数据目录

- **日期**：2026-12-12
- **状态**：Accepted（待实现）
- **问题**：WebView 的 Cookie/存储是按应用全局的，同一个进程里无法真正隔离隐身与普通会话。
- **裁决**：隐身会话跑在 `:incognito` 进程的 `IncognitoActivity`。API 28+ 在进程启动时调用 `WebView.setDataDirectorySuffix("incognito")`，获得独立 Cookie/缓存/Storage；API 26–27 无该 API，退化为独立进程 + 会话结束时清 Cookie/缓存/表单的弱隔离，并在设置里标注。
- **附加规则**：隐身 tab 不写 Room/DataStore 会话快照；退出即清；可选 `FLAG_SECURE` 防截屏（默认关）。普通与隐身会话不共享 tab 列表。
- **代价**：多进程带来内存占用与启动成本；Activity 间不能共享 ViewModel，需要显式契约。

---

## ADR-012 搜索建议：本地历史优先，网络建议可关且默认不发送

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：地址栏自动补全优先用本地历史/书签（即时、零网络）。搜索引擎远程建议默认**关闭**，用户开启后才在 150 ms 防抖后请求；请求不携带 Cookie，可用 `%s` 自定义引擎模板。切换引擎时清空建议缓存。
- **代价**：默认体验比 Chrome 少一些网络联想，但符合 Pectin 的隐私定位；需要自己实现本地前缀匹配与去重排序。

---

## ADR-013 JS 弹窗与权限请求走 Compose，不弹系统原生 AlertDialog

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：`WebChromeClient.onJsAlert/onJsConfirm/onJsPrompt` 与 `onPermissionRequest`、地理/摄像头授权需要 UI。
- **裁决**：ChromeClient 只把请求投递到 `Channel`/`Flow`，由 Compose 层渲染 M3 对话框；`JsResult`/`PermissionRequest` 由持有者暂存并在用户选择后回调，超时/页面销毁时按拒绝处理，避免泄漏。文件选择器用 Activity Result API，`onShowFileChooser` 保存 `ValueCallback<Array<Uri>>` 并在回调后清空。
- **代价**：多一层状态机；必须保证每个请求 exactly-once 完成，否则 WebView 页面会卡住。

---

## ADR-014 字体缩放与页面缩放：尊重系统字体，页面缩放独立

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：Pectin 自身 UI 跟随系统字体缩放；WebView 默认 `textZoom=100`，设置里的"字体大小"映射到 `textZoom`；"页面缩放默认值"通过 `setInitialScale`/viewport 处理。关闭 `setSupportZoom(false)` 之外的强制缩放，避免双指缩放与可访问性冲突（设置中可覆盖）。`setBuiltInZoomControls=true` 但隐藏缩放按钮。
- **代价**：不同站点的 viewport 行为不一致，需要在 TESTPLAN 里用固定站点矩阵回归。

---

---

## ADR-015 默认使用品牌调色板，动态取色作为可选开关

- **日期**：2026-12-12
- **状态**：Accepted（实现于 `PectinTheme(dynamicColor = false)`；设置开关 P0-H 接入）
- **问题**：Android 12+ 的动态取色（Material You）很主流，但会让 Pectin 在所有设备上长得和系统应用一样，失去品牌识别；强制暗色/广告拦截需要一个稳定的视觉锚点。
- **裁决**：默认关闭动态取色，使用 Pectin 的叶绿 + 果皮琥珀调色板；设置中可开启动态取色（跟随壁纸）。深色/浅色仍跟随系统，二者正交。
- **代价**：偏好 Material You 的用户需要主动开启；动态色开启后部分组件的对比度由系统壁纸决定，需要回归。

---

## ADR-016 字体：Google Sans Flex（OFL）的 opsz 双实例，网页字体不动

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：用户要求大字使用 Google Sans、小字使用 Google Sans Text，网页内容保持站点字体。Google Sans Text 没有单独以 OFL 发布。
- **选项**：
  - A：从设备/非官方镜像提取 Google Sans / Google Sans Text。视觉最“正”，但字体许可不清晰，违反依赖许可约束。
  - B：使用 SIL OFL 1.1 的 **Google Sans Flex** 变量字体，用 `opsz` 轴生成两套静态实例：`opsz=48`（显示）与 `opsz=14`（正文）。这正是 Google Sans / Google Sans Text 的光学尺寸设计。
  - C：用 Roboto/其他 OFL 字体替代。许可最稳，但不符合用户明确的品牌要求。
- **裁决**：**B**。`core/designsystem` 内置 8 个 TTF（display/text × regular/medium/semibold/bold），
  按 Latin + 常用标点子集化，总 1.6 MB。`Typography` 的 display/headline 映射到 Display 家族，
  title/body/label（含 emphasized）映射到 Text 家族。字体来源、sha256、OFL 全文见
  `docs/THIRD_PARTY.md` 与 `assets/fonts/OFL-GoogleSansFlex.txt`；`scripts/fetch-fonts.sh` 可复现。
- **网页字体**：不注入 WebView、不覆盖 `WebSettings` 字体；站点字体始终由网页自己决定。
- **代价**：子集只覆盖 Latin；中文/阿拉伯文等 UI 文案会回退系统字体。Google Sans Text 的独立家族名
  不可得，以 `opsz=14` 实例实现其设计意图。字体文件使 APK 增大约 1.6 MB。
- **验证**：真机 23117RK66C（Android 17）与 API 36 模拟器截图均确认标题/正文为 Google Sans 字形。

---

## ADR-017 新标签页的 Expressive 视觉体系（v0.2）

- **日期**：2026-12-12
- **状态**：Accepted
- **背景**：用户反馈 v0.1 首页“最多算 Android 13 风格的 M3”，要求去除 Shield 开关与下方两个
  Jump back in 链接卡，加大字体品牌感、图标改径向渐变，并加入更多 M3 Expressive 高级特性。
- **裁决**：
  - **顶部**：`LargeFlexibleTopAppBar`（可折叠、带 subtitle、标题用 Google Sans）；竖屏高度
    < 520 dp 时切换为紧凑 `TopAppBar`，避免横屏内容被大标题挤压。导航位放 morphing P 标。
  - **搜索**：渐变容器 + 圆形 arrow orb（primary→tertiary 径向渐变），非普通 TextField 外观。
  - **快捷入口**：`ButtonGroup` 三个 `clickableItem`（Bookmarks / History / Downloads）；不使用
    额外的“链接栏”卡片。横屏宽度下自动采用 8 列快捷拨号。
  - **快捷拨号**：onPrimary 外环 + primary→primaryContainer 径向渐变内圆；按下时内圆从
    Circle morph 成 Cookie9Sided，使用 fast spatial spring。
  - **底部**：`HorizontalFloatingToolbar` + vibrant FAB（标签数），放在 bottomBar 中而非覆盖内容；
    后退/前进禁用态通过 38% alpha 明确表达。
  - **背景**：`MaterialShapes`（Cookie12Sided / Clover4Leaf / SoftBurst）+ primaryContainer 低透明度
    渐变，形成形状层次；横向内容限宽 760 dp 并居中。
  - **动效**：搜索/快捷组/快捷拨号的 stagger fade+slide entrance；所有动效尊重
    `LocalMotionLevel`（Off 时不启动逐个入场）。
- **明确移除**：Shield on/off（广告拦截状态在引擎与设置中呈现，不在首页做永远为真的开关）；
  两张 Jump back in 链接卡（P0 的最近书签/常访问需以后续列表/可折叠区回归，不静默消失）。
- **代价**：首页仍是壳（搜索/快捷入口的点击只给提示，真实浏览在下一轮）；横屏下第一屏只露出
  快捷拨号标题，需滚动；快捷入口按钮在 411 dp 宽度下刚好放下，不支持自定义快捷键。
- **验收**：见 `docs/TESTPLAN.md` R2 表；真机 23117RK66C 与模拟器均通过。

---

## ADR-018 Quick dial 默认关闭 + DataStore 持久化

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：用户要求新标签页默认不展示 Quick dial；同时必须能开启/关闭且重启后保持。
- **选项**：
  - A：纯 `rememberSaveable`，进程重启后丢失。
  - B：SharedPreferences。
  - C：DataStore<BrowserSettings> + JSON 序列化（ADR-005 已定方向）。
- **裁决**：**C**。新增 `:core:data` 模块；`BrowserSettings.quickDialEnabled = false` 为默认值；
  `SettingsRepository` 暴露 `Flow<BrowserSettings>`，写入走 `updateData`（IO 线程）。新标签页在
  off 时显示带品牌 orb 的空状态卡和「Turn on quick dial」，开启后以 `AnimatedContent` + 逐个
  orb spring 入场切换；Quick dial 标题旁的「Turn off」可逆。
- **代价**：首页首帧默认值（off）与 DataStore 首读之间理论上有一帧差异；冷启动首帧仍保持 off，
  不会出现“闪一下开启”。`:core:data` 增加一个模块与少量构建时间。
- **验收**：`pm clear` 后首次启动显示 off；点开启后 force-stop/relaunch 仍为 on；点 Turn off
  后 force-stop/relaunch 仍为 off（截图 `artifacts/r3-final-off.png` / `r3-final-on-persisted.png`）。

---

## ADR-019 Launcher 图标：无字母的渐变 9 瓣标，替换旧 P 图标

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：旧 launcher 图标是绿底 + 白色 "P"；用户要求图标去掉 P，并使用当前主页的品牌渐变设计，
  抛弃旧设计。
- **裁决**：新 adaptive icon：
  - 背景：`@color/ic_launcher_background`（浅色 #F7FBF1，深色 #0F150E）。
  - 前景：9 瓣花瓣/曲奇路径，`aapt` 径向渐变 `#C9F7BC → #7DB56C → #356A2E`，无字母。
  - monochrome 层使用同一路径，支持 Android 主题图标。
  - 应用内 `MorphingMark` 同步去掉 "P" 字样，保留可变径向渐变 + morph 交互。
- **说明**：用户文字中的“主页右上角图标”与当前布局的齿轮位置不一致；按“图标无 P + 渐变 orb”
  理解为主页品牌标（左上角），未把设置齿轮做成浏览器图标。若确指齿轮样式，需要另行改 ADR。
- **代价**：launcher 图标是矢量近似（9 个二次曲线瓣），不是运行时 MaterialShapes 的精确路径；
  小尺寸下视觉一致，放大后瓣形略有差异。
- **验收**：Pixel Launcher 首页截图 `artifacts/r3-launcher-icon.png`；旧 P 路径已删除。

---

## ADR-020 更多 Expressive 动效：环境漂移、按压形变、弹簧入场

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：用户要求“添加更多 m3e 高级动效”，但动效必须服务交互、尊重 reduce-motion。
- **裁决**：
  - 背景 MaterialShapes 以 14 s 周期的 ±5° 漂移缓慢呼吸（`Full` 才启动，`Off` 为静态）。
  - 搜索容器按压：圆角 32→24 dp、整体 0.985 缩放、箭头 orb 10° 旋转，全部 spatial spring。
  - 设置齿轮点击：360° spring 旋转 + 原有 Snackbar 提示。
  - Quick dial 开关：`AnimatedContent` fade+slide；开启时每个 orb 以 28 ms 间隔 spring 入场
    （alpha/scale/translation），关闭时反向。
  - 顶部大标题折叠时收缩为 titleLarge，副标题隐藏；P 标/快捷 orb 保留按压 morph。
  - 所有动效使用 `MaterialTheme.motionScheme` 的 spring 或 M3 token，不手写 magic duration（除
    环境漂移这种非组件时长，已在此 ADR 说明）。
- **代价**：首页有一个 14 s 无限动画；`Full` 模式下持续少量绘制。`Off` 时背景静态，但
  AnimatedVisibility 入场仍会执行（后续把 MotionLevel 完整接入 Compose 动画时收紧）。
- **验收**：设置齿轮/搜索按压/Quick dial 开关在真机与模拟器手测；截图见
  `artifacts/r3-final-on.png`。

---

## ADR-021 真实浏览核心：单进程多 WebView + Compose AndroidView 边界

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：从空壳进入真实浏览。WebView 在 Compose 中稍有不慎就会每次重组重建/重复 loadUrl；
  进程死亡、渲染器崩溃、后台回收都要有路径。
- **裁决**：
  - 新增 `:core:browser`；`BrowserEngine` 是唯一的 WebView 所有者（applicationContext，主线程）。
  - 每个 tab 一个 WebView，**懒创建**：空 tab 只存在状态里；首次导航或首次展示时才建。
  - Compose 用 `key(tab.id) { AndroidView(factory = { engine.obtainWebView(id) }, update = {}) }`；
    `update` 绝不 `loadUrl`。切换 tab 时旧 AndroidView 被移除，WebView 留在 engine 中复用。
  - 只有两条加载路径：`navigate/loadUrl`（用户提交或恢复）和 WebView 自身的导航回调；
    Compose 重组绝不触发加载。
  - 错误由 Compose 覆盖层表达（offline / dns / timeout / ssl / http / renderer），不在 WebView
    内部做 HTML 错误页；`onRenderProcessGone` 返回 true 并进入 Retry 路径。
  - `shouldOverrideUrlLoading` 只放行 http(s)/about/data/blob；intent/mailto/tel/magnet 等交给系统，
    无法处理时保持页面不崩。
  - `onCreateWindow` 支持 `target=_blank` 新 tab；文件选择/JS 弹窗/全屏仍为后续项。
  - 生命周期：Activity `onTrimMemory` 驱动 engine 回收；`onPause/onResume` 转发给 WebView；
    只有 `isFinishing` 时 `destroyAll`；旋转不销毁 WebView。
  - 会话：URL/title/activeIndex 经 `BrowserViewModel` debounce 写入 DataStore；不保存 POST/历史栈。
  - 地址栏 Go：`TextFieldValue` 在获得焦点后下一帧全选，IME Go / 地址栏 Go 按钮都提交；
    搜索与 URL 共用 `UrlClassifier`（有 JVM 单测）。
- **代价 / 当前缺口**：WebChromeClient 只覆盖进度/标题/新窗口；文件选择、JS 弹窗、全屏、权限请求、
  下载监听尚未接入。DNS 在个别网络的 wildcard 解析下会被 WebView 报成 generic
  `ERR_CONNECTION_CLOSED`，Pectin 用后台 DNS 复核来区分，但不能保证所有网络都可区分。
- **验证**：真机 Android 17：example.com 加载、地址栏 Go、tabs 新建/切换/关闭、会话恢复、
  错误页、旋转保持；截图 `artifacts/r4-*.png`；单测 `core:browser` 10 项。

---

## ADR-022 书签/历史数据层：SQLiteOpenHelper 手写 DAO，而非 Room/KSP

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：书签/历史需要持久化、Flow 更新、搜索与 HTML 导入导出。Room 是 Android 常规选择，但
  Room 的注解处理依赖 KSP/KAPT；本项目走 AGP 9.5 内置 Kotlin（KGP 2.4.21）+ 自定 Compose
  compiler，KSP 与内置 Kotlin 的版本匹配是额外的构建风险。用 KAPT 则与 AGP 9 内置 Kotlin 不兼容。
- **选项**：
  - A：Room + KSP；标准、类型安全，但需要新增 KSP 插件并与内置 Kotlin 对齐。
  - B：SQLiteOpenHelper + 手写 DAO/映射；零代码生成，完全可控。
  - C：SQLDelight；同样引入插件/代码生成。
- **裁决**：**B**。`core:data/library` 中 `BrowserDatabaseHelper` 定义 `bookmarks`/`history` 两张表
  （唯一 URL、visited_at 索引），`LibraryRepository` 用 IO 线程读写并暴露 `StateFlow`。
  `BookmarkHtmlCodec` 与 `groupHistoryByDay` 是纯 JVM 可测逻辑（Netscape 格式 round-trip、按天分组）。
- **代价**：schema 迁移要手写；查询变化需改映射。数据量 P0 很小，成本可接受。Repository 接口保持
  与 Room 相近（`bookmarks`/`history` StateFlow + suspend 写操作），后续可整体替换。
- **验证**：真机保存/重启后书签仍在；导出 `pectin-bookmarks.html`（Netscape）；导入 2 条并 upsert；
  历史按天分组、单条删除、区间选择器打开。单测 4 项。

---

## ADR-023 页面底色、悬浮底栏、胶囊进度与「设置专属」Quick dial

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：首版 WebView 在加载期显示默认白底，暗色主题下刺眼；底栏占一条独立区域，像"大块填灰"；
  进度条横跨整屏、越过胶囊圆角；Quick dial 关闭后首页仍留一张关闭提示卡。
- **裁决**：
  - **页面底色**：`BrowserScreen` 把 `MaterialTheme.colorScheme.surface` 传给 WebView
    `setBackgroundColor`（factory 与 update 都设置），Compose 内容区也铺同色。加载期看到主题 surface，
    不再固定白。导航完成（`!isLoading`）后把 WebView 底色切回白色，避免透明页面继承深色 surface 后
    出现黑字黑底。若未来 surface 与页面透明背景冲突，回退为暗色黑 / 亮色白（当前未触发）。
  - **悬浮底栏**：默认 `floatingToolbar=true`；`Scaffold(contentWindowInsets=0)`，WebView 填满内容区，
    `BrowserToolbar` 用 `align(BottomCenter)+navigationBarsPadding` 叠在页面上。关闭设置后回到
    `bottomBar` 保留空间布局。NTP 不在本次范围（无 WebView）。
  - **进度条**：移进地址栏 Surface 内，`.align(BottomCenter).fillMaxWidth().padding(horizontal=26.dp).height(2.dp)`，
    圆角裁剪；26dp 等于胶囊半径，因此可见 track **正好占满直边**，不再伸进圆角、也不再停在中间。
    track 用 onSurfaceVariant 22% alpha，绿色 primary 段随进度增长。
  - **Quick dial**：从首页完全移除关闭卡与 Turn off 按钮；设置页提供唯一开关。关闭时首页不渲染
    Quick dial item（不是隐藏占位）。设置页同时承载"Floating toolbar"开关。
- **代价 / 取舍**：悬浮底栏会遮住页面底部内容（用户明确要求"遮挡网页"）；因此保留设置切回保留空间模式。
  surface 底色可能与站点自身白底不同，但只影响加载期/透明页，不影响页面完成后的绘制。
- **验证**：暗色真机加载 `10.255.255.1` 时内容区为 surface 深色；进度条铺满胶囊底部直边；
  悬浮/保留两种模式截图；设置开关持久化；Quick dial off 首页无占位。

---

## ADR-024 内建下载：前台 dataSync 服务 + 私有临时文件 + MediaStore 落地

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：WebView DownloadListener 只给 URL/Content-Disposition/MIME/长度；下载要跨 Activity 生命周期、
  并发上限、暂停续传、通知、最终文件对用户可见，并且不能在主线程写文件。
- **裁决**：
  - `core:browser` 只发出 `DownloadRequest`；`app/download` 的 `DownloadService` 是唯一下载执行者，
    foreground service type `dataSync`，通知渠道 `downloads`。
  - 元数据存独立 SQLite `pectin_downloads.db`（`DownloadStore` / `DownloadRepository` StateFlow），
    下载内容先写应用私有 `files/downloads/<id>.part`。
  - 完成后再落 MediaStore `Download/Pectin`（API 29+，带 `IS_PENDING`）；API 26–28 回退公共
    Downloads/Pectin（需 WRITE_EXTERNAL_STORAGE，声明 maxSdk 28）。这样暂停/续传/重试只操作私有
    临时文件，不产生半可见的 MediaStore 条目。
  - 并发 3（`MAX_CONCURRENT`）；暂停=先写 PAUSED 再取消 job、保留 `.part`；恢复=按临时文件长度发
    `Range: bytes=N-`，只接受 206 追加，200 则截断重下；416 提示重试。
  - 文件名解析支持 quoted `filename=` 与 RFC 5987 `filename*=UTF-8''`，经过 `/`、`\`、控制字符
    清理；MIME 扩展名用内置映射，避免 JVM 单测依赖 Android `MimeTypeMap`。
  - 失败保留 `.part`，状态 FAILED + 可读错误；通知只在有 RUNNING/QUEUED 时保持 foreground，
    队列结束后 `stopForeground`/`stopSelf`。
- **代价 / 当前缺口**：`blob:` 下载尚未实现（需要页面 JS 桥分块）；长按图片/链接菜单未接；
  并发 3、重试、取消和跨进程服务重启仍待补测；`sample.bin` 早期的 0 B 元数据是临时文件被删后
  取长度导致的 bug，已改为在 finalize 前记录字节数。
- **验证**：本地 HTTP 服务经 `adb reverse`；Content-Disposition 1.5 MB、8 MB 慢速暂停/恢复（206）、
  UTF-8 文件名、data URL、完成 Open、MediaStore `Download/Pectin` 文件；通知 `id=2101` 持续显示。

---

## ADR-025 向网页正确报告暗色；冷启动图标与 Pectin 自有加载页一致

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：
  1. 应用是暗色 UI，但 WebView 的 `prefers-color-scheme` 仍为 light。根因是 WebView 用主题属性
     `isLightTheme` 决定媒体查询；`Application` context 拿到的是平台浅色主题
     （`Theme.DeviceDefault.Light`），即使 `uiMode` 是 `NIGHT_YES`。之前一度反向修成“固定 light”，
     这是错误的。
  2. 冷启动有两个阶段：launcher/system splash 与 Pectin 自己的 `PectinSplash`。后者此前用
     `MorphingMark(expanded=true)`，展开后又变成圆形，看起来像旧标记。
- **裁决**：
  - 不再强制 light。创建 WebView 时使用
    `ContextThemeWrapper(appContext, platform dark/light theme)`，主题按当前 `uiMode` 选择：
    暗色用 `Theme.DeviceDefault.NoActionBar`，亮色用
    `Theme.DeviceDefault.Light.NoActionBar`。这样 `isLightTheme=false`，网页收到
    `prefers-color-scheme: dark`。
  - 不移除/反转 WebView 的暗色行为；算法压暗保持 WebView 默认策略。
  - 系统 splash 用显式 `ic_splash_mark`（v31 theme）；Pectin 自有 `PectinSplash` 也直接渲染
    同一个 9 瓣矢量，不再使用 MorphingMark 的圆形。
- **代价 / 边界**：暗色网页由内容作者定义；未声明 `prefers-color-scheme` 的透明页面仍可能因为
  加载完成后的白底而显示 light 样式。应用 UI 与 Web 内容都跟随系统 night mode。
- **验证**：暗色 UI 下本地 `scheme.html` 显示 `prefers dark: true`、深色背景/浅色文字
  （`r8-color-scheme.png`）；冷启动系统 splash 与 Pectin 加载页都是新 9 瓣
  （`r8-splash-new.png` / `r8-inapp-splash.png`）。

---

## ADR-026 移除 WebView UA 的 Android 10 / K 降级，恢复真实版本与型号

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：Chromium/WebView 的 User-Agent Reduction 会把 UA 固定成 `Android 10; K`，即使设备是
  Android 17。站点/兼容性检测因此把 Pectin 当成 Android 10。
- **裁决**：在 `BrowserEngine.configure` 里取 `WebSettings.getDefaultUserAgent()`，把
  `Android 10; K` 替换为 `Android ${Build.VERSION.RELEASE}; ${Build.MODEL}`；若只剩
  `Android 10` 也替换版本。保留 Chromium 的 `wv` 标记与其余 UA 结构，末尾追加 `Pectin/0.7`。
- **代价**：UA 会暴露真实设备型号；这是本产品的选择（用户要求真实版本）。Client Hints 仍可能由
  Chromium 自行降级，UA 字符串只修复传统 UA 检测。
- **验证**：真机 Android 17 / 23117RK66C 的 `navigator.userAgent` 为
  `Mozilla/5.0 (Linux; Android 17; 23117RK66C; wv) ... Pectin/0.7`（`r9-ua.png`）。

---

## ADR-027 动态取色、统一品牌图标、恢复策略与标签清空

- **日期**：2026-12-12
- **状态**：Accepted
- **问题与裁决**：
  - **动态取色**：`PectinTheme` 的 `dynamicColor` 默认是 `false`，所以 Android 12+ 从未使用
    wallpaper 取色。改为默认 `true`；Android 12+ 使用 `dynamicDark/LightColorScheme`，
    Android 26–30 回退到 Pectin 静态色板。
  - **图标一致**：NTP 顶栏和 Pectin 加载页不再用 `MorphingMark` 的 Compose 圆形/形变动画，
    统一渲染 `@drawable/ic_splash_mark`（与 `ic_launcher_foreground` 同一条 9 瓣路径）。
    系统 splash、Pectin splash、NTP 品牌位现在是同一 drawable XML。
  - **恢复策略**：新增 `restoreLastPage` 与 `restoreTabs`（默认均开，设置页可改）。
    优先级：`restoreTabs` → 全部标签；否则 `restoreLastPage` → 仅活动页；都关 → 空 NTP。
    ViewModel 保留 `lastActivePageIndex`，即使用户从空 NTP/设置页退出，也不会把"最后页"记成第一页。
  - **清空标签**：TabsSheet 增加 `Close all`（一键，无确认），engine 清空并建一个新空标签。
  - **加载条**：从胶囊内部移到外部 Box 的底部，`offset(y=1.dp)` 贴外缘；track 仍铺满直边。
  - **NTP 背景**：用户认为花瓣碰撞动效怪异，已**整体回退为静态背板**（渐变 + Cookie12/
    Clover4/SoftBurst 固定摆放与固定旋转），不再有位移、Morph、旋转或重力动画。
- **暂缓**：用户报告"已打开网页后直接搜索偶发空白"，当前无法稳定复现，按要求跳过。
- **验证**：动态橙色主题（`r11-dynamic-ntp.png`）；静态背板两帧完全一致（`r13-static_a/b.png`）；预测性返回（`r13-predictive-back.png`）；
  Close all（`r10-tabs-sheet.png`）；恢复 3/1/0 页（`r10-restore-all/last2/none.png`）；
  背景形变两帧（`r10-dyn_a/b.png`）。

---

## ADR-028 回退背景动画；内部页面启用预测性返回（已被 ADR-029 取代）

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：花瓣碰撞动效反馈"怪异"；同时只有 Activity 退出有预测性返回，设置/书签/历史/下载/
  浏览器页仍走普通 `BackHandler`，返回手势没有进度预览。
- **裁决**：
  - 删除 NTP 背景的 Animatable/碰撞/Morph/重力代码，回到纯静态背板；MotionLevel 不再影响背景。
  - 用 **`PredictiveBackHandler`** 统一接管内部返回：设置页 → 关闭设置；书签/历史/下载 → 关闭
    库页面；浏览器页 → `WebView.goBack()` 或回新标签页；NTP → 交给系统退出（保留系统预测动画）。
  - **AOSP 风格转场**：基础页（NTP/Browser）在 overlay 打开时仍保持组合，作为返回目标；
    手势进度 p 驱动 overlay 右移 `120dp * p`、缩到 `1 - 0.06p`、透明度 `1 - 0.08p`，并
    从 0 到 28dp 圆角；基础页同时从 94% 放大到 100%，其上盖一层 `0.22p` 黑色 scrim。
    这模拟 Android 14 的预测性返回：被返回页面逐渐露出、当前页缩小右移。
  - 浏览器页（无 overlay）自身应用 `120dp` 右移 + 6% 缩小；NTP 交给系统退出。
  - TabsSheet 与 Add bookmark 对话框不注册预测处理器，由 Material 组件/对话框自行处理返回。
- **代价**：内部页面是 Compose 单 Activity，无法获得系统级页面转场；用 overlay/base 缩放右移模拟。
- **验证**：设置页边缘预测手势的中间帧显示 Settings 右移缩小、NTP 从左侧/底部露出
  （`r14-aosp_mid.png`）；松手提交后回到 NTP（`r14-aosp_final.png`）。静态背板两帧差分 bbox
  为 null（`r13-static_a/b.png`）。

---

## ADR-029 AOSP Settings 式 Activity 目的地；应用内品牌标动态取色

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：
  1. ADR-028 的单 Activity overlay 预测返回只是模拟，不是 AOSP Settings 的真实跨 Activity 预测动画。
  2. 应用内九瓣标换回 drawable XML 后固定绿色；Material You 动态主题下图标不跟随壁纸色。
- **裁决**：
  - 按 AOSP `SettingsActivity` 模式，把 **Settings / Bookmarks / History / Downloads 变成独立 Activity**
    （`SettingsActivity`、`LibraryActivity`）。它们不写任何返回代码，依赖系统跨 Activity 预测返回；
    manifest 开 `enableOnBackInvokedCallback="true"`。Activity 栈返回 NTP 时由系统绘制
    scale/圆角/底层露出动画，和 AOSP Settings 一致。
  - LibraryActivity 选择 URL 时用 activity result 把 URL 交回 MainActivity，再调用
    `BrowserViewModel.navigate`；不再在 MainActivity 内维护 overlay 路由。
  - Browser 页的历史返回仍在 MainActivity 内用 `BackHandler`；NTP 退出由系统处理。
  - 应用内 NTP 品牌位与 PectinSplash 改用 **`PectinMark`**：用与 launcher 相同的九瓣 path，
    填充 `pectinOrbBrush()`（primary/primaryContainer 运行时动态色），因此图标跟随动态取色。
  - **边界**：Android 自适应 launcher 图标和系统 splash 在 Compose 之前由资源绘制，不能读取
    运行时 Material You 配色；它们仍使用绿色 `ic_launcher_foreground` / `ic_splash_mark`。
    已提供 `ic_launcher_monochrome`，launcher 开启"主题图标"时可被系统单色着色。
- **验证**：SettingsActivity 中途截图显示系统跨 Activity 动画（圆角 Settings + 下方 NTP）；
  NTP 顶部九瓣标为动态橙棕色；LibraryActivity 独立启动/返回；APK 0.9.0。
- **备注**：ADR-028 的 overlay 实现已被本 ADR 取代。

---

## ADR-030 自定义 UA、Quick dial 编辑/favicon、NTP 去动画与顶栏遮罩

- **日期**：2026-12-12
- **状态**：Accepted
- **问题/裁决**：
  - **自定义 UA**：Settings 增加无预设的纯文本框，直接写完整 UA；空字符串表示使用
    `buildUserAgent()` 的真实设备默认。`BrowserEngine.setCustomUserAgent()` 更新所有存活 WebView
    的 `settings.userAgentString`；对当前已加载页面在下次请求/刷新时生效。
  - **Quick dial**：站点从静态列表迁移到 `BrowserSettings.quickDialSites`（默认 8 项，schema 4）。
    NTP 可 Add（标题+URL）和长按 Remove；URL 自动补 `https://` 并校验 host。
    接入 favicon 自动拉取：站点 `/favicon.ico` → Google s2 → DuckDuckGo，失败时回退首字母；
    结果在内存缓存。
  - **去动画**：删除 NTP 的入场 fade/slide、齿轮旋转、搜索框按压缩放/圆角/箭头旋转、
    Quick dial Morph/逐个入场、背景 drift/morph/碰撞；仅保留平台按压 ripple。TopAppBar
    `scrolledContainerColor = Color.Transparent`，上滑不再出现渐显深色遮罩。
  - **快捷按钮文字居中**：用三个等宽 `FilledTonalButton` 替代 `ButtonGroup.clickableItem`，
    Text 填满按钮并 `textAlign=Center`。
- **图标动态色边界**：应用内 NTP/splash 的 `PectinMark` 跟随 dynamic scheme；launcher 自适应图标和
  系统 splash 在 Compose 之前绘制，Android 不提供运行时壁纸色 API，仍为绿色 drawable。已提供
  monochrome 主题图标层，需 launcher 开启“主题图标”才由系统单色着色；清 Pixel Launcher 缓存
  无法让自适应图标获得 Material You 动态色。
- **语言**：本轮未完成全局翻译；现有主界面仍硬编码英文，需明确目标页面/语言后做资源化。
- **验证**：编译/lint/27 单测；Settings 直接 UA 文本；NTP Quick dial Add/remove/favicon 代码路径。

---

## ADR-031 十语言 UI 文案与系统/应用级语言切换

- **日期**：2026-12-12
- **状态**：Accepted
- **问题**：主界面此前全部硬编码英文；需要英语、中文、印地语、西班牙语、法语、阿拉伯语、孟加拉语、
  葡萄牙语、俄语、乌尔都语。
- **裁决**：
  - 引入 `I18n` 运行时翻译层（`@Composable t(...)` / `I18n.tr(context,...)`），以英文完整句子为 key；
    不新增 10 套 string resource 的 id 维护成本，但保留 `locales_config.xml` 让 Android 13+ 的
    “应用语言”设置可选择这 10 种语言。
  - 覆盖 NTP、地址栏、错误页、Tabs、Settings、Bookmarks/History/Downloads 的可见文案；
    `%s`/`%d` 占位符在翻译表中保持完全一致，并有 JVM 测试校验每个语言包 ≥80 条、占位符一致。
  - 日期用系统 locale 格式化；`android:supportsRtl=true`，阿拉伯语/乌尔都语由 Compose 自动 RTL。
  - 未翻译 WebView 内容、域名/用户输入、下载异常详情与系统组件文案。
- **已知边界**：launcher/系统 splash 图标动态色按用户要求暂停；桌面图标仍是资源色。
- **验证**：30 项单测（新增 3 项翻译测试）；切换系统语言或 Android 13+ 应用语言后 UI 文案变化。

---

## ADR-032 Release 包名、PKCS12 签名与 20000 天证书

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - 安装包 `applicationId` 改为 `org.pectin.wvbrowser`；源码 namespace 保持 `dev.pectin.browser`，
    避免无谓的 Kotlin 包迁移，同时系统/`pm`/商店识别的是 `org.pectin.wvbrowser`。
  - 生成 `keystore/pectin-release.p12`：PKCS12、alias `pectin`、RSA 4096、SHA384withRSA、
    validity **20000 天**（至 2081-09-14）。`keystore.properties` 保存口令，二者均被 `.gitignore`
    排除，不入库；用户必须自行备份。
  - Gradle release 从根目录 `keystore.properties` 读取签名；release 暂关闭 R8/资源压缩，
    保持与已验证 debug 行为一致。APK 使用 v2 签名，minSdk 26 足够。
  - 版本 `0.12.0` / versionCode 20；release APK 已安装到真机并冷启动成功。
- **验证**：`apksigner verify` 通过；`aapt dump badging` 显示
  `package: org.pectin.wvbrowser versionCode=20 versionName=0.12.0`；证书 4096-bit，有效期 20000 天；
  `am start` 冷启动 271 ms。

---

## ADR-033 内嵌 EasyList/uBO 过滤子集与安全边界

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - `FilterEngine` 解析随包 5.50 MiB 的 EasyList/EasyPrivacy/uBO 列表，仅执行：
    - `||host^` host/子域拦截与 `@@||host^` host 白名单；
    - hosts-file（`0.0.0.0`/`127.0.0.1`）；
    - `##selector` 与 `domain##selector` cosmetic CSS。
  - **跳过带 `$` options 的 host 规则**。因为没有实现 `$third-party`、`$domain=`、`$popup` 等作用域，
    把 scoped 规则当全局 host 规则会过度封禁整站；宁可漏杀，不误杀。
  - 跳过路径正则/`*`、procedural cosmetic、scriptlet、HTML filter。
  - `shouldInterceptRequest` 对非主文档的命中返回 204 空响应；主文档永不拦。
  - 页面完成后注入 `<style id="pectin-adblock">`，通用+域名 CSS，最多 180 KB。
  - 过滤在 `Application` 的 IO 协程加载；加载完成前请求不拦。UI 有默认开启的
    “Block ads and trackers” 开关（DataStore schema 5）。
- **验证**：FilterEngineTest 5/5；真机 release logcat 显示 **93049 host / 22845 cosmetic** 规则；
  release 冷启动 129 ms。过滤规则来自已校验 sha256 的包内资产，不联网下载。
- **代价**：不是完整 uBO 语义；路径型广告和 scoped 规则会漏。后续若需要提高覆盖率，按 ADR-004
  重新评估 adblock-rust 或实现 options 求值。

---

## ADR-034 AOSP 分层设置导航；UA 展示默认值；底栏 More

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - Settings 改为 AOSP 式 **列表首页 + 独立子页 Activity**：
    - `SettingsActivity` 只显示 Browsing / Appearance / Privacy / Advanced 四行；
    - `SettingsSubActivity` 按 section 渲染子页，无自定义返回代码；Home → Sub 与 Sub → Home 都由系统跨 Activity 预测返回。
  - **User agent** 不再显示空框：`BrowserEngine.defaultUserAgent()` 暴露真实默认 UA，
    Advanced 页初始显示默认值；用户编辑后才保存为 custom，Reset 清空 custom 并恢复显示默认值。
  - 底栏原来的 Search 图标改为 **More**（MoreVert + `More`），打开 bottom sheet：
    New tab / Tabs / Bookmarks / History / Downloads / Settings。
  - 新增 **Appearance → Force dark**：API 33+ 用 `WebSettingsCompat.setAlgorithmicDarkeningAllowed`，
    API 29–32 用 `WebSettings.forceDark`；默认关闭，DataStore schema 6。
- **验证**：assembleDebug/lint/test 通过；release 待 0.14.0 打包。

---

## ADR-035 AOSP 分组设置视觉、下载根目录、UA 持久化

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - Settings 首页与子页统一为 AOSP 分组卡片：`Surface(RoundedCornerShape(28.dp), surfaceContainer)`，
    行间 inset divider；首页行含 40dp 圆形色块图标 + 标题/短摘要 + chevron；子页开关行使用
    title + 竖分隔 + Switch。**删除文档式二级说明**（“关闭后……”、“用于……”等），只保留短标签。
  - 下载保存根目录改为 `Environment.DIRECTORY_DOWNLOADS`，即
    `/storage/emulated/0/Download`；不再创建 `Download/Pectin` 子目录。Scoped Storage 用
    MediaStore `RELATIVE_PATH=Download`，旧系统用公共 Download 目录。
  - UA 持久化：`BrowserViewModel` 在 session restore 之前把 DataStore 中的 custom UA 写入
    `BrowserEngine`，避免首屏用默认 UA；Advanced Apply/Reset 立即更新现有 WebView 并 reload，
    后续新标签/弹窗继承同一 custom UA。
- **验证**：待 0.15.0 真机截图/构建。

---

## ADR-036 AOSP 设置细节与 M3 Expressive More 面板

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - 设置项补齐 AOSP 细节：`switch` 使用 check/close thumb、行高 ≥64dp、竖分隔、32dp 圆角分组、
    inset divider；首页图标使用饱和 `primary/tertiary/secondary` 背景与对应 `onPrimary/onTertiary/
    onSecondary` 前景，替代低对比 container。
  - 只恢复**短二级标题**（“主页快捷方式”“覆盖在页面上”“下次启动时”“仅对无暗色模式的页面”
    “EasyList + uBlock”），不再放“关闭后……”这类文档说明。
  - More 改为 M3 Expressive 两列大卡片网格：headline 标题、24dp 卡片、36dp tonal 图标圆、
    主/次/三级 container 配色；不再是普通 ListItem 列表。
- **验证**：0.16.0 真机截图（设置首页、Browsing 子页、More 面板）；构建/lint/测试通过。

---

## ADR-037 回退底栏实验；恢复 ButtonGroup；错误码；favicon 磁盘缓存

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - 回退底栏 ButtonGroup 实验，恢复 0.16 的 icon-only 底栏（Back/Forward/Home/More）；不再在 FloatingToolbar 内塞标准 ButtonGroup。
  - 设置首页图标恢复 `primary/tertiary/secondary/surfaceContainerHighest` 的 container 背景与对应 on 色；
    launcher 图标资源未改（动态 launcher 图标仍是平台限制）。
  - 在 NTP 的三个快捷入口使用 Material3 **standard ButtonGroup**：label 置空、icon slot 内放居中 Text，
    保留标准组的宽度/形状联动（按压时相邻按钮 bump）。
  - 错误页增加错误码二级标题：HTTP 错误显示 `HTTP <code>`；WebView 网络错误显示
    `ERR_CONNECTION_REFUSED` 等去 `net::` 前缀的浏览器错误码；未知显示 `ERR_UNKNOWN`。
  - favicon 增加 `filesDir/favicons/<host>.png` 磁盘缓存：内存 → 磁盘 → 网络；网络成功落盘，
    下次启动不再重复 fetch。
- **验证**：0.17.0 真机截图；错误码 `ERR_CONNECTION_REFUSED`；快捷 ButtonGroup；构建/lint/测试。

---

## ADR-038 AOSP ListItem 设置页；More 卡片 bump；颜色交换

- **日期**：2026-12-12
- **状态**：Accepted
- **裁决**：
  - 设置页直接采用 Compose `ListItem`（AOSP Settings `SwitchRow` 的结构）：
    首页 `ListItem(headline/supporting/leading/trailing)`，子页 `ListItem` + trailing 竖分隔 + `Switch`；
    顶部增加可过滤的 `OutlinedTextField` 搜索框（AOSP 设置首页的搜索位）。
  - 设置首页/子页统一 `Surface(28dp, surfaceContainerHigh)` 分组，inset divider；
    launcher 图标资源未改，设置图标恢复 container 背景。
  - More 卡片回到无外框网格；按压时卡片 width 权重、圆角通过 spring 动画联动
    （1.18x / 0.91x、24dp→16dp），相邻卡片 bump；New tab 与 Bookmarks 的 container 颜色交换。
  - 底栏恢复 icon-only Back/Forward/Home/More；NTP 快捷入口使用标准 ButtonGroup。
- **验证**：0.18.0 真机截图。

---

## ADR-039 显式 ripple indication 与圆角裁剪

- **日期**：2026-12-13
- **状态**：Accepted
- **问题**：上一版用 `Surface(onClick)` 实现圆角裁剪，但其内部指示层在深色卡片上几乎不可见，效果等同隐藏 ripple。
- **裁决**：改为非点击 `Surface` + 内容层 `Modifier.clip(shape).clickable(interactionSource, indication = ripple())`；
  ripple 由显式 Material3 `ripple()` 绘制，clip 跟随 24dp→16dp 的 spring 圆角变化。快捷三钮与 More 卡片共用此方案。
- **验证**：`r22-ripple-visible.png`；按压时按钮保持 bump/让位。

---

## ADR-040 WebChromeClient 文件选择与全屏视频

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `BrowserEngine` 增加 app 层桥接：`fileChooserHandler`、`showCustomViewHandler`、`hideCustomViewHandler`。
  - `PectinWebChromeClient` 实现 `onShowFileChooser` / `onShowCustomView` / `onHideCustomView`。
  - PectinApp 用 `StartActivityForResult` 打开 `FileChooserParams.createIntent()`，支持单文件/多文件
    （ClipData）；取消时回调 null。
  - 全屏自定义 View 由 Compose `AndroidView(FrameLayout)` 承载；系统返回触发
    `CustomViewCallback.onCustomViewHidden()`，`onHideCustomView` 清理 overlay。
- **验证**：0.19.0 构建/lint/单测；文件选择与视频全屏代码路径接入真实 WebView。
- **剩余**：JS alert/confirm/prompt 仍走 WebView 默认实现；camera/mic 权限请求待 P1 每站点设置。

---

## ADR-041 JS alert/confirm/prompt 走 Compose 对话框

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `BrowserEngine.jsDialogHandler` + `JsDialogRequest(type, url, message, defaultValue, JsResult)`。
  - `PectinWebChromeClient` 实现 `onJsAlert` / `onJsConfirm` / `onJsPrompt`；app 用 Compose `AlertDialog`
    显示，host 作为标题，prompt 使用 `OutlinedTextField`。
  - 多个 dialog 进入队列，第一个显示；确认/取消后调用 `JsResult.confirm/cancel`，再显示下一个。
  - onDispose 统一 cancel，避免 WebView 永久挂起。
- **验证**：真机 127.0.0.1 测试页 `alert('Hello Pectin JS dialog')` 成功显示 Compose 对话框。
- **剩余**：camera/mic `onPermissionRequest`、完整 uBO 语义、稳定性回归。

---

## ADR-042 P1 起步：页内查找与桌面版

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - BrowserScreen 地址栏增加 Find 入口；页内查找条使用 WebView `findAllAsync` / `findNext` /
    `clearMatches`，结果由 `WebFindListener` 回传 active/total；220ms debounce；返回键先关查找条。
  - More 底部增加 Desktop site 开关：`BrowserEngine.setDesktopMode(tabId, enabled)` 切换到桌面 UA、
    `useWideViewPort/loadWithOverviewMode` 并 reload；关闭时恢复 custom/default UA。
- **验证**：真机 example.com 查找 `domain` 高亮，结果 2 项；`r24-find-in-page.png`。
- **剩余 P1**：分享/PDF/打印、阅读模式、每站点设置、标签栏布局、标签组、手势、书签文件夹、同步占位。

---

## ADR-043 P1 分享链接与打印/PDF

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - More 面板底部新增 **Share link** 与 **Print / Save as PDF** 工具行，内容可滚动。
  - Share 使用 `ACTION_SEND` + `EXTRA_TEXT` 当前 URL，走系统 chooser。
  - Print 使用 `PrintManager.print` + `WebView.createPrintDocumentAdapter`，系统打印面板可保存 PDF。
  - 仅当前标签有页面时执行；NTP 下点击关闭 sheet。
- **验证**：0.22.0 构建/lint/单测；真机 More 面板显示工具行。

---

## ADR-044 P1 阅读模式

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - More → Reader mode 通过 `evaluateJavascript` 提取 article/main/body，移除 script/style/nav/header/
    footer/aside/form/button/iframe，按块级闭合标签插换行，生成 title/text/url。
  - 提取结果进入 Compose 全屏阅读界面：TopAppBar、标题、URL、正文 22dp 边距/28sp 行高；
    返回键关闭。
  - 无文章正文（<40 字符）时不打开阅读模式。
- **验证**：example.com 真机进入阅读模式；`r25-reader-mode.png`。

---

## ADR-045 P1 顶部标签栏布局

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - Settings → Browsing 增加 **Tab bar** 开关（DataStore schema 7）。
  - 浏览器地址栏下方增加横向 `LazyRow` 标签条，仅在 `tabs.size > 1` 且开关开启时显示。
  - 每个标签是 36dp、18dp 圆角的 Surface；选中使用 primaryContainer，点击选中，右侧关闭按钮。
  - NTP 不显示标签条；标签条使用 `BrowserTabState.displayTitle`，超长省略。
- **验证**：0.24.0 构建/lint/单测；标签条代码路径。

---

## ADR-046 P1 快捷手势：底栏左右滑动切换标签

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `BrowserEngine.selectNextTab/selectPreviousTab` 环形切换标签。
  - BrowserBottomToolbar 外层 `pointerInput` + `detectHorizontalDragGestures`，阈值 72dp；
    右滑上一标签，左滑下一标签。
  - Settings → Browsing 增加 **Swipe to switch tabs** 开关，DataStore schema 8。
- **验证**：0.25.0 构建/lint/单测。

---

## ADR-047 P1 每站点 Desktop site 覆盖

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `SiteSettings(desktopMode)` 按 host 存入 BrowserSettings.siteSettings（schema 9）。
  - `BrowserEngine.siteDesktopModeProvider` 在 `loadUrl` 前解析 host 并设置桌面 UA/viewport；新标签、
    恢复标签和同 host 导航都继承。
  - More 的 Desktop site 仅对当前 host 生效，副标题 “For this site”，NTP 下 switch disabled。
  - ViewModel 在 session restore 前注入 provider；PectinApp 在设置流变化时刷新 provider。
- **验证**：0.26.0 构建/lint/单测。
- **范围**：当前每站点设置仅 Desktop site；adblock/JS 等覆盖待后续。

---

## ADR-048 P1 同步接口占位

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `core:data` 新增 `SyncService` 接口与 `NoopSyncService`；状态枚举 NotConfigured/Idle/Syncing/Error。
  - PectinApplication 暴露 `syncService`，当前实现为 Noop；不包含账号/后端。
  - Settings 首页新增 Sync 行，子页 `SyncSettingsScreen` 显示 “Not configured” 和说明；不提供伪同步按钮。
- **验证**：0.27.0 构建/lint/单测。

---

## ADR-049 P1 书签文件夹

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - SQLite 升级到 v2：新增 `folders` 表，`bookmarks.folder_id` 可空列；迁移保留旧书签为未分类。
  - `BookmarkFolder` 模型、`LibraryRepository.folders`、create/delete/move API。
  - Bookmarks 页面顶部新建文件夹；All/Unfiled/文件夹 FilterChip 过滤。
  - 添加书签对话框提供 Folder 下拉（No folder + 文件夹）；导入书签默认未分类。
  - HTML 导入/导出暂不携带文件夹层级。
- **验证**：0.28.0 构建/lint/单测。

---

## ADR-050 书签文件夹管理补齐

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - Bookmarks 行增加 **Move to folder** 操作，弹窗列出 Unfiled + 文件夹。
  - 选中具体文件夹时 TopBar 显示删除文件夹按钮；删除会把该文件夹书签变为未分类。
  - 文件夹创建/过滤/添加时归类/移动/删除形成闭环；HTML 导入导出仍不保留文件夹层级。
- **验证**：0.29.0 构建/lint/单测。

---

## ADR-051 P1 标签组

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `BrowserTabState`/`TabRecord` 增加 groupId/groupName/groupColor；SessionTab schema 2 持久化。
  - Tabs sheet 顶部 Group 进入多选，选择多个标签后命名分组；组头显示颜色、名称、数量、Ungroup。
  - 分组颜色从 primary/secondary/tertiary/error 取，按名称 hash 选择。
  - 关闭组内标签后组头自动消失；session restore 保留组信息。
- **验证**：0.30.0 构建/lint/单测。

---

## ADR-052 每站点广告拦截覆盖

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `SiteSettings.adBlockEnabled: Boolean?`（null=继承全局），schema 10。
  - `BrowserEngine.siteAdBlockProvider` 在 `shouldInterceptRequest` 时按当前 record host 求值；
    site=true 覆盖全局关，site=false 覆盖全局开。
  - More 面板新增 “Block ads on this site / For this site” 开关。
- **验证**：0.31.0 构建/lint/单测。
- **P1 状态**：P1 列表（查找/桌面/分享/打印/阅读/每站点/标签栏/标签组/手势/书签文件夹/同步占位）均已实现。

---

## ADR-053 camera/mic permission 请求

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - Manifest 增加 CAMERA/RECORD_AUDIO 权限，并声明 camera/microphone 硬件 required=false。
  - WebChromeClient.onPermissionRequest → BrowserEngine.permissionRequestHandler。
  - PectinApp 显示站点级 Compose 提示（host + 允许/拒绝）；允许后再请求 Android runtime permissions，
    全部授予后 `PermissionRequest.grant(resources)`，否则 deny。
  - 多请求时先 deny 旧请求；onDispose 统一 deny。
- **验证**：0.32.0 build/lint/test（真机 getUserMedia 手测待补）。

---

## ADR-054 路径子串规则与 1.0.0 发布

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - 广告引擎在 host/hosts/cosmetic 之外增加安全的**路径子串规则**：只接受以 `/` 开头、长度 8–96、
    不含 `$ * | ^ #` 的规则；`@@/path` 作为例外，优先于 host 拦截。
  - EasyList 中 `$` options、scriptlet、`$redirect/$csp` 仍不执行，避免误杀；作为 1.0 的已知边界。
  - 最终版本 `1.0.0` / versionCode 42，package `org.pectin.wvbrowser`，签名沿用 PKCS12 证书。
- **验证**：assembleRelease/assembleDebug/lint/test；真机安装；`aapt` versionName=1.0.0。

---

## ADR-055 GPC/DNT 隐私信号与 1.1.0 版本解除

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - Privacy 新增 **Global Privacy Control (GPC)** 与 **Do Not Track (DNT)**，默认开启；DataStore schema 11。
  - 主文档导航通过 `WebView.loadUrl(url, headers)` 发送 `Sec-GPC: 1` / `DNT: 1`。
  - `WebViewCompat.addDocumentStartJavaScript` 在 document-start 注入：
    - `navigator.globalPrivacyControl`
    - `navigator.doNotTrack`
    - fetch/XHR 请求头补 Sec-GPC/DNT。
  - 关闭开关后不再发送 header，JS 属性为 false/0。
  - 版本从 1.0.0 解除，进入 1.1.0 / versionCode 43。
- **验证**：本地 127.0.0.1 服务器记录 `GPC=1 DNT=1`；页面 JS 显示 `GPC=true DNT=1`；关闭后 `GPC=None DNT=None` / `GPC=false DNT=0`。

---

## ADR-056 GitHub 发布与版本标签

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - 仓库 `github.com/mappingAu/Pectin`，默认分支 `main`；README 只保留当前状态，不展示开发过程。
  - README 顶部加入声明：`Warning: Part of the code for this project was written by AI (Vibe coding).`
  - 标签 `v1.0.0` → `20c54f6`，`v1.1.0` → `66b17d4`；两者都有 GitHub Release，附件为
    `pectin-<version>-release.apk` 与 `SHA256SUMS`。
  - 1.0.0 附件直接使用当时交付的 APK（sha256 `33b3c61f…7b020`），未重新构建覆盖。
- **验证**：下载两个附件复算 sha256 与 dist 一致；aapt 显示 versionName 1.0.0/1.1.0；apksigner 通过。

---

## ADR-057 GitHub Oops 排查与清除站点数据

- **日期**：2026-12-13
- **状态**：Accepted
- **现象**：旧版本/旧数据下打开任意 GitHub 仓库显示 GitHub 自身 “Oops!!!” 页面。
- **排查**：
  - 关闭 GPC/DNT 后仍 Oops。
  - 关闭广告拦截后 GitHub 正常；但仅记录到 `collector.github.com/github/collect` 被拦。
  - 卸载并全新安装同一 1.1.0/1.1.1 后，广告拦截默认开启也能正常打开 GitHub。
  - 结论：旧 WebView 站点状态（GitHub cookies/service worker/本地存储）导致错误页，非规则引擎必然误杀 GitHub。
- **修复**：Privacy 新增“Clear cookies and site data”，清理 Cookie、WebStorage、form data、HTTP auth、
  WebView cache/history；版本 1.1.1 / code 44。
- **验证**：清理后 GitHub 仓库正常载入；截图 `gh_afterclear` 记录于设备，未入库。

---

## ADR-058 广告过滤误杀收窄与标签栏默认关闭

- **日期**：2026-12-13
- **状态**：Accepted
- **背景**：`mcjs-r2.pages.dev` 的镜像选择弹窗在 Pectin 中布局损坏。最初怀疑 1.0 起新增的
  全局路径子串规则与通用 cosmetic 规则；后续确认**不是过滤命中**（无子资源被拦、关闭过滤仍复现），
  真正原因是 Compose AndroidView 直接承载 WebView 导致 CSS `vh` 解析为 0。
- **裁决**：
  - **删除全局路径子串规则**：`/foo` 不再参与匹配；只保留 `||host/path` 并按 host/subdomain 限定。
  - **禁用通用 `##selector`**：只应用 `example.com##selector` 这类域名限定规则；避免 4k 通用选择器
    在无关站点隐藏弹窗/覆盖层。
  - 保留 `||host^`、`@@||host^`、hosts-file 与 scoped path。
  - 顶部标签栏改为可选，默认关闭；schema 12 迁移将旧数据 `tabBarEnabled` 置 false。
- **验证**：adblock 单测（host/path scoped、generic cosmetic ignored）、data schema 12、build/lint。
  过滤收窄作为安全加固保留，但已确认不是该弹窗问题的根因。

---

## ADR-059 Compose AndroidView 直接承载 WebView 导致 CSS vh=0

- **日期**：2026-12-13
- **状态**：Accepted
- **根因**：
  - Pectin 把引擎持有的 WebView 直接作为 `AndroidView` 的根返回。
  - 在这种 Compose 互操作布局下，页面 CSS 的 `90vh` 计算为 0（CDP 验证：
    `innerHeight=804`，`getComputedStyle(div).height='0px'`），导致 `max-height:90vh`
    的 `.dialog-box` 高度为 0、内容溢出，出现白色错位弹窗。
  - 同一 WebView 放在普通 Activity / FrameLayout 中时 `90vh=822.857px`；Via 等浏览器
    使用标准 View 容器，所以正常。
  - 广告过滤不是根因：页面无被拦子资源，关闭过滤仍复现。
- **修复**：
  - `BrowserScreen` 的 `AndroidView` 根改为 `FrameLayout`，WebView 以 MATCH_PARENT 加入；
    update 时重新挂载到正确容器。
  - 版本 1.1.3 / code 46。
- **验证**：真机 1.1.3 打开 `mcjs-r2.pages.dev/assets/game?ver=26.2`，用户守则与镜像弹窗
  正常居中显示；截图 `artifacts/r41-webview-vh-fixed.png`。

---

## ADR-060 下载通知权限与完成通知

- **日期**：2026-12-13
- **状态**：Accepted
- **根因**：Android 13+ 需要运行时 `POST_NOTIFICATIONS`；Manifest 有权限，但应用从未请求，
  所以前台下载服务和通知都被系统隐藏，表现为“静默、无通知”。
- **修复**：
  - MainActivity 启动时对 API 33+ 请求 `POST_NOTIFICATIONS`（ActivityResultContracts）。
  - 下载完成时额外发一条 `Download complete` 通知（id 2102，auto-cancel），
    不再随前台服务停止而被移除。
  - 进度通知仍使用 `downloads` 低重要性 channel（无声音，但可见）。
- **验证**：真机 1.1.4 授权通知后下载 test.bin，通知栏显示
  `Pectin · Download complete · test.bin`；截图 `artifacts/r42-download-notification.png`。

---

## ADR-061 下载通知使用标准 channel

- **日期**：2026-12-13
- **状态**：Accepted
- **问题**：1.1.4 使用 `IMPORTANCE_LOW`，通知栏归类为“静音”，不是标准通知。
- **修复**：
  - 新 channel `downloads_v2`，`IMPORTANCE_DEFAULT`（系统默认声音/展示级别）。
  - 启动服务时删除旧 `downloads` channel，避免旧静音设置继续生效。
  - 进度与完成通知均使用新 channel。
  - README 删除 Browsing / Download notification 两张截图，只保留 New tab / Settings。
- **验证**：真机 1.1.5 下载 test.bin；`dumpsys notification` 显示
  `downloads_v2 mImportance=3`，旧 `downloads` 为 `mDeleted=true`；通知 id=2102 importance=3。

---

## ADR-062 下载通知拆为进度/完成两条并带操作

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - `downloads_v3` 使用 `IMPORTANCE_HIGH`，进度与完成通知都会 heads-up 弹出。
  - 进度通知（id 2101，ongoing）：
    - `Pause`：`PendingIntent.getForegroundService` → `ACTION_PAUSE`
    - `Stop`：`ACTION_CANCEL`
  - 完成通知（id `2200 + downloadId % 100000`，每条下载独立）：
    - `Open`：`ACTION_VIEW` 打开 `destinationUri`，带读权限
    - `Delete`：`DownloadActionReceiver` 删除 MediaStore 文件 + 数据库记录，并取消通知
    - `Cancel`：仅取消通知
  - 接收器在 Manifest 注册为 `exported=false`，通过通知 PendingIntent（系统身份）触发。
- **验证**：真机 1.1.6 下载 20 MB 慢文件：
  - 进度通知 `id=2101 importance=4 actions=2`，动作“暂停”“停止”
  - 完成通知 `id=2211 importance=4 actions=3`，动作“打开”“删除”“取消”
  - 截图/DB 记录；README 截图精简保持不变。

---

## ADR-063 搜索引擎、建议、可配置新标签页与 UA 版本

- **日期**：2026-12-13
- **状态**：Accepted
- **裁决**：
  - 新增 `SearchEngine` 目录：Google / Bing / DuckDuckGo / Brave / 百度 / Yandex，
    地址栏与内置新标签页搜索统一使用 `searchEngineId` 的 `%s` 模板。
  - `suggestionProviderId` 可选上述 provider 或 `off`；地址栏输入时拉取 JSON 建议并显示下拉。
  - `newTabMode`：`builtin` / `web` / `file`。
    - web 使用 `newTabUrl`；
    - file 使用 SAF `OpenDocument`（`*/*`，不限制类型）并持久化 content URI 权限；
    - 新标签/Home/关闭全部/无恢复启动都会套用该设置。
  - UA 的 Pectin 字段改为真实应用版本 `Pectin/1.2.0`；下载与 favicon 请求同步。
  - DataStore schema 13；版本 1.2.0 / code 50。
- **验证**：设置页可见搜索/建议/新标签页配置；1.2.0 构建/lint/单测；真机安装。

---

## ADR-064 新标签页搜索建议与 1.2.1

- **日期**：2026-12-13
- **状态**：Accepted
- **问题**：1.2.0 的建议下拉只接在浏览器地址栏；用户实际在内置新标签页搜索框输入，因此看到“建议不工作”。
- **修复**：
  - `ExpressiveSearchField` 接入 `SuggestionFetcher`，用户输入后 250 ms 拉取并显示下拉。
  - 点击建议直接提交搜索；`Off` provider 不发请求。
  - 浏览器地址栏与新标签页共用同一 provider 设置和解析器。
  - UA 的 Pectin 版本改为 `Pectin/1.2.1`（随 1.2.1 构建）。
- **验证**：1.2.1 真机新标签页输入 `cat`，显示
  `catchplay / cat / catch catch / cathay pacific …`；构建/lint/单测通过。

---

## ADR-065 注册 .html/.htm 打开

- **日期**：2026-12-13
- **状态**：Accepted
- **实现**：
  - MainActivity 新增 HTML intent-filter：
    - `content://` + `text/html` / `application/xhtml+xml`
    - `content://` + pathPattern `.html` / `.htm`（兼容不提供 MIME 的文件管理器）
    - `file://` + pathPattern `.html` / `.htm`
  - 外部 content URI 通过 `MainActivity` 的 VIEW 处理进入当前/新标签页。
  - WebView `allowFileAccess=true`（file:// 私有文件），`allowContentAccess=true` 已有。
  - 版本 1.2.2 / code 52；UA `Pectin/1.2.2`。
- **验证**：`content://com.android.externalstorage.documents/.../pectin_test.html` 真机正常渲染；
  截图 `artifacts/r47-html-open.png`。
- **边界**：Android scoped storage 下 `file:///sdcard/...` 仍可能 `ERR_ACCESS_DENIED`，文件管理器通常发 content URI；不申请广泛存储权限。

---

## ADR-066 1.3.0：可执行下载提醒、速度、Safari 布局、滚动收起与 Google 登录

- **日期**：2026-12-20
- **状态**：Accepted
- **新功能**：
  - 可执行下载：`DownloadSafety` 按扩展名/MIME 识别 apk/exe/msi/bat/sh 等，`PectinApp` 在 enqueue 前弹
    “该文件为可执行程序，请谨慎下载”确认框。
  - 下载页：`DownloadRow` 用 `bytesDownloaded`/`updatedAt` 增量计算速度，显示 `x / y · MB/s`。
  - 布局：
    - `safariLayoutEnabled`：独立后退圆钮、地址胶囊（左 More、右加载/停止）、独立标签圆钮；隐藏底栏。
    - `collapseAddressBar` / `collapseBottomBar`：原布局下滑收起，WebView `setOnScrollChangeListener` 控制。
  - WebView 底栏触摸区仅绑到 `HorizontalFloatingToolbar`，不再覆盖整条底部。
- **修复**：
  - Google 登录：Google 域名使用不含 `wv`/Pectin 的 Chrome UA；`accounts.google.com` 页面暂停广告过滤。
  - 崩溃防护：WebView destroy/pause/resume 加 `runCatching`；12 标签 + RUNNING_LOW/COMPLETE trim 压力测试无 FATAL。
- **验证**：1.3.0 构建/lint/单测；真机 APK 警告弹窗截图；Safari 布局截图；压力测试进程存活。

---

## ADR-067 Google 登录 “Something went wrong” 根因与修复（1.3.1）

- **日期**：2026-12-20
- **状态**：Accepted
- **复现**：Google 登录页输入任意字符串（如 `test`），Pectin 1.3.0 弹出
  “Something went wrong”；关闭 GPC/DNT 后变为正常的 “Couldn't find this account”。
- **根因**：GPC/DNT document-start 脚本里对 `window.fetch` / `XMLHttpRequest` 的 monkey-patch。
  - 对 `Request` 对象创建空 `Headers` 覆盖了原请求头；
  - `Sec-GPC`/`DNT` 是不安全头，控制台持续报 `Refused to set unsafe header`，Google 登录脚本请求失败。
- **修复**：
  - 移除 fetch/XHR 头注入，仅保留主文档导航的 `Sec-GPC`/`DNT` 头和
    `navigator.globalPrivacyControl` / `navigator.doNotTrack` 属性。
  - 保留 Google 域名标准 Chrome UA 与 `accounts.google.com` 页面暂停过滤。
  - 版本 1.3.1 / code 54；UA `Pectin/1.3.1`。
- **验证**：1.3.1 真机输入 `test` 后进入正常 “Couldn't find this account” 校验，不再出现
  “Something went wrong”；截图 `artifacts/r49-google-login-fixed.png`。

## 后续待决（不阻塞当前轮次）

- 同步接口的协议与冲突策略（先留接口，不联网）。
- 阅读模式的提取规则与版权边界。
- 标签组的持久化模型。
- 平板/折叠屏双栏布局（WindowSizeClass）。
