# 01 基础 Token（颜色 / 字体 / 间距 / 圆角 / 阴影 / 图标 / 深色）

所有组件都从这一层取值。来源以相册 17.9.24 的 `Gallery-res` 和 `Gallery-jadx\sources\com\coui\` 为准，时钟 17.6.70 抽查一致。标注约定：**已确认**＝直接读到数值；**推断**＝由代码逻辑推出；**未确认**＝写明原因。没有标注的都是已确认。

## 1. 颜色

### 1.1 命名规律

- **Label\***：文字四级，Primary > Secondary > Tertiary > Quaternary。值就是纯黑或纯白加 alpha，`*Variant` 是中间档。`*Neutral` 系（PrimaryNeutral / SecondNeutral / HintNeutral / DisabledNeutral / QuarternaryNeutral）和 Label 同值，给控件用。
- **Background / Surface / Card**：`Background` 是页面底，`*WithCard` 是"卡片式页面"的灰底，`Elevated` / `Top` 是浮层。
- **Container4/8/12/16**：黑或白的半透明填充。数字是亮色下的 alpha 百分比（0x0A≈4%，0x14≈8%，0x1F≈12%，0x29≈16%）。
- **主题色族**（会被系统主题色覆盖的就这 10 个）：Primary、PrimaryText、PrimaryTextOnPopup、LabelTheme（Link 指向它）、ContainerTheme、ContainerThemeHalftone、Secondary（主色 15%）、Disable（主色 30%）、Focus（主色 12%）、FocusOutline（主色 40%）。
- **交互态**：Press（12%）、PressBackground / Hover（8%）、Mask（遮罩）。

### 1.2 取值（`Theme.COUI`，亮 = `values`，暗 = `values-night`）

| COUI 属性 | 建议 token | 亮 | 暗 |
|---|---|---|---|
| couiColorPrimary / LabelTheme / ContainerTheme / Tips | color.primary | #0080FF | #1A8CFF |
| couiColorPrimaryText / PrimaryTextOnPopup | color.primaryText | #0080FF | #5C9DFF |
| couiColorSecondary / ContainerThemeHalftone | color.primaryContainer | #260080FF | #401A8CFF |
| couiColorDisable | color.primaryDisabled | #4D0080FF | #4D1A8CFF |
| couiColorFocus / FocusOutline | color.focus / focusOutline | #1F0080FF / #660080FF | #331A8CFF / #665C9DFF |
| couiColorOnPrimary / LabelOnColor | color.onPrimary | #FFFFFF | #FFFFFF |
| couiColorLabelPrimary | color.label1 | #E6000000 | #E6FFFFFF |
| couiColorLabelPrimaryVariant | color.label1Variant | #B8000000 | #B8FFFFFF |
| couiColorLabelSecondary | color.label2 | #8A000000 | #8AFFFFFF |
| couiColorLabelSecondaryVariant | color.label2Variant | #66000000 | #66FFFFFF |
| couiColorLabelTertiary（= Hint / DisabledNeutral） | color.label3 | #42000000 | #4DFFFFFF |
| couiColorLabelQuaternary | color.label4 | #14000000 | #26FFFFFF |
| couiColorBackground | color.bg | #FFFFFF | #FFFFFF ⚠见§7 |
| couiColorBackgroundWithCard | color.bgGrouped | #F0F1F2 | #FFFFFF ⚠见§7 |
| couiColorSurface / BackgroundElevated | color.surface | #FFFFFF | #1E1E1E |
| couiColorSurfaceWithCard / BackgroundElevatedWithCard | color.surfaceGrouped | #F0F1F2 | #1E1E1E |
| couiColorSurfaceTop / BackgroundTop | color.surfaceTop | #FFFFFF | #333333 |
| couiColorBar / BottomBar | color.bar | #FAFAFA | #1E1E1E |
| couiColorCard / CardBackground | color.card | #FFFFFF | #1AFFFFFF |
| couiColorCardPressed | color.cardPressed | #E6E6E6 | #33FFFFFF |
| couiColorContainer4 / 8 / 12 / 16 | color.fill4…16 | #0A / #14 / #1F / #29 000000 | #1A / #1A / #33 / #40 FFFFFF |
| couiColorContainerSolid / FillSolid | color.fillSolid | #EBEBEB | #262626 |
| couiColorFillThin | color.fillThin | #0A000000 | #14FFFFFF |
| couiColorControls | color.controlTrack | #29000000 | #40FFFFFF |
| couiColorDivider | color.divider | #1F000000 | #33FFFFFF |
| couiColorPress | color.press | #1F000000 | #33FFFFFF |
| couiColorPressBackground / Hover | color.hover | #14000000 | #26FFFFFF |
| couiColorMask | color.scrim | #33000000 | #99000000 |
| couiColorError / ErrorDisabled | color.error | #DB382C / #4DDB382C | #FF6C61 / #4DFF6C61 |
| couiColorSuccess | color.success | #00BD13 | #24B232 |

另有**功能色板**，每色都带一个低饱和 `Container{色}` 底色：

| 色 | 主色 亮/暗 | Container 亮/暗 |
|---|---|---|
| Red | #EB3B2F / #EB493D | #EEDADC / #3A3030 |
| Orange | #FF7700 / #F08222 | #FAE7D6 / #39332C |
| Yellow | #FFB200 / #E5A100 | #F6E7C6 / #373530 |
| Green | #00BD13 / #24B232 | #BADECA / #353E36 |
| Mint | #00CC88 / #1AB883 | #BADEDB / #394342 |
| Cyan | #1DBACC / #25A9B8 | #BEDADD / #343E3D |
| Azure | #00A1FF / #209DE5 | #CEE5EB / #373F42 |
| Blue | #0080FF / #1A8CFF | #C9DAE4 / #323739 |
| Violet | #5A47FF / #7161FF | #D6D5EE / #3A3A43 |
| Purple | #A723FF / #AC33FF | #E0D6EB / #3A3540 |

`*Variant` 是各色的降饱和版本，值见 `colors.xml` 的 `coui_color_*_variant`。

### 1.3 主色与动态取色

- 应用默认主题 `Theme.COUI.Main` 继承 `Theme.COUI.Blue`，品牌蓝亮色为 #0080FF，暗色为 #1A8CFF。
- **COUI 不读 Android Monet。** 资源里的 `system_accent*` 只出现在 Material3 自带的 `m3_ref_palette_dynamic_*` 中，COUI 主题和代码都不引用。
- 系统主题色的来源是 `OplusExtraConfiguration.mMaterialColor`（long，OPLUS 私有）。`ActivityDelegate` 创建时调用 `COUIThemeOverlay.applyThemeOverlays` → `setTheme(overlay)`，overlay 只替换 §1.1 列出的 10 个主题色属性。其中低 16 位是序号，`0xFF0000` 位是类型：
  - `0x10000` 单色：取 `coui_theme_arrays_single` 的 10 色（#FF6436、#FFCB1B、#38D7D5、#66B92C、#4696B4、#CD2638、#007AFF、#7E70FF、#C35570、#63E5A7）。
  - `0x40000` 壁纸：取 `coui_theme_arrays_default_patch[couiThemeIdentifier−1]`。蓝色应用（identifier 4）拿到 `Blue.Default`，亮色 #006AFF，暗色 #1875F5。
  - `0` / `0x100000`：取 5 套 × 6 色相（Green / Red / Yellow / Blue / Orange / SkyBlue）的静态表。
  - 用户装了第三方主题包且当前不是深色时（`isRejectTheme`），不套 overlay。
- **应用主题色**：应用自己的主题（`Theme.COUI.Blue` / `Orange` / `Yellow`……）同样只替换 §1.1 那 10 个属性。
  本库把这一族做成 `CoThemeColor`，默认蓝，token 在 `color.primary*`；其他主题在 `themeColor.*`，目前收了橙：

  | 角色 | 亮 | 暗 |
  |---|---|---|
  | primary / ContainerTheme | #FF7700 | #F08222 |
  | primaryText / PrimaryTextOnPopup / LabelTheme | #EB6E00 | #F08222 |
  | primaryContainer（Secondary / ContainerThemeHalftone） | #26FF7700 | #40F08222 |
  | primaryDisabled | #4DFF7700 | #66F08222 |
  | focus / focusOutline | #1FFF7700 / #66EB6E00 | #33F08222 / #66F08222 |

  来源 `Theme.COUI.Orange`（笔记 NoteBook 的 `HomeAppTheme` 继承它），相册、设置、文档的 COUI 资源里同名颜色一致。
  COUI 的 onPrimary 不在替换范围内，各主题都是白；本库的取值见 §1.5。组件里几项等于主题色的 token（`dialog.buttonTextColor`、
  `progress.ringTrack`、`toolTip.bg`）是蓝主题下的值，Compose 组件改从 `CoThemeColor` 取。
- **未确认**：代码里的"壁纸"分支只选到固定色相。真正的壁纸取色值是否由系统主题引擎直接替换资源，反编译里看不到。

### 1.4 十种单色主题

`themeColor.singleFirst` 至 `singleTenth` 按 `coui_theme_arrays_single` 的顺序对应 `COUIOverlay.Theme.Single.First` 至 `Tenth`。Compose 入口为 `CoThemeColor.SingleFirst` 至 `SingleTenth`，列表为 `Singles`；Flutter 为 `singleFirst` 至 `singleTenth`，列表为 `singles`。应用品牌蓝和橙继续保留。

| 序号 | primary / primaryText，亮暗相同 |
|---|---|
| First | #FF6436 |
| Second | #FFCB1B |
| Third | #38D7D5 |
| Fourth | #66B92C |
| Fifth | #4696B4 |
| Sixth | #CD2638 |
| Seventh | #007AFF |
| Eighth | #7E70FF |
| Ninth | #C35570 |
| Tenth | #63E5A7 |

其余角色取对应 `couiSingle*` 原始资源：`primaryContainer` 亮色 alpha 为 0x26、暗色为 **0x4D**；`primaryDisabled` 两种模式均为 0x4D；`focus` 亮色 0x1F、暗色 0x33；`focusOutline` 两种模式均为 0x66。暗色只覆盖 LightNormal 和 ColorFocusNormal，其余继承默认资源。onPrimary 为白色。本库对 primaryText 与 onPrimary 的修正见 §1.5。

来源〔确〕：Gallery 17.9.24 的 `values/arrays.xml`、`values/styles.xml`、`values/colors.xml` 与 `values-night/colors.xml`，2026-11-17 逐项核实。此组对应原始 Single overlay；Patch.P、Repatch.P 为独立配方，本库未将其混入此组。

### 1.5 可读性修正

Compose 和 Flutter 默认保留原生应用已有外观。启用 `CoTheme` 的 `enhancedReadability` 后，内置主题采用右列的文字颜色和字号，主要 Compose 控件启用键盘焦点环。网页组件默认使用右列参数。参数来自 `readability` 和 `desktop.focusWidth`。对比度按 WCAG 2.2 相对亮度计算，半透明色先与底色合成。

| 项 | COUI 原值 | 问题 | 本库 |
|---|---|---|---|
| 主色底上的文字、图标（`themeColor.*.onPrimary`） | 各主题都是白 | 橙 2.66、First 2.95、Second 1.52、Third 1.77、Fourth 2.46、Tenth 1.58，低于大字下限 3:1 | 这 6 个主题取 90% 黑（6.55～12.05）；其余仍为白（3.34～5.34，默认蓝 3.80 / 3.37） |
| 主题色文字（`themeColor.*.primaryText`） | 单色主题与 primary 相同；橙亮色 #EB6E00 | 亮色分组底上橙 2.75、First 2.61、Second 1.34、Third 1.57、Fourth 2.17、Fifth 2.96、Tenth 1.40；暗色浮层上 Sixth 2.36、Ninth 2.92 | 亮：橙 #DF6800、First #EB5C32、Second #A88612、Third #289997、Fourth #569B25、Fifth #4594B2、Tenth #429970；暗：Sixth #D64B5A、Ninth #C45873，均 ≥ 3:1。做法与 COUI 给橙单独配深一档文字色相同 |
| 输入框浮起的提示、错误文字（`input.hintFloatSize`、`errorTextSize`） | 10sp | 浮起后是字段唯一可见的名称，错误文字是必须读到的内容，比界面最小正文 12 还小 | 12sp |
| 键盘焦点环 | 主色 40% 描边 | 对白底 1.69、对暗色卡片 2.08，低于非文字元素下限 3:1 | 2dp `label1` 实线（spec 13 §5） |

`Themed` 的取值入口不变：Compose 与 Flutter 的 `CoThemeColor` 多一个带默认值（白）的 `onPrimary`，自定主题色的应用按“白字不足 3:1 就取 90% 黑”自己传。

## 2. 字体排版

`couiText*`（新命名）的父样式都是 `couiTextAppearance`：fontFamily 为 `sans-serif`，`elegantTextHeight=false`，`textAllCaps=false`。字号全部用 **sp**。行距用 `lineSpacingMultiplier`：API ≥ 35 读 `values-v35`（本机 API 37 走这里），更低的系统读 `values` 里 1.0～1.2 的旧值。

| token | 字号 | 字重 | 乘数(v35) | 目标行高（推断） |
|---|---|---|---|---|
| DisplayL | 72sp | 400 | 1.1384 | 96 |
| DisplayM | 36sp | 600 | 1.191 | 50 |
| DisplayS | 32sp | 600 | 1.2322 | 46 |
| DisplayXS | 24sp | 600 | 1.2 | 34 |
| HeadlineL | 28sp | 500 | 1.2245 | 40 |
| HeadlineM | 20sp | 500 | 1.1831 | 28 |
| HeadlineS | 18sp | **550** | 1.1429 | 24 |
| HeadlineXS | 16sp | 500 | 1.158 | 22 |
| BodyXL | 16sp | 400 | 1.158 | 22 |
| BodyL | 15sp | 400 | 1.1321 | 20 |
| BodyM | 14sp | 400 | 1.2245 | 20 |
| BodyS | 13sp | 400 | 1.1739 | 18 |
| BodyXS | 12sp | 400 | 1.143 | 16 |
| ButtonL | 16sp | 400 | 1.1579 | 22 |
| ButtonM | 14sp | 500 | 1.2245 | 20 |
| ButtonS / Description | 12sp | 500 | 1.143 | 16 |
| Caption | 10sp | 400 | 1.2 | 14 |
| Tag | 10sp | 500 | 1.2 | 14 |

字重的写法：500 = `sans-serif-medium`，550 / 600 = `textFontWeight`。行高按字体自身行高比约 1.17 乘以 v35 乘数反推，结果几乎都落在整数 dp 上，所以判断设计意图是整数行高。

旧命名 `couiTextAppearanceHeadline1…6` 依次是 32 / 28 / 24 / 20 / 18 / 16sp（1、3 为 600，其余 500）。另有 `Body` 14、`BodyL` **16**（注意新 BodyL 是 15）、`ArticleBody` 13、`Description` 12（旧版为常规字重）、`Display` 48 medium。

- **字体族**：`sans-serif` 在 ColorOS 上映射为 OPPO Sans 可变字体（`OplusBaseFontUtils`：英文 `sys-sans-en` = `SysSans-En-Regular.ttf`，中文 `SysSans-Hans`）。不要内置字体，保持系统默认即可。
- **可变字重**（`OplusFontUtils`）：全局设置 `font_variation_settings` 默认值 4646 = 0x1226，解出状态 1、基准 wght 550。实际 wght = 基准 + (字重 − 550)，默认下 400 → 400、500 → 500。用户拖动"字体粗细"会整体平移，结果夹在 [100, 1000]。"自动"状态（2）下深色模式的基准为 500，**所有文字细 50**。
- **不随系统字号缩放的 dp 字号**（24 项）：大标题栏展开 32dp、收起 24dp、带副标题 18dp、副标题 14dp；Toolbar 标题 16dp、副标题 13dp；底部导航文字 10dp（w600dp 为 14dp）；红点 9/10dp；SnackBar 14dp；SeekBar 12dp；TimePicker 16dp。代码里也有 `setTextSize(DIP, 12/16)`，见于弹出菜单、进度提示等。
- **字号缩放档位**（`COUIChangeTextUtil.adaptFontSize`）：档位 0.9 / 1.0 / 1.15 / 1.35 / 1.6。G2 最大 1.15；G3 取 {1.0, 1.15, 1.35} 中的一档；G4 上限 1.35（按钮、Chip、分段按钮）；G5 上限 1.6（ChipTab、弹出菜单）。`densityDpi` 为 296/300 或 `sw ≤ 210dp` 的小屏固定 1.0。

## 3. 间距与布局

**断点**（`Breakpoints`）：宽度 < 600dp 为 Compact，600～840dp 为 Medium，≥ 840dp 为 Expanded；高度分界是 480dp 和 900dp。**栅格**（`LayoutGridSystem`）：

| 窗口类 | 列数 | 边距 small / large | 栏间距 |
|---|---|---|---|
| Compact | 4 | 16 / 24dp | 8dp |
| Medium*，以及 ExpandedPortrait（宽 840～960、高 ≥ 900 且高 > 宽）、ExpandedLandPortrait（宽 ≥ 840、高 < 480） | 8 | 24 / 24dp | 8dp |
| Expanded（宽 ≥ 840，且高 480～900，或高 ≥ 900 时高 ≤ 宽或宽 ≥ 960） | 12 | 40 / 40dp | 12dp |

COUI 公共 dimens **几乎没有 sw600dp 限定**，大屏的边距由代码按窗口类选取。`values-w600dp` 只改了少数组件：导航文字 14dp、按钮宽 245 / 320dp、BottomSheet 顶距 64dp 且底角为 0。

| 用途 | 值 | 来源 |
|---|---|---|
| 页面左右边距（手机） | 16dp | coui_preference_card_margin_horizontal、responsive_ui_margin_small |
| 卡片内容距屏幕边 | 32dp（外 16 + 内 16） | coui_card_list_item_left/right_padding |
| 列表项最小高 | 60dp | coui_list_item_preferred_height |
| 分组标题上距 | 12 / 16dp | coui_preference_category_margintop_small/large |
| 分组标题文字上下 | 8dp；行高 16 / 20 / 22dp | coui_common_category_text_padding_*、category_text_height* |
| 卡片组首尾内边距 | 2dp | coui_list_card_head_or_tail_padding |
| 入口小卡片 | 外 16dp，卡间 8dp（4+4），纵向 8dp | coui_component_card_entrance_small_* |
| 入口大卡片纵向 / 页尾 | 16dp / 32dp | coui_component_card_entrance_large_top_margin、last_bottom_margin |
| 卡片内分割线 | 0.33dp，起 84dp、止 32dp | coui_list_divider_height、coui_list_card_divider_margin_* |
| 搜索栏水平内边距 | 16 / 24 / 40dp（随窗口类） | coui_search_bar_responsive_horizontal_padding_* |

推断：绝大多数间距是 4dp 的倍数。

## 4. 圆角

每个档位有三组值：名义半径 `couiRoundCornerX`、OS15 平滑参数 `*Radius` + `*Weight`，以及 OS17 的 G2 半径（`*_radius_normal_16_1` 配权重 2.5，`*_radius_large_16_1` 配权重 3.0）。从 `RoundCornerUtil.OS_16_1_*` 的命名推断，`16_1` 指 ColorOS 16.1 引入的角型。

| 档位 | 名义 | OS15 半径/权重 | OS17 normal/large | 典型用途 |
|---|---|---|---|---|
| XS | 4dp | 4 / 1.5 | 5 / 5 | — |
| S | 8dp | 8 / 1.5 | 10 / 11 | 验证码格 |
| M | 12dp | 9 / 0.99 | 15 / 17 | 弹出菜单、ToolTips、TopTips |
| L | 16dp | 13 / 0.99 | 19 / 23 | SnackBar |
| XL | 20dp | 16 / 1.1 | 24 / 28 | 卡片列表、推荐卡、对话框裁切 |
| XXL | 24dp | 19 / 1.1 | 29 / 34 | RoundFrameLayout、TopTips |
| XXXL | 28dp | 22 / 1.1 | 34 / 39 | 面板 |
| XXXXL | 32dp | 25 / 1.1 | 38 / 45 | AlertDialog、BottomSheet |
| FULL | 72dp | — | — | 红点等全圆 |

`RoundCornerUtil.getSmoothStyleType()` 决定走哪条路径：

- **1（OS17，G2）**：条件是 OPLUS View SDK ≥ 37.1 且平滑开启。调用 `OplusPathAdapter(path, 1).addSmoothRoundRect` → `addSmoothRoundRect16`。权重取 max(w, 2.0)；半径 ≥ 短边一半时视为全圆，权重改为 1.0；不传权重时用系统默认 G2 权重 2.45（`persist.sys.oplus.default_g2_weight`=245）。
  - 按钮和 CardView 轮廓：先用 `getRoundCornerForOS17` 把名义半径换成 large 半径，再配权重 3.0。
  - 卡片列表选中态：用 normal 半径配 2.5。
  - 对话框和 BottomSheet：45dp 配 3.0。
- **0（OS15，G1）**：`OplusPath.addSmoothRoundRect(*Radius, *Weight)`，默认 G1 权重 1.70。
- **−1 / 平滑关闭时的回退**：平滑开启要求 API ≥ 34、`anim_level < 3`（或 `upgrade_anim_level < 3`），且默认权重 ≠ 2.0，也就是低动效档位会关闭平滑。关闭后 `OplusPath` 退回普通 `addRoundRect`，半径乘以 lerp(1.33, 1.0, (w−0.99)/1.01)。例如 M 档 9dp × 1.33 ≈ 12dp，正好等于名义值，所以**名义半径 = 视觉等效的普通圆角**。
- **纯 Java 回退**（`COUIShapePath.getRoundRectPath`）：三段三次贝塞尔实现的连续曲率角（iOS 式）。以半径 r 为 100 单位，角沿边延伸 128.19，控制点系数依次为 83.62 / 67.45 / 4.64 / 51.16 / 13.36 / 34.86 / 22.07。r 超过半边长 50% 时，延伸量按 ×(1 − 0.1388·t) 收缩。它不依赖 OPLUS，是**跨平台复刻的首选**。

## 5. 阴影与层级

`ShadowUtils.setElevationToView(view, level)` 需要 OPLUS View SDK ≥ 34.2。它把 ambient 和 spot 阴影都设成黑色加 alpha，再调用 `OplusView.setOverrideLightSourceGeometry(−1, y, z, r, blur)` 覆盖光源几何。表中是"亮 / 暗"，只有一个值表示亮暗相同；所有档位的 blur_r 都是 0：

| level（常量值） | elevation | alpha(0–255) | light_y | light_z | light_r |
|---|---|---|---|---|---|
| LV1 (0) | 50 / 40dp | 20 / 60 | −600 / −1200dp | 10000dp | 2000dp |
| LV2 (1) | 80 / 40dp | 10 / 50 | −400 / −1200 | 10000 | 2000 / 4000 |
| LV3A (5) | 100dp | 34 / 68 | −200 / −240 | 10000 | 2000 |
| LV3B (2) | 350dp | 40 / 120 | −160 | 10000 | 2000 |
| LV4 (3) | 180 / 36dp | 48 / 150 | −200 / −1500 | 10000 | 2000 / 12000 |
| LV5 (4) | 550 / 60dp | 46 / 140 | −100 / −800 | 10000 | 2000 / 16000 |
| CAUSTIC_UPPER (6) | 16dp | 30 | −160 | 0 | 800 |
| CAUSTIC_DOWN (7) | 24dp | 45 | −320 | 0 | 1600 |
| FAB | 60dp | 86（用主色，不是黑） | −800 | 10000 | 2000 |
| CAUSTIC_FAB（FAB 带焦散时） | 8dp | 30 | −600 | 0 | 600 |

- SDK 不够时的回退：只用 `setOutlineSpotShadowColor` 加标准 elevation，FAB 固定为 6dp（`support_shadow_size_level_for_lowerP`）。
- 弹窗压暗：COUI 主题的通用默认 `coui_backgroundDimAmount` 亮 0.2、暗 0.5；对话框主题用 `dim_background`，亮 0.2、暗 **0.6**（04 §1 以此为准）。

**焦散（caustic）**：`OplusMaterialUtil.setOutlineCausticShadow*`，需要 OPLUS 40.12+（`isCausticShadowVersion`）。它通常和上表的 CAUSTIC_UPPER / CAUSTIC_DOWN / CAUSTIC_FAB 外阴影一起用，按钮和分段按钮则使用自身的阴影档位。默认参数为 factor0 0.6、factor1 0.6、speed 18、亮度阈值 0.45、强度 0.6。

| level | sdf 宽 | 偏移 l/t/r/b | 颜色 | 使用者 |
|---|---|---|---|---|
| 1 | 9.23dp | 0/0/0/4.3 | color_3 × 进度 | ChipTab |
| 2 | 9.23dp | 0/0/0/4.9 | color_1 | SearchBar、Toolbar 材质 |
| 3 | 10.4dp | 0/0/0/4.9 | color_1；主按钮用主色换算、α153 | COUIButton、浮动工具栏、分段按钮 |
| 4 | 10.4dp | 0/0/0/4.9 | color_2 | 底部悬浮导航 |
| 5 | 20dp | 0/0/0/11.2 | color_2（附属导航）/ color_1（分段按钮） | 悬浮附属导航、分段按钮 |
| 6 | 14dp | 4/0/−4/11.2 | 主色换算、α153 | FAB（参数 0.3 / 0.2 / 1.4 / 0.45 / 0.6） |

颜色：color_1 为 #2EFFFFFF（暗 #33FFFFFF），color_2 为 #42FFFFFF（亮暗相同），color_3 为 #CCFFFFFF（暗 #33FFFFFF）。color_4（#990066FF）在相册代码中未见使用。"主色换算"指 `convertCausticShadowColor`：把颜色按 Rec.601 亮度归一到 80，即 rgb × 80 / luma；纯黑映射为 #828282，纯白映射为 #0B0B0B。

## 6. 图标

- **尺寸**：24dp 为标准（Toolbar 菜单、导航、侧边导航、搜索、浮动工具栏）；20dp（带文字的弹出菜单、Chip icon 样式）；16dp（Chip 选择 / Tab、标题栏图标）；12～14dp（Chip 关闭）；列表前置图标分 24 / 32 / 36 / 50dp 四档（各有配套上下边距）；36dp（TopTips、声明列表）；40dp（大号导航项）；48dp（侧边栏）。
- **线宽**：在 24 单位视口中，1.4 最常见（返回箭头），其次是 1.3、1.0、1.6；端点和转角都是 round。
- **线框/实心**：相册底部 Tab 未选中用线框图形，填色 LabelPrimaryVariant（#B8000000 / #B8FFFFFF）；选中（`state_selected` / `state_checked`）换成实心图形，填色 LabelPrimary（#E6000000 / #E6FFFFFF）。两态交叉淡入 200ms、淡出 100ms。**选中态不用品牌色。**
- **tint 规则**：

| 场景 | 默认 | 选中 | 按下 | 禁用 |
|---|---|---|---|---|
| 底部工具栏/导航 couiNaviIconTint | LabelPrimary | —（换图形） | PrimaryNeutral | LabelTertiary |
| 导航轨 Rail | SecondNeutral | LabelPrimary | PrimaryNeutral | DisabledNeutral |
| Tab 文字 | SecondNeutral | PrimaryNeutral | — | — |
| 返回箭头 | PrimaryNeutral | — | 同默认 | DisabledNeutral |
| 搜索图标 | HintNeutral | — | — | DisabledNeutral |
| 主题色图标 coui_tint_selector | Primary | — | PressBackground | — |

`applyCOUITintIcon` 用 PrimaryText 着色，并对该图标关闭 force dark。

## 7. 深色模式

- **判定**（`COUIDarkModeUtil.isCOUIDarkThemeOrNightMode`）：主题属性 `isCOUIDarkTheme=true` 直接判为深色，`isCOUILightTheme=true` 直接判为浅色，否则看 `uiMode` 是否为 NIGHT_YES。`Theme.COUI.Dark` 和 `Theme.COUI.Light` 分别设了这两个属性。
- **系统应用的做法**（相册的 `AppTheme` / `CommonDefaultTheme`）：父主题用 DayNight 的 `Theme.COUI.Main`，并设 `forceDarkAllowed=true`、`isLightTheme=true`、`enableFollowSystemForceDarkRank=true`。`values-night` 已给出文字、卡片、浮层的深色值，但 **Background 和 BackgroundWithCard 仍是 #FFFFFF**，交给 OPLUS force dark 按用户选的"深色风格"去压暗。显式深色主题 `Theme.COUI.Dark` 则直接给 #000000。
- **亮度约束**（`OplusDarkModeManager`，CIELAB L\*）：

| 参数 | 值 | 折算灰（推断） |
|---|---|---|
| 背景上限 BackgroundMaxL | 风格 2 / 3 / 4 = 0 / 9 / 19 | #000000 / #191919 / #2E2E2E |
| 对话框背景上限 DialogBgMaxL | 27 | #404040 |
| 前景下限 ForegroundMinL | 100 | — |

只有主题声明了 `enableFollowSystemForceDarkRank` 才跟随风格，否则固定为 (27, 0, 100)。推断风格 2 / 3 / 4 分别对应设置里的增强 / 中等 / 柔和。

- **映射公式**（`COUIDarkModeHelper.makeDark`）：L′ = 100 − L，只在变暗时生效；有上限时 L″ = L′/50 × (50 − maxL) + maxL。前景同理，映射到 [50, minL]。应用可以读 `Settings.Global` 的 `DarkMode_BackgroundMaxL` / `DialogBgMaxL` / `ForegroundMinL`，让自绘颜色与系统一致。
- **图片压暗**：`makeDrawableDark` 用 `LightingColorFilter(0xDDDDDD, 0)`，亮度约乘 0.867。
- **未确认**：`selectSystemForceDarkType=1` 的算法含义在 framework 反编译中只看到透传，看不到实现。

## 8. 实现要点

**通用**
- 颜色按 §1.2 建两套：亮色直接用；暗色背景写死 #000000（按 `Theme.COUI.Dark`），可以提供 0 / 9 / 19 三档 L\* 作为"深色风格"选项。**不要依赖 force dark**：Flutter 自绘不受它影响，Compose/View 则应设 `forceDarkAllowed=false`，避免被系统二次压暗。
- 主色默认 #0080FF / #1A8CFF。应用可以用 COUI 的其他主题（§1.3），也可以用自己的颜色，按 §1.1 的比例派生容器、禁用、焦点色；组件一律从主题色取，不直接读蓝色常量。系统主题色只能通过 OPLUS 私有的 `mMaterialColor` 读取，第三方不建议跟随。在非 ColorOS 设备上可选用 Monet 作为主色（这是建议，不是 COUI 行为）。
- 字体族留空走系统字体，ColorOS 上自动得到 OPPO Sans。行高一律写成**显式值**（上表"目标行高"，单位 sp），不要用乘数：各平台的字体度量不同。
- 550 字重：Compose 可直接用 `FontWeight(550)`（可变字体生效）；Flutter 用 `FontVariation('wght', 550)`，降级为 w500。
- 表中 dp 字号不应随系统字号缩放：Compose 需除以 `fontScale`，Flutter 用 `TextScaler.noScaling`。其余文字按 G4 / G5 规则夹住缩放上限。
- 圆角默认用名义半径，加上 §4 的连续曲率贝塞尔路径。Flutter 的 `ContinuousRectangleBorder` 曲线不同，需要自定义 Path。OS17 的 G2 曲线（`addSmoothRoundRect16`）数学不在反编译中，**无法精确复刻**。
- 阴影：光源几何接口是 OPLUS 私有的。非 ColorOS 设备用普通阴影近似，颜色取表中的黑色 alpha，模糊半径需要目测校准（与 elevation 的对应关系未确认）。焦散可以省略；如要近似，可以用底部白色渐变高光加 1px 半透明描边（建议）。

**跨端 token 表（颜色见 §1.2 的"建议 token"列）**

| token | 值 |
|---|---|
| type.displayL / M / S / XS | 72/96、36/50·600、32/46·600、24/34·600（字号 sp / 行高·字重） |
| type.headlineL / M / S / XS | 28/40·500、20/28·500、18/24·550、16/22·500 |
| type.bodyXL / L / M / S / XS | 16/22、15/20、14/20、13/18、12/16（400） |
| type.buttonL / M / S | 16/22·400、14/20·500、12/16·500 |
| type.caption / tag | 10/14·400、10/14·500 |
| space.pageH / cardInner / gridGutter | 16 / 16 / 8dp（Medium 24/·/8，Expanded 40/·/12） |
| space.groupTop / groupTitleV / cardGap | 12–16 / 8 / 8dp |
| size.listItemMin / divider | 60dp / 0.33dp |
| radius.xs…xxxxl / full | 4、8、12、16、20、24、28、32 / 72dp |
| shadow.lv1…lv5 | alpha 20 / 10 / 34(3A) / 40(3B) / 48 / 46，暗 60 / 50 / 68 / 120 / 150 / 140 |
| icon.sm / md / lg / list | 16 / 20 / 24 / 24·32·36·50dp，stroke 1.4 / 24 |
| scrim.dim | 0.2 / 暗 0.5 |

## 来源清单

- `Gallery-res\...\values\attrs.xml`、`styles.xml`（Theme.COUI、Theme.COUI.Dark/Light/Blue/Main、COUIOverlay.Theme.*、couiText*、AppTheme、CommonDefaultTheme、Widget.COUI.COUINavigation*）
- `values\colors.xml`、`values-night\colors.xml`、`values\dimens.xml`、`values-v35\dimens.xml`、`values-night\dimens.xml`、`values\integers.xml`、`values-night\integers.xml`、`values-w600dp\dimens.xml`、`values-w840dp-h480dp\dimens.xml`、`values\arrays.xml`（coui_theme_arrays_*）
- `color\coui_navigation_*`、`coui_bottom_tool_navigation_item_selector`、`coui_tint_selector`、`coui_search_icon_color`；`drawable\coui_back_arrow*`、`main_tab_photo_icon*`
- `com\coui\appcompat\theme\COUIThemeOverlay`、`baseview\delegate\ActivityDelegate`、`darkmode\COUIDarkModeUtil`、`COUIDarkModeHelper`、`COUIDarkModeUtil`（effect 包）
- `textutil\COUIChangeTextUtil`、`roundcorner\RoundCornerUtil`、`roundRect\COUIShapePath`、`uiutil\ShadowUtils`、`causticshadow\COUICausticShadowEffect`、`COUIEffectVersionUtil`、`floatingactionbutton\COUIFABShadowUtils`，以及 button / chip / searchview / toolbar / segmentbutton / cardlist / dialog / panel 各组件中的圆角与焦散调用
- `com\coui\component\responsiveui\breakpoints\Breakpoints`、`layoutgrid\LayoutGridSystem`、`MarginType`、`window\WindowTotalSizeClass`
- `framework-jadx\...\com\oplus\util\OplusBaseFontUtils`、`OplusFontUtils`；`graphics\OplusPathAdapter`、`OplusPath`、`OplusPathSmooth`；`view\OplusSmoothRoundedManager`；`darkmode\OplusDarkModeManager`
- 交叉核对：`AlarmClock-jadx\resources\res\values*`（圆角、焦散、行距、主色值一致）
