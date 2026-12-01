# Tasks：`learning-library`

> 状态：已确认，实施中（2026-11-11）
>
> 日期：2026-11-10
>
> Spec：[`../SPEC-learning-library.md`](../SPEC-learning-library.md)
>
> Plan：[`plan.md`](./plan.md)

## 执行规则

- 严格按依赖顺序执行；只有标注可并行的任务可以并行。
- 每完成一个任务，立即执行该任务的验证步骤并记录结果。
- 先写失败测试，再实现满足测试的最小代码。
- 任务实施中如需新增权限、第三方依赖、网络、写入媒体或修改模块边界，立即暂停并请求用户决定。
- 不在本清单中提前实现 `local-playback` 或 `background-playback`。
- 所有任务完成前，不把 Debug APK 描述为最终完成版本。

## 依赖概览

```text
T01 → T02 → T03
             ├──→ T04 → T05 ──┐
             └──→ T06 → T07 ──┼──→ T08 → T09 → T10 → T11 → T12 → T13 → T14
                               ┘
```

- `T04–T05`：权限链路。
- `T06–T07`：MediaStore 链路。
- 两条链路在 `T03` 完成后可并行，均完成后进入 `T08`。

---

## T01：建立 Gradle 与应用模块基线

- [x] 创建 Android 工程根配置、版本目录、Gradle Wrapper 和 `app` 模块构建配置。
- [x] 固定 JDK 17、Kotlin 2.4.21、AGP 9.4.1、Gradle 9.6.0、Compose BOM 2025.08.00（兼容 `compileSdk 36` 的稳定组合）。
- [x] 设置 `compileSdk 36`、`targetSdk 36`、`minSdk 33`。
- [x] 只使用稳定依赖版本，不使用动态版本号。

**依赖：** 无。

**验收：**

- `./gradlew projects` 可以识别 `:app`。
- Gradle Wrapper 能在当前机器上使用 JDK 17 启动。
- 版本目录中不存在 alpha、beta、RC 或 `+` 动态版本。

**验证：**

```bash
./gradlew --version
./gradlew projects
```

**文件：**

- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle/libs.versions.toml`
- `app/build.gradle.kts`
- Gradle Wrapper 生成文件组

## T02：建立可构建的 Compose 应用壳

- [x] 创建 Manifest、中文应用名称、`MainActivity` 和 Compose 主题。
- [x] 应用已确认的青绿色设计 token、中文系统字体、48 dp 核心触控尺寸。
- [x] Manifest 只声明 `READ_MEDIA_VIDEO` 与 `READ_MEDIA_VISUAL_USER_SELECTED`。
- [x] 创建基础空页面，不包含课程库业务逻辑。

**依赖：** T01。

**验收：**

- Debug APK 可以构建。
- 合并 Manifest 不包含照片、旧存储、全部文件或写入存储权限。
- Compose Preview 和应用启动均使用“专注学”主题。

**验证：**

```bash
./gradlew :app:assembleDebug
./gradlew :app:processDebugMainManifest
! rg 'READ_MEDIA_IMAGES|READ_EXTERNAL_STORAGE|MANAGE_EXTERNAL_STORAGE|WRITE_EXTERNAL_STORAGE' app/build/intermediates/merged_manifest -g 'AndroidManifest.xml'
```

**文件：**

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/wyq/focuslearn/MainActivity.kt`
- `app/src/main/java/com/wyq/focuslearn/design/FocusLearnTheme.kt`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/themes.xml`

## T03：定义课程库领域契约

- [x] 定义 `AlbumId`、`MediaId`、`VideoAccessScope`、`AlbumAvailability`。
- [x] 定义 `LearningAlbum`、`LearningVideo`、`PlayableMedia` 和刷新结果。
- [x] 定义 `LearningLibraryRepository` 接口。
- [x] 编写契约测试，确保 `PlayableMedia` 只使用 `content://` URI，不包含文件绝对路径。

**依赖：** T02。

**验收：**

