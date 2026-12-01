# Spec：专注学 v0.1／本地课程库（`learning-library`）

> 状态：已确认（2026-11-10；实施时将 AndroidX 调整为兼容 compileSdk 36 的稳定组合）
>
> 日期：2026-11-10
>
> 上游依据：[`CAPABILITY_MAP.md`](./CAPABILITY_MAP.md)、[`设计/v0.1-专注学/需求总结.md`](./设计/v0.1-专注学/需求总结.md)

## 1. 假设

1. 首期目标设备为小米 14，运行 Android 13 或更高版本；v0.1 不支持 Android 12 及更早版本，以确保只申请粒度明确的视频读取权限。
2. App 只读取手机本地媒体库中的视频，不读取照片，不访问网络，不修改原视频。
3. Android 媒体库中的一个视频分组（bucket）对应首页的一个候选课程分类。
4. 小米云端相册、系统私有相册或纯虚拟分类若未暴露给 Android MediaStore，不属于 v0.1 的保证范围。
5. 用户可能授予全部视频访问、部分视频访问或拒绝访问，三种情况都必须有明确界面状态。
6. 本模块只负责发现、选择和展示本地学习视频，不负责视频解码、播放、播放进度和画中画。
7. Android 包名暂定为 `com.wyq.focuslearn`，仅作为内部标识，不影响 App 中文名称“专注学”。

若以上假设改变，必须先更新本 Spec，再调整实现。

## 2. Objective

### 2.1 要解决的问题

用户需要绕开包含娱乐内容的系统相册，通过一个独立入口只查看自己指定的多个学习视频相册。

### 2.2 模块目标

构建一个可独立验收的本地课程库模块，使用户能够：

1. 理解并授权 App 读取本地视频。
2. 查看 Android 允许访问的本地视频相册。
3. 勾选多个相册作为学习分类。
4. 在首页只看到已选择的学习分类。
5. 进入分类后查看可访问的视频列表。
6. 在权限、文件或相册状态变化后获得准确、可恢复的反馈。

### 2.3 用户故事

- 作为用户，我希望只授予视频权限，而不是让 App 读取照片。
- 作为用户，我希望从多个本地相册中勾选学习相册，娱乐相册默认不显示。
- 作为用户，我希望以后打开 App 时仍保留我的学习相册选择。
- 作为用户，我希望相册新增本地视频后，App 可以自动看到它。
- 作为用户，我希望部分授权或权限被撤回时，App 不崩溃，也不把无权访问误报为视频被删除。

### 2.4 模块输入与输出

**输入：**

- Android 运行时视频权限状态。
- Android MediaStore 中当前可访问的视频记录。
- 用户选择的学习相册标识。
- App 回到前台、用户主动刷新或媒体库变化事件。

**输出：**

- 明确的权限状态：未请求、全部访问、部分访问、拒绝、永久拒绝。
- 候选本地视频相册列表。
- 已选学习分类列表。
- 每个分类下可访问的视频条目列表。
- 加载、空内容、部分可用和错误等界面状态。
- 提供给后续 `local-playback` 模块的稳定媒体条目契约。

## 3. 功能需求

### 3.1 首次授权

- 首次进入时先展示权限用途说明，不在 App 启动瞬间直接弹出系统授权框。
- 只有用户点击“继续”后，才请求 Android 视频权限。
- Android 13 及以上只请求 `READ_MEDIA_VIDEO`。
- Android 14 及以上同时适配系统的“仅选择部分照片和视频”授权结果，但选择界面只允许视频。
- 不声明或请求 `READ_MEDIA_IMAGES`、`MANAGE_EXTERNAL_STORAGE` 和写入媒体权限。
- 用户拒绝后仍可留在 App；再次操作时根据系统状态决定重新请求或引导前往应用设置。

### 3.2 权限状态判断

- App 每次回到前台时重新读取系统权限，不把权限结果永久缓存为事实来源。
- 必须区分：全部视频访问、部分视频访问、拒绝、永久拒绝。
- 部分访问时，只展示系统允许读取的视频，并显示“当前只能访问部分视频”的非阻断提示。
- 权限被撤回时，保留用户之前选择的相册配置，但不展示无权访问的视频。
- 禁止把“没有访问权限”解释成“相册为空”。

### 3.3 MediaStore 查询与相册分组

- 从 `MediaStore.Video.Media` 查询当前可访问的本地视频。
- 至少读取以下字段：
  - `_ID`
  - `DISPLAY_NAME`
  - `DURATION`
  - `SIZE`
  - `DATE_ADDED`
  - `BUCKET_ID`
  - `BUCKET_DISPLAY_NAME`
