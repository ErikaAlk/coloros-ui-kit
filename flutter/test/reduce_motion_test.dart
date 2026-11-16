import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter_test/flutter_test.dart';

// 系统「移除动画」时弹簧直接到位（research/candidates/001），与 Compose 按 ANIMATOR_DURATION_SCALE 缩放到 0 的行为一致。
void main() {
  tearDown(() => CoMotion.debugReduced = null);

  test('移除动画时 animateTo 立即到达目标', () {
    CoMotion.debugReduced = true;
    final s = CoSprings(const TestVSync());
    final v = s.add(0);
    v.animateTo(1, CoTokens.motion.spatial.medium);
    expect(v.value, 1);
    expect(v.velocity, 0);
    s.dispose();
  });

  test('正常时 animateTo 只改目标，值逐帧走', () {
    CoMotion.debugReduced = false;
    final s = CoSprings(const TestVSync());
    final v = s.add(0);
    v.animateTo(1, CoTokens.motion.spatial.medium);
    expect(v.value, 0);
    expect(v.target, 1);
    s.dispose();
  });

  testWidgets('默认读系统设置', (tester) async {
    tester.platformDispatcher.accessibilityFeaturesTestValue = const FakeAccessibilityFeatures(disableAnimations: true);
    addTearDown(tester.platformDispatcher.clearAccessibilityFeaturesTestValue);
    expect(CoMotion.reduced, isTrue);
  });
}
