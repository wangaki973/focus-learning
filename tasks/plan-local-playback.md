# Plan：`local-playback`

> 状态：已确认（2026-11-11）
>
> 日期：2026-11-11
>
> 对应 Spec：[`../SPEC-local-playback.md`](../SPEC-local-playback.md)
>
> 上游模块：`learning-library`（已实现）

## 1. 计划目标

把当前“媒体已就绪”确认页替换为可离线播放本地课程的前台播放器：用户从课程视频列表进入后可以直接播放、暂停、拖动、前后跳转、切换 6 档倍速和横屏全屏，并在再次打开时恢复未完成进度。

本计划只完成 `local-playback`。锁屏持续播放、切换 App 后继续播放、通知栏控制、画中画与侧边收纳继续归属 `background-playback`，不在本计划中提前实现。

## 2. 已确认技术选择

### 2.1 播放引擎

- 使用 Android 官方 AndroidX Media3 `1.11.1` 稳定版。
- 只引入：
  - `androidx.media3:media3-exoplayer:1.11.1`
  - `androidx.media3:media3-ui:1.11.1`
- 不引入 HLS、DASH、Session、Service 或 Compose Media3 控件模块。
- 使用 `PlayerView`／视频 Surface 承载画面，关闭其默认控制器；控制层由现有 Compose UI 实现，以保持“专注学”设计和无障碍语义一致。

版本依据：Android 官方稳定发布通道与 Media3 发布说明，当前稳定版为 `1.11.1`。

### 2.2 进度存储

- 继续使用项目已有 DataStore Preferences，不新增 Room、数据库 Schema 或序列化框架。
- 使用独立的 `playback_progress` DataStore，避免与学习相册选择混在同一存储键空间。
- 每个媒体保存一条编码记录，包含 `mediaId`、最近 `contentUri`、位置、时长、完成状态和更新时间。
- 最后使用倍速使用独立偏好键保存。

### 2.3 生命周期

- 当前播放器实例由播放器路由拥有，同一时间只存在一个。
- 进入页面后自动准备，并从规则计算的起始位置开始播放。
- App 进入后台或锁屏时，本模块暂停并立即保存；下一模块把播放器所有权迁移到前台服务时，UI 与领域规则无需重写。
- 离开播放器页面时保存进度并释放 Media3 实例。

## 3. 架构方案

```text
learning-library.PlayableMedia
              │
              ▼
PlaybackViewModel ──→ PlaybackController（领域端口）
       │                         ▲
       │                         │
       ├──→ PlaybackProgressRepository
       │              ▲
       │              └── DataStorePlaybackProgressRepository
       │
       ▼
PlayerScreen ← 可组合 videoSurface 插槽 ← Media3PlaybackEngine
```

依赖方向：`playback UI → playback domain ← data/platform adapters`。

- `learning-library` 只提供 `PlayableMedia`，不导入 Media3。
- 播放完成规则、恢复规则和倍速白名单只定义在 `playback/domain`。
- ViewModel 只依赖 `PlaybackController` 与 `PlaybackProgressRepository`，不出现 `ExoPlayer`、`PlayerView` 或 DataStore 类型。
- `Media3PlaybackEngine` 实现播放领域端口；Media3 原生播放器对象只在平台适配器和视频 Surface 适配器之间使用。
- `PlayerScreen` 接收状态、事件和一个视频画面插槽，不直接创建播放器。
- 依赖仍由应用入口手工组装，不引入 Hilt。

## 4. 主要组件

| 组件 | 职责 | 依赖 |
|---|---|---|
| 播放规则 | 起始位置、完成判定、倍速白名单、跳转边界 | `MediaId`、纯 Kotlin |
| 播放领域契约 | 播放快照、错误、控制端口、进度仓储端口 | 播放规则 |
| 进度 DataStore 适配器 | 保存／恢复每个媒体进度与默认倍速 | 领域契约、DataStore |
| Media3 播放适配器 | 准备 `content://`、播放控制、状态监听、错误映射 | 领域契约、Media3 |
| 播放 ViewModel | 合并媒体、播放器快照、持久化进度和一次性事件 | 两个领域端口 |
| 播放器页面 | 视频画面、标题、控制层、加载与错误状态 | ViewModel UI 状态 |
| 全屏与方向协调 | 横屏切换、返回优先级、进入后台暂停 | Activity／生命周期边界 |
| 导航集成 | 视频列表 → 播放器 → 返回列表 | 现有 `FocusLearnNavHost` |

## 5. 关键业务规则

### 5.1 恢复位置

```text
无记录                           → 从 0 开始
记录位置 < 5 秒                  → 从 0 开始
记录已完成                       → 从 0 开始
记录 URI 与当前媒体 URI 不一致   → 从 0 开始
其他                             → 从保存位置开始
```

URI 不一致时保留旧记录，但不把旧位置套到新的媒体记录上。

