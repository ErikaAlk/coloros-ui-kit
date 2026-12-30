// 由 tools/gen_tokens.py 从 tokens/coloros17.json 生成，不要手改。
// dp/sp 为逻辑像素；px 为物理像素，使用时除以 devicePixelRatio。
// ignore_for_file: prefer_const_declarations

import 'dart:ui';

import 'runtime.dart';

abstract final class CoTokens {
  static final CoTokensMeta meta = const CoTokensMeta._();
  static final CoTokensColor color = const CoTokensColor._();
  static final CoTokensReadability readability = const CoTokensReadability._();
  static final CoTokensThemeColor themeColor = const CoTokensThemeColor._();
  static final CoTokensType type = const CoTokensType._();
  static final CoTokensRadius radius = const CoTokensRadius._();
  static final CoTokensShadow shadow = const CoTokensShadow._();
  static final CoTokensCaustic caustic = const CoTokensCaustic._();
  static final CoTokensMaterial material = const CoTokensMaterial._();
  static final CoTokensSpotlight spotlight = const CoTokensSpotlight._();
  static final CoTokensTouchMotion touchMotion = const CoTokensTouchMotion._();
  static final CoTokensFloatingNavBar floatingNavBar = const CoTokensFloatingNavBar._();
  static final CoTokensSwitch switch_ = const CoTokensSwitch._();
  static final CoTokensButton button = const CoTokensButton._();
  static final CoTokensDialog dialog = const CoTokensDialog._();
  static final CoTokensPopupMenu popupMenu = const CoTokensPopupMenu._();
  static final CoTokensList list = const CoTokensList._();
  static final CoTokensEmptyState emptyState = const CoTokensEmptyState._();
  static final CoTokensTopBar topBar = const CoTokensTopBar._();
  static final CoTokensPanel panel = const CoTokensPanel._();
  static final CoTokensCheckbox checkbox = const CoTokensCheckbox._();
  static final CoTokensChip chip = const CoTokensChip._();
  static final CoTokensSegment segment = const CoTokensSegment._();
  static final CoTokensSeekBar seekBar = const CoTokensSeekBar._();
  static final CoTokensInput input = const CoTokensInput._();
  static final CoTokensProgress progress = const CoTokensProgress._();
  static final CoTokensSnackBar snackBar = const CoTokensSnackBar._();
  static final CoTokensRedDot redDot = const CoTokensRedDot._();
  static final CoTokensStatusDot statusDot = const CoTokensStatusDot._();
  static final CoTokensStepper stepper = const CoTokensStepper._();
  static final CoTokensToolTip toolTip = const CoTokensToolTip._();
  static final CoTokensPicker picker = const CoTokensPicker._();
  static final CoTokensFab fab = const CoTokensFab._();
  static final CoTokensTabLayout tabLayout = const CoTokensTabLayout._();
  static final CoTokensSearchBar searchBar = const CoTokensSearchBar._();
  static final CoTokensPageTransition pageTransition = const CoTokensPageTransition._();
  static final CoTokensPhotoTransition photoTransition = const CoTokensPhotoTransition._();
  static final CoTokensMotion motion = const CoTokensMotion._();
  static final CoTokensChat chat = const CoTokensChat._();
  static final CoTokensChoice choice = const CoTokensChoice._();
  static final CoTokensDateTimePicker dateTimePicker = const CoTokensDateTimePicker._();
  static final CoTokensPageIndicator pageIndicator = const CoTokensPageIndicator._();
  static final CoTokensExpandArrow expandArrow = const CoTokensExpandArrow._();
  static final CoTokensAi ai = const CoTokensAi._();
  static final CoTokensExpandableList expandableList = const CoTokensExpandableList._();
  static final CoTokensLoadingButton loadingButton = const CoTokensLoadingButton._();
  static final CoTokensSlideView slideView = const CoTokensSlideView._();
  static final CoTokensIndexBar indexBar = const CoTokensIndexBar._();
  static final CoTokensScrollBar scrollBar = const CoTokensScrollBar._();
  static final CoTokensAdaptive adaptive = const CoTokensAdaptive._();
  static final CoTokensFloatingToolbar floatingToolbar = const CoTokensFloatingToolbar._();
  static final CoTokensAppInfo appInfo = const CoTokensAppInfo._();
  static final CoTokensChipTab chipTab = const CoTokensChipTab._();
  static final CoTokensNumericKeyboard numericKeyboard = const CoTokensNumericKeyboard._();
  static final CoTokensCalendar calendar = const CoTokensCalendar._();
  static final CoTokensTimeLimitPicker timeLimitPicker = const CoTokensTimeLimitPicker._();
  static final CoTokensLottieLoading lottieLoading = const CoTokensLottieLoading._();
  static final CoTokensPullRefresh pullRefresh = const CoTokensPullRefresh._();
  static final CoTokensLayout layout = const CoTokensLayout._();
  static final CoTokensDesktop desktop = const CoTokensDesktop._();
  static final CoTokensToast toast = const CoTokensToast._();
  static final CoTokensFloating floating = const CoTokensFloating._();
  static final CoTokensDrag drag = const CoTokensDrag._();
  static final CoTokensChart chart = const CoTokensChart._();
  static final CoTokensIcon icon = const CoTokensIcon._();
  static final CoTokensShowcase showcase = const CoTokensShowcase._();
}

final class CoTokensMeta {
  const CoTokensMeta._();
  final coloros = 'V17.0.0 (PJZ110, Android 17)';
  final coui = 'Gallery 17.9.24 / Clock 17.6.70';
}

final class CoTokensColor {
  const CoTokensColor._();
  final primary = const Themed(Color(0xFF0080FF), Color(0xFF1A8CFF));
  final primaryText = const Themed(Color(0xFF0080FF), Color(0xFF5C9DFF));
  final primaryContainer = const Themed(Color(0x260080FF), Color(0x401A8CFF));
  final primaryDisabled = const Themed(Color(0x4D0080FF), Color(0x4D1A8CFF));
  final focus = const Themed(Color(0x1F0080FF), Color(0x331A8CFF));
  final focusOutline = const Themed(Color(0x660080FF), Color(0x665C9DFF));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final label1 = const Themed(Color(0xE6000000), Color(0xE6FFFFFF));
  final label1Variant = const Themed(Color(0xB8000000), Color(0xB8FFFFFF));
  final label2 = const Themed(Color(0x8A000000), Color(0x8AFFFFFF));
  final label2Variant = const Themed(Color(0x66000000), Color(0x66FFFFFF));
  final label3 = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final label4 = const Themed(Color(0x14000000), Color(0x26FFFFFF));
  final bg = const Themed(Color(0xFFFFFFFF), Color(0xFF000000));
  final bgGrouped = const Themed(Color(0xFFF0F1F2), Color(0xFF000000));
  final surface = const Themed(Color(0xFFFFFFFF), Color(0xFF1E1E1E));
  final surfaceGrouped = const Themed(Color(0xFFF0F1F2), Color(0xFF1E1E1E));
  final surfaceTop = const Themed(Color(0xFFFFFFFF), Color(0xFF333333));
  final bar = const Themed(Color(0xFFFAFAFA), Color(0xFF1E1E1E));
  final card = const Themed(Color(0xFFFFFFFF), Color(0x1AFFFFFF));
  final cardPressed = const Themed(Color(0xFFE6E6E6), Color(0x33FFFFFF));
  final fill4 = const Themed(Color(0x0A000000), Color(0x1AFFFFFF));
  final fill8 = const Themed(Color(0x14000000), Color(0x1AFFFFFF));
  final fill12 = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final fill16 = const Themed(Color(0x29000000), Color(0x40FFFFFF));
  final fillSolid = const Themed(Color(0xFFEBEBEB), Color(0xFF262626));
  final controlTrack = const Themed(Color(0x29000000), Color(0x40FFFFFF));
  final divider = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final press = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final hover = const Themed(Color(0x14000000), Color(0x26FFFFFF));
  final scrim = const Themed(Color(0x33000000), Color(0x99000000));
  final error = const Themed(Color(0xFFDB382C), Color(0xFFFF6C61));
  final success = const Themed(Color(0xFF00BD13), Color(0xFF24B232));
}

final class CoTokensReadabilityInput {
  const CoTokensReadabilityInput._();
  final hintFloatSize = 12.0;
  final errorTextSize = 12.0;
}

final class CoTokensReadabilityPrimaryText {
  const CoTokensReadabilityPrimaryText._();
  final singleFirst = const Themed(Color(0xFFEB5C32), Color(0xFFFF6436));
  final singleSecond = const Themed(Color(0xFFA88612), Color(0xFFFFCB1B));
  final singleThird = const Themed(Color(0xFF289997), Color(0xFF38D7D5));
  final singleFourth = const Themed(Color(0xFF569B25), Color(0xFF66B92C));
  final singleFifth = const Themed(Color(0xFF4594B2), Color(0xFF4696B4));
  final singleSixth = const Themed(Color(0xFFCD2638), Color(0xFFD64B5A));
  final singleNinth = const Themed(Color(0xFFC35570), Color(0xFFC45873));
  final singleTenth = const Themed(Color(0xFF429970), Color(0xFF63E5A7));
  final orange = const Themed(Color(0xFFDF6800), Color(0xFFF08222));
}

final class CoTokensReadability {
  const CoTokensReadability._();
  final CoTokensReadabilityInput input = const CoTokensReadabilityInput._();
  final onPrimary = const Themed(Color(0xE6000000), Color(0xE6000000));
  final CoTokensReadabilityPrimaryText primaryText = const CoTokensReadabilityPrimaryText._();
}

final class CoTokensThemeColorSingleFirst {
  const CoTokensThemeColorSingleFirst._();
  final primary = const Themed(Color(0xFFFF6436), Color(0xFFFF6436));
  final primaryText = const Themed(Color(0xFFFF6436), Color(0xFFFF6436));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26FF6436), Color(0x4DFF6436));
  final primaryDisabled = const Themed(Color(0x4DFF6436), Color(0x4DFF6436));
  final focus = const Themed(Color(0x1FFF6436), Color(0x33FF6436));
  final focusOutline = const Themed(Color(0x66FF6436), Color(0x66FF6436));
}

final class CoTokensThemeColorSingleSecond {
  const CoTokensThemeColorSingleSecond._();
  final primary = const Themed(Color(0xFFFFCB1B), Color(0xFFFFCB1B));
  final primaryText = const Themed(Color(0xFFFFCB1B), Color(0xFFFFCB1B));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26FFCB1B), Color(0x4DFFCB1B));
  final primaryDisabled = const Themed(Color(0x4DFFCB1B), Color(0x4DFFCB1B));
  final focus = const Themed(Color(0x1FFFCB1B), Color(0x33FFCB1B));
  final focusOutline = const Themed(Color(0x66FFCB1B), Color(0x66FFCB1B));
}

final class CoTokensThemeColorSingleThird {
  const CoTokensThemeColorSingleThird._();
  final primary = const Themed(Color(0xFF38D7D5), Color(0xFF38D7D5));
  final primaryText = const Themed(Color(0xFF38D7D5), Color(0xFF38D7D5));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x2638D7D5), Color(0x4D38D7D5));
  final primaryDisabled = const Themed(Color(0x4D38D7D5), Color(0x4D38D7D5));
  final focus = const Themed(Color(0x1F38D7D5), Color(0x3338D7D5));
  final focusOutline = const Themed(Color(0x6638D7D5), Color(0x6638D7D5));
}

final class CoTokensThemeColorSingleFourth {
  const CoTokensThemeColorSingleFourth._();
  final primary = const Themed(Color(0xFF66B92C), Color(0xFF66B92C));
  final primaryText = const Themed(Color(0xFF66B92C), Color(0xFF66B92C));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x2666B92C), Color(0x4D66B92C));
  final primaryDisabled = const Themed(Color(0x4D66B92C), Color(0x4D66B92C));
  final focus = const Themed(Color(0x1F66B92C), Color(0x3366B92C));
  final focusOutline = const Themed(Color(0x6666B92C), Color(0x6666B92C));
}

