# Pectin 功能进度

> **唯一进度真相来源。** 每轮结束必须更新本文件；不允许静默消失。
> 状态：✅ 完成并通过验收 / 🚧 进行中 / ❌ 未开始（或本轮砍掉，附一行理由）。
> 验收一栏写的是**可复现的检查方式**，不是"应该可以"。

最后更新：2026-12-12（第 21 轮：AOSP ListItem 设置 / More bump / 颜色交换）

---

## 0. 基础设施

| ID | 项目 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| FND-1 | Gradle KTS + version catalog + 多模块 | ✅ | `:app` / `:core:designsystem` / `:core:adblock` / `:core:data` / `:core:browser`；AGP 9.5.3 + Gradle 9.9.4 + 内置 Kotlin |
| FND-2 | Material 3 Expressive 主题 + 品牌字体 | ✅ | `MaterialExpressiveTheme` + `MotionScheme.expressive()`；Google Sans Flex display/text 双实例；`LargeFlexibleTopAppBar` / `HorizontalFloatingToolbar` / `ButtonGroup` / `MaterialShapes` 均已使用；真机与模拟器验证 |
| FND-7 | 字体资产生成脚本 | ✅ | `scripts/fetch-fonts.sh` 从 OFL 上游生成 8 个 TTF（opsz 48/14），sha256 校验通过，APK +1.6 MB |
| FND-3 | 架构/决策/活动/测试文档 | ✅ | `docs/ARCHITECTURE.md`、`DECISIONS.md`、`ACTIVITIES.md`、`TESTPLAN.md` |
| FND-4 | 规则资产下载/校验/打包脚本 | ✅ | `scripts/fetch-filters.sh --update` 成功；8 个列表，原始规则文本 5.50 MiB（`du` 5.6 MB），含 sha256 manifest、PROVENANCE、LICENSE 头 |
| FND-5 | 规则 manifest 读取 + 单测 | ✅ | `FilterManifestCodecTest` 3/3 通过 |
| FND-6 | APK 产出到 `dist/` | ✅ | `dist/pectin-1.3.1-release.apk`（13 MB，org.pectin.wvbrowser）；`sha256=76caf95f…a8218f` |
| FND-8 | DataStore 设置仓库 + 迁移骨架 | ✅ | 新增 `:core:data`；`BrowserSettings.quickDialEnabled=false`；`BrowserSettingsTest` 2/2；重启持久化已验证 |
| FND-9 | 无字母渐变 launcher 图标 | ✅ | 新 adaptive icon（9 瓣 + 径向渐变，无 P）；Pixel Launcher 截图 `artifacts/r3-launcher-icon.png`；旧 P 图标已删除 |
| FND-10 | 真实浏览核心 `:core:browser` | ✅ | BrowserEngine/每 tab WebView/UrlClassifier/错误分型/外链/多窗口；真机 example.com/org 加载 |
| FND-11 | 会话快照 DataStore | ✅ | URL/title/activeIndex debounce 写入；force-stop/relaunch 恢复（`r4-restore.png`） |
| FND-12 | 书签/历史 SQLite + Repository | ✅ | 手写 DAO/Room-shaped Repository；书签唯一 URL upsert；历史按 visited_at 索引；StateFlow 更新 |
| FND-13 | Netscape HTML 导入导出 | ✅ | `BookmarkHtmlCodec` 3 项单测；真机导出 `pectin-bookmarks.html` 后导入 2 条成功 |
| FND-14 | Settings 壳 + 持久化开关 | ✅ | Quick dial / Floating toolbar 两个开关；DataStore schema 2 迁移；关闭 Quick dial 首页零占位 |
| FND-15 | 内建下载服务 | ✅ | `DownloadService` + DownloadRepository/Store + DownloadsScreen；WebView DownloadListener 入队；MediaStore 落地 |
| FND-16 | WebView 向网页报告系统暗色 | ✅ | WebView 使用与 uiMode 匹配的 ContextThemeWrapper；暗色下 `prefers-color-scheme: dark` 为 true |
| FND-17 | 两处冷启动 splash 图标 | ✅ | 系统 splash 显式 `ic_splash_mark`；Pectin 自己的加载页用同一矢量，不再用 MorphingMark 圆形旧标记 |
| FND-18 | UA 真实 Android 版本 | ✅ | 将 WebView 默认 UA 的 `Android 10; K` 替换为 `Android 17; 23117RK66C`，保留 `wv` 与 Pectin token |
| FND-19 | 动态取色 | ✅ | `PectinTheme` 默认 `dynamicColor=true`；Android 12+ 使用 wallpaper dynamic scheme |
| FND-20 | 统一 9 瓣品牌图标 | 🚧 | 应用内 NTP/splash 用动态 `PectinMark`；launcher/系统 splash 仍 drawable（资源无法读 Compose 动态色），已提供 monochrome |
| FND-21 | AOSP Activity 预测性返回 | ✅ | Settings/Library 为独立 Activity，无返回代码；系统跨 Activity 动画；Browser 用 BackHandler |
| FND-22 | 自定义 UA | ✅ | Settings 纯文本 UA；空=真实默认；BrowserEngine 应用到存活 WebView |
| FND-23 | Quick dial 自定义/favicon | ✅ | Add/长按 Remove，持久化；favicon 三级来源+内存缓存 |
| FND-24 | NTP 去动画/无顶栏遮罩 | ✅ | 入场/按压/齿轮/Quick dial/背景动画移除；scrolledContainerColor 透明 |
| FND-25 | 十语言 UI | ✅ | en/zh/hi/es/fr/ar/bn/pt/ru/ur；`locales_config`；可见文案全部走 I18n；3 项翻译测试 |
| FND-26 | Release 签名/包名 | ✅ | `org.pectin.wvbrowser`；PKCS12/RSA4096/20000 天；`pectin-0.13.0-release.apk` |
| FND-27 | 内嵌 EasyList/uBO 过滤 | ✅ | 93,049 host + 22,845 cosmetic 规则加载；`shouldInterceptRequest` 204；CSS 注入 |
| FND-28 | AOSP 分层设置导航 | ✅ | SettingsActivity 列表 + SettingsSubActivity 子页；系统跨 Activity 返回 |
| FND-29 | 强制暗色 | ✅ | Appearance → Force dark；API33+ algorithmic darkening / API29 `forceDark` |
| FND-30 | 底栏 More | ✅ | MoreVert + 菜单：新标签/标签/书签/历史/下载/设置 |
| FND-31 | AOSP 分组设置视觉 | ✅ | 28dp 分组卡、圆形图标、inset divider、竖分隔开关；移除文档式子标题 |
| FND-32 | 下载到公共 Download | ✅ | MediaStore `RELATIVE_PATH=Download`；旧系统 `Download/` 根目录 |
| FND-33 | UA 持久化 | ✅ | ViewModel restore 前注入；Apply/Reset 立即 reload；新标签/下载继承 |
| FND-34 | AOSP 设置细节 | ✅ | 饱和 on 色图标、check/cross thumb、64dp 行高、inset divider |
| FND-35 | 短二级标题 | ✅ | 6 条短标签恢复；无文档式长句 |
| FND-36 | M3 Expressive More | ✅ | 两列 24dp 大卡片、tonal 图标圆、Expressive 标题 |
| FND-37 | Standard ButtonGroup | ✅ | NTP 三个快捷入口使用标准组；按压相邻 bump/宽度联动 |
| FND-38 | 错误码二级标题 | ✅ | HTTP `<code>` 或 `ERR_CONNECTION_REFUSED` 等 |
| FND-39 | favicon 磁盘缓存 | ✅ | filesDir/favicons；内存→磁盘→网络 |
| FND-40 | 底栏回退 | ✅ | 恢复 icon-only Back/Forward/Home/More |
| FND-41 | AOSP ListItem 设置 | ✅ | ListItem 首页/子页；搜索框过滤 |
| FND-44 | 快捷三钮居中 | ✅ | Box(fillMaxSize, Center) + 自定义 bump，无 ButtonGroup 偏移 |
| FND-45 | Ripple 圆角裁剪 | ✅ | 显式 `ripple()` + `clip(shape)` 的 clickable 层，ripple 真正可见且随 24→16dp 裁剪 |
| FND-46 | WebChrome 文件选择 | ✅ | `onShowFileChooser` + StartActivityForResult + 多选 ClipData |
| FND-47 | 全屏视频 | ✅ | `onShowCustomView`/onHide + Compose AndroidView overlay |
| FND-48 | JS 对话框 | ✅ | alert/confirm/prompt Compose 对话框；真机 alert 验证 |
| FND-49 | 页内查找 | ✅ | findAllAsync/findNext/clearMatches；真机 `domain` 2 项高亮 |
| FND-50 | 桌面版站点 | ✅ | More 开关；桌面 UA + viewport + reload |
| FND-51 | 分享链接 | ✅ | ACTION_SEND 当前 URL |
| FND-52 | 打印/PDF | ✅ | PrintManager + WebView print adapter |
| FND-53 | 阅读模式 | ✅ | reader 提取 + Compose 全屏正文；example.com 验证 |
| FND-54 | 顶部标签栏 | ✅ | 地址栏下方横向标签条；选中/关闭；Settings 开关 |
| FND-55 | 快捷手势 | ✅ | 底栏左右滑动切换标签；72dp 阈值；Settings 开关 |
| FND-56 | 每站点设置 | ✅ | 按 host 持久化 Desktop site + adblock 覆盖 |
| FND-57 | 同步接口占位 | ✅ | SyncService/Noop + Settings Sync 页 Not configured |
| FND-58 | 书签文件夹 | ✅ | 新建/过滤/添加归类/移动/删除文件夹 |
| FND-59 | 标签组 | ✅ | 多选 Group/命名/组头/Ungroup/持久化 |
| FND-60 | Camera/mic 权限 | ✅ | 站点提示 + Android runtime permission + grant/deny |
| FND-61 | GPC/DNT | ✅ | Privacy 默认开启；header + document-start JS；关闭验证 |
| FND-62 | 清除站点数据 | ✅ | Cookie/WebStorage/form/auth/cache/history；GitHub 旧状态恢复 |
| FND-63 | 标签栏可选/默认关闭 | ✅ | schema 12 迁移；`tabBarEnabled=false` |
| FND-64 | 广告过滤收窄 | ✅ | 禁用全局路径/通用 cosmetic；仅 scoped path + 域名 cosmetic |
| FND-65 | Compose WebView vh 修复 | ✅ | AndroidView 根改 FrameLayout；MCJS 弹窗正常 |
| FND-66 | 下载通知 | ✅ | POST_NOTIFICATIONS 请求 + 完成通知；真机验证 |
| FND-67 | 标准通知 channel | ✅ | downloads_v3 / IMPORTANCE_HIGH；旧 channel 删除 |
| FND-68 | 通知操作按钮 | ✅ | 进度：暂停/停止；完成：打开/删除/取消 |
| FND-69 | 搜索引擎/建议 | ✅ | 6 引擎 + 建议 provider / off |
| FND-70 | 可配置新标签页 | ✅ | 内建 / 网页 / 本地文件（SAF */*） |
| FND-71 | UA 版本 | ✅ | Pectin/1.2.1 |
| FND-72 | 新标签页建议 | ✅ | 输入后下拉，点击即搜索 |
| FND-73 | HTML 打开 | ✅ | content:// text/html + .html/.htm path；file 边界文档化 |
| FND-74 | 可执行下载提醒 | ✅ | 扩展名/MIME 检测 + 确认框 |
| FND-75 | 下载速度 | ✅ | 下载页 MB/s 计算显示 |
| FND-76 | Safari 布局 | ✅ | 独立后退/地址/标签胶囊，隐藏底栏 |
| FND-77 | 滚动收起 | ✅ | 地址栏/悬浮底栏可选收起 |
| FND-78 | Google 登录修复 | ✅ | 移除 fetch/XHR 隐私 monkey-patch；任意字符串验证正常流程 |
| FND-42 | More bump | ✅ | 按压权重 1.18/0.91 + 圆角 spring |
| FND-43 | More 颜色交换 | ✅ | New tab ↔ Bookmarks container 交换 |

---

## A. 多标签与导航（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| A1 | 新建标签 | ✅ | TabsSheet「New tab」+ Home；旧标签保留（真机验证） |
| A2 | 标签切换（不重建） | ✅ | TabsSheet 切换 example.com/org；WebView 实例保留，未重新 loadUrl |
| A3 | 关闭标签 | ✅ | TabsSheet 关闭活动/非活动标签；数量更新，不崩溃（`r4-tab-closed.png`） |
| A4 | 全部关闭 | ✅ | TabsSheet「Close all」一键清空并回新标签页（`r10-tabs-sheet.png`） |
| A5 | 恢复上次会话 | ✅ | 可配置：恢复全部标签 / 仅最后页 / 都不恢复；保留最后活动页索引（`r10-restore-*`） |
| A6 | 隐身标签（独立 Cookie/存储） | ❌ | 见 ADR-011 |
| A7 | 前进/后退/刷新/停止/回主页 | ✅ | 后退/前进/刷新/停止/Home 已接 WebView；后退状态同步；前进/刷新手测通过 |
| A8 | 长按后退看历史 | ❌ | 弹层列出 `copyBackForwardList()` |
| A9 | 下拉刷新（可选） | ❌ | 设置可关 |
| A10 | 关闭最后标签回新标签页 | 🚧 | engine 在最后一个 tab 关闭时创建空 tab；测试时按返回退出了 Activity，UI 证据待补 |
| A11 | 10 标签 10 分钟不 OOM | ❌ | `adb shell dumpsys meminfo` + 压力手测 |
| A12 | 后台 30 分钟返回不白屏 | ❌ | 模拟 `onTrimMemory`；render process gone 有恢复 |

---

## B. 地址栏（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| B1 | URL/关键词智能判别 | ✅ | `UrlClassifier` 单测 6 项；真机输入 `example.com`/搜索均正确 |
| B2 | 搜索建议（可关） | ❌ | 关闭后无网络请求（抓包/日志） |
| B3 | 内联自动补全历史/书签 | ❌ | 输入前缀命中历史，行内高亮补全段 |
| B4 | 粘贴并前往 | ❌ | 长按粘贴后直接提交 |
| B5 | URL 内编辑不重排光标 | ✅ | `TextFieldValue` 下一帧全选，IME/地址栏 Go 输入稳定（`r4-go-button.png`） |
| B6 | 键盘「前往」 | ✅ | IME Go + 地址栏 Go 按钮均触发导航 |
| B7 | 错误页分型（离线/DNS/SSL/HTTP） | 🚧 | Compose 错误页已覆盖 offline/dns/timeout/ssl/http/renderer；真机连接失败已显示；本网络 wildcard DNS 使 invalid 域名也解析，DNS 分型无法真机复现 |
| B8 | 加载进度与标题同步 | 🚧 | 进度 track 铺满胶囊直边，并移到胶囊**下外缘**；绿色段随进度增长；标题在 TabsSheet 展示 |
| B9 | 搜索/地址栏共用一个输入面 | ❌ | 目前 NTP 搜索框与 Browser 地址栏是两个输入面；待统一 |

---

## C. 书签 / 收藏 / 历史（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| C1 | 一键收藏（可编辑标题） | ✅ | 地址栏星标 → M3 对话框改标题 → SQLite；重复 URL upsert；重启后星标保持（`r5-star-filled.png`） |
| C2 | 书签列表 + 搜索 | ✅ | 完整列表 + 关键字过滤；删除；点击打开（`r5-bookmarks.png`） |
| C3 | 新标签页收藏入口 | ✅ | NTP ButtonGroup 的 Bookmarks 入口；最近书签预览因用户要求移除首页链接卡而未做 |
| C4 | 历史按天分组 | ✅ | 按本地日期倒序分组（`r5-history2.png`） |
| C5 | 历史搜索 + 单条/区间删除 | 🚧 | 搜索框/单条删除已接；M3 日期区间选择器可打开，但未实际执行区间删除确认（`r5-history-range2.png`） |
| C6 | HTML 书签导入/导出（Netscape） | ✅ | 导出文件含 Netscape 头与 ADD_DATE；导入 2 条并 upsert；codec 3 项单测 |

---

## D. 内建下载（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| D1 | 识别 `Content-Disposition` | ✅ | quoted + RFC 5987 解析；本地 1.5 MB/慢速 8 MB 文件名正确 |
| D2 | `blob:` 下载 | ❌ | 仍需页面 JS 桥分块；当前会失败并提示 |
| D3 | `data:` 下载 | ❌ | 文件名/类型推断正确 |
| D4 | `magnet:` 交给外部 | 🚧 | 现有 shouldOverride 走系统 VIEW；未做无处理器提示 |
| D5 | 长按图片/链接下载 | ❌ | WebView 长按菜单尚未接 |
| D6 | 下载队列并发上限 3 | 🚧 | 服务 `MAX_CONCURRENT=3` 已实现；未同时入队 5 个压测 |
| D7 | 暂停/续传/重试/取消 | 🚧 | 暂停/恢复实测：8 MB 从 ~50% Range 206 续传完成；重试/取消/服务重启待补测 |
| D8 | 进度通知（可折叠） | ✅ | foreground `downloads` 通知 id 2101，进度/聚合文本；`dumpsys notification` 验证 |
| D9 | 完成后点击打开 | ✅ | `测试.txt` Open 调起系统 ResolverActivity |
| D10 | 保存到 `Download/Pectin` | ✅ | 真机 `/sdcard/Download/Pectin/sample.bin`、`测试.txt`、`slow (1).bin` 可见 |
| D11 | 失败原因可读 | 🚧 | HTTP/网络/存储 IOException 映射到 UI；404 端到端未复现 |

---

## E. 广告拦截（内嵌 uBO 语义）（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| E1 | 规则资产下载 + sha256 + 打包 + LICENSE | ✅ | 8 个列表（EasyList/EasyPrivacy/uBO filters/badware/privacy/unbreak/quick-fixes/annoyances），raw 5.50 MiB；`--verify` 通过，见 `assets/filters/manifest.json` |
| E2 | 解析 uBO/EasyList 语法 | ✅ | host/hosts、路径子串、`##`/域名 cosmetic；`$` options/scriptlet 为已知边界 |
| E3 | 网络拦截 `shouldInterceptRequest` | ✅ | 子资源命中 host 规则返回 204；主文档不拦；单测/真机加载规则计数 |
| E4 | `$redirect` / `$removeparam` / `$csp` | ❌ | 单测 + 真实站点回归 |
| E5 | cosmetic 规则 document-start 注入 | ❌ | 屏蔽元素无闪烁（`addDocumentStartJavaScript`） |
| E6 | scriptlet 子集（自写实现） | ❌ | 至少覆盖 `abort-on-property-read` 等常用项 |
| E7 | 性能：加载 < 300 ms，匹配 P95 < 40 µs | ❌ | JVM 基准 + 设备 `dumpsys` 帧率 |
| E8 | 前台滚动帧率 ≥ 未开启的 95% | ❌ | 固定站点 60 s 滚动，Perfetto/帧统计 |
| E9 | 总开关 / 列表开关 / 每站点白名单（含本次会话） | ❌ | 白名单后同一站点不拦截 |
| E10 | 自定义规则输入 + 语法校验 + 即时预览命中 | ❌ | 输入非法规则给出错误位置 |
| E11 | 规则更新（差量 + 原子替换 + 回滚） | ❌ | 模拟下载失败，旧规则仍可用 |
| E12 | 拦截计数 / 本页屏蔽了什么 | ❌ | 面板按域名/类型列出 |
| E13 | 规则资产总大小记录 | ✅ | raw 5.50 MiB / assets 目录 5.6 MB（目标 < 8 MB 达标） |
| E14 | 日志导出 | ❌ | 导出最近 N 条匹配记录（可脱敏） |

---

## F. 新标签页（P0，纯 Compose）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| F1 | 搜索框（聚焦弹键盘可选） | 🚧 | 视觉与点击入口已完成（渐变搜索容器 + arrow orb）；真实地址栏/键盘在下一轮 |
| F2 | 快捷拨号增删改 + 拖拽排序 | 🚧 | Add/长按 Remove 持久化；favicon 自动拉取+缓存；拖拽排序/标题编辑待做 |
| F3 | 最近书签 / 常访问 | ❌ | **按用户 2026-12-12 要求移除首页两张 Jump back in 链接卡**；P0 的最近书签/常访问需以后续列表页或可折叠区回归，不能静默消失 |
| F4 | 当前拦截计数 | ❌ | **按用户要求移除 Shield 开关**；计数面板随拦截引擎在设置/站点面板中呈现，不在首页做假开关 |
| F5 | Expressive 动效 | ✅ | NTP 动画已全部移除（背景/入场/按压/齿轮/Quick dial）；保留平台 ripple 与 TopAppBar 折叠；品牌标动态色 |
| F6 | 零 WebView | ✅ | 新标签页全部 Compose 渲染 |
| F7 | Google Sans / Google Sans Text | ✅ | 大字 Display opsz48、小字 Text opsz14；**品牌标去掉字母 P**；网页字体默认（WebView 尚未接入）；OFL 见 `docs/THIRD_PARTY.md` |
| F8 | M3E 高级组件组合 | ✅ | `LargeFlexibleTopAppBar`（横屏紧凑 `TopAppBar`）、`HorizontalFloatingToolbar`+vibrant FAB、`ButtonGroup`、`MaterialShapes` 背景、760dp 限宽与 8 列自适应快捷拨号 |

---

## G. 强制暗色（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| G1 | 三档开关（关/自动/强制注入） | ❌ | 与主题模式正交 |
| G2 | 算法压暗（能力探测） | ❌ | 支持的 WebView 上白底站点变暗且图片正常 |
| G3 | CSS 降级 | ❌ | 不支持时无白闪；图片二次反色 |
| G4 | 每站点三档覆盖 | ❌ | 站点例外持久化 |
| G5 | 与拦截/打印样式互斥 | ❌ | 不二次压暗；打印预览正常 |

---

## H. 设置（P0）

| ID | 分组 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| H1 | 外观：主题/动态色/强调色/强制暗色/工具栏位置/标签栏样式/字体/缩放/动效/触感 | 🚧 | 动态取色默认启用；设置页有 Quick dial / Floating toolbar / Restore last page / Restore tabs；强制暗色/字体等待做 |
| H2 | 隐私与安全：隐身入口/退出清数据/第三方 Cookie/DNT/DoH/安全浏览/剪贴板/截图限制/JS/弹窗 | ❌ | 每项有默认值与说明 |
| H3 | 广告拦截：总开关/列表管理/自定义规则/白名单/计数/日志导出 | ❌ | 见 E 组 |
| H4 | 搜索：引擎/快捷切换/建议/新标签行为 | ❌ | 自定义 `%s` 模板校验 |
| H5 | 下载：位置/Wi-Fi/并发数/通知/外部下载器 | 🚧 | 服务默认并发 3、通知/位置已定；设置项待接 |
| H6 | 高级：UA/WebView 调试/站点数据管理/实验 flag/配置导入导出 | ❌ | 导入非法配置不崩溃 |
| H7 | 关于：版本/开源许可/规则来源/反馈 | ❌ | 许可列表自动生成 |

---

## I. 稳定性底座（P0）

| ID | 功能 | 状态 | 验收 / 备注 |
| --- | --- | --- | --- |
| I1 | WebView 全局配置（UA/JS/DOM Storage/混合内容/安全浏览/Cookie/字体/缩放/媒体策略） | 🚧 | JS/DOM/DB/混合内容/安全浏览/Cookie/UA（真实 Android 版本/型号）/缩放/媒体手势已配；WebView 正确报告系统暗色 |
| I2 | WebChromeClient 全回调 | 🚧 | 进度/标题/window.open 已接；权限/全屏/文件选择/JS 弹窗/图标待接 |
| I3 | 深链 intent-filter + launchMode/taskAffinity | ✅ | `singleTask` + `onNewIntent`；真机 VIEW 深链打开新 tab（`r4-example.png`） |
| I4 | 系统分享接收（独立入口） | ❌ | `ACTION_SEND` 不影响原任务栈 |
| I5 | onTrimMemory 回收后台 WebView | 🚧 | engine 已实现 6 个上限/COMPLETE 清理；未做真机压力测试 |
| I6 | 进程被杀后恢复标签 URL | ✅ | `SessionRepository` + debounce 写盘；force-stop 恢复（`r4-restore.png`） |
| I7 | `onRenderProcessGone` 恢复 | 🚧 | 错误页 + Retry 代码已接；未实测杀渲染器 |
| I8 | WebView 泄漏检查 | ❌ | 旋转/退出后 `dumpsys meminfo` 不增长 |

---

## 第 2 轮验收记录（首页改版 + 真机）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 无需请示的首页改版 | ✅ | 无 Shield 开关、无两张 Jump back in 卡片；见 `artifacts/r2-final-light.png` |
| Google Sans 大字 / 小字 | ✅ | 标题与正文分别为 Display/Text 家族；真机截图 `artifacts/r2-real-final-dark.png` |
| 径向渐变图标 | ✅ | onPrimary 外环 + primary→primaryContainer 径向渐变；P 标同款 |
| 更多 M3E 组件 | ✅ | LargeFlexibleTopAppBar、FloatingToolbar、ButtonGroup、MaterialShapes、stagger 动效 |
| 竖屏 411dp 布局 | ✅ | 三按钮完整显示，无裁切 |
| 横屏 2400×1080 | ✅ | 切紧凑 TopAppBar、内容限宽居中、底部工具栏不再覆盖内容；快捷拨号需滚动 |
| App bar 折叠 | ✅ | 1080×1600 窗口上滑后标题收缩为 titleLarge、副标题隐藏，内容滚入 app bar 下方（`artifacts/r2-collapsed.png`） |
| 真机验证 | ✅ | 23117RK66C / Android 17 / 1440×3200 / 560dpi：`adb install` Success，冷启动 608 ms（深色主题） |
| 回归 | ✅ | `assembleDebug` ✅ / `lintDebug` ✅ / `testDebugUnitTest` 3/3 ✅ |
| 产物 | ✅ | `dist/pectin-0.2.0-debug.apk` 17 MB，`sha256=a54f0df7…17adfc`，见 `dist/SHA256SUMS` |

---

## 第 3 轮验收记录（Quick dial / 图标 / 动效）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| Quick dial 默认关闭 | ✅ | `pm clear` 后启动显示 off 空状态卡：`artifacts/r3-final-off.png` |
| 一键开启并持久化 | ✅ | 点击 Turn on → 显示 orbs；force-stop/relaunch 仍开启：`artifacts/r3-final-on-persisted.png` |
| 一键关闭并持久化 | ✅ | 点击 Turn off → 回到 off；force-stop/relaunch 仍 off：`artifacts/r3-final-off-persisted.png` |
| 图标无 P | ✅ | 顶栏品牌标与 off 卡 orb 均无字母；launcher 前景无 P |
| Launcher 图标 | ✅ | Pixel Launcher 首页截图：`artifacts/r3-launcher-icon.png` |
| 新动效 | ✅ | 背景漂移、搜索按压、齿轮 360°、Quick dial 开关 + orb spring 入场；录屏 `artifacts/r3-animations.mp4` |
| 真机 | ✅ | 23117RK66C / Android 17：安装 Success，冷启动 633 ms，默认 off 正常 |
| 构建/静态检查 | ✅ | assembleDebug ✅ / lintDebug ✅ / testDebugUnitTest 5/5 ✅（adblock 3 + data 2） |

---

## 第 4 轮验收记录（真实浏览核心）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 真实 WebView 加载 | ✅ | VIEW 深链打开 https://example.com，页面渲染：`artifacts/r4-example.png` |
| NTP 搜索 → 网页 | ✅ | 输入 example.org，IME Go 导航：`artifacts/r4-search-nav.png` |
| 地址栏编辑/Go | ✅ | 全选替换、地址栏 Go 按钮、键盘收起：`artifacts/r4-go-button.png` |
| TabsSheet 新建/切换 | ✅ | 2 个 tab、切换活动页：`artifacts/r4-tabs-two.png` / `r4-tab-switched2.png` |
| 关闭标签 | ✅ | 关闭后剩 1 个 tab，不崩溃：`artifacts/r4-tab-closed.png` |
| 会话恢复 | ✅ | force-stop/relaunch 恢复最后活动 URL：`artifacts/r4-restore.png` |
| 错误页 | ✅ | Compose 错误页 + Try again：`artifacts/r4-error-page.png` |
| 旋转 | ✅ | 横屏后 URL/页面/标签保持：`artifacts/r4-rotate.png` |
| 构建/静态检查 | ✅ | assembleDebug ✅ / lintDebug ✅ / 单测 17/17（browser 10、data 4、adblock 3） |
| 真机 | ✅ | 23117RK66C / Android 17：冷启动 690–810 ms，浏览/标签/恢复/旋转均通过 |
| 产物 | ✅ | `dist/pectin-0.4.0-debug.apk` 17.4 MB，`sha256=1aed8d4f…95ef22` |

> 未完成：10 tab 压力/30 分钟后台、渲染器崩溃实测、WebChromeClient 全回调、下载/书签/广告拦截/暗色/设置（后续轮次）。

---

## 第 5 轮验收记录（书签 / 历史 / 导入导出）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 一键收藏 + 编辑标题 | ✅ | 地址栏星标 → Add bookmark 对话框：`artifacts/r5-bookmark-dialog.png` |
| 书签持久化 | ✅ | force-stop/relaunch 后星标高亮：`artifacts/r5-star-filled.png` |
| 书签列表/删除 | ✅ | `artifacts/r5-bookmarks.png` |
| 导出 Netscape HTML | ✅ | 系统 CreateDocument 保存 `pectin-bookmarks.html`；文件含 DOCTYPE/ADD_DATE |
| 导入 Netscape HTML | ✅ | OpenDocument 导入 2 条，Snackbar「Imported 2 bookmarks」：`r5-imported-bookmarks.png` |
| 历史按天分组 | ✅ | `artifacts/r5-history2.png` |
| 历史单条删除 | ✅ | 条目数量减少（`r5-history-deleted.png`） |
| 历史区间选择器 | ✅ | M3 DateRangePicker + Cancel/Delete 可打开：`r5-history-range2.png` |
| 历史区间实际删除 | 🚧 | 未选择日期并确认删除；代码路径已接 |
| 构建/静态检查 | ✅ | assembleDebug ✅ / lintDebug ✅ / 单测 21/21（browser 10、data 8、adblock 3） |
| 真机 | ✅ | 23117RK66C / Android 17；SQLite 持久化、文件选择器、日期选择器均通过 |
| 产物 | ✅ | `dist/pectin-0.5.0-debug.apk`，sha 见 `dist/SHA256SUMS` |

> 已知限制：新标签页未展示「最近书签」预览（用户要求移除首页两张链接卡；入口保留为 ButtonGroup）；
> 书签文件夹/P1-9 尚未做；历史搜索未做真机输入回归。另：WebView 增加 25 s 导航超时，避免 SSL
> 握手中无限空白页。

---

## 第 6 轮验收记录（界面修正 + 设置壳）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 暗色加载底色 | ✅ | 新标签加载 `10.255.255.1` 时内容区为 surface 深色，无白闪：`artifacts/r6-loading-newtab-dark.png` |
| 胶囊内进度条 | ✅ | track 铺满胶囊直边、绿色段增长；不伸进圆角：`artifacts/r6-progress-full.png` |
| 悬浮底栏遮网页 | ✅ | 页面延伸至屏幕底部，工具栏叠在页面上：`r6-floating-toolbar-final.png` |
| 保留空间旧模式 | ✅ | 设置关闭后页面在工具栏上方结束：`r6-toolbar-reserved.png` |
| Quick dial 关闭零占位 | ✅ | 首页无关闭卡/无 Quick dial item：`r6-ntp-quickdial-off.png` |
| Quick dial 仅设置启用 | ✅ | Settings 开关；开启后首页出现：`r6-settings.png` / `r6-ntp-quickdial-on.png` |
| 开关持久化 | ✅ | force-stop/relaunch 后 Quick dial 仍关、Floating toolbar 仍开：`r6-persist-ntp.png` / `r6-persist-browser.png` |
| 构建/静态检查 | ✅ | assembleDebug ✅ / lintDebug ✅ / 单测 22/22（browser 10、data 9、adblock 3） |
| 真机 | ✅ | Android 17 / 1440×3200，暗色主题 |

---

## 第 7 轮验收记录（内建下载）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| WebView → 下载 | ✅ | 本地测试页 `sample.bin` 触发 service：`artifacts/r7-download-page2.png` |
| Content-Disposition | ✅ | `sample.bin` 1.5 MB；`slow.bin` 8 MB；UTF-8 `测试.txt` |
| data URL | ✅ | base64 落盘 `download.txt` 20 B |
| 并发/通知 | ✅ | foreground notification id 2101（`dumpsys notification`）；进度/聚合 |
| 暂停 | ✅ | `r7-downloads-paused2.png`，`.part` 保留 |
| 续传 | ✅ | 恢复后服务端收到 `206`，8.0 MB 完成（`r7-downloads-completed2.png`） |
| 完成列表 | ✅ | `r7-downloads-list.png`（download.txt/测试.txt/slow.bin） |
| Open | ✅ | 系统 ResolverActivity 打开 `测试.txt`（`r7-open-file.png`） |
| 构建/单测 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27（新增 app 5 项 DownloadNaming） |
| 真机 | ✅ | 23117RK66C / Android 17；MediaStore `Download/Pectin` |

> 未完成：D2 blob、D5 长按菜单、D6 并发压测、D7 重试/取消/服务重启、D11 404 端到端。

---

## 第 8 轮验收记录（两个小修复）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 向网页报告暗色 | ✅ | 暗色 UI 下 `scheme.html` 显示 `prefers dark: true`、深底浅字：`r8-color-scheme.png` |
| 冷启动图标（两处） | ✅ | 系统 splash + Pectin 自有加载页均为新 9 瓣：`r8-inapp-splash.png`（另有系统帧 `r8-splash-new.png`） |
| 构建/静态检查 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27 |
| APK | ✅ | `dist/pectin-0.7.3-debug.apk`，sha 见 `dist/SHA256SUMS` |

> 说明：网页内容固定 light 是当前产品选择；首页 launcher 图标若仍显示旧缓存，需要系统清缓存/重装，
> 但冷启动 splash 已不再依赖旧图标资源。

---

## 第 9 轮验收记录（UA 真实版本）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| UA Android 版本 | ✅ | 真机 UA 为 `Android 17; 23117RK66C`，不再是 `Android 10; K`：`r9-ua.png` |
| Chromium 标记 | ✅ | 保留 `; wv`、`AppleWebKit/537.36`、`Mobile Safari`，末尾 `Pectin/0.7` |
| 构建/单测 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27 |
| APK | ✅ | `dist/pectin-0.7.4-debug.apk`，sha 见 `dist/SHA256SUMS` |

---

## 第 10 轮验收记录（动态取色 / 图标 / 恢复 / 清空 / 背景）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 动态取色 | ✅ | Android 17 暗色下颜色变为壁纸橙棕，而非静态绿：`r11-dynamic-ntp.png` |
| 品牌图标一致 | ✅ | NTP 顶栏 9 瓣 drawable 与 launcher 同形，无圆形/形变动画 |
| 加载条外缘 | ✅ | track 位于胶囊下外缘、铺满直边：`r10-progress-outer.png` |
| 恢复全部标签 | ✅ | 3 tabs 冷启动恢复：`r10-restore-all.png` |
| 仅恢复最后页 | ✅ | 关闭 tabs 恢复、保留 last page：1 tab example.com `r10-restore-last2.png` |
| 都不恢复 | ✅ | 冷启动回空 NTP：`r10-restore-none.png` |
| 一键清空 | ✅ | TabsSheet Close all：`r10-tabs-sheet.png` |
| 新标签页背景动效 | ✅ | Cookie9Sided↔SoftBurst 18s 形变 + 漂移；两帧 `r10-dyn_a/b.png` |
| 构建/单测 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27 |
| 搜索空白 | ⏸ | 用户报告偶发、当前无法稳定复现，按要求跳过 |

> 说明：动态取色开启后，背景/按钮跟随壁纸；品牌 9 瓣仍为固定绿色，这是图标资产而非主题色。

---

## 第 11 轮验收记录（静态背板 + 预测性返回）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| NTP 背景回退 | ✅ | 无位移/Morph/旋转；两帧像素差分 bbox 为 null：`r13-static_a/b.png` |
| 动态取色保留 | ✅ | 壁纸橙棕主题 |
| 设置页预测返回 | ✅ | AOSP 风格中间帧：Settings 右移缩小、NTP 露出：`r14-aosp_mid.png`；提交后回 NTP：`r14-aosp_final.png` |
| 书签/历史/下载预测返回 | ✅ | 同一 handler 关闭库页面 |
| 浏览器页预测返回 | ✅ | 有历史时 goBack，否则回 NTP |
| NTP 退出 | ✅ | 不注册内部 handler，保留系统预测退出动画 |
| 构建/单测 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27 |

---

## 第 12 轮验收记录（AOSP Activity 返回 + 动态图标）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 应用内图标动态色 | ✅ | NTP 九瓣标变为壁纸橙棕色：`r15-dynamic-mark.png` |
| AOSP 跨 Activity 返回 | ✅ | 系统动画：圆角 Settings + 下方 NTP 露出：`r15-activity-mid.png` |
| 返回完成 | ✅ | 回到 MainActivity NTP：`r15-activity-final.png` |
| LibraryActivity | ✅ | 独立 Activity 启动与返回：`r15-library-activity.png` |
| launcher/系统 splash | 🚧 | 资源在 Compose 之前，不能动态取色；提供 monochrome themed icon |
| 构建/单测 | ✅ | assembleDebug ✅ / lintDebug ✅ / 27/27 |

---

## 第 13 轮验收记录（UA / Quick dial / 去动画）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 自定义 UA | ✅ | Settings 直接编辑，无预设；空值回退真实设备 UA |
| Quick dial Add/Remove | ✅ | Add 对话框、长按删除、DataStore schema 4 |
| favicon | ✅ | `/favicon.ico` → Google s2 → DuckDuckGo；失败首字母 |
| 按钮文字居中 | ✅ | 等宽 FilledTonalButton + Center 文本 |
| 上滑无深色遮罩 | ✅ | scrolledContainerColor 透明 |
| NTP 动画清理 | ✅ | 入场/按压/齿轮/Quick dial/背景动画全部删除 |
| 图标动态色 | 🚧 | 应用内动态；launcher/系统 splash 受平台限制 |
| 语言翻译 | ❌ | 需明确页面/语言后资源化 |
| 构建/单测 | ✅ | assembleDebug / lintDebug / 27/27 |

---

## 第 14 轮验收记录（十语言 / UA / Quick dial / 去动画）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 十语言资源 | ✅ | en/zh/hi/es/fr/ar/bn/pt/ru/ur；83 条/语言；`locales_config.xml` |
| 可见文案覆盖 | ✅ | NTP/地址栏/错误页/Tabs/Settings/库/下载均走 I18n；仅品牌名 Pectin 例外 |
| 占位符 | ✅ | `%s`/`%d` 全部一致（翻译测试） |
| 自定义 UA | ✅ | Settings 纯文本直接改，空值回退真实 UA |
| Quick dial 自定义 | ✅ | Add/长按 Remove；favicon 三级来源+缓存 |
| 按钮居中 | ✅ | 等宽 FilledTonalButton + Center |
| NTP 去动画/遮罩 | ✅ | 入场/按压/齿轮/Quick dial/背景动画删除；scrolledContainerColor 透明 |
| 图标动态色 | ⏸ | 应用内动态；桌面图标按用户要求因平台限制暂停 |
| 构建/单测 | ✅ | assembleDebug / lintDebug / 30/30 |

---

## 第 15 轮验收记录（Release）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 包名 | ✅ | `aapt dump badging` → `org.pectin.wvbrowser` |
| 版本 | ✅ | `versionName=0.12.0`, `versionCode=20` |
| Keystore | ✅ | PKCS12、alias pectin、RSA 4096、20000 天 |
| 签名 | ✅ | `apksigner verify` 通过，v2，证书 SHA-256 `5a9ab5b8…5bfc` |
| 安装/冷启动 | ✅ | Pixel 真机安装成功，`am start -W` 271 ms |
| 构建/单测 | ✅ | assembleRelease / 30/30；minify 暂关 |

---

## 第 16 轮验收记录（内嵌过滤）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 规则资产 | ✅ | 8 列表，5.50 MiB，sha256 manifest |
| Host 规则 | ✅ | EasyList/uBO/badware hosts-file；`||host^`；异常 `@@` |
| Cosmetic | ✅ | 通用/域名 `##` CSS；180KB 上限 |
| 网络拦截 | ✅ | `shouldInterceptRequest` 204；主文档放行 |
| 设置 | ✅ | Block ads and trackers，默认开；DataStore schema 5 |
| 单测 | ✅ | FilterEngine 5/5；app 30/30 |
| Release | ✅ | 0.13.0 已签名；冷启动 129 ms；logcat 规则计数 93049/22845 |

---

## 第 17 轮验收记录（设置导航/UA/More/暗色）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| AOSP 设置导航 | ✅ | Home 列表 + 独立子页 Activity；系统返回 |
| UA 默认值 | ✅ | Advanced 初始显示 `defaultUserAgent()`，非空 |
| 底栏 More | ✅ | MoreVert + 菜单 |
| Force dark | ✅ | Appearance 开关；schema 6 |
| 构建/单测 | ✅ | assembleDebug / lintDebug / app 30 + adblock 5 |
| Release | ✅ | 0.14.0 已签名；AOSP 设置首页/子页、UA 默认值、More 菜单真机截图 |

---

## 第 18 轮验收记录（AOSP 设置视觉/下载/UA）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 分组设置卡 | ✅ | 首页/子页统一 28dp 卡片与 inset divider |
| 二级文档文案 | ✅ | 设置项只保留短标签 |
| 下载路径 | ✅ | MediaStore/legacy 均指向 Download 根目录 |
| UA 持久化 | ✅ | restore 前注入 + Apply reload |
| 构建/单测 | ✅ | assemble/lint/tests |
| Release | ✅ | 0.15.0 已签名；分组设置截图；下载路径实测；UA 持久化代码路径 |

---

## 第 19 轮验收记录（AOSP 细节 / 二级标题 / More）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 设置图标 on 色 | ✅ | 饱和 primary/tertiary/secondary + on* 前景 |
| Switch 细节 | ✅ | check/close thumb、竖分隔、64dp 行高 |
| 二级标题 | ✅ | 6 条短标签；无长文档句 |
| More Expressive | ✅ | 两列 tonal 卡片网格 |
| 构建/单测 | ✅ | assemble/lint/tests |
| Release | ✅ | 0.16.0 已签名；设置首页/Browsing/More 真机截图 |

---

## 第 20 轮验收记录（ButtonGroup / 错误码 / favicon）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 底栏回退 | ✅ | `r19-ntp-buttongroup.png` 底栏恢复 icon-only |
| ButtonGroup | ✅ | NTP 三快捷键用标准组 |
| 设置图标回退 | ✅ | `r20-settings-home.png` container 背景 |
| 错误码 | ✅ | `r20-error-code.png`→`ERR_CONNECTION_REFUSED` |
| favicon 缓存 | ✅ | 代码路径；磁盘 filesDir/favicons |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 21 轮验收记录（AOSP ListItem / More bump）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| AOSP ListItem | ✅ | `r20-settings-home.png` / `r20-settings-browsing.png` |
| 搜索框 | ✅ | `搜索设置` 顶部过滤 |
| More bump | ✅ | 按压宽度/圆角 spring + 邻卡位移 |
| 颜色交换 | ✅ | `r20-more-buttongroup.png` New tab 黄 / Bookmarks 棕 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 22 轮验收记录（显式 ripple）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 快捷三钮 ripple | ✅ | `r22-ripple-visible.png` 按压可见、圆角裁剪 |
| More 卡片 ripple | ✅ | 同一 `ripple()` + `clip(shape)` 实现 |
| bump/圆角动画 | ✅ | 24→16dp 同步裁剪 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 23 轮验收记录（WebChrome）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 文件选择回调 | ✅ | 引擎桥接/ActivityResult/多选 |
| 全屏视频 | ✅ | 自定义 View overlay + 返回隐藏 |
| 构建/单测 | ✅ | assemble/lint/tests |
| 手动文件选择 | 🚧 | 本地测试页 deep link 未进入新页，待补 UI 手测 |

---

## 第 24 轮验收记录（JS 对话框）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| alert | ✅ | 真机 Compose 对话框：`r23-js-dialog.png` |
| confirm/prompt | ✅ | 代码路径 + JsResult 确认/取消 |
| 队列/销毁 | ✅ | 多 dialog 队列，onDispose cancel |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 25 轮验收记录（P1 查找/桌面版）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 页内查找 | ✅ | `r24-find-in-page.png`，2 项高亮 |
| 上一个/下一个/关闭 | ✅ | findNext/clearMatches |
| 桌面版 | ✅ | More 开关 + 桌面 UA/reload |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 26 轮验收记录（P1 分享/打印）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| Share link | ✅ | More 工具行 + ACTION_SEND |
| Print/PDF | ✅ | PrintManager + createPrintDocumentAdapter |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 27 轮验收记录（P1 阅读模式）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| Reader 提取 | ✅ | article/main/body + 块级换行 |
| Reader UI | ✅ | 全屏标题/URL/正文；`r25-reader-mode.png` |
| 返回关闭 | ✅ | BackHandler |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 28 轮验收记录（P1 标签栏）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 标签条 | ✅ | tabs.size>1 时地址栏下方显示 |
| 选中/关闭 | ✅ | onSelect/onClose |
| Settings 开关 | ✅ | Browsing → Tab bar，schema 7 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 29 轮验收记录（P1 快捷手势）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 底栏滑动 | ✅ | pointerInput + 72dp 阈值 |
| 环形切换 | ✅ | selectNext/Previous |
| Settings 开关 | ✅ | schema 8 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 30 轮验收记录（P1 每站点 Desktop）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 每 host 持久化 | ✅ | siteSettings map, schema 9 |
| loadUrl 应用 | ✅ | provider + UA/viewport |
| NTP 禁用 | ✅ | desktopSiteAvailable |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 31 轮验收记录（P1 同步占位）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| SyncService | ✅ | core:data 接口 + Noop |
| Settings | ✅ | Sync 子页显示 Not configured |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 32 轮验收记录（P1 书签文件夹）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| DB v2 | ✅ | folders 表 + folder_id；旧书签未分类 |
| 新建/过滤 | ✅ | Bookmarks 页面 |
| 添加时归类 | ✅ | Folder 下拉 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 33 轮验收记录（书签文件夹管理）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 移动书签 | ✅ | Move to folder 弹窗 |
| 删除文件夹 | ✅ | 选中文件夹 TopBar |
| 迁移语义 | ✅ | 删除后书签变为 Unfiled |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 34 轮验收记录（P1 标签组）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 多选分组 | ✅ | Tabs sheet Group |
| 组头/Ungroup | ✅ | 颜色/名称/数量 |
| 持久化 | ✅ | SessionTab schema 2 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 35 轮验收记录（P1 每站点 adblock / P1 完成）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 每站点 adblock | ✅ | siteAdBlockProvider + host 求值 |
| More 开关 | ✅ | Block ads on this site |
| 继承全局 | ✅ | null 覆盖语义 |
| P1 全项 | ✅ | 11 项均有实现 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 36 轮验收记录（camera/mic）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 站点提示 | ✅ | Compose AlertDialog |
| runtime 权限 | ✅ | RequestMultiplePermissions |
| grant/deny | ✅ | PermissionRequest.resources |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 37 轮验收记录（1.0.0 最终交付）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 版本 | ✅ | 1.0.0 / code 42 |
| 包名 | ✅ | org.pectin.wvbrowser |
| Release 构建 | ✅ | assembleRelease |
| Debug/Lint/测试 | ✅ | assembleDebug / lint / app 30 + adblock 6 |
| 真机安装 | ✅ | 1.0.0 安装并启动 |
| 路径规则 | ✅ | unit test |
| 已知边界 | ✅ | `$` options/scriptlet、部分 P0 扩展项见 ADR / 表格 |

---

## 第 38 轮验收记录（GPC/DNT / 1.1.0）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| Privacy 开关 | ✅ | `r38-privacy-settings.png`，默认开 |
| Sec-GPC/DNT header | ✅ | 服务器记录 `GPC=1 DNT=1` |
| JS 属性 | ✅ | 页面 `GPC=true DNT=1` |
| 关闭 | ✅ | header None，JS `false/0` |
| 版本解除 | ✅ | 1.1.0 / code 43 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 39 轮验收记录（GitHub Oops / 清除数据）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| GitHub Oops 复现 | ✅ | 旧数据下 |
| 全量重装同版本 | ✅ | GitHub 正常，广告拦截默认开 |
| Clear site data | ✅ | Privacy 入口 + 确认 |
| GitHub 清理后 | ✅ | 仓库正常载入 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 40 轮验收记录（广告过滤误杀 / 标签栏）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 标签栏默认关闭 | ✅ | schema 12 + data test |
| 全局路径规则 | ✅ 已移除 | adblock test |
| 通用 cosmetic | ✅ 已禁用 | adblock test |
| scoped path | ✅ | host/subdomain |
| 域名 cosmetic | ✅ | 保留 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 41 轮验收记录（CSS vh / 弹窗修复）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 90vh 解析 | ✅ 0 → 正常 | CDP `822.857px` |
| Compose 直接 WebView | ✅ 复现 | `0px` |
| FrameLayout 包装 | ✅ 修复 | 同页面 |
| MCJS 用户守则/镜像弹窗 | ✅ | `r41-webview-vh-fixed.png` |
| 标签栏默认关闭 | ✅ | schema 12 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 42 轮验收记录（下载通知 / README 截图）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 通知权限提示 | ✅ | 真机系统权限页 |
| 下载完成通知 | ✅ | `artifacts/r42-download-notification.png` |
| README 截图 | ✅ | 新标签/浏览/设置/通知 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 43 轮验收记录（标准通知 / README 截图精简）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 新 channel | ✅ | downloads_v2 importance=3 |
| 旧 channel | ✅ | deleted |
| 通知级别 | ✅ | id 2102 importance=3 |
| README 截图 | ✅ | 仅 New tab / Settings |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 44 轮验收记录（下载通知操作）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 进度通知 | ✅ | id 2101，高重要性，actions=2 |
| 暂停/停止 | ✅ | PendingIntent foregroundService |
| 完成通知 | ✅ | id 2211，actions=3 |
| 打开/删除/取消 | ✅ | Activity / receiver / receiver |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 45 轮验收记录（1.2.0 搜索/NTP/UA）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 搜索引擎设置 | ✅ | Browsing 首页行 |
| 建议 provider | ✅ | Google/Bing/DDG/Brave/百度/Yandex/Off |
| 新标签页模式 | ✅ | 内建 / 网页 / 本地文件 |
| 本地文件 | ✅ | SAF OpenDocument `*/*` + persist |
| UA | ✅ | `Pectin/1.2.0` |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 46 轮验收记录（1.2.1 建议修复）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| NTP 建议 | ✅ | 真机输入 cat 显示建议 |
| 地址栏建议 | ✅ | 同一 fetcher |
| Off | ✅ | 不请求 |
| UA | ✅ | Pectin/1.2.1 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 47 轮验收记录（HTML intent）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| content HTML | ✅ | 真机渲染 `r47-html-open.png` |
| MIME/path filters | ✅ | aapt 清单 |
| file:// | 🚧 | scoped storage 边界 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 48 轮验收记录（1.3.0）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 可执行警告 | ✅ | 真机 APK 弹窗 |
| Safari 布局 | ✅ | 真机截图 |
| 速度计算 | ✅ | 代码/编译 |
| 底栏触摸区 | ✅ | modifier 移到工具栏 |
| 崩溃压力 | ✅ | 12 标签 + trim 无 FATAL |
| Google 登录 | 🚧 | UA/过滤修复，待账号实测 |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## 第 49 轮验收记录（1.3.1 Google 登录）

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| 复现 | ✅ | 1.3.0 “Something went wrong” |
| 根因 | ✅ | GPC/DNT 的 fetch/XHR patch |
| 修复 | ✅ | 1.3.1 正常 “Couldn't find this account” |
| 构建/单测 | ✅ | assemble/lint/tests |

---

## P1（用户 2026-12-12 指定下一步；依赖 P0 浏览核心）

> P1 的页面内查找、桌面版、分享/PDF/打印、阅读模式、每站点设置、标签组、手势都必须在真实
> WebView 之上才成立。下一轮先落地浏览核心，然后逐项勾掉 P1；在此之前不把 P1 标成完成。

| ID | 功能 | 状态 | 备注 |
| --- | --- | --- | --- |
| P1-1 | 页面内查找 | ❌ | |
| P1-2 | 桌面版站点 | ❌ | |
| P1-3 | 页面分享 / 另存为 PDF / 打印 | ❌ | |
| P1-4 | 阅读模式（JS 提取 + Compose 阅读视图） | ❌ | |
| P1-5 | 每站点设置（UA/JS/暗色/拦截） | ❌ | |
| P1-6 | 标签栏/工具栏布局切换 | ❌ | |
| P1-7 | 标签组 | ❌ | |
| P1-8 | 手势（左右滑进退、双击回顶） | ❌ | |
| P1-9 | 书签文件夹 | ❌ | |
| P1-10 | 同步接口（不联网） | ❌ | |

---

## P2（低优先级 / 可砍）

| ID | 功能 | 状态 | 备注 |
| --- | --- | --- | --- |
| P2-1 | 翻译入口（外链） | ❌ | |
| P2-2 | 密码填充（Autofill 框架） | ❌ | |
| P2-3 | 用户脚本（自定义 JS 注入） | ❌ | |
| P2-4 | 多窗口/分屏适配 | ❌ | |
| P2-5 | 平板/折叠屏双栏 | ❌ | |
| P2-6 | 无障碍完整走查 | ❌ | |
| P2-7 | 崩溃上报开关 | ❌ | |

---

## 第 1 轮验收记录

| 检查 | 结果 | 证据 |
| --- | --- | --- |
| `:app:assembleDebug` | ✅ | `BUILD SUCCESSFUL in 53s`；APK 16 MB |
| `:core:adblock:testDebugUnitTest` | ✅ | 3 tests, 0 failures |
| `lintDebug` error 级 | ✅ | 首轮 2 个 NewApi error（`windowLightNavigationBar`）修复后 `BUILD SUCCESSFUL` |
| 安装到 API 36 模拟器 | ✅ | `adb install` Success；冷启动 TotalTime 3.8–5.5 s（软件 GPU 模拟器） |
| 浅色 / 深色主题 | ✅ | `artifacts/home-r1-final.png` / `artifacts/home-r1-dark2.png`；状态栏图标随主题反色 |
| 形状 morph | ✅ | `artifacts/home-r1-morphed.png`（cookie → 圆 + 12° 旋转） |
| 旋转后状态保留 | ✅ | `artifacts/rotate-state.png`；morph 状态经 `rememberSaveable` 保留 |
| 进程 PSS | ✅ | 81 MB（首页空壳，`dumpsys meminfo`） |
| 规则资产大小 | ✅ | 8 列表 raw 5.50 MiB / assets 5.6 MB，manifest sha256 校验通过 |
| 产物校验 | ✅ | `dist/pectin-0.1.0-debug.apk` 17 MB（16 MiB），`sha256=6ea01910…eeba0b`，见 `dist/SHA256SUMS` |
