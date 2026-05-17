# PDF2Stitch - Android PDF to A4 Image Stitching App

## 项目概述
将 PDF 文件每页转为图片，支持选择指定页面，拼图导出为 A4 尺寸（2480×3508 @300 DPI）PNG 图片。

## 开发环境（Windows 11 + AMD）

### JDK
- **路径**: `C:\Program Files\Java\jdk-17`
- **版本**: Temurin-17.0.17 (OpenJDK 17.0.17)
- **环境变量**: `JAVA_HOME` = `C:\Program Files\Java\jdk-17`
- **PATH 追加**: `%JAVA_HOME%\bin`

### Android SDK
- **路径**: `C:\Android\android-sdk`
- **环境变量**: `ANDROID_HOME` = `C:\Android\android-sdk`
- **platforms**: android-34, android-35
- **build-tools**: 34.0.0, 35.0.0
- **cmdline-tools**: latest (sdkmanager, avdmanager)
- **emulator**: 已安装 (system-images;android-34;google_apis;x86_64)
- **WHPX**: 已启用（重启后生效），模拟器冷启动约 16 秒

### Gradle
- **路径**: `C:\ProgramData\chocolatey\lib\gradle\tools\gradle-9.5.0\bin\gradle.bat`
- **版本**: 9.5.0（通过 Chocolatey 安装）
- **注意**: 此网络环境无法访问 `services.gradle.org`，因此未使用 Gradle Wrapper（gradlew），必须使用本地 Gradle

### AVD
- **名称**: TestDevice
- **设备**: pixel_6
- **系统**: Google APIs Android 14 (API 34) x86_64
- **配置**: 2048MB RAM, 1080×2400, 420dpi
- **启动**: `emulator.exe -avd TestDevice -gpu host -no-snapshot`
- **加速**: 使用 WHPX（重启后生效），`-gpu host` 使用 NVIDIA GT 1030

### 网络约束
- **代理**: `127.0.0.1:31181` 已启用 (ProxyEnable=1)
- **services.gradle.org**: 不可达（TCP 超时）
- **dl.google.com / Google Maven**: 正常（Android SDK 下载约 33MB/s）
- **mavenCentral / jcenter**: 正常

## 构建命令

```powershell
# 设置环境
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:ANDROID_HOME = "C:\Android\android-sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$gradle = "C:\ProgramData\chocolatey\lib\gradle\tools\gradle-9.5.0\bin\gradle.bat"

# 构建 APK
& $gradle assembleDebug --no-daemon

# 运行单元测试（JUnit + Robolectric）
& $gradle test --no-daemon

# 运行仪器化测试（需要模拟器/设备）
& $gradle connectedDebugAndroidTest --no-daemon
```

## 项目结构

```
D:\code\project\opencode_demo\
├── AGENTS.md                    ← 本文件
├── build.gradle.kts             ← 根构建文件（AGP 8.10.0 + Kotlin 2.1.20）
├── settings.gradle.kts          ← 仓库配置（google, mavenCentral）
├── gradle.properties            ← JVM + AndroidX 配置
├── app/
│   ├── build.gradle.kts         ← 模块构建配置
│   ├── proguard-rules.pro       ← 混淆规则
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/pdf2stitch/app/
│       │   │   ├── App.kt                       ← Application + 全局崩溃处理器
│       │   │   ├── MainActivity.kt              ← 主界面 + PDF选择/拼图逻辑
│       │   │   ├── PdfConverter.kt              ← PDF → Bitmap (PdfRenderer)
│       │   │   ├── ImageStitcher.kt             ← Bitmap → A4拼图
│       │   │   └── PageAdapter.kt               ← RecyclerView 适配器
│       │   └── res/
│       │       ├── layout/activity_main.xml
│       │       ├── layout/item_page_thumbnail.xml
│       │       ├── values/themes.xml
│       │       ├── values/colors.xml
│       │       └── values/strings.xml
│       ├── test/                                ← 单元测试
│       │   └── java/.../ImageStitcherTest.kt    ← 9 项测试
│       └── androidTest/                         ← 仪器化测试
│           └── java/.../FunctionalTest.kt       ← 3 项测试
└── test_pdf.pdf                                 ← 3页测试PDF
```

## 关键文件说明

### App.kt (`app/src/main/java/com/pdf2stitch/app/App.kt`)
- **用途**: Application 子类，设置全局未捕获异常处理器
- **崩溃日志**: 写入 `{app-external-files}/crash_logs/crash_yyyyMMdd_HHmmss.txt`
- **包含**: 设备信息、线程名、堆栈

