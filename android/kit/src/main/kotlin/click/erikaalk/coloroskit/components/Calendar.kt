package click.erikaalk.coloroskit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import click.erikaalk.coloroskit.coThemeColor
import click.erikaalk.coloroskit.material.CoCapsuleShape
import click.erikaalk.coloroskit.tokens.CoTokens
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateTextStyle
import java.time.temporal.WeekFields
import java.util.Locale

/** 受控月历，参数取自 COUIDateMonthView。显示月份、选择日期与日期范围由调用方保存。 */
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
) {
    require(!min.isAfter(max) && !date.isBefore(min) && !date.isAfter(max))
    require(month >= YearMonth.from(min) && month <= YearMonth.from(max))
    val t = CoTokens.Calendar
    val c = CoTokens.Color
    val primary = coThemeColor.primary.current
    val offset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
    val start = month.atDay(1).minusDays(offset.toLong())
    val labelFormat = remember(locale) { DateTimeFormatter.ofPattern("yyyy年M月d日", locale) }
    BoxWithConstraints(modifier) {
    val calendarWidth = maxWidth.coerceIn(t.minWidth, t.maxWidth)
    Column(Modifier.horizontalScroll(rememberScrollState()).width(calendarWidth).padding(horizontal = t.paddingH)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CoButton("上个月", { onMonthChange(month.minusMonths(1)) }, enabled = month > YearMonth.from(min), size = CoButtonSize.Small, type = CoButtonType.Secondary)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                BasicText("${month.year}年${month.monthValue}月", style = TextStyle(fontSize = t.titleSize, color = c.label1.current))
            }
            CoButton("下个月", { onMonthChange(month.plusMonths(1)) }, enabled = month < YearMonth.from(max), size = CoButtonSize.Small, type = CoButtonType.Secondary)
        }
        Row(Modifier.fillMaxWidth()) {
            repeat(7) { i ->
                Box(Modifier.weight(1f).height(t.weekHeight), contentAlignment = Alignment.Center) {
                    BasicText(firstDayOfWeek.plus(i.toLong()).getDisplayName(DateTextStyle.NARROW, locale),
                        style = TextStyle(fontSize = t.textSize, color = c.label2.current, fontWeight = FontWeight.Bold))
                }
            }
        }
        repeat(6) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val day = start.plusDays((row * 7 + col).toLong())
                    val inMonth = YearMonth.from(day) == month
                    val enabled = inMonth && !day.isBefore(min) && !day.isAfter(max)
                    val selected = inMonth && day == date
                    Box(Modifier.weight(1f).height(t.dayHeight)
                        .selectable(selected, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Button,
                            onClick = { onDateChange(day) })
                        .semantics { contentDescription = day.format(labelFormat) }, contentAlignment = Alignment.Center) {
                        Box(Modifier.size(t.selectionDiameter)
                            .background(if (selected) primary else Color.Transparent, CoCapsuleShape)
                            .then(if (inMonth && day == today && !selected) Modifier.border(t.todayStroke, primary, CoCapsuleShape) else Modifier),
                            contentAlignment = Alignment.Center) {
                            BasicText(day.dayOfMonth.toString(), style = TextStyle(fontSize = t.textSize,
                                color = when { selected -> c.onPrimary.current; !enabled -> c.label3.current; day == today -> primary; else -> c.label1.current }))
                        }
                    }
                }
            }
        }
    }
    }
}
