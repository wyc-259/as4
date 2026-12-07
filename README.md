# 实验四：Android Intent 实验

本仓库为 Android 应用开发实验四（Android Intent 实验）的完整实现，采用单个 Android 项目集成主入口页面与两个子实验 Activity，分别演示 **显式 Intent** 页面导航、**Photo Picker**（Activity Result API + 系统照片选择器）与 **隐式 Intent** 跨应用调用。

## 一、实验目的

### 实验一：Photo Picker 图片选择与预览
1. 理解跨应用 Activity 的启动与交互；
2. 理解系统图片选择器与隐式 Intent 的关联；
3. 掌握 Activity 返回结果的基本机制（Activity Result API）；
4. 理解 URI 与媒体资源访问的关系；
5. 了解 Android 的媒体访问隐私保护机制（无需申请存储权限）。

### 实验二：使用隐式 Intent 调用系统应用
1. 理解隐式 Intent 的匹配机制；
2. 理解 `Action`、`Data`、`Category` 和 `MIME Type` 的作用；
3. 掌握应用间交互的基本方式；
4. 理解目标应用缺失时的异常处理（`<queries>`、`resolveActivity()` 与 `ActivityNotFoundException`）。

## 二、实验环境

| 项目 | 版本 / 配置 |
| --- | --- |
| 开发工具 | Android Studio |
| 开发语言 | Kotlin (`2.2.10`) |
| UI 框架 | Jetpack Compose + Material 3 (BOM `2026.02.01`) |
| `compileSdk` / `targetSdk` | `37` |
| `minSdk` | `24` (Android 7.0+) |
| Android Gradle Plugin | `9.3.0` |
| Gradle | `9.5.0` |
| 主要依赖 | `androidx.activity:activity-compose:1.8.0`、`androidx.core:core-ktx:1.10.1`、`androidx.lifecycle:lifecycle-runtime-ktx` |

## 三、项目结构

```text
app/src/
├── main/
│   ├── AndroidManifest.xml                            # 注册 3 个 Activity、Android 11+ <queries> 与 Photo Picker 兼容声明
│   ├── java/com/example/as4/
│   │   ├── MainActivity.kt                            # 主入口：使用显式 Intent 跳转至实验一 / 实验二
│   │   ├── PhotoPickerActivity.kt                     # 实验一：Photo Picker 图片选择与预览
│   │   ├── IntentToolboxActivity.kt                   # 实验二：Intent 工具箱（7 项隐式 Intent 功能）
│   │   ├── photo/
│   │   │   └── ImageUriLoader.kt                      # ContentResolver 安全异步降采样解码与 URI 元信息读取
│   │   ├── intent/
│   │   │   └── IntentFactory.kt                       # 7 种标准隐式 Intent 规格与构造工厂
│   │   └── ui/
│   │       ├── components/LabTopBar.kt                # 统一深青色顶栏、圆角主按钮与 Edge-to-Edge 适配
│   │       └── theme/{Color,Theme,Type}.kt            # 匹配实验参考效果图的深青色主题配置
│   └── res/
│       ├── drawable/ic_arrow_back.xml                 # 返回矢量图标
│       └── values/{colors,strings,themes}.xml         # 颜色、文案与主题资源
├── test/java/com/example/as4/
│   ├── IntentFactoryTest.kt                           # 7 项隐式 Intent 规格与参数校验单元测试
│   └── ImageUriLoaderTest.kt                          # 图片降采样尺寸计算与元信息格式化单元测试
└── androidTest/java/com/example/as4/
    ├── IntentLabInstrumentedTest.kt                   # Android 原生 Intent 转换、PickVisualMedia 契约与导航 UI 测试
    └── PhotoPickerScreenTest.kt                       # PhotoPickerScreen 初始态、选图与重新选图状态切换测试
```

## 四、实验内容与实现

### 主入口页面（`MainActivity`）

使用 **显式 Intent**（直接指定目标 `Activity::class.java`）分别启动实验一 `PhotoPickerActivity` 和实验二 `IntentToolboxActivity`：

```kotlin
startActivity(Intent(this, PhotoPickerActivity::class.java))
startActivity(Intent(this, IntentToolboxActivity::class.java))
```

---