### MainActivity.kt
- **布局**: activity_main.xml (Toolbar + MaterialButton + RecyclerView + ProgressBar)
- **PDF选择**: `ActivityResultContracts.GetContent()` 打开系统文件选择器
- **测试模式**: 支持 `adb shell am start --es pdf_uri <uri> [--ez auto_stitch true]`
  - `pdf_uri`: 直接加载 PDF（跳文件选择器）
  - `auto_stitch`: 加载后自动执行拼图+保存
- **权限**: API < 29 需要 WRITE_EXTERNAL_STORAGE；API 29+ 用 MediaStore
- **保存路径**: `Pictures/PDF2Stitch/stitch_<timestamp>_p<N>.png`

### PdfConverter.kt
- **方法**: `convert()` / `convertSelected()`
- **渲染**: `android.graphics.pdf.PdfRenderer`
- **分辨率**: thumbnail = 72 DPI，高清 = 300 DPI
- **选择**: `convertSelected` 接受 `selectedIndices: List<Int>`

### ImageStitcher.kt
- **常量**: A4_WIDTH=2480, A4_HEIGHT=3508, GAP=20
- **核心函数**: `stitchToA4(images: List<Bitmap>): List<Bitmap>`
- **布局算法**: `computePageLayouts()` - 纯函数，无 Android 依赖

### themes.xml
- **主题**: `Theme.MaterialComponents.Light.NoActionBar`
- **历史**: 原为 `Theme.AppCompat.Light.NoActionBar`，导致 Redmi Note 13 Pro 上使用 MaterialButton/MaterialCardView 时崩溃
- **修复**: 改为 `Theme.MaterialComponents` 系列

## 测试体系

### 单元测试 (`test/`)
- **框架**: JUnit 4 + Robolectric 4.14.1
- **测试类**: `ImageStitcherTest.kt` — 9 项测试
- **覆盖**: 布局算法、尺寸计算、分页逻辑
- **特点**: `computePageLayouts` 是纯 Kotlin，无需模拟器

### 仪器化测试 (`androidTest/`)
- **框架**: AndroidX Test (JUnit Runner + Espresso)
- **测试类**: `FunctionalTest.kt` — 3 项测试
- **覆盖**: PDF加载→Bitmap转换→A4拼接 完整链路
- **PDF生成**: 测试内嵌3页 PDF 创建代码（不依赖外部文件）
- **运行条件**: 需要模拟器或实体设备

### 测试清单
| 命令 | 运行位置 | 耗时 |
|------|----------|------|
| `gradle test` | JVM | ~4min |
| `gradle connectedDebugAndroidTest` | 模拟器 | ~3min |
| `gradle test + connectedDebugAndroidTest` | 两者 | ~7min |

## 崩溃历史与修复

1. **问题**: Redmi Note 13 Pro 启动崩溃
2. **原因**: 主题使用 `Theme.AppCompat.Light.NoActionBar`，但布局中使用 `MaterialButton`、`MaterialCardView` 等 Material Components 控件
3. **修复**: themes.xml 改为 `Theme.MaterialComponents.Light.NoActionBar`
4. **验证**: 模拟器测试通过（无 FATAL EXCEPTION），真机安装后已确认正常

## 快速启动&测试

```powershell
# 1. 编译
& $gradle assembleDebug --no-daemon

# 2. 安装到模拟器/设备
$ adb install -r app/build/outputs/apk/debug/app-debug.apk

# 3. 手动测试
$ adb shell am start -n com.pdf2stitch.app/.MainActivity

# 4. 自动测试（推测试PDF + 自动拼图）
$ adb push test_pdf.pdf /sdcard/test.pdf
$ adb shell run-as com.pdf2stitch.app sh -c 'cat /dev/stdin > cache/test.pdf' < test_pdf.pdf
$ adb shell am start -n com.pdf2stitch.app/.MainActivity --es pdf_uri file:///data/data/com.pdf2stitch.app/cache/test.pdf --ez auto_stitch true

# 5. 收集日志
$ adb logcat -d | findstr "pdf2stitch"
$ adb logcat -d -s AndroidRuntime:*
```

## 备注
- compileSdk/targetSdk = 35 (Android 15)
- minSdk = 26 (Android 8.0)
- Kotlin 2.1.20 + AGP 8.10.0
- ViewBinding 启用
- 签名: debug 默认密钥
