package click.erikaalk.coloroskit.bridge

import android.os.Build

/** 用哪一家的系统材质，由机型决定。 */
enum class MaterialVendor {
    /** OPPO / 一加 / 真我：ColorOS 系统材质。 */
    COLOR_OS,

    /** 小米 / 红米：澎湃玻璃。 */
    HYPER_OS,

    /** 其他机型：没有可用的系统材质，画降级外观。 */
    NONE;

    companion object {
        private val colorOs = setOf("oppo", "oneplus", "realme")
        private val hyperOs = setOf("xiaomi", "redmi")

        /** 先看品牌，再看制造商：红米的品牌是 Redmi、制造商是 Xiaomi，一加和真我的品牌也各自独立。 */
        fun of(brand: String, manufacturer: String): MaterialVendor =
            sequenceOf(brand, manufacturer).map { it.trim().lowercase() }.firstNotNullOfOrNull {
                when (it) {
                    in colorOs -> COLOR_OS
                    in hyperOs -> HYPER_OS
                    else -> null
                }
            } ?: NONE

        /** 当前机型。 */
        val current: MaterialVendor by lazy { of(Build.BRAND, Build.MANUFACTURER) }
    }
}
