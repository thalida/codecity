#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>
#include <minecraft:globals.glsl>
layout(location = 0) in vec3 Position;
layout(location = 0) out vec3 dir;
void main() {
    vec2 at = length(Position.xz) < 1.0 ? vec2(0.0) : normalize(Position.xz) * 4.0;
    vec4 v = inverse(ProjMat) * vec4(at, 0.5, 1.0);
    dir = inverse(mat3(ModelViewMat)) * (v.xyz / v.w);
    gl_Position = vec4(at, 0.5, 1.0);
}