- 通过媒体 `_ID` 构造 `content://` URI，不读取或保存原始文件系统路径。
- 使用 `BUCKET_ID` 作为相册分组主标识，`BUCKET_DISPLAY_NAME` 作为展示名称。
- 相册重名时，在相册管理页以视频数量和必要的可读辅助信息区分；首页仍保持简洁。
- 无 `BUCKET_DISPLAY_NAME` 的视频统一进入“其他本地视频”，但默认不自动选为学习分类。
- 查询和缩略图加载不得阻塞主线程。

### 3.4 学习相册选择

- 相册管理页展示所有当前可访问的候选视频相册及可访问视频数量。
- 支持多选和取消选择。
- 保存后将已选相册展示在首页。
- 未被选择的相册不得出现在首页，即使其中包含本地视频。
- 用户选择持久化存储在 App 本地，不写回系统相册。
- 持久化内容至少包含：`bucketId`、最近展示名称和用户排序位置。
- v0.1 不提供拖动排序；首次保存时按用户选择顺序展示，后续新增选择追加到末尾。

### 3.5 课程分类首页

- 首页只展示已选择且当前可访问的学习分类。
- 每个分类展示：相册名称、可访问视频数量和状态。
- 播放进度属于 `local-playback` 模块；在该模块尚未实现时，课程卡片不得伪造进度。
- 已选相册当前无可访问视频时，保留分类并显示“暂无可访问视频”，而不是静默删除。
- 单个相册不可用时，其他相册仍正常展示。
- 全部已选相册均不可用时，展示部分可用或恢复提示，不退回首次使用状态。

### 3.6 分类视频列表

- 点击课程分类进入该分类的视频列表。
- 默认按 `DATE_ADDED` 从新到旧排序；时间相同则按媒体 `_ID` 从大到小稳定排序。
- 每个条目展示：缩略图、视频名称、时长和文件大小。
- 超长名称最多显示 2 行，完整名称通过无障碍描述可读取。
- 视频数量较多时使用惰性列表，只加载可见区域缩略图。
- 点击视频时向后续 `local-playback` 模块输出 `PlayableMedia`，本模块不直接实现播放。

### 3.7 刷新与媒体变化

- App 冷启动和从后台回到前台时重新核对权限与媒体库。
- 用户可以在相册管理页主动刷新。
- 所选相册新增可访问视频后，刷新完成即可展示。
- 视频被移动到其他相册时，按新的 `BUCKET_ID` 归类。
- 视频被删除或失去访问权限后，从当前可见列表移除，但不删除用户的相册选择配置。
- 查询失败时保留最近一次成功的分类配置，并显示可重试错误状态。

## 4. 领域契约

### 4.1 核心类型

```kotlin
@JvmInline
value class AlbumId(val value: Long)

@JvmInline
value class MediaId(val value: Long)

enum class VideoAccessScope {
    NOT_REQUESTED,
    FULL,
    PARTIAL,
    DENIED,
    PERMANENTLY_DENIED,
}

data class LearningAlbum(
    val id: AlbumId,
    val displayName: String,
    val accessibleVideoCount: Int,
    val isSelected: Boolean,
    val availability: AlbumAvailability,
)

data class LearningVideo(
    val id: MediaId,
    val albumId: AlbumId,
    val contentUri: String,
    val displayName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedEpochSeconds: Long,
)

data class PlayableMedia(
    val mediaId: MediaId,
    val contentUri: String,
    val displayName: String,
    val durationMs: Long,
)
```

### 4.2 对外接口

```kotlin
interface LearningLibraryRepository {
    fun observeAccessScope(): Flow<VideoAccessScope>
    fun observeSelectedAlbums(): Flow<List<LearningAlbum>>
    fun observeVideos(albumId: AlbumId): Flow<List<LearningVideo>>
    suspend fun refresh(): RefreshResult
    suspend fun saveSelection(albumIds: List<AlbumId>)
    suspend fun getPlayableMedia(mediaId: MediaId): PlayableMedia?
}
```

`local-playback` 只能通过 `PlayableMedia` 使用本模块的数据，不得直接查询 MediaStore 或读取本模块内部存储。

## 5. Tech Stack

| 项目 | 版本／选择 | 用途 |
|---|---|---|
| Android SDK | `compileSdk 36`、`targetSdk 36`、`minSdk 33` | 目标小米 14；只使用 Android 13 及以上的视频读取权限 |
| JDK | 17 | 本机已安装，满足 Android 构建要求 |
| Kotlin | 2.4.21 | 当前稳定版；使用 Kotlin/JVM 与 Compose Compiler Gradle 插件 |
| Android Gradle Plugin | 9.4.1 | Android 官方当前稳定版 |
| Gradle Wrapper | 9.6.0 | 满足 AGP 9.4 的最低要求 |
| Jetpack Compose BOM | 2025.08.00 | 与 `compileSdk 36` 兼容的稳定依赖组合 |
| Material 3 | 由 Compose BOM 管理 | 实现确认后的移动端设计系统 |
| Activity Compose | 1.10.1 | 单 Activity Compose 入口 |
| Lifecycle | 2.9.1 | ViewModel、生命周期感知状态收集 |
| DataStore Preferences | 1.2.1 | 保存已选择相册及顺序 |
| Android MediaStore | 平台 API 36 | 查询本地视频和相册分组 |

