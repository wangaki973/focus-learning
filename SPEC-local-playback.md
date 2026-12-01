# Spec：`local-playback` 本地课程播放器

> 状态：已确认（2026-11-11）
>
> 上游模块：`learning-library`（已实现）
>
> 后续模块：`background-playback`

## 1. 要解决的问题

`learning-library` 已经能够从用户选择的学习相册中输出稳定的 `PlayableMedia`，但当前点击视频只进入媒体就绪确认页。用户需要在「专注学」内部直接观看本地课程，并在下次打开时从上次位置继续。

本模块把确认页替换为真正的本地播放器，完成前台播放体验。后台声音、锁屏控制、系统通知、画中画和侧边收纳由后续 `background-playback` 模块实现，不在本模块提前混入。

## 2. 重要改变与影响

### 2.1 要改什么

- 引入 Android 官方 AndroidX Media3／ExoPlayer 作为本地视频播放引擎。
- 新增播放器页面、播放控制状态和本地进度存储。
- 点击视频后从课程列表进入播放器，不再进入媒体就绪确认页。

### 2.2 为什么

- Android 原生 `VideoView` 难以稳定覆盖倍速、精确跳转、错误恢复和后续媒体会话。
- Media3 是后续后台播放、锁屏控制和画中画可以继续复用的播放器基础，避免下一模块重写播放逻辑。

### 2.3 影响

- APK 体积会增加。
- 项目新增官方 AndroidX 播放依赖，但不新增网络权限、账号、服务器或付费服务。
- 当前媒体就绪确认页会被真实播放器替换。

### 2.4 替代方案

- 使用系统 `VideoView`：依赖更少，但倍速、恢复、媒体会话扩展和错误处理能力较弱，不建议。
- 调用手机外部播放器：开发量小，但会离开「专注学」，无法保证专注体验和统一保存进度，不采用。

## 3. 用户故事

- 作为用户，我点击一节课程后，希望直接在 App 内播放。
- 作为用户，我希望暂停、继续、拖动进度和前后跳转。
- 作为用户，我希望用 0.5～2.0 倍速学习。
- 作为用户，我希望横屏或全屏观看，并能自然返回课程列表。
- 作为用户，我中途退出后，希望下次从上次位置继续。
- 作为用户，我希望播放本地视频时完全离线，不上传任何数据。
- 作为用户，当视频被移动、删除或权限撤回时，希望看到可恢复提示，而不是 App 崩溃。

## 4. 功能范围

### 4.1 进入播放器

- 输入必须是 `learning-library` 输出的 `PlayableMedia`。
- 播放源必须是 `content://` URI。
- 播放前不读取或保存文件系统绝对路径。
- 同一时间只创建并持有一个前台播放器实例。

### 4.2 基础播放控制

- 播放／暂停。
- 可拖动进度条。
- 后退 10 秒、前进 10 秒。
- 展示当前位置与总时长。
- 播放结束后停在结束状态，可重新播放。
- 控制层在无操作后自动隐藏，点击画面重新显示。
- 无障碍服务开启时，控制层不得因短时自动隐藏导致无法操作。

### 4.3 倍速

- 提供：0.5x、0.75x、1.0x、1.25x、1.5x、2.0x。
- 默认 1.0x。
- 用户最后一次倍速保存在 App 本地，并作为下次播放默认值。

### 4.4 全屏与方向

- 竖屏进入播放器时先保持当前方向。
- 用户可主动切换全屏横屏，再次操作或返回时恢复。
- 系统返回键优先退出横屏全屏；已经是普通模式时才返回视频列表。
- 不强制所有视频自动横屏，避免竖屏课程被错误旋转。

### 4.5 播放进度

- 进度只保存在 App 本地，不写回视频文件。
- 至少保存：`mediaId`、最近 `contentUri`、播放位置、媒体时长、是否完成、更新时间。
- 播放位置变化时节流保存，页面暂停／退出时立即保存。
- 播放位置少于 5 秒时视为未开始。
- 到达总时长 95%，或距离结束不超过 30 秒时，标记为已完成。
- 已完成视频再次打开时默认从头播放；未完成视频从保存位置继续。
- 媒体失效时保留进度记录，但不阻止用户返回课程列表。

### 4.6 错误与恢复

