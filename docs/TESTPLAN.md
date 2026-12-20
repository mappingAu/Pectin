# Pectin 手测清单（TESTPLAN）

> 每轮按此清单执行能覆盖的功能，记录到文末「手测记录」。没有跑的项目必须写原因。
> 设备/模拟器：`pectin` AVD（Android API 36, x86_64, 1080×2400, 2 GB RAM），`emulator-5554`。

## 0. 环境与命令

```bash
export ANDROID_HOME=$HOME/Android/Sdk
export PATH=$ANDROID_HOME/platform-tools:$PATH

# 构建
./gradlew :app:assembleDebug
./gradlew :app:lintDebug
./gradlew test

# 安装
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 启动
adb shell am start -n dev.pectin.browser/.MainActivity

# 截图
adb exec-out screencap -p > /tmp/pectin.png

# 查看崩溃
adb logcat -d -s AndroidRuntime:E chromium:E

# 内存
adb shell dumpsys meminfo dev.pectin.browser | head -30
```

## 1. 第 1 轮必测

| # | 检查 | 步骤 | 期望 |
| --- | --- | --- | --- |
| R1-1 | 冷启动 | `adb install` 后启动 | 2 s 内出现新标签页，无闪退 |
| R1-2 | Expressive 主题 | 观察首页 | 圆角/颜色/字体层级正常，不是默认蓝紫 M3 |
| R1-3 | 形状 morph | 点击左上圆形 P 标 | 9 边 cookie 平滑 morph 成圆，松手不闪跳 |
| R1-4 | ToggleButton | 点击 "Shield on/off" | 状态切换、形状与颜色有 expressive 动画 |
| R1-5 | 深色主题 | `adb shell cmd uimode night yes` | 背景/文字/卡片切为暗色，对比度正常；切回 light 无残留 |
| R1-6 | 旋转 | 旋转屏幕 | 首页状态保留（morph 开关不重置）；无崩溃 |
| R1-7 | 返回 | 按系统返回 | 退出应用，不留下空 Activity |
| R1-8 | 无 WebView 泄漏 | 反复启动/退出 5 次 | `dumpsys meminfo` 无持续增长 |
| R1-9 | 规则资产 | 检查 APK `assets/filters/` | manifest + 列表文件存在；sha256 与 manifest 一致 |
| R1-10 | 布局小屏 | 模拟器 1080×2400 与 720p | 快捷拨号 4 列不溢出；文字不截断 |

## 1b. 第 2 轮首页改版验收（2026-12-12）

设备：`90313d3`（23117RK66C，Android 17 / SDK 37，1440×3200，560 dpi）+ `emulator-5554`（API 36）。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R2-1 | 首页无 Shield 开关 | 顶部只有 P 标、Pectin 标题、设置 | ✅ |
| R2-2 | 首页无两张 Jump back in 卡片 | 只有搜索、快捷入口、快捷拨号 | ✅ |
| R2-3 | 大字 Google Sans | 标题/Quick dial 标题字形正确 | ✅ 真机+模拟器 |
| R2-4 | 小字 Google Sans Text（opsz14） | 按钮/标签/正文字形正确 | ✅ |
| R2-5 | 图标径向渐变 | onPrimary 外环 + primary→primaryContainer 渐变 | ✅ 截图 `r2-final-light.png` / `r2-real-final-dark.png` |
| R2-6 | 快捷 orb 按压 morph | Circle → Cookie9Sided + spring | ✅ 代码与模拟点击；截图难以捕捉按压帧 |
| R2-7 | ButtonGroup 完整显示 | 三个标签在 411 dp 宽度不裁切 | ✅ |
| R2-8 | FloatingToolbar | 后退/前进禁用且明显变暗；Home/Search/标签可点 | ✅ |
| R2-9 | 横屏 | 紧凑 TopAppBar，内容限宽，工具栏不覆盖内容 | ✅ 快捷拨号需滚动 |
| R2-9b | App bar 折叠 | 上滑后标题收缩、副标题隐藏、背景变 scrolledContainer | ✅ `artifacts/r2-collapsed.png` |
| R2-10 | 真机安装/启动 | `adb install` Success；冷启动 < 1 s | ✅ 608 ms |
| R2-11 | 字体与网页隔离 | 无 WebView 注入；WebView 接入后回归 | 🚧 待 WebView |
| R2-12 | 构建/静态检查 | assembleDebug、lint、单测 | ✅ |

## 1c. 第 3 轮首页设置/图标/动效验收（2026-12-12）

设备：`emulator-5554`（API 36）+ `90313d3`（Android 17 / 1440×3200 / 560 dpi）。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R3-1 | Quick dial 默认关闭 | `pm clear` 后首屏显示空状态卡 | ✅ `artifacts/r3-final-off.png` |
| R3-2 | 开启并持久化 | 点 Turn on；force-stop/relaunch 后仍开启 | ✅ `r3-final-on-persisted.png` |
| R3-3 | 关闭并持久化 | 点 Turn off；force-stop/relaunch 后仍关闭 | ✅ `r3-final-off-persisted.png` |
| R3-4 | 品牌标无 P | 顶栏标、off 卡 orb 均无字母 | ✅ |
| R3-5 | Launcher 图标 | 绿底白 P 旧图标被替换为无字母渐变 9 瓣标 | ✅ `artifacts/r3-launcher-icon.png`（Pixel Launcher） |
| R3-6 | 动效 | 搜索按压、齿轮 360°、Quick dial AnimatedContent、orb 逐个 spring、背景漂移 | ✅ `artifacts/r3-animations.mp4` |
| R3-7 | DataStore 写线程 | 切换后无主线程 IO/ANR | ✅ 相关代码走 `updateData` |
| R3-8 | 构建/静态检查 | assembleDebug、lint、单测 | ✅ 5/5 |
| R3-9 | 真机 | 默认 off，冷启动 < 1 s | ✅ 759 ms |

