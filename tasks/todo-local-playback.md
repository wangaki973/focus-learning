# Tasks：`local-playback`

> 状态：代码实现与交付候选完成；真机验收受 HyperOS 安装限制阻塞（2026-11-11）
>
> 日期：2026-11-11
>
> Spec：[`../SPEC-local-playback.md`](../SPEC-local-playback.md)
>
> Plan：[`plan-local-playback.md`](./plan-local-playback.md)

## 执行规则

- 严格按依赖顺序实施；只有依赖图标明的任务允许并行。
- 每项先编写能证明目标行为的失败测试，再完成最小实现。
- 每项结束立即运行目标测试；阶段性运行 Lint 和 Debug 构建。
- UI 只依赖播放领域状态和意图，不直接拥有进度规则或 DataStore。
- Media3 类型不得进入 `learning-library`、播放领域模型或页面状态。
- 如需新增 Spec 未确认的权限、网络能力、后台服务、媒体会话、通知或画中画，立即暂停并请求用户决定。
- 小米 14 的仪器测试若因 HyperOS 安装限制没有实际执行，必须记录为阻塞，不得以“构建成功”代替“测试通过”。

## 依赖概览

```text
LP01 → LP02
        ├──→ LP03 ──┐
        └──→ LP04 ──┼──→ LP05 → LP06 → LP07 → LP08 → LP09 → LP10 → LP11 → LP12
                    ┘
```

- `LP03`：进度存储链路。
- `LP04`：真实播放适配器链路。
- 两条链路均依赖领域契约，可分别完成；二者完成后进入播放状态闭环。

---

## LP01：建立 Media3 依赖基线

- [x] 在版本目录固定 Media3 `1.11.1`。
- [x] 只添加 `media3-exoplayer` 与 `media3-ui` 两个实现依赖。
- [x] 执行依赖解析，确认没有 HLS、DASH、MediaSession、网络客户端或动态版本。
- [x] 记录引入前后的 Debug APK 大小，作为后续验收基线。

> LP01 结果：Debug APK 从 30,800,736 bytes 增至 38,007,686 bytes。Media3 传递 Manifest 默认声明的 `ACCESS_NETWORK_STATE` 与 `WAKE_LOCK` 已在 App Manifest 显式移除；未引入 HLS、DASH、MediaSession 或网络客户端。

**依赖：** 无。

**验收：**

- 工程仍可编译，现有 30 个 JVM 测试不回归。
- Media3 所有模块版本一致。
- Manifest 不新增权限、Service、Receiver 或 Provider。

**验证：**

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
./gradlew :app:dependencies --configuration debugRuntimeClasspath
./gradlew :app:processDebugMainManifest
```

**文件：**

- `gradle/libs.versions.toml`
- `app/build.gradle.kts`

## LP02：定义播放领域契约与纯规则

- [x] 先编写恢复位置、完成判定、跳转边界和倍速白名单测试。
- [x] 定义 `PlaybackProgress`、`PlaybackSnapshot`、`PlayerError` 和播放阶段。
- [x] 定义 `PlaybackController` 与 `PlaybackProgressRepository` 端口。
- [x] 实现唯一的 `PlaybackRules`，不在 UI 或 Media3 适配器中重复判断。

**依赖：** LP01。

**验收：**

- 无记录、少于 5 秒、已完成、URI 变化和正常恢复均有测试。
- 30 秒以内视频不会因“剩余 30 秒”规则在开头被判定完成。
- 前后 10 秒跳转不会越过 0 或总时长。
- 非 6 档白名单倍速被领域边界拒绝。
- `playback/domain` 不依赖 Android、Compose、Media3 或 DataStore。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlaybackRulesTest' --tests '*PlaybackContractTest'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/domain/PlaybackModels.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/domain/PlaybackContracts.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/domain/PlaybackRules.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/domain/PlaybackRulesTest.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/domain/PlaybackContractTest.kt`