### 实验一：Photo Picker 图片选择与预览（`PhotoPickerActivity`）

**功能要求**：用户点击按钮进入系统照片选择器，选择一张图片并返回原页面显示；再次选择图片时更新预览内容。

**核心实现**：
- **界面效果**：严格对照实验参考图，采用深青色顶栏（标题 `图片选择`）、大尺寸浅灰蓝圆角预览区（初始显示 `暂无图片`）与全宽深青色按钮；选中图片后展示预览图，按钮文案自动由 `选择图片` 切换为 `重新选择`，并在底部展示精简的文件名 / MIME 类型 / 大小及 `content://` URI 信息。
- **Activity Result API 与 Photo Picker**：通过 `registerForActivityResult(ActivityResultContracts.PickVisualMedia())` 注册回调，点击按钮时传入 `PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)`：
  - Android 13+（及支持 R 扩展的 Android 11–12）自动通过隐式 Intent `MediaStore.ACTION_PICK_IMAGES` 调起系统照片选择器；
  - Android 12 及以下且具备 Google Play 服务的设备配合 `AndroidManifest.xml` 中声明的 `ModuleDependencies` 后向移植模块使用 Photo Picker；
  - 其余旧设备自动降级为 `Intent.ACTION_OPEN_DOCUMENT`（`image/*`）。
- **取消与重复选择处理**：若用户在选择器中取消返回（`uri == null`），保留原有已选图片状态并弹出 `未选择图片` 提示；再次选择（含重复选中同一张图片）时递增加载版本号并在后台线程重新解码，确保预览即时更新且不会出现旧任务覆盖新结果的竞态问题。
- **安全解码与状态恢复**：`ImageUriLoader` 在 API 28+ 使用 `ImageDecoder`（自动处理 EXIF 旋转并按 `2048px` 长边等比缩放），在 API 24–27 使用 `BitmapFactory` 二次采样避免 OOM；通过 `onSaveInstanceState` 保存已选 URI，屏幕旋转后自动恢复预览与按钮状态。

```kotlin
private val pickMediaLauncher =
    registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            loadImageFromUri(uri, clearExistingOnFailure = false)
        } else {
            Toast.makeText(this, getString(R.string.toast_pick_cancelled), Toast.LENGTH_SHORT).show()
        }
    }

private fun launchPhotoPicker() {
    val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
    try {
        pickMediaLauncher.launch(request)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, getString(R.string.toast_picker_unavailable), Toast.LENGTH_SHORT).show()
    }
}
```

---

### 实验二：使用隐式 Intent 调用系统应用（`IntentToolboxActivity`）

**功能要求**：开发「Intent 工具箱」应用，通过 7 个按钮分别调用浏览器、拨号、短信、地图、邮件、分享与系统设置。

| 按钮文案 | 预期效果 | Action | Data URI | Category | MIME Type | 关键 Extras |
| --- | --- | --- | --- | --- | --- | --- |
| **打开网页** | 访问特定网址的网页 | `Intent.ACTION_VIEW` | `https://www.fjnu.edu.cn` | `CATEGORY_BROWSABLE` | — | — |
| **打开拨号界面** | 填入指定电话号码，不直接拨打 | `Intent.ACTION_DIAL` | `tel:10086` | 默认 `DEFAULT` | — | — |
| **编辑短信** | 预填收件人与短信内容，不直接发送 | `Intent.ACTION_SENDTO` | `smsto:10086` | 默认 `DEFAULT` | — | `sms_body` |
| **打开地图** | 搜索某个地址的位置 | `Intent.ACTION_VIEW` | `geo:0,0?q=<UTF-8编码地址>` | 默认 `DEFAULT` | — | — |
| **编辑邮件** | 预填收件人、主题与正文 | `Intent.ACTION_SENDTO` | `mailto:` | 默认 `DEFAULT` | — | `EXTRA_EMAIL`、`EXTRA_SUBJECT`、`EXTRA_TEXT` |
| **分享文本** | 打开系统分享界面 | `Intent.ACTION_SEND`（经 `createChooser`） | — | 默认 `DEFAULT` | `text/plain` | `EXTRA_SUBJECT`、`EXTRA_TEXT` |
| **打开系统设置** | 进入设备设置页面 | `Settings.ACTION_SETTINGS` | — | 默认 `DEFAULT` | — | — |