## 1d. 第 4 轮真实浏览核心验收（2026-12-12）

设备：`90313d3`（23117RK66C / Android 17 / 1440×3200）+ `emulator-5554`（API 36）。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R4-1 | 深链加载真实页面 | VIEW https://example.com 打开并渲染 | ✅ `artifacts/r4-example.png` |
| R4-2 | NTP 搜索导航 | 输入 example.org，IME Go | ✅ `artifacts/r4-search-nav.png` |
| R4-3 | 地址栏替换/Go | 全选替换，地址栏 Go，键盘收起 | ✅ `artifacts/r4-go-button.png` |
| R4-4 | 多标签新建 | TabsSheet New tab + NTP | ✅ 2 tabs `r4-tabs-two.png` |
| R4-5 | 标签切换 | 选 example.com tab 不崩溃 | ✅ `r4-tab-switched2.png` |
| R4-6 | 关闭标签 | 关闭后剩 1 tab | ✅ `r4-tab-closed.png` |
| R4-7 | 会话恢复 | force-stop/relaunch 恢复页面 | ✅ `r4-restore.png` |
| R4-8 | 错误页 | 连接失败显示 Compose 错误页 + Try again | ✅ `r4-error-page.png` |
| R4-9 | 旋转 | 横屏 WebView/URL/tab 保持 | ✅ `r4-rotate.png` |
| R4-10 | 构建/静态检查 | assembleDebug、lint、单测 | ✅ 17/17（browser 10、data 4、adblock 3） |
| R4-11 | 10 tab / renderer / 30 min 后台 | 压力与恢复 | ❌ 未测（下轮） |
| R4-12 | 下载/书签/拦截/暗色/设置 | P0 余项 | ❌ 未做 |

已知限制：

- 本网络对 `.invalid` 域名做 wildcard 解析，WebView 报 `ERR_CONNECTION_CLOSED`，因此 DNS 分型在真机
  只能显示通用连接错误；代码在真实 NXDOMAIN 时会后台复核升级为 DNS 页。
- 地址栏使用 `TextFieldValue` 在选择后下一帧全选；若用硬件 Enter 而非 IME Go，部分 IME 不触发 `onGo`，
  地址栏右侧 Go 按钮始终可用。
- WebChromeClient 的文件选择、JS 弹窗、全屏、权限请求尚未接入，接 P0-I2。

## 1e. 第 5 轮书签/历史验收（2026-12-12）

设备：`90313d3`（Android 17 / 1440×3200）。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R5-1 | 地址栏星标 | 点击弹出 Add bookmark 并可编辑标题 | ✅ `artifacts/r5-bookmark-dialog.png` |
| R5-2 | 保存 + 持久化 | 保存后星标填充；force-stop/relaunch 仍填充 | ✅ `r5-star-filled.png` |
| R5-3 | 书签列表/搜索/删除 | 列表展示标题/URL，可删除 | ✅ `r5-bookmarks.png` |
| R5-4 | Netscape 导出 | CreateDocument 保存，文件含 DOCTYPE/ADD_DATE | ✅ `/sdcard/Download/pectin-bookmarks.html` |
| R5-5 | Netscape 导入 | OpenDocument 选择文件，导入 2 条 | ✅ `r5-imported-bookmarks.png` + Snackbar |
| R5-6 | 历史按天分组 | 日期 header + 倒序条目 | ✅ `r5-history2.png` |
| R5-7 | 历史单条删除 | 数量减少 | ✅ `r5-history-deleted.png` |
| R5-8 | 历史区间选择器 | M3 DateRangePicker 打开，可选范围 | ✅ `r5-history-range2.png` |
| R5-9 | 构建/单测 | assembleDebug/lint/单测 | ✅ 21/21 |
| R5-10 | 导航超时 | 25 s 无完成显示 Timeout 错误页 | 🚧 代码已加，未见真实超时样本 |

已知限制：书签文件夹未做（P1-9）；NTP 最近书签预览因用户要求移除链接卡而未做；历史搜索输入未做回归；
导入/导出文件选择器依赖系统 DocumentsUI（真机已验证）。

## 1f. 第 6 轮界面修正验收（2026-12-12）

设备：`90313d3`（Android 17 / 1440×3200，暗色主题）。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R6-1 | 暗色加载底色 | WebView 加载期使用 surface 深色，不出现整屏白 | ✅ `r6-loading-newtab-dark.png` |
| R6-2 | 进度条 | 可见 track 从左直边端点铺到右直边端点，绿色段随进度增长 | ✅ `r6-progress-full.png` |
| R6-3 | 悬浮底栏 | 页面延伸至屏幕底部，工具栏浮在页面上 | ✅ `r6-floating-toolbar-final.png` |
| R6-4 | 旧布局开关 | Settings 关闭 Floating toolbar 后恢复保留空间 | ✅ `r6-toolbar-reserved.png` |
| R6-5 | Quick dial 关闭 | 首页无关闭卡、无占位 | ✅ `r6-ntp-quickdial-off.png` |
| R6-6 | Quick dial 开启 | 仅 Settings 可开启，开启后首页出现 8 个 orb | ✅ `r6-ntp-quickdial-on.png` |
| R6-7 | 设置持久化 | force-stop/relaunch 后开关保持 | ✅ `r6-persist-ntp.png` / `r6-persist-browser.png` |
| R6-8 | 构建/单测 | assembleDebug/lint/22 项单测 | ✅ |

