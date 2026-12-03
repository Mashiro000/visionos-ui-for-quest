#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";
import { McpServer } from "@modelcontextprotocol/sdk/server/mcp.js";
import { StdioServerTransport } from "@modelcontextprotocol/sdk/server/stdio.js";
import { z } from "zod";

interface ComponentEntry {
  name: string;
  kind: string;
  package: string;
  category: string;
  file: string;
  line: number;
  summary: string;
  signature: string;
}

interface ComponentCatalog {
  package: string;
  generatedAt: string;
  count: number;
  items: ComponentEntry[];
}

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const catalogPath = path.resolve(__dirname, "..", "data", "components.json");

function loadCatalog(): ComponentCatalog {
  const raw = fs.readFileSync(catalogPath, "utf8");
  return JSON.parse(raw) as ComponentCatalog;
}

const DESIGN_RULES_MARKDOWN = `# QuestUI Design & Horizon OS Rules

1. **Horizon OS Window Corners & Glass Composition**
   - Let Horizon OS apply the outer corners and clipping to every standalone 2D Activity window.
   - Fill the Activity root edge-to-edge (\`Modifier.fillMaxSize()\`) and call \`configureQuestGlass()\` in \`ComponentActivity.onCreate()\` before \`setContent { ... }\`.
   - Do **not** clip or round the outermost Activity root surface yourself; apply Compose shapes, \`VisionGlassSurface\`, and \`Modifier.visionSpecularBorder(...)\` on the controls and surfaces *inside* the window.

2. **Theme Wrapping**
   - Wrap all QuestUI content in \`QuestTheme { ... }\` so colors, typography, and glass material locals are provided consistently.

3. **Alerts & Action Sheets (12 dp Button Radius)**
   - Use \`QuestPrompt\` and \`QuestPromptAction\` for alerts and action sheets.
   - Every alert and action sheet button — including Primary, Secondary/Cancel, and Destructive roles — uses a **12 dp corner radius** in every interaction state.

4. **Glass & Specular Edges**
   - Use \`VisionGlassSurface\` / \`QuestPanel\` for translucent spatial surfaces and \`VisionGlassButton\` / \`QuestButton\` for interactive controls.
   - Use \`LocalVisionGlassMaterial\` and \`LocalVisionViewDirection\` if customizing edge thickness or directional specular highlights.

5. **Multi-Window & System IME**
   - Standalone panels on Meta Quest should run as resizable Activities / Android document tasks so Horizon OS manages placement and side-by-side layout.
   - To integrate Quest UI Keyboard as a system IME, subclass \`dev.questui.QuestInputMethodService\` and register it in \`AndroidManifest.xml\` with \`android.permission.BIND_INPUT_METHOD\` and \`@xml/quest_input_method\`.
`;

