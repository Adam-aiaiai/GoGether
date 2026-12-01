# 组员运行 Firebase 云端版

适用分支：`feat/firebase-cloud-deployment`。团队云项目已在 2026-12-01 部署并通过单设备基础验证；双设备验收按 [云端验收清单](CLOUD_ACCEPTANCE.md) 执行。具体已测范围见 [部署验证记录](CLOUD_DEPLOYMENT_VERIFICATION.md)。

## 1. 领取代码与配置

负责人完成分支推送后，在新目录克隆：

```bash
git clone --branch feat/firebase-cloud-deployment --single-branch https://github.com/Adam-aiaiai/GoGether.git GoGether-cloud
cd GoGether-cloud
git branch --show-current
git rev-parse HEAD
```

记录最后一条输出的完整提交号，两位测试者应相同。若提示远端分支不存在，先确认负责人已完成推送。已有本地工作时优先使用新目录。

已经克隆此云端分支的组员，在 `git status` 确认无未提交工作后更新：

```bash
git switch feat/firebase-cloud-deployment
git pull --ff-only
```

本仓库保留 `app/google-services.json` 的忽略规则，**仅拉取代码还不能构建云端版**。向负责人领取此团队 Android 应用的配置文件，通过团队约定的渠道传递，然后放在 `GoGether-cloud/app/google-services.json`。文件名应完全一致。