## 1g. 第 7 轮内建下载验收（2026-12-12）

本地测试服务：`scripts/download-test-server.py`，设备经 `adb reverse tcp:8000 tcp:8000`
访问 `http://127.0.0.1:8000/download.html`。

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R7-1 | DownloadListener | 点击 attachment 链接触发 FGS | ✅ `r7-download-page2.png` |
| R7-2 | Content-Disposition | 文件名取 header | ✅ sample/slow/测试.txt |
| R7-3 | 并发/通知 | 通知 id 2101 持续更新 | ✅ `dumpsys notification` |
| R7-4 | 暂停 | 状态 Paused，私有 .part 保留 | ✅ `r7-downloads-paused2.png` |
| R7-5 | 续传 | Range 206，临时文件追加 | ✅ 服务端 206；8.0 MB 完成 |
| R7-6 | MediaStore | Download/Pectin 文件可见 | ✅ `adb shell ls` |
| R7-7 | data URL | base64 内容落盘 | ✅ download.txt 20 B |
| R7-8 | Open | 系统查看器 | ✅ ResolverActivity |
| R7-9 | 构建/单测 | app 5 项 + 既有单测 | ✅ assemble/lint |
| R7-10 | blob/长按/并发/重试/取消 | 剩余 D 项 | ❌ 未做/未压测 |

## 1h. 第 8 轮小修复验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R8-1 | `prefers-color-scheme` | 暗色 UI 下网页收到 dark=true | ✅ `r8-color-scheme.png`（暗底浅字） |
| R8-2 | 冷启动图标（两处） | launcher splash 与 Pectin 自有加载页都显示新 9 瓣 | ✅ `r8-splash-new.png` / `r8-inapp-splash.png` |
| R8-3 | 构建/单测 | assemble/lint/27 项 | ✅ |

## 1i. 第 9 轮 UA 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R9-1 | UA Android 版本 | `Android ${真实版本}; ${真实型号}`，无 `Android 10; K` | ✅ `r9-ua.png`（Android 17 / 23117RK66C） |
| R9-2 | UA 结构 | 保留 `wv`、Chrome、Mobile Safari、Pectin token | ✅ |
| R9-3 | 构建/单测 | assemble/lint/27 项 | ✅ |

## 1j. 第 10 轮 UI/设置验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R10-1 | 动态取色 | 暗色下跟随壁纸橙棕色 | ✅ `r11-dynamic-ntp.png` |
| R10-2 | 品牌图标 | NTP/splash 9 瓣 drawable 与 launcher 一致 | ✅ 同上 |
| R10-3 | 进度条 | 位于胶囊下外缘、直边铺满 | ✅ `r10-progress-outer.png` |
| R10-4 | 恢复全部标签 | 3 tabs → 3 tabs | ✅ `r10-restore-all.png` |
| R10-5 | 仅最后页 | tabs off + last page on → 1 tab | ✅ `r10-restore-last2.png` |
| R10-6 | 都不恢复 | 冷启动空 NTP | ✅ `r10-restore-none.png` |
| R10-7 | Close all | 一键清空回 NTP | ✅ `r10-tabs-sheet.png` |
| R10-8 | 背景形变 | 18s morph + drift | ✅ `r10-dyn_a/b.png` |
| R10-9 | 构建/单测 | assemble/lint/27 | ✅ |
| R10-10 | 偶发搜索空白 | 复现并修复 | ⏸ 用户要求跳过（不稳定） |

## 1k. 第 11 轮静态背板与预测返回验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R11-1 | NTP 背景 | 完全静态，无位移/形变/旋转 | ✅ 两帧 diff bbox=null（`r13-static_a/b.png`） |
| R11-2 | 设置页返回手势 | AOSP 风格：Settings 右移缩小、NTP 露出后关闭 | ✅ `r14-aosp_mid.png` / `r14-aosp_final.png` |
| R11-3 | 书签/历史/下载 | 同一预测 handler 关闭库页面 | ✅ |
| R11-4 | 浏览器页 | 有历史时后退，无历史回 NTP | ✅ 代码路径 |
| R11-5 | NTP 退出 | 系统预测退出动画 | ✅ 无内部 handler |
| R11-6 | 构建/单测 | assemble/lint/27 | ✅ |

## 1l. 第 12 轮 Activity 返回与动态图标验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R12-1 | 动态品牌标 | NTP 九瓣随壁纸橙棕 | ✅ `r15-dynamic-mark.png` |
| R12-2 | 跨 Activity 预测返回 | SettingsActivity 由系统动画回 MainActivity | ✅ `r15-activity-mid.png` |
| R12-3 | 返回完成 | 回 NTP | ✅ `r15-activity-final.png` |
| R12-4 | LibraryActivity | 书签/历史/下载独立启动/返回 | ✅ `r15-library-activity.png` |
| R12-5 | Browser back | 历史后退，否则回 NTP | ✅ 代码路径 |
| R12-6 | 构建/单测 | assemble/lint/27 | ✅ |

