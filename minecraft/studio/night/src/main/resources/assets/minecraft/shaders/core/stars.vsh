#version 330
#extension GL_ARB_separate_shader_objects : require
layout(location = 0) in vec3 Position;
void main() { gl_Position = vec4(2.0, 2.0, 2.0, 1.0); }