## LP03：实现播放进度与默认倍速存储

- [x] 先编写进度编码、损坏记录、重复记录和默认倍速测试。
- [x] 实现独立 `playback_progress` DataStore，不修改 `album_selection`。
- [x] 保存媒体 ID、最近 URI、位置、时长、完成状态与更新时间。
- [x] 保存并恢复最后使用的合法倍速；非法存量值回退到 1.0x。

**依赖：** LP02。可与 LP04 并行。

**验收：**

- 重建存储适配器后，未完成进度和默认倍速仍可恢复。
- 单条损坏数据被忽略，不影响其他视频。
- 同一媒体只保留最新记录。
- 数据层不保存播放器对象、文件绝对路径或相册信息。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlaybackProgress*'
./gradlew :app:compileDebugAndroidTestKotlin
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/data/PlaybackProgressCodec.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/data/DataStorePlaybackProgressRepository.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/data/PlaybackProgressCodecTest.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/data/PlaybackProgressRepositoryTest.kt`

## LP04：实现 Media3 播放引擎适配器

- [x] 先编写 Media3 状态和异常到领域状态的映射测试。
- [x] 实现单实例 `Media3PlaybackEngine`，支持准备、播放、暂停、跳转、倍速、重试和释放。
- [x] 使用 `MediaItem.fromUri(contentUri)`，拒绝非 `content://` 输入。
- [x] 实现路由级保留的 Session Owner，使配置变化不重复创建播放器。
- [x] 释放后停止位置采样和状态发射。

**依赖：** LP02。可与 LP03 并行。

**验收：**

- ViewModel 所见类型只有 `PlaybackController` 和 `PlaybackSnapshot`。
- 权限／URI 失效、格式不支持和一般读取失败映射到不同领域错误。
- 位置采样不阻塞主线程，不在释放后继续运行。
- 没有 MediaSession、Service、通知或后台唤醒实现。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*Media3Playback*'
./gradlew :app:assembleDebug
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/platform/Media3ErrorMapper.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/platform/Media3PlaybackEngine.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/platform/PlaybackSessionOwnerViewModel.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/platform/Media3ErrorMapperTest.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/platform/Media3PlaybackEngineContractTest.kt`

## LP05：实现播放 ViewModel 初始化与控制闭环

- [x] 先用假播放器和假进度仓储编写 ViewModel 测试。
- [x] 输入 `PlayableMedia` 后按规则计算起始位置和默认倍速并准备播放器。
- [x] 实现播放／暂停、前后 10 秒、拖动、倍速、重新播放与重试意图。
- [x] 将播放器快照映射为不可变 `PlayerUiState`。
- [x] 使用 Channel／事件流处理返回与恢复权限等一次性事件。

**依赖：** LP03、LP04。

**验收：**

- 未完成视频恢复，已完成视频从头，URI 变化从头。
- 拖动期间 UI 使用用户位置，结束拖动后才提交跳转。
- 非法倍速不会到达播放器。
- 导航事件不存入可重放 StateFlow。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlayerViewModelTest'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerViewModel.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/ui/FakePlaybackController.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/ui/PlayerViewModelTest.kt`

## LP06：实现视频画面与播放器基础页面

- [x] 先编写加载、已就绪、暂停和完成状态的 Compose 测试。
- [x] 使用 `PlayerView` 提供视频 Surface，关闭 Media3 默认控制器。
- [x] 实现黑色沉浸画面、课程标题、基础播放／暂停和加载反馈。
- [x] 页面只接收状态、意图和 `videoSurface` 插槽，不直接创建 ExoPlayer。

**依赖：** LP05。

**验收：**

- Surface 适配器可替换，不进入领域或 ViewModel。
- 加载时有反馈，完成时提供重新播放。
- 页面不展示完整 URI、文件路径或调试信息。
- 核心可点击区域至少 48 dp。