## 1m. 第 13 轮 UA/Quick dial/去动画验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R13-1 | 自定义 UA | Settings 文本直接保存；空值默认 | ✅ 代码/构建 |
| R13-2 | Quick dial Add | 标题+URL 添加并持久化 | ✅ |
| R13-3 | Quick dial Remove | 长按确认删除 | ✅ |
| R13-4 | favicon | 自动拉取，失败字母 | ✅ 代码路径 |
| R13-5 | 按钮居中 | 等宽 FilledTonalButton | ✅ |
| R13-6 | 顶栏遮罩 | 上滑无深色 scrim | ✅ |
| R13-7 | NTP 动画 | 全部移除 | ✅ 静态帧差分 |
| R13-8 | 构建/单测 | assemble/lint/27 | ✅ |

## 1n. 第 14 轮十语言/UA/Quick dial 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R14-1 | 语言包 | 9 个非英文语言，每包 ≥83 条 | ✅ 3 项翻译单测 |
| R14-2 | 占位符 | `%s`/`%d` 与英文一致 | ✅ |
| R14-3 | 可见文案 | NTP/设置/库/错误页/下载 | ✅ 代码检查 |
| R14-4 | 自定义 UA | 直接文本；空值默认 | ✅ |
| R14-5 | Quick dial | Add/Remove/favicon | ✅ |
| R14-6 | NTP 动画 | 全部移除；无深色遮罩 | ✅ |
| R14-7 | 按钮居中 | FilledTonalButton | ✅ |
| R14-8 | 构建/单测 | assemble/lint/30 | ✅ |

## 1o. 第 15 轮 Release 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R15-1 | applicationId | org.pectin.wvbrowser | ✅ aapt |
| R15-2 | 版本 | 0.12.0 / 20 | ✅ |
| R15-3 | Keystore | PKCS12 / RSA4096 / 20000 天 | ✅ keytool |
| R15-4 | 签名 | apksigner 通过 | ✅ v2 |
| R15-5 | 安装/启动 | 真机冷启动 | ✅ 271 ms |
| R15-6 | 构建/单测 | release + 30 | ✅ |

## 1p. 第 16 轮内嵌过滤验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R16-1 | 真实过滤资产 | 5 个默认列表可解析 | ✅ FilterEngineTest |
| R16-2 | host 拦截 | `||host^`/子域/异常 | ✅ |
| R16-3 | cosmetic | 通用/域名 CSS | ✅ |
| R16-4 | WebView 接入 | 子资源 204，主文档放行 | ✅ 代码路径 |
| R16-5 | 设置 | 默认开，可关 | ✅ schema 5 |
| R16-6 | 构建/单测 | adblock 5 + app 30 | ✅ |

## 1q. 第 17 轮设置/UA/More 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R17-1 | 设置导航 | Home + 四子页 Activity | ✅ 代码/构建 |
| R17-2 | UA 默认值 | 空 custom 显示真实默认 UA | ✅ 代码路径 |
| R17-3 | More | 底栏 More 菜单 | ✅ |
| R17-4 | Force dark | Appearance 开关 | ✅ |
| R17-5 | 构建/单测 | assemble/lint/tests | ✅ |
| R17-6 | 真机 AOSP 设置 | 首页 → Browsing 子 Activity → 返回 | ✅ `r16-settings-home.png` / `r16-settings-browsing.png` |
| R17-7 | UA 默认值 | Advanced 显示真实默认 UA | ✅ `r16-settings-advanced.png` |
| R17-8 | 底栏 More | 点击弹出菜单 | ✅ `r16-more-menu.png` |

## 1r. 第 18 轮设置视觉/下载/UA 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R18-1 | 设置视觉 | 首页/子页统一分组卡 | ✅ `r17-settings-home.png` / `r17-settings-browsing.png` |
| R18-2 | 二级文案 | 无文档式长说明 | ✅ |
| R18-3 | 下载路径 | `Download/` 根目录 | ✅ 真机实测 `/storage/emulated/0/Download/pectin-test.txt` |
| R18-4 | UA 持久 | 重启/首屏保持 custom UA；下载同 UA | ✅ 代码 |
| R18-5 | 构建/单测 | assemble/lint/tests | ✅ |

## 1s. 第 19 轮设置细节/More 验收（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R19-1 | 图标底色 | 饱和色 + on 色前景 | ✅ `r18-settings-home.png` |
| R19-2 | Switch 细节 | check/close + 竖分隔 | ✅ `r18-settings-browsing.png` |
| R19-3 | 二级标题 | 短标签恢复 | ✅ |
| R19-4 | More 网格 | Expressive 卡片 | ✅ `r18-more-menu.png` |
| R19-5 | 构建/单测 | assemble/lint/tests | ✅ |
| R19-6 | Release | 0.16.0 签名/启动 | ✅ |

## 1t. 第 20 轮 ButtonGroup/错误码/favicon（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R20-1 | 底栏回退 | icon-only More | ✅ |
| R20-2 | ButtonGroup | 快捷键形状/宽度联动 | ✅ |
| R20-3 | 设置图标 | container 背景回退 | ✅ |
| R20-4 | 错误码 | Web/浏览器错误码 | ✅ |
| R20-5 | favicon 缓存 | 不重复 fetch | ✅ 代码 |

