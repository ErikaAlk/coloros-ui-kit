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
        Column(Modifier.horizontalScroll(rememberScrollState()).width(width).padding(horizontal = t.paddingH)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.graphicsLayer { alpha = buttonAlpha }.then(if (choosingYear) Modifier.clearAndSetSemantics {} else Modifier)) {
                    CoButton("上个月", { onMonthChange(month.minusMonths(1)) }, enabled = enabled && !choosingYear && month > firstMonth,
                        size = CoButtonSize.Small, type = CoButtonType.Secondary)
                }
                Row(Modifier.weight(1f).clickable(enabled = enabled, role = Role.Button) { choosingYear = !choosingYear }
                    .semantics { stateDescription = if (choosingYear) "选择年份" else "选择月份" },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    BasicText("${month.year}年${month.monthValue}月", Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontSize = t.titleSize, color = if (enabled) CoTokens.Color.label1.current else CoTokens.Color.label3.current))
                    Box(Modifier.clearAndSetSemantics {}) { CoExpandArrow(choosingYear) }
                }
                Box(Modifier.graphicsLayer { alpha = buttonAlpha }.then(if (choosingYear) Modifier.clearAndSetSemantics {} else Modifier)) {
                    CoButton("下个月", { onMonthChange(month.plusMonths(1)) }, enabled = enabled && !choosingYear && month < lastMonth,
                        size = CoButtonSize.Small, type = CoButtonType.Secondary)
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
            color = when { !enabled || !inMonth -> c.label3.current; selected -> c.onPrimary.current; day == today -> primary; else -> c.label1.current }))
    }
}
