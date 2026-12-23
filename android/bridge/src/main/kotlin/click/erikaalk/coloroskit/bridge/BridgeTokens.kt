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
        val color3 = BThemed(0xCCFFFFFF.toInt(), 0x33FFFFFF.toInt())
        object Level1 {
            val bottom = 4.3f
            val sdf = 9.23f
        }
        val factor0 = 0.6f
        val factor1 = 0.6f
        val speed = 18.0f
        val lumThreshold = 0.45f
        val lumIntensity = 0.6f
        object Level2 {
            val bottom = 4.9f
            val sdf = 9.23f
        }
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
        val softPeak = 0.42f
    }
    object Material {
        object TopBar {
            val radius = 0.0f
            val c1 = BThemed(0x66333333.toInt(), 0xCC262626.toInt())
            val m1 = BThemed(android.graphics.BlendMode.COLOR_DODGE, android.graphics.BlendMode.SRC_OVER)
            val c2 = BThemed(0x99F5F5F5.toInt(), 0xB37F7F7F.toInt())
            val m2 = BThemed(android.graphics.BlendMode.LUMINOSITY, android.graphics.BlendMode.OVERLAY)
        }
        object TopBarBlur {
            val radius = 50.0f
            val alpha = BThemed(0.8f, 0.6f)
            val gradientStart = 30.0f
            val gradientEnd = 0.0f
            val gradientSpeed = 3.0f
            val gradientMidPos = 0.4f
            val gradientMidAlpha = 0.7f
            val gradientTopAlpha = BThemed(1.0f, 0.4f)
            val extraHeight = 24.0f
        }
        object BottomBar {
            val radius = 25.0f
            val c1 = BThemed(0xB3666666.toInt(), 0x80666666.toInt())
            val m1 = BThemed(android.graphics.BlendMode.COLOR_DODGE, android.graphics.BlendMode.OVERLAY)
            val c2 = BThemed(0x99F5F5F5.toInt(), 0xB3262626.toInt())
            val m2 = BThemed(android.graphics.BlendMode.LUMINOSITY, android.graphics.BlendMode.LUMINOSITY)
        }
        object ChipTab {
            val radius = 40.0f
            object Shadow {
                val elevation = 100.0f
                val alpha = 34
                val lightY = -200.0f
                val lightZ = 10000.0f
                val lightR = 2000.0f
            }
            val c1 = BThemed(0x144E4E4E.toInt(), 0x33B2B2B2.toInt())
            val selectedC1 = BThemed(0x66A3A1A1.toInt(), 0xA6505050.toInt())
            val m1 = BThemed(android.graphics.BlendMode.COLOR_DODGE, android.graphics.BlendMode.LUMINOSITY)
            val c2 = BThemed(0x14606060.toInt(), 0x33303030.toInt())
            val selectedC2 = BThemed(0x99F5F5F5.toInt(), 0x4CA7A7A7.toInt())
            val m2 = BThemed(android.graphics.BlendMode.LUMINOSITY, android.graphics.BlendMode.OVERLAY)
            object Stroke {
                val edgeAlpha = BThemed(0.2f, 0.6f)
                val edgeWidth = BThemed(2.0f, 2.0f)
                val fadeIn = BThemed(0.1f, 0.02f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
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
        object Fab {
            val radius = 10.0f
            val disabledAlpha1 = 77
            val disabledC2 = 0x19FFFFFF.toInt()
            val alpha1 = BThemed(229, 230)
            val c2 = BThemed(0x1AFFFFFF.toInt(), 0x19FFFFFF.toInt())
            val m2 = BThemed(android.graphics.BlendMode.OVERLAY, android.graphics.BlendMode.OVERLAY)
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
            object Capsule1 {
                val edgeAlpha = BThemed(0.2f, 0.6f)
                val edgeWidth = BThemed(2.2f, 2.2f)
                val fadeIn = BThemed(0.1f, 0.01f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.15f, 1.0f)
            }
            object Circle2 {
                val edgeAlpha = BThemed(0.25f, 0.25f)
                val edgeWidth = BThemed(2.5f, 2.5f)
                val fadeIn = BThemed(0.3f, 0.3f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Circle1 {
                val edgeAlpha = BThemed(0.2f, 0.6f)
                val edgeWidth = BThemed(1.9f, 1.9f)
                val fadeIn = BThemed(0.15f, 0.1f)
                val fadeOut = BThemed(1.0f, 1.0f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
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
        object Hyper {
            val refDensity = 3.0f
            val edgeMaxRatio = 0.45f
            val thicknessMaxRatio = 0.48f
            val blurSmall = 36.0f
            val blurBig = 500.0f
            val glassRegular = BThemed(floatArrayOf(0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 2.0f, 0.2f, 0.0f, 0.6f, 0.8f, 0.04f, 0.9f, 0.9f, 0.9f, 1.0f, 0.0f, 1.0f, 1.0f, 1.0f, 60.0f, 4.0f, 80.0f, 600.0f, 1.0f, 0.8f, -0.4f, 0.6f, -0.8f, 1.4f, 0.8f, 1.4f, 1.0f, 3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f), floatArrayOf(0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 3.0f, 0.2f, 0.0f, 0.6f, 0.8f, 0.04f, 0.06f, 0.06f, 0.06f, 0.4f, 0.0f, 0.8f, 1.5f, 1.0f, 60.0f, 4.0f, 80.0f, 600.0f, 1.0f, 0.8f, -0.4f, 0.6f, -0.8f, 2.4f, 1.6f, 1.4f, 1.0f, 3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f))
            val glassThin = BThemed(floatArrayOf(0.5f, 1.6f, 0.0f, 0.3f, 0.2f, 1.5f, 0.24f, 0.1f, 0.6f, 0.8f, 0.05f, 1.0f, 1.0f, 1.0f, 0.1f, 0.0f, 0.3f, 1.2f, 1.0f, 60.0f, 4.0f, 60.0f, 600.0f, 1.0f, 0.6f, -0.4f, 0.6f, -0.8f, 0.9f, 0.3f, 1.4f, 1.0f, 3.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f), floatArrayOf(0.5f, 1.0f, 0.0f, 1.0f, 0.2f, 1.5f, 0.2f, 0.1f, 0.6f, 0.8f, 0.05f, 1.0f, 1.0f, 1.0f, 0.05f, 0.0f, 0.3f, 1.2f, 1.0f, 60.0f, 4.0f, 60.0f, 600.0f, 1.0f, 0.6f, -0.4f, 0.6f, -0.8f, 1.2f, 0.8f, 1.4f, 1.0f, 2.0f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f))
            val accentUnshade = 0.7f
            object Shadow {
                val color = 0x59000000.toInt()
                val dispersion = 0.5f
                val barOffsetY = 2.0f
                val barRadius = 64.0f
                val buttonOffsetY = 0.0f
                val buttonRadius = 44.0f
            }
            object ClassicBar {
                val radius = 20.0f
                val c1 = BThemed(0x05000000.toInt(), 0x1A000000.toInt())
                val m1 = BThemed(120, 120)
                val c2 = BThemed(0x99FFFFFF.toInt(), 0x66565656.toInt())
                val m2 = BThemed(21, 28)
                val c3 = BThemed(0x66FFFFFF.toInt(), 0x993F3F3F.toInt())
                val m3 = BThemed(20, 15)
            }
            object ClassicWindow {
                val radius = 60.0f
                val c1 = BThemed(0x05000000.toInt(), 0x1A000000.toInt())
                val m1 = BThemed(120, 120)
                val c2 = BThemed(0x99FFFFFF.toInt(), 0x996C6C6C.toInt())
                val m2 = BThemed(21, 28)
                val c3 = BThemed(0x99FFFFFF.toInt(), 0x99060606.toInt())
                val m3 = BThemed(20, 21)
            }
            object ClassicAccent {
                val radius = 60.0f
                val c1 = 0xCCFFFFFF.toInt()
                val m1 = 120
                val m2 = 3
            }
            object TopBarBlur {
                val radius = 18.0f
                val heightRatio = 0.45f
                val radiusMax = 120.0f
                val settleDelay = 100
            }
        }
        object ShadowEdge {
            object Edge0 {
                val refW = 400.0f
                val refH = 100.0f
                val nearSolid = 2.0f
                val nearFade = 6.0f
                val farSolid = 2.0f
                val farFade = 3.0f
                val alphaNear = 0.7f
                val alphaFar = 1.0f
                val nearFull = 0.2f
                val nearTail = 0.4f
                val farFull = 0.15f
                val farTail = 0.35f
            }
            object Edge1 {
                val refW = 160.0f
                val refH = 160.0f
                val nearSolid = 2.0f
                val nearFade = 6.0f
                val farSolid = 2.0f
                val farFade = 3.0f
                val alphaNear = 0.7f
                val alphaFar = 1.0f
                val nearFull = 0.06f
                val nearTail = 0.4f
                val farFull = 0.01f
                val farTail = 0.28f
            }
            object Edge2 {
                val refW = 600.0f
                val refH = 200.0f
                val nearSolid = 2.0f
                val nearFade = 8.0f
                val farSolid = 2.0f
                val farFade = 2.0f
                val alphaNear = 0.7f
                val alphaFar = 0.6f
                val nearFull = 0.18f
                val nearTail = 0.35f
                val farFull = 0.25f
                val farTail = 0.25f
            }
            object Glow0 {
                val refW = 400.0f
                val refH = 100.0f
                val alpha = 1.0f
                val offsetY = 20.0f
                val scaleX = 1.3f
                val scaleY = 1.15f
                val fadeIn = 120.0f
                val curveMix = 0.9f
            }
            object Glow1 {
                val refW = 160.0f
                val refH = 160.0f
                val alpha = 0.4f
                val offsetY = 20.0f
                val scaleX = 1.4f
                val scaleY = 1.35f
                val fadeIn = 140.0f
                val curveMix = 0.9f
            }
            object Glow2 {
                val refW = 600.0f
                val refH = 600.0f
                val alpha = 0.6f
                val offsetY = 10.0f
                val scaleX = 1.1f
                val scaleY = 1.07f
                val fadeIn = 86.0f
                val curveMix = 0.7f
            }
        }
        object SoftStroke {
            object Capsule12 {
                val edgeAlpha = BThemed(0.8f, 0.15f)
                val edgeWidth = BThemed(2.0f, 2.0f)
                val fadeIn = BThemed(0.1f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Capsule8 {
                val edgeAlpha = BThemed(0.8f, 0.15f)
                val edgeWidth = BThemed(1.8f, 1.8f)
                val fadeIn = BThemed(0.1f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Circle4 {
                val edgeAlpha = BThemed(0.8f, 0.15f)
                val edgeWidth = BThemed(1.8f, 1.8f)
                val fadeIn = BThemed(0.1f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content4 {
                val edgeAlpha = BThemed(0.3f, 0.25f)
                val edgeWidth = BThemed(2.5f, 2.5f)
                val fadeIn = BThemed(0.1f, 0.1f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content4Disabled {
                val edgeAlpha = BThemed(0.3f, 0.05f)
                val edgeWidth = BThemed(2.5f, 2.5f)
                val fadeIn = BThemed(0.04f, 0.06f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content5 {
                val edgeAlpha = BThemed(0.8f, 0.1f)
                val edgeWidth = BThemed(3.0f, 3.0f)
                val fadeIn = BThemed(0.05f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content5Disabled {
                val edgeAlpha = BThemed(0.24f, 0.03f)
                val edgeWidth = BThemed(3.0f, 3.0f)
                val fadeIn = BThemed(0.05f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content6 {
                val edgeAlpha = BThemed(0.5f, 0.15f)
                val edgeWidth = BThemed(3.0f, 3.0f)
                val fadeIn = BThemed(0.01f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Content6Disabled {
                val edgeAlpha = BThemed(0.15f, 0.045f)
                val edgeWidth = BThemed(3.0f, 3.0f)
                val fadeIn = BThemed(0.01f, 0.01f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
        }
        object WindowEdge {
            object Dialog {
                val edgeAlpha = BThemed(0.6f, 0.3f)
                val edgeWidth = BThemed(4.0f, 2.0f)
                val fadeIn = BThemed(0.4f, 0.03f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Panel {
                val edgeAlpha = BThemed(0.8f, 0.15f)
                val edgeWidth = BThemed(4.0f, 2.0f)
                val fadeIn = BThemed(0.4f, 0.1f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
            object Popup {
                val edgeAlpha = BThemed(0.9f, 0.4f)
                val edgeWidth = BThemed(4.0f, 2.0f)
                val fadeIn = BThemed(0.9f, 0.1f)
                val fadeScale = BThemed(1.0f, 1.0f)
            }
        }
    }
}
