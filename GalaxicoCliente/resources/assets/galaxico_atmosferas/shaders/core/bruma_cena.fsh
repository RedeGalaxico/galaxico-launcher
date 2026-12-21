#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec2 tela;
layout(location = 0) out vec4 fragColor;

void main() {
    float intensidade = ColorModulator.a;
    vec2 p = tela;
    p.x += 0.3 * sin(3.0 * p.y + 7.0 * intensidade);
    float faixas = sin(4.4 * p.x + 5.0 * p.y + 9.0 * intensidade);
    faixas *= sin(2.2 * p.x - 3.0 * p.y - 4.0 * intensidade);
    float periferia = clamp(dot(tela, tela) * 0.5, 0.0, 1.0);
    float cobertura = intensidade * (0.62 + 0.11 * faixas + 0.18 * periferia);
    vec3 cor = ColorModulator.rgb * (0.91 + 0.09 * faixas);
    fragColor = vec4(cor, cobertura);
}
