package click.erikaalk.coloroskit.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import click.erikaalk.coloroskit.tokens.CoTokens
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val T = CoTokens.DateTimePicker
private val P = CoTokens.Picker

/**
 * 组合选择器的外框：各列关掉自己的线，由这里画中心 ±24dp 两条通栏线，左右缩进 16dp（[inset] 为 false 时不缩进，12 小时制时间选择器）。
 * 外框占满可用宽度（COUIDatePicker / COUITimePicker 都是 match_parent），各列作为一组水平居中；调用方可以用 modifier 给定宽度。
 */
@Composable
private fun PickerFrame(modifier: Modifier, inset: Boolean = true, content: @Composable () -> Unit) {
    val line = P.line.current
    Box(
        modifier.fillMaxWidth().height(P.rowHeight * P.rows).drawBehind {
            val cy = size.height / 2
            val band = P.bandHalf.toPx()
            val i = if (inset) P.lineInset.toPx() else 0f
            drawLine(line, Offset(i, cy - band), Offset(size.width - i, cy - band), 1f)
            drawLine(line, Offset(i, cy + band), Offset(size.width - i, cy + band), 1f)
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * 日期选择器（COUIDatePicker，spec 05 §8）：年 96dp、月 96dp、日 62dp 三列，高 135dp；列顺序按当前语言的 "yyyyMMMMdd" 最佳格式排列。
 * 月、日在边界年份不循环（月份始终在 1–12 内循环，范围收窄到边界年份时改为不循环）。月份变短时日期自动收到当月最后一天。
 * [min] / [max] 默认 1900-01-01 … 2100-12-31。
 */
@Composable
fun CoDatePicker(
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate = LocalDate.of(T.yearMin, 1, 1),
    max: LocalDate = LocalDate.of(T.yearMax, 12, 31),
    locale: Locale = Locale.getDefault(),
    enabled: Boolean = true,
) {
    val d = date.coerceIn(min, max)
    LaunchedEffect(date, min, max) { if (d != date) onDateChange(d) }
    val monthRange = (if (d.year == min.year) min.monthValue else 1)..(if (d.year == max.year) max.monthValue else 12)
    val dayRange = (if (d.year == min.year && d.monthValue == min.monthValue) min.dayOfMonth else 1)..
        (if (d.year == max.year && d.monthValue == max.monthValue) max.dayOfMonth else d.lengthOfMonth())
    fun emit(y: Int, m: Int, day: Int) {
        val base = LocalDate.of(y, m, 1)
        onDateChange(base.withDayOfMonth(day.coerceIn(1, base.lengthOfMonth())).coerceIn(min, max))
    }
    val order = remember(locale) { dateOrder(locale) }
    val monthNames = remember(locale) { (1..12).map { java.time.Month.of(it).getDisplayName(TextStyle.SHORT, locale) } }
    PickerFrame(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            order.forEach { col ->
                when (col) {
                    'y' -> CoNumberPicker(d.year, { emit(it, d.monthValue, d.dayOfMonth) }, min.year..max.year, Modifier.width(T.yearWidth),
                        format = { yearLabel(it, locale) }, showDivider = false, enabled = enabled)
                    'M' -> CoNumberPicker(d.monthValue, { emit(d.year, it, d.dayOfMonth) }, monthRange, Modifier.width(T.monthWidth),
                        wrap = monthRange == 1..12, format = { monthNames[it - 1] }, showDivider = false, enabled = enabled)
                    else -> CoNumberPicker(d.dayOfMonth, { emit(d.year, d.monthValue, it) }, dayRange, Modifier.width(T.dayWidth),
                        wrap = dayRange.first == 1 && dayRange.last == d.lengthOfMonth(), format = { dayLabel(it, locale) }, showDivider = false, enabled = enabled)
                }
            }
        }
    }
}

/**
 * 时间选择器（COUITimePicker 的时、分部分）：时、分各 62dp，12 小时制时多一列上 / 下午 62dp 且分割线不缩进；24 小时制两位补零。
 * 布局固定 LTR（与 COUI 一致）。[minuteStep] 传 5 就是每 5 分钟一格（MINUTES_STEP）。[is24Hour] 默认跟随系统设置。
 */
@Composable
fun CoTimePicker(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    minuteStep: Int = 1,
    locale: Locale = Locale.getDefault(),
) {
    PickerFrame(modifier, inset = is24Hour) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) { TimeColumns(time, onTimeChange, is24Hour, minuteStep, locale) }
        }
    }
}

