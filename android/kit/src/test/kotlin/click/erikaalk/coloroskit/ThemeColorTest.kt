package click.erikaalk.coloroskit

import java.io.File
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题色只有一个入口 [coThemeColor]。组件直接读 `CoTokens.Color.primary*` 不会报错，
 * 只会在橙色主题的应用里悄悄画出一块蓝——所以按源码扫一遍。
 */
class ThemeColorTest {
    @Test
    fun readableColorsAreOptIn() {
        val orange = CoThemeColor.Orange
        assertEquals(Color.White, orange.onPrimary.light)
        assertEquals(Color(0xFFEB6E00), orange.primaryText.light)
        assertEquals(Color(0xE6000000), orange.readable().onPrimary.light)
        assertEquals(Color(0xFFDF6800), orange.readable().primaryText.light)
        for (theme in CoThemeColor.Singles) {
            assertEquals(theme.primary.light, theme.primaryText.light)
            assertEquals(theme.primary.dark, theme.primaryText.dark)
            assertEquals(Color.White, theme.onPrimary.dark)
        }
    }

    @Test
    fun componentsReadThemeColorThroughCoThemeColor() {
        val direct = Regex("""(CoTokens\.Color|\bc)\.(primary|primaryText|primaryContainer|primaryDisabled|focus|focusOutline)\b""")
        val offenders = File("src/main/kotlin").walk()
            .filter { it.extension == "kt" && it.name != "CoTokens.kt" && it.name != "CoTheme.kt" }
            .flatMap { f -> f.readLines().withIndex().filter { direct.containsMatchIn(it.value) }.map { "${f.name}:${it.index + 1}" } }
            .toList()
        assertTrue("这些地方绕过了主题色：$offenders", offenders.isEmpty())
    }
}
