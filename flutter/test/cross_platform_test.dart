import 'dart:convert';
import 'dart:io';

import 'package:coloros_ui_kit/coloros_ui_kit.dart';
import 'package:flutter/widgets.dart';
import 'package:flutter_test/flutter_test.dart';

/// 与 Compose、桌面共用 spec/fixtures/cross-platform.json，保证四端行为一致（spec 12）。
void main() {
  final data = jsonDecode(File('../spec/fixtures/cross-platform.json').readAsStringSync()) as Map<String, dynamic>;
  List<double> nums(Object? v) => [for (final n in v! as List) (n as num).toDouble()];
  Rect rect(Object? v) {
    final n = nums(v);
    return Rect.fromLTRB(n[0], n[1], n[2], n[3]);
  }

  Iterable<Map<String, dynamic>> cases(String name) => (data[name] as List).cast<Map<String, dynamic>>();

  test('浮层定位', () {
    for (final c in cases('floating')) {
      final size = nums(c['content']);
      final got = coFloatingPlacement(
        anchor: rect(c['anchor']),
        content: Size(size[0], size[1]),
        bounds: rect(c['bounds']),
        side: CoFloatingSide.values.byName(c['side'] as String),
        align: CoFloatingAlign.values.byName(c['align'] as String),
      );
      final want = c['expect'] as Map<String, dynamic>;
      final name = c['name'] as String;
      expect(got.offset.dx, closeTo((want['x'] as num).toDouble(), 0.01), reason: name);
      expect(got.offset.dy, closeTo((want['y'] as num).toDouble(), 0.01), reason: name);
      expect(got.side.name, want['side'], reason: name);
      expect(got.maxHeight, closeTo((want['maxHeight'] as num).toDouble(), 0.01), reason: name);
      expect(got.arrow, closeTo((want['arrow'] as num).toDouble(), 0.01), reason: name);
      expect(got.maxWidth, closeTo((want['maxWidth'] as num).toDouble(), 0.01), reason: name);
      expect(got.hidden, want['hidden'], reason: name);
    }
  });

  test('铰链', () {
    for (final c in cases('hinge')) {
      final m = nums(c['margin']);
      final got = coFloatingBounds(rect(c['window']), rect(c['anchor']), EdgeInsets.fromLTRB(m[0], m[1], m[2], m[3]), hinge: c['hinge'] == null ? null : rect(c['hinge']));
      expect(got, rect(c['expect']), reason: c['name'] as String);
    }
  });

  test('轻提示堆叠', () {
    for (final c in cases('toastStack')) {
      final got = coToastSlots(nums(c['heights']), expanded: c['expanded'] as bool);
      final want = c['expect'] as List;
      for (var i = 0; i < got.length; i++) {
        final w = nums(want[i]);
        expect(got[i].offset, closeTo(w[0], 0.01), reason: '${c['name']} $i');
        expect(got[i].scale, closeTo(w[1], 0.001), reason: '${c['name']} $i');
        expect(got[i].alpha, closeTo(w[2], 0.001), reason: '${c['name']} $i');
      }
    }
  });

  test('轻提示滑动关闭', () {
    for (final c in cases('toastDismiss')) {
      expect(coToastDismisses((c['offset'] as num).toDouble(), (c['velocity'] as num).toDouble()), c['expect'], reason: '$c');
    }
  });

  test('自动滚动', () {
    for (final c in cases('autoScroll')) {
      expect(coAutoScrollSpeed((c['position'] as num).toDouble(), (c['extent'] as num).toDouble()), closeTo((c['expect'] as num).toDouble(), 0.01), reason: '$c');
    }
  });

  test('拖拽插入位置', () {
    for (final c in cases('reorder')) {
      expect(coReorderTarget(nums(c['heights']), c['from'] as int, (c['offset'] as num).toDouble()), c['expect'], reason: c['name'] as String);
    }
  });

  test('窗口分级', () {
    expect(coWindowClass(390), CoWindowClass.compact);
    expect(coWindowClass(820), CoWindowClass.medium);
    expect(coWindowClass(1180), CoWindowClass.expanded);
    expect(coWindowClass(1920), CoWindowClass.wide);
  });
}