- 领域代码不依赖 Compose、Activity、ContentResolver 或 DataStore。
- 类型与已确认 Spec 的领域契约一致。
- 非 `content://` URI 无法生成有效 `PlayableMedia`，或在边界处被拒绝。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*LibraryContractTest'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/domain/LibraryModels.kt`
- `app/src/main/java/com/wyq/focuslearn/library/domain/LearningLibraryRepository.kt`
- `app/src/test/java/com/wyq/focuslearn/library/domain/LibraryContractTest.kt`

## T04：实现视频权限状态适配器

- [x] 先编写权限状态映射测试。
- [x] 实现 Android 13 全部访问、Android 14+ 部分访问、拒绝和永久拒绝识别。
- [x] 权限检查每次读取系统真实状态，不永久缓存权限结果。
- [x] 将 Android 权限细节收敛在数据适配器内。

**依赖：** T03。可与 T06 并行。

**验收：**

- 5 种 `VideoAccessScope` 都有测试。
- 部分授权不会映射为“无视频”或普通拒绝。
- 不请求或检查照片权限。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*VideoPermission*'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/data/VideoPermissionSource.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/AndroidVideoPermissionSource.kt`
- `app/src/test/java/com/wyq/focuslearn/library/data/VideoPermissionEvaluatorTest.kt`

## T05：完成首次授权界面纵向切片

- [x] 实现首次权限说明、用户点击后请求权限、拒绝说明和前往设置操作。
- [x] 实现 App 回到前台时重新检查权限。
- [x] 实现部分授权的非阻断提示状态。
- [x] 编写 Compose 测试覆盖首次说明、拒绝和部分访问（已编译，真机执行归入 T14）。

**依赖：** T04。可与 T07 并行。

**验收：**

- 启动 App 不立即弹系统权限框，只有点击“继续”后请求。
- 永久拒绝时提供系统设置入口。
- 从设置返回后，当前页面能更新为最新权限状态。

**验证：**

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.ui.permission.PermissionScreenTest
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/ui/permission/PermissionUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/permission/PermissionViewModel.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/permission/PermissionScreen.kt`
- `app/src/main/java/com/wyq/focuslearn/MainActivity.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/ui/permission/PermissionScreenTest.kt`

## T06：实现 MediaStore 映射与分组规则

- [x] 先编写 Cursor 行到领域模型的映射测试。
- [x] 实现 bucket 分组、缺失名称回退、相册重名和稳定排序规则。
- [x] 使用媒体 `_ID` 构造 `content://` URI。
- [x] 对空 Cursor、缺失字段和非法数值做明确处理。

**依赖：** T03。可与 T04 并行。

**验收：**

- 同一 `BUCKET_ID` 的视频只生成一个相册分组。
- 无相册名称的视频进入“其他本地视频”。
- 排序结果在输入顺序变化时仍保持稳定。
- 领域模型中不存在绝对文件路径。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*MediaStoreMapperTest'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/data/MediaStoreRow.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/MediaStoreMapper.kt`
- `app/src/test/java/com/wyq/focuslearn/library/data/MediaStoreMapperTest.kt`

## T07：实现 Android MediaStore 数据源

- [x] 实现必要字段投影、后台查询和异常映射。
- [x] 查询 `MediaStore.Video.Media`，不访问 `DATA` 列。
- [x] 提供相册和指定相册视频的读取接口。
- [x] 为缩略图提供按需 `loadThumbnail()` 入口，不提前批量解码。

**依赖：** T06。可与 T05 并行。

**验收：**

