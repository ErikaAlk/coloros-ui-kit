import 'dart:ui' show FramePhase;
import 'package:flutter/widgets.dart';

import 'main.dart' as app;

// 本地测帧用，不提交：每帧打印 vsync 时间与 build / raster 耗时（微秒）。
void main() {
  WidgetsFlutterBinding.ensureInitialized().addTimingsCallback((ts) {
    for (final t in ts) {
      debugPrint('PERF ${t.timestampInMicroseconds(FramePhase.vsyncStart)} build=${t.buildDuration.inMicroseconds} raster=${t.rasterDuration.inMicroseconds} total=${t.totalSpan.inMicroseconds}');
    }
  });
  app.main();
}