**验证：**

```bash
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew :app:lintDebug
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/platform/Media3VideoSurface.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerScreen.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerControls.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/ui/PlayerScreenTest.kt`

## LP07：补齐进度条、跳转和 6 档倍速交互

- [x] 为进度拖动、前后 10 秒和倍速菜单编写 Compose 与 ViewModel 测试。
- [x] 展示当前位置和总时长，未知总时长时使用明确占位。
- [x] 拖动时不被播放器位置采样抢回。
- [x] 实现 0.5x、0.75x、1.0x、1.25x、1.5x、2.0x 选择。
- [x] 长标题最多 2 行，并提供完整无障碍描述。

**依赖：** LP06。

**验收：**

- 10 秒跳转结果符合领域裁剪规则。
- 当前倍速有明确选中状态，保存成功后后续视频复用。
- Slider、按钮和倍速选项有可读中文语义。
- 横向空间不足时不发生布局溢出。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlayerViewModelTest'
./gradlew :app:compileDebugAndroidTestKotlin
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerControls.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlaybackSpeedSelector.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/ui/PlayerViewModelTest.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/ui/PlayerScreenTest.kt`

## LP08：实现节流保存与生命周期立即保存

- [x] 先编写 5 秒节流、暂停、拖动结束、完成、后台和退出保存测试。
- [x] 实现播放中最多每 5 秒写一次的进度协调器。
- [x] 仅在数据实际变化时写入，关键事件绕过节流立即保存。
- [x] App 进入后台或锁屏时暂停并保存；回到前台不自动继续播放。
- [x] 页面关闭前完成最终保存，再释放播放器。

**依赖：** LP07。

**验收：**

- 频繁位置更新不会逐帧写 DataStore。
- 暂停或退出发生在节流窗口内时，最终位置仍被保存。
- 播放结束保存完成状态。
- 本模块在后台不继续播放，符合模块边界。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*PlaybackProgressCoordinatorTest' --tests '*PlayerLifecycleTest'
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/domain/PlaybackProgressCoordinator.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerViewModel.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/domain/PlaybackProgressCoordinatorTest.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/ui/PlayerLifecycleTest.kt`

## LP09：接通播放器导航与横屏全屏

- [x] 视频列表的 `PlayableMedia` 事件直接进入播放器，不再进入确认页。
- [x] 实现普通／全屏状态切换，并记录进入前的方向设置。
- [x] 横屏全屏时系统返回键先退出全屏，普通模式时才返回列表。
- [x] 配置变化后复用路由级 Session Owner，避免重复音频和进度回退。
- [x] 完成“首页 → 分类 → 播放器 → 返回”导航测试。

**依赖：** LP08。

**验收：**

