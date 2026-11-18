import 'package:flutter/widgets.dart';

import '../runtime.dart';
import '../theme.dart';
import '../tokens.g.dart';
import 'button.dart';
import 'date_time_picker.dart';
import 'indicator.dart';

DateTime _day(DateTime value) => DateTime(value.year, value.month, value.day);
int _monthIndex(DateTime value) => value.year * 12 + value.month - 1;
DateTime _monthAt(int index) => DateTime(0, index + 1);
bool _sameDay(DateTime a, DateTime b) => a.year == b.year && a.month == b.month && a.day == b.day;

/// COUI 日历：标题切换月历与年月日滚轮；月份可横向翻页。month 仅使用年份和月份。
class CoCalendarPicker extends StatefulWidget {
  CoCalendarPicker({super.key, required this.date, required this.onChanged, required this.month, required this.onMonthChanged,
    DateTime? min, DateTime? max, DateTime? today, this.firstDayOfWeek = DateTime.monday, this.enabled = true})
      : min = min ?? DateTime(CoTokens.dateTimePicker.yearMin, 1, 1), max = max ?? DateTime(CoTokens.dateTimePicker.yearMax, 12, 31), today = today ?? DateTime.now();
  final DateTime date, month, min, max, today;
  final ValueChanged<DateTime> onChanged, onMonthChanged;
  final int firstDayOfWeek;
  final bool enabled;
  @override
  State<CoCalendarPicker> createState() => _CalendarState();
}

class _CalendarState extends State<CoCalendarPicker> {
  late int _page = _monthIndex(widget.month) - _monthIndex(widget.min);
  late PageController _controller = PageController(initialPage: _page);
  bool _choosingYear = false, _syncing = false;
  int _generation = 0;
  final _touches = <int>{};

  void _notifySettledPage() {
    if (!mounted || !_controller.hasClients || _syncing || _touches.isNotEmpty || !widget.enabled) return;
    final current = _controller.page!.round();
    if (current == _page) return;
    _page = current;
    final first = _monthIndex(widget.min);
    if (_monthIndex(widget.month) != first + _page) widget.onMonthChanged(_monthAt(first + _page));
  }

