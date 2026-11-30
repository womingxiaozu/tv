# 追剧 TV (ZhuijuTV)

面向 **Android TV** 的纯原生影视客户端，基于 [`laoma528/awesome-zhuiju-free`](https://github.com/laoma528/awesome-zhuiju-free) 数据源与 **规则解析 + Media3 原生硬解（方案 B）** 构建，并针对 **TCL 85Q10L（MT9655 / 4GB RAM / 灵控系统 3.0 4K UI）** 进行了专项调优。

---

## 核心特性

1. **每日自动同步 & 手动即时刷新**
   * 自动拉取 `awesome-zhuiju-free` 的 `resources/resources.json` 与 `reports/availability.json`。
   * 通过 `WorkManager`（`DailySyncWorker`）每 24 小时后台自动同步；支持一键「手动刷新」与 6 小时本地缓存防抖。
   * 内置 **GitHub Raw / jsDelivr CDN / 反代镜像** 多源自动切换，并记忆上次成功镜像。

2. **跨站聚合纯原生直连（已适配：洛雪TV `tv.lxyy.club` + 西瓜影视 `kanmovie.com.cn`）**
   * 自动拉取今日热榜（`/api/ranking.php`），支持关键词搜索及热榜标签一键搜片。
   * 通过 `AggregatedVodClient` 流式并发聚合 **洛雪TV**（`mj`/`360zy`/`jl`/`ik`/`dytt`）与 **西瓜影视**（`/api/suggest` & `/api/detail-snapshot`），先到先显，支持按来源筛选与多线路切换，直接提取 `.m3u8` 播放。

3. **Media3 (ExoPlayer) 原生全屏播放**
   * 选集后直接调用 `Media3 ExoPlayer` 全屏硬解播放，支持错误恢复与「重试播放 / 返回选集」。
   * 针对 MT9655 + 4GB 内存配置 `DefaultLoadControl`（15s~60s 缓冲）与解码器自动回退。

---

## 遥控器按键说明

| 所在页面 | 按键 | 功能 |
| --- | --- | --- |
| **首页** | 方向键 / 确认键 | 移动焦点 / 打开已适配站点（洛雪TV） |
| **首页** | 长按确认键 | 收藏 / 取消收藏站点 |
| **原生搜片 / 选集** | 方向键 / 确认键 | 切换热榜标签、搜索片名、选择片源与集数播放 |
| **原生搜片 / 选集** | 返回键 | 从选集返回搜索结果，或返回首页 |
| **全屏播放** | 左 / 右方向键 | 快退 / 快进 10 秒 |
| **全屏播放** | 上方向键 | 循环切换倍速（`1.0x` / `1.25x` / `1.5x` / `2.0x`） |
| **全屏播放** | 确认键 / 播放键 | 暂停 / 继续播放 |
| **全屏播放** | 菜单键 / 返回键 | 退出播放器，回到选集 |

---

## 构建与安装

1. 推送至 GitHub `main` 分支后，**GitHub Actions** 会自动运行单元测试并发布安装包至 **`latest` Release**。
2. 直接下载：https://github.com/womingxiaozu/tv/releases/download/latest/zhuiju-tv-debug.apk
3. 本地使用 Android Studio（JDK 17 + API 34）打开根目录或运行：

```bash
gradle testDebugUnitTest assembleDebug --no-daemon
```