- 同一播放器路由只有一个 Media3 实例。
- 退出全屏后恢复原方向，不永久锁定整个 App。
- 返回列表后播放器释放且不再发声。
- 当前 `PlayableMediaPreviewScreen` 不再位于主导航路径，可保留为调试组件或安全移除。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*Fullscreen*'
./gradlew :app:compileDebugAndroidTestKotlin
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/platform/FullscreenController.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerRoute.kt`
- `app/src/main/java/com/wyq/focuslearn/navigation/AppDestination.kt`
- `app/src/main/java/com/wyq/focuslearn/navigation/FocusLearnNavHost.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/PlayerNavigationTest.kt`

## LP10：完成播放错误与权限恢复界面

- [x] 先覆盖 URI 失效、权限撤回、格式不支持和一般读取失败测试。
- [x] URI 失效提供返回课程列表与刷新提示。
- [x] 权限撤回停止播放，并触发应用现有权限恢复流程。
- [x] 格式不支持明确说明当前视频无法解码，不影响其他视频。
- [x] 一般读取失败提供重试，不出现无限加载或黑屏。

**依赖：** LP09。

**验收：**

- 4 类失败不会崩溃，也不会删除进度记录或相册选择。
- 权限恢复复用 `learning-library` 的公开权限状态，不重复实现权限判断。
- 错误文案不泄漏 URI、异常堆栈或文件路径。

**验证：**

```bash
./gradlew :app:testDebugUnitTest --tests '*Media3ErrorMapperTest' --tests '*PlayerViewModelTest'
./gradlew :app:compileDebugAndroidTestKotlin
```

**文件：**

- `app/src/main/java/com/wyq/focuslearn/playback/platform/Media3ErrorMapper.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerUiState.kt`
- `app/src/main/java/com/wyq/focuslearn/playback/ui/PlayerScreen.kt`
- `app/src/test/java/com/wyq/focuslearn/playback/platform/Media3ErrorMapperTest.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/ui/PlayerErrorScreenTest.kt`

## LP11：补齐无障碍、资源释放与回归测试

- [x] 检查播放按钮、跳转、进度条、倍速、全屏和错误操作的无障碍语义。
- [x] 检查触控探索开启时控制层不会自动隐藏。
- [ ] 验证多次进入／退出播放器不会积累 Player 实例、协程或 Surface。
- [ ] 回归课程库权限、相册选择、首页和视频列表测试。
- [x] 检查减少动态效果设置；不引入阻碍操作的强制动画。

> LP11 结果：无障碍与 10 次资源释放测试代码均已编译，57 个 JVM 回归测试全部通过；由于 HyperOS 拒绝 ADB 安装，资源释放与课程库 Android 仪器测试尚未在真机执行。

**依赖：** LP10。

**验收：**

- 核心触控区域至少 48 dp，TalkBack 可读出用途和完整标题。
- 连续进入／退出 10 次后只存在当前路由实例。
- 现有 30 个 JVM 测试和课程库 Android 测试不回归。
- Manifest 仍没有网络、照片、全盘存储或后台服务权限。

**验证：**

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew :app:lintDebug
```

**文件：**

- `app/src/androidTest/java/com/wyq/focuslearn/playback/PlayerAccessibilityTest.kt`
- `app/src/androidTest/java/com/wyq/focuslearn/playback/PlayerResourceLifecycleTest.kt`
- 仅在测试发现问题时修改对应实现文件；扩大范围前先更新任务记录

## LP12：完整验证、生成 APK 与小米 14 验收记录

- [ ] 执行全部 JVM 测试、Android 仪器测试、Lint 和 Debug 构建。
- [x] 审计最终 Manifest 与依赖树，确认模块边界未漂移。
- [x] 生成新 Debug APK、文件大小和 SHA-256。
- [ ] 在小米 14 验证 MP4／H.264 播放、拖动、前后 10 秒和 6 档倍速。
- [ ] 验证横屏全屏、返回优先级、进度恢复、完成后重播和后台暂停。
- [ ] 验证权限撤回、视频移动／删除和断网场景。

> LP12 当前结果：57 个 JVM 测试、Android 测试代码编译、Lint 和 Debug 构建通过。`connectedDebugAndroidTest` 在安装阶段返回 `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user`，没有实际执行真机测试。最终 APK 已推送到小米 14 的 `/sdcard/Download/FocusLearn-v0.2-debug.apk`，待用户手动安装后继续验收。

**依赖：** LP11。

**验收：**

- `local-playback` Spec 的 12 条成功标准逐项有结果。
- APK 能在小米 14 上离线完成前台课程播放。
- 切换 App 或锁屏时本阶段会暂停，不虚假宣称已经支持后台播放。
- 未引入通知、MediaSession、前台服务或画中画代码。
- 真机安装或仪器测试若被 HyperOS 阻塞，记录准确错误与待用户操作。

**验证：**

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

**文件：**

- `tasks/todo-local-playback.md`
- `交付/local-playback-验收记录.md`
- `交付/专注学-v0.2-debug.apk`