## 1u. 第 21 轮 AOSP ListItem/More bump（2026-12-12）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R21-1 | AOSP ListItem | 首页/子页使用 ListItem | ✅ `r20-settings-home.png` |
| R21-2 | 搜索设置 | 可过滤 | ✅ |
| R21-3 | More bump | 按压宽度/圆角联动 | ✅ 代码 |
| R21-4 | 颜色交换 | New tab/Bookmarks | ✅ `r20-more-buttongroup.png` |
| R21-5 | 构建/单测 | assemble/lint/tests | ✅ |
| R21-6 | 快捷三钮文字居中 | Box fillMaxSize + Center | ✅ `r21-shortcut-centering.png` |
| R21-7 | Ripple 不超出圆角 | Surface 点击层裁剪 | ✅ 代码/按压保持 |

## 1v. 第 22 轮 Ripple 验收（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R22-1 | 快捷三钮 ripple | 可见、圆角裁剪 | ✅ `r22-ripple-visible.png` |
| R22-2 | More 卡片 ripple | 可见、圆角裁剪 | ✅ 代码 |
| R22-3 | bump/形状 | 24→16dp 联动 | ✅ |
| R22-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 1w. 第 23 轮 WebChrome 验收（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R23-1 | 文件选择 | 打开系统文件选择器并回传 URI | ✅ 代码路径 |
| R23-2 | 多选 | ClipData 全部回传 | ✅ |
| R23-3 | 全屏 | custom view 覆盖、返回退出 | ✅ |
| R23-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 1x. 第 24 轮 JS 对话框验收（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R24-1 | alert | Compose 对话框显示 | ✅ `r23-js-dialog.png` |
| R24-2 | confirm | 确认/取消回传 | ✅ 代码 |
| R24-3 | prompt | 输入文本回传 | ✅ 代码 |
| R24-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 1y. 第 25 轮 P1 查找/桌面版（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R25-1 | 查找入口 | 地址栏 Find | ✅ |
| R25-2 | 匹配计数 | active/total | ✅ `r24-find-in-page.png` |
| R25-3 | 上一个/下一个 | findNext | ✅ |
| R25-4 | 桌面版 | UA/viewport/reload | ✅ 代码 |

## 1z. 第 26 轮 P1 分享/打印（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R26-1 | Share | 系统分享 chooser | ✅ 代码 |
| R26-2 | Print | 系统打印/保存 PDF | ✅ 代码 |
| R26-3 | 构建/单测 | assemble/lint/tests | ✅ |

## 2a. 第 27 轮 P1 阅读模式（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R27-1 | 提取正文 | 标题/URL/正文 | ✅ example.com |
| R27-2 | 显示 | 全屏阅读排版 | ✅ `r25-reader-mode.png` |
| R27-3 | 返回 | 关闭阅读模式 | ✅ |
| R27-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2b. 第 28 轮 P1 标签栏（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R28-1 | 标签条显示 | 多标签时出现 | ✅ 代码 |
| R28-2 | 选中/关闭 | 切换/关闭标签 | ✅ |
| R28-3 | 设置 | 可关闭标签条 | ✅ |
| R28-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2c. 第 29 轮 P1 快捷手势（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R29-1 | 左滑 | 下一标签 | ✅ 代码 |
| R29-2 | 右滑 | 上一标签 | ✅ 代码 |
| R29-3 | Settings | 可关闭手势 | ✅ |
| R29-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2d. 第 30 轮 P1 每站点设置（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R30-1 | host 持久化 | Desktop 开关写入 map | ✅ |
| R30-2 | 导航继承 | 同 host 页面用桌面 UA | ✅ 代码 |
| R30-3 | 恢复标签 | restore 前 provider | ✅ |
| R30-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2e. 第 31 轮 P1 同步占位（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R31-1 | SyncService | 接口/Noop | ✅ |
| R31-2 | Settings | Not configured | ✅ |
| R31-3 | 构建/单测 | assemble/lint/tests | ✅ |

## 2f. 第 32 轮 P1 书签文件夹（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R32-1 | DB 迁移 | bookmarks.folder_id + folders | ✅ |
| R32-2 | 新建文件夹 | 显示 FilterChip | ✅ |
| R32-3 | 添加归类 | Folder 下拉 | ✅ |
| R32-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2g. 第 33 轮书签文件夹管理（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R33-1 | 移动书签 | 选择文件夹 | ✅ |
| R33-2 | 删除文件夹 | 书签回 Unfiled | ✅ |
| R33-3 | 构建/单测 | assemble/lint/tests | ✅ |

## 2h. 第 34 轮 P1 标签组（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R34-1 | 分组 | 多选 + 名称 | ✅ |
| R34-2 | 组头 | 颜色/名称/数量 | ✅ |
| R34-3 | Ungroup | 解散组 | ✅ |
| R34-4 | 持久化 | session 保留 | ✅ |

## 2i. 第 35 轮 P1 每站点 adblock（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R35-1 | 站点关闭 | 全局开时该站不拦截 | ✅ 代码 |
| R35-2 | 站点开启 | 全局关时该站拦截 | ✅ 代码 |
| R35-3 | 继承 | null 用全局 | ✅ |
| R35-4 | P1 全项 | 11 项完成 | ✅ |

## 2j. 第 36 轮 camera/mic 权限（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R36-1 | 站点提示 | host + Allow/Deny | ✅ |
| R36-2 | runtime | CAMERA/RECORD_AUDIO | ✅ |
| R36-3 | grant | 全部授予才 grant | ✅ |
| R36-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 1.0.0 真机补充手测（2026-12-13）

