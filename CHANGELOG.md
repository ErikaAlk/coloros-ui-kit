# 更新记录

## Unreleased

- 仓库采用 Apache License 2.0。

- Compose 新增 `CoFoldingCategoryTitle`：可收起的分组标题，收起时显示数量，右侧可放图标按钮（spec 06 §3）。
- Compose 新增 `CoStatusDot`：列表行左侧的状态标记，分处理中、需要处理、有新内容和空闲四种（spec 05 §12）。token 新增 `statusDot`。
- Compose `CoMenuItem` 新增 `divided`，在菜单的两组选项之间画分割线（spec 04 §3）。token 新增 `popupMenu.divider`。
- 修复 Compose `CoPullRefresh` 在刷新瞬间完成时停在下拉位置的问题。
- Compose `CoBottomSheet`、`CoAlertDialog` 和 `CoNavHost` 在退场开始时就释放输入焦点，键盘随动画一起收起。面板和对话框同时交还窗口焦点，下面的输入框随退场动画弹出键盘。

- **页面转场可以随时打断**：Compose `CoNavHost` 与 Flutter `CoPageRoute` 在打开、返回、归位途中都能侧滑，页面从当前位置跟随手指。确认返回后立即切换到上一页，可以接着侧滑下一页。Compose 的页面改用 `coPage` 注册，参数与 `composable` 相同，支持类型化路由，用 `composable` 注册会直接报错。`CoNavHost` 移出界面后再次显示时，回到原来的页面和状态。

- **Compose 面板**：`CoBottomSheet` 新增 `dirty`。有未保存改动时，下拉、返回、点空白处或点“取消”第一次只提示，同一种方式再做一次才关闭。面板顶栏的“取消”改用 `LocalCoBottomSheetCancel`，提交成功后仍用 `LocalCoBottomSheetClose`。

- Compose 单行输入框的空提示垂直居中，聚焦时向上浮动，清除按钮出现时保持行高稳定。

- 所有移动应用采用沉浸式手势横条。Compose 和 Flutter 新增 `coScrollBottomPadding`，供列表和网格计算内容末尾的留白。更新示例页和可滚动侧栏。

- 悬浮导航周围保持透明。Compose 提供 `CoFloatingNavigationBarHeight`，供页面计算列表末尾和底部操作区的留白。

- **Compose 数字滚轮**：无障碍服务设置数值时会停止尚未结束的滚动，直接选中目标刻度。跨越多个刻度时只回传最终值。
- **网页、平板与电脑**（SOMB-28，research/candidates/009）：融入 17 个外部设计资源，原有公开接口保持兼容，AGP、Kotlin 版本不变。
  - token 新增 `motion.duration / easing / stagger / gesture / reduced`、`layout`、`desktop`、`toast`、`floating`、`drag`、`chart`、`icon`、`showcase`；`layout.wide` 为 1600。生成器新增三种输出：网页 CSS 与 Tailwind 主题（弹簧烘成 `linear()` 曲线）、PySide6 `tokens_g.py`、Penpot 多集合导入文件 `tokens/coloros17.penpot.json`。
  - 新增 spec 12（动效、浮层定位、轻提示、拖拽排序、图表、功能图标、展示效果）与 spec 13（平板、电脑与网页布局），四端共用行为样例 `spec/fixtures/cross-platform.json`。
  - 网页组件 `web/`：按 shadcn/ui 方式组织并带注册表，含 24 小时制时间输入 `TimeField`（数字输入加滚轮，参数取 `picker`），交互用 Radix UI 与 Floating UI，动效用 Motion，另有 Sonner 轻提示、dnd kit 排序、Recharts 图表、Lucide 图标、展示效果；每个组件有 Storybook 故事；Playwright 验收脚本覆盖五个视口与浅色深色，并检查服务端渲染与水合；`npm run penpot:verify` 用 Penpot 官方库导入核对，`npm run registry:verify` 在全新工程里按 README 安装全部组件并构建。
  - Compose 新增 `CoToastHost` / `CoToastState`、`CoReorderableList`、`coFloatingPlacement` / `CoFloatingPositionProvider` / `rememberCoFloatingArea`、`coWindowClass` 等布局函数、`CoMotionSpecs`；`CoPopupMenu` 与 `CoToolTip` 改用统一定位规则，避开系统栏、键盘与折叠铰链，实际宽高不超过可用区（放不下时在浮层里滚动），可用 `LocalCoFloatingArea` 指定不可用区域。kit 新增依赖 `androidx.window:window:1.5.0`。示例新增“轻提示与排序”页，示例首页的列表让出键盘。
  - Flutter 新增同名的 `CoToastHost` / `CoToastController`、`CoReorderableList`、`coFloatingPlacement`、布局函数与 `CoMotionSpecs`；`showCoMenu`、`showCoToolTip` 改用统一定位规则，避开键盘与折叠铰链，放不下时限高并在浮层里滚动。示例新增“轻提示与排序”页。
  - Compose、Flutter 新增 `CoAdaptiveNavigation`（紧凑窗口悬浮底栏、中等窗口竖栏、展开与宽屏 224dp 侧栏，换分级时内容状态保留）、`CoNavigationSidebar` 与 `coButtonWidth`，token 新增 `adaptive.sidebar*`。两端示例首页接入：平板横竖屏都显示侧栏，列表和顶栏在 720 内容列里，按钮定宽 320。
  - 两端 `CoTextField` 聚焦期间整块（文字、下划线、错误说明）留在滚动容器的可见区：获得焦点、键盘高度变化、错误说明出现或更换时各滚一次，错误说明不再藏在键盘后面。Flutter 按窗口指标判断键盘、旋转与分屏，页面用 `Scaffold` 时同样有效。token 新增 `input.revealDuration`。
  - 四端轻提示的停留时间只在可见时计算，任何方式关闭（含点操作按钮）都让后面的补位；排序列表在拖动中遇到宿主增删或重排时放弃这次拖动，只改内容时照常放下并提交最新内容；手柄按下就取得这根手指，外层滚动不会抢走拖动，手柄以外照常滚动；换位不改变滚动位置，首行拖到下面时列表停在原处；拖动中其他手指（包括按在同一手柄上的）的操作不影响这次拖动，发起拖动的手指松开时立即放下；拖动中按下的手指一直到抬起都不滚动列表，拖动结束后新按下的手指照常滚动。网页面板有未保存改动时，同一种关闭方式做两次才关闭，换一种方式会重新提示，按住 Esc 或回车不放只算一次。
  - 四端浮层定位以可用区为准：键盘把一侧压得很矮时浮层缩到该侧空间并滚动，锚点落在留白或键盘后面时浮层仍留在可用区里；键盘盖住锚点所在的整个折叠分区时菜单和气泡关闭，交还点击和键盘焦点。定位结果新增 `hidden`（Compose、Flutter）与 `Placement.hidden`（桌面）。Flutter 只把铰链和半开的折叠线当作分屏，摄像头开孔由安全区处理。桌面 `place_popup` 按实际尺寸再摆一次，固定尺寸的浮层放不进一侧时换到另一条轴，两条轴都放不下时收进整个可用区。网页轻提示的计时在鼠标或触控笔悬停时暂停，按指针坐标逐帧判断，提示以同一 id 换成成功或失败、或手指点了别处后同样有效；触摸轻点不算悬停，松手后照常计时；按住提示的每根手指分别记录，全部抬起后才恢复计时，卸载轻提示容器时清除按住与悬停的记录；是否可见按页面上实际渲染的堆叠判断；每条提示交给 Sonner 的是内部生成的 key，数字与字符串同值的 id 各算各的，任意字符串都可以作 id；提示打开期间用同一 id 原位更新，关闭后再用它打开（包括旧卡片退场途中和旧提示的关闭回调里）作为新的一条出现在最前面，旧卡片退场不影响它；不给 id 时生成的 id 跳过正在使用的；点操作按钮或滑走时先关闭提示再执行调用方的回调，同一条只关闭一次、回调只执行一次；到时只调用 `onAutoClose`，滑走、点关闭或程序关闭只调用 `onDismiss`，`onDismiss` 在关闭后单独调用，参数取 Sonner 记录的这一条（与卡片实际显示一致），同 id 更新时以最后一次传入的为准，不依赖容器是否挂载，回调出错不影响页面和其他提示；`toast.promise` 的结果只更新发起时的那一条，它已被关闭（包括在结果文案回调里关闭）时不再显示结果，文案回调出错时关闭进行中的那条并上报异常，原操作的值或错误照常交还；同一帧到期时按堆叠顺序处理，已被前面回调关闭或重新打开的提示不再执行自动关闭回调；自动关闭回调抛出的异常照常上报，其他提示继续计时。网页时间输入的滚轮在矮窗口里少露几行，整行宽的下拉框列表不跨折叠铰链。
  - 网页输入框改为 COUI 下划线式（外观有变化）：`TextField`、`TextArea` 的标签在框内，聚焦或有内容时上浮，聚焦时主题色下划线从左展开，报错时标签和下划线转为错误色；`TimeField` 改为一行，标题靠左，时刻和时钟按钮靠右；文字起点与表单里其他行一致。搜索框仍是胶囊填充底。
  - 增强可读性（spec 01 §1.5）：Compose 和 Flutter 通过 `enhancedReadability` 显式启用，网页组件默认采用。启用后橙与 5 个单色主题的主色底文字改为 90% 黑，7 个亮色、2 个暗色主题的 `primaryText` 调到 3:1，输入框浮起提示与错误文字放大至 12sp。主要 Compose 控件在键盘聚焦时显示 2dp 焦点环。
  - 新增 PySide6 包 `desktop/`：token、样式、弹簧动效、浮层定位、轻提示、排序列表、Lucide 图标。