负责人可在 [项目设置](https://console.firebase.google.com/project/gogether-50b7a/settings/general) → General → Your apps → **GoGether Android / com.gogether.app** 下载 `google-services.json`。已有项目访问权的成员也可自行下载，入口参见 [Firebase 官方下载说明](https://support.google.com/firebase/answer/7015592/download-firebase-config-file-or-object)。仅运行 App 的组员不需要 Firebase 控制台管理权限或 CLI 登录。

核对配置中的以下值；不必把 `api_key` 的内容贴进测试记录：

| JSON 字段 | 团队值 |
| --- | --- |
| `project_info.project_id` | `gogether-50b7a` |
| `project_info.storage_bucket` | `gogether-50b7a.firebasestorage.app` |
| 对应 client 的 `client_info.android_client_info.package_name` | `com.gogether.app` |
| 对应 client 的 `client_info.mobilesdk_app_id` | `1:882135653692:android:2f187fe51a0bc08ad7d239` |

这是 Android 客户端配置；服务账号私钥、Firebase CLI 登录缓存和用户密码不属于组员运行材料。Firebase 对客户端 API key 的用途有 [官方说明](https://firebase.google.com/docs/projects/api-keys)。本项目已在 Gradle 中读取配置并手动初始化 Firebase，沿用现有实现即可。

## 2. 准备 Android 环境

1. Android Studio 打开 `GoGether-cloud` 根目录，Gradle JDK 选 Studio 自带 JDK。本次验证使用 JDK 25，Java/Kotlin 字节码目标为 17。
2. SDK Manager 安装 Android SDK Platform 37、Build Tools 36.0.0 和 Platform-Tools。沿用仓库中的 Gradle / AGP 版本。
3. 使用 API 26 或以上的独立 Android 模拟器，或已开启 USB 调试的测试手机。本次实测为 API 37.1 模拟器。云端版与 Demo 的包名相同，建议使用独立测试设备，避免覆盖日常 Demo 安装和数据。
4. 两台设备各自能访问 Firebase 服务即可，可以连接不同网络。负责人电脑无需开机运行后端，也无需启动 `firebase/start-local.ps1` 或设置 `adb reverse`。
5. 终端使用 SDK `platform-tools` 下的 `adb`；将它加入 PATH，或在后续命令中替换为完整路径。SDK 路径由本机 `local.properties` 或 `ANDROID_HOME` 指定。

## 3. 明确构建云端模式

在仓库根目录执行。macOS / Linux：

```bash
./gradlew :app:assembleDebug -Pbackend=firebase -PfirebaseRegion=us-central1
adb devices -l
adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

Windows PowerShell：

```powershell
.\gradlew.bat :app:assembleDebug -Pbackend=firebase -PfirebaseRegion=us-central1
adb devices -l
adb -s YOUR_DEVICE_SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
```

把 `YOUR_DEVICE_SERIAL` 替换为上一条列出的目标编号，例如 `emulator-5554`；多设备时不要省略 `-s`。必须看到 Gradle `BUILD SUCCESSFUL` 和安装 `Success`，再从设备桌面打开 Gogether。

**普通 Android Studio Run 默认构建 Demo。** 本次验收按以上明确带 `-Pbackend=firebase` 的命令构建安装；之后直接从设备桌面打开。不要把 `backend=emulator` 或个人项目的 `firebaseProjectId` 等覆盖值带入本次构建。`local.properties` 只配置本机 SDK 等信息，不用于设置 `backend`。

若终端 JDK 不正确，macOS 可先设置：

```bash
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
```

Windows 将终端 `JAVA_HOME` 指向本机 Android Studio 的 `jbr` 目录。若下载依赖遇到 Maven Central 403 或 Google Maven 连接错误，可在构建命令末尾加已有备用仓库参数：

```text
-PmavenCentralMirror=https://maven-central.storage-download.googleapis.com/maven2 -I gradle/google-download-fallback.init.gradle
```

首次构建需要下载依赖，不加 `--offline`。缓存完整后才可离线编译；App 连接云端仍需网络。

## 4. 确认连接正确并注册

1. 安装前可查看 `app/build/generated/source/buildConfig/debug/com/gogether/app/BuildConfig.java`：`BACKEND_MODE` 应为 `firebase`，`FIREBASE_PROJECT_ID` 应为 `gogether-50b7a`，`FIREBASE_REGION` 应为 `us-central1`。不要把整个文件截图或提交，因为它也含本机解析出的客户端配置。
2. 新安装的登录页应有 **Sign in / Create account** 和邮箱、密码输入框。若看到 **Demo login / Continue as Alice**，重新按第 3 节构建安装。
3. 两位组员各自创建独立账号：昵称 2–30 个字符，密码至少 8 位。使用用于团队测试的邮箱，避免复用重要账号密码；目前没有 App 内忘记密码入口。
4. 进入首页没有预置 Alice / Bob 活动是正常情况。由测试组织者创建带本次测试标记的活动，再由另一设备查找。
5. 云端切换账号：**Profile → 右上角三点 → Log out → 确认**，随后用另一账号 Sign in；Demo 的快速切换菜单不适用于云端。

完整双设备步骤见 [CLOUD_ACCEPTANCE.md](CLOUD_ACCEPTANCE.md)。

## 5. 常见问题

| 现象 | 检查与处理 |
| --- | --- |
| `Firebase mode requires app/google-services.json...` | 检查文件位置、文件名、包名和配置字段；向负责人领取正确文件后重新构建。 |
| 登录页有邮箱，但两人看不到同一活动 | 两人核对生成的 BuildConfig 项目 ID、提交号；清除 Explore 搜索/分类/日期筛选，确认活动仍在未来且未取消。 |
| 网络失败、显示 saved data / reconnecting | 确认设备网络可访问 Firebase；看到 Retry 时点击并记录结果。先记录错误与耗时，不反复注册同一邮箱。 |
| 报告邮箱已被使用 | 用原账号 Sign in；忘记测试密码时联系负责人处理测试账号。重新安装 App 不会删除云端账号。 |
| 安装提示签名不匹配 | 不同电脑的 debug 签名可能不同。优先换用独立测试模拟器；确需卸载时先保存本机未提交草稿，卸载会删除本机数据。 |
| 另一设备尚未显示变化 | 保持双方前台联网，记录自动同步的等待时间。30 秒仍无变化则记录异常，再尝试 Retry（如有）或重新打开 App；仅重开后成功应标为“需复核自动同步”。30 秒是本清单观察阈值，不是服务承诺。 |
| 没有系统推送通知 | 本轮检查 App 内 Notifications 和红点，尚未接入 FCM 系统通知。 |

## 6. 运行材料与责任

组员需要：该分支代码、上述 Android 配置、独立设备、自己的测试账号，以及验收清单。组员无需重新创建云项目、升级 Blaze、部署 Functions 或修改 Firestore/Storage 规则。

负责人维护项目 `gogether-50b7a`；Functions 位于 `us-central1`，`gogether` 和 `coordinate` 已部署。客户端通过 Firebase SDK 调用，组员不需要手工填写 HTTP 地址。构建镜像仓库已设为自动清理超过 7 天的旧镜像；该策略不清理用户上传图片、Firestore 活动或 Auth 账号。
