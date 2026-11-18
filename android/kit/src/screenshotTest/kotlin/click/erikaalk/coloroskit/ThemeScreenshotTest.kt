package click.erikaalk.coloroskit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import click.erikaalk.coloroskit.components.CoCheckBox
import click.erikaalk.coloroskit.components.CoChip
import click.erikaalk.coloroskit.tokens.CoTokens
import com.android.tools.screenshot.PreviewTest

@PreviewTest
@Preview(name = "亮色", widthDp = 360, heightDp = 520)
@Composable
fun SingleThemesLight() = SingleThemes(false)

@PreviewTest
@Preview(name = "暗色", widthDp = 360, heightDp = 520)
@Composable
fun SingleThemesDark() = SingleThemes(true)

@Composable
private fun SingleThemes(dark: Boolean) {
    Column(
        Modifier.background(CoTokens.Color.bg.of(dark)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CoThemeColor.Singles.forEachIndexed { index, theme ->
            CoTheme(dark = dark, themeColor = theme) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CoCheckBox(checked = true, onCheckedChange = null)
                    CoChip(text = "主题 ${index + 1}", selected = true, onClick = {})
                    CoChip(text = "未选择", selected = false, onClick = {})
                }
            }
        }
    }
}