| # | 检查 | 结果 | 证据 |
| --- | --- | --- | --- |
| SMOKE-1 | 文件选择器 | ✅ 打开系统 PhotoPicker | `r37-file-chooser.png` |
| SMOKE-2 | camera/mic 站点提示 | ✅ host + 拒绝/允许 | `r37-camera-permission.png` |
| SMOKE-3 | camera/mic runtime | ✅ GrantPermissionsActivity | 同轮 |
| SMOKE-4 | 全屏视频 | ✅ 自定义 View 全屏，返回退出 | `r37-fullscreen.png` |
| SMOKE-5 | 标签组多选 UI | ✅ 选择模式/分组弹窗 | `r37-tab-group-select.png` |
| SMOKE-6 | 标签组创建 | 🚧 adb 输入法未提交名称，未完成端到端确认 | 需人工输入组名验证 |

## 1.0.0 最终验收（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| FINAL-1 | 版本 | 1.0.0 / 42 | ✅ aapt |
| FINAL-2 | 包名 | org.pectin.wvbrowser | ✅ |
| FINAL-3 | Release | assembleRelease | ✅ |
| FINAL-4 | Debug/Lint/测试 | 全通过 | ✅ |
| FINAL-5 | 真机安装/启动 | 成功 | ✅ |
| FINAL-6 | 已知边界 | 文档化 | ✅ |

## 2k. 第 38 轮 GPC/DNT（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R38-1 | 默认开 | GPC/DNT on | ✅ `r38-privacy-settings.png` |
| R38-2 | header | Sec-GPC/DNT=1 | ✅ 服务器日志 |
| R38-3 | JS | true/1 | ✅ `r38-privacy-signals.png` |
| R38-4 | 关闭 | 无 header / false | ✅ |
| R38-5 | 版本 | 1.1.0/43 | ✅ |

## 2l. 第 39 轮 GitHub Oops / 清除数据（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R39-1 | 旧数据 GitHub | 复现 Oops | ✅ |
| R39-2 | 全新安装 | GitHub 正常 | ✅ |
| R39-3 | Clear site data | 清理后恢复 | ✅ |
| R39-4 | 构建/单测 | assemble/lint/tests | ✅ |

## 2m. 第 40 轮广告过滤误杀 / 标签栏（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R40-1 | 标签栏默认 | 关闭（schema 12） | ✅ unit |
| R40-2 | 全局路径 | 不参与匹配 | ✅ unit |
| R40-3 | 通用 cosmetic | 不注入 | ✅ unit |
| R40-4 | scoped path | 仅对应 host | ✅ unit |
| R40-5 | mcjs 页面 | 弹窗正常 | ✅ 1.1.3 修复后确认 |

## 2n. 第 41 轮 WebView viewport 修复（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R41-1 | 独立 WebView | 90vh 正常 | ✅ 822.857px |
| R41-2 | Compose 直接 AndroidView | 复现 90vh=0 | ✅ |
| R41-3 | FrameLayout 包装 | 90vh 正常 | ✅ |
| R41-4 | MCJS 弹窗 | 居中/完整 | ✅ 真机 |
| R41-5 | 过滤命中 | 页面无子资源被拦 | ✅ 日志 |

## 2o. 第 42 轮下载通知（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R42-1 | 通知权限 | API33+ 弹出请求 | ✅ |
| R42-2 | 下载完成 | 通知栏出现 Pectin 通知 | ✅ 真机 |
| R42-3 | 通知内容 | 文件名 test.bin | ✅ |
| R42-4 | README 截图 | 可渲染 | ✅ |

## 2p. 第 43 轮标准下载通知（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R43-1 | channel | downloads_v2 / DEFAULT | ✅ importance=3 |
| R43-2 | 旧 channel | 删除 | ✅ mDeleted=true |
| R43-3 | 通知 | id 2102 importance=3 | ✅ |
| R43-4 | README | 无 Browsing/Download notification 图 | ✅ |

## 2q. 第 44 轮下载通知操作（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R44-1 | 进度通知 | 从开始下载存在，heads-up | ✅ id 2101 |
| R44-2 | 暂停/停止 | 两个动作 | ✅ dumpsys actions=2 |
| R44-3 | 完成通知 | heads-up，三个动作 | ✅ id 2211 |
| R44-4 | 打开/删除/取消 | PendingIntent 正确 | ✅ dumpsys |
| R44-5 | 构建/单测 | 全通过 | ✅ |

## 2r. 第 45 轮 1.2.0 搜索/NTP/UA（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R45-1 | 搜索引擎 | 下拉切换并影响搜索 URL | ✅ 代码/设置 |
| R45-2 | 建议 | provider 切换，off 关闭 | ✅ 代码 |
| R45-3 | NTP web | URL 生效 | ✅ 代码 |
| R45-4 | NTP file | `*/*` 选择并持久化 | ✅ 代码 |
| R45-5 | UA | Pectin/1.2.0 | ✅ |
| R45-6 | 构建 | 1.2.0/code50 | ✅ |

## 2s. 第 46 轮建议修复（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R46-1 | NTP 建议 | 输入 cat 出现下拉 | ✅ 真机 |
| R46-2 | 建议点击 | 直接搜索 | ✅ |
| R46-3 | Off | 不发请求 | ✅ |
| R46-4 | UA | Pectin/1.2.1 | ✅ |

## 2t. 第 47 轮 HTML 文件（2026-12-13）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R47-1 | content MIME | text/html 可打开 | ✅ |
| R47-2 | path | .html/.htm content | ✅ |
| R47-3 | file:// | 私有可读文件 | ⚠️ scoped storage |
| R47-4 | 构建 | 1.2.2/code52 | ✅ |

