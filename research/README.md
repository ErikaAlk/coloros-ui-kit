# research — 设计研究与演进机制

这个目录负责让设计库**持续跟进外部设计实践，但不被流行带着走**。它管四件事：
看哪些来源（[sources.md](sources.md)），怎么发现变化（[`tools/design_watch.py`](../tools/design_watch.py) + [watch.json](watch.json)），
怎么评估一个候选设计（本文第 3、4 节），以及评估结论和路线（[2026-11-基线评估.md](2026-11-基线评估.md)、[roadmap.md](roadmap.md)）。

## 1. 定位：研究服务于谁

本库的稳定层是 **ColorOS 17（COUI）的逆向复刻**，这是 2026-09-24 用户拍板的决定（见根目录 CLAUDE.md）：
组件尺寸、材质、弹簧都照 COUI 原样，连低于通用无障碍底线的地方也照原样。外部研究不推翻这一条，它在三个位置起作用：

| 位置 | 外部研究能做什么 | 不能做什么 |
|---|---|---|
| **跟进 ColorOS 自身** | 发现 ColorOS / COUI 新版本，触发重新逆向（CLAUDE.md「ColorOS 更新时的跟进流程」） | 拿新闻稿或别家系统的参数直接改 token |
| **COUI 没覆盖的场景** | COUI 里找不到对应组件时（AI 对话界面、骨架屏、引导流程…），借鉴已落地的成熟做法，按 COUI 的材质、弹簧、圆角重新表达 | 把 Liquid Glass、M3 Expressive 的视觉原样搬进来，和 COUI 混用 |
| **工程与无障碍** | 平台能力（返回手势预览、共享元素、减弱动画）、token 格式（DTCG）、性能手段 | 改变 COUI 原样的视觉参数（这需要用户单独决定） |

判断一条外部设计是否该进来，先问它落在哪个位置；落不进任何一格的，最多进「实验」。

**2026-11-16 用户定的长期原则：视觉、材质的基底都是 COUI，具体布局、交互可以参考其他应用。**
所以参考别家应用（X 私信、相册类、AI 助手类）时，候选记录要把「借的布局 / 交互」和「用 COUI 表达的视觉」分开写，后者必须全部落到本库 token 上。

## 2. 七层结构与现有目录的对应

不新开平行目录，按现有仓库结构归位：

| 逻辑层 | 落在哪 | 说明 |
|---|---|---|
| Foundations | `spec/01`、`spec/02`、`tokens/coloros17.json` | 颜色、字体、间距、圆角、材质。token 是唯一数据源 |
| Components | `spec/03`–`06` + `android/kit`、`flutter/lib` | 每个组件在 spec 有小节、在两端各有实现 |
| Patterns | `spec/06`（页面结构）+ 全局 `DESIGN.md`（应用层语言） | 搜索、多选编辑、表单、反馈这类跨组件流程。规模变大后拆出 `spec/10-交互模式.md` |
| Motion | `spec/07`、`spec/08` + token 里的弹簧与曲线 | 曲线用 `{x1,y1,x2,y2}`，弹簧用 `{bounce,response}`，见第 6 节 |
| Experimental | `research/candidates/`（候选记录）+ sample 应用里的实验页 | 未进 spec 的东西不进 kit 的公开 API |
| Research | 本目录 | 来源、追踪、评估、决策记录 |
| Changelog | 根目录 `CHANGELOG.md` | 对应的 ColorOS 版本、改了哪些参数、迁移说明 |

## 3. 更新流程

```
发现 → 收集 → 去重 → 分析 → 对比 → 评估 → 实验 → 验证 → 合并
 脚本    人工/Claude 写候选记录          sample 里做    真机 A/B   改 spec→token→两端代码
```

| 步骤 | 做法 | 产出 | 自动化程度 |
|---|---|---|---|
| 发现 | `python tools/design_watch.py`：抓 watch.json 里的来源，和上次快照比对 | `research/reports/watch-日期.md`（只列变化） | 全自动 |
| 收集 | 读变化的原文，值得跟进的写候选记录 | `research/candidates/<编号>-<名字>.md` | 人工（可让 Claude 起草） |
| 去重 | 搜 candidates/ 和 spec/ 里有没有同一件事；同一设计换了名字的合并到旧记录 | 更新旧记录的「发现记录」 | 人工 |
| 分析 / 对比 | 填模板第 4–8 项：解决什么问题、和本库现有组件差在哪 | 候选记录 | 人工 |
| 评估 | 按第 4 节七项打分，定状态 | 记录的「采用状态」 | 人工，需要用户拍板的标明 |
| 实验 | 在 `android/sample` 或 `flutter/example` 里做一页，不进 kit 公开 API | 示例页 + 截图 / 录屏 | 人工 |
| 验证 | 真机（PJZ110）对照系统应用 A/B；性能看 Flutter `main_perf`；无障碍看 TalkBack 与系统字号 | 记录里的验证结果 | 半自动 |
| 合并 | spec 先改文字 → token → `gen_tokens.py` → Compose / Flutter → 测试 → CHANGELOG | PR | 人工，CI 跑 `--check` |

