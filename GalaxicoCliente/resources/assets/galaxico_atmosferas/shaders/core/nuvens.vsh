#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection { mat4 ProjMat; };

layout(location = 0) in vec3 Position;
layout(location = 0) out vec3 direcao;

void main(){
    direcao=Position;
    // O cubo tem um bloco de raio. Sem o w=0, o passo do "balanço da visão", que vem na projeção,
    // deslocaria o céu inteiro. Uma direção no infinito só recebe a rotação.
    gl_Position=ProjMat*ModelViewMat*vec4(Position,0.0);
    gl_Position.z=0.5*gl_Position.w;
}