- **小米 / 红米机型使用澎湃玻璃**：按机型选择系统材质，OPPO / 一加 / 真我用 ColorOS 材质，小米 / 红米用 HyperOS 4 的玻璃，组件调用方式不变。用户选了经典材质或系统没有玻璃时改用模糊加混色，关闭高级材质或省电时画降级外观。Compose 直接生效；Flutter 打开 `CoNative.systemMaterial` 后生效。新增 token `material.hyper`，生成器支持浮点数组。还没有在小米真机上验证（spec 14）。
- ColorOS 材质只在 OPPO / 一加 / 真我机型启用。
- `WindowBlurSpec` 新增 `dark`，`ViewMaterial` 新增 `hyper`。
- Compose `CoBottomSheet`：内容滚到顶后继续下拉，面板跟手下移并可关闭；往回推先复位面板再滚内容（spec 04 §2）。
- Compose `CoAccessory` 新增 `primary`：底栏右侧的主操作圆钮，用悬浮按钮的外观；胶囊居中会压到圆钮时自动让开（spec 03 §2）。
- Compose `CoCardGroupScope.row` 新增 `onLongClick`、`trailing`、`swipe`、`key`，分组卡片里的行可以长按、左滑；行会增删时传 `key`，删除一行后下一行正常显示。
- Compose `CoCardGroupScope.choice`：在几个值里选一个的行。不超过 6 个且都没有说明时弹菜单，其余用单选对话框，选完立即生效（`list.menuMaxChoices`，spec 06）。
- Compose 左滑菜单同一时刻只展开一行，滑开新的一行会收起上一行。
- Compose 悬浮底栏的右侧圆钮出现、消失时，胶囊平滑让位，圆钮淡入淡出。
- Compose `CoTextField`：由代码填入内容时光标在末尾，打开就能接着输入。
- Compose 新增 `CoPlainTextField`：无框输入框，占位文字和正文同字号，输入后消失（spec 05 §10）。
- Compose 新增 `CoCircleButton`：44dp 主题色圆形主按钮，可带长按动作（spec 05 §1）。

- 聊天按 X 私信真机量得（2026-11-18）调整：气泡上下内边距 9 → 8dp（单行 38dp）、最宽 0.78 → 0.82 行宽、同一人连续消息间隔 2 → 5dp 且不再收角（`bubbleTightRadius` 改为与 `bubbleRadius` 同为 20dp）；会话列表头像 48 → 56dp、上下 10 → 12dp、预览间隔 3 → 1dp。

- 真机对照（17.0.1.202，120fps）：标签切换两端与设置一致（200ms COUIEase）；“移除动画”下系统只停页面转场、COUI 组件弹簧照常，本库两端全部瞬切，差异记在 spec 07 §7.5 待定；Flutter 示例的时刻选择器卡片补左右 16dp，与时钟新建闹钟一致。

- 搜索栏外阴影按 COUI 恢复：两端 `CoSearchBar` 新增 `shadow: CoSearchBarShadow`（Always / EditOnly / None），默认 EditOnly，同系统设置——常态没有阴影，进入编辑态时进度过 0.8 后焦散与外阴影渐显。`SystemMaterial.Presets.topBarButton` 新增按强度渐显的重载，Flutter `CoMaterialSurface` / `CoBarButton` 新增 `shadowFraction`。之前“搜索栏不走 ToolbarMaterialEffectDelegate、没有阴影”的判断只对常态成立。
- 搜索栏进入编辑时，有外部圆钮的情况下尾部总宽随弹簧进度线性变化（含过冲段），胶囊右端过冲从约 6px 降到约 1.7px，与 COUI 按 max / min 宽度插值一致（17.0.1.202 真机录屏对照）。