final class CoTokensThemeColorSingleFifth {
  const CoTokensThemeColorSingleFifth._();
  final primary = const Themed(Color(0xFF4696B4), Color(0xFF4696B4));
  final primaryText = const Themed(Color(0xFF4696B4), Color(0xFF4696B4));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x264696B4), Color(0x4D4696B4));
  final primaryDisabled = const Themed(Color(0x4D4696B4), Color(0x4D4696B4));
  final focus = const Themed(Color(0x1F4696B4), Color(0x334696B4));
  final focusOutline = const Themed(Color(0x664696B4), Color(0x664696B4));
}

final class CoTokensThemeColorSingleSixth {
  const CoTokensThemeColorSingleSixth._();
  final primary = const Themed(Color(0xFFCD2638), Color(0xFFCD2638));
  final primaryText = const Themed(Color(0xFFCD2638), Color(0xFFCD2638));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26CD2638), Color(0x4DCD2638));
  final primaryDisabled = const Themed(Color(0x4DCD2638), Color(0x4DCD2638));
  final focus = const Themed(Color(0x1FCD2638), Color(0x33CD2638));
  final focusOutline = const Themed(Color(0x66CD2638), Color(0x66CD2638));
}

final class CoTokensThemeColorSingleSeventh {
  const CoTokensThemeColorSingleSeventh._();
  final primary = const Themed(Color(0xFF007AFF), Color(0xFF007AFF));
  final primaryText = const Themed(Color(0xFF007AFF), Color(0xFF007AFF));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26007AFF), Color(0x4D007AFF));
  final primaryDisabled = const Themed(Color(0x4D007AFF), Color(0x4D007AFF));
  final focus = const Themed(Color(0x1F007AFF), Color(0x33007AFF));
  final focusOutline = const Themed(Color(0x66007AFF), Color(0x66007AFF));
}

final class CoTokensThemeColorSingleEighth {
  const CoTokensThemeColorSingleEighth._();
  final primary = const Themed(Color(0xFF7E70FF), Color(0xFF7E70FF));
  final primaryText = const Themed(Color(0xFF7E70FF), Color(0xFF7E70FF));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x267E70FF), Color(0x4D7E70FF));
  final primaryDisabled = const Themed(Color(0x4D7E70FF), Color(0x4D7E70FF));
  final focus = const Themed(Color(0x1F7E70FF), Color(0x337E70FF));
  final focusOutline = const Themed(Color(0x667E70FF), Color(0x667E70FF));
}

final class CoTokensThemeColorSingleNinth {
  const CoTokensThemeColorSingleNinth._();
  final primary = const Themed(Color(0xFFC35570), Color(0xFFC35570));
  final primaryText = const Themed(Color(0xFFC35570), Color(0xFFC35570));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26C35570), Color(0x4DC35570));
  final primaryDisabled = const Themed(Color(0x4DC35570), Color(0x4DC35570));
  final focus = const Themed(Color(0x1FC35570), Color(0x33C35570));
  final focusOutline = const Themed(Color(0x66C35570), Color(0x66C35570));
}

final class CoTokensThemeColorSingleTenth {
  const CoTokensThemeColorSingleTenth._();
  final primary = const Themed(Color(0xFF63E5A7), Color(0xFF63E5A7));
  final primaryText = const Themed(Color(0xFF63E5A7), Color(0xFF63E5A7));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x2663E5A7), Color(0x4D63E5A7));
  final primaryDisabled = const Themed(Color(0x4D63E5A7), Color(0x4D63E5A7));
  final focus = const Themed(Color(0x1F63E5A7), Color(0x3363E5A7));
  final focusOutline = const Themed(Color(0x6663E5A7), Color(0x6663E5A7));
}

final class CoTokensThemeColorOrange {
  const CoTokensThemeColorOrange._();
  final primary = const Themed(Color(0xFFFF7700), Color(0xFFF08222));
  final primaryText = const Themed(Color(0xFFEB6E00), Color(0xFFF08222));
  final onPrimary = const Themed(Color(0xFFFFFFFF), Color(0xFFFFFFFF));
  final primaryContainer = const Themed(Color(0x26FF7700), Color(0x40F08222));
  final primaryDisabled = const Themed(Color(0x4DFF7700), Color(0x66F08222));
  final focus = const Themed(Color(0x1FFF7700), Color(0x33F08222));
  final focusOutline = const Themed(Color(0x66EB6E00), Color(0x66F08222));
}

final class CoTokensThemeColor {
  const CoTokensThemeColor._();
  final CoTokensThemeColorSingleFirst singleFirst = const CoTokensThemeColorSingleFirst._();
  final CoTokensThemeColorSingleSecond singleSecond = const CoTokensThemeColorSingleSecond._();
  final CoTokensThemeColorSingleThird singleThird = const CoTokensThemeColorSingleThird._();
  final CoTokensThemeColorSingleFourth singleFourth = const CoTokensThemeColorSingleFourth._();
  final CoTokensThemeColorSingleFifth singleFifth = const CoTokensThemeColorSingleFifth._();
  final CoTokensThemeColorSingleSixth singleSixth = const CoTokensThemeColorSingleSixth._();
  final CoTokensThemeColorSingleSeventh singleSeventh = const CoTokensThemeColorSingleSeventh._();
  final CoTokensThemeColorSingleEighth singleEighth = const CoTokensThemeColorSingleEighth._();
  final CoTokensThemeColorSingleNinth singleNinth = const CoTokensThemeColorSingleNinth._();
  final CoTokensThemeColorSingleTenth singleTenth = const CoTokensThemeColorSingleTenth._();
  final CoTokensThemeColorOrange orange = const CoTokensThemeColorOrange._();
}

final class CoTokensType {
  const CoTokensType._();
  final displayL = const CoTypeStyle(72.0, 96.0, 400);
  final displayM = const CoTypeStyle(36.0, 50.0, 600);
  final displayS = const CoTypeStyle(32.0, 46.0, 600);
  final displayXS = const CoTypeStyle(24.0, 34.0, 600);
  final headlineL = const CoTypeStyle(28.0, 40.0, 500);
  final headlineM = const CoTypeStyle(20.0, 28.0, 500);
  final headlineS = const CoTypeStyle(18.0, 24.0, 550);
  final headlineXS = const CoTypeStyle(16.0, 22.0, 500);
  final bodyXL = const CoTypeStyle(16.0, 22.0, 400);
  final bodyL = const CoTypeStyle(15.0, 20.0, 400);
  final bodyM = const CoTypeStyle(14.0, 20.0, 400);
  final bodyS = const CoTypeStyle(13.0, 18.0, 400);
  final bodyXS = const CoTypeStyle(12.0, 16.0, 400);
  final buttonL = const CoTypeStyle(16.0, 22.0, 400);
  final buttonM = const CoTypeStyle(14.0, 20.0, 500);
  final buttonS = const CoTypeStyle(12.0, 16.0, 500);
  final caption = const CoTypeStyle(10.0, 14.0, 400);
  final tag = const CoTypeStyle(10.0, 14.0, 500);
}

final class CoTokensRadius {
  const CoTokensRadius._();
  final xs = 4.0;
  final s = 8.0;
  final m = 12.0;
  final l = 16.0;
  final xl = 20.0;
  final xxl = 24.0;
  final xxxl = 28.0;
  final xxxxl = 32.0;
  final full = 72.0;
  final weightCapsule = 1.0;
  final weightCircle = 2.0;
  final weightCustom = 3.0;
}

final class CoTokensShadowCausticDown {
  const CoTokensShadowCausticDown._();
  final elevation = 24.0;
  final alpha = 45;
  final lightY = -320.0;
  final lightZ = 0.0;
  final lightR = 1600.0;
}

final class CoTokensShadowCausticUpper {
  const CoTokensShadowCausticUpper._();
  final elevation = 16.0;
  final alpha = 30;
  final lightY = -160.0;
  final lightZ = 0.0;
  final lightR = 800.0;
}

final class CoTokensShadowFallbackLevel2 {
  const CoTokensShadowFallbackLevel2._();
  final elevation = 12.0;
  final color = const Color(0x8A000000);
}

final class CoTokensShadow {
  const CoTokensShadow._();
  final CoTokensShadowCausticDown causticDown = const CoTokensShadowCausticDown._();
  final CoTokensShadowCausticUpper causticUpper = const CoTokensShadowCausticUpper._();
  final CoTokensShadowFallbackLevel2 fallbackLevel2 = const CoTokensShadowFallbackLevel2._();
}

final class CoTokensCausticLevel1 {
  const CoTokensCausticLevel1._();
  final bottom = 4.3;
  final sdf = 9.23;
}

final class CoTokensCausticLevel2 {
  const CoTokensCausticLevel2._();
  final bottom = 4.9;
  final sdf = 9.23;
}

final class CoTokensCausticLevel3 {
  const CoTokensCausticLevel3._();
  final bottom = 4.9;
  final sdf = 10.4;
}

final class CoTokensCausticLevel4 {
  const CoTokensCausticLevel4._();
  final bottom = 4.9;
  final sdf = 10.4;
}

final class CoTokensCausticLevel5 {
  const CoTokensCausticLevel5._();
  final bottom = 11.2;
  final sdf = 20.0;
}

final class CoTokensCaustic {
  const CoTokensCaustic._();
  final color1 = const Themed(Color(0x2EFFFFFF), Color(0x33FFFFFF));
  final color2 = const Themed(Color(0x42FFFFFF), Color(0x42FFFFFF));
  final color3 = const Themed(Color(0xCCFFFFFF), Color(0x33FFFFFF));
  final CoTokensCausticLevel1 level1 = const CoTokensCausticLevel1._();
  final factor0 = 0.6;
  final factor1 = 0.6;
  final speed = 18.0;
  final lumThreshold = 0.45;
  final lumIntensity = 0.6;
  final CoTokensCausticLevel2 level2 = const CoTokensCausticLevel2._();
  final CoTokensCausticLevel3 level3 = const CoTokensCausticLevel3._();
  final CoTokensCausticLevel4 level4 = const CoTokensCausticLevel4._();
  final CoTokensCausticLevel5 level5 = const CoTokensCausticLevel5._();
  final softPeak = 0.42;
}

final class CoTokensMaterialTopBar {
  const CoTokensMaterialTopBar._();
  final radius = 0.0;
  final c1 = const Themed(Color(0x66333333), Color(0xCC262626));
  final m1 = const Themed(BlendMode.colorDodge, BlendMode.srcOver);
  final c2 = const Themed(Color(0x99F5F5F5), Color(0xB37F7F7F));
  final m2 = const Themed(BlendMode.luminosity, BlendMode.overlay);
}

final class CoTokensMaterialTopBarBlur {
  const CoTokensMaterialTopBarBlur._();
  final radius = 50.0;
  final alpha = const Themed(0.8, 0.6);
  final gradientStart = 30.0;
  final gradientEnd = 0.0;
  final gradientSpeed = 3.0;
  final gradientMidPos = 0.4;
  final gradientMidAlpha = 0.7;
  final gradientTopAlpha = const Themed(1.0, 0.4);
  final extraHeight = 24.0;
}

final class CoTokensMaterialBottomBar {
  const CoTokensMaterialBottomBar._();
  final radius = 25.0;
  final c1 = const Themed(Color(0xB3666666), Color(0x80666666));
  final m1 = const Themed(BlendMode.colorDodge, BlendMode.overlay);
  final c2 = const Themed(Color(0x99F5F5F5), Color(0xB3262626));
  final m2 = const Themed(BlendMode.luminosity, BlendMode.luminosity);
}

final class CoTokensMaterialChipTabShadow {
  const CoTokensMaterialChipTabShadow._();
  final elevation = 100.0;
  final alpha = 34;
  final lightY = -200.0;
  final lightZ = 10000.0;
  final lightR = 2000.0;
}

