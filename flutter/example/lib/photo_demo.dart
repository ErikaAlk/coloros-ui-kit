import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';

/// 演示用照片：只用渐变色块，不放任何真实图片。宽高比各不相同，好看出缩略图裁剪到整图的变化。
class _DemoPhoto {
  const _DemoPhoto(this.size, this.colors);

  final Size size;
  final List<Color> colors;
}

// 第一张是浅灰白，真机录屏时可按亮度阈值逐帧跟踪可见区域（其余色块的灰度都低于 230）
final _photos = List.generate(24, (i) {
  if (i == 0) return const _DemoPhoto(Size(16, 10), [Color(0xFFFFFFFF), Color(0xFFF0F0F0)]);
  const ratios = [Size(4, 3), Size(3, 4), Size(1, 1), Size(16, 9), Size(9, 16)];
  final hue = (i * 47) % 360.0;
  return _DemoPhoto(ratios[i % ratios.length],
    [HSVColor.fromAHSV(1, hue, 0.55, 0.95).toColor(), HSVColor.fromAHSV(1, (hue + 60) % 360, 0.7, 0.6).toColor()]);
});

Widget _fill(_DemoPhoto p) => DecoratedBox(decoration: BoxDecoration(gradient: LinearGradient(colors: p.colors)));

/// 照片网格进入全屏（spec 07 §10）：点缩略图打开，返回手势或点全屏照片关闭。
class PhotoDemo extends StatefulWidget {
  const PhotoDemo({super.key});

  @override
  State<PhotoDemo> createState() => _PhotoDemoState();
}

class _PhotoDemoState extends State<PhotoDemo> {
  final _scroll = ScrollController();
  final _keys = List.generate(_photos.length, (_) => GlobalKey());
  int? _opened;
  var _expanded = false;

  @override
  void dispose() {
    _scroll.dispose();
    super.dispose();
  }

  /// 缩略图在本页坐标系里的边界；滚出视口或未布局时返回 null，关闭时只淡出。
  Rect? _bounds(int i) {
    final box = _keys[i].currentContext?.findRenderObject() as RenderBox?;
    final page = context.findRenderObject() as RenderBox?;
    if (box == null || page == null || !box.attached) return null;
    final rect = box.localToGlobal(Offset.zero, ancestor: page) & box.size;
    return rect.overlaps(Offset.zero & page.size) ? rect : null;
  }

  @override
  Widget build(BuildContext context) {
    final pad = MediaQuery.paddingOf(context);
    const corner = 0.0; // 相册照片网格的缩略图是直角（PJZ110 17.0.1.202 录屏）
    final opened = _opened;
    return PopScope(
      canPop: !_expanded,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) setState(() => _expanded = false);
      },
      child: ColoredBox(color: CoTokens.color.bgGrouped.resolve(context), child: Stack(children: [
        GridView.builder(
          controller: _scroll,
          padding: EdgeInsets.fromLTRB(2, pad.top + CoTokens.topBar.height, 2, coScrollBottomPadding(context)),
          gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount: 4, mainAxisSpacing: 2, crossAxisSpacing: 2),
          itemCount: _photos.length,
          itemBuilder: (context, i) => GestureDetector(
            onTap: () => setState(() {
              _opened = i;
              _expanded = true;
            }),
            // 转场期间藏起来源缩略图，否则放大的照片底下还留着一张（相册同样隐藏）
            child: Opacity(opacity: opened == i ? 0 : 1,
              child: ClipRRect(key: _keys[i], borderRadius: BorderRadius.circular(corner), child: _fill(_photos[i]))),
          ),
        ),
        Align(alignment: Alignment.topCenter, child: CoTopBar(title: '照片转场', controller: _scroll,
          navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).maybePop()))),
        if (opened != null)
          Positioned.fill(child: CoPhotoTransition(
            expanded: _expanded,
            sourceBounds: _bounds(opened),
            imageSize: _photos[opened].size,
            sourceCornerRadius: corner,
            onSettled: (open) {
              if (!open) setState(() => _opened = null);
            },
            child: GestureDetector(onTap: () => setState(() => _expanded = false), child: _fill(_photos[opened])),
          )),
      ])),
    );
  }
}
