#version 330
#extension GL_ARB_separate_shader_objects : require

// CodeCity's own sky: a river of stars and glowing dust from one side to the other, between
// stars that twinkle. The tone mapping is what the web app's sky.frag.glsl ends with.

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec3 dir;
layout(location = 0) out vec4 fragColor;

// CitySky puts CodeCity's settings where Minecraft has a color, an offset and a texture's matrix.
#define uSkyColor linear(ColorModulator.rgb)
#define uAuroraIntensity ColorModulator.a
#define uStarDensity ModelOffset.x
#define uStarGlow ModelOffset.y
#define uCrowd ModelOffset.z
#define uFogColor TextureMat[0].rgb
#define uFogStrength TextureMat[0].a
#define uEdge linear(TextureMat[1].rgb)
#define uDust TextureMat[1].a
#define uMiddle linear(TextureMat[2].rgb)
#define uBigStars TextureMat[2].a
#define uHeart linear(TextureMat[3].rgb)
#define uHorizon TextureMat[3].a

const float uTwinkleSpeed = 0.5;
// Seconds, starting over every 20 minutes.
#define uTime (GameTime * 1200.0)

vec3 linear(vec3 c) {
  return mix(pow((c + 0.055) / 1.055, vec3(2.4)), c / 12.92, vec3(lessThanEqual(c, vec3(0.04045))));
}
float hash13(vec3 p3) {
  p3 = fract(p3 * 0.1031);
  p3 += dot(p3, p3.zyx + 31.32);
  return fract((p3.x + p3.y) * p3.z);
}
vec3 hash33(vec3 p3) {
  p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973));
  p3 += dot(p3, p3.yxz + 33.33);
  return fract((p3.xxy + p3.yxx) * p3.zyx);
}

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
vec2 starCubeUV(vec3 d, float cells, out float face) {
  vec3 a = abs(d);
  vec2 uv;
  if (a.x >= a.y && a.x >= a.z)      { uv = d.yz / a.x; face = d.x > 0.0 ? 0.0 : 1.0; }
  else if (a.y >= a.z)               { uv = d.xz / a.y; face = d.y > 0.0 ? 2.0 : 3.0; }
  else                               { uv = d.xy / a.z; face = d.z > 0.0 ? 4.0 : 5.0; }
  return (uv * 0.5 + 0.5) * cells;
}

const vec3 PEACH = vec3(1.00, 0.55, 0.42);
const vec3 PALE = vec3(0.80, 0.72, 1.00);

vec3 starry(vec3 dir, float cells, float share, float size, float bright) {
  float face;
  vec2 sv = starCubeUV(dir, cells, face);
  vec3 seed = vec3(floor(sv), face + cells);
  if (hash13(seed) < 1.0 - share) return vec3(0.0);
  vec3 rnd = hash33(seed);
  vec3 more = hash33(seed + 19.7);
  float r = size * mix(0.6, 1.0, more.x);
  vec2 off = fract(sv) - (0.25 + 0.5 * rnd.xy);
  float away = length(off);
  float light = 1.0 - smoothstep(r * 0.4, r, away);
  float beat = sin(uTime * uTwinkleSpeed * (0.5 + rnd.z) + rnd.z * 6.2831853);
  vec3 tint = more.y < 0.6 ? vec3(1.0) : more.y < 0.8 ? vec3(0.65, 0.8, 1.0) : more.y < 0.92 ? vec3(1.0, 0.8, 0.6) : vec3(0.85, 0.65, 1.0);
  return tint * light * bright * mix(0.12, 1.0, more.z * more.z) * (1.0 + 0.6 * beat);
}
// A few big ones with a soft glow and faint points, like in a story.
vec3 jewels(vec3 dir) {
  float face;
  vec2 sv = starCubeUV(dir, 7.0, face);
  vec3 seed = vec3(floor(sv), face + 71.0);
  if (hash13(seed) < 0.62) return vec3(0.0);
  vec3 rnd = hash33(seed);
  vec2 off = (fract(sv) - (0.3 + 0.4 * rnd.xy)) * 0.29;
  float d = length(off);
  float beat = 0.75 + 0.25 * sin(uTime * 0.7 * (0.5 + rnd.z) + rnd.z * 40.0);
  float edge = 1.0 - smoothstep(0.055, 0.085, d);
  float core = exp(-d * d / 0.0000035);
  float halo = 0.00045 / (d + 0.0022) * edge * 0.35;
  vec2 a = abs(off);
  float points = exp(-min(a.x, a.y) / 0.0006) * exp(-max(a.x, a.y) / (0.012 * beat)) * 0.5;
  vec3 tint = mix(vec3(0.6, 0.8, 1.0), vec3(1.0, 0.7, 0.9), rnd.z);
  return (vec3(core) + tint * (halo + points)) * beat * mix(0.35, 1.0, rnd.x);
}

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

vec3 codecitySky(vec3 dir) {
  vec3 color = uSkyColor;
  float full = 0.0;
  if (uAuroraIntensity > 0.0) {
    vec3 c = river(dir, full);
    // Far magic behind the forest.
    float low = exp(-max(dir.y, 0.0) / 0.10);
    c += mix(uEdge, uMiddle, 0.5 + 0.5 * noise(dir * 2.0 + 60.0)) * low * uHorizon;
    color += c * uAuroraIntensity;
  }
  if (uStarDensity > 0.0) {
    color += starry(dir, 160.0, uStarDensity * (1.0 + 0.3 * uCrowd * full), 0.16, 0.75) * uStarGlow;
    color += starry(dir, 260.0, uStarDensity * (1.0 + uCrowd * full), 0.20, 0.25) * uStarGlow;
    color += jewels(dir) * uBigStars * uStarGlow;
  }
  return color;
}

vec3 aces(vec3 c) {
  const mat3 I = mat3(0.59719, 0.07600, 0.02840, 0.35458, 0.90834, 0.13383, 0.04823, 0.01566, 0.83777);
  const mat3 O = mat3(1.60475, -0.10208, -0.00327, -0.53108, 1.10813, -0.07276, -0.07367, -0.00605, 1.07602);
  c = I * (c / 0.6); c = (c * (c + 0.0245786) - 0.000090537) / (c * (0.983729 * c + 0.4329510) + 0.238081);
  c = clamp(O * c, 0.0, 1.0); return mix(pow(c, vec3(0.41666)) * 1.055 - 0.055, c * 12.92, vec3(lessThanEqual(c, vec3(0.0031308))));
}

// The city fades into the fog's color, so the sky starts in it and clears higher up.
vec3 hazy(vec3 c, float up) {
  if (uFogStrength <= 0.0) return c;
  return mix(c, uFogColor, exp(-max(up, 0.0) / (uFogStrength * 0.25)));
}

void main() {
  vec3 d = normalize(dir);
  vec3 c = hazy(aces(codecitySky(d)), d.y);
  // Less than one shade of noise, so something this dark fades without edges.
  c += (hash13(vec3(gl_FragCoord.xy, 7.0)) - 0.5) / 255.0;
  fragColor = vec4(c, 1.0);
}