## 2u. 第 48 轮 1.3.0（2026-12-20）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R48-1 | APK 下载 | 先弹可执行提醒 | ✅ |
| R48-2 | 下载页速度 | 显示 MB/s | ✅ 代码 |
| R48-3 | Safari 布局 | 三胶囊 | ✅ 真机 |
| R48-4 | 滚动收起 | 可选 | ✅ 代码 |
| R48-5 | 底栏触摸 | 仅胶囊范围 | ✅ 代码 |
| R48-6 | 压力 | 12 标签无崩溃 | ✅ |
| R48-7 | Google 登录 | 待账号实测 | 🚧 |

## 2v. 第 49 轮 Google 登录（2026-12-20）

| # | 检查 | 期望 | 结果 |
| --- | --- | --- | --- |
| R49-1 | 任意字符串登录 | 不显示 Something went wrong | ✅ |
| R49-2 | GPC/DNT 默认开 | 仍可提交 | ✅ |
| R49-3 | 构建 1.3.1 | assemble/lint/tests | ✅ |

## 2. P0 浏览验收（随实现启用）

### A. 多标签

1. 连续新建 10 个标签（`example.com` 等不同站点），每页滚动 1 分钟。
2. `adb shell dumpsys meminfo dev.pectin.browser` 记录 PSS；确认 < 1.2 GB 且不持续增长。
3. 切标签 10 次：观察不重新加载（无白屏/进度条闪烁），WebView 实例数不增长。
4. 关闭当前 tab：相邻 tab 激活；关闭最后一个：回到新标签页，应用不退出。
5. 后台 30 分钟（`adb shell am set-inactive` 或锁屏等待）：返回时当前页不白屏；若被回收，
   显示加载态并恢复 URL。
6. 杀进程（`adb shell am kill dev.pectin.browser`）后从最近任务回来：tab URL 列表与活动索引恢复。

### B. 地址栏

1. `example.com`、`https://example.com/a?b=1`、`猫 视频`、`what is pectin` 各输入一次，分类正确。
2. 在 URL 中间编辑，观察光标不跳到末尾。
3. 飞行模式下访问站点：错误页显示离线分型 + 重试；DNS 错误、404、自签证书各自不同。
4. 输入时显示历史/书签补全；关闭搜索建议后无网络请求（`adb logcat` 观察）。

### C. 书签/历史

1. 收藏页 → 编辑标题 → 列表可见；再次收藏同一 URL 不产生重复。
2. 导出 HTML → 清除数据 → 导入，条目数/标题/URL 一一对应。
3. 历史按天分组；删除单条与区间后列表即时更新。
4. 新标签页展示最近书签。

### D. 下载

1. 访问带 `Content-Disposition` 的文件，文件名取 header。
2. 同时入队 5 个文件，活跃数 ≤ 3；暂停/续传后文件大小与 sha256 正确。
3. `blob:` 大文件（> 30 MB）下载不 OOM；`data:` 小文件正确落盘。
4. 下载完成通知可点击打开；APK 29+ 文件出现在 `Download/Pectin`。
5. 断网/存储满/非法文件名分别给出可读失败原因。

### E. 广告拦截

1. 打开 EasyList 测试页（或记录 3 个已知广告位站点），统计拦截数 > 0，页面无空白/错位。
2. 关闭总开关后同一页面广告恢复；白名单站点不受影响。
3. 自定义规则 `||example.com^` 即时预览命中；非法规则报错行列。
4. 冷启动规则加载 < 300 ms（日志时间戳）；匹配 P95 < 40 µs（JVM 基准）。
5. 滚动帧率 ≥ 未开启拦截时的 95%（`dumpsys gfxinfo` 或 Perfetto）。
6. `$removeparam` / `$redirect` / `$csp` 各有单测与真实站点抽查。

### F. 新标签页

1. 添加/删除/重排快捷拨号，杀进程后顺序保留。
2. 拦截计数与实际面板一致。
3. 入场动效在 MotionLevel=Reduced/Off 下退化，不崩。

### G. 强制暗色

1. 白底站点：AUTO 下变暗且图片正常；FORCE 下无白闪、图片二次反色正常。
2. 已声明 `prefers-color-scheme: dark` 的站点在 FORCE 下不重复压暗。
3. 每站点覆盖三档生效；打印预览不被反色。

### H. 设置

1. 每个开关修改后立即生效或提示重启；杀进程后保留。
2. 导出配置 → 清空 → 导入，逐项相等；导入非法 JSON 不崩溃。
3. 关于页许可列表可滚动，规则来源链接可点。

### I. 稳定性

1. `onRenderProcessGone`：`adb shell kill -9 <webview_sandbox_pid>`，出现重试页。
2. 旋转屏幕、切换深色、锁屏/解锁各 10 次无崩溃。
3. `adb shell am kill` 后恢复；`adb logcat` 无 `WebView` 泄漏警告。
4. 深链：`adb shell am start -a android.intent.action.VIEW -d https://example.com`，不产生重复任务。
5. 分享：从其他应用分享 URL，独立任务打开，原任务栈不受影响。

## 3. 性能与资源预算