const SCAFFOLDS: Record<string, string> = {
  "main-window": `package com.example.questapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.questui.QuestPanel
import dev.questui.QuestSidebar
import dev.questui.QuestSidebarItem
import dev.questui.QuestTableRow
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureQuestGlass()
        setContent {
            QuestTheme {
                var selected by remember { mutableStateOf("Home") }
                // Fill edge-to-edge; Horizon OS clips outer window corners.
                Row(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    QuestSidebar {
                        QuestSidebarItem(
                            label = "Home",
                            selected = selected == "Home",
                            onClick = { selected = "Home" },
                        )
                        QuestSidebarItem(
                            label = "Settings",
                            selected = selected == "Settings",
                            onClick = { selected = "Settings" },
                        )
                    }
                    Box(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                        QuestPanel {
                            QuestTableRow(label = "Selected: $selected", onClick = {})
                        }
                    }
                }
            }
        }
    }
}`,

  panel: `package com.example.questapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.questui.QuestNavigationBar
import dev.questui.QuestPanel
import dev.questui.QuestTableRow
import dev.questui.QuestTheme
import dev.questui.configureQuestGlass

class DetailPanelActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureQuestGlass()
        setContent {
            QuestTheme {
                Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                    QuestNavigationBar(title = "Details")
                    QuestPanel(modifier = Modifier.padding(top = 12.dp)) {
                        QuestTableRow(label = "Appearance", onClick = {})
                        QuestTableRow(label = "Privacy", onClick = {})
                    }
                }
            }
        }
    }
}`,

  alert: `import androidx.compose.runtime.Composable
import dev.questui.QuestPrompt
import dev.questui.QuestPromptAction
import dev.questui.QuestPromptRole

@Composable
fun DeleteConfirmationPrompt(
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    // QuestPromptAction enforces the 12.dp button radius across PRIMARY, SECONDARY, and DESTRUCTIVE roles.
    QuestPrompt(
        title = "Delete Item?",
        message = "This action cannot be undone.",
    ) {
        QuestPromptAction(
            label = "Delete",
            role = QuestPromptRole.DESTRUCTIVE,
            onClick = onConfirm,
        )
        QuestPromptAction(
            label = "Cancel",
            role = QuestPromptRole.SECONDARY,
            onClick = onCancel,
        )
    }
}`,

  form: `import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.questui.QuestButton
import dev.questui.QuestPanel
import dev.questui.QuestSectionHeader
import dev.questui.QuestSlider
import dev.questui.QuestTextField
import dev.questui.QuestToggle

@Composable
fun SpatialSettingsForm() {
    var name by remember { mutableStateOf("") }
    var spatialAudio by remember { mutableStateOf(true) }
    var brightness by remember { mutableFloatStateOf(0.7f) }

    QuestPanel {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            QuestSectionHeader(title = "Preferences")
            QuestTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Display Name",
                modifier = Modifier.fillMaxWidth(),
            )
            QuestToggle(
                checked = spatialAudio,
                onCheckedChange = { spatialAudio = it },
            )
            QuestSlider(
                value = brightness,
                onValueChange = { brightness = it },
            )
            QuestButton(
                label = "Save",
                onClick = { /* persist */ },
            )
        }
    }
}`,

  "ime-service": `// 1. Kotlin service
package com.example.questapp

import dev.questui.QuestInputMethodService

class AppKeyboardService : QuestInputMethodService()

/* 2. AndroidManifest.xml registration:
<service
    android:name=".AppKeyboardService"
    android:exported="true"
    android:label="@string/app_keyboard_name"
    android:permission="android.permission.BIND_INPUT_METHOD">
    <intent-filter>
        <action android:name="android.view.InputMethod" />
    </intent-filter>
    <meta-data
        android:name="android.view.im"
        android:resource="@xml/quest_input_method" />
</service>
*/`,
};

const server = new McpServer({
  name: "questui-mcp",
  version: "0.1.0",
});

server.tool(
  "list_quest_components",
  "List public components, modifiers, and APIs in QuestUI (dev.questui), optionally filtered by category.",
  {
    category: z
      .enum(["all", "glass", "layout-and-theme", "controls", "indicators", "inputs", "pickers", "ime"])
      .optional()
      .default("all")
      .describe("Optional component category filter."),
  },
  async ({ category }) => {
    const catalog = loadCatalog();
    const filtered =
      category === "all"
        ? catalog.items
        : catalog.items.filter((item) => item.category === category);

    const grouped = new Map<string, ComponentEntry[]>();
    for (const item of filtered) {
      const list = grouped.get(item.category) ?? [];
      list.push(item);
      grouped.set(item.category, list);
    }

    const lines: string[] = [
      `QuestUI Public API (${filtered.length} declarations, package \`${catalog.package}\`):`,
      "",
    ];
    for (const [cat, items] of grouped) {
      lines.push(`## ${cat}`);
      for (const item of items) {
        lines.push(`- \`${item.name}\` (${item.kind}): ${item.summary}`);
      }
      lines.push("");
    }

    return {
      content: [{ type: "text", text: lines.join("\n").trim() }],
    };
  }
);

server.tool(
  "get_component_api",
  "Get the exact Kotlin signature, related enums/data classes, and source location for a QuestUI component.",
  {
    name: z.string().min(1).describe("Exact or partial component/API name, e.g. QuestButton, VisionGlassSurface, QuestColorPicker."),
  },
  async ({ name }) => {
    const catalog = loadCatalog();
    const needle = name.trim().toLowerCase();

    const exact = catalog.items.filter((i) => i.name.toLowerCase() === needle);
    const matches =
      exact.length > 0
        ? exact
        : catalog.items.filter(
            (i) => i.name.toLowerCase().includes(needle) || i.summary.toLowerCase().includes(needle)
          );

    if (matches.length === 0) {
      return {
        content: [
          {
            type: "text",
            text: `No QuestUI component matched "${name}". Call \`list_quest_components\` to see all available APIs.`,
          },
        ],
      };
    }

    const primaryFiles = new Set(matches.map((m) => m.file));
    const relatedTypes = catalog.items.filter(
      (i) =>
        primaryFiles.has(i.file) &&
        (i.kind === "enum" || i.kind === "data_class") &&
        !matches.some((m) => m.name === i.name && m.line === i.line)
    );

    const sections: string[] = [];
    for (const m of matches) {
      sections.push(
        `### \`${m.name}\` (${m.kind})`,
        `- **Import**: \`import ${m.package}.${m.name}\``,
        `- **Source**: \`${m.file}:${m.line}\``,
        `- **Summary**: ${m.summary}`,
        "",
        "```kotlin",
        m.signature,
        "```",
        ""
      );
    }

    if (relatedTypes.length > 0) {
      sections.push("## Related Types in Same File", "");
      for (const rel of relatedTypes) {
        sections.push(
          `### \`${rel.name}\` (${rel.kind})`,
          "```kotlin",
          rel.signature,
          "```",
          ""
        );
      }
    }

    return {
      content: [{ type: "text", text: sections.join("\n").trim() }],
    };
  }
);

