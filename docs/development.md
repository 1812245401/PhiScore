# PhiScore 项目交接说明

## 版本与范围

- 应用名：`PhiScore`
- 包名：`com.phigros.scoreeditor`
- 当前版本：`1.6.1`，`versionCode 13`
- 最低 Android：API 26
- 测试设备：Xiaomi Pad 7，Android 16 / API 36，KernelSU 3.3.1
- 最终安装包：[GitHub Releases](https://github.com/1812245401/PhiScore/releases/latest)

功能边界是读取和修改 Phigros 本地成绩中的三个字段：

- `s`：总分
- `a`：准确率
- `c`：全连状态，`1` 为 FC，`0` 为普通

不反推 Perfect、Good、Bad、Miss 数量，不自动算分，不联网，不修改游戏安装包，不处理云存档。

成绩列表和编辑窗口额外显示谱面定数与单曲 RKS。单曲 RKS 只由本地准确率和内置定数实时计算，不写入存档；本应用不计算或显示玩家总 RKS。

## Root 访问设计

直接从一个 Android 应用执行普通 `su -c` 时，命令可能继承应用自己的隔离挂载命名空间，从而看不到其他应用的数据目录。这是“已经授权 root，但仍提示文件不存在”的根因。

`RootManager` 使用统一入口解决这个问题：

1. 先探测 `su -M -c id`。成功并返回 root 身份时，后续所有 root 命令都使用全局挂载命名空间。
2. 如果 `-M` 不可用，再探测普通 `su -c id`，兼容不支持该参数的 root 实现。
3. 探测结果会缓存，避免每次读写都重复请求授权。
4. 用户点刷新时会重新探测，因此在 root 管理器中修改授权后无需重启应用。
5. 文件命令失败时不会自动改用另一种命名空间重试，防止备份或写入被执行两次。

不要在业务代码中直接调用 `ProcessBuilder("su", ...)`；所有 root 操作都应经过 `RootManager.runRoot()`。

## 存档与写入流程

游戏文件：

```text
/data/user/0/com.PigeonGames.Phigros/shared_prefs/com.PigeonGames.Phigros.v2.playerprefs.xml
```

读取流程：全局 root 将游戏文件复制到应用缓存，调整所有者和权限，再由应用解密解析。

写入流程：

1. 确认 Phigros 未运行。
2. 生成本地修改文档。
3. 自动备份当前游戏文件。
4. 将新文件复制到同目录临时文件并设置权限、SELinux 上下文。
5. 原子替换原文件。
6. 重新读取并核对 `s`、`a`、`c`。

应用备份目录：

```text
/data/user/0/com.phigros.scoreeditor/files/score_backups/
```

自动备份最多保留 30 个，手动备份不自动删除。

## UI 和功能约定

- 难度只显示官方英文代码：`EZ`、`HD`、`IN`、`AT`、`Legacy`。
- 顶部 root 状态使用醒目的 `ROOT` 标识，正文可自然写“root 权限”。
- 成绩页使用原生 `ListView` 作为唯一纵向滚动层，搜索框和难度筛选固定在列表上方。
- 每条成绩显示难度、谱面定数、准确率和单曲 RKS；Legacy 明确标记为“不计入单曲 RKS”。
- 修改成绩前必须二次核对。
- 不增加玩家总 RKS、判定数反推、网络或注入功能；单曲 RKS 仅用于展示。

## 谱面定数与单曲 RKS

- 内置 `app/src/main/assets/difficulty.tsv`，共 327 首谱面数据，包含 EZ、HD、IN、AT、Legacy 定数列。
- 定数数据及计算口径参考开源项目 `https://github.com/JimmyXiao2026/PhigrosOffline`。
- 匹配顺序为原曲目 ID、去掉末尾两个字符、去掉最后一个点后的作者部分，兼容存档键的版本变化。
- 单曲 RKS：准确率为 100% 时取定数；准确率低于 70% 时为 0；其余为 `定数 × ((准确率 - 55) / 45)²`。
- 单曲 RKS 向下保留两位小数，Legacy 不参与计算。
- 早期版本用实际解密的 280 条成绩验证，谱面定数匹配结果为 `280 / 280`。

## 构建与验证

Gradle Wrapper 固定为 7.0.2，项目使用 Android Gradle Plugin `7.0.2`。

```powershell
.\gradlew.bat testDebugUnitTest assembleRelease lintRelease
```

验证项：

1. 覆盖安装后顶部显示 `ROOT 可用`。
2. 能读取设备上已有的成绩，列表逐曲显示定数与单曲 RKS。
3. 打开一条成绩后能显示定数与单曲 RKS，取消后不写入真实成绩。
4. 核对 APK 版本、SHA-256 和安装包签名。

## 关键文件

| 文件 | 用途 |
| --- | --- |
| `app/src/main/java/com/phigros/scoreeditor/MainActivity.java` | 界面、搜索筛选、编辑确认和页面交互 |
| `app/src/main/java/com/phigros/scoreeditor/RootManager.java` | root 命名空间探测、备份、读写和恢复 |
| `app/src/main/java/com/phigros/scoreeditor/PhigrosStore.java` | AES 解密、成绩解析、字段修改和重新加密 |
| `app/src/main/java/com/phigros/scoreeditor/ScoreRecord.java` | 单条成绩模型 |
| `app/src/main/java/com/phigros/scoreeditor/ChartCatalog.java` | 谱面定数读取、曲目匹配和单曲 RKS 计算 |
| `app/src/main/assets/difficulty.tsv` | 离线谱面定数数据 |
| `app/src/main/java/com/phigros/scoreeditor/LiquidBackdropView.java` | 液态玻璃背景绘制 |
| `README.md` | 面向使用者的说明 |
| `docs/screenshots/` | 使用模拟数据的界面截图 |
