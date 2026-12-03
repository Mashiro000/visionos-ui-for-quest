#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const mcpRoot = path.resolve(__dirname, "..");
const sourceDir = path.resolve(mcpRoot, "..", "quest-ui", "src", "main", "java", "dev", "questui");
const outDir = path.resolve(mcpRoot, "data");
const outFile = path.join(outDir, "components.json");

const FILE_CATEGORY = {
  "VisionGlass.kt": "glass",
  "QuestUi.kt": "layout-and-theme",
  "QuestControls.kt": "controls",
  "QuestMoreControls.kt": "controls",
  "QuestIndicators.kt": "indicators",
  "QuestTextField.kt": "inputs",
  "QuestPickers.kt": "pickers",
  "QuestColorPicker.kt": "pickers",
  "QuestKeyboard.kt": "ime",
  "QuestInputMethodService.kt": "ime",
  "QuestImeLicenses.kt": "ime",
  "QuestImeDictation.kt": "ime",
};

const SUMMARY_HINTS = {
  QuestTheme: "Root Material 3 + Quest visionOS color/typography theme wrapper.",
  configureQuestGlass: "Configures a ComponentActivity window for translucent Horizon OS glass composition and cross-window blur.",
  VisionGlassMaterial: "Glass edge width and reflection intensity material token.",
  LocalVisionGlassMaterial: "CompositionLocal providing VisionGlassMaterial.",
  LocalVisionViewDirection: "CompositionLocal providing optional view direction offset for specular highlights.",
  visionSpecularBorder: "Modifier adding visionOS-style directional specular edge border.",
  VisionGlassSurface: "Translucent glass container surface with specular border.",
  VisionGlassButton: "Interactive glass-styled button surface.",
  QuestPanel: "Standard translucent panel container for grouped content.",
  QuestSidebar: "Left-side spatial navigation sidebar container.",
  QuestSidebarItem: "Selectable row item inside QuestSidebar.",
  QuestNavigationBar: "Top navigation bar with title and leading/trailing actions.",
  QuestTabBar: "Floating spatial tab bar.",
  QuestToolbar: "Bottom/top glass toolbar container.",
  QuestToolbarWithColor: "Glass toolbar container with custom tint color.",
  QuestOrnamentToolbar: "visionOS-style ornament toolbar.",
  QuestInsetTable: "Grouped inset list container.",
  QuestTableRow: "Interactive row inside a QuestPanel or QuestInsetTable.",
  QuestSectionHeader: "Section header label above grouped rows or controls.",
  QuestSeparator: "Subtle horizontal divider line.",
  QuestButton: "Primary/secondary spatial action button (Pill or RoundedRect).",
  QuestSymbolButton: "Circular icon-only spatial button.",
  QuestLinkButton: "Inline text link button.",
  QuestDropdownButton: "Dropdown trigger button with chevron.",
  QuestToggle: "visionOS-style toggle switch.",
  QuestCheckbox: "Checkbox control.",
  QuestSlider: "Spatial slider supporting Mini, Small, Regular, and Large sizes.",
  QuestSegmentedControl: "Multi-option segmented control.",
  QuestSelectionItem: "Selectable chip/option item.",
  QuestTooltip: "Hover/focus tooltip bubble.",
  QuestTextField: "Single/multi-line spatial text input field (Rounded or Pill).",
  QuestVerificationCodeField: "Segmented verification/PIN code input field.",
  QuestColorPicker: "Three-mode color picker supporting GRID, SPECTRUM, and SLIDES.",
  QuestDatePicker: "Spatial date picker.",
  QuestTimePicker: "Spatial time picker.",
  QuestProgressBar: "Determinate linear progress bar.",
  QuestActivityIndicator: "Circular loading spinner.",
  QuestScrollIndicator: "Custom spatial scroll position indicator.",
  QuestPageControl: "Pagination dot strip.",
  QuestPaginationDot: "Individual pagination indicator dot.",
  QuestPrompt: "visionOS-style Alert / Action Sheet dialog container.",
  QuestPromptAction: "Action button for QuestPrompt (12 dp radius across all roles).",
  QuestKeyboard: "Reusable in-Compose spatial keyboard.",
  QuestInputMethodService: "Base Android InputMethodService providing Quest UI Keyboard (English + optional Rime Chinese & ASR).",
  QuestImeLicensesButton: "Button opening the built-in open-source licenses viewer for Quest UI Keyboard.",
  QuestImeMicrophonePermissionActivity: "Helper Activity for requesting microphone permission for IME voice dictation.",
};

