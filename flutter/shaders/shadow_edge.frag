#version 460 core
#include <flutter/runtime_effect.glsl>

// ColorOS 17 边缘光 + 内发光（COUIShadowEdgeDrawable 的算法，按 spec 02 §5.3 的描述重写，不是源码移植）。
// 长度单位为逻辑像素；内部坐标原点在控件中心、+y 朝上，所以 angle 0 时主高光在底边中点、对侧高光在顶边中点。
// 输出预乘白色，用 SRC_OVER 画在内容之上或之下。参数由 lib/src/shadow_edge.dart 按 token 计算。

uniform vec2  uSize;       // [0,1]    widget width, height
uniform vec4  uRadius;     // [2..5]   corner radius: top-left, top-right, bottom-right, bottom-left
uniform float uWeight;     // [6]      smooth-corner weight: <=1 capsule, 2 circular, >2 superellipse exponent
uniform float uDpr;        // [7]      device pixel ratio
uniform vec4  uBand;       // [8..11]  near solid, near outer, far solid, far outer (inward from the edge)
uniform vec2  uEdgeAlpha;  // [12,13]  near, far
uniform vec4  uEdgeFade;   // [14..17] near full, near zero, far full, far zero (multiples of w + h)
uniform float uAngle;      // [18]     highlight shift, fraction of the full perimeter, counter-clockwise
uniform vec2  uEdgeCurve;  // [19,20]  exponent, mix
uniform vec2  uGlowAlpha;  // [21,22]  alpha at the rim, alpha deep inside
uniform float uGlowWidth;  // [23]     glow fade distance
uniform vec2  uGlowOffset; // [24,25]  glow shape offset (+y = up)
uniform vec2  uGlowScale;  // [26,27]  glow shape half-size multiplier
uniform vec2  uGlowCurve;  // [28,29]  exponent, mix

out vec4 fragColor;

float cornerFor(vec2 p) {
  vec2 row = p.y >= 0.0 ? uRadius.xy : uRadius.wz;  // top row: tl,tr   bottom row: bl,br
  return p.x >= 0.0 ? row.y : row.x;
}

// Rounded box whose corner arcs are Lp circles; n = 2 gives an ordinary round rect.
float sdLpBox(vec2 p, vec2 b, float r, float n) {
  vec2 q = abs(p) - b + r;
  if (q.x > 0.0 && q.y > 0.0) {
    float m = max(q.x, q.y);
    vec2 u = max(q / m, vec2(1e-6));
    float e = max(n, 2.0);
    return m * pow(pow(u.x, e) + pow(u.y, e), 1.0 / e) - r;
  }
  return max(q.x, q.y) - r;
}

// Stadium whose straight-to-arc junction is eased (continuous curvature).
float sdEasedCapsule(vec2 p, vec2 b) {
  if (b.x < b.y) { p = p.yx; b = b.yx; }
  float r = b.y;
  float px1 = 1.0 / uDpr;
  vec2 q = sqrt(p * p + px1 * px1);               // abs() softened by one device pixel
  float s = q.x - max(b.x - r, 0.0);              // distance past the straight run
  float k = r / 80.0;                              // easing constants scale with the radius
  float soft = 0.5 * (s + sqrt(s * s + 26.6 * k * 26.6 * k));
  float w = (1.0 - smoothstep(0.0, max(70.0 * k, 1e-3), abs(s)))
          * smoothstep(r - max(60.0 * k, 1e-3), r, q.y);
  float x = mix(max(s, 0.0), soft, clamp(w, 0.0, 1.0));
  return length(vec2(x, q.y)) - r;
}

float sdShape(vec2 p, vec2 b, float r, float wt) {
  if (wt >= 2.0) return sdLpBox(p, b, r, wt);
  float cap = sdEasedCapsule(p, b);
  if (wt <= 1.005) return cap;                     // corner radius is ignored for capsules
  return mix(sdLpBox(p, b, r, 2.0), cap, 1.0 - smoothstep(1.0, 2.0, wt));
}

// 1 up to 'full', smooth drop to 0 at 'zero'.
float falloff(float full, float zero, float x) {
  return 1.0 - smoothstep(full, max(zero, full + 1e-4), x);
}

// Blend of v and v^exponent.
float shapeCurve(float v, vec2 c) {
  return c.y > 0.001 ? mix(v, pow(max(v, 0.0), c.x), c.y) : v;
}

// +-0.5 % soft-light noise against banding in the low-alpha glow.
float dither(float v, vec2 devicePx) {
  float e = (fract(sin(dot(devicePx * 0.013, vec2(12.9898, 78.233))) * 43758.5453) - 0.5) * 0.01;
  float lift = e >= 0.0 ? sqrt(max(v, 0.0)) - v : v - v * v;
  return clamp(v + 2.0 * e * lift, 0.0, 1.0);
}

void main() {
  vec2 frag = FlutterFragCoord().xy;
  vec2 h = uSize * 0.5;
  vec2 p = vec2(frag.x - h.x, h.y - frag.y);
  float px1 = 1.0 / uDpr;

  float d = sdShape(p, h, cornerFor(p), uWeight);
  float cover = 1.0 - smoothstep(-px1, px1, d);
  if (cover < 0.001) {
    fragColor = vec4(0.0);
    return;
  }

  // Inner glow: distance to a scaled, shifted copy of the shape.
  vec2 gp = p - uGlowOffset;
  vec2 gb = h * uGlowScale;
  float gr = min(min(gb.x, gb.y), max(1.2 * uGlowWidth, cornerFor(gp)));
  float g = smoothstep(-max(uGlowWidth, 1e-4), 0.0, sdShape(gp, gb, gr, uWeight));
  float glow = dither(mix(uGlowAlpha.y, uGlowAlpha.x, shapeCurve(g, uGlowCurve)), frag * uDpr);

  // Edge light: two bands placed by arc length on the bounding box.
  float halfPerim = uSize.x + uSize.y;
  float perim = 2.0 * halfPerim;
  float s0 = fract(uAngle + 0.5 + h.x / (2.0 * halfPerim)) * perim;   // angle 0 -> bottom centre
  vec2 hit = p * min(h.x / max(abs(p.x), 1e-4), h.y / max(abs(p.y), 1e-4));
  float l1 = (h.x - hit.x) + (h.y - hit.y);                              // from the top-right corner
  float s = (h.x * hit.y - h.y * hit.x >= 0.0) ? l1 : perim - l1;        // counter-clockwise arc length
  float dn = abs(s - s0);
  dn = min(dn, perim - dn);
  float nearA = uEdgeAlpha.x * falloff(uEdgeFade.x * halfPerim, uEdgeFade.y * halfPerim, dn)
              * shapeCurve(smoothstep(-uBand.y, -uBand.x, d), uEdgeCurve);
  float farA = uEdgeAlpha.y * falloff(uEdgeFade.z * halfPerim, uEdgeFade.w * halfPerim, halfPerim - dn)
             * shapeCurve(smoothstep(-uBand.w, -uBand.z, d), uEdgeCurve);
  float edge = clamp(nearA + farA, 0.0, 1.0);

  float a = edge + glow * (1.0 - edge);   // white edge over white glow
  fragColor = vec4(a) * cover;
}
