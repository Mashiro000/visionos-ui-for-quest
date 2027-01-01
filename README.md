# QuestUI (`visionos-ui-for-quest`)

面向 Meta Quest（Horizon OS）2D Android 应用的 Kotlin / Jetpack Compose 空间 UI 组件库，在 Quest 上实现 **visionOS 风格**的玻璃质感、高光描边、空间交互控件与系统输入法。

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

> **A Kotlin / Jetpack Compose UI library** bringing visionOS-style glassmorphism, specular edges, spatial controls, and a built-in bilingual IME to Meta Quest (Horizon OS) 2D Android apps.

---

## 实机效果预览（Meta Quest 3）

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/color-picker.png" alt="QuestColorPicker" height="220" /><br />
      <b>颜色选择器</b><br />
      <sub><code>QuestColorPicker</code>（色格 / 光谱 / 滑块）</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/pickers.jpg" alt="QuestDatePicker and QuestTimePicker" height="220" /><br />
      <b>日期与时间选择器</b><br />
      <sub><code>QuestDatePicker</code> · <code>QuestTimePicker</code></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/keyboard-pinyin.jpg" alt="Quest UI Keyboard Pinyin IME" height="220" /><br />
      <b>中英文系统输入法</b><br />
      <sub><code>QuestInputMethodService</code> · <code>QuestKeyboard</code></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/text-field.jpg" alt="QuestTextField" height="200" /><br />
      <b>文本输入框</b><br />
      <sub><code>QuestTextField</code>（圆角矩形 / 胶囊形）</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/shareplay-sheet.jpg" alt="SharePlay Floating Panel" height="200" /><br />
      <b>玻璃浮层与空间按钮</b><br />
      <sub><code>VisionGlassSurface</code> · <code>QuestButton</code> · <code>QuestSymbolButton</code></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/menus.png" alt="Menus and Sections" height="200" /><br />
      <b>菜单与分区列表</b><br />
      <sub><code>QuestSectionHeader</code> · <code>QuestSeparator</code> · <code>QuestSelectionItem</code></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/lists.png" alt="Sidebar and Lists" height="190" /><br />
      <b>侧边栏与分组列表</b><br />
      <sub><code>QuestSidebar</code> · <code>QuestInsetTable</code> · <code>QuestTableRow</code></sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/navigation-bars.png" alt="Navigation Bars" height="190" /><br />
      <b>导航栏（多种布局变体）</b><br />
      <sub><code>QuestNavigationBar</code>（头像 / 搜索 / 按钮）</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/navigation-bars-modal.png" alt="Modal Navigation Bars" height="190" /><br />
      <b>返回悬停与模态导航栏</b><br />
      <sub><code>QuestNavigationBar</code> · <code>QuestSymbolButton</code></sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/segmented-control.png" alt="QuestSegmentedControl" width="360" /><br />
  <b>分段控件</b> · <sub><code>QuestSegmentedControl</code>（高光描边与悬停态）</sub>
</p>

---

## 核心特性

- **visionOS 风格玻璃材质**：结合 Horizon OS 窗口合成与跨窗口模糊（`configureQuestGlass()`），提供 `VisionGlassSurface`、`VisionGlassButton`、`VisionGlassMaterial` 与高光边框 `Modifier.visionSpecularBorder`。
- **完整空间控件库**：覆盖侧边栏、导航栏、标签栏（支持收起下沉防遮挡、悬停自动上浮展开）、悬浮工具栏、按钮、开关、复选框、滑块、分段控件、弹性模糊下拉菜单、日期/时间选择器、三模式取色器（Grid / Spectrum / Slides）、文本与验证码输入框、进度与加载指示器、Alert / Action Sheet 弹窗。
- **Horizon OS 独立多窗口与主屏幕示例**：示例程序完整演示了独立 document task 窗口、单窗口系统背景模糊、独立浏览状态保留，以及带长按抖动编辑、更多操作菜单动画、分页切换动画与文件夹合并/展开动画的空间主屏幕。
- **内置 Quest UI Keyboard（系统输入法）**：提供可复用 Compose 键盘 `QuestKeyboard` 与可继承的系统输入法服务 `QuestInputMethodService`，支持英文、基于 Rime + 雾凇拼音的中文输入、离线语音听写、表情/颜文字与符号面板、按键音效及最近使用记录。
- **配套 MCP Server**：内置 `mcp-server/`，支持 AI 编程助手直接查询组件真实签名、设计规范、页面脚手架与代码检查，确保生成 UI 准确还原效果。

---

## 采用组件库设计

