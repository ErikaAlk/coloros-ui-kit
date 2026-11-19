# ColorOS 17.0.1.202 跟进（2026-11-18）

PJZ110 从 17.0.0.103 升到 17.0.1.202（CN01）。重新拉取了相册（17.24.76）、设置（17.0.0）和 oplus-framework，jadx 反编译后与 17.0.0.103 对比。逆向素材只在本机 `vendor/coloros17-ui/system-apps-17.0.1.202/`。

## 静态对比

| 对比 | 结果 | 处理 |
|---|---|---|
| 相册 COUI 常量（3242 个） | 无差异 | — |
| 设置 COUI 常量（3298 个） | `COUIBottomSheetDialog.FIRST_TIER_ALPHA` 0.6 → 0.75 | 面板导航栏衬底换成相册已有的 6 色标版，本库未实现该衬底，spec 04 记录 |
| oplus-framework 常量（19645 个） | 只有卡顿统计场景号和一个调试开关 | 材质接口不变 |
| 相册、设置 COUI 资源（5333 / 4099 项） | `coui_search_bar_functional_button_start_gap`、`coui_search_bar_outer_button_gap_between_background` 12dp → 10dp；`Widget.COUI.COUINumericKeyboard.Dark` 属性值相同、顺序变化 | token `searchBar.buttonGap` 改为 10dp，spec 03 |
| 相册照片转场 | 系数、时长与 17.9.24 相同 | spec 07 §10 |

## 真机动态对照

录屏 `screenrecord`，深色、1080×2376、120Hz；帧间隔 8.3ms（返回动画段 16.7ms）。脚本在本机 `lab/coui-scan/v202/`：`clip_track.py`（亮区外接矩形）、`bg_track.py`（遮罩亮度）、`old_shift.py`（旧页位移与亮度比）。

| 项目 | 系统 | 本库 | 结论 |
|---|---|---|---|
| 照片打开 / 关闭（相册） | 位置 288ms / 210ms 多项式；背景 300ms MoveEase | Compose、Flutter 拟合到同一组时长 | 一致；示例补隐藏来源缩略图、直角缩略图 |
| 页面打开 / 返回（设置首页 → 显示与亮度） | 刚度 350、阻尼 1.0，旧页 −30%，变暗到约 0.5 | Compose 逐帧相同；Flutter 曲线相同 | 一致；Flutter 打开有掉帧，见下 |

| 搜索进入编辑（设置首页） | 状态弹簧 (0.25, 0.5)，胶囊右端过冲约 2.8%；常态无外阴影、编辑态渐显（setNoShadowInNormalState）；“取消”距胶囊 10dp | 两端弹簧一致；补了编辑态外阴影（`CoSearchBarShadow`），有外部圆钮时的过冲从 6px 修到约 1.7px | 一致 |
| 标签切换（信任的证书） | 200ms COUIEase(0.33, 0, 0.67, 1) | 两端同 | 一致 |
| 移除动画（三项缩放设 0） | 页面转场瞬切；COUI 组件弹簧照常播放 | 两端全部瞬切 | 有意差异：用户 2026-11-18 决定保留全部瞬切 |
| 时刻选择器（时钟新建闹钟） | 行距 45dp、选中带 48dp、分割线距选择器 16dp（`coui_selected_background_horizontal_padding`），时钟卡片里选择器左右另有 16dp | 组件一致；Flutter 示例补上卡片内左右 16dp。时钟卡片上下内边距约 14dp，示例 16dp，属应用布局 | 一致 |

## 待处理

- Flutter 页面打开前几帧光栅 10–12ms，超过 120Hz 预算，整段超时帧 4.3%；返回段有一帧 25ms。build 都在 1ms 内，瓶颈在两页同时的自绘模糊。
- Compose 打开新页的首帧组合晚 25–40ms。
