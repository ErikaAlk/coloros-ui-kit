package click.erikaalk.coloroskit.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.tokens.CoTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import java.util.Locale

/** COUI 日历：标题切换月历与年月日滚轮；月份可横向翻页。日期与显示月份由调用方保存。 */
@Composable
fun CoCalendarPicker(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    month: YearMonth,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate = LocalDate.of(CoTokens.DateTimePicker.yearMin, 1, 1),
    max: LocalDate = LocalDate.of(CoTokens.DateTimePicker.yearMax, 12, 31),
    today: LocalDate = LocalDate.now(),
    firstDayOfWeek: DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek,
    locale: Locale = Locale.getDefault(),
    enabled: Boolean = true,
) {
    require(!min.isAfter(max) && !date.isBefore(min) && !date.isAfter(max))
    val firstMonth = YearMonth.from(min)
    val lastMonth = YearMonth.from(max)
    require(month in firstMonth..lastMonth)
    val t = CoTokens.Calendar
    var choosingYear by remember { mutableStateOf(false) }
    val buttonAlpha by animateFloatAsState(if (choosingYear) 0f else 1f,
        tween(if (choosingYear) t.selectionExit else t.selectionEnter,
            easing = if (choosingYear) t.selectionExitEase.easing else t.selectionEase.easing), label = "calendar-navigation")
    BoxWithConstraints(modifier) {
        val width = maxWidth.coerceIn(t.minWidth, t.maxWidth)
        Column(Modifier.horizontalScroll(rememberScrollState()).width(width).padding(horizontal = t.paddingH, vertical = t.marginV)) {
            // 标题栏（coui_calendar_picker_header_material）：高 32dp，两端 24dp chevron 图标键，中间 16sp 标题 + 16dp 实心三角
            Row(Modifier.fillMaxWidth().height(t.headerHeight).padding(horizontal = t.headerInsetH), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.graphicsLayer { alpha = buttonAlpha }.then(if (choosingYear) Modifier.clearAndSetSemantics {} else Modifier)) {
                    CalendarNav("上个月", next = false, enabled = enabled && !choosingYear && month > firstMonth) { onMonthChange(month.minusMonths(1)) }
                }
                val arrow by animateFloatAsState(if (choosingYear) 180f else 0f, CoTokens.ExpandArrow.ease.tween(CoTokens.ExpandArrow.duration), label = "calendar-title")
                Row(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null, enabled = enabled, role = Role.Button) { choosingYear = !choosingYear }
                    .clearAndSetSemantics {
                        contentDescription = "${month.year}年${month.monthValue}月"
                        stateDescription = if (choosingYear) "正在选择年月" else "点按选择年月"
                        role = Role.Button
                    },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    BasicText("${month.year}年${month.monthValue}月", Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontSize = t.titleSize, fontWeight = FontWeight.Medium, color = if (enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current))
                    val tri = CoTokens.Color.label2.current
                    androidx.compose.foundation.Canvas(Modifier.size(t.titleIconSize).graphicsLayer { rotationZ = arrow }) {
                        val k = size.width / 16f
                        drawPath(androidx.compose.ui.graphics.Path().apply {
                            moveTo(4.1f * k, 5.5f * k); lineTo(11.9f * k, 5.5f * k)
                            quadraticTo(12.5f * k, 5.5f * k, 12.5f * k, 6.1f * k); quadraticTo(12.5f * k, 6.35f * k, 12.37f * k, 6.48f * k)
                            lineTo(8.58f * k, 11.22f * k); quadraticTo(8f * k, 11.7f * k, 7.47f * k, 11.22f * k)
                            lineTo(3.63f * k, 6.48f * k); quadraticTo(3.4f * k, 5.9f * k, 3.72f * k, 5.63f * k); quadraticTo(3.9f * k, 5.5f * k, 4.1f * k, 5.5f * k)
                            close()
                        }, tri)
                    }
                }
                Box(Modifier.graphicsLayer { alpha = buttonAlpha }.then(if (choosingYear) Modifier.clearAndSetSemantics {} else Modifier)) {
                    CalendarNav("下个月", next = true, enabled = enabled && !choosingYear && month < lastMonth) { onMonthChange(month.plusMonths(1)) }
                }
            }
            Box(Modifier.fillMaxWidth().height(t.weekHeight + t.dayHeight * 6), contentAlignment = Alignment.Center) {
                if (choosingYear) {
                    CoDatePicker(date, {
                        onDateChange(it)
                        if (YearMonth.from(it) != month) onMonthChange(YearMonth.from(it))
                    }, min = min, max = max, locale = locale, enabled = enabled)
                } else {
                    key(firstMonth, lastMonth) {
                        val index = ChronoUnit.MONTHS.between(firstMonth, month).toInt()
                        val pager = rememberPagerState(initialPage = index) { ChronoUnit.MONTHS.between(firstMonth, lastMonth).toInt() + 1 }
                        val currentIndex by rememberUpdatedState(index)
                        val changed by rememberUpdatedState(onMonthChange)
                        LaunchedEffect(index) {
                            if (pager.settledPage != index) pager.animateScrollToPage(index, animationSpec = tween(t.pageDuration, easing = t.pageEase.easing))
                        }
                        LaunchedEffect(pager) {
                            snapshotFlow { pager.settledPage }.collect { page -> if (page != currentIndex) changed(firstMonth.plusMonths(page.toLong())) }
                        }
                        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = enabled,
                            flingBehavior = PagerDefaults.flingBehavior(pager, snapAnimationSpec = tween(t.pageDuration, easing = t.pageEase.easing)),
                            key = { firstMonth.plusMonths(it.toLong()) }) { page ->
                            CalendarMonth(firstMonth.plusMonths(page.toLong()), date, onDateChange, min, max, today, firstDayOfWeek, locale, enabled)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarMonth(month: YearMonth, date: LocalDate, changed: (LocalDate) -> Unit, min: LocalDate, max: LocalDate,
    today: LocalDate, firstDay: DayOfWeek, locale: Locale, enabled: Boolean) {
    val t = CoTokens.Calendar
    val offset = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    val start = month.atDay(1).minusDays(offset.toLong())
    val labelFormat = remember(locale) { DateTimeFormatter.ofPattern("yyyy年M月d日", locale) }
    Column {
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { i ->
                Box(Modifier.weight(1f).height(t.weekHeight), contentAlignment = Alignment.Center) {
                    BasicText(firstDay.plus(i.toLong()).getDisplayName(DateTextStyle.NARROW, locale),
                        style = TextStyle(fontSize = t.textSize, color = CoTokens.Color.label2.current, fontWeight = FontWeight.Bold))
                }
            }
        }
        repeat(6) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val day = start.plusDays((row * 7 + col).toLong())
                    key(day) { CalendarDay(day, date, today, YearMonth.from(day) == month, enabled && day in min..max,
                        day.format(labelFormat), Modifier.weight(1f)) { changed(day) } }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(day: LocalDate, date: LocalDate, today: LocalDate, inMonth: Boolean, enabled: Boolean,
    label: String, modifier: Modifier, onClick: () -> Unit) {
    val t = CoTokens.Calendar
    val c = CoTokens.Color
    val primary = coThemeColor.primary.current
    val selected = inMonth && day == date
    val alpha by animateFloatAsState(if (selected) 1f else 0f,
        tween(if (selected) t.selectionEnter else t.selectionExit, easing = if (selected) t.selectionEase.easing else t.selectionExitEase.easing), label = "calendar-selection")
    Box(modifier.height(t.dayHeight).selectable(selected, remember { MutableInteractionSource() }, indication = null,
        enabled = enabled && inMonth, role = Role.Button, onClick = onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(t.selectionDiameter).graphicsLayer {
            this.alpha = alpha
            val scale = if (selected) t.selectionScaleFrom + (1f - t.selectionScaleFrom) * alpha else 1f
            scaleX = scale; scaleY = scale
        }.background(primary, CircleShape))
        if (inMonth && day == today && !selected) Box(Modifier.size(t.selectionDiameter).border(t.todayStroke, primary, CircleShape))
        BasicText(day.dayOfMonth.toString(), Modifier.clearAndSetSemantics {}, style = TextStyle(fontSize = t.textSize,
            color = when { !enabled || !inMonth -> c.label3.current; selected -> coThemeColor.onPrimary.current; day == today -> primary; else -> c.label1.current }))
    }
}

/** 上 / 下个月图标键：coui_ic_chevron_start/end（24dp、描边 1.4dp），32dp 点按区，按压画半径 24dp 的圆（coui_canlendar_menu_bg）。RTL 自动镜像。 */
@Composable
private fun CalendarNav(label: String, next: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val t = CoTokens.Calendar
    val interaction = remember { MutableInteractionSource() }
    val color = if (enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    Box(Modifier.size(t.navSize).clickable(interaction, null, enabled = enabled, role = Role.Button, onClick = onClick)
        .clearAndSetSemantics { contentDescription = label; role = Role.Button; if (!enabled) disabled() }, contentAlignment = Alignment.Center) {
        click.erikaalk.coloroskit.material.CoPressMask(interaction, CircleShape, CoTokens.List.pressMask, CoTokens.List.pressMaskMinProgress, Modifier.requiredSize(t.navPressRadius * 2))
        androidx.compose.foundation.Canvas(Modifier.size(t.navIcon).graphicsLayer { scaleX = if (next != rtl) -1f else 1f }) {
            val k = size.width / 24f
            drawPath(androidx.compose.ui.graphics.Path().apply {
                moveTo(13.84f * k, 5.636f * k); lineTo(7.976f * k, 11.5f * k); quadraticTo(7.634f * k, 12f * k, 7.976f * k, 12.5f * k); lineTo(13.84f * k, 18.364f * k)
            }, color, style = androidx.compose.ui.graphics.drawscope.Stroke(t.navStroke.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}
