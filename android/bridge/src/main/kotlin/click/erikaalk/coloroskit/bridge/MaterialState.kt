package click.erikaalk.coloroskit.bridge

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * 系统材质能不能用、该不该用。照 COUIMaterialStateManager：看版本、用户的材质开关、省电与窗口模糊开关。
 * 三方应用直接调系统接口时，系统不会替我们检查这些（spec 02 §5），必须自己看。
 */
object MaterialState {
    private const val BLUR = "system_material_blur_enable"
    private const val STROKE = "system_material_stroke_enable"
    private const val SUPER_POWER_SAVE = "super_powersave_mode_state"
    private const val LOW_POWER = "low_power"
    private const val DISABLE_WINDOW_BLURS = "disable_window_blurs"

    /** OPLUS SDK 版本（非 ColorOS 为 0 / 0）。 */
    val oplusVersion: Pair<Int, Int> by lazy {
        try {
            val v = Class.forName("com.oplus.os.OplusBuild\$VERSION")
            v.getField("SDK_VERSION").getInt(null) to v.getField("SDK_SUB_VERSION").getInt(null)
        } catch (_: Throwable) {
            0 to 0
        }
    }

    /** COUI 的 checkOPlusViewSubSDK：主版本大于 major，或相等且子版本 ≥ sub。 */
    fun atLeast(major: Int, sub: Int): Boolean = oplusVersion.let { (m, s) -> m > major || (m == major && s >= sub) }

    /** 视图级材质（模糊、描边、平滑圆角、焦散）要求 40.2，与 COUI 的 materialVersionCheck 一致。 */
    val viewMaterialSupported: Boolean get() = Build.VERSION.SDK_INT >= 31 && atLeast(40, 2)

    private fun powerSaving(ctx: Context): Boolean {
        val r = ctx.contentResolver
        return Settings.Global.getInt(r, LOW_POWER, 0) == 1 || Settings.System.getInt(r, SUPER_POWER_SAVE, 0) == 1
    }

    /** 背景模糊这一层现在该不该开。 */
    fun blurEnabled(ctx: Context): Boolean =
        viewMaterialSupported && Settings.System.getInt(ctx.contentResolver, BLUR, 0) == 1 && !powerSaving(ctx)

    /** 描边（边缘光 + 内阴影）现在该不该开。 */
    fun strokeEnabled(ctx: Context): Boolean =
        viewMaterialSupported && Settings.System.getInt(ctx.contentResolver, STROKE, 0) == 1 && !powerSaving(ctx)

    /** 窗口级模糊（弹窗）。 */
    fun windowBlurEnabled(ctx: Context): Boolean =
        Build.VERSION.SDK_INT >= 31 && atLeast(38, 41) &&
            Settings.Global.getInt(ctx.contentResolver, DISABLE_WINDOW_BLURS, 0) != 1 && blurEnabled(ctx)

    /** 监听上面这些开关变化，返回取消监听的函数。回调在主线程。 */
    fun observe(ctx: Context, onChange: () -> Unit): () -> Unit {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = onChange()
        }
        val r = ctx.contentResolver
        listOf(
            Settings.System.getUriFor(BLUR), Settings.System.getUriFor(STROKE), Settings.System.getUriFor(SUPER_POWER_SAVE),
            Settings.Global.getUriFor(LOW_POWER), Settings.Global.getUriFor(DISABLE_WINDOW_BLURS),
        ).forEach { r.registerContentObserver(it, false, observer) }
        return { r.unregisterContentObserver(observer) }
    }
}
