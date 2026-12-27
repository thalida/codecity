#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fullscreen_triangle.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) out vec3 dir;

void main() {
    gl_Position = vec4(fullscreen_triangle_position(), 0.5, 1.0);
    // Leaves out the matrix's shift, which is how the game sways the view while walking:
    // the sky is too far away for that to move it.
    mat3 turn = mat3(ProjMat[0].xyw, ProjMat[1].xyw, ProjMat[2].xyw);
    dir = inverse(mat3(ModelViewMat)) * inverse(turn) * vec3(gl_Position.xy, 1.0);
}
