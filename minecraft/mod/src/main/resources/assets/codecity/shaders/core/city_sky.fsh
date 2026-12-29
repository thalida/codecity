#version 330
#extension GL_ARB_separate_shader_objects : require

// CodeCity's own sky, from app/src/city/components/sky/sky.frag.glsl: stars that twinkle
// and a faint aurora, all the way round. The tone mapping is what the web app ends with.

#include <minecraft:globals.glsl>
#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec3 dir;
layout(location = 0) out vec4 fragColor;

// CitySky puts CodeCity's settings where Minecraft has a color, an offset and a texture's matrix.
#define uSkyColor linear(ColorModulator.rgb)
#define uAuroraIntensity ColorModulator.a
#define uStarDensity ModelOffset.x
#define uStarGlow ModelOffset.y
// How many squares the nebula has along a side of the cube around the city, or 0 for none.
#define uCells ModelOffset.z
#define uSteps TextureMat[1].x
#define uGreen TextureMat[1].y
#define uFogColor TextureMat[0].rgb
#define uFogStrength TextureMat[0].a

const float uStarSize = 0.15;
const float uStarBrightness = 1.2;
const float uTwinkleSpeed = 0.5;
const float uTwinkleAmplitude = 1.0;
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
float auroraHash(vec3 p) {
  p = fract(p * 0.3183099 + 0.1);
  p *= 17.0;
  return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}
float auroraNoise(vec3 x) {
  vec3 i = floor(x), f = fract(x);
  f = f * f * (3.0 - 2.0 * f);
  return mix(mix(mix(auroraHash(i + vec3(0.0, 0.0, 0.0)), auroraHash(i + vec3(1.0, 0.0, 0.0)), f.x),
                 mix(auroraHash(i + vec3(0.0, 1.0, 0.0)), auroraHash(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
             mix(mix(auroraHash(i + vec3(0.0, 0.0, 1.0)), auroraHash(i + vec3(1.0, 0.0, 1.0)), f.x),
                 mix(auroraHash(i + vec3(0.0, 1.0, 1.0)), auroraHash(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z);
}
float auroraFbm(vec3 p) {
  float v = 0.0, a = 0.5;
  for (int i = 0; i < 5; i++) { v += a * auroraNoise(p); p = p * 2.0 + 11.3; a *= 0.5; }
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

// The middle of the square a direction is in.
vec3 pixelated(vec3 d) {
  if (uCells <= 0.0) return d;
  float cells = max(1.0, floor(uCells));
  float face;
  vec2 uv = (floor(starCubeUV(d, cells, face)) + 0.5) / cells * 2.0 - 1.0;
  float way = mod(face, 2.0) == 0.0 ? 1.0 : -1.0;
  if (face < 2.0) return normalize(vec3(way, uv));
  if (face < 4.0) return normalize(vec3(uv.x, way, uv.y));
  return normalize(vec3(uv, way));
}

vec3 codecitySky(vec3 dir) {
  vec3 color = uSkyColor;
  if (uAuroraIntensity > 0.0) {
    // Bluer than the gem's own, which turns a murky green this dark.
    const vec3 GEM_BLUE    = vec3(0.120, 0.360, 1.000);
    const vec3 GEM_PURPLE  = vec3(0.600, 0.251, 1.000);
    const vec3 GEM_MAGENTA = vec3(1.000, 0.200, 0.549);
    const vec3 GEM_LIME    = vec3(0.749, 1.000, 0.200);

    const float SCALE = 1.6;

    vec3 p = pixelated(dir) * SCALE;
    float t = uTime * 0.006;
    vec3 q = vec3(
      auroraFbm(p + vec3(0.0, t, 0.0)),
      auroraFbm(p + vec3(5.2, 1.3, 2.8) - vec3(0.0, t, 0.0)),
      auroraFbm(p + vec3(1.7, 9.2, 4.4))
    );
    vec3 r = vec3(
      auroraFbm(p + 2.0 * q + vec3(1.7, 9.2, 0.0) + 0.5 * t),
      auroraFbm(p + 2.0 * q + vec3(8.3, 2.8, 5.1)),
      auroraFbm(p + 2.0 * q + vec3(2.9, 6.3, 1.2))
    );
    float f = auroraFbm(p + 2.0 * r);
    float h = clamp(0.5 + 1.0 * (r.x - 0.5) + 0.6 * (q.y - 0.5), 0.0, 1.0);
    h = floor(h * 2.0 * uSteps + 0.5) / (2.0 * uSteps);
    vec3 gem = GEM_BLUE;
    gem = mix(gem, GEM_PURPLE, smoothstep(0.12, 0.40, h));
    gem = mix(gem, GEM_MAGENTA, smoothstep(0.40, 0.66, h));
    gem = mix(gem, GEM_LIME, smoothstep(1.0 - 0.34 * uGreen, 1.0, h) * step(0.001, uGreen));
    // Clear steps, since a faint blend of colors goes muddy in the dark.
    float energy = floor(smoothstep(0.42, 0.85, f) * uSteps + 0.5) / uSteps;

    color += gem * (energy * uAuroraIntensity);
  }
  if (uStarDensity > 0.0) {
    const float STAR_CELLS = 160.0;
    float face;
    vec2 sv = starCubeUV(dir, STAR_CELLS, face);
    vec3 seed = vec3(floor(sv), face);
    vec2 inCell = fract(sv);
    float h = hash13(seed);
    if (h > 1.0 - uStarDensity) {
      vec3 rnd = hash33(seed);
      vec2 starCenter = rnd.xy;
      float distToCenter = length(inCell - starCenter);
      float r = max(uStarSize, 1e-4);
      float circle = 1.0 - smoothstep(r * 0.5, r, distToCenter);
      if (circle > 0.0) {
        float phase = rnd.z;
        float br = hash13(seed + vec3(19.7, 4.3, 7.1));
        float baseBright = mix(0.08, 0.6, br * br);
        float starAmt = uStarBrightness * uStarGlow * circle * baseBright;
        {
          const float PHASE_SPEED_BIAS = 0.5;
          const float TAU = 6.2831853;
          float t = sin(uTime * uTwinkleSpeed * (PHASE_SPEED_BIAS + phase) + phase * TAU);
          float mod_ = 1.0 + t * uTwinkleAmplitude;
          starAmt *= max(mod_, 0.0);
        }
        color += vec3(starAmt);
      }
    }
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
  fragColor = vec4(hazy(aces(codecitySky(d)), d.y), 1.0);
}