**任何一步都不会自动改 spec、token 或组件。** 脚本只负责发现。

### 节奏

| 周期 | 做什么 | 怎么触发 |
|---|---|---|
| 每日 | 跑一次 `design_watch.py`，没有变化就没有报告 | 定时任务（需要用户开启，见 roadmap） |
| 每周 | 把一周的报告汇总成趋势小结，挑出值得写候选记录的条目 | 人工或 Claude |
| 每月 | 看 manual 来源（Mobbin 等需要登录的站）；评估实验中的候选，提出合并 / 放弃建议 | 报告里的「需要人工查看」 |
| 每季度 | 审查正式组件：ColorOS 是否有新版本要重新逆向、两端是否对齐、性能与无障碍是否回退 | 人工，结论写进 roadmap |

## 4. 评估标准

每项 1–5 分，写一句理由。**总分只用来排序，不是门槛**：一致性 ≤ 2 的直接不进稳定层，不管其他项多高。

| 项 | 问的问题 |
|---|---|
| 1 创新价值 | 它解决的是不是本库现在解决不好的问题？只是「看起来新」给 1 分 |
| 2 可用性与效率 | 用户少几步操作、少一次猜测？有没有已落地产品的数据或录屏支持 |
| 3 视觉与系统一致性 | 放进 ColorOS 17 的页面里像不像同一个系统？会不会和 COUI 的材质 / 弹簧打架 |
| 4 实现复杂度 | Compose 与 Flutter 两端都要做；需要私有接口的减分 |
| 5 性能与无障碍 | 对 120Hz 帧时间、Flutter BackdropFilter 层数、读屏、系统字号、减弱动画的影响 |
| 6 实际应用价值 | Minto、拾笺、bird_alarm、NanoMuse、Happiest、Cadence 里有没有页面马上用得上 |
| 7 长期维护成本 | 依赖第三方库或私有接口的，ColorOS / 平台更新时会不会坏 |

**采用状态**：`观察`（只记录）→ `实验`（sample 里有一页）→ `采纳`（进 spec + 两端实现）→ `放弃`（写明原因，防止以后重复评估）。
改变 COUI 原样视觉、改公开 API、影响所有组件行为的，状态停在「实验」，等用户确认。

## 5. 候选记录模板

文件放 `research/candidates/NNN-名字.md`，编号递增不复用。

```markdown
# NNN 名字

| 项 | 内容 |
|---|---|
| 分类 | Foundations / Components / Patterns / Motion / 新兴范式 |
| 来源 | 原始资料链接（官方文档、源码、发布说明优先；二手文章只作线索） |
| 来源发布时间 | 原文的日期或版本号 |
| 发现时间 | 写记录的日期 |
| 采用状态 | 观察 / 实验 / 采纳 / 放弃 |

## 解决的问题
## 核心理念
## 交互与动效行为（带参数，标明 已确认 / 推断 / 未确认）
## 技术实现（Compose / Flutter 各自怎么做，依赖什么）
## 与本库现有组件的差异
## 适用场景与限制
## 可访问性与性能
## 评估（第 4 节七项，各一句理由）
## 决策与依据
## 发现记录（之后又在哪看到、有什么变化）
```

## 6. 动效 token 约定

本库沿用 COUI 的两种表达，DTCG 映射写在旁边，方便以后导出：

| 类型 | token 写法 | 运行时 | DTCG 2025.10 |
|---|---|---|---|
| 弹簧 | `{"bounce": b, "response": r}` | 阻尼比 ζ = 1 − b，刚度 k = (2π / r)²，质量 1（`CoSpring`） | 没有 spring 类型；导出时放 `$extensions`，并附 `$description` |
| 曲线 | `{"x1", "y1", "x2", "y2"}` | Compose `CubicBezierEasing`，Flutter `Cubic`，TS `cubic-bezier()`（`CoCurve`） | `cubicBezier`：`[x1, y1, x2, y2]` |
| 时长 | `"350ms"` | Kotlin `Int` 毫秒，Dart `Duration` | `duration`：`{"value": 350, "unit": "ms"}` |

使用规则（来自 spec 07 §1，并与外部实践对照过）：
- **跟手、可被打断、会接住手指速度的用弹簧**（按压、拖动、开关、指示器跟随）。弹簧被打断时从当前值和速度接着走，不重启。
- **页面级转场、指示条移动这类时长固定、要能被返回手势拖动进度的用曲线**。返回手势预览按手指进度 seek，曲线动画才能被 seek。
- COUI 有原参数的地方用原参数。COUI 找不到对应参数时，用 `motion.spatial.*`（位置、尺寸、缩放，可回弹）或 `motion.effects.*`（颜色、透明度，不回弹）的 fast / medium / slow，不要自己挑新值（候选 002）。
- 系统关掉动画时：Compose 由框架按 `ANIMATOR_DURATION_SCALE` 自动结束动画；Flutter 的 `AnimationController` 自己缩短，`CoSprings` 读 `CoMotion.reduced` 直接到位（候选 001）。自己写逐帧动画的必须同样处理。