  void _touchEnded(int pointer) {
    _touches.remove(pointer);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted && _controller.hasClients && !_controller.position.isScrollingNotifier.value) _notifySettledPage();
    });
  }

  void _replaceController() {
    _generation++;
    _controller.dispose();
    _page = _monthIndex(widget.month) - _monthIndex(widget.min);
    _controller = PageController(initialPage: _page);
    _syncing = false;
    _touches.clear();
  }

  @override
  void didUpdateWidget(CoCalendarPicker old) {
    super.didUpdateWidget(old);
    final target = _monthIndex(widget.month) - _monthIndex(widget.min);
    if (_monthIndex(widget.min) != _monthIndex(old.min) || _monthIndex(widget.max) != _monthIndex(old.max) || _choosingYear) {
      _replaceController();
    } else if (target != _page) {
      _page = target;
      _syncing = true;
      final generation = ++_generation;
      WidgetsBinding.instance.addPostFrameCallback((_) async {
        if (!mounted || generation != _generation) return;
        if (CoMotion.reduced) {
          _controller.jumpToPage(target);
        } else {
          await _controller.animateToPage(target, duration: CoTokens.calendar.pageDuration, curve: CoTokens.calendar.pageEase.curve);
        }
        if (mounted && generation == _generation) _syncing = false;
      });
    }
  }

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _toggleYear() => setState(() {
    if (_choosingYear) _replaceController();
    _choosingYear = !_choosingYear;
  });

  @override
  Widget build(BuildContext context) {
    final a = _day(widget.min), b = _day(widget.max), value = _day(widget.date), t = CoTokens.calendar, c = CoTokens.color;
    final first = _monthIndex(a), last = _monthIndex(b), month = _monthIndex(widget.month);
    if (a.isAfter(b) || value.isBefore(a) || value.isAfter(b) || widget.firstDayOfWeek < 1 || widget.firstDayOfWeek > 7 || month < first || month > last) {
      throw ArgumentError('日历日期范围无效');
    }
    Widget navigation(String text, bool active, VoidCallback action) => ExcludeSemantics(excluding: _choosingYear,
      child: AnimatedOpacity(opacity: _choosingYear ? 0 : 1, duration: _choosingYear ? t.selectionExit : t.selectionEnter,
        curve: _choosingYear ? t.selectionExitEase.curve : t.selectionEase.curve,
        child: CoButton(text: text, size: CoButtonSize.small, type: CoButtonType.secondary,
          onPressed: widget.enabled && !_choosingYear && active ? action : null)));
    return LayoutBuilder(builder: (context, constraints) => SingleChildScrollView(scrollDirection: Axis.horizontal,
      child: SizedBox(width: constraints.maxWidth.clamp(t.minWidth, t.maxWidth), child: Padding(padding: EdgeInsets.symmetric(horizontal: t.paddingH),
        child: Column(mainAxisSize: MainAxisSize.min, children: [
          Row(children: [
            navigation('上个月', month > first, () => widget.onMonthChanged(_monthAt(month - 1))),
            Expanded(child: Semantics(button: true, enabled: widget.enabled, value: _choosingYear ? '选择年份' : '选择月份',
              child: GestureDetector(onTap: widget.enabled ? _toggleYear : null, behavior: HitTestBehavior.opaque,
                child: Row(mainAxisAlignment: MainAxisAlignment.center, children: [
                  Flexible(child: Text('${widget.month.year}年${widget.month.month}月', maxLines: 1, overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: t.titleSize, color: (widget.enabled ? c.label1 : c.label3).resolve(context)))),
                  ExcludeSemantics(child: CoExpandArrow(expanded: _choosingYear)),
                ])))),
            navigation('下个月', month < last, () => widget.onMonthChanged(_monthAt(month + 1))),
          ]),
          SizedBox(height: t.weekHeight + t.dayHeight * 6, child: _choosingYear
            ? Center(child: CoDatePicker(date: widget.date, min: a, max: b, enabled: widget.enabled, onChanged: (date) {
                widget.onChanged(date);
                if (_monthIndex(date) != month) widget.onMonthChanged(DateTime(date.year, date.month));
              }))
            : Listener(onPointerDown: (event) {
                _touches.add(event.pointer);
                if (_syncing) {
                  _generation++;
                  _syncing = false;
                }
              }, onPointerUp: (event) => _touchEnded(event.pointer), onPointerCancel: (event) => _touchEnded(event.pointer),
              child: NotificationListener<ScrollEndNotification>(onNotification: (notification) {
                if (notification.depth == 0) _notifySettledPage();
                return false;
              }, child: PageView.builder(key: ValueKey('$first:$last'), controller: _controller, itemCount: last - first + 1, pageSnapping: false,
                physics: widget.enabled ? const _CalendarPagePhysics() : const NeverScrollableScrollPhysics(),
                onPageChanged: (page) {
                  if (_syncing || page == _page) return;
                  _page = page;
                  widget.onMonthChanged(_monthAt(first + page));
                },
                itemBuilder: (context, page) => _MonthView(key: ValueKey(first + page), picker: widget, month: _monthAt(first + page), min: a, max: b))))),
        ])))));
  }
}

class _MonthView extends StatelessWidget {
  const _MonthView({super.key, required this.picker, required this.month, required this.min, required this.max});
  final CoCalendarPicker picker;
  final DateTime month, min, max;
  @override
  Widget build(BuildContext context) {
    final t = CoTokens.calendar, c = CoTokens.color;
    final first = DateTime(month.year, month.month), offset = (first.weekday - picker.firstDayOfWeek + 7) % 7;
    const weekLabels = ['一', '二', '三', '四', '五', '六', '日'];
    return Column(children: [
      Row(children: [for (var i = 0; i < 7; i++) Expanded(child: SizedBox(height: t.weekHeight, child: Center(child:
        Text(weekLabels[(picker.firstDayOfWeek - 1 + i) % 7], style: TextStyle(fontSize: t.textSize, color: c.label2.resolve(context), fontWeight: FontWeight.bold)))))]),
      for (var row = 0; row < 6; row++) Row(children: [
        for (var col = 0; col < 7; col++) Expanded(child: _cell(context, DateTime(first.year, first.month, 1 - offset + row * 7 + col))),
      ]),
    ]);
  }
  Widget _cell(BuildContext context, DateTime day) {
    final inMonth = day.month == month.month && day.year == month.year;
    final active = picker.enabled && inMonth && !day.isBefore(min) && !day.isAfter(max);
    return _CalendarDay(key: ValueKey(day), day: day, selected: inMonth && _sameDay(day, picker.date),
      current: inMonth && _sameDay(day, picker.today), active: active, onTap: () => picker.onChanged(day));
  }
}

