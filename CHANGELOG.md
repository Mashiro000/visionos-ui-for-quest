# Changelog

本文档记录 `QuestUI (visionos-ui-for-quest)` 各版本的重要功能新增、交互优化与修复。

## [v0.2.0] - 2027-01-01

### 新增功能

- **Tab Bar 防遮挡下沉模式（空间 Z 轴自适应）**
  - 在外观设置与 Tab Bar 示例页新增 **「TabBar 收起时下沉」** 开关（`tabBarSinkWhenCollapsed`）。
  - 开启后，未展开状态的侧边空间 Tab Bar 默认处于 `-1` 层级高度（`-OffsetStep.Near`，位于主窗口后方），避免遮挡主窗口边缘内容；当手柄射线/指针悬停或聚焦时自动上浮至前景高度并平滑展开，移开后恢复下沉。
- **全新弹性实时模糊下拉菜单（`QuestDropdownMenu`）**
  - 新增 `QuestMenuHost`、`QuestDropdownMenu`、`QuestAnchoredMenu`、`QuestMenuSurface`、`QuestMenuRow`、`QuestMenuDivider` 及 `QuestMenuDepthSubpage`。
  - 支持同窗口锚点自适应定位、弹性缩放展开/收起动画、基于 Haze 的实时背景模糊、物理混合模式高光描边、柔和阴影与空间滚动条。
  - 支持内联二级子页面切换动画（空间纵深缩放 + 光学模糊过渡），并在 `MenusGallery` 与 `MoreControlsGallery` 中提供交互示例。
- **主屏幕（Home）空间交互与动画全面升级**
  - **长按编辑与抖动动画**：长按应用图标进入编辑模式并播放 visionOS 风格图标抖动（Jiggle）动画，顶部同步弹出悬浮「完成」操作条。
  - **应用更多菜单动画**：新增 `HomeAppActionMenu`，提供带过渡动画的应用快捷操作菜单。
  - **文件夹系统与动画**：新增 `HomeFolderOverlay` 与 `HomeLayoutStore`，支持拖拽合并应用创建文件夹、文件夹展开/收起空间动画、文件夹内应用重排与拖出以及布局持久化。
  - **分页切换与景深动画优化**：优化主屏幕分页切换与立体景深退让（`HomeStereoRetreat`、`HomeIconDepthSurface`）动画表现。
  - **主屏幕自定义设置增强**：支持多种图标排序方式（手动排列、名称升序/降序、文件夹优先、按近 30 天使用时长）、布局锁定、拖拽辅助线开关与拖拽回弹力度调节。
- **单窗口背景模糊示例页（`WindowBlurGallery`）**
  - 在示例应用中新增「窗口背景模糊」页面，支持实时开关模糊与调节窗口不透明度，并附带透明主题、`AndroidManifest.xml` 元数据与 `configureQuestGlass()` 接入指引。
- **Quest UI Keyboard 系统输入法增强**
  - 新增表情与颜文字面板（`QuestEmojiPanel`，支持多分类与颜文字）、扩展符号面板（`QuestSymbolPanel`）及最近使用记录（`QuestImeRecents`）。
  - 新增按键音效播放器（`QuestKeySoundPlayer`）与统一偏好配置（`QuestImePrefs`），支持多输入方案短标签、简繁切换、快捷数字行、剪贴板历史、悬停触觉反馈与物理键盘仅显示候选栏模式。

### 改进与变更

- **开源协议切换为 MIT**：项目自有代码由 GPL-3.0 调整为 MIT License，并完善 JitPack / Maven 发布 POM 元数据。
- **输入框与中文输入法启动优化**：改进 `QuestTextField` 交互与中文输入法冷启动体验。

---

## [v0.1.0] - 2026-12-03

- 首次开源发布 QuestUI（Meta Quest / Horizon OS 的 visionOS 风格 Jetpack Compose UI 组件库）。
- 包含完整核心空间组件、实机截图画廊、JitPack/Maven 发布配置及 QuestUI MCP Server。