- **跟进 ColorOS 17.0.1.202**（相册 17.24.76、设置 17.0.0）：搜索栏胶囊与返回键、外部圆钮、“取消”胶囊的间距 12dp → 10dp（`searchBar.buttonGap`）。其余 COUI 常量、资源和 oplus-framework 材质接口无变化，照片转场参数不变。见 research/ColorOS-17.0.1.202-跟进.md。
- 真机 120fps 录屏对照：照片转场（两端）与相册一致，页面打开 / 返回位移（两端）与设置一致，结果写进 spec 07 §7.1、§10。照片转场示例改为直角缩略图，转场期间隐藏来源缩略图；`CoPhotoTransition` 文档说明调用方要隐藏来源缩略图。

- **照片转场**（相册 17.9.24，spec 07 §10）：Compose、Flutter 新增 `CoPhotoTransition` 与几何函数 `coPhotoTransitionFrame`，照片从 centerCrop 缩略图放大到 fit 全屏、再缩回；位置与背景两段独立动画，打开 288 / 300ms、关闭 210 / 300ms，`light` 对应 250ms 机型。新增 token `photoTransition`；生成器支持十次多项式曲线（`{"polynomial": [...]}` → `CoPolynomialCurve`，DTCG 作为扩展导出）。两端示例新增“照片转场”页（渐变色块，不含真实图片）。

- 搜索栏“取消”改为顶栏材质胶囊（两端，COUISearchBar 默认即时搜索类型的 SearchBarFunctionButton）：高 40dp、左右 16dp、14sp medium；入场在平移、缩放、淡入之外加模糊半径 30px → 0（`searchBar.functionBlurFrom`，Compose 需 API 31+）。`searchBar.functionTextSize` 16sp → 14sp，新增 `functionTextWeight`。
- 搜索栏里的胶囊、返回键和右侧按钮不再画焦散与外阴影（系统搜索栏不走 ToolbarMaterialEffectDelegate）。`SystemMaterial.Presets.topBarButton`、Flutter `CoMaterialSurface`、`CoBarButton` 新增 `shadow` 参数，默认 true。
- Flutter `CoBarButton` 文字胶囊不再随父级行高拉伸（之前在 52dp 的搜索栏行里被拉成 52dp 高）。
- Flutter 着色器统一经 `coLoadShader` 载入，本包自己跑 `flutter test` 时也能找到（之前 3 个测试因资源键带 `packages/` 前缀而失败）；加载动画的测试移到示例工程。

- Flutter 顶栏渐变模糊改为 6 条等半径横条（每条一个 `ImageFilter.blur`，同一 `BackdropGroup` 共用快照），删除 `shaders/gradient_blur.frag`：原着色器 25 个采样间距约 4px，文字被采成一格一格的小方格（PJZ110 实测）。`CoBarBackdrop` 改为无状态组件，参数不变。
- Flutter 顶栏按钮材质（半径 0，只叠两层色）不再进 `BackdropGroup`、也不挂模糊：Impeller 下共用快照时，二级页转场结束后按钮和搜索胶囊整颗变亮（暗色 30 → 89），点一下恢复、随后又变亮。
- Compose `CoListItem` / `CoCardRow` 的按压蒙层铺满整张卡片：之前蒙层在首尾 2dp 内边距里面，独立卡片按下时上下各露出一条。

- Flutter 自绘 ChipTab 的选中边缘光改用软件着色器的 CAPSULE_8 参数（暗色 α0.15）：之前把系统渲染器用的 FRAMEWORK_CAPSULE_2（α0.6）直接喂给软件着色器，选中标签一圈白边，比原生亮约 4 倍。按钮的按压光斑与原生、Compose 真机对比一致，未改。
- Compose 面板入场等窗口真正显示、内容排完再开始，入场前一直停在屏幕外：之前第一次测量只有手柄高度（72px），面板从那里“入场”，一出现就到位、遮罩一帧内全暗。对话框同样等窗口显示后再入场。
- 展开分组收起时标题行保持 Head，直到子项完全收起才变回独立卡片（两端）。Flutter 卡片间距检查改为按实际露出的区域（与祖先的裁剪求交），收起途中被裁掉的行不再误报红框。

- **卡片间距硬约束**（DESIGN §6.1）：Compose `CoCard`/`CoCardRow`/`CoListItem` 和 Flutter 同名组件在可调试构建里登记位置，布局停稳后检查同一页面的卡片：上下相邻的独立卡片至少隔 12dp（同组 Head/Middle/Tail 除外），并排至少 8dp，对话框和没开 `grouped` 的面板里不能放卡片。违规的卡片画红框；Compose 调用 `CoCardSpacing.onViolation`（`strict = true` 时直接抛异常，示例应用开着），Flutter 走 `FlutterError.reportError`，widget 测试直接失败。新增 token `list.cardGapMin`、`list.cardGapSideMin`。Flutter `showCoBottomSheet` 增加 `grouped`，与 Compose 一致。
- 重做 `CoStreamingText` 和 `CoThinkingSection`（两端）：思考正文为空时不画竖线；展开收起按 400ms 高度过渡，收起后正文保持挂载、再展开不重播；竖线改为圆头色条，按压只画在箭头上；新增 `title` 参数传入“已深度思考（用时 N 秒）”“思考已停止”等结果文案；Compose 在组合阶段同步换正文，不再迟一帧；系统关闭动画时直接显示；读屏不再随每个片段重复播报整段。示例改为模拟模型输出的独立页面（问题、思考、回答、停止 / 重新生成）。
- 日期、时间选择器的外框占满宽度、各列整体居中（Compose `CoTimePicker` 之前靠左）；限时选择器去掉横向滚动。
- 月历标题栏按 `coui_calendar_picker_header_material` 重做：上 / 下个月是 24dp chevron 图标键，标题 16sp medium 加 16dp 实心三角，上下各留 16dp。新增 `calendar.header*`、`nav*`、`titleIconSize`、`marginV`。
- Chip 标签栏左右留 16dp，不裁剪选中标签的阴影；Flutter 数字键盘的侧边操作支持读屏名称。
- Flutter 示例重做：首页入口拼成一张卡片；私信改为会话列表 + 会话页，消息从输入栏和导航栏下面滚过，不再垫实色；日期与输入改为可滚动页面，标签切换时容器高度过渡，数字键盘放在深色壁纸上演示锁屏光效；搜索结果与标签栏之间留出间距。Compose 聊天页去掉导航栏处的实色底。