### 5.2 完成判定

- 无有效总时长时不标记完成。
- 位置达到总时长 95% 时完成。
- 总时长超过 30 秒，并且剩余不超过 30 秒时完成。
- 总时长不超过 30 秒时只使用 95% 规则，避免刚开始播放就被判定完成。

### 5.3 保存节奏

- 播放中每 5 秒最多持久化一次。
- 暂停、拖动结束、进入后台、播放结束和离开页面时立即保存。
- 只在位置、时长、完成状态或倍速实际变化时写入。

### 5.4 跳转与倍速

- 前后跳转固定 10 秒，并裁剪到 `0..durationMs`。
- 倍速只允许：`0.5f`、`0.75f`、`1.0f`、`1.25f`、`1.5f`、`2.0f`。
- 非白名单倍速在领域边界拒绝，不交给 Media3。

## 6. 实施顺序

### 阶段 A：锁定依赖与领域规则

**目标：** 在引入真实播放器前，先建立可用 JVM 测试验证的规则和边界。

**实现：**

- 在版本目录固定 Media3 `1.11.1`，只添加 `exoplayer` 与 `ui`。
- 定义 `PlaybackProgress`、`PlaybackSnapshot`、`PlayerError`。
- 定义 `PlaybackController` 与 `PlaybackProgressRepository`。
- 实现恢复、完成、跳转和倍速规则。

**检查点：**

- 规则 JVM 测试先失败后通过。
- `playback/domain` 不依赖 Android、Compose、Media3 或 DataStore。
- 依赖树不包含 HLS、DASH、Session 或网络客户端。

### 阶段 B：完成播放进度纵向切片

**目标：** 不依赖 Media3 即可保存、恢复和更新课程进度。

**实现：**

- 实现进度编码器和 DataStore 适配器。
- 实现默认倍速保存。
- 覆盖缺失、损坏、URI 变化和重复记录。
- 用假仓储证明未完成恢复、已完成从头和默认倍速恢复。

**检查点：**

- 重建仓储后进度与倍速仍存在。
- 损坏记录被忽略，不阻塞其他媒体。
- 不修改现有 `album_selection` 数据。

### 阶段 C：完成 Media3 播放适配器

**目标：** 把 Media3 状态收敛为领域快照，并提供可替换的播放控制端口。

**实现：**

- 创建、准备和释放单一 ExoPlayer 实例。
- 使用 `MediaItem.fromUri(contentUri)` 播放本地媒体。
- 配置前后 10 秒跳转。
- 监听准备、播放、位置、结束和错误状态。
- 映射权限／URI 失效、格式不支持和一般读取错误。
- 提供给平台视频 Surface 适配器使用的内部玩家句柄，不向领域或页面状态泄漏。

**检查点：**

- 适配器契约测试覆盖状态和错误映射。
- 释放后不继续发射进度更新。
- 未加入媒体会话、服务或通知代码。

### 阶段 D：完成播放状态与进度闭环

**目标：** ViewModel 可以驱动播放器并按规则持久化进度。

**实现：**

- 以 `PlayableMedia`、进度记录和默认倍速初始化播放。
- 实现播放／暂停、拖动、跳转、倍速和重试意图。
- 每 5 秒节流保存；关键生命周期立即保存。
- 播放结束标记完成并提供重新播放。
- 页面导航使用事件，不把返回操作放入可重放状态。

**检查点：**

- 使用假播放器完成完整 JVM 测试，不要求真实设备或编解码器。
- 退出前最后位置不会因节流丢失。
- URI 失效不产生播放器导航循环。

### 阶段 E：完成播放器 UI 纵向切片

**目标：** 用户可以在前台完成完整课程观看操作。

**实现：**

- 黑色沉浸视频画面，沿用青绿色重点色和现有中文排版。
- 实现标题、播放／暂停、进度条、时间、前后 10 秒、倍速和全屏控制。
- 控制层自动隐藏；无障碍触摸探索开启时保持可操作。
- 加载、完成、权限撤回、URI 失效、格式不支持和重试界面。
- 核心操作至少 48 dp，长标题最多 2 行并保留完整语义。

**检查点：**

- Compose 测试覆盖主控制、6 档倍速、加载和 3 类错误。
- 页面不显示绝对路径或完整 URI。
- 页面只消费 UI 状态和事件，不持有业务规则。

### 阶段 F：导航、方向与生命周期集成

**目标：** 替换确认页并完成符合 Android 习惯的前台播放路径。

**实现：**

- 视频列表的 `PlayableMedia` 事件导航至播放器。
- 普通模式返回视频列表；横屏全屏时返回键先退出全屏。
- 切换全屏时记录并恢复进入前的方向设置。
- App 进入后台或锁屏时暂停并保存。
- 页面离开时释放实例；配置变化时避免重复实例和进度回退。

