# QuestUI MCP Server (`questui-mcp`)

面向 **QuestUI**（Meta Quest / Horizon OS 上实现 visionOS 风格 UI 的 Compose 组件库）的 Model Context Protocol (MCP) Server。

接入后，AI 编程助手可以直接查询组件真实签名、设计规范与标准页面骨架，减少幻觉并保证还原度。

## 提供的 Tools

| Tool | 说明 |
| :--- | :--- |
| `list_quest_components` | 按分类（`glass`、`layout-and-theme`、`controls`、`indicators`、`inputs`、`pickers`、`ime`）列出全部公开 API |
| `get_component_api` | 返回指定组件的精确 Kotlin 签名、关联枚举/数据类与源码位置 |
| `get_quest_design_rules` | 返回 Horizon OS 玻璃合成、外层圆角裁剪、Alert 12dp 圆角等硬性规范 |
| `scaffold_quest_screen` | 按场景（`main-window`、`panel`、`alert`、`form`、`ime-service`）生成标准代码模板 |
| `check_quest_ui_code` | 静态检查 Compose 代码片段是否遗漏 `configureQuestGlass()`、`QuestTheme` 或违反窗口规范 |

## 本地构建

```sh
cd mcp-server
npm install
npm run build
```

> `npm run build` 会先运行 `scripts/extract-components.mjs`，直接从 `../quest-ui/src/main/java/dev/questui/*.kt` 提取最新公开 API 到 `data/components.json`，再编译 TypeScript。

## 客户端接入配置

### 本地路径方式（开发 / 自用）

在 Antigravity / Cursor / Claude Desktop 的 MCP 配置中添加：

```json
{
  "mcpServers": {
    "questui": {
      "command": "node",
      "args": ["/你的项目绝对路径/mcp-server/dist/index.js"]
    }
  }
}
```

### 发布到 npm 后的零配置方式

在 `mcp-server/` 执行 `npm publish` 后，使用者只需配置：

```json
{
  "mcpServers": {
    "questui": {
      "command": "npx",
      "args": ["-y", "questui-mcp"]
    }
  }
}
```