- Compose 和 Flutter 新增 `CoStreamingText` 和 `CoThinkingSection`，支持累计正文分段追加、按字素淡入、思考过程展开收起和完成状态。

- Flutter 新增 `CoCard`、`CoCardRow`、面板标题、顶栏菜单和浮动编辑工具栏。示例首页提供私信和日期输入入口。
- Compose 和 Flutter 新增侧边窗格、会话列表行、Chip 标签栏、月历、限时选择器、数字键盘、可展开分组和 Lottie 加载，浮动工具栏支持增删操作中途改变。
- 十种单色主题使用系统资源中的独立参数。生成器支持 DTCG，两端示例提供本地截图回归基线。Flutter 示例升级到 3.50。

- Flutter 示例首页新增“搜索闹钟”，底栏搜索按钮也可进入。支持关键词和分类筛选、时间排序，无结果时显示新增的 `CoEmptyState`。

- Flutter 搜索框在编辑中被禁用时释放焦点、收起取消按钮并保留搜索词。重新启用后可点击继续编辑。

- Compose 和 Flutter 搜索框失焦后自动收起“取消”按钮，恢复右侧操作按钮并保留搜索词。点击“取消”会清空搜索词。

- 页面离开时清除入口控件的按压遮罩和光斑，返回时入口直接显示常态。

- Compose 和 Flutter 的普通页面打开与返回采用 ColorOS 系统滑动弹簧。居中对话框关闭时原位淡出，Flutter 底部对话框按卡片高度滑入。申请通知权限时，从功能入口直接调用系统授权弹窗。

- Compose `CoNavHost` 和 Flutter `CoPageRoute` 使用 ColorOS 的预测性返回弹簧。拖动时前景页跟随触点，松手后按手势速度继续退出，取消时从当前位置复位。

- 聊天输入栏展开和收起回复预览时平滑改变高度，切换回复对象时名称与摘要交叉淡化。

- Compose 和 Flutter 聊天支持向内侧滑动回复：对方的消息向右滑，自己的消息向左滑。输入栏可展示回复对象和单行原文摘要，支持取消回复并保留草稿。

- Compose 对话框操作按钮支持 `loading`，使用库的加载动效，加载期间禁止重复点击并保留窗口。
- 对话框内点击内容空白区域清除输入焦点，保持窗口打开；点击外部遮罩仍按关闭规则处理。

- **键盘、转场、顶栏、聊天输入栏**（2026-11-17，用户在 PJZ110 上发现）：
  - 键盘避让：`CoTheme` 在窗口挂上后把它设成 adjustResize（首次组合时设会被系统改回 adjustPan，spec 09 §5.1）；对话框、面板窗口同样设，并让出 navigationBars ∪ ime；`CoChatComposer` 自己让出导航条和键盘。修掉聊天页键盘弹起时"多出一个键盘区域"（整窗上推 + 页面再让一次）。
  - 点空白处失焦收键盘：Compose `Modifier.coClearFocusOnTap()`（`CoTheme` 根部已加，对话框、面板卡片也加，点卡片空白不再触发外部关闭）；Flutter `CoTapOutside`，`CoTextField` / `CoSearchBar` / `CoChatComposer` 已接上。`ClearFocusOnTapTest` 三条。
  - 页面转场闪屏：旧页变暗原来是透明度 1 → 0.5，透出浅色窗口背景，整屏发灰。Compose 新增 `Modifier.coPageHost()`（宿主衬黑），Flutter 改为叠黑色前景。**应用的 NavHost 要加 `coPageHost()`**。
  - **破坏性**：`CoTopBar` 的 `scrolledPx`（Flutter `controller`）改为必填，不再默认没有背景；不滚动的页面显式传 `{ 0f }` / null。
  - 聊天输入栏：去掉底部渐变模糊托底；输入胶囊改用悬浮底栏材质，附件钮改用新的 `CoChatRoundButton`（附属圆钮材质，Compose / Flutter）。顶栏按钮材质不模糊（半径 0），托底去掉后消息会从按钮里透出。
  - `CoPullRefresh(indicatorTop)`：和顶栏一起用时内容照常滚到顶栏下面，加载圈从顶栏下缘算。
  - sample：「新组件」「场景组件」页内容滚到顶栏下面并传滚动距离；转场宿主加 `coPageHost()`。
- 全局 DESIGN.md 新增 §8.1 独立页面、面板、对话框、菜单怎么选（依据时钟各流程的容器分工，附校园卡充值的例子）；roadmap 新增 2.8 应用重新设计待办。
- 全局 DESIGN.md（`~/.claude`、`~/.codex` 两份）：新增 §6.1 容器间距约束（框不许贴在一起、对话框里不放卡片）、§11.7 选择控件怎么选（二选一用分段按钮，不用一张张卡片加"已选择"文字）、材质选档与转场宿主两条。

- Compose 对话框避让软键盘，并为操作按钮保留空间；增加 `dismissEnabled`，可在提交请求时禁止返回和点击遮罩关闭。

- **补齐常见场景的组件**（2026-11-17，roadmap 2.3 / 2.5 / 2.6 的大部分），Compose 与 Flutter 同步，参数进 token 的 12 个新组：`choice`、`dateTimePicker`、`pageIndicator`、`expandArrow`、`loadingButton`、`slideView`、`indexBar`、`scrollBar`、`adaptive`、`floatingToolbar`、`appInfo`、`pullRefresh`。
  - 对话框单选 / 多选：`CoRadio`、`CoChoiceItem`、`CoChoiceDialog`（Flutter `showCoChoiceDialog`）。行参数从 COUI 布局资源补齐（spec 04 §1.1）。
  - 选择器：`CoDatePicker`、`CoTimePicker`、`CoDateTimePicker`（spec 05 §8）。`CoNumberPicker` 新增 `showDivider`（默认 true，不影响现有调用）。
  - `CoButton(loading = true)`：COUILoadingButton 的三点明暗动画（spec 05 §1）。
  - `CoPageIndicator`、`CoExpandArrow`（spec 05 §15–16）。
  - 列表：`CoSwipeActions` 左滑操作与拉到底删除（06 §11）、`CoIndexBar` 字母索引（06 §12）、`CoScrollbar` 可拖动滚动条（06 §6）、`CoPullRefresh` 下拉刷新（本库自有，06 §13.1）。
  - 页面：`CoAppInfoHeader`、`CoFullPageStatement`（06 §7）。
  - 大屏与栏：`CoListDetail`、`CoNavigationRail`（06 §1.4、03 §9），`CoFloatingToolbar`（03 §3）。
  - 测试：Compose `ScenarioHelpersTest` 6 条、Flutter `scenario_helpers_test.dart` 6 条（指示点档位与窗口、加载点时间线、索引折叠、日期列序、双栏宽度、越界阻尼可逆）。kit 34 条、Flutter 14 条全过，`flutter analyze` 无问题。
  - sample 新增「场景组件」页（`--es page scenes`）。PJZ110 上验证：左滑删除最初每帧都在重组，拖动和删除动画明显卡顿，改成只在布局阶段读位移后，一次左滑删除 140 帧掉帧 2.86%；拉到底删除原来按阻尼后的位移判断，几乎触发不了，改成按手指距离。