server.tool(
  "get_quest_design_rules",
  "Return the authoritative Horizon OS window glass, corner clipping, alert button radius, and QuestUI usage rules.",
  {},
  async () => ({
    content: [{ type: "text", text: DESIGN_RULES_MARKDOWN }],
  })
);

server.tool(
  "scaffold_quest_screen",
  "Generate a spec-compliant QuestUI starter template for a common screen or service pattern.",
  {
    screenType: z
      .enum(["main-window", "panel", "alert", "form", "ime-service"])
      .describe("Type of screen or integration to scaffold."),
  },
  async ({ screenType }) => {
    const code = SCAFFOLDS[screenType];
    return {
      content: [
        {
          type: "text",
          text: `### QuestUI Scaffold: \`${screenType}\`\n\n\`\`\`kotlin\n${code}\n\`\`\``,
        },
      ],
    };
  }
);

server.tool(
  "check_quest_ui_code",
  "Statically check a Kotlin/Compose snippet for common QuestUI and Horizon OS design-rule violations.",
  {
    code: z.string().min(1).describe("Kotlin / Jetpack Compose source code to validate."),
  },
  async ({ code }) => {
    const catalog = loadCatalog();
    const knownNames = new Set(catalog.items.map((i) => i.name));
    const issues: string[] = [];

    const isActivity = /\bComponentActivity\b/.test(code) || /\bsetContent\s*\{/.test(code);
    if (isActivity && !/\bconfigureQuestGlass\s*\(/.test(code)) {
      issues.push(
        "- **Missing `configureQuestGlass()`**: Activity code should call `configureQuestGlass()` in `onCreate` before `setContent` so Horizon OS composites the translucent glass window."
      );
    }

    if (isActivity && !/\bQuestTheme\s*\{/.test(code)) {
      issues.push(
        "- **Missing `QuestTheme`**: Wrap root Compose content in `QuestTheme { ... }`."
      );
    }

    if (isActivity && /Modifier\.fillMaxSize\(\)\s*\.clip\(\s*RoundedCornerShape/.test(code)) {
      issues.push(
        "- **Outer window clipping conflict**: Do not clip the outermost Activity root with `RoundedCornerShape`. Let Horizon OS apply outer window corners and clipping."
      );
    }

    if (/\bQuestPrompt\b/.test(code) && /RoundedCornerShape\(\s*(?!12\.dp\b)\d+\.dp\s*\)/.test(code)) {
      issues.push(
        "- **Alert button radius mismatch**: All alert and action sheet buttons (including Cancel and Destructive) must use `12.dp` radius (prefer `QuestPromptAction`)."
      );
    }

    // Check unknown Quest* or VisionGlass* symbols referenced in code
    const referenced = new Set<string>();
    const symRegex = /\b(Quest[A-Z][A-Za-z0-9_]*|VisionGlass[A-Z][A-Za-z0-9_]*)\b/g;
    let m: RegExpExecArray | null;
    while ((m = symRegex.exec(code)) !== null) {
      referenced.add(m[1]);
    }
    const unknown = [...referenced].filter((sym) => !knownNames.has(sym));
    if (unknown.length > 0) {
      issues.push(
        `- **Unknown QuestUI symbol(s)**: ${unknown.map((s) => `\`${s}\``).join(", ")}. Call \`list_quest_components\` to verify exact names.`
      );
    }

    if (issues.length === 0) {
      return {
        content: [
          {
            type: "text",
            text: "No QuestUI / Horizon OS rule violations detected.",
          },
        ],
      };
    }

    return {
      content: [
        {
          type: "text",
          text: `Found ${issues.length} potential issue(s):\n\n${issues.join("\n")}`,
        },
      ],
    };
  }
);

async function main() {
  const transport = new StdioServerTransport();
  await server.connect(transport);
}

main().catch((err) => {
  console.error("QuestUI MCP server failed to start:", err);
  process.exit(1);
});
