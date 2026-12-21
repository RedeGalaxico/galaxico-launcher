#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) out vec2 tela;

void main() {
    tela = vec2(gl_VertexIndex == 1 ? 3.0 : -1.0, gl_VertexIndex == 2 ? 3.0 : -1.0);
    gl_Position = vec4(tela, 0.0, 1.0);
}