class _CalendarDay extends StatelessWidget {
  const _CalendarDay({super.key, required this.day, required this.selected, required this.current, required this.active, required this.onTap});
  final DateTime day;
  final bool selected, current, active;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) {
    final t = CoTokens.calendar, c = CoTokens.color, primary = CoThemeColor.of(context).primary.resolve(context);
    return Semantics(button: true, selected: selected, enabled: active, label: '${day.year}年${day.month}月${day.day}日',
      child: GestureDetector(onTap: active ? onTap : null, behavior: HitTestBehavior.opaque,
        child: SizedBox(height: t.dayHeight, child: Center(child: SizedBox.square(dimension: t.selectionDiameter, child: Stack(alignment: Alignment.center, children: [
          TweenAnimationBuilder<double>(tween: Tween(begin: selected ? 1 : 0, end: selected ? 1 : 0),
            duration: CoMotion.reduced ? Duration.zero : selected ? t.selectionEnter : t.selectionExit,
            curve: selected ? t.selectionEase.curve : t.selectionExitEase.curve,
            builder: (_, alpha, _) => Opacity(opacity: alpha, child: Transform.scale(scale: selected ? t.selectionScaleFrom + (1 - t.selectionScaleFrom) * alpha : 1,
              child: DecoratedBox(decoration: BoxDecoration(color: primary, shape: BoxShape.circle), child: const SizedBox.expand())))),
          if (current && !selected) DecoratedBox(decoration: BoxDecoration(shape: BoxShape.circle, border: Border.all(color: primary, width: t.todayStroke)), child: const SizedBox.expand()),
          ExcludeSemantics(child: Text('${day.day}', style: TextStyle(fontSize: t.textSize,
            color: !active ? c.label3.resolve(context) : selected ? c.onPrimary.resolve(context) : current ? primary : c.label1.resolve(context)))),
        ]))))));
  }
}

class _CalendarPagePhysics extends PageScrollPhysics {
  const _CalendarPagePhysics({super.parent});
  @override
  _CalendarPagePhysics applyTo(ScrollPhysics? ancestor) => _CalendarPagePhysics(parent: buildParent(ancestor));
  @override
  Simulation? createBallisticSimulation(ScrollMetrics position, double velocity) {
    if (position.outOfRange) return super.createBallisticSimulation(position, velocity);
    final metrics = position as PageMetrics;
    final tolerance = toleranceFor(position);
    var page = metrics.page!;
    if (velocity < -tolerance.velocity) page -= 0.5;
    if (velocity > tolerance.velocity) page += 0.5;
    final target = (page.round() * position.viewportDimension).clamp(position.minScrollExtent, position.maxScrollExtent);
    if ((target - position.pixels).abs() < tolerance.distance) return null;
    return _CalendarPageSimulation(position.pixels, target, tolerance);
  }
}

class _CalendarPageSimulation extends Simulation {
  _CalendarPageSimulation(this.from, this.to, Tolerance tolerance) : super(tolerance: tolerance);
  final double from, to;
  double get duration => CoMotion.reduced ? 0 : CoTokens.calendar.pageDuration.inMicroseconds / Duration.microsecondsPerSecond;
  @override
  double x(double time) => duration == 0 ? to : from + (to - from) * CoTokens.calendar.pageEase.curve.transform((time / duration).clamp(0.0, 1.0));
  @override
  double dx(double time) {
    if (duration == 0 || time >= duration) return 0;
    final before = (time - tolerance.time).clamp(0.0, duration), after = (time + tolerance.time).clamp(0.0, duration);
    return (x(after) - x(before)) / (after - before);
  }
  @override
  bool isDone(double time) => time >= duration;
}
