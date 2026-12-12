# 第三方资产与许可

Pectin 自身代码采用 Apache-2.0（见根目录 `LICENSE`）。随包分发的第三方资产如下。

## Google Sans Flex 字体

- **用途**：Pectin Compose UI 的大字（display/headline）与小字（title/body/label）。
- **来源**：[google/fonts — ofl/googlesansflex](https://github.com/google/fonts/tree/main/ofl/googlesansflex)
- **许可**：SIL Open Font License 1.1（OFL-1.1），允许嵌入、修改、再分发；不得单独售卖字体本身。
- **许可证全文**：`core/designsystem/src/main/assets/fonts/OFL-GoogleSansFlex.txt`
- **上游变量字体 sha256**：`a9ac770798857d5e8ac593ced42b22e40a7c08cec98319f92b0eccc2783a77ba`
- **处理**：经 `scripts/fetch-fonts.sh` 生成 `opsz=48`（显示）与 `opsz=14`（正文）两组静态实例，
  并子集化为 Latin + 常用标点，以控制 APK 体积。
- **说明**：Google Sans Text 没有单独以 OFL 形式发布；本实现使用 Google Sans Flex 的 `opsz`
  轴在文字光学尺寸上的实例，视觉上即 Google Sans Text 的设计。网页内容（WebView）不应用
  该字体，站点字体保持默认。

## 过滤规则列表

- 来源与逐文件大小见 `core/adblock/src/main/assets/filters/PROVENANCE.md`。
- 许可与上游头信息见 `core/adblock/src/main/assets/filters/licenses/`。
- 规则文本仅作为数据资产使用；Pectin 不链接上游 GPL 源码。

## 图标

应用图标与界面图标为项目自绘或 Material Symbols（Apache-2.0）路径，未引入第三方图标库运行时。
Launcher 图标是无字母的 9 瓣径向渐变标（`ic_launcher_foreground.xml`），由项目生成/绘制。
