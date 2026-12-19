# Better Foliage Remastered

适用于 Minecraft Java 版 **26.4 / Fabric** 的轻量客户端模组。树冠外沿长出经典 Better Foliage 式的细碎“毛刺”，远看仍能辨认原版树形。沿用现有的树叶纹理、染色和落叶粒子。

## 0.1.0 安装

1. 准备 Java 25、Minecraft 26.4、Fabric Loader 0.20.1 和 Fabric API 0.169.4+26.4。
2. 将本地生成的 **BetterFoliage-Remastered-0.1.0+mc26.4.jar** 放入该实例的 mods 文件夹。保留 Fabric API，同一模组只保留一个版本。无需安装旧版 Better Foliage、Kotlin 或其他配置库。
3. 启动 Fabric，在橡树树梢、树冠下沿和单个树叶方块旁观察效果。模组自动生效，无需按键、资源包或服务端组件。卸载时关闭客户端，移出该 JAR 即可。

Sodium 和 Iris 为可选项。首版只调整叶块的渲染模型，保留原版碰撞、掉落和存档数据。原木、草地和水生植物保持原样。风动沿用现有光影。

独立测试环境中，默认 JVM 参数下重载资源曾导致客户端退出。使用 JVM 参数 `-Dorg.lwjgl.system.allocator=system` 后在 Vulkan 下完成了一次重载。详见[重载记录](测试记录.md#资源重载)。

## 效果与边界

- 覆盖 26.4 的 14 种原版树叶。把当前生效的树叶贴图平铺成 2×2，混合原作的 default、fine、jumbled 三种遮罩。每个方块内的两张叶片独立决定疏密、长短、倾斜和纹理朝向。相同位置重复加载时形态稳定。
- 每个符合条件的叶块最多追加两张双面叶片。只向紧邻空气或水的方向伸展，全部被包围时跳过。
- 沿直线排列、仅在一对相反水平方向暴露的持久化叶块保持原貌。绿篱端点、拐角和不规则手工树仍可能出现少量叶片。
- 首版针对单一立方体模型和原版路径下的方形静态树叶贴图。为控制图集占用，边长 129～512 像素时只使用默认遮罩，保留形状变化。动画贴图、边长超过 512 像素的贴图和无法匹配的复杂模型保留原貌。与其他改造树叶模型的模组或资源包叠加时，建议先单独对照。

## 本地构建

构建脚本直接使用本地实例的游戏、Fabric 和依赖 JAR。需要 Python 3.10 以上、JDK 25，以及已由启动器补齐依赖的实例。当前支持的布局为独立版本目录内有同名 JSON 和 JAR、mods 下有一份 Fabric API、共享库在 .minecraft/libraries。实例 JSON 应包含 Fabric Loader 及完整依赖列表。

在仓库根目录运行下列命令，替换为本机实际路径。

~~~powershell
python build.py "D:\Games\.minecraft\versions\26.4-Fabric 0.20.1" --jdk "D:\Java\jdk-25"
~~~

也可通过 JAVA_HOME 指定 JDK。成品位于 **build/libs/**。脚本只打包本项目编译结果和资源，不下载或分发游戏文件。

[开发计划](开发计划.md) · [测试记录](测试记录.md) · [旧版实现研究与复刻计划](原版实现研究与复刻计划.md)

## 来源

本项目在 fabric-26.4 分支独立开发。forge-1.16 保留上游历史。随包提供原作的三张 32 像素叶片遮罩和 [许可声明](src/main/resources/LICENSE-BetterFoliage.txt)。交叉叶片的设计参考 [Better Foliage](https://github.com/octarine-noise/BetterFoliage/tree/368b50a578ef1f32150ebe05f80222ed1e3d6283)，原作 © 2014 octarine-noise，采用 [MIT 许可](https://github.com/octarine-noise/BetterFoliage/blob/368b50a578ef1f32150ebe05f80222ed1e3d6283/LICENSE)。
