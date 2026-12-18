#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>
layout(location = 0) in vec3 orbitalRay;
layout(location = 0) out vec4 fragColor;

// Mesmo céu orbital do pacote oficial, aplicado ao fundo após o passe final do Iris.
// Todas as amostras usam direções tridimensionais, sem costura na linha do horizonte nem nos polos.
float hash(float p) {
    p=fract(p*.1031);
    p*=p+33.33;
    return fract(p*(p+p));
}
vec3 h3(vec3 p) {
    p=fract(p*vec3(.1031,.1030,.0973));
    p+=dot(p,p.yxz+33.33);
    return fract((p.xxy+p.yxx)*p.zyx);
}
float n3(vec3 p) {
    vec3 i=floor(p),u=fract(p); u=u*u*(3.-2.*u);
    float k=dot(i,vec3(1.,157.,113.));
    return mix(mix(mix(hash(k),hash(k+1.),u.x),mix(hash(k+157.),hash(k+158.),u.x),u.y),
               mix(mix(hash(k+113.),hash(k+114.),u.x),mix(hash(k+270.),hash(k+271.),u.x),u.y),u.z);
}
const mat3 spin=mat3(.00,.80,.60,-.80,.36,-.48,-.60,-.48,.64);
float neb(vec3 v) {
    float k=.0,w=.55;
    for(int i=0;i<5;i++){
        k+=n3(v)*w;
        v=spin*v*2.14+vec3(2.14,6.12,-3.17);
        w*=.48;
    }
    return k;
}
vec3 stars(vec3 d,float cells,float cutoff,float px,float seed) {
    vec3 grid=d*cells+seed, cell=floor(grid);
    vec3 id=h3(cell);
    vec3 q=fract(grid)-(.16+.68*id);
    float k=hash(dot(cell,vec3(31.,47.,71.))+seed);
    float size=mix(.62,1.28,id.x*id.y);
    float r=length(q)/cells;
    float w=max(.0008,px*.78);
    float intensity=smoothstep(cutoff,1.,k);
    float core=exp2(-1.6*pow(r/(size*w),2.));
    float halo=exp2(-1.2*pow(r/(size*w*3.8),2.));
    float peak=intensity*intensity;
    vec3 tint=mix(vec3(.46,.76,1.),vec3(.93,.97,1.),id.y);
    if (id.z>.87)tint=vec3(1.,.78,.48);
    return tint * (core*1.55+halo*.13*peak)*intensity;
}
// Poeira distante a 215–2417 blocos. Interseção do raio com células fixas do mundo.
// Usa a posição interpolada da câmera, inclusive ao frear, voar de ré e girar.
// Mantém a parte inteira separada até a redução para não vibrar em coordenadas altas.
vec3 grains(vec3 d,float pixel) {
    // Em 26.3 o deslocamento é piso(posição) - posição. Subtrair recupera a
    // fração positiva da câmera. Somá-lo inverte a poeira entre blocos.
    vec3 origin=vec3(CameraBlockPos & ivec3(131071))-CameraOffset;
    vec3 start=origin/512.;
    vec3 cell=floor(start);
    vec3 inc=sign(d);
    vec3 stepSize=1./max(abs(d),vec3(.00001));
    vec3 crossing=(.5+inc*(.5-fract(start)))*stepSize;
    vec3 light=vec3(0.);
    for (int i=0;i<10;++i) {
        vec3 seed=h3(mod(cell,256.)+vec3(25.4,37.3,89.8));
        vec3 delta=cell-start+.13+.74*seed;
        float z=dot(d,delta);
        float r=length(delta-d*z);
        float w=max(.0011+.0009*seed.z,pixel*.65*z);
        float q=r/w;
        float fade=smoothstep(.42,.95,z)*(1.-smoothstep(3.05,4.72,z));
        float value=fade*(.47+.55*seed.y);
        vec3 tint=seed.x>.915?vec3(1.,.78,.47):mix(vec3(.37,.7,1.),vec3(.93,.99,1.),seed.z);
        light+=value*tint*(exp2(-q*q*1.31)+.075*exp2(-q*q*.16));
        float edge=min(crossing.x,min(crossing.y,crossing.z));
        if(edge>4.82)break;
        vec3 axes=step(crossing,vec3(edge));
        cell+=axes*inc;
        crossing+=axes*stepSize;
    }
    return light;
}

vec3 orbita(vec3 d) {
    float pixel=max(length(dFdx(d)),length(dFdy(d)));
    vec3 p=d+vec3(4.33,9.21,1.28);
    float knots=neb(3.9*p);
    float broad=dot(d,normalize(vec3(.29,.94,-.14))) + .42*(knots-.48);
    float dust=neb(14.*p+knots*.64);
    float v=broad+.19*(dust-.48);
    float band=exp2(-22.*v*v);
    float rim=exp2(-112.*v*v);
    float mask=clamp(.18+1.7*(dust-.23),0.,1.);
    float blue=smoothstep(-.88,.53,d.x+.58*d.z+knots*.63);
    vec3 fog=mix(vec3(.44,.19,.59),vec3(.03,.52,.74),blue);
    vec3 deep=vec3(.009,.016,.049)+vec3(.028,.044,.078)*knots;
    float curl=neb(29.*p+vec3(1.5*dust,knots*.36,dust));
    float light=smoothstep(.27,.81,knots*.38+dust*.4+curl*.22);
    float lane=smoothstep(.29,.66,curl*.42+dust*.58);
    vec3 c=deep+fog*(.14*band+.56*rim*light)*mask*(.25+lane);
    c+=vec3(.34,.46,.63)*exp2(-155.*v*v)*pow(light,2.4)*1.6;
    c+=vec3(.39,.13,.28)*pow(max(0.,1.-abs(v+.09)*3.2),3.)*light*light*knots;
    c+=stars(d,38.,.921,pixel,8.);
    c+=stars(d,79.,.816,pixel,49.)*.62;
    c+=stars(d,158.,.80,pixel,12.)*(.11+.30*band*mask);
    c+=stars(d,281.,.66,pixel,59.)*.17*band;
    return c+grains(d,pixel);
}
void main() {
    gl_FragDepth = 0.0;
    fragColor = vec4(orbita(normalize(orbitalRay)), 1.0);
}
