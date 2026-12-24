import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';

/// 轻提示与拖拽排序（spec 12）：顶栏“提示”打开面板选一种轻提示；列表拖手柄或长按整行排序。
class InteractionDemo extends StatefulWidget {
  const InteractionDemo({super.key});

  @override
  State<InteractionDemo> createState() => _InteractionDemoState();
}

class _InteractionDemoState extends State<InteractionDemo> {
  final _toasts = CoToastController();
  final _scroll = ScrollController();
  var _items = ['城市步行路线', '长跑训练', '周末书单', '咖啡冲煮记录', '旅行清单', '装修报价', '播客笔记', '体检报告', '家庭账本', '读书摘抄', '会议纪要', '健身计划'];

  @override
  void dispose() {
    _toasts.dispose();
    _scroll.dispose();
    super.dispose();
  }

  void _menu() => showCoBottomSheet<void>(context, builder: (sheet) {
        void act(VoidCallback run) {
          Navigator.of(sheet).pop();
          run();
        }

        return Padding(
          padding: const EdgeInsets.all(24),
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            for (final (text, run) in <(String, VoidCallback)>[
              ('普通', () => _toasts.show('笔记已恢复至原笔记本')),
              ('带操作', () => _toasts.show('已归档 3 篇笔记', action: CoToastAction('撤销', () => _toasts.show('已撤销')))),
              ('失败', () => _toasts.show('无法连接服务器', description: '请检查网络或稍后重试', kind: CoToastKind.error)),
              ('进行中到成功', () => _toasts.track(Future<void>.delayed(const Duration(milliseconds: 1200)), loading: '正在同步…', success: (_) => '已同步', error: (_) => '同步失败，请稍后重试')),
              ('堆叠四条', () => [for (final n in ['一', '二', '三', '四']) _toasts.show('第$n条通知', duration: const Duration(seconds: 8))]),
            ])
              Padding(padding: const EdgeInsets.only(bottom: 12), child: CoButton(text: text, type: CoButtonType.secondary, onPressed: () => act(run))),
          ]),
        );
      });

  @override
  Widget build(BuildContext context) {
    final pad = MediaQuery.paddingOf(context);
    return ColoredBox(
      color: CoTokens.color.bgGrouped.resolve(context),
      child: CoToastHost(
        controller: _toasts,
        child: Stack(children: [
          CoContentColumn(
            child: CoReorderableList<String>(
              items: _items,
              itemKey: (s) => s,
              label: (s) => s,
              controller: _scroll,
              padding: EdgeInsets.only(top: pad.top + CoTokens.topBar.height + 8, bottom: pad.bottom + 120),
              onReorder: (v) => setState(() => _items = v),
              itemBuilder: (context, item, reorder) => CoCardRow(position: reorder.position, children: [
                Expanded(child: Text(item, style: TextStyle(fontSize: CoTokens.list.title.size, color: CoTokens.color.label1.resolve(context)))),
                reorder.handle(SizedBox.square(dimension: CoTokens.drag.handleHit, child: Center(child: CustomPaint(size: Size.square(CoTokens.drag.handle), painter: _Grip(CoTokens.color.label2.resolve(context)))))),
              ]),
            ),
          ),
          Align(
            alignment: Alignment.topCenter,
            child: CoTopBar(
              title: '轻提示与排序',
              controller: _scroll,
              navigation: CoBarAction(semanticLabel: '返回', icon: CoBackIcon.new, onTap: () => Navigator.of(context).pop()),
              actions: [CoBarAction(semanticLabel: '提示', text: '提示', onTap: _menu)],
            ),
          ),
        ]),
      ),
    );
  }
}

/// 手柄：两列三行圆点。
class _Grip extends CustomPainter {
  _Grip(this.color);

  final Color color;

  @override
  void paint(Canvas canvas, Size size) {
    final u = size.shortestSide / 24, paint = Paint()..color = color;
    for (final x in [9.0, 15.0]) {
      for (final y in [6.0, 12.0, 18.0]) {
        canvas.drawCircle(Offset(x * u, y * u), 1.2 * u, paint);
      }
    }
  }

  @override
  bool shouldRepaint(_Grip o) => o.color != color;
}