- Compose `CoDialogButton` 支持 `enabled` 与 `dismissOnClick`，便于在标准对话框按钮栏中执行刷新等保持窗口的动作；默认点击关闭行为不变。

对应 ColorOS V17.0.0（PJZ110，Android 17），COUI 取自相册 17.9.24、时钟 17.6.70。

- **跟进正式版 17.0.0.103**（roadmap 2.1）：拉取全部系统包，对 145 个应用的 COUI 资源取多数值，并对比 5 个大应用的 3663 个 COUI 常量，结论是参数与基线一致，token 值不变。oplus-framework 的材质接口也没有变化。spec 补充：面板导航栏衬底渐变（04 §2）；滚轮组合、页面指示点、展开箭头、Lottie 加载（05 §8、§15–17）；左滑操作、字母索引、COUI 没有的件（06 §11–13）；系统替换 Activity 转场（07 §7.1）；与系统短信对照（10 §10）。AI 界面的逆向结论写进候选 006。
- **真机 A/B（2026-11-17，PJZ110 17.0.0.103）**：
  - 搜索栏对照设置首页：胶囊高度、底色、描边高光、图标与文字都一致；补上胶囊内左侧 4dp 和右端 4dp 的留白（token `searchBar.iconStartGap` / `endGap`，COUI `inner_search_icon_start_gap` / `edittext_end_gap`）。`searchBar.functionPaddingH` 按 COUI 资源由 12dp〔推〕改为 16dp〔确〕。
  - TabLayout 对照设置「信任的凭据」：字号、选中 / 未选中颜色、指示条高度、宽度和位置都一致；指示条改成直角（COUI 用 `drawRect`，本库原来是圆头）。
  - 页面转场：逐帧看设置进二级页，系统转场里旧页**会**变暗（spec 07 §7.1），`dim` 默认保持 true（Theme.COUI 原版）。11-16 一度按资源推断改成 false，没发版前已改回。

- **研究与演进机制**（`research/`）：来源清单与核实状态、候选设计的记录模板与七项评估标准、更新流程与节奏、2026-11 基线评估、演进路线。新增 `tools/design_watch.py`：抓取 `research/watch.json` 里的 21 个来源（15 个自动比对，6 个需要登录的站按周期提醒人工看），只报告变化，不改 spec 和代码。
- **曲线 token**：生成器新增 `{x1, y1, x2, y2}` 值类型（对应 DTCG `cubicBezier`），生成 Kotlin / Dart 的 `CoCurve`（`.easing` / `.curve`，Compose 另有 `.tween(ms)`）与 TS 的四元组，`web/runtime.ts` 加 `coCurveCss`。
- **TabLayout**（COUITabLayout，spec 03 §8）：Compose / Flutter `CoTabLayout`，40dp、16dp 不缩放文字、选中 Medium；指示条宽同文字（最小 32dp〔推〕），切换时长 min(300, 150 + 50 × 跨越项数) ms、COUIEase；选中项滚到中间；两端 58dp 渐隐（可滚时才有）；选中振动 302。token `tabLayout`。
- **搜索栏**（COUISearchBar，spec 03 §7）：Compose `CoSearchBar` + `CoSearchBarState`，Flutter `CoSearchBar`（`GlobalKey<CoSearchBarState>` 可调 `cancel()`）。40dp 顶栏材质胶囊、自绘放大镜 `CoSearchIcon`、清除键；进编辑态外部钮缩到 0.8 收起、“取消”从 0.5 放大进来（弹簧 (0.25, 0.5)）；输入法回车为搜索。本库不依赖 androidx.activity，系统返回退出编辑由应用处理。token `searchBar`。
- **页面转场**（Animation.COUI.Activity，spec 07 §7）：Compose `CoPageTransitions.enter / exit / popEnter / popExit`（给 NavHost），Flutter `CoPageRoute` 与 `coPageTransition()`。350ms 四段曲线，旧页让出 30% 并淡到 0.5（真机已确认），`dim = false` 为 NoAlpha 变体。token `pageTransition`。
- **聊天按 X 私信真机界面重做**（spec 10，2026-11-16 在 PJZ110 上打开 X 看过）：长按改为 COUI 面板 + `CoMessageActionPanel`（2 行圆底表情 + 操作列表），**删除 `CoReactionBar`**；新增 `CoChatHeader`（悬浮按钮、居中头像、名字材质胶囊、顶栏同款渐变模糊）、`CoChatMedia`（图片气泡）、`CoDownIcon`；纯表情消息放大不画气泡；正文改 `type.bodyXL`；输入栏的语音键与发送键在输入框内交替，输入框固定 22dp 圆角，下面托自下而上的渐变模糊。Compose 与 Flutter 同步。
- **系统材质支持固定圆角**：`ViewMaterial.cornerRadiusPx`（null 仍为胶囊），外阴影轮廓同步；Flutter 原生材质模式从 `RoundedRectangleBorder` 取半径传给原生。顶栏渐变模糊支持自下而上（bridge `gradientBlurBackground(fromBottom)`、着色器 `uFlip`），Flutter 的顶栏背景公开为 `CoBarBackdrop`。`CoMaterialSurface`（Compose）尺寸变化时重新应用材质。
- **聊天**（spec 10，新章）：布局与交互参考 X 私信，视觉全部用本库 token（用户 2026-11-16 定的原则：视觉材质基底是 COUI，布局交互可以参考其他应用）。Compose `Chat.kt` / Flutter `chat.dart`：`CoChatBubble`（自己的主题色、对方的 fill8，同一人连续消息按 `CoBubbleGroup` 收拢相邻角，跟手按压，长按振动回调，向右滑动回复：阻力 0.5、最多 80dp、越过 56dp 振动，读屏「回复」操作；回应胶囊可多个）、`CoReactionBar`（顶栏胶囊材质的表情条）、`CoChatComposer`（材质输入胶囊最多 5 行，有文字时发送键从 0.5 放大进来）、`CoTypingIndicator`、`CoChatDivider`、`coChatGap`。token `chat`。会话列表行未做。X 的具体布局细节标了〔待对照〕，需要拿截图核对。**已编译、测试通过，未上机。**
- **动效档位**（research/candidates/002）：token `motion.spatial.{fast,medium,slow}`（(0.2, 0.28) / (0.2, 0.4) / (0.25, 0.5)）与 `motion.effects.{fast,medium,slow}`（(0, 0.2) / (0, 0.3) / (0, 0.5)），每档都是现有组件的 COUI 原值，给 COUI 没有原参数的场景用；现有组件 token 不变。
- **系统「移除动画」**（research/candidates/001）：Flutter `CoMotion.reduced`（读 `SemanticsBinding.instance.disableAnimations`），打开时 `CoSpringValue.animateTo` 直接到位；`reduce_motion_test.dart` 三条（已通过）。Compose 不用改：框架按 `ANIMATOR_DURATION_SCALE` 缩放所有动画，缩放为 0 时直接结束。
- Compose `ClearIcon` 从 `TextField.kt` 私有改为模块内可见，搜索栏复用。
- **以上新组件 2026-11-16 已在 Windows 上编译与测试**：`:kit:compileDebugKotlin`、`:kit:testDebugUnitTest`（25 条全过）、`:sample:assembleDebug`、`flutter analyze`（无问题）、`flutter test`（8 条全过）。**还没上真机、没和系统应用 A/B**，步骤见 `research/roadmap.md` 第 0 项。

