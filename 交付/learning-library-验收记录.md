# 专注学 v0.1：`learning-library` 验收记录

日期：2026-11-11

## 交付物

- APK：`专注学-v0.1-debug.apk`
- 包名：`com.wyq.focuslearn`
- 版本：`0.1`（`versionCode = 1`）
- 最低系统：Android 13（API 33）
- APK 大小：30,800,736 bytes
- SHA-256：`37bb576891a91e16cb41eb74830440549db55debc979f317c1ce57b065cf2982`
- 手机副本：`/sdcard/Download/FocusLearn-v0.1-debug.apk`

## 自动验证结果

| 项目 | 结果 | 说明 |
|---|---|---|
| JVM 单元测试 | 通过 | 30 个测试，0 失败 |
| 恢复测试 | 通过 | 权限撤回、视频移动、视频删除均保留相册配置 |
| 5000 条性能测试 | 通过 | JVM 测试耗时约 0.307 秒，阈值 2 秒 |
| Android 测试代码编译 | 通过 | 权限页、相册管理、课程首页、视频列表、导航、无障碍测试均可编译 |
| Android 仪器测试运行 | 未执行 | HyperOS 拒绝 ADB 安装，测试报告为 0 个测试 |
| Android Lint | 通过 | `lintDebug` 无阻断问题 |
| Debug 构建 | 通过 | App APK 与 Android 测试 APK 均生成 |
| Manifest 审计 | 通过 | 仅声明视频读取权限及 AndroidX 自动生成的内部动态接收器权限 |
| 依赖审计 | 通过 | 未引入 Media3、ExoPlayer、网络客户端或图片加载框架 |

## 权限与离线边界

最终 Manifest 声明：

- `android.permission.READ_MEDIA_VIDEO`
- `android.permission.READ_MEDIA_VISUAL_USER_SELECTED`

未声明：

- `android.permission.READ_MEDIA_IMAGES`
- `android.permission.MANAGE_EXTERNAL_STORAGE`
- `android.permission.INTERNET`

App 通过 MediaStore 的 `content://` URI 读取视频，不保存文件系统绝对路径，不修改原视频，不上传数据。

## Spec 14 条成功标准

| # | 标准 | 当前结果 |
|---|---|---|
| 1 | 首次展示权限用途说明后再申请权限 | 代码与 Compose 测试已覆盖；待真机确认系统弹窗顺序 |
| 2 | Manifest 不包含照片或全盘存储权限 | 通过 |
| 3 | 小米 14 展示至少 2 个真实本地相册 | 待手动安装后验收 |
| 4 | 多选学习相册并在重启后保留 | DataStore 与单元测试通过；待真机重启确认 |
| 5 | 首页不展示未选择的娱乐相册 | Compose 测试代码已覆盖；待真机确认 |
| 6 | 视频列表显示名称、时长、大小和缩略图并稳定排序 | 单元测试与 Compose 测试代码已覆盖；待真机确认缩略图 |
| 7 | 部分视频权限有明确提示 | 代码与 Compose 测试已覆盖；待真机确认 HyperOS 行为 |
| 8 | 撤回权限后前台周期内更新 | 生命周期逻辑和恢复测试通过；待真机确认 |
| 9 | 新增、移动、删除后主动刷新准确 | 移动和删除自动测试通过；新增待真机确认 |
| 10 | 单个相册不可用时不删除配置 | 通过 |
| 11 | 点击视频生成 `PlayableMedia` 且无播放器依赖 | 通过 |
| 12 | 断网可用 | 无网络权限和网络依赖；待真机断网确认 |
| 13 | JVM、仪器测试、Lint、Debug 构建全部通过 | JVM、Lint、构建通过；仪器测试被手机安装限制阻塞 |
| 14 | 真机包含全部、部分、拒绝、撤回 4 种权限记录 | 待手动安装后验收 |

## 真机阻塞记录

已识别设备：小米 14（型号 `23127PN0CC`，设备代号 `houji`），当前 Android 16／API 36。

ADB 安装返回：

```text
INSTALL_FAILED_USER_RESTRICTED: Install canceled by user
```

未修改手机安全设置。APK 已推送至手机 `Download` 目录，可通过小米「文件管理」手动点开安装。安装完成后，需要继续执行：

1. 全部视频访问。
2. 仅部分视频访问。
3. 拒绝访问。
4. 在系统设置中撤回权限。
5. 选择 2 个学习相册，保留 1 个娱乐相册不选择。
6. 重启 App，确认选择仍存在。
7. 新增、移动、删除视频后分别刷新。
8. 断网检查全部课程库流程。

## 当前模块边界

本次完成的是已确认的 `learning-library` 模块：权限、本地相册发现、学习分类选择、分类首页、视频列表及 `PlayableMedia` 输出。

播放器、后台持续播放和画中画属于能力地图中的 `local-playback` 与 `background-playback` 模块，尚未实施；当前点击视频进入媒体就绪确认页，不会播放。
