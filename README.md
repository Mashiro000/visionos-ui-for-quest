# QuestUI (`visionos-design-for-quest`)

面向 Meta Quest（Horizon OS）2D Android 应用的 Kotlin / Jetpack Compose 空间 UI 组件库，在 Quest 上实现 **visionOS 风格**的玻璃质感、高光描边、空间交互控件与系统输入法。

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)

> **A Kotlin / Jetpack Compose UI library** bringing visionOS-style glassmorphism, specular edges, spatial controls, and a built-in bilingual IME to Meta Quest (Horizon OS) 2D Android apps.

---

## 核心特性

- **visionOS 风格玻璃材质**：结合 Horizon OS 窗口合成与跨窗口模糊（`configureQuestGlass()`），提供 `VisionGlassSurface`、`VisionGlassButton`、`VisionGlassMaterial` 与高光边框 `Modifier.visionSpecularBorder`。
- **完整空间控件库**：覆盖侧边栏、导航栏、标签栏、悬浮工具栏、按钮、开关、复选框、滑块、分段控件、下拉菜单、日期/时间选择器、三模式取色器（Grid / Spectrum / Slides）、文本与验证码输入框、进度与加载指示器、Alert / Action Sheet 弹窗。
- **Horizon OS 独立多窗口规范**：示例程序完整演示了独立 document task 窗口、独立浏览状态保留以及交由 Horizon OS 处理外层圆角与裁剪的最佳实践。
- **内置 Quest UI Keyboard（系统输入法）**：提供可复用 Compose 键盘 `QuestKeyboard` 与可继承的系统输入法服务 `QuestInputMethodService`，支持英文及基于 Rime + 雾凇拼音的中文输入与离线语音听写。
- **配套 MCP Server**：内置 `mcp-server/`，支持 AI 编程助手直接查询组件真实签名、设计规范、页面脚手架与代码检查，确保生成 UI 准确还原效果。

---

## 快速开始

### 1. 添加 Gradle 依赖（JitPack）

在项目根目录的 `settings.gradle.kts` 中加入 JitPack 仓库：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

在应用模块的 `build.gradle.kts` 中添加依赖：

```kotlin
dependencies {
    implementation("com.github.Mashiro000.visionos-design-for-quest:quest-ui:0.1.0")
}
```

> **本地联调方式**：在同仓库中可直接使用 `implementation(project(":quest-ui"))`；跨项目本地引用可运行 `./gradlew :quest-ui:publishToMavenLocal`，再添加 `mavenLocal()` 与 `implementation("com.github.Mashiro000:quest-ui:0.1.0")`。POM 已包含完整 GPL-3.0 协议元数据，支持 `AboutLibraries` / `oss-licenses-plugin` 自动收集开源许可。

### 2. 在 Activity 中启用玻璃窗口与组件

```kotlin
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import dev.questui.QuestPanel
import dev.questui.QuestTableRow
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureQuestGlass()
        setContent {
            QuestTheme {
                QuestPanel {
                    QuestTableRow(label = "Notifications", onClick = { /* openNotifications() */ })
                }
            }
        }
    }
}
```

> **Horizon OS 窗口规范**：独立 2D Activity 窗口的外层圆角与裁剪由 Horizon OS 负责。Activity 根视图应铺满边到边并交由系统合成玻璃，圆角与高光边框应作用于内部容器和控件。Alert 与 Action Sheet 的所有按钮（含 Cancel 与 Destructive）统一采用 `12.dp` 圆角。

---

## 组件目录