约束：只使用稳定版本，不使用 alpha、beta、RC 或动态版本号。

## 6. Commands

项目建立后必须提供 Gradle Wrapper，并支持以下命令：

```bash
# 构建 Debug APK
./gradlew :app:assembleDebug

# 运行 JVM 单元测试
./gradlew :app:testDebugUnitTest

# 运行 Android 设备测试
./gradlew :app:connectedDebugAndroidTest

# 运行 Android Lint
./gradlew :app:lintDebug

# 安装到已连接的小米 14
./gradlew :app:installDebug

# 查看已连接设备（本机 adb 未加入 PATH）
adb devices
```

## 7. Project Structure

```text
专注学/
├── CAPABILITY_MAP.md
├── SPEC-learning-library.md
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   └── java/com/wyq/focuslearn/
│       │       ├── MainActivity.kt
│       │       ├── design/
│       │       │   └── FocusLearnTheme.kt
│       │       └── library/
│       │           ├── domain/
│       │           │   ├── LibraryModels.kt
│       │           │   └── LearningLibraryRepository.kt
│       │           ├── data/
│       │           │   ├── AndroidMediaStoreSource.kt
│       │           │   ├── AlbumSelectionStore.kt
│       │           │   └── DefaultLearningLibraryRepository.kt
│       │           └── ui/
│       │               ├── permission/
│       │               ├── albums/
│       │               └── videos/
│       ├── test/java/com/wyq/focuslearn/library/
│       └── androidTest/java/com/wyq/focuslearn/library/
└── 设计/v0.1-专注学/
```

职责约束：

- `ui` 只负责展示状态和发送用户意图。
- `domain` 定义唯一的业务类型、规则和仓储接口。
- `data` 适配 Android MediaStore、权限和 DataStore。
- `MainActivity` 只负责应用入口和页面导航，不承载相册业务规则。

## 8. Code Style

### 8.1 约定

- Kotlin 官方代码风格，4 空格缩进。
- 类型使用 `UpperCamelCase`，函数和属性使用 `lowerCamelCase`。
- Compose 页面以 `Screen` 结尾，可复用展示组件以具体业务名称命名。
- 状态使用不可变 `data class` 和密封类型；不得向 UI 暴露 `MutableStateFlow`。
- `suspend` 查询运行在注入的 IO 调度器上，禁止硬编码全局调度器。
- 新增或修改的代码注释使用中文，只解释原因和边界，不复述代码。
- 不创建含义模糊的 `utils`、`helpers` 或 `common` 目录。

### 8.2 示例

```kotlin
data class AlbumPickerUiState(
    val accessScope: VideoAccessScope,
    val albums: List<LearningAlbum>,
    val isRefreshing: Boolean,
    val message: LibraryMessage?,
)

class ObserveAlbumPicker(
    private val repository: LearningLibraryRepository,
) {
    operator fun invoke(): Flow<AlbumPickerUiState> = combine(
        repository.observeAccessScope(),
        repository.observeSelectedAlbums(),
    ) { accessScope, albums ->
        AlbumPickerUiState(
            accessScope = accessScope,
            albums = albums,
            isRefreshing = false,
            message = null,
        )
    }
}
```

## 9. Testing Strategy

### 9.1 JVM 单元测试

覆盖纯业务规则，不依赖真实 Android 媒体库：

- 权限状态到 UI 状态的映射。
- 全部访问、部分访问和拒绝访问的差异。
- 相册分组、重名处理和稳定排序。
- 保存、追加和取消相册选择。
- 已选相册暂时不可用时保留配置。
- 视频排序规则。
- MediaStore 异常时保留最近配置并输出可重试错误。

### 9.2 Android 仪器测试

- Compose 首次授权说明页面。
- 加载、空状态、部分权限横幅、单相册不可用和错误重试页面。
- 相册多选保存后，只显示已选分类。
- 长相册名称和长视频名称不造成布局溢出。
- 无障碍语义包含按钮用途、完整视频名称和状态说明。

### 9.3 小米 14 真机验收

