import 'package:flutter/widgets.dart';
import 'package:lottie/lottie.dart';

import '../theme.dart';
import '../tokens.g.dart';

/// COUILottieLoadingView：应用提供合法的亮暗 Lottie 资产，后台、隐藏页面和减少动态时暂停播放。
class CoLottieLoading extends StatefulWidget {
  const CoLottieLoading({super.key, required this.lightAsset, required this.darkAsset, this.small = false, this.playing = true, this.label = '正在加载', this.package});
  final String lightAsset, darkAsset, label;
  final String? package;
  final bool small, playing;
  @override
  State<CoLottieLoading> createState() => _CoLottieLoadingState();
}

class _CoLottieLoadingState extends State<CoLottieLoading> with WidgetsBindingObserver {
  bool _resumed = WidgetsBinding.instance.lifecycleState == null || WidgetsBinding.instance.lifecycleState == AppLifecycleState.resumed;
  @override
  void initState() { super.initState(); WidgetsBinding.instance.addObserver(this); }
  @override
  void didChangeAppLifecycleState(AppLifecycleState state) { setState(() => _resumed = state == AppLifecycleState.resumed); }
  @override
  void dispose() { WidgetsBinding.instance.removeObserver(this); super.dispose(); }
  @override
  Widget build(BuildContext context) {
    if (widget.lightAsset.isEmpty || widget.darkAsset.isEmpty) throw ArgumentError('必须提供亮暗动画资产');
    final size = widget.small ? CoTokens.lottieLoading.small : CoTokens.lottieLoading.large;
    return Semantics(label: widget.label, child: Lottie.asset(CoTheme.darkOf(context) ? widget.darkAsset : widget.lightAsset,
      package: widget.package, width: size, height: size, repeat: true,
      animate: widget.playing && _resumed && TickerMode.valuesOf(context).enabled && !MediaQuery.disableAnimationsOf(context),
      errorBuilder: (context, error, trace) => Error.throwWithStackTrace(error, trace ?? StackTrace.current)));
  }
}
