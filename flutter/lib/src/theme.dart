import 'package:flutter/widgets.dart';

import 'runtime.dart';
import 'scroll.dart';

/// 应用根部包一层：提供亮暗。深色背景用 #000000（Theme.COUI.Dark 的做法）。
class CoTheme extends InheritedWidget {
  const CoTheme({super.key, required this.dark, required super.child});

  /// 跟随系统亮暗，并把滚动行为换成 COUI 回弹（[CoScrollBehavior]）。
  static Widget system({Key? key, required Widget child}) => Builder(
        builder: (context) => CoTheme(
          key: key,
          dark: MediaQuery.platformBrightnessOf(context) == Brightness.dark,
          child: ScrollConfiguration(behavior: const CoScrollBehavior(), child: child),
        ),
      );

  final bool dark;

  static bool darkOf(BuildContext context) => context.dependOnInheritedWidgetOfExactType<CoTheme>()?.dark ?? false;

  @override
  bool updateShouldNotify(CoTheme oldWidget) => oldWidget.dark != dark;
}

extension ThemedResolve<T> on Themed<T> {
  /// 按当前 [CoTheme] 取亮或暗的值。
  T resolve(BuildContext context) => of(CoTheme.darkOf(context));
}

extension CoTypeStyleText on CoTypeStyle {
  /// 转成 TextStyle。550 这类中间字重用可变字体轴 wght 精确表达（ColorOS 的 OPPO Sans 是可变字体）。
  TextStyle toTextStyle({Color? color}) => TextStyle(
        fontSize: size,
        height: lineHeight / size,
        fontWeight: fontWeight,
        fontVariations: [FontVariation('wght', weight.toDouble())],
        color: color,
      );
}
