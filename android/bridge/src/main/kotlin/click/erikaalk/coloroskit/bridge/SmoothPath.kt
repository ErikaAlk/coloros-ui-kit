package click.erikaalk.coloroskit.bridge

import android.graphics.Path
import android.util.Log
import java.lang.reflect.Constructor
import java.lang.reflect.Method

/**
 * ColorOS 17 的平滑圆角（G2 连续曲率）路径：com.oplus.graphics.OplusPathAdapter(path, NEW_PATH_SMOOTH)
 * 内部调 Path 的 addSmoothRoundRect16。不可用时返回 null，调用方退回普通圆角。
 */
object SmoothPath {
    private val api: Pair<Constructor<*>, Method>? by lazy {
        if (!MaterialState.atLeast(37, 1)) return@lazy null
        try {
            val c = Class.forName("com.oplus.graphics.OplusPathAdapter")
            val f = java.lang.Float.TYPE
            c.getConstructor(Path::class.java, Integer.TYPE) to
                c.getMethod("addSmoothRoundRect", f, f, f, f, f, f, f, Path.Direction::class.java)
        } catch (t: Throwable) {
            Log.w("CoSmoothPath", "unavailable: $t"); null
        }
    }

    val available: Boolean get() = api != null

    /** 返回 (0,0,w,h) 的平滑圆角矩形。半径 ≥ 短边一半时系统按全圆处理，调用方应传权重 1.0。 */
    fun roundRect(w: Float, h: Float, radius: Float, weight: Float): Path? {
        val (ctor, add) = api ?: return null
        return try {
            Path().also { add.invoke(ctor.newInstance(it, 1), 0f, 0f, w, h, radius, radius, weight, Path.Direction.CW) }
        } catch (t: Throwable) {
            Log.w("CoSmoothPath", "failed: ${t.cause ?: t}"); null
        }
    }
}
