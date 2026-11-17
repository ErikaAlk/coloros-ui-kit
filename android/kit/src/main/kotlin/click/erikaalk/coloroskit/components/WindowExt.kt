package click.erikaalk.coloroskit.components

import android.os.Build
import android.view.Window
import android.view.WindowManager

/**
 * 弹层窗口（面板、对话框）铺满整屏，连状态栏和挖孔区一起盖住，遮罩和模糊才能从屏幕顶端开始。
 * 不设的话挖孔屏上窗口的默认挖孔模式会让出状态栏那一条，露出一截黑边（2026-09-24 在带挖孔的模拟器上看到）。
 */
internal fun Window.coverSystemBars() {
    addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        // 每次赋 attributes 都是一次跨进程窗口更新，SideEffect 会反复调，所以只在不一样时设
        if (attributes.layoutInDisplayCutoutMode != mode) attributes = attributes.apply { layoutInDisplayCutoutMode = mode }
    }
    @Suppress("DEPRECATION")
    statusBarColor = android.graphics.Color.TRANSPARENT
    @Suppress("DEPRECATION")
    navigationBarColor = android.graphics.Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        isStatusBarContrastEnforced = false
        isNavigationBarContrastEnforced = false
    }
}

/**
 * 弹层窗口不让系统上推（adjustPan），键盘高度只经 WindowInsets.ime 分发，由弹层自己逐帧让出（DESIGN §11.6）。
 */
internal fun Window.coImeResize() {
    val mode = attributes.softInputMode
    val resize = (mode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST.inv()) or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    if (mode != resize) setSoftInputMode(resize)
}
