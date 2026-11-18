import 'dart:ui' as ui;

import 'package:coloros_ui_kit/src/shader_asset.dart';
import 'package:flutter_test/flutter_test.dart';

Future<int> renderRed(double mode) async {
  final backgroundRecorder = ui.PictureRecorder();
  ui.Canvas(backgroundRecorder).drawColor(const ui.Color(0xFF333333), ui.BlendMode.src);
  final backgroundPicture = backgroundRecorder.endRecording();
  final background = await backgroundPicture.toImage(4, 4);
  final program = await coLoadShader('spotlight.frag');
  final shader = program.fragmentShader();
  final uniforms = <double>[4, 4, 2, 2, 200, 600, 0.5, 1, 0, 0, 0, 4, 4, 0, mode];
  for (var index = 0; index < uniforms.length; index++) { shader.setFloat(index, uniforms[index]); }
  shader.setImageSampler(0, background);
  final recorder = ui.PictureRecorder();
  ui.Canvas(recorder).drawRect(const ui.Rect.fromLTWH(0, 0, 4, 4), ui.Paint()..shader = shader);
  final picture = recorder.endRecording();
  final output = await picture.toImage(4, 4);
  final bytes = (await output.toByteData(format: ui.ImageByteFormat.rawRgba))!;
  final red = bytes.getUint8((2 * 4 + 2) * 4);
  output.dispose(); picture.dispose(); shader.dispose(); background.dispose(); backgroundPicture.dispose();
  return red;
}

void main() {
  testWidgets('暗色光斑以SRC_OVER合成白光并与OVERLAY区分', (tester) async {
    final srcOver = (await tester.runAsync(() => renderRed(2)))!;
    final overlay = (await tester.runAsync(() => renderRed(0)))!;
    expect(srcOver, closeTo(204, 3));
    expect(overlay, closeTo(89, 3));
    expect(srcOver, greaterThan(overlay + 100));
  });
}
