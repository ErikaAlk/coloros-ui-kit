#version 460 core
#include <flutter/runtime_effect.glsl>

// 按压跟手光斑（COUISpotLightEffect），亮度与 Compose 版 AGSL 同一算法：漫反射 = 光高/距离，乘平滑衰减、1.5 与强度。
// 作为 BackdropFilter 的 ImageFilter.shader 用：读取背景，按 OVERLAY / PLUS / SRC_OVER 混合预乘白光。
// 不用 Paint.blendMode 的高级混合：Impeller 画 OVERLAY 这类混合时会在覆盖区域的对角线上多混一次，露出一条细线（PJZ110 实测）。
// 坐标为输入纹理（整屏）的物理像素；裁剪按圆角矩形 SDF 在这里做。

uniform vec2 uSize;        // [0,1]   输入纹理尺寸（引擎设置）
uniform vec2 uLight;       // [2,3]   光心
uniform float uHeight;     // [4]     光源高度
uniform float uRadius;     // [5]     光斑半径
uniform float uIntensity;  // [6]
uniform float uAmbient;    // [7]
uniform float uDiffuse;    // [8]
uniform vec4 uClip;        // [9..12] 裁剪矩形 left, top, right, bottom
uniform float uClipRadius; // [13]    裁剪圆角半径
uniform float uBlend;      // [14]    0 = OVERLAY，1 = PLUS，2 = SRC_OVER

uniform sampler2D uTexture;

out vec4 fragColor;

void main() {
  vec2 p = FlutterFragCoord().xy;
  vec2 uv = p / uSize;
#ifdef IMPELLER_TARGET_OPENGLES
  uv.y = 1.0 - uv.y;
#endif
  vec4 dst = texture(uTexture, uv);
  vec2 c = (uClip.xy + uClip.zw) * 0.5;
  vec2 q = abs(p - c) - ((uClip.zw - uClip.xy) * 0.5 - uClipRadius);
  float sd = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uClipRadius;
  float cover = 1.0 - smoothstep(-0.5, 0.5, sd);
  float d = distance(p, uLight);
  fragColor = dst;
  if (d < uRadius && cover > 0.0) {
    float diff = uHeight / sqrt(d * d + uHeight * uHeight);
    float att = 1.0 - smoothstep(0.0, 1.0, d / uRadius);
    float v = clamp((uAmbient + uDiffuse * diff) * att * 1.5 * uIntensity, 0.0, 1.0) * cover;
    if (uBlend > 1.5) {
      fragColor = vec4(vec3(v) + dst.rgb * (1.0 - v), v + dst.a * (1.0 - v));
    } else {
      vec3 add = uBlend > 0.5 ? vec3(v) : v * (min(dst.rgb, dst.a - dst.rgb) + (1.0 - dst.a));
      float a = uBlend > 0.5 ? min(dst.a + v, 1.0) : dst.a + v - v * dst.a;
      fragColor = vec4(min(dst.rgb + add, vec3(a)), a);
    }
  }
}
