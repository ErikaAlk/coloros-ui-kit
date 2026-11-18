import 'dart:typed_data';
import 'dart:ui';

import 'package:flutter_test/flutter_test.dart';
import 'package:lottie/lottie.dart';

Future<Uint8List> frame(LottieDrawable drawable, double progress) async {
  drawable.setProgress(progress);
  final recorder = PictureRecorder();
  drawable.draw(Canvas(recorder), Offset.zero & drawable.size);
  final picture = recorder.endRecording();
  final image = await picture.toImage(drawable.size.width.toInt(), drawable.size.height.toInt());
  final data = await image.toByteData();
  image.dispose();
  picture.dispose();
  return data!.buffer.asUint8List();
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();
  test('示例的亮暗加载动画均可解码和逐帧绘制', () async {
    final starts = <Uint8List>[];
    for (final mode in ['light', 'dark']) {
      final animation = LottieDrawable(await AssetLottie('assets/loading/$mode.json').load());
      final start = await frame(animation, 0);
      expect(start.any((channel) => channel != 0), isTrue);
      expect(await frame(animation, 0.5), isNot(orderedEquals(start)));
      starts.add(start);
    }
    expect(starts.last, isNot(orderedEquals(starts.first)));
  });
}