- 查询只包含 Spec 允许的字段。
- 查询运行在注入的 IO 调度器上。
- `SecurityException`、空 Cursor 和 URI 失效均转换为领域错误。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*AndroidMediaStoreSourceTest'
./gradlew :app:lintDebug
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/data/MediaStoreSource.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/AndroidMediaStoreSource.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/ThumbnailSource.kt`
- `app/src/test/java/com/wyq/focuslearn/library/data/AndroidMediaStoreSourceTest.kt`

## T08：实现相册选择持久化与仓储合成

- [x] 先编写选择保存、追加、取消和不可用保留测试。
- [x] 使用 DataStore 保存 `bucketId`、最近展示名称和顺序。
- [x] 实现 `DefaultLearningLibraryRepository`，合并权限、MediaStore 和用户选择。
- [x] 输出可用、部分可用、空内容和可重试错误结果，加载状态由页面 ViewModel 管理。

**依赖：** T05、T07。

**验收：**

- 重启仓储后选择顺序仍保留。
- 未选择的相册不出现在已选课程流中。
- 已选相册暂时不可访问时保留配置并标记不可用。
- 权限拒绝不会清空已保存选择。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*AlbumSelection*' --tests '*LearningLibraryRepository*'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/data/AlbumSelectionStore.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/DataStoreAlbumSelectionStore.kt`
- `app/src/main/java/com/wyq/focuslearn/library/data/DefaultLearningLibraryRepository.kt`
- `app/src/test/java/com/wyq/focuslearn/library/data/AlbumSelectionStoreTest.kt`
- `app/src/test/java/com/wyq/focuslearn/library/data/LearningLibraryRepositoryTest.kt`

## T09：实现学习相册管理页

- [x] 实现候选相册列表、多选、取消、保存和主动刷新。
- [x] 实现加载、无本地视频、筛选无结果、部分授权和查询失败状态。
- [x] 大量相册使用惰性列表，核心操作触控区域至少 48 dp。
- [x] 编写 Compose 页面测试。

**依赖：** T08。

**验收：**

- 用户可以一次选择至少 2 个相册。
- 保存后返回首页，并显示成功反馈。
- 部分权限时仍展示可访问相册和增加授权入口。
- 长相册名称不造成横向溢出。

**验证：**

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.ui.albums.AlbumPickerScreenTest
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/ui/albums/AlbumPickerUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/albums/AlbumPickerViewModel.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/albums/AlbumPickerScreen.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/ui/albums/AlbumPickerScreenTest.kt`

## T10：实现已选课程首页

- [x] 按确认的方案 B 实现纵向课程分类列表。
- [x] 首页只展示已选分类，未选择娱乐相册不得出现。
- [x] 实现尚未选择学习相册、相册暂时不可用和部分可用状态。
- [x] 连接相册管理入口和分类入口。

**依赖：** T09。

**验收：**

- 首页只显示用户选择的分类。
- 重启 App 后首页结果保持一致。
- 分类当前无可访问视频时仍保留卡片并说明状态。
- UI 与已确认设计稿的层级、色彩和间距一致。

**验证：**

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.ui.home.CourseHomeScreenTest
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/ui/home/CourseHomeUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/home/CourseHomeViewModel.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/home/CourseHomeScreen.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/ui/home/CourseHomeScreenTest.kt`
- `app/src/main/java/com/wyq/focuslearn/MainActivity.kt`

## T11：实现分类视频列表

- [x] 展示缩略图、视频名称、时长和大小。
- [x] 按新增时间和媒体 ID 稳定排序。
- [x] 使用惰性列表并只加载可见项缩略图。
- [x] 覆盖空列表、长名称、URI 失效和刷新失败状态。

**依赖：** T10。

**验收：**

- 分类中的可访问视频完整展示。
- 超长名称最多显示 2 行，并保留完整无障碍描述。
- 单个缩略图失败不影响其他视频条目。
- 列表中不显示文件绝对路径。

**验证：**

```bash
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.ui.videos.VideoListScreenTest
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/library/ui/videos/VideoListUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/videos/VideoListViewModel.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/videos/VideoListScreen.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/videos/VideoThumbnail.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/ui/videos/VideoListScreenTest.kt`

## T12：接通 `PlayableMedia` 边界与应用导航

- [x] 点击视频时通过仓储获取 `PlayableMedia`。
- [x] 在播放器模块尚未实现前，用明确的占位确认页面展示媒体名称和 URI 类型，不尝试播放。
- [x] 完成权限页、首页、相册管理、视频列表之间的事件式导航。
- [x] 避免把导航事件存为可重放的页面状态。