/**
 * 日期 + 时间选择器（COUITimePicker 完整形态）：日期列 150dp 显示"M月d日 周几"、当天显示"今天"，后接时、分（与可选上 / 下午）。
 * 日期列范围是 [min]–[max] 的天数，默认前后各一年。
 */
@Composable
fun CoDateTimePicker(
    value: LocalDateTime,
    onValueChange: (LocalDateTime) -> Unit,
    modifier: Modifier = Modifier,
    min: LocalDate = LocalDate.now().minusYears(1),
    max: LocalDate = LocalDate.now().plusYears(1),
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    minuteStep: Int = 1,
    todayLabel: String = "今天",
    locale: Locale = Locale.getDefault(),
) {
    val today = remember { LocalDate.now() }
    val days = (max.toEpochDay() - min.toEpochDay()).toInt()
    val fmt = remember(locale) { DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMdE"), locale) }
    val dayIndex = (value.toLocalDate().toEpochDay() - min.toEpochDay()).toInt().coerceIn(0, days)
    PickerFrame(modifier, inset = is24Hour) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CoNumberPicker(dayIndex, { onValueChange(LocalDateTime.of(min.plusDays(it.toLong()), value.toLocalTime())) }, 0..days, Modifier.width(T.dateWidth),
                    format = { i -> min.plusDays(i.toLong()).let { if (it == today) todayLabel else it.format(fmt) } }, showDivider = false)
                TimeColumns(value.toLocalTime(), { onValueChange(LocalDateTime.of(value.toLocalDate(), it)) }, is24Hour, minuteStep, locale)
            }
        }
    }
}

@Composable
private fun TimeColumns(time: LocalTime, onTimeChange: (LocalTime) -> Unit, is24Hour: Boolean, minuteStep: Int, locale: Locale) {
    val step = minuteStep.coerceIn(1, 30)
    val slot = time.minute / step
    if (!is24Hour) {
        val pm = time.hour >= 12
        val labels = remember(locale) { java.text.DateFormatSymbols.getInstance(locale).amPmStrings }
        CoNumberPicker(if (pm) 1 else 0, { onTimeChange(time.withHour(time.hour % 12 + it * 12)) }, 0..1, Modifier.width(T.ampmWidth),
            format = { labels[it] }, showDivider = false)
        CoNumberPicker((time.hour + 11) % 12 + 1, { onTimeChange(time.withHour(it % 12 + if (pm) 12 else 0)) }, 1..12, Modifier.width(T.hourWidth),
            wrap = true, showDivider = false)
    } else {
        CoNumberPicker(time.hour, { onTimeChange(time.withHour(it)) }, 0..23, Modifier.width(T.hourWidth), wrap = true,
            format = { "%02d".format(it) }, showDivider = false)
    }
    CoNumberPicker(slot, { onTimeChange(time.withMinute(it * step)) }, 0..(59 / step), Modifier.width(T.minuteWidth), wrap = true,
        format = { "%02d".format(it * step) }, showDivider = false)
}

/** 按 "yyyyMMMMdd" 的最佳格式定列序（COUIDatePicker），返回 'y' 'M' 'd' 的顺序。 */
internal fun dateOrder(locale: Locale): List<Char> {
    val pattern = DateFormat.getBestDateTimePattern(locale, "yyyyMMMMdd")
    val seen = LinkedHashSet<Char>()
    var quoted = false
    for (ch in pattern) {
        if (ch == '\'') quoted = !quoted
        else if (!quoted && (ch == 'y' || ch == 'M' || ch == 'L' || ch == 'd')) seen += if (ch == 'L') 'M' else ch
    }
    return if (seen.size == 3) seen.toList() else listOf('y', 'M', 'd')
}