function readSignature(lines, startIndex) {
  let sig = lines[startIndex].trim();
  let parenDepth = 0;
  let braceSeen = false;
  let i = startIndex;

  const countParens = (str) => {
    let delta = 0;
    for (const ch of str) {
      if (ch === "(") delta++;
      else if (ch === ")") delta--;
    }
    return delta;
  };

  parenDepth += countParens(sig);
  if (sig.includes("{") && parenDepth <= 0) {
    braceSeen = true;
  }

  // For enums, capture the entire block if short
  if (/^enum\s+class\b/.test(sig)) {
    const collected = [lines[startIndex].trimEnd()];
    let braceDepth = (sig.match(/\{/g) || []).length - (sig.match(/\}/g) || []).length;
    while (braceDepth > 0 && i + 1 < lines.length && collected.length < 30) {
      i++;
      const l = lines[i];
      collected.push(l.trimEnd());
      braceDepth += (l.match(/\{/g) || []).length - (l.match(/\}/g) || []).length;
    }
    return collected.join("\n").trim();
  }

  const collected = [lines[startIndex].trimEnd()];
  while (!braceSeen && i + 1 < lines.length && collected.length < 25) {
    const cur = lines[i].trim();
    if (
      parenDepth <= 0 &&
      (cur.endsWith("{") ||
        cur.endsWith(")") ||
        cur.includes("=") && !cur.endsWith("=") && !cur.endsWith(","))
    ) {
      break;
    }
    i++;
    const nextLine = lines[i];
    collected.push(nextLine.trimEnd());
    parenDepth += countParens(nextLine);
    if (nextLine.includes("{") && parenDepth <= 0) {
      braceSeen = true;
    }
  }

  let joined = collected.join("\n").trim();
  // Trim trailing opening brace body starter for cleaner display
  joined = joined.replace(/\s*\{\s*$/, "").trim();
  return joined;
}

function extractFromFile(filePath) {
  const fileName = path.basename(filePath);
  const content = fs.readFileSync(filePath, "utf8");
  const lines = content.split(/\r?\n/);
  const items = [];

  for (let i = 0; i < lines.length; i++) {
    const raw = lines[i];
    if (raw.startsWith(" ") || raw.startsWith("\t")) continue;
    const trimmed = raw.trim();
    if (!trimmed || trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) continue;
    if (/^(private|internal)\b/.test(trimmed)) continue;

    const match = trimmed.match(
      /^(?:public\s+)?(?:(?:data|enum|sealed|open|abstract|value)\s+)?(class|object|interface|fun|val)\s+(?:[A-Za-z0-9_<>?,.\s]+\.)?([A-Za-z0-9_]+)/
    );
    if (!match) continue;

    const kindWord = match[1];
    const name = match[2];
    const prevLine = i > 0 ? lines[i - 1].trim() : "";
    const prev2Line = i > 1 ? lines[i - 2].trim() : "";
    const isComposable = prevLine.includes("@Composable") || prev2Line.includes("@Composable");

    let kind = kindWord;
    if (isComposable && kindWord === "fun") kind = "composable";
    else if (/^enum\s+class\b/.test(trimmed)) kind = "enum";
    else if (/^data\s+class\b/.test(trimmed)) kind = "data_class";
    else if (kindWord === "fun" && trimmed.includes(".")) kind = "extension_fun";

    const signature = (isComposable ? "@Composable\n" : "") + readSignature(lines, i);

    items.push({
      name,
      kind,
      package: "dev.questui",
      category: FILE_CATEGORY[fileName] || "other",
      file: `quest-ui/src/main/java/dev/questui/${fileName}`,
      line: i + 1,
      summary: SUMMARY_HINTS[name] || `${kind} in ${fileName}`,
      signature,
    });
  }

  return items;
}

if (!fs.existsSync(sourceDir)) {
  console.error(`Source directory not found: ${sourceDir}`);
  process.exit(1);
}

const ktFiles = fs
  .readdirSync(sourceDir)
  .filter((f) => f.endsWith(".kt"))
  .sort();

const allItems = [];
for (const file of ktFiles) {
  allItems.push(...extractFromFile(path.join(sourceDir, file)));
}

fs.mkdirSync(outDir, { recursive: true });
const payload = {
  package: "dev.questui",
  generatedAt: new Date().toISOString(),
  count: allItems.length,
  items: allItems,
};
fs.writeFileSync(outFile, JSON.stringify(payload, null, 2) + "\n", "utf8");
console.log(`Extracted ${allItems.length} public declarations to ${path.relative(mcpRoot, outFile)}`);