| 指标 | 预算 | 测量方式 |
| --- | --- | --- |
| 冷启动到首帧 | < 1.5 s（中端机） | `adb shell am start -W` |
| 规则加载 | < 300 ms（后台线程） | 日志时间戳 |
| 单请求匹配 P95 | < 40 µs | JVM JMH/简单基准 |
| 拦截开启滚动帧率 | ≥ 未开启的 95% | `dumpsys gfxinfo` |
| 10 tab PSS | < 1.2 GB | `dumpsys meminfo` |
| APK（debug） | < 20 MB（含规则资产） | `ls -lh` |
| 规则资产 | < 8 MB | `du -sh` |

## 4. 已知坑 / 回归观察点

- **WebView 进入 LazyColumn/Column**：每次组合都可能重建，必须用 `AndroidView(factory)` 且
  `update` 不 `loadUrl`。回归时旋转/切 tab 观察是否重新加载。
- **Activity Context 泄漏**：WebView 必须用 `applicationContext` 创建；自定义 View 不持有 Activity。
- **主线程规则解析**：冷启动若出现 ANR/掉帧，先查规则加载线程。
- **DataStore 主线程写**：任何 `runBlocking` 出现在设置路径都是 bug。
- **`destroy()` 顺序**：先 `stopLoading()`、清 client、从父容器移除，再 `destroy()`；不可复用已 destroy 的实例。
- **深链任务栈**：`singleTask` + 默认 taskAffinity 会把外部链接并入现有任务；分享/文件打开必须独立 taskAffinity。
- **模拟器**：本机曾出现 `-gpu swiftshader_indirect` 下 qemu 段错误；若复现改用 `-gpu off`（首轮即以此完成，启动约 85 s，启动器会报一次 ANR，点 Wait 即可）。
- **首页暗色截图**：切换 `cmd uimode night` 后立即截图会拍到主题过渡的中间帧（快捷拨号发暗）；等 3–5 s 再截。不是渲染 bug。
- **横屏快捷拨号**：紧凑 TopAppBar 下第一屏只露出 Quick dial 标题，需滚动；后续可做双栏自适应（P2）。
- **字体**：`scripts/fetch-fonts.sh` 子集只含 Latin；UI 若出现中文会回退系统 Noto Sans CJK，属预期。
- **AGP 9 内置 Kotlin**：不要 apply `org.jetbrains.kotlin.android`；KGP 版本通过 compose/serialization 插件对齐。

## 5. 手测记录

| 日期 | 版本 | 执行人 | 结果 | 备注 |
| --- | --- | --- | --- | --- |
| 2026-12-12 | 0.1.0 第 1 轮 | agent | 通过（R1-1…R1-10） | 模拟器 `emulator-5554`（API 36, `-gpu off`）；浅/深色、morph、旋转、状态栏、PSS 81 MB 均验证；Android 13+ 真实机未测 |
| 2026-12-12 | 规则资产 | agent | 通过 | `scripts/fetch-filters.sh --update` → 8 列表 / 5.50 MiB；重新 `--verify` 通过 |
| 2026-12-12 | 0.2.0 第 2 轮 | agent | 通过（R2-1…R2-10、R2-12） | 真机 90313d3 Android 17 深色 + 模拟器浅/深色；R2-11 待 WebView |
| 2026-12-12 | 0.3.0 第 3 轮 | agent | 通过（R3-1…R3-9） | 真机默认 off；DataStore 持久化双向验证；launcher 图标已更新 |
| 2026-12-12 | 0.4.0 第 4 轮 | agent | 通过 R4-1…R4-10；R4-11/R4-12 未做 | 真机 Android 17 实页/标签/会话/错误/旋转；DNS wildcard 限制记录 |
| 2026-12-12 | 0.5.0 第 5 轮 | agent | 通过 R5-1…R5-9；R5-10 待实测 | 书签/历史 SQLite、Netscape 导出导入、日期区间选择器真机通过 |
| 2026-12-12 | 0.6.1 第 6 轮 | agent | R6-1…R6-7 通过 | 暗色加载/悬浮底栏/满直边进度/设置 Quick dial + 跨进程持久化真机通过 |
| 2026-12-12 | 0.7.0 第 7 轮 | agent | R7-1…R7-9 通过；R7-10 未做 | 内建下载服务、MediaStore、暂停/续传、通知、data URL |
| 2026-12-12 | 0.7.3 第 8 轮 | agent | R8-1…R8-3 通过 | 网页收到 dark=true；两处冷启动均为新图标 |
| 2026-12-12 | 0.7.4 第 9 轮 | agent | R9-1…R9-3 通过 | UA 恢复真实 Android 17 / 23117RK66C |
| 2026-12-12 | 0.8.0 第 10 轮 | agent | R10-1…R10-9 通过；R10-10 跳过 | 动态色/统一图标/恢复策略/清空/背景形变 |
| 2026-12-12 | 0.8.3 第 11 轮 | agent | R11-1…R11-6 通过 | 背景静态；AOSP 风格 overlay/base 预测返回 |
| 2026-12-12 | 0.9.0 第 12 轮 | agent | R12-1…R12-6 通过 | AOSP Activity 预测返回；动态品牌标 |
| 2026-12-12 | 0.10.0 第 13 轮 | agent | R13-1…R13-8 通过（部分代码路径） | 自定义 UA、Quick dial favicon、NTP 去动画 |
| 2026-12-12 | 0.11.0 第 14 轮 | agent | R14-1…R14-8 通过 | 十语言 UI、自定义 UA、Quick dial、静态 NTP |
| 2026-12-12 | 0.12.0 第 15 轮 | agent | R15-1…R15-6 通过 | Release 包名/签名 |
