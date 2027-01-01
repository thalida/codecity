#version 330
#extension GL_ARB_separate_shader_objects : require

// CodeCity's own sky: a river of stars and glowing dust from one side to the other, between
// stars that twinkle. The tone mapping is what the web app's sky.frag.glsl ends with.

#include <minecraft:globals.glsl>
#include <codecity:sky.glsl>

// The day, where the river's picture has its own colors.
#define uDayLow TextureMat[1].rgb
#define uSunTurn TextureMat[1].a
#define uDayTop TextureMat[2].rgb
#define uSunGlow TextureMat[3].rgb
#define uClouds TextureMat[3].a

// What city_river.fsh painted.
uniform sampler2D Sampler0;

layout(location = 0) in vec3 dir;
layout(location = 0) out vec4 fragColor;

const float uTwinkleSpeed = 0.5;
// Seconds, starting over every 20 minutes.
#define uTime (GameTime * 1200.0)

vec3 starry(vec3 dir, float cells, float share, float size, float bright) {
  float face;
  vec2 sv = (cubeUV(dir, face) * 0.5 + 0.5) * cells;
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
  vec2 sv = (cubeUV(dir, face) * 0.5 + 0.5) * 7.0;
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

// How bright the river is here, and how crowded with stars.
vec4 river(vec3 dir) {
  float face;
  vec2 uv = cubeUV(dir, face);
  vec2 cell = vec2(mod(face, SIDES.x), floor(face / SIDES.x));
  float side = float(textureSize(Sampler0, 0).y) / SIDES.y;
  return texture(Sampler0, (uv / REACH(side) * 0.5 + 0.5 + cell) / SIDES);
}

vec3 codecitySky(vec3 dir) {
  vec4 glow = uAuroraIntensity > 0.0 ? river(dir) : vec4(0.0);
  vec3 color = uSkyColor + glow.rgb * uAuroraIntensity;
  float full = glow.a;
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

// The city fades into the fog's color, so the sky does too, and clears above and below.
vec3 hazy(vec3 c, float up) {
  if (uFogStrength <= 0.0) return c;
  return mix(c, uFogColor, exp(-abs(up) / (uFogStrength * 0.25)));
}

// The night's own river by day, in the same place: pale clouds in its colors, lit by the sun.
vec3 dusty(vec3 day, vec3 d, vec3 low) {
  vec3 dust = aces(river(d).rgb * 1.8);
  float most = max(dust.r, max(dust.g, dust.b));
  vec3 tint = mix(mix(vec3(1.0), low, 0.5), dust / max(most, 0.001), 0.6);
  return mix(day, tint, uClouds * smoothstep(0.03, 0.8, most));
}

void main() {
  vec3 d = normalize(dir);
  vec3 c = aces(codecitySky(d));
  vec3 low = uDayLow, top = uDayTop;
  vec3 day = mix(low, top, pow(clamp(d.y, 0.0, 1.0), 0.55));
  day = mix(day, top * 0.55, smoothstep(0.0, 0.7, -d.y));
  if (uClouds > 0.0) day = dusty(day, d, low);
  float facing = dot(d, vec3(cos(uSunTurn), sin(uSunTurn), 0.0));
  float halo = pow(max(facing, 0.0), 6.0) * 0.28 + pow(max(facing, 0.0), 90.0) * 0.35;
  day += uSunGlow * halo;
  // What glows in the sky stays a faint veil over the day.
  c = 1.0 - (1.0 - c) * (1.0 - clamp(day, 0.0, 1.0));
  c = hazy(c, d.y);
  // Less than one shade of noise, so something this dark fades without edges.
  c += (hash13(vec3(gl_FragCoord.xy, 7.0)) - 0.5) / 255.0;
  fragColor = vec4(c, 1.0);
}
