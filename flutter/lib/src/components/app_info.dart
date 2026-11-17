import 'package:flutter/services.dart';
import 'package:flutter/widgets.dart';

import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart';
import 'tool_tip.dart';

final _ai = CoTokens.appInfo;

/// 关于页头（COUIAppInfoPreference，spec 06 §7）：60dp 图标（16dp 圆角，距顶 42dp）、应用名 20sp、版本号 12sp。
/// 长按版本号复制到剪贴板并在上方弹出"已复制"气泡。下面接 CoCardGroup 放"版本更新""隐私政策"这类行。
class CoAppInfoHeader extends StatelessWidget {
  const CoAppInfoHeader({super.key, required this.icon, required this.name, required this.version, this.copiedText = '已复制'});

  final Widget icon;
  final String name, version, copiedText;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    return Padding(
      padding: EdgeInsets.only(top: _ai.top, bottom: _ai.bottom),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        ClipRRect(borderRadius: BorderRadius.circular(_ai.iconRadius), child: SizedBox.square(dimension: _ai.iconSize, child: icon)),
        Padding(
          padding: EdgeInsets.only(top: _ai.nameTop),
          child: Semantics(
              header: true, child: Text(name, textAlign: TextAlign.center, style: TextStyle(fontSize: _ai.nameSize, fontWeight: FontWeight.w500, color: c.label1.of(dark)))),
        ),
        Padding(
          padding: EdgeInsets.only(top: _ai.versionTop),
          child: Builder(
            builder: (context) => Semantics(
              onLongPressHint: '复制',
              child: GestureDetector(
                onLongPress: () {
                  Clipboard.setData(ClipboardData(text: version));
                  HapticFeedback.mediumImpact();
                  final box = context.findRenderObject() as RenderBox?;
                  if (box != null) showCoToolTip(context, anchor: box.localToGlobal(Offset.zero) & box.size, text: copiedText);
                },
                child: Text(version, textAlign: TextAlign.center, style: TextStyle(fontSize: _ai.versionSize, color: c.label2.of(dark))),
              ),
            ),
          ),
        ),
      ]),
    );
  }
}

/// 全屏声明页（COUIFullPageStatement，spec 06 §7）：首次启动的用户协议 / 隐私说明。标题 16sp medium 居中；正文 13sp 次级色、左右 24dp，
/// 最高 248dp 可滚动、上下 32dp 渐隐；主按钮 174dp 宽，下面一行退出文字键（16sp，最小高 32dp）。整页铺满，自己处理系统栏 inset。
/// [body] 里的《用户协议》这类链接用 TextSpan 的 recognizer 给；[content] 是标题上方的插画或图标区。
class CoFullPageStatement extends StatelessWidget {
  const CoFullPageStatement({
    super.key,
    required this.title,
    required this.body,
    required this.confirmText,
    required this.onConfirm,
    required this.exitText,
    required this.onExit,
    this.content,
  });

  final String title, confirmText, exitText;
  final InlineSpan body;
  final VoidCallback onConfirm, onExit;
  final Widget? content;

  @override
  Widget build(BuildContext context) {
    final dark = CoTheme.darkOf(context);
    final c = CoTokens.color;
    final pad = MediaQuery.paddingOf(context);
    final fade = _ai.statementFade;
    return Padding(
      padding: pad,
      child: Column(children: [
        Expanded(child: Center(child: content)),
        Padding(
          padding: EdgeInsets.symmetric(horizontal: _ai.statementPaddingH),
          child: Semantics(
              header: true,
              child: Text(title, textAlign: TextAlign.center, style: TextStyle(fontSize: _ai.statementTitleSize, fontWeight: FontWeight.w500, color: c.label1.of(dark)))),
        ),
        SizedBox(height: _ai.statementTitleGap),
        ConstrainedBox(
          constraints: BoxConstraints(maxHeight: _ai.statementBodyMaxHeight),
          child: ShaderMask(
            blendMode: BlendMode.dstIn,
            shaderCallback: (r) {
              final f = (fade / r.height).clamp(0.0, 0.5);
              return LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: const [Color(0x00000000), Color(0xFF000000), Color(0xFF000000), Color(0x00000000)],
                stops: [0, f, 1 - f, 1],
              ).createShader(r);
            },
            child: SingleChildScrollView(
              padding: EdgeInsets.symmetric(horizontal: _ai.statementPaddingH, vertical: fade / 2),
              child: Text.rich(body, style: TextStyle(fontSize: _ai.statementBodySize, color: c.label2.of(dark))),
            ),
          ),
        ),
        SizedBox(height: _ai.statementButtonTop),
        SizedBox(width: _ai.statementButtonWidth, child: CoButton(text: confirmText, onPressed: onConfirm)),
        Padding(
          padding: EdgeInsets.only(bottom: _ai.statementButtonBottom),
          child: Semantics(
            button: true,
            child: GestureDetector(
              behavior: HitTestBehavior.opaque,
              onTap: onExit,
              child: ConstrainedBox(
                constraints: BoxConstraints(minHeight: _ai.statementExitMinHeight),
                child: Center(
                  heightFactor: 1,
                  child: Text(exitText,
                      style: TextStyle(fontSize: _ai.statementExitSize, fontWeight: FontWeight.w500, color: CoThemeColor.of(context).primaryText.of(dark))),
                ),
              ),
            ),
          ),
        ),
      ]),
    );
  }
}