final class CoTokensMaterialChipTabStroke {
  const CoTokensMaterialChipTabStroke._();
  final edgeAlpha = const Themed(0.2, 0.6);
  final edgeWidth = const Themed(2.0, 2.0);
  final fadeIn = const Themed(0.1, 0.02);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialChipTab {
  const CoTokensMaterialChipTab._();
  final radius = 40.0;
  final CoTokensMaterialChipTabShadow shadow = const CoTokensMaterialChipTabShadow._();
  final c1 = const Themed(Color(0x144E4E4E), Color(0x33B2B2B2));
  final selectedC1 = const Themed(Color(0x66A3A1A1), Color(0xA6505050));
  final m1 = const Themed(BlendMode.colorDodge, BlendMode.luminosity);
  final c2 = const Themed(Color(0x14606060), Color(0x33303030));
  final selectedC2 = const Themed(Color(0x99F5F5F5), Color(0x4CA7A7A7));
  final m2 = const Themed(BlendMode.luminosity, BlendMode.overlay);
  final CoTokensMaterialChipTabStroke stroke = const CoTokensMaterialChipTabStroke._();
}

final class CoTokensMaterialSecondaryButton {
  const CoTokensMaterialSecondaryButton._();
  final radius = 25.0;
  final c1 = const Themed(Color(0xCCFFFFFF), Color(0x33FFFFFF));
  final m1 = const Themed(BlendMode.srcOver, BlendMode.srcOver);
  final c2 = const Themed(Color(0x00FFFFFF), Color(0x00FFFFFF));
  final m2 = const Themed(BlendMode.srcOver, BlendMode.srcOver);
}

final class CoTokensMaterialTransparentButton {
  const CoTokensMaterialTransparentButton._();
  final radius = 25.0;
  final c1 = const Themed(Color(0x3F333333), Color(0x3F333333));
  final m1 = const Themed(BlendMode.overlay, BlendMode.overlay);
  final c2 = const Themed(Color(0x3FFFFFFF), Color(0x3FFFFFFF));
  final m2 = const Themed(BlendMode.luminosity, BlendMode.luminosity);
}

final class CoTokensMaterialFab {
  const CoTokensMaterialFab._();
  final radius = 10.0;
  final disabledAlpha1 = 77;
  final disabledC2 = const Color(0x19FFFFFF);
  final alpha1 = const Themed(229, 230);
  final c2 = const Themed(Color(0x1AFFFFFF), Color(0x19FFFFFF));
  final m2 = const Themed(BlendMode.overlay, BlendMode.overlay);
}

final class CoTokensMaterialPrimaryButton {
  const CoTokensMaterialPrimaryButton._();
  final radius = 10.0;
  final disabledAlpha1 = 77;
  final disabledC2 = const Color(0x19FFFFFF);
  final alpha1 = const Themed(229, 230);
  final c2 = const Themed(Color(0x00FFFFFF), Color(0x19FFFFFF));
  final m2 = const Themed(BlendMode.overlay, BlendMode.overlay);
}

final class CoTokensMaterialStrokeCapsule1 {
  const CoTokensMaterialStrokeCapsule1._();
  final edgeAlpha = const Themed(0.2, 0.6);
  final edgeWidth = const Themed(2.2, 2.2);
  final fadeIn = const Themed(0.1, 0.01);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.15, 1.0);
}

