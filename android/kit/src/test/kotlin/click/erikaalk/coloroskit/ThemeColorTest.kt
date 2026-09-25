package click.erikaalk.coloroskit

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 主题色只有一个入口 [coThemeColor]。组件直接读 `CoTokens.Color.primary*` 不会报错，
 * 只会在橙色主题的应用里悄悄画出一块蓝——所以按源码扫一遍。
 */
class ThemeColorTest {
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