**Android 11+ 可见性与异常处理**：
1. 在 `AndroidManifest.xml` 中通过 `<queries>` 精确声明上述 7 类隐式 Intent，确保 `targetSdk = 37` 下 `resolveActivity(packageManager)` 能正确查询目标应用；
2. 对「分享文本」先检测原始 `ACTION_SEND` Intent 的可解析性，再使用 `Intent.createChooser()` 包装（避免直接检测 chooser 永远非空的问题）；
3. 启动前校验 `resolveActivity(packageManager) != null`，同时以 `try-catch` 捕获 `ActivityNotFoundException` 与 `SecurityException`，目标应用缺失（如未安装地图或邮件客户端的模拟器）时弹出友好 `Toast` 提示而不崩溃。

## 五、权限与隐私保护说明

本应用严格遵循 Android 最小权限与隐私保护原则，**未申请任何危险权限**：
- **无存储权限**（不声明 `READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`）：Photo Picker 仅对用户单次选中的图片授予临时只读 `content://` URI 权限，应用无法扫描设备其余相册文件；
- **无直接拨号权限**（不声明 `CALL_PHONE`）：使用 `ACTION_DIAL` 仅打开拨号盘并预填号码，由用户主动决定是否拨出；
- **无直接发短信权限**（不声明 `SEND_SMS`）：使用 `ACTION_SENDTO` + `smsto:` 仅预填收件人与短信正文，由用户确认后发送。

## 六、构建、测试与运行说明

### Android Studio 运行
1. 使用 Android Studio 打开 `as4` 项目并等待 Gradle 同步完成；
2. 连接 Android 真机或启动模拟器（Android 7.0 / API 24 及以上）；
3. 点击 **Run** 启动应用：
   - 点击 **进入图片选择** 测试实验一（选择图片、预览显示、取消选择、重新选择更新预览、旋转屏幕恢复）；
   - 点击 **进入 Intent 工具箱** 测试实验二全部 7 项隐式 Intent 功能及缺失目标应用时的提示效果。

### 命令行构建与测试

```powershell
# 运行 JVM 单元测试
.\gradlew.bat testDebugUnitTest

# 构建 Debug APK
.\gradlew.bat assembleDebug

# 运行 Android Lint 静态检查
.\gradlew.bat lintDebug

# 在已连接设备 / 模拟器上运行仪器测试
.\gradlew.bat connectedDebugAndroidTest
```

### 已完成验证

- **JVM 单元测试**：`ImageUriLoaderTest`（10 项）+ `IntentFactoryTest`（15 项）共 25 项全部通过；
- **Android 仪器测试**（`Pixel_7_Pro` AVD，Android 17 / API 37）：`IntentLabInstrumentedTest`（5 项）+ `PhotoPickerScreenTest`（1 项）共 6 项全部通过；
- **Android Lint**：源码、资源与 `AndroidManifest.xml` 0 错误、0 警告；
- **端到端交互实测**（`Pixel_7_Pro` AVD，API 37）：系统 Photo Picker（`com.google.android.photopicker`）正常调起，验证首次选图（竖图预览 + 按钮切换为 `重新选择` + 匿名隐私文件名与 `content://` URI 展示）、重新选图更新（横图）、取消选图保留原图、横竖屏旋转恢复，以及「Intent 工具箱」全部 7 项隐式 Intent 正常拉起对应系统应用（Chrome、Dialer 预填 `10086`、Messages、Google Maps、Gmail、System Sharesheet、System Settings），全程无崩溃。

## 七、实验总结

通过本次实验，系统掌握了 Android 中显式 Intent 与隐式 Intent 的使用场景与匹配原理：使用显式 Intent 完成应用内多 Activity 导航；基于 Activity Result API 与 `ActivityResultContracts.PickVisualMedia` 实现零存储权限的系统照片选择与 `content://` URI 安全解码预览；通过合理组合 `Action`、`Data`、`Category`、`MIME Type` 与 `Extras` 调用 7 类系统应用，并结合 Android 11+ `<queries>` 声明、`resolveActivity()` 检测与 `ActivityNotFoundException` 捕获完成了健壮的异常处理。
