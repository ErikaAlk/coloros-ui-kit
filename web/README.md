# 网页组件

ColorOS 17 设计库的 React 组件。交互行为用 Radix UI 和 Floating UI，动效用 Motion，轻提示用 Sonner，拖拽排序用 dnd kit，图表用 Recharts，图标用 Lucide，样式为 Tailwind CSS 4。组件按 shadcn/ui 的方式分发：应用把源码拷进自己的项目后再改。规范见 `spec/12`、`spec/13`。

## 主题

`src/styles/tokens.g.css` 由 `python tools/gen_tokens.py` 从 `tokens/coloros17.json` 生成，不要手改：

- `:root` 与 `.dark` 里是 `--co-*` 变量，弹簧已烘成 `linear()` 曲线与时长；
- `[data-theme-color="orange"]` 等选择器切换 COUI 主题色；
- `@theme inline` 把颜色、字阶、圆角、断点、缓动登记给 Tailwind，并映射 shadcn 的语义名（`bg-background`、`text-muted-foreground`、`ring` 等），拷来的 shadcn 组件也能直接用 COUI 颜色。

应用的入口样式写：

```css
@import 'tailwindcss';
@import './coloros/tokens.g.css';
```

再参照 `src/styles/index.css` 带上密度变量、`co-press`、`co-state`、`co-float` 等工具类和减少动态效果规则。深色由 `<html class="dark">` 切换。

## 拷入组件

```bash
npm run registry            # 生成 dist/r/*.json
npx shadcn add <注册表地址>/coloros-base.json <注册表地址>/button.json
```

`coloros-base` 带 token、`cn`、动效与定位规则、窗口分级；其余组件按需加入。

| 组件 | 文件 |
|---|---|
| 按钮、图标按钮 | `button.tsx` |
| 开关、复选框、单选行、分段按钮、标签、滑块 | `controls.tsx` |
| 输入框、多行输入、搜索 | `field.tsx` |
| 时间输入（24 小时制，数字输入加滚轮） | `time-field.tsx` |
| 分组卡片、列表行、卡片、空状态 | `list.tsx` |
| 确认对话框 | `dialog.tsx` |
| 面板 | `panel.tsx` |
| 弹出菜单、右键菜单、下拉框 | `menu.tsx` |
| 气泡、工具提示 | `popover.tsx` |
| 轻提示 | `toaster.tsx` |
| 拖拽排序 | `sortable-list.tsx` |
| 图表 | `chart.tsx` |
| 应用骨架、页面、列表-详情、侧栏、竖栏、悬浮底栏 | `shell.tsx` |
| 首屏与展示卡片效果 | `showcase.tsx` |
| 图标 | `icon.tsx` |
| 加载圈、进度条、骨架 | `progress.tsx` |

## 命令

```bash
npm ci
npm run tokens:check      # 生成物与 tokens 一致
npm run typecheck
npm run build             # dist/lib
npm run build-storybook   # dist/storybook
npm run accept            # Playwright 验收，五个视口 × 浅色深色
npm run penpot:verify     # 用 Penpot 官方库导入 tokens/coloros17.penpot.json 并核对
```

Playwright 默认使用自己下载的 Chromium；本机已有 Chromium 时设 `CO_CHROMIUM=/usr/bin/chromium`。

## Storybook

每个组件都有故事，覆盖默认、按压、聚焦、选中、禁用、空、加载、报错，工具栏切换浅色深色与主题色。按压、聚焦、悬停用 `storybook-addon-pseudo-states` 固定，无障碍面板用 axe。`acceptance/coverage.spec.ts` 检查每组故事是否覆盖全部状态、每个导出组件是否都有故事。

## 验收脚本

`acceptance/` 是美学检查可复用的脚本，五个视口：手机 390×844、平板竖屏 820×1180、平板横屏 1180×820、电脑 1440×900、宽屏 1920×1080，每个视口浅色、深色各截一张。

| 文件 | 检查 |
|---|---|
| `render.spec.ts` | 截图；控制台报错与失败请求；溢出（整页横向滚动、文字被裁、控件出屏）；容器间距（卡中套卡、对话框里放卡片、卡片间距、贴边）；命中区；版式与内容（标题跳级、文字过小、行高、行宽、两端对齐、大写段落、渐变文字、循环动画、感叹号、英文省略号）；深浅色底色；axe 无障碍；Tab 走一遍焦点环可见 |
| `interaction.spec.ts` | 分级与一级导航、内容列宽度、分隔条键盘调宽、Tab 顺序、方向键导航、对话框焦点、面板下拉关闭、浮层翻转与留白、菜单键盘操作、工具提示延迟、轻提示堆叠与滑动关闭与暂停、拖拽排序（指针、键盘、菜单、自动滚动）、减少动态效果、强制颜色、放大 200% |
| `coverage.spec.ts` | 故事覆盖与 token 使用 |

检查别的应用时写一个目标文件，只跑通用检查：

```json
[{ "name": "首页", "url": "http://127.0.0.1:5173/", "ready": "main", "dark": "class" }]
```

```bash
CO_TARGETS=targets.json npx playwright test render
```

截图在 `dist/acceptance/shots/<视口>/`，报告在 `dist/acceptance/report.json`。COUI 原色组合里低于 4.5:1 的对比度（例如主色底白字 3.8:1）按“完全照 COUI 原样”的决定保留，记在报告的注释里；低于 3:1 不通过。
