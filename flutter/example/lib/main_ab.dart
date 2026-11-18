import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:material_ui/material_ui.dart' show Icons;
import 'package:flutter/widgets.dart';

/// A/B 调试入口：测试图案上只放悬浮栏，和 Compose 示例 `--ez bg true`（推同样图案的 bg.png）逐像素对比材质、边缘光、焦散。
/// 图案：下部左三分之一黑色（顶上一条白块），中间灰阶横向渐变，右三分之一色相渐变。构建：flutter build apk --profile -t lib/main_ab.dart
void main() => runApp(
      WidgetsApp(
        color: const Color(0xFF0080FF),
        debugShowCheckedModeBanner: false,
        pageRouteBuilder: <T>(settings, builder) => PageRouteBuilder<T>(settings: settings, pageBuilder: (context, _, _) => builder(context)),
        home: const _AbBackdrop(),
        builder: (context, child) => CoTheme.system(child: child!),
      ),
    );

class _AbBackdrop extends StatefulWidget {
  const _AbBackdrop();

  @override
  State<_AbBackdrop> createState() => _AbBackdropState();
}

class _AbBackdropState extends State<_AbBackdrop> {
  int _tab = 0;

  static Widget Function(bool, Color) _icon(IconData on, IconData off) => (selected, tint) => Icon(selected ? on : off, size: 24, color: tint);

  @override
  Widget build(BuildContext context) {
    return ColoredBox(
      color: const Color(0xFF000000),
      child: Stack(children: [
        const Positioned.fill(child: CustomPaint(painter: _TestPattern())),
        Align(
          alignment: Alignment.bottomCenter,
          child: CoFloatingNavigationBar(
            items: [
              CoNavItem(label: '首页', icon: _icon(Icons.home, Icons.home_outlined)),
              CoNavItem(label: '收藏', icon: _icon(Icons.favorite, Icons.favorite_border)),
              CoNavItem(label: '我的', icon: _icon(Icons.person, Icons.person_outline)),
              CoNavItem(label: '设置', icon: _icon(Icons.settings, Icons.settings_outlined)),
            ],
            selectedIndex: _tab,
            onSelect: (i) => setState(() => _tab = i),
          ),
        ),
      ]),
    );
  }
}

class _TestPattern extends CustomPainter {
  const _TestPattern();

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width / 3, top = size.height * 2400 / 3168;
    canvas.drawRect(Rect.fromLTWH(0, top, w, size.height * 160 / 3168), Paint()..color = const Color(0xFFFFFFFF));
    canvas.drawRect(
      Rect.fromLTRB(w, top, 2 * w, size.height),
      Paint()..shader = const LinearGradient(colors: [Color(0xFF000000), Color(0xFFFFFFFF)]).createShader(Rect.fromLTRB(w, 0, 2 * w, 1)),
    );
    final hues = [for (var i = 0; i <= 6; i++) HSVColor.fromAHSV(1, i * 60.0, 0.9, 1).toColor()];
    canvas.drawRect(Rect.fromLTRB(2 * w, top, size.width, size.height), Paint()..shader = LinearGradient(colors: hues).createShader(Rect.fromLTRB(2 * w, 0, size.width, 1)));
  }

  @override
  bool shouldRepaint(_TestPattern o) => false;
}
