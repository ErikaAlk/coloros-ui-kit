# 007 token 的 DTCG 导出

| 项 | 内容 |
|---|---|
| 分类 | Foundations / 工程 |
| 来源 | [Design Tokens Format Module 2025.10](https://www.designtokens.org/tr/2025.10/format/)（已核实正文） |
| 来源发布时间 | 2025-10-28，第一个稳定版 |
| 发现时间 | 2026-11-16 |
| 采用状态 | 观察（低风险，可以直接做） |

## 解决的问题
设计工具（Figma、Tokens Studio、Style Dictionary）读不了本库的自有 JSON 写法，设计稿和代码对不上数。

## 规范要点（已核实）
- token 是带 `$value` 的对象，`$type` 可以在组上声明并被继承；`$description`、`$extensions`、`$deprecated` 是保留字段。
- 类型：`color`（Color 模块，带色彩空间）、`dimension`（`{value, unit}`，单位 px / rem）、`duration`（`{value, unit}`，ms / s）、
  `cubicBezier`（`[x1, y1, x2, y2]`，x 在 [0, 1]）、`fontWeight`、`number`，组合类型 `transition`、`shadow`、`typography`、`border`、`gradient`。
- **没有 spring 类型。**
- 别名用 `{group.token}`，也支持 JSON Pointer `$ref`。文件扩展名建议 `.tokens` 或 `.tokens.json`。

## 映射方案
| 本库写法 | DTCG |
|---|---|
| `#AARRGGBB` | `color`，`srgb` 分量 + `alpha` |
| `16dp` | `dimension`，`{value: 16, unit: "px"}`，在 `$extensions` 里记原单位 dp |
| `14sp` | 同上，`$extensions` 记 sp（随系统字号缩放） |
| `300ms` | `duration` |
| `{x1,y1,x2,y2}` | `cubicBezier` |
| `{bounce, response}` | `number` 组 + `$extensions["click.erikaalk.spring"]`，`$description` 写换算公式 |
| `{light, dark}` | 用 DTCG Resolver 模块的 mode，或拆成两棵树 |

## 技术实现
`gen_tokens.py` 加一个输出 `tokens/coloros17.tokens.json`（生成物，`--check` 一起校验）。源格式不变。

## 评估
1 创新 2。2 可用性 3。3 一致性 5：不改任何值。4 复杂度 2。5 无影响。6 应用价值 2：目前没有 Figma 工作流。7 维护 4。

## 决策与依据
生成器同时输出 `tokens/coloros17.tokens.json`，随 `--check` 校验。亮暗值作为同组的 light 和 dark 子项输出。字阶拆为字号、行高及字重三个有类型的值，系统字体由使用方选择。原始 dp、sp、px 单位、混合模式及弹簧信息保存在扩展字段内。
