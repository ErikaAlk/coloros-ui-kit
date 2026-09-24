#version 460 core
// 按压跟手光斑（COUISpotLightEffect），与 Compose 版 AGSL 同一算法：
// 漫反射 = 光高/距离，乘平滑衰减、1.5 与强度；输出预乘白色，alpha = 亮度。坐标为逻辑像素。
#include <flutter/runtime_effect.glsl>

uniform vec2 uLight;
uniform float uHeight;
uniform float uRadius;
uniform float uIntensity;
uniform float uAmbient;
uniform float uDiffuse;

out vec4 fragColor;

void main() {
    vec2 p = FlutterFragCoord().xy;
    float d = distance(p, uLight);
    if (d >= uRadius) {
        fragColor = vec4(0.0);
        return;
    }
    float diff = uHeight / sqrt(d * d + uHeight * uHeight);
    float att = 1.0 - smoothstep(0.0, 1.0, d / uRadius);
    float v = clamp((uAmbient + uDiffuse * diff) * att * 1.5 * uIntensity, 0.0, 1.0);
    fragColor = vec4(v, v, v, v);
}
