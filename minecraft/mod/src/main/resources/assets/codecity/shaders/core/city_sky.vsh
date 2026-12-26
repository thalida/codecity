#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fullscreen_triangle.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) out vec3 dir;

void main() {
    gl_Position = vec4(fullscreen_triangle_position(), 0.5, 1.0);
    vec4 view = inverse(ProjMat) * gl_Position;
    dir = inverse(mat3(ModelViewMat)) * (view.xyz / view.w);
}
