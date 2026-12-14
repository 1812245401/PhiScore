# PhiScore

在已取得 root 权限的 Android 设备上查看、编辑和备份 Phigros 本地成绩。支持曲目搜索、难度筛选和单曲 RKS 预览。

**[下载最新版 APK](https://github.com/1812245401/PhiScore/releases/latest)** · [版本记录](https://github.com/1812245401/PhiScore/releases) · [反馈问题](https://github.com/1812245401/PhiScore/issues)

Android 8.0 及以上 · 需要 root · 作者 QQ **1812245401** · [GitHub 仓库](https://github.com/1812245401/PhiScore)

![曲库，展示难度筛选、分数、准确率和单曲 RKS](docs/screenshots/library.png)

| 编辑与预览 | 使用说明与作者信息 |
| --- | --- |
| ![核对原成绩与新输入，实时查看单曲 RKS](docs/screenshots/editor.png) | ![作者联系方式、项目入口与操作步骤](docs/screenshots/about.png) |

截图来自小米平板 7 上的预览版，使用模拟数据。正式版右上角显示实际授权或游戏状态。

## 主要功能

| 功能 | 说明 |
| --- | --- |
| 查找成绩 | 按歌名、作者或难度搜索，支持 EZ、HD、IN、AT 和 Legacy。曲库计数随筛选更新。 |
| 编辑已有成绩 | 可修改总分、准确率和全连状态。勾选 AP 自动填入满分，取消可恢复先前输入。 |
| 预览单曲 RKS | 根据内置定数和准确率实时计算。Legacy 不计入，未匹配的谱面显示暂无。结果只用于展示。 |
| 核对修改 | 确认前展示新旧值。保存时重新检查目标记录，如已变化则提示刷新。写入后重新读取并核对。 |
| 备份与恢复 | 修改或恢复前自动备份，保留最近 30 份自动备份。可手动创建备份，应用不会自动清理手动备份。 |

## 第一次使用

1. 在 [Releases](https://github.com/1812245401/PhiScore/releases/latest) 的 **Assets** 中下载以 `.apk` 结尾的文件并安装。
2. 确认游戏已在设备上生成本地成绩，完全退出 Phigros。在 root 管理器中为 PhiScore 授权。
3. 打开 PhiScore，点击右上角刷新。首次修改前，建议在「备份恢复」中手动备份一次。
4. 点选成绩，输入分数和准确率。例如准确率 99.96% 填 `99.96`。点击「下一步核对」，检查新旧值再确认。
5. 需要恢复时，先退出游戏，再在「备份恢复」里按时间选择备份。

**数据与兼容性**　应用只处理本地存档，不修改游戏安装包，不同步云存档，不计算玩家总 RKS。点击项目链接会交给外部应用打开。游戏更新可能改变存档格式，修改成绩可能违反游戏规则或影响账号。卸载应用或清除应用数据会移除内部备份，请另行保存重要文件。

## 从源码构建

使用 Android Studio 打开仓库根目录，配置 JDK 11、Android SDK Platform 33 和 Build Tools 30.0.3。项目包含 Gradle Wrapper 7.0.2，首次构建需要联网下载依赖。

**Windows PowerShell**

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

**macOS / Linux**

```sh
./gradlew testDebugUnitTest assembleDebug
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。当前 release 构建沿用项目的本机调试签名。自行构建的 APK 签名可能与发布版不同，无法直接覆盖安装时请先保留备份。

| 目录 | 内容 |
| --- | --- |
| `app/src/main/java/com/phigros/scoreeditor/` | 原生界面、成绩解析、设备访问和谱面匹配 |
| `app/src/main/res/` | 自适应图标、主题和字符串 |
| `app/src/main/assets/` | 离线谱面定数表 |
| `app/src/test/java/` | 使用模拟存档的 JVM 回归测试 |
| `gradle/wrapper/` | Gradle 版本配置和启动文件 |
| `docs/` | [开发说明](docs/development.md)和界面截图 |

## 致谢

谱面定数及计算方式参考 [JimmyXiao2026/PhigrosOffline](https://github.com/JimmyXiao2026/PhigrosOffline)，相关数据归原权利人所有。PhiScore 是独立开发的非官方工具。
