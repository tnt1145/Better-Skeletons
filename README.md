# 更好的骷髅 · Better Skeletons

Minecraft Java 版 **1.20.1** 模组。原版骷髅会计算箭矢轨迹。刚进入掩体的目标仍可能被曲射命中，前提是箭矢能越过障碍物。封闭屋顶或足够高的围墙能挡住箭矢。找不到射击角度时，骷髅会尝试走近。

## 骷髅巡逻队

- 主世界夜间会在生存或冒险玩家附近随机出现。遵守 `doMobSpawning` 与 `doPatrolSpawning`。
- 每队八只骷髅，前排四只骑骷髅马，后排四只步兵。橙色头盔标记领队，蓝色标记骑兵，灰色标记步兵。
- 巡逻队会共享目标。目标距队伍中心 **超过 16 格**时，可射击的成员会在同一刻齐射，间隔约 2.6 秒。距离 **16 格或更近**时，仍可射击的成员按顺序轮流放箭，射击窗口相隔约 0.4 秒。
- 各支巡逻队互为友军。巡逻队的箭会穿过友军骷髅和坐骑，巡逻成员也不会向友军反击。普通骷髅仍保留原版内战行为。
- 可以在已加载的开阔地带用管理员命令生成一队进行测试。坐标的 X、Z 决定队伍中心，Y 以地表为准。

```mcfunction
/betterskeletons patrol ~ ~ ~
```

## 安装

需要 Minecraft Java 版 **1.20.1** 和 **Java 17**。把适合你所用加载器的 JAR 放进 `mods` 目录。

| 加载器 | 版本 | 文件 |
| --- | --- | --- |
| Fabric | Fabric Loader 0.16.14 或兼容更新版本 | `better-skeletons-fabric-1.20.1-1.0.1.jar` |
| Forge | Forge 47.4.29 或兼容 47.x 版本 | `better-skeletons-forge-1.20.1-1.0.1.jar` |

Fabric 版无需 Fabric API。单人游戏把模组装在本机，专用服务器把模组装在服务端。模组使用原版实体、物品和声音。

## 从源码构建

安装 JDK 17 后，在仓库根目录运行 `./gradlew build`。Windows PowerShell 使用 `.\gradlew.bat build`。两个安装包会分别生成在 `fabric/build/libs` 和 `forge/build/libs`。
