# 专注学 v0.2：`local-playback` 验收记录

日期：2026-11-11

## 交付物

- APK：`专注学-v0.2-debug.apk`
- 包名：`com.wyq.focuslearn`
- 版本：`0.2`（`versionCode = 2`）
- 最低系统：Android 13（API 33）
- APK 大小：38,204,281 bytes
- SHA-256：`aa81062bb61b4d436a41e5ddfdbe24130ceefe480c456c68ecb8f90c0f63ed1c`
- 手机副本：`/sdcard/Download/FocusLearn-v0.2-debug.apk`

## 本次完成范围

- 从课程视频列表直接进入 App 内播放器。
- 支持播放／暂停、拖动、前后 10 秒、当前位置与总时长。
- 支持 0.5x、0.75x、1.0x、1.25x、1.5x、2.0x 六档倍速，并保留默认倍速。
- 支持手动横屏全屏与返回键优先退出全屏。
- 本地保存未完成视频进度；已完成视频再次打开时从头播放。
- 对权限撤回、视频失效、格式不支持和一般读取失败提供不同恢复操作。
- 切换 App 或锁屏时暂停并保存。本阶段不包含后台持续播放、锁屏控制、通知、画中画或侧边收纳。

## 自动验证结果

| 项目 | 结果 | 说明 |
|---|---|---|
| JVM 单元测试 | 通过 | 57 个测试，0 失败、0 错误、0 跳过 |
| Android 测试代码编译 | 通过 | 播放器页面、错误界面、导航、进度仓储、无障碍和资源释放测试均可编译 |
| Android 仪器测试运行 | 未执行 | HyperOS 在安装阶段拒绝 ADB 安装，测试没有进入执行阶段 |
| Android Lint | 通过 | `lintDebug` 无阻断问题 |
| Debug 构建 | 通过 | App APK 与 Android 测试 APK 均生成 |
| Manifest 审计 | 通过 | 只有视频读取权限及 AndroidX 内部签名权限；没有网络、唤醒锁或后台服务 |
| 依赖审计 | 通过 | 仅新增 Media3 ExoPlayer 与 UI；未引入 HLS、DASH、MediaSession 或网络客户端 |

## 权限与架构边界

最终 Manifest 声明：

- `android.permission.READ_MEDIA_VIDEO`
- `android.permission.READ_MEDIA_VISUAL_USER_SELECTED`
- AndroidX 自动生成的应用内部签名权限

未声明：

- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`
- `android.permission.WAKE_LOCK`
- `android.permission.READ_MEDIA_IMAGES`
- `android.permission.MANAGE_EXTERNAL_STORAGE`

依赖方向保持为 `UI → playback/domain ← data/platform`。课程库只输出 `PlayableMedia`，Media3 类型没有进入课程库、播放领域模型或页面状态。

## Spec 12 条成功标准

| # | 标准 | 当前结果 |
|---|---|---|
| 1 | 从课程视频列表直接进入真实播放器 | 导航实现与测试代码已覆盖；待真机确认画面 |
| 2 | `content://` 本地视频离线播放 | Media3 本地读取链路已实现，且无网络权限；待真机播放确认 |
| 3 | 播放／暂停、拖动、前后 10 秒可用 | 领域和 ViewModel 测试通过；待真机触控确认 |
| 4 | 6 档倍速可用并跨播放保留 | 规则、ViewModel 和存储测试通过；待真机音视频确认 |
| 5 | 横屏全屏与返回优先级符合 Spec | JVM 测试通过；待真机方向切换确认 |
| 6 | 未完成视频从上次位置继续 | 恢复规则与进度协调测试通过；待真机重开确认 |
| 7 | 已完成视频再次打开后从头播放 | 完成判定与恢复测试通过；待真机确认 |
| 8 | 视频失效、权限撤回和格式失败有可恢复界面 | 错误映射测试通过，界面测试代码已编译；待真机确认 |
| 9 | 不新增网络、照片、全盘存储权限 | 通过 |
| 10 | 不包含通知、后台服务、锁屏控制或画中画 | 通过 |
| 11 | JVM、仪器测试、Lint 和 Debug 构建通过 | JVM、Lint 和构建通过；仪器测试被手机安装限制阻塞 |
| 12 | 小米 14 完成前台播放验收记录 | 已记录设备与阻塞；功能验收待手动安装后继续 |

## 真机阻塞记录

已识别设备：小米 14（型号 `23127PN0CC`，设备代号 `houji`），当前 Android 16／API 36。

`connectedDebugAndroidTest` 在安装 App APK 时返回：

```text
INSTALL_FAILED_USER_RESTRICTED: Install canceled by user
```

Gradle 最外层任务显示 `BUILD SUCCESSFUL`，但测试运行器已经明确报告安装失败，因此本记录不把仪器测试标记为通过。

APK 已推送到手机「下载」目录。请通过小米「文件管理」手动打开 `FocusLearn-v0.2-debug.apk` 完成安装；如果系统询问，请允许该来源安装应用。

## 手动验收清单

1. 打开 App，选择至少 2 个学习相册，进入其中一个视频。
2. 验证 MP4／H.264 视频画面和声音，开启飞行模式后再次播放。
3. 验证播放／暂停、拖动、后退 10 秒、前进 10 秒和 6 档倍速。
4. 验证全屏横屏；按一次返回退出全屏，再按一次返回课程列表。
5. 播放到中途退出再打开，确认恢复进度；播放完成后重开，确认从头开始。
6. 切换其他 App 或锁屏，确认本阶段暂停并保存，而不是后台持续播放。
7. 分别验证撤回视频权限、移动视频、删除视频和无法解码视频，不应崩溃。

## 后续模块

用户最初要求的锁屏持续播放、切换 App 持续播放、画中画和侧边收纳属于已规划但尚未实施的 `background-playback`。应继续按 SDD 流程先确认该模块 Spec，再开始编码。