private fun yearLabel(y: Int, locale: Locale) = when (locale.language) { "zh", "ja" -> "${y}年"; "ko" -> "${y}년"; else -> "$y" }
private fun dayLabel(d: Int, locale: Locale) = when (locale.language) { "zh", "ja" -> "${d}日"; "ko" -> "${d}일"; else -> "$d" }

/** COUITimeLimitPicker：时分列各 76dp，独立标签与滚轮单位分别开关；停止后播报组合时刻。 */
@Composable
fun CoTimeLimitPicker(
    time: LocalTime,
    onTimeChange: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
    locale: Locale = Locale.getDefault(),
    showLabels: Boolean = false,
    showUnits: Boolean = false,
    enabled: Boolean = true,
    hourLabel: String = "小时",
    minuteLabel: String = "分钟",
    hourUnit: String = "时",
    minuteUnit: String = "分",
) {
    val t = CoTokens.TimeLimitPicker
    val width = t.columnWidth
    val view = LocalView.current
    val density = LocalDensity.current
    val labels = remember(locale) { java.text.DateFormatSymbols.getInstance(locale).amPmStrings }
    fun utterance(value: LocalTime): String = buildString {
        if (!is24Hour) append(labels[value.hour / 12]).append("，")
        append(if (is24Hour) "%02d".format(locale, value.hour) else (value.hour + 11) % 12 + 1).append(hourUnit)
        append("，").append("%02d".format(locale, value.minute)).append(minuteUnit)
    }
    fun stopped(value: LocalTime) { view.announceForAccessibility(utterance(value)) }
    val labelStyle = androidx.compose.ui.text.TextStyle(fontSize = with(density) { t.unitSize.toSp() },
        color = if (enabled) P.selectedColor.current else CoTokens.Color.label3.current)
    val amPmFirst = remember(locale) { DateFormat.getBestDateTimePattern(locale, "hm").startsWith("a") }
    val amPm: @Composable () -> Unit = {
        CoNumberPicker(time.hour / 12, { onTimeChange(time.withHour(time.hour % 12 + it * 12)) }, 0..1,
            Modifier.width(T.ampmWidth), format = { labels[it] }, showDivider = false, enabled = enabled, semanticLabel = "上午或下午",
            onScrollStopped = { stopped(time.withHour(time.hour % 12 + it * 12)) })
    }
    PickerFrame(modifier.semantics {
        stateDescription = utterance(time)
        if (!enabled) disabled()
    }) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!is24Hour && amPmFirst) amPm()
                CoNumberPicker(if (is24Hour) time.hour else (time.hour + 11) % 12 + 1,
                    { onTimeChange(time.withHour(if (is24Hour) it else it % 12 + time.hour / 12 * 12)) },
                    if (is24Hour) 0..23 else 1..12, Modifier.width(width), wrap = true,
                    format = { if (is24Hour) "%02d".format(locale, it) else it.toString() }, showDivider = false, enabled = enabled,
                    unitText = if (showUnits) hourUnit else null, semanticLabel = hourLabel,
                    onScrollStopped = { stopped(time.withHour(if (is24Hour) it else it % 12 + time.hour / 12 * 12)) })
                if (showLabels) Box(Modifier.width(t.labelWidth - t.labelOverlap).clearAndSetSemantics {}) {
                    BasicText(hourLabel, Modifier.offset(x = -t.labelOverlap), style = labelStyle.copy(fontWeight = FontWeight.Bold))
                }
                CoNumberPicker(time.minute, { onTimeChange(time.withMinute(it)) }, 0..59, Modifier.width(width), wrap = true,
                    format = { "%02d".format(locale, it) }, showDivider = false, enabled = enabled,
                    unitText = if (showUnits) minuteUnit else null, semanticLabel = minuteLabel,
                    onScrollStopped = { stopped(time.withMinute(it)) })
                if (showLabels) BasicText(minuteLabel, Modifier.padding(start = t.minuteLabelPadding).clearAndSetSemantics {}, style = labelStyle)
                if (!is24Hour && !amPmFirst) amPm()
            }
        }
    }
}

private fun LocalDate.coerceIn(a: LocalDate, b: LocalDate) = if (isBefore(a)) a else if (isAfter(b)) b else this