| 项目 | 简介 | QuestUI 的应用 |
| --- | --- | --- |
| [OmniQuest](https://github.com/Mashiro000/OmniQuest) | Meta Quest 工具箱与空间启动器，集成 Quest 优化的 Shizuku、应用安装与权限管理、单应用音量、按键映射、OmniBoost 游戏调校和 OmniLink 手机互联及 4K 网页投屏。 | 用 QuestUI 的 Jetpack Compose 组件实现玻璃界面、空间控件和独立工具窗口。[Quest 3 实机截图](https://github.com/Mashiro000/OmniQuest#quest-3-实机截图) |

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
    implementation("com.github.Mashiro000.visionos-ui-for-quest:quest-ui:0.2.0")
}
```

> **本地联调方式**：在同仓库中可直接使用 `implementation(project(":quest-ui"))`；跨项目本地引用可运行 `./gradlew :quest-ui:publishToMavenLocal`，再添加 `mavenLocal()` 与 `implementation("com.github.Mashiro000:quest-ui:0.2.0")`。POM 已包含 MIT 协议元数据，支持 `AboutLibraries` / `oss-licenses-plugin` 自动收集开源许可。完整版本变更记录见 [CHANGELOG.md](CHANGELOG.md)。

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

> **Horizon OS 窗口规范与单窗口背景模糊**：独立 2D Activity 窗口的外层圆角与裁剪由 Horizon OS 负责。Activity 根视图应铺满边到边并交由系统合成玻璃，圆角与高光边框应作用于内部容器和控件。Alert 与 Action Sheet 的所有按钮（含 Cancel 与 Destructive）统一采用 `12.dp` 圆角。
>
> 要启用 Quest 单窗口系统背景模糊，需同时配置三项：① Activity 使用透明主题（`android:windowIsTranslucent="true"`）；② 在 `AndroidManifest.xml` 对应 `<activity>` 中声明 `com.oculus.vrshell.supports_blend_effects=true` 与 `com.oculus.vrshell.supports_panel_shading=true`；③ 在 `onCreate()` 调用 `configureQuestGlass(blurRadiusPx = 80)`。由于系统模糊开启后无法自由动态撤掉，如需运行时提供「关闭模糊」开关，只需在根视图覆盖完全不透明底色（`alpha = 1f`）即可（详见示例中的「窗口背景模糊」页面）。

---

## 支持的全部组件与公开 API（`dev.questui.*`）

以下列出 `quest-ui` 模块当前提供的全部公开组件、玻璃材质 API、交互枚举与系统输入法能力：

### 1. 主题、窗口与玻璃材质（Glass & Theme）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestTheme` | Composable | 根主题包装器，提供 visionOS 风格配色、排版与材质本地配置 |
| `ComponentActivity.configureQuestGlass(blurRadiusPx)` | 扩展函数 | 配置半透明窗口交由 Horizon OS 合成，并请求系统跨窗口背景模糊 |
| `VisionGlassSurface` | Composable | 带视角高光描边的半透明玻璃容器 |
| `VisionGlassButton` | Composable | 带玻璃质感与交互态的按钮表面 |
| `Modifier.visionSpecularBorder(...)` | Modifier | 为任意 Compose 容器叠加方向性高光玻璃描边 |
| `VisionGlassMaterial` | Data Class | 玻璃描边宽度（`edgeWidth`）与高光反射强度（`reflection`）配置 |
| `LocalVisionGlassMaterial` / `LocalVisionViewDirection` | CompositionLocal | 全局下发玻璃材质与视角高光方向 |
| `QuestPanel` | Composable | 标准空间玻璃内容面板容器 |

### 2. 导航、工具栏与列表布局（Navigation & Layout）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestSidebar` / `QuestSidebarItem` | Composable | 左侧空间导航侧边栏与可选中导航项 |
| `QuestNavigationBar` | Composable | 顶部导航栏（支持标题、返回、搜索、头像、操作按钮与模态样式） |
| `QuestTabBar` | Composable | 空间悬浮标签栏 |
| `QuestToolbar` / `QuestToolbarWithColor` | Composable | 玻璃工具栏（支持默认材质或自定义色调） |
| `QuestOrnamentToolbar` | Composable | visionOS 风格悬浮装饰工具栏（Ornament） |
| `QuestInsetTable` / `QuestTableRow` | Composable | 分组内嵌列表容器与交互行 |
| `QuestSectionHeader` | Composable | 列表与表单分区标题 |
| `QuestSeparator` | Composable | 细分隔线 |

