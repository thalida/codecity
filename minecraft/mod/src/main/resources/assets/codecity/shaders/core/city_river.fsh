#version 330
#extension GL_ARB_separate_shader_objects : require

// The river of stars and the glow at the horizon, painted once: they are far too much work to
// do again for every picture, and nothing in them moves. CitySky keeps the picture.

#include <codecity:sky.glsl>

layout(location = 0) out vec4 fragColor;

vec3 way(vec3 p) { return normalize(hash33(p) * 2.0 - 1.0 + 1e-4); }
// Smooth noise around 0, without the blocks that simpler kinds have.
float noise(vec3 x) {
  vec3 i = floor(x), f = fract(x);
  vec3 u = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
#define AT(a, b, c) dot(way(i + vec3(a, b, c)), f - vec3(a, b, c))
  return mix(mix(mix(AT(0., 0., 0.), AT(1., 0., 0.), u.x), mix(AT(0., 1., 0.), AT(1., 1., 0.), u.x), u.y),
             mix(mix(AT(0., 0., 1.), AT(1., 0., 1.), u.x), mix(AT(0., 1., 1.), AT(1., 1., 1.), u.x), u.y), u.z);
}
float fbm(vec3 p, int n) {
  float v = 0.0, a = 0.5;
  for (int i = 0; i < n; i++) { v += a * noise(p); p = p * 2.03 + 11.3; a *= 0.5; }
  return v;
}
// Thin bright threads, like the edges of real nebulas.
float threads(vec3 p, int n) {
  float v = 0.0, a = 0.5;
  for (int i = 0; i < n; i++) { v += a * pow(1.0 - min(1.0, abs(noise(p)) * 2.6), 3.0); p = p * 2.1 + 7.7; a *= 0.55; }
  return v;
}

const vec3 PEACH = vec3(1.00, 0.55, 0.42);
const vec3 PALE = vec3(0.80, 0.72, 1.00);

// One broad sweep of stars and glowing dust across the whole sky.
vec3 river(vec3 d, out float full) {
  const vec3 N = normalize(vec3(0.62, 0.62, -0.48));
  vec3 bend = vec3(fbm(d * 1.4 + 3.1, 3), fbm(d * 1.4 + 9.4, 3), fbm(d * 1.4 + 17.0, 3));
  float lat = dot(d, N) + 0.16 * bend.x;
  vec3 p = d * 2.6 + bend * 0.9;
  float broad = exp(-lat * lat / 0.06);
  float thin = exp(-lat * lat / 0.012);
  float cloud = smoothstep(-0.18, 0.42, fbm(p * 1.7, 6));
  float dust = smoothstep(0.0, 0.26, fbm(p * 2.4 + 31.0, 6) + 0.07 * thin) * exp(-lat * lat / 0.012);
  float thread = threads(p * 1.3 + 5.0, 5);
  float hue = 0.5 + 1.6 * fbm(d * 1.9 + bend + 41.0, 3);
  vec3 tint = mix(uEdge, uMiddle, smoothstep(0.15, 0.45, hue));
  tint = mix(tint, uHeart, smoothstep(0.50, 0.85, hue));
  vec3 c = tint * broad * (0.32 + 1.0 * cloud * cloud);
  c += mix(tint, mix(PALE, PEACH, 0.35), 0.6) * thin * (0.35 + cloud) * 1.0;
  c += mix(tint, PALE, 0.5) * thread * broad * cloud * 0.9;
  c *= 1.0 - uDust * dust;
  full = broad * (1.0 - uDust * dust);
  return c;
}

void main() {
  float side = ModelOffset.x;
  vec2 at = gl_FragCoord.xy / side;
  vec2 cell = floor(at);
  vec2 uv = (fract(at) * 2.0 - 1.0) * REACH(side);
  float way = cell.x + cell.y * SIDES.x;
  float end = mod(way, 2.0) < 0.5 ? 1.0 : -1.0;
  vec3 d = normalize(way < 2.0 ? vec3(end, uv) : way < 4.0 ? vec3(uv.x, end, uv.y) : vec3(uv, end));
  float full;
  vec3 c = river(d, full);
  // Far magic all around the island.
  float low = exp(-abs(d.y) / 0.10);
  c += mix(uEdge, uMiddle, 0.5 + 0.5 * noise(d * 2.0 + 60.0)) * low * uHorizon;
  fragColor = vec4(c, full);
}
