# 地毯

---

# 地毯-v1.0.5

- 新增假人动作、背包管理、自动喂食与存档恢复。
- 新增规则管理、日志订阅、漏斗计数、刷怪诊断、性能分析及辅助建造等命令，详见[原模组 MCMOD 介绍](https://www.mcmod.cn/class/2361.html)。
- 完善命令补全与聊天交互，添加假人工具耐久保护。
- 现在需要 RustedIronCore 1.6.0+ 作为依赖。

---

# 地毯-v1.0.4

- 为 TPS 加/减快捷键添加可配置的调整上下限，默认下限为 10 TPS、上限为 200 TPS，可通过 ManyLib 菜单修改

---

# 地毯-v1.0.3

- 假人现在能自动重生了，默认间隔5秒，可通过manylib菜单配置，会自动重生在召唤的地点，并且能够输入坐标生成假人

---

# 地毯-v1.0.2

- 现在假人支持加载区块

---

# 地毯-v1.0.1

- 添加了Tick倍率的显示，默认关闭，可以通过manylib菜单开启

---

# 地毯-v1.0.0

- 添加了一些生电指令

* /tick health [ticks]返回游戏在各种任务上花费的平均时间。
* /tick freeze: 停止实体、世界时间、方块更新和红石的处理。
* /tick step [ticks]: 在游戏冻结时推进世界给定数量的游戏刻。
* /tick rate [tps]: 改变TPS(每秒游戏刻数）。
* /tick clientrate [倍数]: 改变客户端速度。
* /tick clientrate sync (on/off): 开关客户端速度同步，默认关闭。
* /tick warp [ticks] [cmd]:让游戏在设定的时间内尽可能快运行。

* /player spawn [playername]: 召唤一个假人。
* /player kill [playername]: 杀死一个假人。
* /player remove [playername]: 移除该假人。
* /player list : 列出所有假人。

---