- `CoListItem(cardModifier)`、`CoCardRow(cardModifier)`（Compose，NanoMuse 做共享元素转场时补的）：`modifier` 作用在包含左右 16dp 外边距的整行，`cardModifier` 作用在卡片本身，页面从行里长出来时边界才贴合卡片。默认空修饰符，现有调用不受影响。`CardModifierTest` 两条。

- **TypeScript 参数**（React Native 网页与桌面用，Happiest 接入时补的）：生成器新增 `web/tokens.g.ts`，结构与 JSON 相同，颜色转成 React Native 可用的 `#RRGGBBAA`，混合模式转成 CSS `mix-blend-mode` 名称，dp / sp 为逻辑像素；`web/runtime.ts` 手写亮暗取值与弹簧换算，公式与 Kotlin、Dart 相同。`--check` 一并校验。

- **修：点在行尾复选框上没反应**（Compose，拾笺多选删除真机发现）：`CoTrailing.CheckBox` 里的复选框只负责显示，但 `CoCheckBox(onCheckedChange = null)` 仍挂着一个禁用的 `triStateToggleable`，落在复选框上的点击被它吃掉、整行收不到，只有点文字才勾得上（`CoListItem`、`CoCardRow` 都受影响）。只显示时改成只带语义、不挂可点节点，和 `CoSwitch` 一样。`TrailingTapTest` 两条，修复前红在预期断言上。

- **拾笺多选删除时补的件（Compose，Flutter 还没跟）**：编辑工具栏 `CoFloatingEditToolbar` / `CoToolItem`（COUIBottomFloatingEditToolbar 小屏竖排，spec 03 §4）：多选时顶替悬浮导航栏、放同一位置，胶囊材质、跟手、光斑与导航栏相同；只有一项时宽到 148dp，所有项禁用时胶囊不跟手；整栏从底下滑进滑出（弹簧 (0.25, 0.38)），滑出后拿出组合不接点击。token 新增 `floatingNavBar.editSingleItemMaxWidth / editShow`。`CoCardRow(onLongClick)`：长按（进多选这类），振动一下，按压蒙层和点按是同一份。`CoCardRow(trailing)`：和 `CoListItem` 同一套行尾部件，开关、复选框时整行是一个可切换节点（多选列表用 `CoTrailing.CheckBox`，读屏读得到勾选状态）。