**依赖：** T11。

**验收：**

- 点击有效视频能够生成 `content://` 类型的 `PlayableMedia`。
- 失效媒体显示可恢复错误，不进入占位页面。
- 返回栈符合“首页 → 分类 → 视频”的预期。
- 没有 Media3 或播放器实现进入本模块。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlayableMedia*'
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.LibraryNavigationTest
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/navigation/AppDestination.kt`
- `app/src/main/java/com/wyq/focuslearn/navigation/FocusLearnNavHost.kt`
- `app/src/main/java/com/wyq/focuslearn/library/ui/videos/PlayableMediaPreviewScreen.kt`
- `app/src/main/java/com/wyq/focuslearn/MainActivity.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/LibraryNavigationTest.kt`

## T13：补齐恢复能力、性能与无障碍测试

- [x] 覆盖运行中撤回权限、全部转部分、媒体移动和删除。
- [x] 验证 5000 条媒体记录的分组与排序不会阻塞 UI。
- [x] 检查按钮、图片、完整名称和状态提示的无障碍语义。
- [x] 检查减少动态效果设置和 48 dp 核心触控区域。

**依赖：** T12。

**验收：**

- 权限和媒体变化不导致崩溃或错误清空选择。
- 5000 条纯数据分组测试达到 Plan 中的性能要求。
- Compose 无障碍断言通过。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*Recovery*' --tests '*Performance*'
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.wyq.focuslearn.library.AccessibilityTest
```

**文件：**

- `app/src/test/java/com/wyq/focuslearn/library/LibraryRecoveryTest.kt`
- `app/src/test/java/com/wyq/focuslearn/library/LibraryPerformanceTest.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/library/AccessibilityTest.kt`
- 仅在测试发现问题时修改对应实现文件，修改前记录范围扩展

## T14：完整验证、生成 APK 与小米 14 验收记录

- [ ] 执行全部单元测试、仪器测试、Lint 和 Debug 构建。
- [x] 检查最终合并 Manifest 和依赖树。
- [x] 生成 Debug APK 和校验摘要。
- [ ] 在小米 14 上执行全部、部分、拒绝、永久拒绝权限矩阵。
- [ ] 验证 2 个学习相册、1 个娱乐相册，以及新增、移动、删除视频。
- [ ] 记录小米／HyperOS 的 MediaStore 相册映射差异。

> 2026-11-11：30 个 JVM 测试、Lint、Debug APK 和 Android 测试 APK 构建通过；小米 14 已连接，但 HyperOS 以 `INSTALL_FAILED_USER_RESTRICTED` 拒绝 ADB 安装，仪器测试显示 0 个实际执行。APK 已推送到手机 `Download/FocusLearn-v0.1-debug.apk`，待用户手动安装后继续真机矩阵。

**依赖：** T13。

**验收：**

- `learning-library` Spec 的 14 条成功标准逐项有结果。
- Debug APK 可安装并离线完成课程库核心流程。
- 未引入未经确认的权限、网络、第三方依赖或播放器代码。
- 真机无法完成的项目被明确标为待用户操作，不伪造通过结果。

**验证：**

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
adb devices
shasum -a 256 app/build/outputs/apk/debug/app-debug.apk
```

**文件：**

- `tasks/verification-learning-library.md`
- `tasks/xiaomi14-acceptance.md`
- `app/build/outputs/apk/debug/app-debug.apk`（构建产物，不提交源码）

---

## 最终完成定义

- [ ] T01–T14 全部完成并有验证记录。
- [ ] `SPEC-learning-library.md` 的成功标准全部通过或明确记录真机阻塞。
- [ ] `tasks/verification-learning-library.md` 记录自动验证结果。
- [ ] `tasks/xiaomi14-acceptance.md` 记录真实设备结果。
- [ ] Debug APK 的路径和 SHA-256 已交付。
- [ ] `local-playback` 和 `background-playback` 仍未实现，等待各自 Spec。
