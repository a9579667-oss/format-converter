# 格式转换器（File Converter）

单文件、零依赖、纯前端的离线多格式文档互转工具，同时提供 Android WebView 封装。

- **离线**：全部解析与生成在浏览器本地完成，文件不上传、不联网
- **零依赖**：ZIP 读写（Deflate 解压 / STORED 打包）、PalmDOC 解压、PDF 文本提取与生成均为自研实现
- **可定制**：去图片、保留章节标题、段间空行、UTF-8 BOM、保存位置均可选择
- **MIT 开源**：可自由使用、修改、分发、商用

## 快速开始

- **在线打开网页版**：https://a9579667-oss.github.io/format-converter/
- **下载 Android 安装包**：[format-converter-v2.1.0.apk](https://github.com/a9579667-oss/format-converter/releases/download/v2.1.0/format-converter-v2.1.0.apk)（或在 [Releases](https://github.com/a9579667-oss/format-converter/releases) 页面下载）

## 功能速览

| 输入格式 | 支持程度 | 输出格式 | 支持程度 |
|---|---|---|---|
| EPUB | 完整（按 spine 顺序，识别 NCX / nav 目录） | TXT | 完整 |
| TXT / Markdown | 完整（自动识别章节，支持 GBK / UTF-8） | Markdown | 完整 |
| HTML / XHTML | 完整（按标题分章） | HTML | 完整 |
| FB2 | 完整（按 section 分章） | EPUB | 完整（含目录、样式） |
| DOCX | 完整（解析 w:p / Heading 样式） | DOCX | 完整（标题、正文排版） |
| MOBI / AZW / AZW3 | 尽力（仅无 DRM、compressed=1/2 PalmDOC） | PDF | 实验（引用内置宋体 STSong-Light） |
| PDF | 尽力（仅文字型，FlateDecode 内容流） | | |

## 使用方式

### 网页版

直接用浏览器打开 [在线版](https://a9579667-oss.github.io/format-converter/) 或本地的 `index.html`。点击或拖拽文件 → 选择输出格式与选项 → 保存。

选项说明：

- **去除图片**：默认开启，剔除外链图片、插图、纯图容器；关闭后以 `［图片］` 占位
- **保留章节标题**：控制章节标题是否写入输出
- **段间空一行**：纯文本输出时段落之间空一行
- **加 UTF-8 BOM**：防止部分 Windows 阅读器 / 手机备忘录乱码
- **保存时每次询问位置**：Android App 内生效，勾选后弹系统「保存到…」对话框，可任选目录；默认直接存到「下载」目录

### Android App

`android/` 目录提供 WebView 封装源码，包含两个 JS 桥接能力：

- `saveFile`：将文件直接写入手机「下载」目录（Android 10+ 使用 MediaStore，无需存储权限）
- `saveFileAs`：通过 `ACTION_CREATE_DOCUMENT` 调用系统文件选择器，任选保存位置
- `onShowFileChooser`：支持网页 `<input type="file">`，可在手机上选取任意格式文件

详细打包步骤见 [`android/README.md`](android/README.md)。

## 项目结构

```
.
├── index.html          # 单文件网页版（全部逻辑、样式、解析器、渲染器）
├── LICENSE             # MIT 许可证
├── README.md
└── android/            # Android WebView 封装
    ├── AndroidManifest.xml
    ├── java/com/niuma/converter/MainActivity.java
    └── res/drawable-nodpi/ic_launcher.png
```

## 调试接口

`index.html` 暴露少量全局函数，方便二次开发或自动化测试：

- `window.__parseInput(arrayBuffer, fileName, opts)` → `{ title, chapters:[{title,text}] }`
  - `opts.removeImages`：默认 `true`，设为 `false` 时保留图片占位
- `window.__renderOutput(doc, fmt, opts)` → `{ blob, ext, mime, text? }`，`fmt` 为 `txt|md|html|epub|docx|pdf`
- `window.__epub2txt` / `window.__convert`：兼容旧版 EPUB→TXT 接口

## 已知限制

- 不支持加密 / DRM 保护的 EPUB、MOBI、AZW3
- 扫描版 PDF、自定义字体编码或复杂排版的 PDF 可能无法提取文字
- MOBI 的 HUFF/CDIC 压缩暂不支持，建议先用 Calibre 转成 EPUB
- PDF 输出引用非嵌入 CID 字体 `STSong-Light`，个别阅读器需自带中文字体支持
- DOCX 输入仅提取文字，不含内嵌图片

## 许可与免责

本项目以 [MIT 许可证](LICENSE) 发布。请仅用于转换你有权访问的个人文档，不要用于绕过版权保护措施。

Copyright (c) 2026 niuma-tools