**检查点：**

- 导航测试覆盖“首页 → 分类 → 播放器 → 返回”。
- 生命周期测试覆盖后台暂停、重新进入恢复和页面销毁。
- Manifest 不增加新权限、Service 或 Receiver。

### 阶段 G：恢复、性能与真机验收

**目标：** 完成自动验证和小米 14 前台播放器验收。

**实现：**

- 执行全部 JVM、Compose、Lint 和 Debug 构建。
- 审计最终 Manifest 与依赖树。
- 在小米 14 验证 MP4／H.264、6 档倍速、拖动、跳转和横屏。
- 验证权限撤回、视频移动／删除、断网和后台暂停。
- 生成带 SHA-256 的新 Debug APK 与验收记录。

**检查点：**

- Spec 12 条成功标准逐项有结果。
- 无新增网络、照片、全盘存储或后台服务权限。
- 当前 HyperOS 若仍阻止 ADB 安装，保留精确阻塞记录并使用已推送 APK 手动安装，不把 0 个仪器测试描述为通过。

## 7. 依赖图与可并行工作

```text
A 依赖与领域规则
├──→ B 进度存储 ───────────────┐
└──→ C Media3 播放适配器 ──────┼──→ D 状态与进度闭环
                               │          │
                               └──────────┘
                                          ▼
                                  E 播放器 UI
                                          ▼
                                  F 导航／方向／生命周期
                                          ▼
                                  G 完整验收
```

- A 必须最先完成。
- B 与 C 只共享领域契约，可以并行，但都完成后才能进入 D。
- D、E、F 必须顺序执行，避免 UI 提前绑定 Media3 细节。
- G 在主流程和错误流程完成后执行。

## 8. 预计文件范围

```text
gradle/libs.versions.toml
app/build.gradle.kts

app/src/main/java/com/wyq/focuslearn/playback/
├── domain/        # 规则、模型、PlaybackController、进度仓储端口
├── data/          # DataStore 进度实现与编码器
├── platform/      # Media3 引擎、PlayerView Surface 适配器
└── ui/            # PlayerUiState、ViewModel、Screen、控制组件

app/src/test/java/com/wyq/focuslearn/playback/
app/src/androidTest/java/com/wyq/focuslearn/playback/

app/src/main/java/com/wyq/focuslearn/navigation/
app/src/main/java/com/wyq/focuslearn/MainActivity.kt
```

不修改 `learning-library` 的 MediaStore、相册选择或权限领域规则；只消费其公开 `PlayableMedia`。

## 9. 风险与缓解

| 风险 | 影响 | 缓解方式 |
|---|---|---|
| Media3 与现有 Compose 版本发生传递依赖冲突 | 构建失败或 UI 版本漂移 | 只使用 `exoplayer` 与传统 `ui`；先运行依赖解析和构建基线；不引入 Media3 Compose 模块 |
| Player 实例随重组重复创建 | 多路音频、资源泄漏、进度跳回 | 由路由级所有者创建，使用明确 `release()`；页面只接收 Surface 插槽 |
| 横竖屏导致 Activity 重建 | 重复播放器或进度丢失 | 以 ViewModel／路由所有者保留状态；保存方向前值；配置变化测试 |
| URI 在进入页面后失效 | 黑屏或无限加载 | Media3 错误映射为可恢复状态；返回列表可刷新；不删除进度 |
| 频繁写 DataStore | 卡顿与存储抖动 | 播放中 5 秒节流；关键事件立即保存；只写实际变化 |
| 完成规则误判短视频 | 短视频刚开始就完成 | 30 秒内视频只使用 95% 规则，单元测试覆盖边界 |
| 后台模块需要重写播放器 | 延长后续开发 | 当前用领域端口隔离所有权；下一模块只迁移 engine owner，不改 UI 规则 |
| HyperOS 阻止 ADB 安装 | 仪器测试无法执行 | 保留手动安装路径与阻塞证据；不绕过用户安全设置 |

## 10. 验证命令

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

依赖与 Manifest 审计：

```bash
./gradlew :app:dependencies --configuration debugRuntimeClasspath
./gradlew :app:processDebugMainManifest
rg 'INTERNET|READ_MEDIA_IMAGES|MANAGE_EXTERNAL_STORAGE|service|receiver' \
  app/build/intermediates/merged_manifest -g 'AndroidManifest.xml'
```

## 11. 计划完成条件

- Spec 的 12 条成功标准逐项有自动测试、静态审计或真机结果。
- 播放规则只有一份领域实现，UI 与 Media3 适配器不重复判断。
- `learning-library → local-playback` 单向依赖不反转。
- 没有把 `background-playback` 的服务、媒体会话、通知或画中画提前混入。
- 生成新 APK、校验摘要和 `local-playback` 验收记录。
- 未完成真机或仪器验证时明确标注，不以构建成功代替运行成功。
