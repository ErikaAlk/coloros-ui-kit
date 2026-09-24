// 由 tools/gen_tokens.py 从 tokens/coloros17.json 生成，不要手改。
// 只含材质相关子树；dp 值未换算，调用处乘 density。
package click.erikaalk.coloroskit.bridge

@Suppress("unused", "ClassName")
object BridgeTokens {
    object Radius {
        val xs = 4.0f
        val s = 8.0f
        val m = 12.0f
        val l = 16.0f
        val xl = 20.0f
        val xxl = 24.0f
        val xxxl = 28.0f
        val xxxxl = 32.0f
        val full = 72.0f
        val weightCapsule = 1.0f
        val weightCircle = 2.0f
        val weightCustom = 3.0f
    }
    object Shadow {
        object CausticDown {
            val elevation = 24.0f
            val alpha = 45
            val lightY = -320.0f
            val lightZ = 0.0f
            val lightR = 1600.0f
        }
        object CausticUpper {
            val elevation = 16.0f
            val alpha = 30
            val lightY = -160.0f
            val lightZ = 0.0f
            val lightR = 800.0f
        }
        object FallbackLevel2 {
            val elevation = 12.0f
            val color = 0x8A000000.toInt()
        }
    }
    object Caustic {
        val color1 = BThemed(0x2EFFFFFF.toInt(), 0x33FFFFFF.toInt())
        val color2 = BThemed(0x42FFFFFF.toInt(), 0x42FFFFFF.toInt())
        val factor0 = 0.6f
        val factor1 = 0.6f
        val speed = 18.0f
        val lumThreshold = 0.45f
        val lumIntensity = 0.6f
        object Level3 {
            val bottom = 4.9f
            val sdf = 10.4f
        }
        object Level4 {
            val bottom = 4.9f
            val sdf = 10.4f
        }
        object Level5 {
            val bottom = 11.2f
            val sdf = 20.0f
        }
    }
    object Material {
        object BottomBar {
            val radius = 25.0f
            val c1 = BThemed(0xB3666666.toInt(), 0x80666666.toInt())
            val m1 = BThemed(android.graphics.BlendMode.COLOR_DODGE, android.graphics.BlendMode.OVERLAY)
            val c2 = BThemed(0x99F5F5F5.toInt(), 0xB3262626.toInt())
            val m2 = BThemed(android.graphics.BlendMode.LUMINOSITY, android.graphics.BlendMode.LUMINOSITY)
        }
        object SecondaryButton {
            val radius = 25.0f
            val c1 = BThemed(0xCCFFFFFF.toInt(), 0x33FFFFFF.toInt())
            val m1 = BThemed(android.graphics.BlendMode.SRC_OVER, android.graphics.BlendMode.SRC_OVER)
            val c2 = BThemed(0x00FFFFFF.toInt(), 0x00FFFFFF.toInt())
            val m2 = BThemed(android.graphics.BlendMode.SRC_OVER, android.graphics.BlendMode.SRC_OVER)
        }
        object TransparentButton {
            val radius = 25.0f
            val c1 = BThemed(0x3F333333.toInt(), 0x3F333333.toInt())
            val m1 = BThemed(android.graphics.BlendMode.OVERLAY, android.graphics.BlendMode.OVERLAY)
            val c2 = BThemed(0x3FFFFFFF.toInt(), 0x3FFFFFFF.toInt())
            val m2 = BThemed(android.graphics.BlendMode.LUMINOSITY, android.graphics.BlendMode.LUMINOSITY)
        }
        object PrimaryButton {
            val radius = 10.0f
            val disabledAlpha1 = 77
            val disabledC2 = 0x19FFFFFF.toInt()
            val alpha1 = BThemed(229, 230)
            val c2 = BThemed(0x00FFFFFF.toInt(), 0x19FFFFFF.toInt())
            val m2 = BThemed(android.graphics.BlendMode.OVERLAY, android.graphics.BlendMode.OVERLAY)
        }
        object Stroke {
            object Capsule3 {
                val edgeAlpha = BThemed(0.25f, 0.8f)
                val edgeWidth = BThemed(2.5f, 2.5f)
                val fadeIn = BThemed(0.1f, 0.03f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object ContentCapsule1 {
                val edgeAlpha = BThemed(0.3f, 0.26f)
                val edgeWidth = BThemed(2.8f, 2.8f)
                val fadeIn = BThemed(0.1f, 0.08f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 0.8f)
            }
            object ContentCapsule2 {
                val edgeAlpha = BThemed(0.5f, 0.5f)
                val edgeWidth = BThemed(2.8f, 2.8f)
                val fadeIn = BThemed(0.1f, 0.05f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object ContentCapsule3 {
                val edgeAlpha = BThemed(0.5f, 0.5f)
                val edgeWidth = BThemed(2.8f, 2.8f)
                val fadeIn = BThemed(0.05f, 0.05f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
        }
        object DialogWindow {
            val blurRadius = 200.0f
            val blurType = 2
            val cornerWeight = 3.0f
            val mode = BThemed(3, 2)
            val blend = BThemed(0x509F9F9F.toInt(), 0xB2292929.toInt())
            val mix = BThemed(0xDC909090.toInt(), 0x8C777777.toInt())
        }
        object PopupWindow {
            val blurRadius = 160.0f
            val blurType = 2
            val cornerWeight = 2.5f
            val mode = BThemed(4, 4)
            val blend = BThemed(0xBFEEEEEE.toInt(), 0x99262626.toInt())
            val mix = BThemed(0x99CDCDCD.toInt(), 0x99262626.toInt())
        }
        object PanelWindow {
            val blurRadius = 400.0f
            val blurType = 2
            val cornerWeight = 3.0f
            val mode = BThemed(3, 2)
            val blend = BThemed(0x376E6E6E.toInt(), 0xB30F0F0F.toInt())
            val mix = BThemed(0xDCC8C8C8.toInt(), 0xA4515151.toInt())
        }
    }
}
