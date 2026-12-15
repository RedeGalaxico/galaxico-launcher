#version 330
#extension GL_ARB_separate_shader_objects : require
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection { mat4 ProjMat; };

uniform sampler2D Sampler0;
layout(location = 0) in vec3 direcao;
layout(location = 0) out vec4 fragColor;

void main(){
    vec3 raio=normalize(direcao);
    float escala=TextureMat[0].x, largura=TextureMat[0].y;
    float dy=abs(raio.y)<0.00001?0.00001:raio.y;
    vec2 limites=(ModelOffset.y+vec2(-.5,.5)*largura)/dy;
    float inicio=max(TextureMat[0].z,min(limites.x,limites.y));
    float fim=min(TextureMat[0].w,max(limites.x,limites.y));
    if(fim<=inicio)discard;
    float lado=float(textureSize(Sampler0,0).x)/4.;
    int limite=int(TextureMat[1].x);
    int passos=min(limite, max(4,int(ceil((fim-inicio)*11./largura))));
    float salto=(fim-inicio)/float(passos);
    // Fase estratificada e estável para não desenhar linhas no horizonte.
    float fase=fract(52.982*fract(dot(gl_FragCoord.xy,vec2(.06711056,.00583715))));
    float t=inicio+(.12+.76*fase)*salto;
    float alfa=0.,primeiro=0.;
    vec3 cor=vec3(0.);
    for(int i=0;i<passos;i++,t+=salto){
        vec3 local=raio*t;
        float y=clamp((local.y-ModelOffset.y)/largura+.5,0.,.99999)*16.;
        float celula=floor(y);
        vec2 bloco=vec2(mod(celula,4.),floor(celula*.25));
        vec2 uv=fract(ModelOffset.xz+local.xz*escala);
        vec4 amostra=textureLod(Sampler0,(bloco+(1.+uv*(lado-2.))/lado)*.25,0.);
        vec2 dado=mix(amostra.rb,amostra.ga,fract(y));
        if(dado.x<.009)continue;
        float longe=smoothstep(290.,1080.,t);
        float peso=dado.x*(1.-longe);
        if(primeiro==0.)primeiro=max(inicio,t-.42*salto);
        float a=(1.-alfa)*(1.-exp2(-peso*6.5*ColorModulator.a*min(salto/largura,.48)));
        float luz=dado.y;
        vec3 tom=mix(vec3(.35,.46,.64),vec3(1.12,1.09,1.03),smoothstep(.24,1.,luz));
        cor+=mix(tom,vec3(.76,.84,.99),longe*.50)*a;
        alfa+=a;
        if(alfa>.985)break;
    }
    if(alfa<.002)discard;
    vec4 clip=ProjMat*ModelViewMat*vec4(raio*primeiro,1.);
    gl_FragDepth=clip.z/clip.w;
    fragColor=vec4(cor*ColorModulator.rgb/alfa,alfa);
}