- **修：隐藏的悬浮底栏和消失的 Snackbar 还能被点到**（Compose，拾笺接入时审查发现）：`CoFloatingNavigationBar(visible = false)` 只是透明加缩小，仍在组合里接住点击，挡住下面的列表行、悄悄切换选中项；现在淡出途中不派发选择，淡完整个拿出组合（spec 03 §1 “隐藏时不接收触摸”）。`CoSnackBarHost` 出场后一直留着最后一条，透明的“撤销”还能被点到；现在出场后清掉，动作只在显示时能点、点一次就收起。Flutter 两处本来没有这个问题。
- `CoTrailing.CheckBox`（Compose）：多选列表的行尾复选框，整行是一个可勾选节点（role Checkbox），读屏不再读出两个对象。
- **修：甩到顶后马上往下翻，列表翻不下去、只剩一下回弹**（Compose，真机录屏确认）：回弹动画在跑的时候手指再拖，两边同时改偏移，越界归不了零；松手时又被当成「还在越界」，这一甩被回弹吃掉。现在新的拖动 / 松手先停掉回弹动画；越界中**往回**甩照常惯性（先收越界再滚列表），**往外**甩才原地回位、不带松手速度（COUI springBack）。`OverscrollFlingTest` 四条。
- **修：快速甩动列表，停下后又弹一下**（Compose，真机录屏确认）：`OverscrollEffect.applyToFling` 的 `performFling` 返回的是「消耗了多少」，越界回弹把它当成了剩余速度，列表中间每次甩完都拿整个甩动速度再弹一次（峰值约 280px）。剩余 = 总速度 − 消耗（`OverscrollFlingTest`）。
- **修：列表卡片一进屏幕就闪一下、滚动卡**（Compose）：按压蒙层按「是否按下」驱动，首次组合走了一遍松手逻辑（补到 70% 再淡出），每一行进屏都闪、几十行同时跑动画逐帧重组。改成按按下 / 松手 / 取消事件驱动，取消不补；进度在绘制阶段读（`pressMaskTargets`，`PressMaskTest`）。Flutter 的蒙层按下即显示、滑动不取消，改成等 `kPressTimeout`、超过 `kTouchSlop` 取消。
- 大标题吸附（Compose）：松手到惯性开始之间的空档可能被当成「停了」，等一帧再复查。**这是按代码推断的竞态，真机上没复现过**；用户看到的「一快就弹」实际是越界回弹的速度用错了（见上一条）。
- 卡片列表中间行（上下都不圆）直接用矩形裁剪，不再反射生成平滑路径。
- **修：不传宽度的滚轮一个数字都不显示**（Compose，bird_alarm 接入时发现）：`CoNumberPicker` 用 `Canvas` 画，Canvas 是 Spacer，只有组件自带的 `widthIn(min = 64dp)` 时它自己量出 0 宽，外层只把占位撑到 64dp，实际画布宽 0，数字全被 `clipRect` 裁掉、分隔线只剩一截。示例应用给了 `weight(1f)` 所以没暴露。改成空 `Box` + `drawBehind`，默认就是 64dp 宽。
- **修：点开关时外层的点击也跟着触发**（Compose，bird_alarm 接入时发现）：`CoSwitch` 只在拖动时消费事件，点按的抬手不消费，放在可点的卡片里（点卡片编辑、点开关切换）时一点开关，卡片的点击也触发了。现在抬手消费掉。列表行的开关是整行接管，不受影响。
- `CoBottomSheet(grouped = true)`（Compose）：面板里装卡片分组时底色换成 couiColorSurfaceWithCard（token `surfaceGrouped`），亮色下白卡片放在白面板上看不出分组（spec 04 §2）。
- **修：开关每次启动只能切一次**（Compose，bird_alarm 接入时发现）：`pointerInput` 的手势协程第一次触摸时启动，之后只在 key 变化时重启，`CoSwitch` 在里面直接读 `checked`，一直是第一次点时的值，第二次点提交的还是同一个值。同类问题一并修掉：`CoSeekBar` 甩动途中上报的是组件第一次组合时的 `value`（`animateDecay { change(value) }` 里的 `value` 解析成了参数，不是滑块位置），甩完值被改回去；`onValueChangeFinished` 也是旧的；`CoNumberPicker` 范围变了以后点上 / 下行还按旧范围截住；`CoFloatingNavigationBar` 派发给旧的 `onSelect`、按旧的项宽判定点在哪一项。`StaleGestureTest` 四条，在 Robolectric 上跑（kit 的 JVM 测试新增 Robolectric 与 Compose ui-test，只在 testImplementation）。Flutter 在事件发生时读 `widget`，没有这个问题。
- 示例应用的 release 包用 debug 签名，看滚动性能用它：debug 包可调试，ART 不做预编译，Compose 明显卡。
- **应用主题色（Compose；Flutter 见下一条）**：`CoThemeColor` + `CoTheme(themeColor = …)`，默认蓝，新增 COUI 橙（`Theme.COUI.Orange`，token `themeColor.orange`）。开关、按钮、Chip、复选框、滑块、进度、输入框、悬浮按钮、对话框按钮、Snackbar、气泡提示、空状态都改从主题色取；`ThemeColorTest` 扫源码，防止组件再直接读蓝色常量。
- **应用主题色（Flutter）**：`CoThemeColor`（`blue` / `orange`，也可自己构造）+ `CoTheme(themeColor: …)` / `CoTheme.system(themeColor: …)`，组件里用 `CoThemeColor.of(context)` 取。与 Compose 同一批组件改从主题色取；主按钮和悬浮按钮的材质混色（自绘配方、软件材质填充、传给系统材质的 primary）也跟随主题色。`test/theme_color_test.dart` 扫源码防止组件再直接读蓝色常量。
- **Minto 接入时补的通用件（Compose，Flutter 还没跟）**：`CoCardRow`（内容自定的卡片行，和 `CoListItem` 共用外框）、`CoTrailing.Custom`（可带箭头）、`CoCardGroupScope.row`、`CoCard`、空状态 `CoEmptyState`（token `emptyState`）、面板顶栏 `CoPanelTitleBar`、`CoBarAction.menu / enabled`（顶栏按钮挂溢出菜单、禁用态）、`CoChip` 前置图标（token `chip.iconSize / iconGap`）、`CoProgressBar` 颜色参数、`CoTextField` 的 `keyboardActions`、`LocalCoBottomSheetClose`（面板内容里调它先播退场再关，取消 / 提交成功都走它）。
- 修（Compose）：面板和对话框窗口不铺到挖孔区，挖孔屏上状态栏露一条黑边；系统材质不可用时弹出菜单的回退阴影被窗口裁成方块、菜单被推离锚点；内容只比屏幕高一点时松手整页弹回顶部、最后几行看不到（停在内容末尾时不再吸附，Compose 与 Flutter 同规则，`LargeTitleSnapTest`）；大标题吸附动画被手指打断后吸附整个停掉（`CancellationException` 冲出了收集协程）。