final class CoTokensMaterialStrokeCircle2 {
  const CoTokensMaterialStrokeCircle2._();
  final edgeAlpha = const Themed(0.25, 0.25);
  final edgeWidth = const Themed(2.5, 2.5);
  final fadeIn = const Themed(0.3, 0.3);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialStrokeCircle1 {
  const CoTokensMaterialStrokeCircle1._();
  final edgeAlpha = const Themed(0.2, 0.6);
  final edgeWidth = const Themed(1.9, 1.9);
  final fadeIn = const Themed(0.15, 0.1);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialStrokeCapsule3 {
  const CoTokensMaterialStrokeCapsule3._();
  final edgeAlpha = const Themed(0.25, 0.8);
  final edgeWidth = const Themed(2.5, 2.5);
  final fadeIn = const Themed(0.1, 0.03);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialStrokeContentCapsule1 {
  const CoTokensMaterialStrokeContentCapsule1._();
  final edgeAlpha = const Themed(0.3, 0.26);
  final edgeWidth = const Themed(2.8, 2.8);
  final fadeIn = const Themed(0.1, 0.08);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 0.8);
}

final class CoTokensMaterialStrokeContentCapsule2 {
  const CoTokensMaterialStrokeContentCapsule2._();
  final edgeAlpha = const Themed(0.5, 0.5);
  final edgeWidth = const Themed(2.8, 2.8);
  final fadeIn = const Themed(0.1, 0.05);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialStrokeContentCapsule3 {
  const CoTokensMaterialStrokeContentCapsule3._();
  final edgeAlpha = const Themed(0.5, 0.5);
  final edgeWidth = const Themed(2.8, 2.8);
  final fadeIn = const Themed(0.05, 0.05);
  final fadeOut = const Themed(1.0, 1.0);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialStroke {
  const CoTokensMaterialStroke._();
  final CoTokensMaterialStrokeCapsule1 capsule1 = const CoTokensMaterialStrokeCapsule1._();
  final CoTokensMaterialStrokeCircle2 circle2 = const CoTokensMaterialStrokeCircle2._();
  final CoTokensMaterialStrokeCircle1 circle1 = const CoTokensMaterialStrokeCircle1._();
  final CoTokensMaterialStrokeCapsule3 capsule3 = const CoTokensMaterialStrokeCapsule3._();
  final CoTokensMaterialStrokeContentCapsule1 contentCapsule1 = const CoTokensMaterialStrokeContentCapsule1._();
  final CoTokensMaterialStrokeContentCapsule2 contentCapsule2 = const CoTokensMaterialStrokeContentCapsule2._();
  final CoTokensMaterialStrokeContentCapsule3 contentCapsule3 = const CoTokensMaterialStrokeContentCapsule3._();
}

final class CoTokensMaterialDialogWindow {
  const CoTokensMaterialDialogWindow._();
  final blurRadius = 200.0;
  final blurType = 2;
  final cornerWeight = 3.0;
  final mode = const Themed(3, 2);
  final blend = const Themed(Color(0x509F9F9F), Color(0xB2292929));
  final mix = const Themed(Color(0xDC909090), Color(0x8C777777));
}

final class CoTokensMaterialPopupWindow {
  const CoTokensMaterialPopupWindow._();
  final blurRadius = 160.0;
  final blurType = 2;
  final cornerWeight = 2.5;
  final mode = const Themed(4, 4);
  final blend = const Themed(Color(0xBFEEEEEE), Color(0x99262626));
  final mix = const Themed(Color(0x99CDCDCD), Color(0x99262626));
}

final class CoTokensMaterialPanelWindow {
  const CoTokensMaterialPanelWindow._();
  final blurRadius = 400.0;
  final blurType = 2;
  final cornerWeight = 3.0;
  final mode = const Themed(3, 2);
  final blend = const Themed(Color(0x376E6E6E), Color(0xB30F0F0F));
  final mix = const Themed(Color(0xDCC8C8C8), Color(0xA4515151));
}

final class CoTokensMaterialHyperShadow {
  const CoTokensMaterialHyperShadow._();
  final color = const Color(0x59000000);
  final dispersion = 0.5;
  final barOffsetY = 2.0;
  final barRadius = 64.0;
  final buttonOffsetY = 0.0;
  final buttonRadius = 44.0;
}

final class CoTokensMaterialHyperClassicBar {
  const CoTokensMaterialHyperClassicBar._();
  final radius = 20.0;
  final c1 = const Themed(Color(0x05000000), Color(0x1A000000));
  final m1 = const Themed(120, 120);
  final c2 = const Themed(Color(0x99FFFFFF), Color(0x66565656));
  final m2 = const Themed(21, 28);
  final c3 = const Themed(Color(0x66FFFFFF), Color(0x993F3F3F));
  final m3 = const Themed(20, 15);
}

final class CoTokensMaterialHyperClassicWindow {
  const CoTokensMaterialHyperClassicWindow._();
  final radius = 60.0;
  final c1 = const Themed(Color(0x05000000), Color(0x1A000000));
  final m1 = const Themed(120, 120);
  final c2 = const Themed(Color(0x99FFFFFF), Color(0x996C6C6C));
  final m2 = const Themed(21, 28);
  final c3 = const Themed(Color(0x99FFFFFF), Color(0x99060606));
  final m3 = const Themed(20, 21);
}

final class CoTokensMaterialHyperClassicAccent {
  const CoTokensMaterialHyperClassicAccent._();
  final radius = 60.0;
  final c1 = const Color(0xCCFFFFFF);
  final m1 = 120;
  final m2 = 3;
}

final class CoTokensMaterialHyperTopBarBlur {
  const CoTokensMaterialHyperTopBarBlur._();
  final radius = 18.0;
  final heightRatio = 0.45;
  final radiusMax = 120.0;
  final settleDelay = const Duration(milliseconds: 100);
}

final class CoTokensMaterialHyper {
  const CoTokensMaterialHyper._();
  final refDensity = 3.0;
  final edgeMaxRatio = 0.45;
  final thicknessMaxRatio = 0.48;
  final blurSmall = 36.0;
  final blurBig = 500.0;
  final glassRegular = const Themed([0.5, 1.0, 0.0, 1.0, 0.2, 2.0, 0.2, 0.0, 0.6, 0.8, 0.04, 0.9, 0.9, 0.9, 1.0, 0.0, 1.0, 1.0, 1.0, 60.0, 4.0, 80.0, 600.0, 1.0, 0.8, -0.4, 0.6, -0.8, 1.4, 0.8, 1.4, 1.0, 3.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0], [0.5, 1.0, 0.0, 1.0, 0.2, 3.0, 0.2, 0.0, 0.6, 0.8, 0.04, 0.06, 0.06, 0.06, 0.4, 0.0, 0.8, 1.5, 1.0, 60.0, 4.0, 80.0, 600.0, 1.0, 0.8, -0.4, 0.6, -0.8, 2.4, 1.6, 1.4, 1.0, 3.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0]);
  final glassThin = const Themed([0.5, 1.6, 0.0, 0.3, 0.2, 1.5, 0.24, 0.1, 0.6, 0.8, 0.05, 1.0, 1.0, 1.0, 0.1, 0.0, 0.3, 1.2, 1.0, 60.0, 4.0, 60.0, 600.0, 1.0, 0.6, -0.4, 0.6, -0.8, 0.9, 0.3, 1.4, 1.0, 3.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0], [0.5, 1.0, 0.0, 1.0, 0.2, 1.5, 0.2, 0.1, 0.6, 0.8, 0.05, 1.0, 1.0, 1.0, 0.05, 0.0, 0.3, 1.2, 1.0, 60.0, 4.0, 60.0, 600.0, 1.0, 0.6, -0.4, 0.6, -0.8, 1.2, 0.8, 1.4, 1.0, 2.0, 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0]);
  final accentUnshade = 0.7;
  final CoTokensMaterialHyperShadow shadow = const CoTokensMaterialHyperShadow._();
  final CoTokensMaterialHyperClassicBar classicBar = const CoTokensMaterialHyperClassicBar._();
  final CoTokensMaterialHyperClassicWindow classicWindow = const CoTokensMaterialHyperClassicWindow._();
  final CoTokensMaterialHyperClassicAccent classicAccent = const CoTokensMaterialHyperClassicAccent._();
  final CoTokensMaterialHyperTopBarBlur topBarBlur = const CoTokensMaterialHyperTopBarBlur._();
}

final class CoTokensMaterialShadowEdgeEdge0 {
  const CoTokensMaterialShadowEdgeEdge0._();
  final refW = 400.0;
  final refH = 100.0;
  final nearSolid = 2.0;
  final nearFade = 6.0;
  final farSolid = 2.0;
  final farFade = 3.0;
  final alphaNear = 0.7;
  final alphaFar = 1.0;
  final nearFull = 0.2;
  final nearTail = 0.4;
  final farFull = 0.15;
  final farTail = 0.35;
}

final class CoTokensMaterialShadowEdgeEdge1 {
  const CoTokensMaterialShadowEdgeEdge1._();
  final refW = 160.0;
  final refH = 160.0;
  final nearSolid = 2.0;
  final nearFade = 6.0;
  final farSolid = 2.0;
  final farFade = 3.0;
  final alphaNear = 0.7;
  final alphaFar = 1.0;
  final nearFull = 0.06;
  final nearTail = 0.4;
  final farFull = 0.01;
  final farTail = 0.28;
}

final class CoTokensMaterialShadowEdgeEdge2 {
  const CoTokensMaterialShadowEdgeEdge2._();
  final refW = 600.0;
  final refH = 200.0;
  final nearSolid = 2.0;
  final nearFade = 8.0;
  final farSolid = 2.0;
  final farFade = 2.0;
  final alphaNear = 0.7;
  final alphaFar = 0.6;
  final nearFull = 0.18;
  final nearTail = 0.35;
  final farFull = 0.25;
  final farTail = 0.25;
}

final class CoTokensMaterialShadowEdgeGlow0 {
  const CoTokensMaterialShadowEdgeGlow0._();
  final refW = 400.0;
  final refH = 100.0;
  final alpha = 1.0;
  final offsetY = 20.0;
  final scaleX = 1.3;
  final scaleY = 1.15;
  final fadeIn = 120.0;
  final curveMix = 0.9;
}

final class CoTokensMaterialShadowEdgeGlow1 {
  const CoTokensMaterialShadowEdgeGlow1._();
  final refW = 160.0;
  final refH = 160.0;
  final alpha = 0.4;
  final offsetY = 20.0;
  final scaleX = 1.4;
  final scaleY = 1.35;
  final fadeIn = 140.0;
  final curveMix = 0.9;
}

final class CoTokensMaterialShadowEdgeGlow2 {
  const CoTokensMaterialShadowEdgeGlow2._();
  final refW = 600.0;
  final refH = 600.0;
  final alpha = 0.6;
  final offsetY = 10.0;
  final scaleX = 1.1;
  final scaleY = 1.07;
  final fadeIn = 86.0;
  final curveMix = 0.7;
}

final class CoTokensMaterialShadowEdge {
  const CoTokensMaterialShadowEdge._();
  final CoTokensMaterialShadowEdgeEdge0 edge0 = const CoTokensMaterialShadowEdgeEdge0._();
  final CoTokensMaterialShadowEdgeEdge1 edge1 = const CoTokensMaterialShadowEdgeEdge1._();
  final CoTokensMaterialShadowEdgeEdge2 edge2 = const CoTokensMaterialShadowEdgeEdge2._();
  final CoTokensMaterialShadowEdgeGlow0 glow0 = const CoTokensMaterialShadowEdgeGlow0._();
  final CoTokensMaterialShadowEdgeGlow1 glow1 = const CoTokensMaterialShadowEdgeGlow1._();
  final CoTokensMaterialShadowEdgeGlow2 glow2 = const CoTokensMaterialShadowEdgeGlow2._();
}

final class CoTokensMaterialSoftStrokeCapsule12 {
  const CoTokensMaterialSoftStrokeCapsule12._();
  final edgeAlpha = const Themed(0.8, 0.15);
  final edgeWidth = const Themed(2.0, 2.0);
  final fadeIn = const Themed(0.1, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeCapsule8 {
  const CoTokensMaterialSoftStrokeCapsule8._();
  final edgeAlpha = const Themed(0.8, 0.15);
  final edgeWidth = const Themed(1.8, 1.8);
  final fadeIn = const Themed(0.1, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeCircle4 {
  const CoTokensMaterialSoftStrokeCircle4._();
  final edgeAlpha = const Themed(0.8, 0.15);
  final edgeWidth = const Themed(1.8, 1.8);
  final fadeIn = const Themed(0.1, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent4 {
  const CoTokensMaterialSoftStrokeContent4._();
  final edgeAlpha = const Themed(0.3, 0.25);
  final edgeWidth = const Themed(2.5, 2.5);
  final fadeIn = const Themed(0.1, 0.1);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent4Disabled {
  const CoTokensMaterialSoftStrokeContent4Disabled._();
  final edgeAlpha = const Themed(0.3, 0.05);
  final edgeWidth = const Themed(2.5, 2.5);
  final fadeIn = const Themed(0.04, 0.06);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent5 {
  const CoTokensMaterialSoftStrokeContent5._();
  final edgeAlpha = const Themed(0.8, 0.1);
  final edgeWidth = const Themed(3.0, 3.0);
  final fadeIn = const Themed(0.05, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent5Disabled {
  const CoTokensMaterialSoftStrokeContent5Disabled._();
  final edgeAlpha = const Themed(0.24, 0.03);
  final edgeWidth = const Themed(3.0, 3.0);
  final fadeIn = const Themed(0.05, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent6 {
  const CoTokensMaterialSoftStrokeContent6._();
  final edgeAlpha = const Themed(0.5, 0.15);
  final edgeWidth = const Themed(3.0, 3.0);
  final fadeIn = const Themed(0.01, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStrokeContent6Disabled {
  const CoTokensMaterialSoftStrokeContent6Disabled._();
  final edgeAlpha = const Themed(0.15, 0.045);
  final edgeWidth = const Themed(3.0, 3.0);
  final fadeIn = const Themed(0.01, 0.01);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialSoftStroke {
  const CoTokensMaterialSoftStroke._();
  final CoTokensMaterialSoftStrokeCapsule12 capsule12 = const CoTokensMaterialSoftStrokeCapsule12._();
  final CoTokensMaterialSoftStrokeCapsule8 capsule8 = const CoTokensMaterialSoftStrokeCapsule8._();
  final CoTokensMaterialSoftStrokeCircle4 circle4 = const CoTokensMaterialSoftStrokeCircle4._();
  final CoTokensMaterialSoftStrokeContent4 content4 = const CoTokensMaterialSoftStrokeContent4._();
  final CoTokensMaterialSoftStrokeContent4Disabled content4Disabled = const CoTokensMaterialSoftStrokeContent4Disabled._();
  final CoTokensMaterialSoftStrokeContent5 content5 = const CoTokensMaterialSoftStrokeContent5._();
  final CoTokensMaterialSoftStrokeContent5Disabled content5Disabled = const CoTokensMaterialSoftStrokeContent5Disabled._();
  final CoTokensMaterialSoftStrokeContent6 content6 = const CoTokensMaterialSoftStrokeContent6._();
  final CoTokensMaterialSoftStrokeContent6Disabled content6Disabled = const CoTokensMaterialSoftStrokeContent6Disabled._();
}

final class CoTokensMaterialWindowEdgeDialog {
  const CoTokensMaterialWindowEdgeDialog._();
  final edgeAlpha = const Themed(0.6, 0.3);
  final edgeWidth = const Themed(4.0, 2.0);
  final fadeIn = const Themed(0.4, 0.03);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialWindowEdgePanel {
  const CoTokensMaterialWindowEdgePanel._();
  final edgeAlpha = const Themed(0.8, 0.15);
  final edgeWidth = const Themed(4.0, 2.0);
  final fadeIn = const Themed(0.4, 0.1);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialWindowEdgePopup {
  const CoTokensMaterialWindowEdgePopup._();
  final edgeAlpha = const Themed(0.9, 0.4);
  final edgeWidth = const Themed(4.0, 2.0);
  final fadeIn = const Themed(0.9, 0.1);
  final fadeScale = const Themed(1.0, 1.0);
}

final class CoTokensMaterialWindowEdge {
  const CoTokensMaterialWindowEdge._();
  final CoTokensMaterialWindowEdgeDialog dialog = const CoTokensMaterialWindowEdgeDialog._();
  final CoTokensMaterialWindowEdgePanel panel = const CoTokensMaterialWindowEdgePanel._();
  final CoTokensMaterialWindowEdgePopup popup = const CoTokensMaterialWindowEdgePopup._();
}

final class CoTokensMaterial {
  const CoTokensMaterial._();
  final CoTokensMaterialTopBar topBar = const CoTokensMaterialTopBar._();
  final CoTokensMaterialTopBarBlur topBarBlur = const CoTokensMaterialTopBarBlur._();
  final CoTokensMaterialBottomBar bottomBar = const CoTokensMaterialBottomBar._();
  final CoTokensMaterialChipTab chipTab = const CoTokensMaterialChipTab._();
  final CoTokensMaterialSecondaryButton secondaryButton = const CoTokensMaterialSecondaryButton._();
  final CoTokensMaterialTransparentButton transparentButton = const CoTokensMaterialTransparentButton._();
  final CoTokensMaterialFab fab = const CoTokensMaterialFab._();
  final CoTokensMaterialPrimaryButton primaryButton = const CoTokensMaterialPrimaryButton._();
  final CoTokensMaterialStroke stroke = const CoTokensMaterialStroke._();
  final CoTokensMaterialDialogWindow dialogWindow = const CoTokensMaterialDialogWindow._();
  final CoTokensMaterialPopupWindow popupWindow = const CoTokensMaterialPopupWindow._();
  final CoTokensMaterialPanelWindow panelWindow = const CoTokensMaterialPanelWindow._();
  final CoTokensMaterialHyper hyper = const CoTokensMaterialHyper._();
  final CoTokensMaterialShadowEdge shadowEdge = const CoTokensMaterialShadowEdge._();
  final CoTokensMaterialSoftStroke softStroke = const CoTokensMaterialSoftStroke._();
  final CoTokensMaterialWindowEdge windowEdge = const CoTokensMaterialWindowEdge._();
}

final class CoTokensSpotlightOpaqueMedium2 {
  const CoTokensSpotlightOpaqueMedium2._();
  final radiusStart = 100.0;
  final radiusEnd = 500.0;
  final lightHeight = 200.0;
  final ambient = 0.4;
  final diffuse = 0.4;
  final noise = 0.08;
  final blend = const Themed(BlendMode.overlay, BlendMode.plus);
  final intensity = const Themed(1.0, 0.15);
}

final class CoTokensSpotlightOpaqueMedium1 {
  const CoTokensSpotlightOpaqueMedium1._();
  final radiusStart = 100.0;
  final radiusEnd = 500.0;
  final lightHeight = 200.0;
  final ambient = 0.4;
  final diffuse = 0.4;
  final noise = 0.08;
  final blend = const Themed(BlendMode.overlay, BlendMode.overlay);
  final intensity = const Themed(0.6, 0.8);
}

final class CoTokensSpotlightTransparentMedium1 {
  const CoTokensSpotlightTransparentMedium1._();
  final radiusStart = 100.0;
  final radiusEnd = 500.0;
  final lightHeight = 200.0;
  final ambient = 0.4;
  final diffuse = 0.4;
  final noise = 0.08;
  final blend = const Themed(BlendMode.overlay, BlendMode.overlay);
  final intensity = const Themed(0.5, 0.3);
}

final class CoTokensSpotlight {
  const CoTokensSpotlight._();
  final glow = const CoSpring(0.0, 0.15);
  final extinguish = const CoSpring(0.0, 0.4);
  final follow = const CoSpring(0.15, 0.35);
  final CoTokensSpotlightOpaqueMedium2 opaqueMedium2 = const CoTokensSpotlightOpaqueMedium2._();
  final CoTokensSpotlightOpaqueMedium1 opaqueMedium1 = const CoTokensSpotlightOpaqueMedium1._();
  final CoTokensSpotlightTransparentMedium1 transparentMedium1 = const CoTokensSpotlightTransparentMedium1._();
}

final class CoTokensTouchMotion {
  const CoTokensTouchMotion._();
  final deadZone = 5.0;
  final rubberMax = 28.0;
  final rubberCoef = 0.05;
  final deformMax = 1.2;
  final deformK1 = 350000.0;
  final deformK2 = 15.0;
  final deformMinArea = 38416.0;
  final deformDist = 150.0;
  final deformCoef = 0.55;
  final pressAreaMin = 20.0;
  final pressAreaMax = 150.0;
  final pressScaleMin = 0.85;
  final pressScaleMax = 0.97;
  final pressAspectMin = 2.0;
  final pressAspectMax = 15.0;
  final pressAspectScaleMax = 1.0;
  final follow = const CoSpring(0.15, 0.15);
  final candyPress = const CoSpring(0.0, 0.3);
  final candyRelease = const CoSpring(0.5, 0.5);
  final jellyPress = const CoSpring(0.0, 0.25);
  final jellyRelease = const CoSpring(0.6, 0.5);
  final handUpBounce = 0.65;
  final handUpResponseSmall = 0.42;
  final handUpResponseLarge = 0.45;
  final handUpAreaSmall = 56.0;
  final handUpAreaLarge = 100.0;
  final deformSnap = 0.002;
}

final class CoTokensFloatingNavBar {
  const CoTokensFloatingNavBar._();
  final height = 56.0;
  final padding = 12.0;
  final itemSpacing = 8.0;
  final itemMaxWidth = 70.0;
  final itemHeight = 48.0;
  final iconSize = 24.0;
  final iconTop = 4.0;
  final titleGap = 2.0;
  final titleSize = 10.0;
  final titleWeight = 500;
  final barPaddingH = 16.0;
  final barPaddingTop = 16.0;
  final toNavBar = 8.0;
  final accessorySize = 56.0;
  final accessoryGap = 12.0;
  final iconFadeIn = const Duration(milliseconds: 200);
  final iconFadeOut = const Duration(milliseconds: 100);
  final showAlpha = const CoSpring(0.0, 0.2);
  final showScale = const CoSpring(0.35, 0.35);
  final hiddenScale = 0.8;
  final resize = const CoSpring(0.35, 0.55);
  final editSingleItemMaxWidth = 148.0;
  final editShow = const CoSpring(0.25, 0.38);
}

final class CoTokensSwitch {
  const CoTokensSwitch._();
  final width = 44.0;
  final height = 24.0;
  final thumbSize = 18.0;
  final thumbPadding = 3.0;
  final thumbShadowRadius = 2.0;
  final thumbShadowDy = 1.0;
  final thumbShadowColor = const Color(0x19000000);
  final thumb = const Color(0xFFFFFFFF);
  final thumbDisabled = const Themed(Color(0x8AFFFFFF), Color(0x29FFFFFF));
  final stretchMax = 1.3;
  final stretchPeak = 0.3473;
  final toggle = const CoSpring(0.3, 0.4);
  final dragFollow = const CoSpring(0.0, 0.3);
  final dragSnap = const CoSpring(0.2, 0.4);
  final pressMask = const CoSpring(0.0, 0.3);
  final flingVelocity = 250.0;
  final flingMinDistance = 1.0;
  final disabledOnAlpha = 77;
}

final class CoTokensButton {
  const CoTokensButton._();
  final drawableSecondaryBg = const Themed(Color(0xA6FFFFFF), Color(0x33FFFFFF));
  final drawableTransparentBg = const Themed(Color(0x33FFFFFF), Color(0x19FFFFFF));
  final largeHeight = 44.0;
  final largeMinWidth = 132.0;
  final largePaddingH = 12.0;
  final largePaddingV = 8.0;
  final smallHeight = 28.0;
  final smallMinWidth = 52.0;
  final smallPaddingH = 12.0;
  final smallPaddingV = 4.0;
  final largeText = const CoTypeStyle(16.0, 19.2, 500);
  final smallText = const CoTypeStyle(14.0, 15.4, 500);
  final fontScaleMax = 1.35;
  final disabledAlpha = 77;
  final secondaryBg = const Themed(Color(0xFFEBEBEB), Color(0xFF343434));
  final secondaryDisabledBg = const Themed(Color(0x14000000), Color(0x1AFFFFFF));
  final transparentBg = const Color(0x33FFFFFF);
  final onPrimaryDisabled = const Themed(Color(0x8AFFFFFF), Color(0x28FFFFFF));
  final secondaryTextDisabled = const Themed(Color(0x42000000), Color(0x28FFFFFF));
  final transparentTextDisabled = const Color(0x4DFFFFFF);
  final pressMask = const CoSpring(0.0, 0.3);
  final pressMaskMinProgress = 0.7;
}

final class CoTokensDialog {
  const CoTokensDialog._();
  final maxWidth = 360.0;
  final insetH = 16.0;
  final insetBottom = 32.0;
  final maxHeight = 600.0;
  final cornerRadius = 45.0;
  final cornerRadiusNoSmooth = 32.0;
  final cornerWeight = 3.0;
  final dim = const Themed(0.2, 0.6);
  final titleSize = 18.0;
  final titleLineHeight = 24.0;
  final titleWeight = 600;
  final titleTop = 24.0;
  final titleBottom = 6.0;
  final paddingH = 24.0;
  final messageSize = 13.0;
  final messageLineHeight = 18.0;
  final messageBottom = 16.0;
  final buttonBarH = 16.0;
  final buttonGap = 4.0;
  final buttonBarTop = 4.0;
  final buttonBarBottom = 16.0;
  final buttonMinHeight = 44.0;
  final buttonTextColor = const Themed(Color(0xFF0080FF), Color(0xFF5C9DFF));
  final buttonTextDanger = const Themed(Color(0xFFDB382C), Color(0xFFFF6C61));
  final enterDuration = const Duration(milliseconds: 250);
  final exitDurationCenter = const Duration(milliseconds: 150);
  final enterCurve = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final exitCurve = const CoCurve(0.3, 0.0, 1.0, 1.0);
  final exitDurationBottom = const Duration(milliseconds: 250);
  final enterScale = 0.8;
}

final class CoTokensPopupMenu {
  const CoTokensPopupMenu._();
  final minWidth = 168.0;
  final maxWidth = 256.0;
  final iconWidth = 196.0;
  final itemMinHeight = 40.0;
  final itemPaddingV = 8.0;
  final itemPaddingH = 20.0;
  final iconSize = 20.0;
  final textSize = 16.0;
  final listPaddingV = 8.0;
  final divider = 0.5;
  final cornerRadius = 28.0;
  final cornerWeight = 2.5;
  final anchorGap = 8.0;
  final screenMarginTop = 16.0;
  final screenMarginBottom = 32.0;
  final fallbackElevation = 30.0;
  final enterPath = const CoSpring(0.13, 0.29);
  final enterScale = const CoSpring(0.2, 0.4);
  final enterAlpha = const CoSpring(0.0, 0.27);
  final exitPath = const CoSpring(0.0, 0.26);
  final exitScale = const CoSpring(0.0, 0.21);
  final exitAlpha = const CoSpring(0.0, 0.23);
}

final class CoTokensList {
  const CoTokensList._();
  final overscrollGain = 0.4;
  final overscrollRelease = const CoSpring(-0.3, 0.4336);
  final cardMarginH = 16.0;
  final cardRadius = 24.0;
  final cardRadiusNoSmooth = 20.0;
  final cardWeight = 2.5;
  final edgePadding = 2.0;
  final itemMinHeight = 48.0;
  final paddingH = 16.0;
  final paddingV = 10.0;
  final title = const CoTypeStyle(16.0, 21.0, 500);
  final summary = const CoTypeStyle(13.0, 18.0, 400);
  final iconPaddingV = 14.0;
  final iconGap = 16.0;
  final statusSize = 14.0;
  final statusMaxWidth = 162.0;
  final statusGap = 24.0;
  final arrowWidth = 12.0;
  final arrowHeight = 24.0;
  final menuArrowWidth = 14.0;
  final arrowStroke = 1.4;
  final arrowGap = 4.0;
  final switchGap = 16.0;
  final divider = 0.33;
  final pressMask = const CoSpring(0.0, 0.3);
  final pressMaskMinProgress = 0.7;
  final categorySize = 12.0;
  final categoryLineHeight = 16.0;
  final categoryWeight = 500;
  final categoryMarginV = 8.0;
  final categoryIndent = 32.0;
  final groupTop = 16.0;
  final cardGapMin = 12.0;
  final cardGapSideMin = 8.0;
  final menuMaxChoices = 6;
  final listBottomPadding = 32.0;
}

final class CoTokensEmptyState {
  const CoTokensEmptyState._();
  final imageWidth = 120.0;
  final imageHeight = 100.0;
  final imageMinContainer = 200.0;
  final titleMaxWidth = 280.0;
  final title = const CoTypeStyle(16.0, 22.0, 500);
  final subtitle = const CoTypeStyle(12.0, 16.0, 400);
  final subtitleTop = 2.0;
  final action = const CoTypeStyle(14.0, 20.0, 500);
  final actionTop = 8.0;
  final topRatio = 0.45;
  final unboundedPaddingV = 48.0;
}

final class CoTokensTopBar {
  const CoTokensTopBar._();
  final height = 52.0;
  final paddingH = 16.0;
  final buttonSize = 40.0;
  final buttonGap = 8.0;
  final textButtonMinWidth = 60.0;
  final textButtonPaddingH = 12.0;
  final titleGap = 10.0;
  final blurDistance = 30.0;
  final iconSize = 24.0;
  final largeTitleHeight = 110.0;
  final largeTitleSize = 32.0;
  final largeTitleCollapsedSize = 24.0;
  final largeTitleWeight = 600;
  final largeTitleCenter = 72.5;
  final largeTitleSnap = const CoSpring(0.0, 0.25);
}

final class CoTokensPanel {
  const CoTokensPanel._();
  final cornerRadius = 45.0;
  final cornerRadiusNoSmooth = 32.0;
  final cornerWeight = 3.0;
  final handleWidth = 36.0;
  final handleHeight = 4.0;
  final handleTop = 12.0;
  final handleAreaHeight = 24.0;
  final topMin = 40.0;
  final dragDamping = 0.2;
  final dragMax = 28.0;
  final dismissVelocity = 500.0;
  final settle = const CoSpring(0.0, 0.4);
  final enterResponseMin = 0.25;
  final enterResponseMax = 0.45;
  final exitResponseMin = 0.18;
  final exitResponseMax = 0.37;
}

final class CoTokensCheckbox {
  const CoTokensCheckbox._();
  final iconSize = 24.0;
  final boxUnchecked = 16.4;
  final stroke = 1.3;
  final radiusUnchecked = 3.2;
  final boxChecked = 18.0;
  final radiusChecked = 4.0;
  final markStroke = 1.3;
  final dashWidth = 10.0;
  final dashHeight = 1.6;
  final textGap = 8.0;
  final uncheckedColor = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final uncheckedDisabled = const Themed(Color(0x14000000), Color(0x26FFFFFF));
  final mark = const Color(0xFFFFFFFF);
  final markDisabled = const Themed(Color(0x8AFFFFFF), Color(0x29FFFFFF));
  final duration = const Duration(milliseconds: 300);
  final scalePeak = 1.08;
}

final class CoTokensChip {
  const CoTokensChip._();
  final height = 28.0;
  final heightLarge = 32.0;
  final textSize = 12.0;
  final textSizeLarge = 14.0;
  final paddingH = 12.0;
  final minWidth = 52.0;
  final maxWidth = 300.0;
  final gap = 8.0;
  final bg = const Themed(Color(0x14000000), Color(0x26FFFFFF));
  final text = const Themed(Color(0xE6000000), Color(0xE6FFFFFF));
  final selectedText = const Color(0xFFFFFFFF);
  final disabledBg = const Themed(Color(0x14000000), Color(0x1AFFFFFF));
  final disabledText = const Themed(Color(0x42000000), Color(0x29FFFFFF));
  final disabledSelectedText = const Themed(Color(0x8AFFFFFF), Color(0x29FFFFFF));
  final iconSize = 16.0;
  final iconGap = 4.0;
  final colorSpring = const CoSpring(0.0, 0.3);
}

final class CoTokensSegment {
  const CoTokensSegment._();
  final height = 40.0;
  final heightTiny = 32.0;
  final minSegmentWidth = 52.0;
  final paddingH = 12.0;
  final textSize = 14.0;
  final textWeight = 500;
  final indicatorInset = 4.0;
  final indicatorInsetTiny = 2.0;
  final bg = const Themed(Color(0x0F000000), Color(0x1FFFFFFF));
  final indicator = const Themed(Color(0xB2FFFFFF), Color(0x33FFFFFF));
  final shadowOffset = 2.0;
  final shadow = const Themed(Color(0x0D000000), Color(0x14000000));
  final move = const CoSpring(0.1, 0.4);
  final dip = const CoSpring(0.5, 0.6);
  final dipMin = 0.9;
  final rubber = const CoSpring(0.0, 0.6);
  final rubberCoef = 0.12;
  final switchDistance = 5.0;
  final indicatorHitSlopPx = 10.0;
  final extraWidth = 7.0;
  final extraWidthTiny = 5.0;
  final widthResponse = 0.6;
  final widthResponseMin = 0.4;
  final widthBounce = 0.5;
  final widthBounceMin = 0.1;
  final widthVelocity = 1000.0;
  final heightVelocity = -500.0;
}

final class CoTokensSeekBar {
  const CoTokensSeekBar._();
  final trackHeight = 20.0;
  final pressedScale = 1.4;
  final thumbRadius = 6.0;
  final thumbRadiusPressed = 8.0;
  final paddingH = 14.0;
  final thumbShadowRadius = 4.0;
  final thumbShadowY = 2.0;
  final thumbShadow = const Themed(Color(0x1A000000), Color(0x40000000));
  final track = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final thumb = const Color(0xFFFFFFFF);
  final thumbDisabled = const Themed(Color(0x8AFFFFFF), Color(0x29FFFFFF));
  final trackSpring = const CoSpring(0.0, 0.5);
  final thumbGrow = const CoSpring(0.3, 0.5);
  final thumbShrink = const CoSpring(0.0, 0.5);
  final jump = const CoSpring(0.0, 0.3);
  final follow = const CoSpring(0.0, 0.15);
  final flingMin = 100;
  final flingMax = 8000;
  final flingDamping = 15.0;
}

final class CoTokensInput {
  const CoTokensInput._();
  final textSize = 15.0;
  final paddingV = 15.0;
  final hintFloatSize = 10.0;
  final hintTop = 12.0;
  final line = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final lineDisabled = const Themed(Color(0x19000000), Color(0x19FFFFFF));
  final lineFocusWidth = 1.0;
  final focusDuration = const Duration(milliseconds: 250);
  final hintDuration = const Duration(milliseconds: 200);
  final textDisabled = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final errorTextSize = 10.0;
  final errorGap = 4.0;
  final errorColorDuration = const Duration(milliseconds: 217);
  final shakeAmplitude = 5.33;
  final shakeDuration = const Duration(milliseconds: 450);
  final revealDuration = const Duration(milliseconds: 100);
  final clearSize = 22.0;
  final clearGap = 8.0;
}

final class CoTokensProgress {
  const CoTokensProgress._();
  final barHeight = 4.0;
  final track = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final ringTrack = const Themed(Color(0x260080FF), Color(0x401A8CFF));
  final ringSmall = 18.0;
  final ringSmallStroke = 2.67;
  final ringLarge = 26.0;
  final ringLargeStroke = 3.33;
  final spinDuration = const Duration(milliseconds: 1000);
  final arcMin = 60.0;
  final arcMax = 120.0;
}

final class CoTokensSnackBar {
  const CoTokensSnackBar._();
  final bg = const Themed(Color(0xFFFFFFFF), Color(0xFF333333));
  final textSize = 14.0;
  final textWeight = 500;
  final paddingH = 16.0;
  final paddingV = 10.0;
  final multiLineRadius = 16.0;
  final actionMaxWidth = 110.0;
  final marginBottom = 88.0;
  final marginBottomSmall = 64.0;
  final shadowElevation = 26.0;
  final shadowColor = const Color(0xEE000000);
  final enter = const CoSpring(0.0, 0.3);
  final exit = const CoSpring(0.0, 0.25);
  final scaleFrom = 0.8;
  final duration = const Duration(milliseconds: 2500);
}

final class CoTokensRedDot {
  const CoTokensRedDot._();
  final dot = 6.0;
  final height = 16.0;
  final width1 = 16.0;
  final width2 = 20.0;
  final width3 = 26.0;
  final bg = const Themed(Color(0xFFEB3B2F), Color(0xFFEB493D));
  final text = const Color(0xFFFFFFFF);
  final textSize = 10.0;
  final duration = const Duration(milliseconds: 520);
}

final class CoTokensStatusDot {
  const CoTokensStatusDot._();
  final size = 18.0;
  final dot = 8.0;
  final stroke = 1.4;
  final attention = const Themed(Color(0xFFEB6E00), Color(0xFFF08222));
}

final class CoTokensStepper {
  const CoTokensStepper._();
  final buttonSize = 32.0;
  final buttonBg = const Themed(Color(0x14000000), Color(0x1AFFFFFF));
  final iconStroke = 1.6;
  final iconSize = 14.0;
  final numberSize = 18.0;
  final numberMinWidth = 44.0;
  final numberGap = 12.0;
  final repeat = const Duration(milliseconds: 100);
}

final class CoTokensToolTip {
  const CoTokensToolTip._();
  final bg = const Themed(Color(0xFF0080FF), Color(0xFF1A8CFF));
  final text = const Color(0xFFFFFFFF);
  final padding = 13.0;
  final radius = 17.0;
  final cornerWeight = 3.0;
  final screenMargin = 16.0;
  final arrowWidth = 20.0;
  final arrowHeight = 10.0;
  final arrowTipRadius = 2.0;
  final arrowEmbed = 0.33;
  final shadowElevation = 24.0;
  final shadowColor = const Color(0xE0000000);
  final enterScale = const CoSpring(0.2, 0.4);
  final enterAlpha = const CoSpring(0.2, 0.3);
  final exitDuration = const Duration(milliseconds: 320);
}

final class CoTokensPicker {
  const CoTokensPicker._();
  final rowHeight = 45.0;
  final rows = 3;
  final textSize = 16.0;
  final selectedTextSize = 20.0;
  final textWeight = 500;
  final color = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final selectedColor = const Themed(Color(0xFF000000), Color(0xE6FFFFFF));
  final bandHalf = 24.0;
  final lineInset = 16.0;
  final line = const Themed(Color(0x1F000000), Color(0x33FFFFFF));
  final flingScale = 1.6;
  final flingMin = 750;
  final flingMax = 5000;
  final flingDurationScale = 1.5;
  final snapDuration = const Duration(milliseconds: 300);
  final minWidth = 64.0;
}

final class CoTokensFab {
  const CoTokensFab._();
  final size = 56.0;
  final iconSize = 24.0;
  final iconStroke = 2.0;
  final disabledBg = const Themed(Color(0xFFB2D8FF), Color(0xFF3D6082));
  final labelGap = 12.0;
  final itemFirstGap = 32.0;
  final itemGap = 16.0;
  final labelTextSize = 12.0;
  final labelPaddingH = 8.0;
  final labelPaddingV = 4.0;
  final labelMaxWidth = 220.0;
  final labelText = const Color(0xFFFFFFFF);
  final rotation = 45.0;
  final rotateDuration = const Duration(milliseconds: 300);
  final itemDuration = const Duration(milliseconds: 300);
  final itemStagger = const Duration(milliseconds: 50);
  final itemScaleFrom = 0.6;
  final itemSpring = const CoSpring(0.2, 0.28);
  final showDuration = const Duration(milliseconds: 350);
}

final class CoTokensTabLayout {
  const CoTokensTabLayout._();
  final height = 40.0;
  final textSize = 16.0;
  final selectedWeight = 500;
  final normalWeight = 400;
  final selectedText = const Themed(Color(0xE6000000), Color(0xE6FFFFFF));
  final normalText = const Themed(Color(0x8A000000), Color(0x8AFFFFFF));
  final disabledText = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final indicatorHeight = 2.0;
  final indicatorMinWidth = 32.0;
  final indicator = const Themed(Color(0xE6000000), Color(0xE6FFFFFF));
  final gapSmall = 20.0;
  final gapMiddle = 24.0;
  final paddingH = 16.0;
  final fadeEdge = 58.0;
  final tabMaxWidth = 128.0;
  final indicatorBase = const Duration(milliseconds: 150);
  final indicatorPerItem = const Duration(milliseconds: 50);
  final indicatorMax = const Duration(milliseconds: 300);
  final scrollDuration = const Duration(milliseconds: 300);
  final ease = const CoCurve(0.33, 0.0, 0.67, 1.0);
}

final class CoTokensSearchBar {
  const CoTokensSearchBar._();
  final height = 52.0;
  final capsuleHeight = 40.0;
  final buttonSize = 40.0;
  final buttonGap = 10.0;
  final iconArea = 36.0;
  final iconSize = 24.0;
  final iconStartGap = 4.0;
  final endGap = 4.0;
  final paddingH = 16.0;
  final functionMaxWidth = 152.0;
  final functionPaddingH = 16.0;
  final textSize = 15.0;
  final functionTextSize = 14.0;
  final functionTextWeight = 500;
  final functionBlurFrom = 30.0;
  final toEdit = const CoSpring(0.25, 0.5);
  final toNormal = const CoSpring(0.25, 0.5);
  final functionScaleFrom = 0.5;
  final outerScaleEdit = 0.8;
  final outerScaleHidden = 0.5;
  final moveDuration = const Duration(milliseconds: 450);
  final moveEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
}

final class CoTokensPageTransitionPredictive {
  const CoTokensPageTransitionPredictive._();
  final followStiffness = 5000.0;
  final commitStiffness = 400.0;
  final cancelStiffness = 450.0;
  final dampingRatio = 1.0;
  final parallax = 0.25;
  final minVelocity = 120.0;
  final maxVelocity = 10000.0;
}

final class CoTokensPageTransition {
  const CoTokensPageTransition._();
  final duration = const Duration(milliseconds: 350);
  final enterFrom = 1.0;
  final slideStiffness = 350.0;
  final slideDampingRatio = 1.0;
  final slideThreshold = 1.3;
  final CoTokensPageTransitionPredictive predictive = const CoTokensPageTransitionPredictive._();
  final exitTo = -0.3;
  final dimAlpha = 0.5;
  final enter = const CoCurve(0.3, 0.1, 0.3, 1.0);
  final exit = const CoCurve(0.3, 0.15, 0.3, 1.0);
  final popEnter = const CoCurve(0.3, 0.26, 0.4, 1.0);
  final popExit = const CoCurve(0.25, 0.1, 0.3, 1.0);
}

final class CoTokensPhotoTransition {
  const CoTokensPhotoTransition._();
  final enterPosition = const Duration(milliseconds: 288);
  final enterBackground = const Duration(milliseconds: 300);
  final exitPosition = const Duration(milliseconds: 210);
  final exitBackground = const Duration(milliseconds: 300);
  final lightDuration = const Duration(milliseconds: 250);
  final enterCurve = const CoPolynomialCurve([-1.398, 41.388, -237.747, 840.233, -2010.859, 3245.998, -3446.339, 2294.411, -865.54, 140.822]);
  final exitCurve = const CoPolynomialCurve([0.298, 16.093, -38.414, -91.937, 725.368, -1923.402, 2826.048, -2424.209, 1136.005, -224.856]);
  final backgroundCurve = const CoCurve(0.3, 0.0, 0.1, 1.0);
}

final class CoTokensMotionSpatial {
  const CoTokensMotionSpatial._();
  final fast = const CoSpring(0.2, 0.28);
  final medium = const CoSpring(0.2, 0.4);
  final slow = const CoSpring(0.25, 0.5);
}

final class CoTokensMotionEffects {
  const CoTokensMotionEffects._();
  final fast = const CoSpring(0.0, 0.2);
  final medium = const CoSpring(0.0, 0.3);
  final slow = const CoSpring(0.0, 0.5);
}

final class CoTokensMotionDuration {
  const CoTokensMotionDuration._();
  final flash = const Duration(milliseconds: 66);
  final moment = const Duration(milliseconds: 100);
  final veryFast = const Duration(milliseconds: 200);
  final fast = const Duration(milliseconds: 240);
  final normal = const Duration(milliseconds: 330);
  final slow = const Duration(milliseconds: 420);
  final verySlow = const Duration(milliseconds: 540);
  final loop = const Duration(milliseconds: 1350);
}

final class CoTokensMotionEasing {
  const CoTokensMotionEasing._();
  final standard = const CoCurve(0.33, 0.0, 0.67, 1.0);
  final move = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final enter = const CoCurve(0.0, 0.0, 0.1, 1.0);
  final exit = const CoCurve(0.3, 0.0, 1.0, 1.0);
}

final class CoTokensMotionStagger {
  const CoTokensMotionStagger._();
  final step = const Duration(milliseconds: 50);
  final limit = 6;
  final offset = 8.0;
}

final class CoTokensMotionGesture {
  const CoTokensMotionGesture._();
  final flingMin = 100;
  final flingMax = 8000;
  final dismissVelocity = 500;
  final projection = 0.998;
  final rubber = 0.2;
  final rubberMax = 28.0;
  final slop = 5.0;
}

final class CoTokensMotionReduced {
  const CoTokensMotionReduced._();
  final duration = const Duration(milliseconds: 0);
}

final class CoTokensMotion {
  const CoTokensMotion._();
  final CoTokensMotionSpatial spatial = const CoTokensMotionSpatial._();
  final CoTokensMotionEffects effects = const CoTokensMotionEffects._();
  final CoTokensMotionDuration duration = const CoTokensMotionDuration._();
  final CoTokensMotionEasing easing = const CoTokensMotionEasing._();
  final CoTokensMotionStagger stagger = const CoTokensMotionStagger._();
  final CoTokensMotionGesture gesture = const CoTokensMotionGesture._();
  final CoTokensMotionReduced reduced = const CoTokensMotionReduced._();
}

final class CoTokensChatConversation {
  const CoTokensChatConversation._();
  final avatar = 56.0;
  final minHeight = 80.0;
  final paddingH = 16.0;
  final paddingV = 12.0;
  final avatarGap = 16.0;
  final previewGap = 1.0;
}

final class CoTokensChat {
  const CoTokensChat._();
  final bubbleMaxWidth = 0.82;
  final CoTokensChatConversation conversation = const CoTokensChatConversation._();
  final bubbleRadius = 20.0;
  final bubbleTightRadius = 20.0;
  final bubblePaddingH = 14.0;
  final bubblePaddingV = 8.0;
  final mediaRadius = 20.0;
  final jumboEmojiSize = 36.0;
  final jumboEmojiMax = 3;
  final groupGap = 5.0;
  final senderGap = 12.0;
  final metaTop = 4.0;
  final avatarSize = 32.0;
  final avatarGap = 8.0;
  final replyThreshold = 56.0;
  final replyMaxDrag = 80.0;
  final replyResistance = 0.5;
  final replyIconSize = 24.0;
  final replyReturn = const CoSpring(0.2, 0.4);
  final replyPreviewDuration = const Duration(milliseconds: 200);
  final replyPreviewEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final reactionHeight = 24.0;
  final reactionPaddingH = 6.0;
  final reactionGap = 4.0;
  final reactionCountGap = 2.0;
  final reactionOverlap = 8.0;
  final reactionRing = 2.0;
  final reactionTextSize = 12.0;
  final reactionEmojiSize = 14.0;
  final headerAvatarSize = 44.0;
  final headerNameHeight = 30.0;
  final headerNamePaddingH = 12.0;
  final headerNameOverlap = 2.0;
  final sheetPaddingH = 24.0;
  final sheetPaddingTop = 8.0;
  final sheetEmojiColumns = 6;
  final sheetEmojiCell = 48.0;
  final sheetEmojiGap = 4.0;
  final sheetEmojiSize = 26.0;
  final sheetEmojiGapToActions = 12.0;
  final sheetActionHeight = 56.0;
  final sheetActionIconSize = 24.0;
  final sheetActionIconGap = 20.0;
  final composerPaddingH = 16.0;
  final composerPaddingV = 8.0;
  final composerGap = 8.0;
  final composerMinHeight = 44.0;
  final composerMaxLines = 5;
  final composerInputPaddingH = 16.0;
  final composerTrailingSize = 32.0;
  final composerTrailingGap = 6.0;
  final sendIconSize = 18.0;
  final sendScaleFrom = 0.5;
  final sendShow = const CoSpring(0.2, 0.28);
  final jumpGap = 12.0;
  final typingDot = 6.0;
  final typingGap = 4.0;
  final typingLift = 3.0;
  final typingCycle = const Duration(milliseconds: 1200);
  final dividerPaddingV = 12.0;
}

final class CoTokensChoice {
  const CoTokensChoice._();
  final itemMinHeight = 48.0;
  final paddingH = 24.0;
  final paddingV = 10.0;
  final textGap = 16.0;
  final summaryTop = 2.0;
  final title = const CoTypeStyle(16.0, 22.0, 500);
  final summary = const CoTypeStyle(14.0, 20.0, 400);
  final radioSize = 24.0;
  final radioOuter = 10.0;
  final radioDot = 6.0;
  final radioOffRadius = 9.2;
  final radioStroke = 1.3;
  final radioDotColor = const Color(0xFFFFFFFF);
  final radioSpring = const CoSpring(0.0, 0.3);
  final listMaxHeight = 392.0;
}

final class CoTokensDateTimePicker {
  const CoTokensDateTimePicker._();
  final yearWidth = 96.0;
  final monthWidth = 96.0;
  final dayWidth = 62.0;
  final yearMin = 1900;
  final yearMax = 2100;
  final dateWidth = 150.0;
  final ampmWidth = 62.0;
  final hourWidth = 62.0;
  final minuteWidth = 62.0;
  final minuteStep = 5;
}

final class CoTokensPageIndicator {
  const CoTokensPageIndicator._();
  final dot = 6.0;
  final dotMedium = 4.5;
  final dotSmall = 2.5;
  final gap = 3.0;
  final maxVisible = 6;
  final color = const Themed(Color(0x42000000), Color(0x4DFFFFFF));
  final selected = const Themed(Color(0xE6000000), Color(0xE6FFFFFF));
  final follow = const CoSpring(0.0, 0.1622);
  final sizeDuration = const Duration(milliseconds: 300);
  final ease = const CoCurve(0.3, 0.0, 0.1, 1.0);
}

final class CoTokensExpandArrow {
  const CoTokensExpandArrow._();
  final size = 24.0;
  final stroke = 1.4;
  final duration = const Duration(milliseconds: 400);
  final ease = const CoCurve(0.133, 0.0, 0.3, 1.0);
}

final class CoTokensAi {
  const CoTokensAi._();
  final fade = const Duration(milliseconds: 200);
  final stagger = const Duration(milliseconds: 20);
  final ease = const CoCurve(0.0, 0.0, 0.1, 1.0);
  final colorPhase = 0.5;
  final insetH = 16.0;
  final insetV = 12.0;
  final bodyGap = 8.0;
  final ruleWidth = 2.0;
  final bodyInset = 10.0;
  final pressRadius = 16.0;
  final titleStart = 12.0;
  final titleEnd = 4.0;
  final titleVertical = 2.0;
  final cornerWeight = 1.5;
  final surface = const Themed(Color(0x0A000000), Color(0x1AFFFFFF));
  final rule = const Themed(Color(0x14000000), Color(0x1AFFFFFF));
}

final class CoTokensExpandableList {
  const CoTokensExpandableList._();
  final duration = const Duration(milliseconds: 400);
  final ease = const CoCurve(0.3, 0.0, 0.1, 1.0);
}

final class CoTokensLoadingButton {
  const CoTokensLoadingButton._();
  final dotRadius = 1.0;
  final dotGap = 2.0;
  final alphaLow = 0.2;
  final alphaMid = 0.5;
  final rise1 = const Duration(milliseconds: 133);
  final rise2 = const Duration(milliseconds: 67);
  final fallStart = const Duration(milliseconds: 467);
  final stagger = const Duration(milliseconds: 333);
  final cycle = const Duration(milliseconds: 1332);
}

final class CoTokensSlideView {
  const CoTokensSlideView._();
  final itemWidth = 80.0;
  final textSize = 15.0;
  final textPaddingH = 12.0;
  final text = const Color(0xFFF9F9F9);
  final roundGap = 4.0;
  final roundStart = 8.0;
  final roundEnd = 12.0;
  final touchSlopPx = 8;
  final slopRatio = 0.8;
  final flingVelocity = 1000;
  final snap = const CoSpring(0.0, 0.4443);
  final fastDeleteExtra = 48.0;
  final fastDeleteFlingExtra = 30.0;
  final deleteSlide = const Duration(milliseconds: 330);
  final deleteCollapse = const Duration(milliseconds: 400);
  final deleteEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final collapse = const Duration(milliseconds: 200);
  final collapseEase = const CoCurve(0.133, 0.0, 0.3, 1.0);
}

final class CoTokensIndexBar {
  const CoTokensIndexBar._();
  final width = 39.0;
  final marginEnd = 5.0;
  final paddingV = 16.0;
  final cell = 14.0;
  final cellGap = 2.0;
  final touchExtra = 8.5;
  final textSize = 12.0;
  final text = const Themed(Color(0x8C000000), Color(0x8CFFFFFF));
  final dotSize = 4.0;
  final popupSize = 48.0;
  final popupGap = 8.0;
  final popupTopMin = 60.0;
  final popupTextSize = 20.0;
  final popupText = const Themed(Color(0xD9000000), Color(0xD9FFFFFF));
  final popupEnter = const Duration(milliseconds: 350);
  final popupExit = const Duration(milliseconds: 300);
  final popupScaleFrom = 0.8;
  final ease = const CoCurve(0.3, 0.0, 0.1, 1.0);
}

final class CoTokensScrollBar {
  const CoTokensScrollBar._();
  final touchWidth = 14.0;
  final inset = 5.5;
  final insetPressed = 4.0;
  final insetTop = 8.0;
  final insetBottom = 16.0;
  final minLength = 48.0;
  final thumb = const Themed(Color(0x29000000), Color(0x40FFFFFF));
  final hideDelay = const Duration(milliseconds: 2000);
  final minShow = const Duration(milliseconds: 750);
  final fade = const Duration(milliseconds: 250);
  final widthSpring = const CoSpring(0.0, 0.2);
}

final class CoTokensAdaptive {
  const CoTokensAdaptive._();
  final breakpoint = 600.0;
  final listRatio = 0.4;
  final listMin = 280.0;
  final listMax = 412.0;
  final divider = 0.33;
  final railWidth = 72.0;
  final railItem = 64.0;
  final railIcon = 24.0;
  final railText = 10.0;
  final railTextTop = 2.0;
  final railItemRadius = 8.0;
  final railTop = 4.0;
  final railBottom = 16.0;
  final railItemGap = 4.0;
  final sidePaneWidth = 224.0;
  final sidePaneMediumHeight = 480.0;
  final sidePaneExpandedHeight = 900.0;
  final sidePaneDuration = const Duration(milliseconds: 483);
  final sidePaneEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final sidePaneButtonSize = 48.0;
  final sidePaneButtonTop = 45.0;
  final sidePaneButtonStart = 12.0;
  final sidePaneContentInset = 72.0;
  final sidebarPaddingH = 12.0;
  final sidebarPaddingV = 16.0;
  final sidebarItem = 48.0;
  final sidebarItemRadius = 12.0;
  final sidebarItemPaddingH = 12.0;
  final sidebarItemGap = 4.0;
  final sidebarIconGap = 12.0;
  final sidebarHeaderBottom = 12.0;
}

final class CoTokensFloatingToolbar {
  const CoTokensFloatingToolbar._();
  final height = 44.0;
  final itemMinWidth = 44.0;
  final itemHeight = 40.0;
  final iconSize = 24.0;
  final text = const CoTypeStyle(16.0, 22.0, 500);
  final textPaddingH = 16.0;
  final textMinWidth = 52.0;
  final textMaxWidth = 200.0;
  final itemGap = 4.0;
  final groupGap = 16.0;
  final marginH = 16.0;
  final minHeight = 76.0;
  final show = const CoSpring(0.4, 0.5);
  final hide = const CoSpring(0.0, 0.25);
  final itemPendingDuration = const Duration(milliseconds: 200);
  final itemGapExtra = 0.75;
  final backgroundInset = 6.0;
  final itemTransition = const CoSpring(0.4, 0.5);
}

final class CoTokensAppInfo {
  const CoTokensAppInfo._();
  final iconSize = 60.0;
  final iconRadius = 16.0;
  final top = 42.0;
  final nameSize = 20.0;
  final nameTop = 8.0;
  final versionSize = 12.0;
  final versionTop = 4.0;
  final bottom = 24.0;
  final statementTitleSize = 16.0;
  final statementBodySize = 13.0;
  final statementPaddingH = 24.0;
  final statementBodyMaxHeight = 248.0;
  final statementFade = 32.0;
  final statementButtonWidth = 174.0;
  final statementButtonTop = 20.0;
  final statementButtonBottom = 16.0;
  final statementExitSize = 16.0;
  final statementExitMinHeight = 32.0;
  final statementTitleGap = 12.0;
}

final class CoTokensChipTabSpotlight {
  const CoTokensChipTabSpotlight._();
  final blend = const Themed(BlendMode.plus, BlendMode.srcOver);
  final intensity = const Themed(0.2, 0.3);
  final radiusStart = 100.0;
  final radiusEnd = 600.0;
  final lightHeight = 200.0;
  final ambient = 0.1;
  final diffuse = 0.5;
}

final class CoTokensChipTab {
  const CoTokensChipTab._();
  final height = 32.0;
  final strokeWidth = 0.6;
  final textSize = 14.0;
  final gap = 8.0;
  final iconSize = 16.0;
  final iconGap = 4.0;
  final countGap = 2.0;
  final countSize = 13.0;
  final dotGap = 2.0;
  final dotTop = 6.0;
  final dotEndPadding = 8.0;
  final pageDelay = const Duration(milliseconds: 150);
  final pageIn = const CoSpring(0.0, 0.3);
  final pageOut = const CoSpring(0.0, 0.2);
  final CoTokensChipTabSpotlight spotlight = const CoTokensChipTabSpotlight._();
  final uncheckedOverlay = const Themed(Color(0x0A000000), Color(0x0AFFFFFF));
  final checkedOverlay = const Color(0x40FFFFFF);
  final stroke = const Themed(Color(0x0A000000), Color(0x0AFFFFFF));
  final selection = const CoSpring(0.0, 0.2);
}

final class CoTokensNumericKeyboard {
  const CoTokensNumericKeyboard._();
  final width = 248.0;
  final height = 326.0;
  final keySize = 68.0;
  final numberSize = 32.0;
  final numberOffsetY = 1.0;
  final rows = 4;
  final columns = 3;
  final haptic = 301;
  final innerLight = const CoSpring(0.0, 0.3);
  final outerLightIn = const CoSpring(0.0, 0.3);
  final outerLightOut = const CoSpring(0.0, 0.6);
  final lightRadius = 124.0;
  final lightStartRatio = 0.6;
  final innerStop = 0.7;
  final outerStop1 = 0.3;
  final outerStop2 = 0.6;
  final outerStop3 = 0.8;
  final innerColor1 = const Color(0x8FFFFFFF);
  final innerColor2 = const Color(0xE6FFFFFF);
  final outerColor1 = const Color(0x80FFFFFF);
  final outerColor2 = const Color(0x33FFFFFF);
  final outerColor3 = const Color(0x0DFFFFFF);
  final upperShadowRadius = 32.0;
  final upperShadowY = -8.0;
  final upperShadowStroke = 20.0;
  final upperShadowColor = const Color(0x5CFFFFFF);
  final lowerShadowRadius = 8.0;
  final lowerShadowY = 2.0;
  final lowerShadowStroke = 12.0;
  final lowerShadowColor = const Color(0x33FFFFFF);
  final shadowSigmaScale = 0.57735;
  final shadowSigmaOffset = 0.5;
  final borderWidth = 0.6;
  final borderColor = const Color(0x0DFFFFFF);
  final entryOffset = 258.0;
  final entryTranslateDuration = const Duration(milliseconds: 500);
  final entryAlphaDuration = const Duration(milliseconds: 167);
  final entryAlphaDelay = const Duration(milliseconds: 166);
  final entryStagger = const Duration(milliseconds: 16);
  final entryTranslateEase = const CoCurve(0.0, 0.0, 0.1, 1.0);
  final entryAlphaEase = const CoCurve(0.33, 0.0, 0.67, 1.0);
}

final class CoTokensCalendar {
  const CoTokensCalendar._();
  final dayHeight = 40.0;
  final weekHeight = 40.0;
  final textSize = 14.0;
  final selectionDiameter = 32.0;
  final todayStroke = 1.8;
  final paddingH = 16.0;
  final minWidth = 300.0;
  final maxWidth = 724.0;
  final titleSize = 16.0;
  final headerHeight = 32.0;
  final headerInsetH = 8.0;
  final navSize = 32.0;
  final navIcon = 24.0;
  final navStroke = 1.4;
  final navPressRadius = 24.0;
  final titleIconSize = 16.0;
  final marginV = 16.0;
  final pageDuration = const Duration(milliseconds: 300);
  final pageEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final selectionEnter = const Duration(milliseconds: 280);
  final selectionExit = const Duration(milliseconds: 150);
  final selectionScaleFrom = 0.8;
  final selectionEase = const CoCurve(0.3, 0.0, 0.1, 1.0);
  final selectionExitEase = const CoCurve(0.33, 0.0, 0.67, 1.0);
}

final class CoTokensTimeLimitPicker {
  const CoTokensTimeLimitPicker._();
  final columnWidth = 76.0;
  final unitSize = 16.0;
  final inlineUnitSize = 14.0;
  final unitGap = 4.0;
  final unitBottom = 2.0;
  final numberWidth = 18.0;
  final labelWidth = 50.0;
  final labelOverlap = 10.0;
  final minuteLabelPadding = 56.0;
}

final class CoTokensLottieLoading {
  const CoTokensLottieLoading._();
  final large = 26.0;
  final small = 16.0;
}

final class CoTokensPullRefresh {
  const CoTokensPullRefresh._();
  final trigger = 72.0;
  final hold = 64.0;
  final settle = const CoSpring(0.0, 0.4336);
}

final class CoTokensLayout {
  const CoTokensLayout._();
  final medium = 600.0;
  final expanded = 840.0;
  final wide = 1600.0;
  final heightMedium = 480.0;
  final heightExpanded = 900.0;
  final marginCompact = 16.0;
  final marginMedium = 24.0;
  final marginExpanded = 40.0;
  final columnsCompact = 4;
  final columnsMedium = 8;
  final columnsExpanded = 12;
  final gutter = 8.0;
  final gutterExpanded = 12.0;
  final contentMax = 720.0;
  final readingMax = 640.0;
  final workspaceMax = 1440.0;
  final inspector = 320.0;
  final mainMin = 480.0;
  final drawer = 300.0;
  final panelMax = 540.0;
  final panelMaxHeight = 800.0;
  final buttonMedium = 245.0;
  final buttonExpanded = 320.0;
}

final class CoTokensDesktop {
  const CoTokensDesktop._();
  final buttonHeight = 32.0;
  final buttonSmallHeight = 28.0;
  final buttonPaddingH = 16.0;
  final iconButton = 32.0;
  final icon = 20.0;
  final inputHeight = 32.0;
  final textareaRadius = 12.0;
  final row = 40.0;
  final rowSummary = 58.0;
  final tableRow = 36.0;
  final tableRowCompact = 32.0;
  final menuItem = 32.0;
  final menuMin = 160.0;
  final menuMax = 280.0;
  final navItem = 40.0;
  final navItemRadius = 12.0;
  final toolbarHeight = 44.0;
  final cardRadius = 16.0;
  final thumbRadius = 8.0;
  final menuRadius = 12.0;
  final dialogRadius = 24.0;
  final cardGap = 12.0;
  final groupGap = 32.0;
  final focusWidth = 2.0;
  final focusOffset = 2.0;
  final toastBottom = 24.0;
  final tooltipDelay = const Duration(milliseconds: 500);
  final tooltipSkip = const Duration(milliseconds: 300);
  final hitMin = 24.0;
  final pageTitle = const CoTypeStyle(24.0, 34.0, 600);
  final sectionTitle = const CoTypeStyle(18.0, 24.0, 550);
  final rowTitle = const CoTypeStyle(14.0, 20.0, 500);
  final body = const CoTypeStyle(14.0, 20.0, 400);
  final meta = const CoTypeStyle(12.0, 16.0, 400);
  final label = const CoTypeStyle(12.0, 16.0, 500);
  final reading = const CoTypeStyle(16.0, 27.0, 400);
}

final class CoTokensToast {
  const CoTokensToast._();
  final visible = 3;
  final maxWidth = 360.0;
  final gap = 12.0;
  final peek = 12.0;
  final scaleStep = 0.05;
  final swipeDistance = 45.0;
  final swipeVelocity = 110;
  final swipeFade = 200.0;
  final durationAction = const Duration(milliseconds: 4000);
  final durationError = const Duration(milliseconds: 6000);
  final loadingMin = const Duration(milliseconds: 400);
  final icon = 20.0;
  final iconGap = 8.0;
  final iconStroke = 1.6;
  final descriptionGap = 2.0;
  final actionGap = 16.0;
  final keyboardGap = 16.0;
  final marginH = 16.0;
  final stack = const CoSpring(0.0, 0.4);
  final settle = const CoSpring(0.2, 0.4);
  final swap = const CoSpring(0.0, 0.2);
}

final class CoTokensFloating {
  const CoTokensFloating._();
  final surfaceAlpha = const Themed(0.82, 0.78);
  final blur = 40.0;
  final shadowY = 4.0;
  final shadowBlur = 26.0;
  final shadowAlpha = const Themed(0.12, 0.4);
  final gap = 8.0;
  final marginTop = 16.0;
  final marginBottom = 32.0;
  final marginSide = 16.0;
  final marginDesktop = 8.0;
  final keepOverlap = 16.0;
  final arrowPadding = 17.0;
  final hingeGap = 16.0;
  final hoverBridge = 8.0;
}

final class CoTokensDrag {
  const CoTokensDrag._();
  final startDistance = 5.0;
  final longPress = const Duration(milliseconds: 250);
  final longPressSlop = 5.0;
  final handle = 24.0;
  final handleHit = 48.0;
  final handleHitDesktop = 32.0;
  final liftScale = 1.03;
  final lift = const CoSpring(0.2, 0.28);
  final follow = const CoSpring(0.15, 0.15);
  final settle = const CoSpring(0.2, 0.4);
  final shift = const CoSpring(0.0, 0.3);
  final elevation = 26.0;
  final shadowColor = const Color(0xEE000000);
  final edge = 56.0;
  final scrollMax = 960;
}

final class CoTokensChart {
  const CoTokensChart._();
  final heightCompact = 200.0;
  final heightMedium = 240.0;
  final heightExpanded = 280.0;
  final axisText = const CoTypeStyle(12.0, 16.0, 400);
  final axisGap = 8.0;
  final ticks = 4;
  final grid = 0.33;
  final line = 2.0;
  final dot = 4.0;
  final dotRing = 2.0;
  final barRadius = 4.0;
  final barMax = 24.0;
  final barGap = 4.0;
  final areaAlpha = 0.12;
  final tooltipMax = 240.0;
  final tooltipGap = 12.0;
  final tooltipRadius = 12.0;
  final legendGap = 16.0;
  final legendMark = 8.0;
  final change = const Duration(milliseconds: 330);
  final skeletonBars = 7;
  final muted = const Themed(Color(0xFF919191), Color(0xFF858585));
  final category1 = const Themed(Color(0xFF0080FF), Color(0xFF1A8CFF));
  final category2 = const Themed(Color(0xFFD96000), Color(0xFFF08222));
  final category3 = const Themed(Color(0xFF5A47FF), Color(0xFF8476FF));
  final category4 = const Themed(Color(0xFF007A0C), Color(0xFF24B232));
  final category5 = const Themed(Color(0xFF0E95A5), Color(0xFF46D3E2));
}

final class CoTokensIcon {
  const CoTokensIcon._();
  final stroke = 1.4;
  final toolbar = 24.0;
  final desktop = 20.0;
  final menu = 20.0;
  final inline = 16.0;
  final mini = 14.0;
}

final class CoTokensShowcase {
  const CoTokensShowcase._();
  final enterOffset = 8.0;
  final enterBlur = 6.0;
  final enter = const Duration(milliseconds: 540);
  final stagger = const Duration(milliseconds: 50);
  final beam = const Duration(milliseconds: 1350);
  final beamLength = 96.0;
  final beamWidth = 1.5;
  final glowRadius = 240.0;
  final glowAlpha = 0.08;
  final number = const CoSpring(0.0, 0.8);
}
