package click.erikaalk.coloroskit.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import click.erikaalk.coloroskit.tokens.CoTokens
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 与 Flutter、桌面共用 spec/fixtures/cross-platform.json，保证四端行为一致（spec 12）。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CrossPlatformFixtureTest {
    private val data = JSONObject(File("../../spec/fixtures/cross-platform.json").readText())
    private val f = CoTokens.Floating

    private fun JSONArray.floats() = (0 until length()).map { getDouble(it).toFloat() }
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.rect() = floats().let { Rect(it[0], it[1], it[2], it[3]) }

    @Test
    fun floating() = data.getJSONArray("floating").objects().forEach { case ->
        val name = case.getString("name")
        val size = case.getJSONArray("content").floats()
        val got = coFloatingPlacement(
            case.getJSONArray("anchor").rect(), Size(size[0], size[1]), case.getJSONArray("bounds").rect(),
            CoFloatingSide.valueOf(case.getString("side").replaceFirstChar { it.uppercase() }),
            CoFloatingAlign.valueOf(case.getString("align").replaceFirstChar { it.uppercase() }),
            f.gap.value, f.keepOverlap.value, f.arrowPadding.value, CoTokens.ToolTip.arrowWidth.value / 2,
        )
        val want = case.getJSONObject("expect")
        assertEquals(name, want.getDouble("x").toFloat(), got.x, 0.01f)
        assertEquals(name, want.getDouble("y").toFloat(), got.y, 0.01f)
        assertEquals(name, want.getString("side"), got.side.name.lowercase())
        assertEquals(name, want.getDouble("maxHeight").toFloat(), got.maxHeight, 0.01f)
        assertEquals(name, want.getDouble("arrow").toFloat(), got.arrow, 0.01f)
        assertEquals(name, want.getDouble("maxWidth").toFloat(), got.maxWidth, 0.01f)
        assertEquals(name, want.getBoolean("hidden"), got.hidden)
    }

    @Test
    fun hinge() = data.getJSONArray("hinge").objects().forEach { case ->
        val m = case.getJSONArray("margin").floats()
        val hinge = if (case.isNull("hinge")) null else case.getJSONArray("hinge").rect()
        val got = coFloatingBounds(case.getJSONArray("window").rect(), case.getJSONArray("anchor").rect(), m[0], m[1], m[2], m[3], hinge, f.hingeGap.value)
        assertEquals(case.getString("name"), case.getJSONArray("expect").rect(), got)
    }

    @Test
    fun toastStack() = data.getJSONArray("toastStack").objects().forEach { case ->
        val t = CoTokens.Toast
        val got = coToastSlots(case.getJSONArray("heights").floats(), case.getBoolean("expanded"), t.visible, t.gap.value, t.peek.value, t.scaleStep)
        val want = case.getJSONArray("expect")
        got.forEachIndexed { i, slot ->
            val w = want.getJSONArray(i).floats()
            assertEquals(case.getString("name"), w[0], slot.offset, 0.01f)
            assertEquals(case.getString("name"), w[1], slot.scale, 0.001f)
            assertEquals(case.getString("name"), w[2], slot.alpha, 0.001f)
        }
    }

    @Test
    fun toastDismiss() = data.getJSONArray("toastDismiss").objects().forEach {
        assertEquals(it.toString(), it.getBoolean("expect"), coToastDismisses(it.getDouble("offset").toFloat(), it.getDouble("velocity").toFloat()))
    }

    @Test
    fun autoScroll() = data.getJSONArray("autoScroll").objects().forEach {
        assertEquals(it.toString(), it.getDouble("expect").toFloat(), coAutoScrollSpeed(it.getDouble("position").toFloat(), it.getDouble("extent").toFloat()), 0.01f)
    }

    @Test
    fun reorder() = data.getJSONArray("reorder").objects().forEach {
        assertEquals(it.getString("name"), it.getInt("expect"), coReorderTarget(it.getJSONArray("heights").floats(), it.getInt("from"), it.getDouble("offset").toFloat()))
    }
}
