#version 460 core
#include <flutter/runtime_effect.glsl>

// ColorOS 17 焦散（OplusMaterialUtil.setOutlineCausticShadow*）的近似。系统算法在 native 层，没有源码；
// 这里按 PJZ110 上"开 / 关焦散"两张截图的差值拟合（spec 02 §2.5）：光只沿轮廓朝下的部分分布，
// 轮廓外 uOut 内、轮廓内 uIn 内各自线性衰减到 0。画在材质下面，由材质的模糊与混色自然压暗。
// 坐标为逻辑像素，原点在控件左上角，+y 朝下。输出预乘颜色，用加法混合。

uniform vec2  uSize;    // [0,1]  控件宽高
uniform float uRadius;  // [2]    圆角半径（超过短边一半按胶囊处理）
uniform float uOut;     // [3]    轮廓外衰减距离
uniform float uIn;      // [4]    轮廓内衰减距离
uniform vec4  uColor;   // [5..8] 轮廓边上的预乘颜色

out vec4 fragColor;

void main() {
  vec2 h = uSize * 0.5;
  vec2 p = FlutterFragCoord().xy - h;
  float r = min(uRadius, min(h.x, h.y));
  vec2 core = h - r;
  vec2 q = abs(p) - core;
  float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
  // 最近轮廓点的外法线：圆角段为圆心指向该点，直边段为轴向
  vec2 n = p - clamp(p, -core, core);
  float nl = length(n);
  n = nl > 1e-4 ? n / nl : (q.x > q.y ? vec2(sign(p.x), 0.0) : vec2(0.0, sign(p.y)));
  float down = pow(clamp(n.y, 0.0, 1.0), 1.5);
  float g = d >= 0.0 ? 1.0 - d / uOut : 1.0 + d / uIn;
  fragColor = uColor * (clamp(g, 0.0, 1.0) * down);
}
