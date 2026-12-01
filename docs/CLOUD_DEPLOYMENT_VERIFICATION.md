# Firebase 云端部署与验证记录

日期：2026-12-01。分支：`feat/firebase-cloud-deployment`；来源为 `design/local-ui-refresh` 的 `07f52e7f52f23ddacda6f000c92d98cb4f98afa5`。本记录描述已完成的部署和单设备检查，不表示双设备验收已完成。

## 已部署资源

| 项目 | 实际配置 / 结果 |
| --- | --- |
| Firebase 项目 | `gogether-50b7a`，Blaze |
| Android 应用 | `com.gogether.app`，`1:882135653692:android:2f187fe51a0bc08ad7d239` |
| Authentication | Email/Password 已启用 |
| Firestore | `(default)`，`us-central1`；规则与索引已部署 |
| Storage | `gogether-50b7a.firebasestorage.app`；规则已部署 |
| Functions | `gogether`、`coordinate`，Gen 2，Node.js 22，`us-central1`；部署后均为 ACTIVE |
| Artifact Registry | `us-central1/gcf-artifacts`，超过 7 天旧构建镜像自动清理已设置 |

管理入口：[Firebase 控制台](https://console.firebase.google.com/project/gogether-50b7a/overview)。Callable 地址为 `https://us-central1-gogether-50b7a.cloudfunctions.net/gogether` 与 `https://us-central1-gogether-50b7a.cloudfunctions.net/coordinate`；需遵循 callable 协议和身份验证，普通浏览器打开不作为健康检查。

首次部署命令在所有资源完成后，因非交互模式尚未配置镜像清理策略返回 exit 1；取得授权后，7 天清理命令成功（exit 0）。该清理策略针对构建镜像，不负责清理用户业务数据。

## 已完成验证

| 检查 | 结果 / 范围 |
| --- | --- |
| Functions 单元测试 | 53 通过，0 失败 |
| 本地后端集成测试 | 43 通过，0 失败；隔离项目 `demo-gogether` |
| 旧协作接口 / Firestore 规则测试 | 6 通过，0 失败；隔离本地模拟器 |
| 线上匿名 callable 探测 | 两个函数均返回 HTTP 401 / UNAUTHENTICATED |
| Android 云端 APK 与测试 APK | `-Pbackend=firebase` 编译成功 |
| Android JVM 单元测试 | 258 通过，0 失败 |
| Android Lint | 0 errors，57 warnings；未关闭检查 |
| 线上单设备注册与业务流程 | 1 项 instrumentation 测试通过；注册、图片上传下载字节比对、活动创建/修改/读取、公告、退出再登录 |
| 进程重启恢复 | 独立一次 instrumentation 测试通过；强制停止后恢复账号、云端活动和图片，取消测试活动成功 |

使用独立 `Gogether_Cloud_Check` Android API 37.1 模拟器。注册与登录经 Compose 界面操作，活动/公告/Storage 经 App 的真实 Firebase Repository；这不等于所有页面已人工逐一验收。没有使用原有 Demo 设备的数据。

测试账号是虚构数据；测试活动已取消，账号和小型上传图片保留用于追溯。密码只在测试进程内生成，不写入报告或源码。组员应创建自己的测试账号。

部署前修复了 Node.js 22 依赖兼容性：在 `firebase/functions/package.json` 对 `firebase-admin` 范围内的 `@firebase/database-compat` 固定为 `2.1.7`，同步 lockfile。干净安装和上述后端测试通过。Android 首次打包遇到旧生成缓存异常，清理构建输出后成功；界面测试补齐了软键盘及按钮动画同步，未因此修改产品界面。

## 复现与证据

- 云端安装步骤：[CLOUD_TEAM_SETUP.md](CLOUD_TEAM_SETUP.md)。
- 待组员执行：[CLOUD_ACCEPTANCE.md](CLOUD_ACCEPTANCE.md)。
- 自动化源码：`app/src/androidTest/java/com/gogether/app/CloudDeploymentSmokeTest.kt`。只有显式传入 `runCloudSmoke=true`，并且 `expectedFirebaseProject` 与 APK 的项目相符，才运行云端写入检查；普通测试默认跳过。
- 负责人本地证据目录：`verification/firebase-predeploy-20261201/`，包含 `verification.json`、部署/清理/构建日志、单设备测试结果和截图。此目录及 APK 被 Git 忽略；本记录提供仓库内可阅读的摘要。
- 本次云端 APK SHA-256：`6e38a41f003181d7c013e86efe722c33265068c5eb5a3e4760d76d694a753c8b`。组员本机构建的 debug 签名可能不同，因此自己的 APK 哈希无需与此相同。

维护者需要复跑线上测试时，使用全新独立测试设备，在仓库根目录按下列顺序执行（`adb` 在 PATH，替换设备编号；Windows 将 `./gradlew` 换成 `.\gradlew.bat`）。这是会创建云端数据的检查，不是每个组员的安装必做步骤。

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest -Pbackend=firebase -PfirebaseRegion=us-central1
adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s YOUR_DEVICE_SERIAL shell am instrument -w -e class 'com.gogether.app.CloudDeploymentSmokeTest#registerUploadCreateAndSignIn' -e runCloudSmoke true -e expectedFirebaseProject gogether-50b7a com.gogether.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s YOUR_DEVICE_SERIAL shell am force-stop com.gogether.app
adb -s YOUR_DEVICE_SERIAL shell am instrument -w -e class 'com.gogether.app.CloudDeploymentSmokeTest#restoreAfterProcessRestart' -e runCloudSmoke true -e expectedFirebaseProject gogether-50b7a com.gogether.app.test/androidx.test.runner.AndroidJUnitRunner
```

每个测试都需看到 `OK (1 test)`；ADB 命令退出码本身不足以证明断言通过。第一个方法失败时先检查日志和已有测试数据，不直接继续第二个。设备内结果在 App 外部 files 的 `cloud-deployment-smoke/` 目录。

## 待完成与边界

双设备自动同步、真实相机扫码、参与者评价与第三人隐私、两台设备的断网恢复仍需团队按清单验收。现有本地模拟器测试不能替代这些线上现场结果。本次没有重跑所有历史 UI 用例，也没有新增 FCM 系统推送、忘记密码页面、正式签名发布包或应用商店发布流程。
