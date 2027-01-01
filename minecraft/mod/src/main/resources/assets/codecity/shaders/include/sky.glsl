// What the sky and the picture of its river share.

#include <minecraft:dynamictransforms.glsl>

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

// The picture holds the six sides of a cube, three by two, each reaching a little past its edges
// so no line shows where two meet.
const vec2 SIDES = vec2(3.0, 2.0);
#define REACH(side) (1.0 + 4.0 / (side))

vec2 cubeUV(vec3 d, out float face) {
  vec3 a = abs(d);
  vec2 uv;
  if (a.x >= a.y && a.x >= a.z)      { uv = d.yz / a.x; face = d.x > 0.0 ? 0.0 : 1.0; }
  else if (a.y >= a.z)               { uv = d.xz / a.y; face = d.y > 0.0 ? 2.0 : 3.0; }
  else                               { uv = d.xy / a.z; face = d.z > 0.0 ? 4.0 : 5.0; }
  return uv;
}