### 3. 按钮与空间交互控件（Buttons & Controls）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestButton` | Composable | 空间操作按钮（支持 `QuestButtonShape.Pill` / `RoundedRect`、`QuestButtonSize`、`QuestButtonPreview`） |
| `QuestSymbolButton` | Composable | 圆形纯图标按钮（支持多种 `QuestSymbolButtonSize`） |
| `QuestLinkButton` | Composable | 文本链接按钮 |
| `QuestDropdownButton` | Composable | 带下拉箭头的菜单触发按钮（支持多种 `QuestDropdownSize`） |
| `QuestMenuHost` / `QuestDropdownMenu` | Composable | 同窗口弹性展开的实时模糊玻璃下拉菜单（支持锚点自适应、弹簧缩放与滚动条） |
| `QuestAnchoredMenu` / `QuestMenuSurface` | Composable | 底层锚定玻璃菜单浮层与容器（支持实时 Haze 模糊、物理混合模式高光与柔和阴影） |
| `QuestMenuRow` / `QuestMenuDivider` | Composable | 玻璃下拉菜单行（图标、副标题、勾选槽、右侧箭头、危险态）与分隔线 |
| `QuestMenuDepthSubpage` | Composable | 菜单内联二级子页面切换容器（空间纵深缩放 + 光学模糊过渡） |
| `QuestToggle` | Composable | visionOS 风格开关 |
| `QuestCheckbox` | Composable | 复选框 |
| `QuestSlider` | Composable | 空间滑块（支持 `QuestSliderSize`：`Mini` / `Small` / `Regular` / `Large`） |
| `QuestSegmentedControl` | Composable | 多选项分段控件 |
| `QuestSelectionItem` | Composable | 可选中菜单项 / 选项条目 |
| `QuestTooltip` | Composable | 悬停提示气泡 |
| `QuestControlPreview` | Enum | 控件交互预览态（`Idle` / `Hover` / `Pressed` / `Disabled`） |

### 4. 输入框与选择器（Inputs & Pickers）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestTextField` | Composable | 空间文本输入框（支持 `QuestTextFieldShape.Rounded` / `Pill` 及悬停/禁用态） |
| `QuestVerificationCodeField` | Composable | 分格验证码 / PIN 输入框 |
| `QuestColorPicker` | Composable | 三模式取色器（`QuestColorPickerMode`：`GRID` / `SPECTRUM` / `SLIDES`，支持透明度、色板与自定义本地化 `QuestColorPickerLabels`） |
| `QuestDatePicker` | Composable | 空间日历日期选择器 |
| `QuestTimePicker` | Composable | 空间滚轮时间选择器 |

### 5. 指示器与弹窗提醒（Indicators & Prompts）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestProgressBar` | Composable | 线性进度条（支持深/浅背景适配） |
| `QuestActivityIndicator` | Composable | 环形加载指示器 |
| `QuestScrollIndicator` | Composable | 空间滚动条指示器 |
| `QuestPageControl` / `QuestPaginationDot` | Composable | 分页指示器圆点条（支持 `QuestPaginationDotKind`：`Selected` / `Default` / `Medium` / `Small`） |
| `QuestPrompt` / `QuestPromptAction` | Composable | Alert 与 Action Sheet 弹窗（`QuestPromptRole`：`PRIMARY` / `SECONDARY` / `DESTRUCTIVE`，全状态统一 `12.dp` 按钮圆角） |

### 6. 键盘与系统输入法（Keyboard & IME）
| 组件 / API | 类型 | 说明 |
| :--- | :--- | :--- |
| `QuestKeyboard` | Composable | 可嵌入 Compose 页面的空间键盘（支持候选词、语音回调与 `QuestKeyboardLabels`） |
| `QuestInputMethodService` | Open Class | 可继承的 Android 系统输入法服务（英文 + 可选 Rime 中文全拼与离线语音听写） |
| `QuestImeLicensesButton` | Composable | 一键打开输入法上游开源许可与词库声明页面 |
| `QuestImeMicrophonePermissionActivity` | Activity | 系统输入法语音听写麦克风权限请求辅助 Activity |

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

本项目自有代码采用 **MIT 协议**，允许商业使用和闭源分发。分发副本或实质性部分时须保留版权及许可声明，完整条款见 [LICENSE](LICENSE)。

第三方组件与词库仍适用各自的许可。闭源分发前请核对打包内容，尤其是采用 GPL-3.0-only 的雾凇拼音词表。第三方组件与词库（如 `librime`、`rime-ice` 等）的许可声明位于 `quest-ui/src/main/assets/quest_licenses/`。

> **免责声明**：本项目为独立的开源实现，与 Apple Inc. 或 Meta Platforms, Inc. 无任何官方关联、背书或授权关系。visionOS 和 Meta Quest / Horizon OS 分别为各自所有者的商标。
