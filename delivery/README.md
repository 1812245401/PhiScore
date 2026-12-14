# PhiScore

当前版本：`1.2.2`

PhiScore 是一个在本机修改 Phigros 本地成绩的 root 工具。它只修改游戏已经保存的总分、准确率和全连状态，不联网，不修改游戏安装包，也不处理云存档。

界面采用浅色液态玻璃样式，包含成绩单、备份恢复和使用说明三个页面。成绩单支持按歌名、作者或难度搜索，也支持按 EZ、HD、IN、AT 和 Legacy 筛选。每条成绩会显示谱面定数和单曲 RKS，不计算或显示玩家总 RKS。

## 安装和授权

1. 安装 `PhiScore-1.2.2.apk`。
2. 打开设备上的 root 管理器。KernelSU、Magisk、APatch 等常见工具均可使用。
3. 找到 `PhiScore`，授予 root 权限。
4. 打开应用。顶部显示“ROOT 可用”表示可以读取游戏数据。

如果顶部显示“需要 ROOT”，请回到 root 管理器授予权限，再点右上角刷新。应用会优先使用全局挂载命名空间，并自动兼容普通 `su` 调用，不需要手动设置。

## 修改一条成绩

1. 到最近任务中把 Phigros 完全划掉。
2. 打开 PhiScore，点右上角刷新。
3. 搜索或筛选要修改的成绩。
4. 点成绩，填写新分数和准确率。
5. 点“下一步核对”，确认旧数据和新数据。
6. 点“确认修改成绩”，然后重新打开 Phigros。

每次写入前，应用都会自动备份旧成绩。

准确率直接填写数字，不带百分号，例如 `99.96`。全连请勾选“标记为全连（FC）”；AP 请勾选“全 Perfect（AP）”，应用会填写 `1000000`、`100` 和全连状态。

Phigros 本地成绩只可靠保存总分、准确率和全连状态，不单独保存 Perfect、Good、Bad、Miss 数量。因此 PhiScore 不提供反推判定次数或自动算分功能。

单曲 RKS 根据这条成绩的准确率和内置谱面定数实时计算，只用于查看，不写入存档。准确率为 100% 时取定数，低于 70% 时为 0，其余按 `定数 × ((准确率 - 55) / 45)²` 计算，并向下保留两位小数。Legacy 不计算单曲 RKS。

## 应用产生的文件

| 文件 | 路径 | 用途 |
| --- | --- | --- |
| 自动备份 | `/data/user/0/com.phigros.scoreeditor/files/score_backups/playerprefs-自动-日期时间.xml` | 写入前保存旧成绩 |
| 手动备份 | `/data/user/0/com.phigros.scoreeditor/files/score_backups/playerprefs-手动-日期时间.xml` | 手动备份的旧成绩 |
| 读取临时文件 | `/data/user/0/com.phigros.scoreeditor/cache/playerprefs.stage.xml` | 临时读取游戏数据 |
| 写入临时文件 | `/data/user/0/com.phigros.scoreeditor/cache/playerprefs.new.xml` | 写入前的临时新成绩 |

应用保留最近 30 个自动备份，手动备份不会自动删除。卸载 PhiScore 会删除这些备份；重要数据请先移出或另存。

应用操作的游戏文件：

```text
/data/user/0/com.PigeonGames.Phigros/shared_prefs/com.PigeonGames.Phigros.v2.playerprefs.xml
```

这些路径位于 Android 私有目录，普通文件管理器通常不可见。恢复成绩请使用应用内的“备份恢复”页面。

## 常见问题

**一直读取不到成绩**

先确认 root 管理器中 PhiScore 的授权没有被拒绝，再确认 Phigros 已经正常安装并登录。必要时重启设备后重试。

**提示游戏正在运行**

到最近任务中完全关闭 Phigros，回到 PhiScore 刷新后再操作。

**恢复后游戏里仍是旧成绩**

恢复和修改都必须在 Phigros 完全关闭时进行。重新打开游戏后才会读取新的本地数据。

## 数据与风险

- 应用只处理当前设备上的本地成绩。
- 应用不联网，不修改 Phigros 安装包。
- 谱面定数数据参考开源项目 `JimmyXiao2026/PhigrosOffline`，版权归原权利人所有。
- 修改成绩可能违反游戏规则或影响账号，风险由使用者自行承担。
- 不要在 Phigros 运行时修改或恢复成绩。