- token 单一数据源 `tokens/coloros17.json` 与生成器（Kotlin Compose、材质桥、Dart）。
- 系统材质桥：视图级材质（模糊 + 双层混色、边缘光、内阴影、平滑圆角、焦散、外阴影光源）、窗口级模糊、G2 平滑圆角路径、系统材质开关与省电状态监听。
- Compose：`CoTheme`、`CoText`、跟手动画 `coTouchMotion`、聚光 `coSpotlight`、`CoMaterialSurface`、`CoSmoothShape`。
- Compose 组件：`CoFloatingNavigationBar`（时钟样式、相册附属圆钮样式、滑动切换）、`CoSwitch`、`CoButton`（主、次、透明，大小两档）。
- Compose 组件（已写，未上机验证）：`CoAlertDialog`（底部、居中，窗口级模糊）、`CoPopupMenu`、`CoListItem` / `CoCardGroup` / `CoCategoryTitle`。
- Flutter 包 `coloros_ui_kit`：`CoTheme`、`CoTouchMotion`、`CoSpotlight`（GLSL）、`CoMaterialSurface`（ColorOS 上走平台视图混合组合调用系统材质，其他设备用 BackdropFilter 近似）、`CoFloatingNavigationBar`、`CoSwitch`、`CoButton`；Android 端直接编译 `android/bridge` 源码。示例应用 `flutter/example`。
- 越界回弹换成 COUI 位移回弹（spec 06 §6）：Compose 由 `CoTheme` 通过 `LocalOverscrollFactory` 全局提供；Flutter 的 `CoTheme.system` 自动套上 `CoScrollBehavior` / `CoScrollPhysics`。修复 Compose 列表在顶部下拉时系统材质退化（拉伸越界会给内容套离屏层）。
- Flutter：光斑改为原生绘制（与材质同一渲染节点），修复“一坨白光”；跟手动画、光斑、开关拖动改用 `CoSprings`，修复按压卡顿。
- 边缘光与内发光：按 COUI 软件着色器（COUIShadowEdgeDrawable）的算法重写，Compose 用 AGSL（bridge `ShadowEdge`），Flutter 用 GLSL（`shaders/shadow_edge.frag`）。Compose 对话框、弹出菜单加上窗口类边缘光（`Modifier.coWindowEdge`）；Flutter 自绘材质的底栏、附属圆钮、按钮加上边缘光，使用 COUI 给软件路径的预设。参数全部进 token（`material.shadowEdge / softStroke / windowEdge`）。
- Flutter：`showCoDialog`（底部 / 居中）、`showCoMenu` / `CoMenuAnchor`、窗口类材质 `CoWindowSurface`（模糊 → mix 叠色 → blend 按 mode 混合，顺序由真机像素推定）与软件材质模式 `CoDrawableMaterial`。
- Flutter：列表卡片 `CoListItem` / `CoCardGroup` / `CoCategoryTitle`，行尾部件 `CoTrailingArrow / Status / Menu / Switch`。
- 顶栏 `CoTopBar` / `CoBarButton` / `CoBackIcon`（Compose、Flutter）：导航键与菜单项是 TOP_BAR 材质按钮（CIRCLE_1 / CAPSULE_1 描边 + 焦散 level2 + 外阴影等级 6），滚动后背景按 30dp 渐显为页面底色 × α + 50px 模糊。token 新增 material.topBar / topBarBlur、stroke.capsule1 / circle1、caustic.level2、topBar。
- 顶栏滚动背景改为系统应用用的渐变模糊（无硬边）：Compose 直接调 `OplusRenderEffect.createGradientBlurEffect`；Flutter 用按行变半径的可分离模糊着色器 `shaders/gradient_blur.frag`（半径 30px·(1 − t³)，覆盖层比顶栏多 24dp）。
- Compose 面板 `CoBottomSheet`：全宽贴底、上两角圆角，拖动手柄 / 下滑关闭（速度 > 500px/s 或过中点），进出场弹簧按高度插值；可选窗口模糊 + 软件边缘光。
- Flutter 边缘光单独缓存成一层（RepaintBoundary），滚动时不再每帧重跑着色器。
- Flutter 面板 `showCoBottomSheet`（与 Compose 版同规则），面板的边缘光画在内容之上。
- 复选框 `CoCheckBox`（三态、放大 1.08 + 对勾描画）、`CoChip`（颜色弹簧）、`CoSegmentedButton`（指示器弹簧、拖动跨段 302）、`CoSeekBar`（20dp 胶囊按下 ×1.4、白点滑块、305/306 逐格振动），Compose 与 Flutter 同规则；token 新增 checkbox / chip / segment / seekBar。Flutter 振动只有 302 在非 ColorOS 上退回普通点击。
- 输入框 `CoTextField`（提示浮起、聚焦下划线展开、错误色 + 抖动 + 说明、清除键）、`CoProgressBar` / `CoCircleProgress` / `CoLoading`、`CoSnackBar`（Compose 为 `CoSnackBarState` + `CoSnackBarHost`，Flutter 为 `showCoSnackBar`）、`CoRedDot`（纯点与 1–3 位数字胶囊）、`CoStepper`（边界禁用、长按连续步进、308 振动），Compose 与 Flutter 同规则；token 新增 input / progress / snackBar / redDot / stepper。
- 滚轮选择器 `CoNumberPicker`（3 行、中心带两档字号、Android 样条滑行 + 对齐整行、点上下行走一格、每换值振动 308）、气泡提示（Compose `CoToolTip`，Flutter `showCoToolTip`；箭头指向锚点中心、以箭尖为轴心缩放）、悬浮按钮 `CoFloatingButton` / `CoFabItem`（TYPE_FRAMEWORK_FAB 模糊 + CIRCLE_2，子项自下而上错开弹出），Compose 与 Flutter 同规则；token 新增 toolTip / picker / fab、material.fab、stroke.circle2，材质桥新增 `Presets.fab`。标签不单独封装。
- 顶栏大标题（`largeTitle`）：展开区 110dp，标题 32dp 随滚动平移并缩到 24dp 落进顶栏（COUIEase），收完后背景模糊才渐显；停在半收起处吸附到最近一端（Compose 传 `snap`，Flutter 自动）。展开位置按 PJZ110 时钟首页实测。
- Flutter 自绘材质加焦散（`shaders/caustic.frag`）：悬浮栏、附属圆钮、顶栏按钮的下沿画一圈白光，画在材质下面由模糊一起处理，跟随描边开关。系统算法不公开，按开 / 关焦散的截图差值拟合（token `caustic.softPeak`），黑背景上与系统逐行误差 ≤ 2；很亮的背景上偏亮（没做亮度阈值）。新增 Flutter A/B 入口 `example/lib/main_ab.dart`。
- 滑块：松手速度超过 100px/s 继续甩动（线性阻尼 15，上限 8000px/s，到端停下）；按压光斑 OPAQUE_MEDIUM_1 裁在随按压放大的轨道里。Flutter 的光斑组件公开为 `CoSpotlight`。
- 修复 Flutter 自绘光斑按压时的一条斜细线：Impeller 画 OVERLAY 这类高级混合会在覆盖区域对角线上多混一次；光斑改为 BackdropFilter + 着色器自算混合，亮度逐像素不变。
- 分段按钮：段宽照 COUI 分配（不再固定等宽，父容器定宽时才撑满）；指示器宽度单独弹簧，由短变长冲过头最多 7dp，由长变短阻尼随宽度差加大；切换时高度先压后弹。修复 Compose 版第二次点选无效（手势里读到的是旧的选中项）。`distribute` / `coDistribute` 各有单元测试。
- 分段按钮拖动照 COUI 重做（Compose、Flutter）：整个控件加按压跟手；按住选中段时指示器整体按压缩放（原来只压高度）；拖动判定区两侧内缩 5dp；在选中段内和拖出两端时指示器走橡皮筋（系数 0.12，首末段上限为按压让出的空间，中间段再加 5dp，弹簧 (0, 0.6)），松手回位；位置弹簧夹在首末段中心之间，指示器不画出轨道内边距；拖动跨段时当场回调并播放切换下压。token `segment.press / pressScale` 改名 `dip / dipMin`，新增 `rubber`、`rubberCoef`、`switchDistance`、`indicatorHitSlopPx`。
- Flutter 滚动性能：自绘材质改用 `BackdropFilter.grouped`，顶栏、悬浮栏、悬浮按钮内部各自共用一次背景快照；示例卡片包 `BackdropGroup`。示例页滚动掉帧从 22% 降到约 6%（raster p90 13 → 9.4ms）。查明所谓“冷启动第一次滚动卡”是内容成本而不是预热。新增测帧入口 `example/lib/main_perf.dart`。