- URI 已失效：提示“视频已移动、删除或暂时无法访问”，提供返回与刷新入口。
- 权限被撤回：停止播放并回到权限恢复流程。
- 解码失败：显示格式暂不支持，不影响其他视频。
- 读取过程中短暂失败：允许重试当前视频。
- 错误状态不得造成无限加载或黑屏无反馈。

## 5. 明确不做

- 后台声音持续播放。
- 通知栏、锁屏媒体控制和耳机按键媒体会话。
- 画中画、小窗和系统侧边收纳。
- 在线视频、投屏、下载、字幕下载或弹幕。
- 修改、移动或删除原视频。
- 云端同步播放进度。

上述前三项属于 `background-playback`，将在本模块稳定后单独编写 Spec、Plan 和 Tasks。

## 6. 领域与数据契约

```kotlin
data class PlaybackProgress(
    val mediaId: MediaId,
    val contentUri: String,
    val positionMs: Long,
    val durationMs: Long,
    val isCompleted: Boolean,
    val updatedAtEpochMs: Long,
)

interface PlaybackProgressRepository {
    fun observeProgress(mediaId: MediaId): Flow<PlaybackProgress?>
    suspend fun saveProgress(progress: PlaybackProgress)
    fun observeDefaultSpeed(): Flow<Float>
    suspend fun saveDefaultSpeed(speed: Float)
}
```

约束：

- 所有时间值不得为负数。
- 倍速只能取 Spec 中的固定集合。
- 数据层只保存播放进度和偏好，不持久化播放器对象。
- UI 依赖播放领域接口；Media3 适配器属于数据／平台实现层。

## 7. 页面状态

```kotlin
data class PlayerUiState(
    val title: String,
    val isPreparing: Boolean,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val speed: Float,
    val controlsVisible: Boolean,
    val isFullscreen: Boolean,
    val error: PlayerError?,
)
```

播放完成、错误提示和导航使用一次性事件或明确领域状态，不把导航动作保存为可重放页面状态。

## 8. 架构边界

```text
learning-library.PlayableMedia
              │
              ▼
local-playback UI → playback domain ← Media3 adapter
                         ▲
                         │
                 progress DataStore
```

- `learning-library` 不依赖播放器。
- `local-playback` 不扫描相册，也不申请新媒体权限。
- `background-playback` 后续复用本模块的播放器和状态，不复制播放规则。
- Media3 类型不进入 `learning-library` 的领域契约。

## 9. 测试策略

### 9.1 JVM 单元测试

- 恢复位置与从头播放规则。
- 95%／末尾 30 秒完成判定。
- 倍速白名单。
- 保存节流与退出立即保存。
- URI 失效、权限撤回和解码失败状态映射。

### 9.2 Android 仪器测试

- 播放器页面控制语义和 48 dp 触控区域。
- 进度条、倍速菜单和全屏返回优先级。
- 长视频名称不溢出。
- 恢复位置和完成后重播。

### 9.3 小米 14 真机

- 至少验证 MP4／H.264 本地课程。
- 验证暂停、拖动、前后 10 秒、6 档倍速、横屏全屏。
- 播放中锁屏或切换 App 时，本模块允许暂停；持续播放留给后续模块。
- 撤回视频权限、移动视频、删除视频时不崩溃。
- 断网播放正常。

## 10. 成功标准

1. 从课程视频列表点击后直接进入真实播放器。
2. 本地 `content://` 视频可播放，不需要网络。
3. 播放／暂停、拖动、前后 10 秒可用。
4. 6 档倍速可用，默认倍速跨播放保留。
5. 横屏全屏与返回优先级符合 Spec。
6. 未完成视频重新打开后从上次位置继续。
7. 已完成视频重新打开后从头播放。
8. 视频失效、权限撤回和格式失败均有可恢复界面。
9. 不新增网络、照片、全盘存储权限。
10. 不包含通知、后台服务、锁屏控制或画中画实现。
11. JVM 测试、Android 仪器测试、Lint 和 Debug 构建通过。
12. 小米 14 真机完成前台播放验收记录。

## 11. 待确认决策

确认本 Spec 即表示接受：

1. 使用 Android 官方 AndroidX Media3／ExoPlayer，而不是系统 `VideoView` 或外部播放器。
2. 本模块先完成前台真实播放；后台持续播放、锁屏控制、画中画和侧边收纳紧接着在 `background-playback` 模块实现。
3. 已完成视频再次打开时从头播放；未完成视频继续上次进度。
