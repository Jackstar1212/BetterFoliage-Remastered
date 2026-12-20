<div align="center">

# Better Foliage Remastered

**让树冠长出细碎的毛刺，让草木有各自的节奏。**

![Minecraft 26.4](https://img.shields.io/badge/Minecraft-26.4-527343?style=flat-square)
![Fabric](https://img.shields.io/badge/Fabric-客户端-936B48?style=flat-square)
![Java 25](https://img.shields.io/badge/Java-25-37667A?style=flat-square)
[![下载 0.3.0](https://img.shields.io/badge/下载-v0.3.0-24784F?style=flat-square)](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/tag/v0.3.0)

[下载公开版](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/latest) · [安装](#安装) · [配置](#配置) · [历史版本](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases)

![AETERNA v0.4 阳光下的混色林冠](docs/images/forest.png)

</div>

> **本地开发版 1.0.0** · 尚未发布。上方下载链接指向公开版 0.3.0。以下配置和新功能以 1.0.0 为准。

## 1.0.0 · 林间的风和水

![自然生成的雪林，AETERNA v0.4](docs/images/forest100.png)

- **雪压树梢**。侧面毛刺向外伸展，叶尖挂雪，底部保留绿色。默认挂雪深度为初版的 75%，树种、位置和积雪厚度都会影响轮廓。两种杜鹃的叶簇也更舒展。
- **阵风掠过草地**。露天草花按世界坐标依次摆动，树冠共用这阵风。下雨时风力增强。使用 AETERNA v0.4 时，默认由光影控制陆地风动。
- **水草顺流倾斜**。海草和海带沿用原版动画，按列错开节奏。近景读取局部水流方向，让叶尖顺流倾斜，根部留在原位。
- **垂直植被**。藤蔓边缘向墙外探出，垂根和洞穴藤蔓多一层短枝。竹叶稍微向两侧展开，竹竿和发光浆果保留原貌。

| 洞穴植被和竹叶 | 海草和海带 |
| :---: | :---: |
| ![藤蔓、垂根、发光浆果和竹叶](docs/images/cave100.png) | ![高低水草与海带](docs/images/sea100.png) |

[实机对照、资源包兼容和性能记录](1.0.0验证记录.md)

## 同一棵树，打开毛刺前后

| 原版 | Better Foliage Remastered |
| :---: | :---: |
| ![原版橡树与直线绿篱](docs/images/oak-off.png) | ![树梢、两侧和下沿长出叶簇](docs/images/oak-on.png) |

看中间那棵橡树的树梢和下沿。模组从当前树叶贴图里裁出叶簇，混合三种毛刺遮罩，让每一簇的**疏密、长短、倾斜和朝向**各有变化。随机结果跟着方块位置走，重新进世界，还是那棵树。

- **14 种原版树叶**沿用原有纹理和群系染色。云杉叶梢下垂，金合欢向两侧伸展，白桦和樱花的边缘更细碎。
- **只在外沿长出毛刺**。被包围的叶块跳过，符合条件的直线绿篱保持平整。碰撞、掉落和落叶粒子沿用原版。
- **近看有细节，远看留树形**。默认约 80 格内显示完整叶簇，中景逐步减少细节，约 160 格外恢复原版树冠。

*橡树对比来自 0.1.0 同机位无光影实测。封面和“从林下到水底”画面来自 0.3.0，使用 AETERNA v0.4。点击图片可看原图。*

## 从林下到水底

| 草地与花丛 | 盆栽与树苗 |
| :--- | :--- |
| ![草地上的蕨叶和花丛](docs/images/meadow.png) | ![不同花朵和树苗的盆栽](docs/images/pots.png) |
| 草、蕨和花朵近看多了侧叶。风吹来时花朵摆幅更小，雨天和雷暴时阵风更强。 | 盆栽只改植物部分，保留陶盆和泥土。屋檐下和室内的草木会随天空光减弱而逐渐静下来。 |
| **雪下的树冠** | **各自摆动的海草** |
| ![雪层下收拢的树叶](docs/images/snow222.png) | ![水下的短海草与高海草](docs/images/sea265.png) |
| 雪层、雪块或细雪压在树叶上方时，顶端毛刺收低，侧面叶尖伸出平整的雪面下沿。 | 相邻海草分配到不同节奏，高海草上下段一起摆动。开启 AETERNA v0.4 后也能保留这种变化。 |

> **海草还会一起摆吗？** 12 组动画共享缓慢变化的大节奏，起始帧和速度各不相同。在 AETERNA v0.4 的 [实机测试](0.3.0验证记录.md) 中，39 对相邻海草的相对帧差都发生了变化。它们偶尔会摆到同一个位置，随后又会错开。

## 安装

本地版用下方构建方式生成 `BetterFoliage-Remastered-1.0.0+mc26.4.jar`，在第 2 步用它替代公开包。不要同时放入两个版本。


1. 准备 Java 25、Minecraft 26.4、Fabric Loader 0.20.1 和 Fabric API 0.169.4+26.4。
2. 下载 [BetterFoliage-Remastered-0.3.0+mc26.4.jar](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/download/v0.3.0/BetterFoliage-Remastered-0.3.0%2Bmc26.4.jar)，将它放入该实例的 mods 文件夹。保留 Fabric API，同一模组只保留一个版本。无需安装旧版 Better Foliage、Kotlin 或其他配置库。
3. 启动 Fabric，在橡树树梢、树冠下沿和单个树叶方块旁观察效果。模组自动生效，无需按键、资源包或服务端组件。卸载时关闭客户端，移出该 JAR 即可。

Sodium 和 Iris 为可选项。仅客户端显示发生变化，碰撞、掉落、树叶衰变、天气和水流模拟沿用原版。启用 Iris 光影包时，默认由光影处理陆地风动，模组继续控制海草的播放节奏。

**资源重载**　默认使用独立工作队列准备客户端资源。0.3.0 的纯 Fabric 连续 8 次、Iris 配合 AETERNA v0.4 连续 3 次重载通过。无需额外 JVM 参数。资源准备时间可能增加，配置文件仍需重启生效。如与其他加载器扩展冲突，可以用 `stableReload: false` 恢复原有调度。此前无模组对照也曾异常退出，详见[验证记录](0.3.0验证记录.md#资源重载)。

<details>
<summary><strong>模型、资源包与动态效果的适配范围</strong></summary>

### 树叶模型

- 覆盖 26.4 的 14 种原版树叶。把当前生效的树叶贴图平铺成 2×2，混合原作的 default、fine、jumbled 三种遮罩。同一方块内的叶片独立决定疏密、长短、倾斜和纹理朝向。相同位置重复加载时形态稳定。
- 每个符合条件的普通叶块最多追加两张双面叶片。覆雪时另绘雪色和侧缘。只向紧邻空气或水的方向伸展，只有一面露出时减为一张，全部被包围时跳过。
- 沿直线排列、仅在一对相反水平方向暴露的持久化叶块保持原貌。绿篱端点、拐角和不规则手工树仍可能出现少量叶片。
- 树叶增强针对单一立方体模型和原版路径下的方形静态树叶贴图。为控制图集占用，边长 129～512 像素时只使用默认遮罩，保留形状变化。动画贴图、边长超过 512 像素的贴图和无法匹配的复杂模型保留原貌。与其他改造树叶模型的模组或资源包叠加时，建议先单独对照。

### 树种和动态效果

裸露的树梢、侧面和下沿分别控制伸出长度。云杉、红树的下沿较长，金合欢横向展开，三种杨树共用向上的轮廓，杜鹃的侧面和下沿更舒展。白桦、樱花偏细碎，苍白橡树偏疏落，丛林树偏饱满。正上方有雪层、雪块或细雪时，毛刺顶端收至叶块高度的 15/16，近景的侧面保留毛刺并显示四档挂雪。雪块和细雪按满层处理，只有正上方有雪才会挂雪。不额外生成积雪。

风动采用像素动画。露天的短草、高草、蕨、大型蕨和普通花卉按列分为八个相位，树冠采用其中四个相位，阵风会左右换向，降雨和雷暴增强摆幅与频率。花朵摆幅较小。树冠只摆动外层毛刺，主叶块保持静止。风向是贴图平面内的偏移，不模拟三维空气流场。高草及大型蕨的上下段共用相位和接缝偏移。

花草、蕨和树苗在近景增加侧叶。花簇按原有数量和朝向放置小叶，双格植物按根部确定相位。盆栽只处理植物面，保留陶盆和泥土。天空光较弱的位置会减弱或停止本模组的草花和盆栽风动。天空光只用于估计遮蔽，玻璃屋顶下仍可能有风。

短海草和高海草沿用原版帧序，按水平坐标分配到 12 组不同的起始相位和平均速度，共享缓慢变化的节奏。同一水平面上，正向和斜向相邻的植株使用不同节奏，个别时刻可能碰巧选中相同帧。下段最底一行固定，高海草上下段同步。海带的茎和顶端共用一组动画时钟。近景在区块构建时读取水流，按方向偏移模型顶点，不改变实际水流。

距离档位按相机到区块段中心的距离决定。默认近景半径约 80 格。中景减少叶簇并省去地面植物的附加面，约 160 格外只保留原版树冠。海草继续错相。跨档有缓冲，快速移动后细节会分批更新。实测远处网格构建耗时下降，快速飞行的帧间隔在不同视距下有升有降。若频繁移动时感觉顿挫，可以将 `distanceDetail` 设为 false 后重启对照。

动态效果适配原版布局。树叶原图边长超过 32 像素时仅保留静态毛刺。草花仅处理边长 2～32 像素的方形静态贴图。海草按 16 像素宽、18 或 19 帧的原版顺序处理，海带为 20 帧，自定义帧序列沿用资源包的播放方式。默认纹理下按图集动画帧更新，无需为风动反复构建区块。

</details>

## 配置

1.0.0 进入世界后按 **J** 打开设置，可在按键绑定中改键。点“保存并返回”后重启客户端生效。按 Esc 或取消放弃更改。“全部重置”会重置五页，保存前仍能取消。保存时保留未知字段，文件损坏或打开后被外部改写时拒绝覆盖。

![游戏内植被设置](docs/images/config100.png)

首次启动后编辑实例下的 `config/betterfoliage_remastered.json`，保存并重启客户端。沿用 0.2.0 配置时，缺少的字段按默认值生效，程序不会自动把新字段写回旧文件。读取失败时保留原文件，日志给出警告并使用默认设置。数值超出范围时自动限制。

想让树冠更稀疏，可以先把 `density` 调到 `0.7`。想保留密度、只缩短毛刺，可以单独把 `size` 调到 `0.8`。喜欢更整齐的轮廓就调低 `variation`。

<details>
<summary><strong>全部配置项与默认值</strong></summary>

| 字段 | 默认值 | 用途 |
|---|---|---|
| enabled | true | 整个模组开关 |
| stableReload | true | 仅为客户端资源准备使用并行度为 1 的独立工作池，关闭后使用游戏的默认执行器 |
| density | 1 | 0～1，保留毛刺的叶块比例，0 只关闭树冠增强 |
| size | 1 | 0.25～1.35，叶片伸出长度倍率 |
| variation | 1 | 0～1，长短、倾斜和遮罩的随机程度，朝向仍按位置变化 |
| speciesVariation | true | 关闭后所有树种使用橡树参数 |
| snow | true | 收低叶尖、侧面挂雪并减弱覆雪叶簇风动 |
| snowAmount | 0.75 | 0～1.25，0 关闭额外挂雪，1 对应最初的挂雪深度 |
| travelingWind | true | 按位置传播阵风，关闭时按列随机分组 |
| hangingDetail / bambooDetail | 均为 true | 藤蔓和垂根、竹叶的额外几何细节 |
| kelpCurrent | true | 海草动态开启时也处理海带 |
| flowStrength | 1 | 0～2，控制水草顺流倾斜幅度，0 仅保留贴图错相 |
| leafWind / grassWind / flowerWind | 均为 true | 分别控制毛刺、草蕨、小花的风动 |
| windStrength | 1 | 0～2，摆幅倍率 |
| windSpeed | 1 | 0.1～3，阵风速度倍率 |
| weather | true | 让雨和雷暴增强风动 |
| seaCurrent | true | 水草错相与倾斜的总开关，关闭后使用原版动画 |
| currentSpeed | 1 | 0.1～3，水流动画速度倍率 |
| deferToShaders | true | 开启 Iris 光影包时让出陆地风动，关闭可能叠加摆动 |
| seaWithShaders | true | 光影接管陆地风动时仍保留海草错相。设为 false 则在接管时同步播放 |
| grassDetail / flowerDetail | 均为 true | 分别开关草蕨和花卉的近景侧叶 |
| saplingDetail / saplingWind | 均为 true | 分别开关树苗类的细节和风动 |
| potDetail / potWind | 均为 true | 分别开关盆栽细节和风动 |
| shelter | true | 根据天空光衰减草花、树苗和盆栽风动 |
| distanceDetail | true | 按距离减少树叶和地面植被细节 |
| detailDistance | 80 | 近景半径 32～224 格，中景延伸到约两倍半径 |

使用 AETERNA v0.4 时，即使旧文件里没有 `seaWithShaders`，只要 `seaCurrent` 和 `deferToShaders` 均为 true，就会保留海草错相并让光影负责陆地风动。若希望完全使用原版海草贴图动画，将 `seaCurrent` 设为 false。

</details>

## 公开版本记录

| 下载 | 主要变化 | 实机记录 |
| --- | --- | --- |
| [0.3.0](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/tag/v0.3.0) | 花草与盆栽、光影下海草错相、远景简化、资源重载改进 | [验证记录](0.3.0验证记录.md) |
| [0.2.0](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/tag/v0.2.0) | 树种轮廓、积雪适配、风动和配置文件 | [测试记录](0.2.0测试记录.md) |
| [0.1.0](https://github.com/Jackstar1212/BetterFoliage-Remastered/releases/tag/v0.1.0) | 保留原版叶色的随机毛刺树冠 | [测试记录](测试记录.md) |

<details>
<summary><strong>开发与本地构建</strong></summary>

构建脚本直接使用本地实例的游戏、Fabric 和依赖 JAR。需要 Python 3.10 以上、JDK 25，以及已由启动器补齐依赖的实例。当前支持的布局为独立版本目录内有同名 JSON 和 JAR、mods 下有一份 Fabric API、共享库在 .minecraft/libraries。实例 JSON 应包含 Fabric Loader 及完整依赖列表。

在仓库根目录运行下列命令，替换为本机实际路径。

~~~powershell
python build.py "D:\Games\.minecraft\versions\26.4-Fabric 0.20.1" --jdk "D:\Java\jdk-25"
~~~

也可通过 JAVA_HOME 指定 JDK。成品位于 **build/libs/**。脚本只打包本项目编译结果和资源，不下载或分发游戏文件。

[开发计划](开发计划.md) · [旧版实现研究与复刻计划](原版实现研究与复刻计划.md)

</details>

## 来源

本项目在 fabric-26.4 分支独立开发。forge-1.16 保留上游历史。随包提供原作的三张 32 像素叶片遮罩和 [许可声明](src/main/resources/LICENSE-BetterFoliage.txt)。交叉叶片的设计参考 [Better Foliage](https://github.com/octarine-noise/BetterFoliage/tree/368b50a578ef1f32150ebe05f80222ed1e3d6283)，原作 © 2014 octarine-noise，采用 [MIT 许可](https://github.com/octarine-noise/BetterFoliage/blob/368b50a578ef1f32150ebe05f80222ed1e3d6283/LICENSE)。
