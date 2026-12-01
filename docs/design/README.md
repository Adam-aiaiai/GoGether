# Gogether 界面优化与运行说明

验收日期：2026-12-01。发布分支：`design/local-ui-refresh`。基线：`fix/backend-privacy-waitlist`，提交 `aef9304cd268005e915c16f71071522e7337567e`。

## 最终设计

首页采用柔和的暖色背景、白色搜索框和独立分类插画。活动以双栏图片卡片展示，标题为 15 sp / Medium 500，时间、地点和报名状态分别排列。五个主要分类图标的可见尺寸为 40.48 dp，相比 44 dp 参考缩小 8%，点击区域继续保持较大尺寸。

宽度小于 360 dp 或字号比例大于 1.25 时，活动改用单栏；分类横向滚动。长昵称与品牌分别占据明确空间。详情保留固定的主要操作区域，返回后恢复首页滚动位置。

创建与编辑、我的活动、个人资料、通知、问答、管理、签到、评价及隐私设置使用统一的白色分组卡片、浅色画布、图片缩略图和文字层级。隐私选项在小屏和大字号下自然换行。云端出席列表的未签到人数排除组织者，与该筛选实际显示的参与者一致。

原有 Repository、报名候补、签到资格、草稿保存、隐私权限和后端接口继续使用。顶部采用静态渐变与白色半透明观感，没有引入实时折射渲染。

## 实际截图

![手机首页](review-assets/stage5/00-installed-home.png)

- [第五阶段：整体与适配](stage5/review.html)
- [第四阶段：编辑、通知、管理、签到、评价](stage4/review.html)
- [第三阶段：创建活动、我的活动、个人资料](stage3/review.html)
- [第二阶段：首页与详情](stage2/review.html)

HTML 页面可直接在浏览器打开。若需要本地网址，在仓库根目录运行：

```bash
python3 -m http.server 8769 --bind 127.0.0.1
```

然后打开 `http://127.0.0.1:8769/docs/design/stage5/review.html`。截图随仓库提供，页面是截图展示；可交互版本需要运行下面的 Android App。

阶段 1–5 的说明保留各阶段当时的状态、设计决策和诊断记录，其中“尚未发布”等文字是历史记录。最终获取方式与验证范围以本页为准。

## 获取与运行

建议克隆到独立目录，以保留正在开发的其他分支：

```bash
git clone --branch design/local-ui-refresh --single-branch \
  https://github.com/Adam-aiaiai/GoGether.git GoGether-ui-refresh
cd GoGether-ui-refresh
```

使用 Android Studio 打开仓库根目录，采用自带 JDK，安装 SDK Platform 37 和 Build Tools 36.0.0。完整环境说明见[项目 README](../../README.md#快速开始)。默认运行 Demo，不需要 Firebase 配置。

```bash
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest -Pbackend=demo
```

Windows 使用 `gradlew.bat`。下载故障的官方备用域名与镜像命令见[组员测试指南](../TEAM_TESTING_GUIDE.md)，无需修改依赖版本。

### 图片 Demo

Git 不传输模拟器里的活动或账号数据。普通安装继续使用原有种子数据；若要看到截图中的三张活动照片，可以在 Android Studio Device Manager 新建一个专门用于界面预览的 AVD，再执行显式准备入口。

先运行 `adb devices -l`，找到这个新模拟器的序列号。以下为 macOS / Linux 示例，将变量中的占位文字替换为实际序列号：

```bash
PREVIEW_DEVICE='<新模拟器的序列号>'
adb -s "$PREVIEW_DEVICE" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$PREVIEW_DEVICE" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -s "$PREVIEW_DEVICE" shell am instrument -w \
  -e class com.gogether.app.DesignPreviewSetup \
  -e prepareDesignPreview true \
  com.gogether.app.test/androidx.test.runner.AndroidJUnitRunner
adb -s "$PREVIEW_DEVICE" shell am start -n com.gogether.app/.MainActivity
```

准备入口生成标准 Demo 活动、相对当前日期的时间及三张示例照片，选择 Finn。它只接受全新数据或未经修改的标准种子；已有登录或修改数据会被拒绝覆盖。重复准备不会重置已经准备过的设备。照片属于 debug 资源，生产种子数据保持原样。

首页 → 活动详情可检查双栏、标题、封面和底部操作；Create 可检查分组表单；My Events → Notifications 可检查通知；Profile → Edit profile 可检查头像、个人字段和兴趣选择。更多报名、候补、签到、评价场景见[手动验收清单](../MANUAL_ACCEPTANCE_PHASES_1_TO_5.md)。

## 验证记录

- JVM：258 项通过。
- 设备：277 项既有通用检查、5 项新增适配检查、2 项独立进程草稿恢复检查，共 284 项不同用例通过，结果来自完整基线与针对性复核。
- Lint：0 错误、57 条警告。
- 发布整理时，从拟提交文件导出的干净源码副本成功构建 Demo 与设备测试 APK；272 个应用文件与第五阶段验收版本逐字节一致。
- 覆盖普通手机、320 dp / 1.6 倍字号、横屏及 840 dp 宽度；文字边界、主要操作、跨页面返回、表单保留、封面读取失败和评价草稿进程重启恢复。
- 初轮失败的旧测试按改版后的 Back 导航、固定按钮、列表滚动和文案更新定位；原有业务断言保留。日期弹窗测试等待关闭动画完成后再继续。
- 安装到本机预览设备的 APK 与验证文件哈希一致；安装和启动前后的已有活动快照字节一致。

云端界面使用隔离测试替身，本轮没有执行真实 Firebase 端到端验收或部署。相机硬件、真实扫码环境及线上多人同步需要单独验收。受控视口变化验证响应式布局；评价草稿另通过两个独立进程验证恢复。

可在独立测试设备上运行 `DesignPreviewTest`、`StageThreeDesignTest`、`StageFourDesignTest` 和 `StageFiveResponsiveTest`。完整设备套件需排除手动准备入口及 Firebase 专用测试；`FeedbackDraftRestartTest` 需按其源码说明分两个进程运行。机器相关 APK、模拟器、日志和数据备份位于 Git 忽略的 `verification/`，不属于源码发布。

## 图片来源

- 九个透明分类插画由内置图像生成工具根据已确认设计生成，未复制 Klook 素材。原始提示和文件哈希保留于 [阶段 1](stage1/image-prompts.json)、[阶段 2](stage2/image-prompts.json)及对应资产清单。
- 分类矢量来自 ByteDance IconPark（Apache-2.0），进行了颜色与描边调整；[完整许可](../../app/src/main/assets/licenses/IconPark-Apache-2.0.txt)随 App 打包。
- 三张 debug 示例照片来自 Unsplash，作者分别为 Palak Pitroda、Jacques Dillies、Jason Mendes；[来源及下载地址](photo-sources.json)、[Unsplash 许可](https://unsplash.com/license)。照片仅用于演示，不代表示例场地的实景。
