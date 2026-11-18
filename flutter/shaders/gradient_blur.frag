#version 460 core
#include <flutter/runtime_effect.glsl>

// 顶栏渐变模糊（OplusRenderEffect.createGradientBlurEffect 的近似）：按行变半径的可分离高斯模糊。
// 作为 BackdropFilter 的 ImageFilter.shader 用，横竖各跑一遍（uDir = (1,0) 与 (0,1)）。
// 输入纹理是整屏背景（实测），坐标为物理像素；只处理 [uTop, uTop + uHeight) 这一段，半径自上而下按 max·(1 − t^speed) 递减到 0。

uniform vec2 uSize;       // [0,1] 输入纹理尺寸（引擎设置）
uniform vec2 uDir;        // [2,3] 模糊方向
uniform float uMaxRadius; // [4]   顶部半径 px
uniform float uSpeed;     // [5]   衰减指数（COUI 的 gradientBlurSpeed）
uniform float uTop;       // [6]   覆盖层顶部 px
uniform float uHeight;    // [7]   覆盖层高度 px
uniform float uFlip;      // [8]   1 = 自下而上（聊天输入栏托底），半径从底边最大递减到顶边 0

uniform sampler2D uTexture;

out vec4 fragColor;

void main() {
  vec2 p = FlutterFragCoord().xy;
  vec2 uv = p / uSize;
#ifdef IMPELLER_TARGET_OPENGLES
  uv.y = 1.0 - uv.y;
#endif
  float t = (p.y - uTop) / uHeight;
  bool outside = t < 0.0 || t >= 1.0;
  if (uFlip > 0.5) t = 1.0 - t;
  float r = outside ? 0.0 : uMaxRadius * (1.0 - pow(t, uSpeed));
  if (r < 0.5) {
    fragColor = texture(uTexture, uv);
  } else {
    // 半径换算成 sigma（与 Android RenderEffect 相同的约定），25 个采样、间距 σ/4，覆盖 ±3σ
    float sigma = r * 0.57735 + 0.5;
    float step = sigma * 0.25;
    vec4 acc = vec4(0.0);
    float wsum = 0.0;
    for (int i = -12; i <= 12; i++) {
      float x = float(i) * step;
      float w = exp(-0.5 * x * x / (sigma * sigma));
      acc += texture(uTexture, uv + uDir * x / uSize) * w;
      wsum += w;
    }
    fragColor = acc / wsum;
  }
}
