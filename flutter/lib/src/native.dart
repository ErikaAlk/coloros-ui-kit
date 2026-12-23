import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// 系统材质的开关状态（来自原生端 MaterialState，系统设置变化时自动更新）。
@immutable
class CoMaterialState {
  const CoMaterialState({this.viewMaterial = false, this.blur = false, this.stroke = false, this.windowBlur = false, this.smoothCorner = false, this.chipTabCaustic = false});

  factory CoMaterialState.fromMap(Map<Object?, Object?> m) => CoMaterialState(
        viewMaterial: m['viewMaterial'] == true,
        blur: m['blur'] == true,
        stroke: m['stroke'] == true,
        windowBlur: m['windowBlur'] == true,
        smoothCorner: m['smoothCorner'] == true,
        chipTabCaustic: m['chipTabCaustic'] == true,
      );

  /// 系统支持视图级材质：OPPO / 一加 / 真我要 ColorOS 17（OPLUS 40.2+），小米 / 红米要系统有澎湃材质接口。
  final bool viewMaterial;

  /// 用户开着材质模糊且不在省电模式。
  final bool blur;
  final bool stroke;
  final bool windowBlur;
  final bool smoothCorner;
  final bool chipTabCaustic;

  /// 该不该用原生系统材质（还要应用打开 [CoNative.systemMaterial]）。
  bool get useNative => viewMaterial && blur && CoNative.systemMaterial;

  /// 系统支持材质，但用户关了材质或在省电：画实色，不画光斑（与 COUI 一致）。
  bool get materialOff => viewMaterial && !blur;
}

/// 原生端入口。非 Android 或插件不可用时保持默认（全部关闭），组件走 Dart 近似。
abstract final class CoNative {
  static const _channel = MethodChannel('coloros_ui_kit');
  static final ValueNotifier<CoMaterialState> materialState = ValueNotifier(const CoMaterialState());
  static bool _started = false;

  /// 用系统材质（混合组合平台视图）代替 Flutter 自绘材质：小米 / 红米为澎湃玻璃，OPPO / 一加 / 真我为 ColorOS 材质，按机型自动选择。
  /// 系统材质与原生像素一致，但只要屏幕上有平台视图，Flutter 在 120Hz 屏上滚动、动画时约一半 vsync 出不了帧（spec 09 §3）。
  /// 默认 false：用同一套 token 在 Flutter 里画模糊、混色、边缘光和光斑，保持满帧。要在启动时、首帧前设置。
  static bool systemMaterial = false;

  /// 首次使用时拉一次状态并监听变化；组件内部会调用，应用一般不用管。
  static void ensureStarted() {
    if (_started || defaultTargetPlatform != TargetPlatform.android || kIsWeb) return;
    _started = true;
    _channel.setMethodCallHandler((call) async {
      if (call.method == 'materialStateChanged') materialState.value = CoMaterialState.fromMap(call.arguments as Map);
    });
    _channel.invokeMapMethod<Object?, Object?>('materialState').then((m) {
      if (m != null) materialState.value = CoMaterialState.fromMap(m);
    }).catchError((Object _) {});
  }

  /// 把触点转发给平台视图 [id] 里的原生光斑。[type]：0 按下、1 移动、2 抬起；[p] 为相对材质左上角的逻辑像素。
  static void spot(int id, int type, Offset p) {
    _channel.invokeMethod('spot', [id, type, p.dx, p.dy]).catchError((Object _) {});
  }

  /// OPLUS 振动（302 = GRANULAR_SHORT_VIBRATE）；非 ColorOS 上原生端退回普通点击振动。
  static Future<void> haptic([int type = 302]) async {
    try {
      await _channel.invokeMethod('haptic', type);
    } catch (_) {
      await HapticFeedback.selectionClick();
    }
  }
}
