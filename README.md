# Seamless Gradient Glass — Forge / NeoForge 移植

在原作（作者：**白鸦工坊**）与 [iXce903/seamless-gradient-glass](https://github.com/iXce903/seamless-gradient-glass)（Fabric 移植）的基础上，移植到 **Forge** 与 **NeoForge**，覆盖 Minecraft **1.20.1、1.21.1、1.21.10、26.1.2、26.2、26.3** 六个版本。

> **作者与致谢**
> - 原作者：**白鸦工坊**（Bilibili）— <https://space.bilibili.com/3747584065670513?spm_id_from=333.337.0.0>
> - Fabric 移植：**iXce903** — <https://github.com/iXce903/seamless-gradient-glass>
> - Forge / NeoForge 移植：**Brian-Qi** — <https://github.com/Brian-Qi/seamless-gradient-glass-forge>

原版功能全部保留：连接玻璃（清玻璃、16 色染色玻璃、遮光玻璃、信标底座、玻璃板）之间的无缝连接与逐顶点颜色渐变、清玻璃与染色玻璃交界的彩色雾化过渡、资源包 CTM 连接材质支持、信标光束逐段变色渐变与光束染色（清玻璃/玻璃板被光束染色）。纯客户端模组，不需要数据包，旧存档直接生效。

## 下载

所有 12 个构建产物都在 [Releases](../../releases/latest) 页面：

| Minecraft | Forge | NeoForge | Java |
|---|---|---|---|
| 1.20.1 | Forge 47.4.29 | NeoForge 47.1.106 | 17 |
| 1.21.1 | Forge 52.1.21 | NeoForge 21.1.248（兼容 21.1.250+） | 21 |
| 1.21.10 | Forge 60.1.18 | NeoForge 21.10.64 | 21 |
| 26.1.2 | Forge 64.1.7 | NeoForge 26.1.2.130 | 25 |
| 26.2 | Forge 65.1.9 | NeoForge 26.2.0.95 | 25 |
| 26.3 | Forge 66.1.12 | NeoForge 26.3.0.119 | 25 |

文件名规则：`seamless-gradient-glass-0.6.7-forge+<mc>.jar` 或 `seamless-gradient-glass-0.6.7-neoforge+<mc>.jar`。

安装：按你实例用的加载器选择对应的 jar，放进 `mods/` 目录即可。

> **1.21+ 注意**：Forge 与 NeoForge 是两套加载器，不能混用。1.20.1 的 NeoForge 沿用 `net.minecraftforge` 包名和 `modId="forge"`，两个 1.20.1 的 jar 在该版本上等价通用。
>
> 配置：无游戏内配置界面（未引入 YACL/ModMenu），配置文件位于 `config/gradientglass.json`，可选字段：`transitionWidth`（默认 1.5）、`blockSubdivisions`（4）、`paneRows`（4）、`paneSegments`（2）、`blur`（true）、`patternLayers`（2）、`beaconGradient`（true）、`beaconDye`（true）、`weakChannel`（0.2）、`visibleAlpha`（32）。

## 仓库结构

```
forge/                    Forge 移植（根目录 = 26.3 工程）
  versions/1.20.1/
  versions/1.21.1/
  versions/1.21.10/
  versions/26.1.2/
  versions/26.2/
neoforge/
  versions/1.20.1/
  versions/1.21.1/
  versions/1.21.10/
  versions/26.1.2/
  versions/26.2/
  versions/26.3/
```

每个版本都是独立的 Gradle 工程，互不影响。Forge 版本基于 ForgeGradle 7；NeoForge 1.21.1+ 基于 ModDevGradle（`net.neoforged.moddev`），NeoForge 1.20.1 基于 ModDevGradle 的 legacyforge 插件（`net.neoforged.moddev.legacyforge`）。

## 构建

```bash
# Forge 26.3（根目录）
cd forge && ./gradlew build

# Forge 其它版本（示例：1.21.1）
cd forge/versions/1.21.1 && ./gradlew build

# NeoForge 1.21.1 以上（示例：26.3）
cd neoforge/versions/26.3 && ./gradlew build

# NeoForge 1.20.1
cd neoforge/versions/1.20.1 && ./gradlew build
```

需要 JDK 17（1.20.1）/ 21（1.21.x）/ 25（26.x）以及访问 `maven.neoforged.net` 与 Gradle 插件门户的网络。产物在各自工程的 `build/libs/`。

## 实现说明

- **模型包装**：Fabric 的 `QuadEmitter`/`MutableQuadView` 渲染流程由 `com.ixce.gradientglass.compat` 兼容层重建，再包装原版模型：
  - 1.20.1 / 1.21.1：Forge/NeoForge `BakedModelWrapper` + `ModelEvent.ModifyBakingResult`；
  - 1.21.10：`BlockStateModel` + `BlockStateModelPart`，NeoForge 侧走 `collectParts(level, pos, state, random, parts)` 与 `getRenderType`；
  - 26.x：`BlockStateModel` + `BlockStateModelPart`，逐顶点颜色通过 `BlockModelLighterMixin` 写入 `QuadInstance`，NeoForge 侧走 level-aware 的 `collectParts` / `materialFlags` / `particleMaterial`。
- **UV 烘焙**：兼容层的 `spriteBake`/`materialBake` 实现与 Fabric `TextureHelper.bakeSprite` 相同的映射（归一化换算、旋转、翻转，再用 `sprite.getU/getV` 映射到图集坐标）。
- **自定义精灵源**：`assets/minecraft/atlases/blocks.json` 使用 `gradientglass:glass` 源，运行时在方块图集中生成带边缘填充的玻璃贴图；NeoForge 21.1+ 通过 `RegisterSpriteSourceTypesEvent`/`RegisterSpriteSourcesEvent` 注册，1.20.1/1.21.1 通过 `SpriteSources` 注册表混入注册。
- **信标**：1.20.1/1.21.1 无 MixinExtras，`BeaconRendererMixin` 用纯 Mixin 实现逐段渐变；1.21.10/26.x 使用 MixinExtras。
- **1.20.1 NeoForge**：与 Forge 1.20.1 使用同一套包名（`net.minecraftforge.*`），源码复用 Forge 1.20.1 移植，仅构建改用 `legacyforge` 插件并重新 reobf。

## 作者与致谢

- **原作者**：**白鸦工坊**（Bilibili）— <https://space.bilibili.com/3747584065670513?spm_id_from=333.337.0.0>
- **Fabric 移植**：**iXce903** — <https://github.com/iXce903/seamless-gradient-glass>
- **Forge / NeoForge 移植**：**Brian-Qi** — <https://github.com/Brian-Qi/seamless-gradient-glass-forge>

## 许可

MIT License；原版设计归原作者白鸦工坊所有，Fabric 移植归 iXce903，Forge/NeoForge 移植部分由 Brian-Qi 完成。详见 [LICENSE](LICENSE)。
