package click.erikaalk.coloroskit.bridge

/**
 * 按压光斑的 AGSL（COUISpotLightEffect，spec 02 §2.4 的算法自行实现）：漫反射 = 光高/距离，乘平滑衰减、1.5 与强度；输出预乘白色，alpha = 亮度。
 * Compose 的 coSpotlight 和 Flutter 插件的原生光斑共用这一份；Flutter 纯 Dart 路径的 shaders/spotlight.frag 是同一算法的 GLSL 版。
 * ponytail: 省略了 noise/dither 颗粒（强度 0.08，肉眼几乎不可见），需要时在这里加 softLight 噪声。
 */
object SpotlightShader {
    const val AGSL = """
uniform float2 uLight;
uniform float uHeight;
uniform float uRadius;
uniform float uIntensity;
uniform float uAmbient;
uniform float uDiffuse;
half4 main(float2 p) {
    float d = distance(p, uLight);
    if (d >= uRadius) return half4(0);
    float diff = uHeight / sqrt(d * d + uHeight * uHeight);
    float att = 1.0 - smoothstep(0.0, 1.0, d / uRadius);
    float v = clamp((uAmbient + uDiffuse * diff) * att * 1.5 * uIntensity, 0.0, 1.0);
    return half4(v, v, v, v);
}
"""
}
