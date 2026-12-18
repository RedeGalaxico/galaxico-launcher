#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;
layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 cor = texture(Sampler0, texCoord) * ColorModulator;
    if (cor.a <= 0.0) discard;
    // O RenderPearl usa profundidade reversa. Zero é o fundo que a cena deixou livre.
    gl_FragDepth = 0.0;
    fragColor = cor;
}