| 分类 | 公开 API (`dev.questui.*`) |
| :--- | :--- |
| **主题与玻璃** | `QuestTheme`、`configureQuestGlass()`、`VisionGlassSurface`、`VisionGlassButton`、`VisionGlassMaterial`、`LocalVisionGlassMaterial`、`LocalVisionViewDirection`、`Modifier.visionSpecularBorder`、`QuestPanel` |
| **导航与布局** | `QuestSidebar`、`QuestSidebarItem`、`QuestNavigationBar`、`QuestTabBar`、`QuestToolbar`、`QuestToolbarWithColor`、`QuestOrnamentToolbar`、`QuestInsetTable`、`QuestTableRow`、`QuestSectionHeader`、`QuestSeparator` |
| **按钮与控件** | `QuestButton`、`QuestSymbolButton`、`QuestLinkButton`、`QuestDropdownButton`、`QuestToggle`、`QuestCheckbox`、`QuestSlider`、`QuestSegmentedControl`、`QuestSelectionItem`、`QuestTooltip` |
| **输入与选择器** | `QuestTextField`、`QuestVerificationCodeField`、`QuestColorPicker`、`QuestDatePicker`、`QuestTimePicker`、`QuestKeyboard` |
| **指示器与弹窗** | `QuestProgressBar`、`QuestActivityIndicator`、`QuestScrollIndicator`、`QuestPageControl`、`QuestPaginationDot`、`QuestPrompt`、`QuestPromptAction` |
| **系统输入法** | `QuestInputMethodService`、`QuestImeLicensesButton`、`QuestImeMicrophonePermissionActivity` |

---

## 运行示例应用（Sample）

使用 Android Studio 打开项目，选择 JDK 17 或 21 作为 Gradle JDK，并安装 Android SDK 36。运行 `sample`，或从终端构建：

```sh
./gradlew :sample:assembleDebug :quest-ui:assembleRelease
adb install -r sample/build/outputs/apk/debug/sample-debug.apk
```

左侧可切换 Examples、Action Sheets and Alerts 和设置。右侧每次点击卡片都会启动一个新的 Android document task，各窗口独立保留浏览状态。语言默认跟随系统，可在设置中切换中文或英文。

---

## Quest UI Keyboard（系统输入法）

输入法服务和外观资源由 `quest-ui` 提供，集成方可继承 `dev.questui.QuestInputMethodService`，并在自己的 `AndroidManifest.xml` 中注册：

```xml
<service android:name=".YourKeyboardService"
    android:exported="true"
    android:label="@string/your_keyboard_name"
    android:permission="android.permission.BIND_INPUT_METHOD">
    <intent-filter>
        <action android:name="android.view.InputMethod" />
    </intent-filter>
    <meta-data android:name="android.view.im" android:resource="@xml/quest_input_method" />
</service>
```

### 中文输入法与语音模型构建（可选）

普通 Gradle 构建默认提供英文键盘。中文构建需要 Android NDK r28c（`28.2.13676358`）：

```sh
./scripts/prepare-quest-rime.sh
./gradlew :quest-ui:assembleRelease :sample:assembleDebug
```

如需运行 `clean`，请先清理再执行 `./scripts/prepare-quest-rime.sh`。产生的 AAR 内含 ARM64 Rime 引擎、全拼方案以及选用的雾凇字表和词库。长按空格键切换中英文。

应用可在设置页面调用 `QuestImeLicensesButton(chinese = ...)` 展示内置的上游开源协议与词库来源。更多输入法细节见 [QUEST_IME_SPEC.md](QUEST_IME_SPEC.md)。

---

## AI 辅助开发（QuestUI MCP Server）

仓库内置了配套的 MCP Server（位于 [`mcp-server/`](mcp-server/)），支持 Antigravity、Cursor、Claude Desktop 等支持 MCP 的客户端直接调用：

- `list_quest_components`：按分类列出全部组件与用途
- `get_component_api`：获取指定组件的精确 Kotlin 签名、枚举值与示例代码
- `get_quest_design_rules`：读取 Horizon OS 窗口玻璃、圆角与交互设计规范
- `scaffold_quest_screen`：生成标准页面骨架（主窗口、独立面板、弹窗、表单、输入法服务）
- `check_quest_ui_code`：静态检查 Compose 代码是否符合 QuestUI 规范

本地构建与接入方式见 [`mcp-server/README.md`](mcp-server/README.md)。

---

## 开源协议与免责声明

本项目基于 **GNU General Public License v3.0 (GPL-3.0)** 开源，完整条款见 [LICENSE](LICENSE)。

第三方组件与词库（如 `librime`、`rime-ice` 等）的许可声明位于 `quest-ui/src/main/assets/quest_licenses/`。

> **免责声明**：本项目为独立的开源实现，与 Apple Inc. 或 Meta Platforms, Inc. 无任何官方关联、背书或授权关系。visionOS 和 Meta Quest / Horizon OS 分别为各自所有者的商标。
