# 追剧 TV (ZhuijuTV)

面向 **Android TV** 的免费影视资源聚合与浏览客户端，基于开源导航项目 [`laoma528/awesome-zhuiju-free`](https://github.com/laoma528/awesome-zhuiju-free) 的结构化数据源构建，并针对 **TCL 85Q10L（MT9655 / 4GB RAM / 灵控系统 3.0 4K UI）** 等大屏电视设备进行了专项优化。

---

## 核心特性

1. **每日自动同步 & 手动即时刷新**
   * 自动拉取 `awesome-zhuiju-free` 仓库的 `resources/resources.json`（筛选 `online_video` 分类）与 `reports/availability.json`（每日测活状态）。
   * 通过 `WorkManager`（`DailySyncWorker`）每 24 小时在联网状态下自动后台同步；首页支持一键「手动刷新」，并带 6 小时本地缓存防抖。
   * 内置 **GitHub Raw / jsDelivr CDN / 反代镜像** 多源自动切换，并记忆上次成功镜像，提升国内电视网络拉取成功率。

2. **电视端筛选、收藏与历史记录**
   * 支持 5 个快捷筛选标签：**全部可用 / 仅可访问 / 免梯直连 / 我的收藏 / 最近访问**。
   * 卡片展示站点名称、评分（`★`）、简介、可用状态（`● 可访问` / `● 访问受限`）、`需梯子` 标识与测活响应耗时。
   * 在卡片上**长按确认键**即可收藏/取消收藏（`♥`）。

3. **内置 WebView + 遥控器虚拟鼠标 + 视频流嗅探**
   * 针对未适配 TV 遥控器的影视网页，提供**零重组虚拟鼠标光标**（方向键移动、边缘自动滚屏、确认键模拟点击），且按分辨率比例自适应移动步进（兼容 1080P 与 4K UI）。
   * 自动拦截常见广告/统计域名并阻止非 `http(s)://` 弹窗跳转；实时嗅探网页加载的 `.m3u8` / `.mp4` / `.flv` / `.mkv` 视频流（保留最近 5 条并透传 `Referer` 等请求头）。
   * 按遥控器 **菜单键** 可打开「网页控制菜单」，选择视频流一键切换原生播放、切换「光标模式 / 纯滚动模式」、刷新网页或收藏站点。

4. **Media3 (ExoPlayer) 原生全屏播放**
   * 嗅探到视频流后切换原生 `Media3 ExoPlayer` 硬解播放，支持错误恢复与「重试播放 / 返回网页」。
   * 针对 MT9655 + 4GB 内存配置 `DefaultLoadControl`（15s~60s 缓冲）与解码器自动回退，保障高码率流媒体播放流畅度。

---

## 遥控器按键说明

| 所在页面 | 按键 | 功能 |
| --- | --- | --- |
| **首页** | 方向键 / 确认键 | 移动焦点 / 打开选中影视站 |
| **首页** | 长按确认键 | 收藏 / 取消收藏站点 |
| **网页浏览** | 方向键 | 移动虚拟光标（纯滚动模式下直接滚屏） |
| **网页浏览** | 频道 +/-（PageUp/Down） | 快速上下翻页 |
| **网页浏览** | 确认键 | 模拟点击光标所在位置 |
| **网页浏览** | 菜单键 | 打开网页控制菜单（播放视频流 / 切换模式 / 刷新 / 收藏 / 返回） |
| **网页浏览** | 返回键 | 网页后退；无法后退时返回首页 |
| **全屏播放** | 左 / 右方向键 | 快退 / 快进 10 秒 |
| **全屏播放** | 上方向键 | 循环切换倍速（`1.0x` / `1.25x` / `1.5x` / `2.0x`） |
| **全屏播放** | 确认键 / 播放键 | 暂停 / 继续播放 |
| **全屏播放** | 菜单键 / 返回键 | 退出播放器，回到网页 |

---

## 项目结构

```text
TV/
├── .github/workflows/
│   └── build-apk.yml                # GitHub Actions 自动单元测试与 Debug APK 打包
├── preview/
│   └── ui-preview.html              # 本地浏览器交互式 UI 预览页（无需编译）
├── app/
│   ├── build.gradle.kts             # 模块依赖与 ABI 过滤 (arm64-v8a / armeabi-v7a)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml  # Leanback 电视桌面入口与 largeHeap 配置
│       │   └── java/com/zhuiju/tv/
│       │       ├── ZhuijuTvApp.kt               # Application 入口，注册每日 WorkManager 同步
│       │       ├── MainActivity.kt              # 页面路由 (Home -> Browser -> Player)
│       │       ├── data/
│       │       │   ├── ResourceModels.kt        # JSON 数据模型与 OnlineVideoSite
│       │       │   ├── ResourceRepository.kt    # 单例 OkHttp、并行拉取、镜像记忆与本地缓存
│       │       │   ├── DailySyncWorker.kt       # 24 小时后台自动同步 Worker
│       │       │   └── UserPreferencesStore.kt  # 收藏与最近访问持久化
│       │       └── ui/
│       │           ├── MainViewModel.kt         # 状态管理与筛选逻辑
│       │           ├── HomeScreen.kt            # Compose for TV 首页 4 列网格
│       │           ├── WebBrowserScreen.kt      # WebView + 虚拟光标 + 广告拦截 + 媒体嗅探
│       │           └── PlayerScreen.kt          # Media3 ExoPlayer 全屏播放与 OSD
│       └── test/java/com/zhuiju/tv/data/
│           └── ResourceParserTest.kt            # 数据解析与排序单元测试
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## 快速预览 UI（无需安装 Android 环境）

直接用浏览器打开 [preview/ui-preview.html](preview/ui-preview.html)，即可交互式预览首页、网页嗅探（按 `M` 键呼出菜单）和全屏播放器界面。

---

## 构建与安装

### 方式一：使用 GitHub Actions 自动打包（推荐）

1. 将本仓库推送至 GitHub 的 `main` 或 `master` 分支。
2. 进入 GitHub 仓库的 **Actions** 标签页，等待 **Build Android TV APK** 工作流完成（会自动执行 `testDebugUnitTest` 与 `assembleDebug`）。
3. 在运行结果底部的 **Artifacts** 中下载 `zhuiju-tv-debug-apk` 并解压出 `.apk`。
4. 通过 U 盘或电视局域网传文件工具将 APK 安装到电视上即可使用。

### 方式二：本地 Android Studio 构建

* **环境要求**：Android Studio（含 JDK 17 与 Android SDK API 34）。
* 使用 Android Studio 打开项目根目录，等待 Gradle Sync 完成后连接电视（`adb connect <电视IP>:5555`）直接运行安装；或执行：

```bash
gradle testDebugUnitTest assembleDebug --no-daemon
```

---

## 技术栈

* **语言与 UI**：Kotlin 2.0 + Jetpack Compose for TV (`androidx.tv:tv-material`)
* **网络与序列化**：OkHttp 4 + `kotlinx.serialization`
* **后台调度**：AndroidX WorkManager
* **视频播放**：AndroidX Media3 (`ExoPlayer` + `HLS`)

---

## 免责声明

本项目仅作为 `awesome-zhuiju-free` 开源索引数据的 TV 端浏览工具，不托管、不存储、不分发任何影视文件或视频流。所访问第三方网站的内容、广告与可用性均由对应站点自行负责，请遵守当地法律法规合理使用。
