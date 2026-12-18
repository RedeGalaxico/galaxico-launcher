#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) out vec3 orbitalRay;

void main() {
    vec2 canto = vec2((gl_VertexIndex == 1) ? 3.0 : -1.0, (gl_VertexIndex == 2) ? 3.0 : -1.0);
    vec4 vista = inverse(ProjMat) * vec4(canto, 0.5, 1.0);
    orbitalRay = transpose(mat3(ModelViewMat)) * vista.xyz;
    gl_Position = vec4(canto, 0.5, 1.0);
}
