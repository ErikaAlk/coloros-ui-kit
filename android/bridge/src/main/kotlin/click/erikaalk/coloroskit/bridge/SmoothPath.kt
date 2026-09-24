package click.erikaalk.coloroskit.bridge

import android.graphics.Path
import android.graphics.RectF
import android.util.Log
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * ColorOS 17 的平滑圆角（G2 连续曲率）路径：com.oplus.graphics.OplusPathAdapter(path, NEW_PATH_SMOOTH)
 * 内部调 Path 的 addSmoothRoundRect16。不可用时返回 null，调用方退回普通圆角。
 */
object SmoothPath {
    private class Api(val ctor: Constructor<*>, val uniform: Method, val radii: Method)

    private val api: Api? by lazy {
        if (!MaterialState.atLeast(37, 1)) return@lazy null
        try {
            val c = Class.forName("com.oplus.graphics.OplusPathAdapter")
            val f = java.lang.Float.TYPE
            Api(
                c.getConstructor(Path::class.java, Integer.TYPE),
                c.getMethod("addSmoothRoundRect", f, f, f, f, f, f, f, Path.Direction::class.java),
                c.getMethod("addSmoothRoundRect", RectF::class.java, FloatArray::class.java, Path.Direction::class.java, f),
            )
        } catch (t: Throwable) {
            Log.w("CoSmoothPath", "unavailable: $t"); null
        }
    }

    val available: Boolean get() = api != null

    /** 返回 (0,0,w,h) 的平滑圆角矩形。半径 ≥ 短边一半时系统按全圆处理，调用方应传权重 1.0。 */
    fun roundRect(w: Float, h: Float, radius: Float, weight: Float): Path? {
        val a = api ?: return null
        return try {
            Path().also { a.uniform.invoke(a.ctor.newInstance(it, 1), 0f, 0f, w, h, radius, radius, weight, Path.Direction.CW) }
        } catch (t: Throwable) {
            Log.w("CoSmoothPath", "failed: ${t.cause ?: t}"); null
        }
    }

    /** 四角分别设圆角：左上、右上、右下、左下。 */
    fun roundRect(w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float, weight: Float): Path? {
        val a = api ?: return null
        return try {
            Path().also { a.radii.invoke(a.ctor.newInstance(it, 1), RectF(0f, 0f, w, h), floatArrayOf(tl, tl, tr, tr, br, br, bl, bl), Path.Direction.CW, weight) }
        } catch (t: Throwable) {
            Log.w("CoSmoothPath", "failed: ${t.cause ?: t}"); null
        }
    }
}