- 分别验证：全部视频访问、仅部分视频访问、拒绝和系统设置中撤回权限。
- 验证至少 2 个真实学习相册和 1 个娱乐相册。
- 验证系统相册新增、移动和删除视频后的刷新结果。
- 记录小米自建相册、下载相册、云端相册分别是否能映射到 MediaStore bucket。
- 断网验证全部核心流程。

### 9.4 性能与稳定性

- 在小米 14、最多 5000 个可访问视频的测试数据下，首次扫描在 3 秒内进入可交互状态；超过 3 秒必须持续显示加载状态，超过 8 秒显示长时间提示。
- MediaStore 查询不在主线程运行。
- 列表滚动不一次性解码全部缩略图。
- 权限被撤回或媒体记录失效时不得崩溃。

## 10. Boundaries

### 10.1 Always do

- 每次回到前台时重新检查视频权限。
- 所有媒体访问通过 `ContentResolver` 和 `content://` URI。
- MediaStore 查询运行在后台线程。
- 对空 Cursor、缺失字段、失效 URI 和 `SecurityException` 做明确处理。
- 只展示用户选择的学习相册。
- 运行单元测试、仪器测试、Lint 和构建检查后再交付。

### 10.2 Ask first

- 降低或提高 `minSdk`、`targetSdk`、`compileSdk`。
- 新增 AndroidX 之外的第三方依赖。
- 增加网络、账号、云同步或分析统计。
- 改为复制视频到 App 私有空间。
- 增加写入、移动、重命名或删除原视频的能力。
- 请求照片、全部文件或其他新系统权限。
- 把概念模块拆成多个 Gradle 模块。

### 10.3 Never do

- 请求 `MANAGE_EXTERNAL_STORAGE`。
- 请求 `READ_MEDIA_IMAGES`。
- 保存或依赖原始文件系统绝对路径。
- 上传视频、缩略图、文件名或相册名称。
- 修改、移动或删除系统媒体库中的原视频。
- 将权限拒绝或部分授权误判为用户没有视频。
- 让 `local-playback` 绕过仓储契约直接访问本模块内部数据源。
- 为了通过测试而删除或跳过失败测试。

## 11. Success Criteria

以下条件全部满足，`learning-library` 才算完成：

1. 首次打开先展示权限用途说明，用户点击后才出现系统视频权限请求。
2. Manifest 不包含 `READ_MEDIA_IMAGES` 或 `MANAGE_EXTERNAL_STORAGE`。
3. 授予全部访问后，可以读取并展示小米 14 上至少 2 个真实本地视频相册。
4. 用户可以勾选多个学习相册；重启 App 后选择仍保留。
5. 首页只显示已选学习相册，不显示未选择的娱乐相册。
6. 进入分类后，视频按新增时间稳定排序，并展示名称、时长、大小和缩略图。
7. Android 部分视频授权时，只展示可访问内容并显示部分授权提示，不崩溃、不显示错误空态。
8. 权限被撤回后回到 App，界面在本次前台周期内更新为正确权限状态。
9. 已选相册中的视频新增、移动或删除后，主动刷新可以得到正确结果。
10. 单个相册不可用时，其他已选相册仍可使用，原相册选择配置不被删除。
11. 点击视频能够生成完整 `PlayableMedia`，但本模块不包含任何播放器实现。
12. 断网时本模块全部功能正常。
13. JVM 单元测试、Android 仪器测试、Lint 和 Debug 构建全部通过。
14. 小米 14 真机验收记录包含全部、部分、拒绝和撤回权限 4 种结果。

## 12. Open Questions

以下问题不阻止编写 Plan，但必须在实现或真机验收阶段得到记录：

1. 小米 14 当前 HyperOS 版本中，用户已有的多个学习相册是否全部映射为独立 `BUCKET_ID`。
2. 云端但未完整下载到本机的视频是否会以可播放媒体记录出现；v0.1 默认不保证支持。
3. 小米系统是否为部分授权提供与原生 Android 完全一致的文案和入口；实现只依赖权限结果，不依赖系统文案。

## 13. 官方依据

- [Android MediaStore 的 `BUCKET_ID` 与 `BUCKET_DISPLAY_NAME`](https://developer.android.com/reference/android/provider/MediaStore.MediaColumns)
- [Android 14 及以上的部分照片和视频访问](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)
- [Android 16 权限行为变化](https://developer.android.com/about/versions/16/behavior-changes-16)
- [Compose BOM](https://developer.android.com/develop/ui/compose/bom)
- [Android Gradle Plugin 版本兼容关系](https://developer.android.com/build/releases/about-agp)
- [AndroidX 稳定版本](https://developer.android.com/jetpack/androidx/versions/stable-channel)
- [Kotlin 稳定版本](https://kotlinlang.org/docs/releases.html)
