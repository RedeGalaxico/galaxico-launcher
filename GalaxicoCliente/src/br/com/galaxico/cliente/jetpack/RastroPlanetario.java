package br.com.galaxico.cliente.jetpack;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Efeito em unidades do modelo, medido no flange de saída de UM motor. */
final class RastroPlanetario {
    private static final float TAU=6.28318531f;
    private static final float[] ALCANCE={22,24,27,33,28,30,22,39};
    private static final float[] RAIO={3.15f,4.27f,3.8f,4.18f,3.73f,3.08f,3.86f,3.50f};
    private final VertexConsumer out;
    private final Matrix4f m;
    private final float t,r,L,fade,forca;
    private final int seed,detalhe;
    private final Vector3f[] pool=new Vector3f[64];
    private int index;
    private final Vector3f n=new Vector3f(),aux=new Vector3f();

    RastroPlanetario(VertexConsumer out,Matrix4f base,int id,int lado,float tempo,float power,float boost,float leme,float pitch,int lod){
        this.out=out;this.m=base;
        seed=7919*id+lado*733;detalhe=lod;
        t=tempo+lado*.237f;forca=power;
        fade=ImpulsoVisual.ease(power/.17f);
        r=RAIO[id]*ImpulsoVisual.largura(power);
        L=ALCANCE[id]*power*(1+.15f*boost)*(1+lado*leme*.12f);
        m.rotateY(-leme*.075f).rotateX(pitch*.06f);
    }
    private static float sin(float a){return (float)Math.sin(a);}
    private static float cos(float a){return (float)Math.cos(a);}
    private static float cycle(float u){return u-(float)Math.floor(u);}
    private float rnd(int i){return FogoJato.hash(i,seed,17);}
    private int color(int rgb,float a){return (Math.clamp((int)(a*fade*255),0,255)<<24)|rgb;}
    private void vertex(Vector3f v,int c){
        out.addVertex(v.x,v.y,v.z,c,.5f,.5f,OverlayTexture.NO_OVERLAY,LightCoordsUtil.FULL_BRIGHT,0,.92f,.392f);
    }
    private Vector3f vec(){
        int k=(index++)&63;
        if(pool[k]==null)pool[k]=new Vector3f();
        return pool[k];
    }
    private Vector3f p(float x,float y,float z){return m.transformPosition(vec().set(x,y,z));}
    private Vector3f radial(float ang,float d,float z){return p(cos(ang)*d,sin(ang)*d,z);}
    private void quad(Vector3f a,Vector3f b,Vector3f c,Vector3f d,int ca,int cb){
        b.sub(a,n).cross(c.sub(a,aux));
        if(n.dot(a)<0){vertex(a,ca);vertex(b,ca);vertex(c,cb);vertex(d,cb);}
        else{vertex(d,cb);vertex(c,cb);vertex(b,ca);vertex(a,ca);}
    }
    // Faixas orientadas para a câmera. Os extremos permanecem no espaço 3D do motor.
    private void line(Vector3f a,Vector3f b,float w,float v,int ca,int cb){
        b.sub(a,aux).cross(a);
        if(aux.lengthSquared()<1e-10f)return;
        aux.normalize(.159375f);
        quad(vec().set(a).fma(w,aux),vec().set(a).fma(-w,aux),vec().set(b).fma(-v,aux),vec().set(b).fma(v,aux),ca,cb);
    }
    private void bead(Vector3f a,float size,int rgb,float alpha,float stretch){
        float w=.159375f*size,h=w*stretch;
        int co=color(rgb,alpha);
        quad(vec().set(a).add(-w,0,0),vec().set(a).add(0,h,0),vec().set(a).add(w,0,0),vec().set(a).add(0,-h,0),co,co);
    }
    private void glint(Vector3f a,float size,int rgb,float alpha){
        bead(a,size,rgb,alpha*.85f,.19f);bead(a,size*.19f,0xfffdeb,alpha,5.4f);
    }
    private void ring(float z,float rad,float thickness,float twist,int rgb,float alpha,int slices,int skip){
        int co=color(rgb,alpha);
        for(int i=0;i<slices;i++){
            if(skip>0&&i%skip==0)continue;
            float a=twist+i*TAU/slices,b=a+TAU/slices;
            line(radial(a,rad,z),radial(b,rad,z),thickness,thickness,co,co);
        }
    }
    // A silhueta e as ondulações mudam de acordo com o fluido.
    private void flow(int mode,float len,float radius,int c0,int c1,float a){
        int seg=detalhe==1?14:8, faces=detalhe==1?10:6;
        Vector3f[] last=new Vector3f[faces],next=new Vector3f[faces];
        int before=0;
        for(int i=0;i<=seg;i++){
            float u=(float)i/seg,z=u*len,w=TAU*(u*2.6f-t*1.72f);
            float x=0,y=0,d=radius;
            if(mode==2){
                x=.66f*u*sin(w*.5f);y=-u*u*(2.4f-1.6f*forca)+.53f*u*cos(w*.5f);
                d*=1-.24f*u+.10f*sin(w);
            }else if(mode==4){
                x=.75f*u*sin(w);y=.8f*u*cos(w);
                d*=.58f+.35f*cos(w)+.12f*(1-u);
            }else if(mode==0)d*=1-.41f*u+.08f*sin(w);
            else if(mode==1)d*=1-.09f*sin(w);
            else d*=1-.78f*u;
            for(int k=0;k<faces;k++){
                float v=TAU*k/faces,dd=d;
                if(mode==2)dd+=.36f*sin(v*3+w+u*2)+.23f*u*sin(w*2-v*2);
                next[k]=p(x+dd*cos(v),y+dd*sin(v),z);
            }
            int col=color(mix(c0,c1,u),a*(1-u*u));
            if(i>0)for(int k=0;k<faces;k++){
                int h=(k+1)%faces;
                quad(last[k],last[h],next[h],next[k],before,col);
            }
            var temp=last;last=next;next=temp;before=col;
        }
    }
    private static int mix(int a,int b,float k){
        int l=Math.clamp((int)(k*256),0,256),h=256-l;
        return ((((a&0xff00ff)*h+(b&0xff00ff)*l)>>>8)&0xff00ff)|((((a&0xff00)*h+(b&0xff00)*l)>>>8)&0xff00);
    }
    void desenhar(int id){
        // Anéis, folhas e gotas também nascem no bocal.
        float partida=ImpulsoVisual.ease(forca/.18f);
        m.scale(.35f+.65f*partida,.35f+.65f*partida,1);
        switch(id){
            case 0->naris();
            case 1->ferrum();
            case 2->pelagia();
            case 3->brasas();
            case 4->umbra();
            case 5->aurea();
            case 6->viridia();
            case 7->aster();
        }
    }
    // Pulsos de luz fria da lente do Farol. Os anéis viajam a partir da borda.
    void farol(boolean re){
        float len=re?10.2f*forca:L;
        if(re)m.scale(1,1,-1);
        flow(0,len,.37f*r,0xf7ffff,0x2b77fc,.65f);
        for(int i=0;i<3;i++){
            float u=cycle(.86f*t+i/3f),a=.72f*(1-u);
            float size=r*(re?1.25f+.48f*u:.84f-.51f*u);
            ring(u*len,size,.15f,-t*.52f,0x65edff,a,28,7);
            ring(u*len+.24f*forca,size*.89f,.075f,t*.75f,0xc5eeff,.85f*a,24,6);
        }
    }
    private void naris(){
        // Turbilhão curto de areia fina e um eixo turquesa, como o motor de campo.
        flow(0,L*.66f,r*.52f,0xcafffa,0x17c7dc,.48f);
        flow(0,L*.84f,r,0xfdb567,0xa66137,.16f);
        for(int i=0;i<64/detalhe;i++){
            float u=cycle(t*(.84f+rnd(i)*.84f)+rnd(i+71)),a=TAU*rnd(i+100)+u*3.2f;
            float d=r*(.38f+rnd(i+173)*.63f+u*.85f);
            int col=i%4==0?0xffe1a5:i%3==0?0xc07941:0xf3b758;
            float w=.12f+rnd(i+311)*.25f;
            var pos=radial(a,d,L*u);
            bead(pos,w,col,1-u*u,.94f);
            if(i%4==0)line(pos,radial(a+.08f,d+.09f,L*(u+.068f)),w*.6f,.01f,color(col,.8f*(1-u)),color(col,0));
        }
    }
    private void ferrum(){
        // Golpes de pressão e limalha de metal incandescente.
        float beat=cycle(t*3.1f);
        flow(1,L*.68f,r*.82f,0xffde99,0x98452b,.16f);
        for(int i=0;i<3;i++){
            float u=(i+beat)/3,d=r*(.74f+.5f*u);
            ring(u*L*.78f,d,.34f,0,0xff721d,.94f*(1-u),18,3);
            ring(u*L*.78f+.33f,d,.13f,0,0xffedbf,.86f*(1-u),18,3);
        }
        for(int i=0;i<40/detalhe;i++){
            float u=cycle(t*(1.04f+1.29f*rnd(i))+rnd(65+i)),a=TAU*rnd(139+i),v=rnd(232+i);
            float d=r*(.24f+v*.71f+u*u*(.42f+rnd(i+51))),z=u*L*(.69f+v*.5f);
            float y=sin(a)*d-u*u*3.3f;
            var base=p(cos(a)*d,y,z);
            line(base,p(cos(a)*(d+.24f),y-.53f*u,z+L*(.043f+v*.125f)),.125f,.01f,color(0xffeea0,1-u*u),color(0xff640e,.12f));
            bead(base,.19f,0xff9a29,1-u,1);
        }
    }
    private void bubble(Vector3f center,float size,float alpha){
        int n=8;float rad=size*.159375f;
        for(int i=0;i<n;i++){
            float a=TAU*i/n,b=TAU*(i+1)/n;
            int col=color(i==2||i==3?0xf0ffff:0x6ce9ff,(i==2||i==3?.94f:.57f)*alpha);
            quad(vec().set(center).add(cos(a)*rad,sin(a)*rad,0),vec().set(center).add(cos(b)*rad,sin(b)*rad,0),
              vec().set(center).add(cos(b)*rad*.71f,sin(b)*rad*.71f,0),vec().set(center).add(cos(a)*rad*.71f,sin(a)*rad*.71f,0),col,col);
        }
        bead(vec().set(center).add(-.35f*rad,.35f*rad,0),size*.2f,0xffffff,alpha,1);
    }
    private void pelagia(){
        // Água: coluna larga, cristas móveis de espuma e gotas que se desprendem.
        m.scale(1.23f,.85f,1);
        flow(2,L*.96f,r*.92f,0x10cede,0x067bdf,.39f);
        flow(2,L*.8f,r*.58f,0x9ffff8,0x00a9f8,.40f);
        for(int j=0;j<7;j++){
            float phi=TAU*j/7;
            Vector3f prev=null;
            for(int k=0;k<=13;k++){
                float u=k/13f,w=u*13.3f-t*8+phi,a=phi+u*1.07f+.21f*sin(w);
                float d=r*(.91f-.15f*u+.1f*sin(w+phi));
                var v=p(d*cos(a),d*sin(a)-2.1f*u*u,L*u*(.86f+.07f*sin(phi+t*4)));
                float width=.11f+.20f*(.5f+.5f*cos(w));
                if(prev!=null)line(prev,v,width,width*.8f,color(0xcefffd,(1-u)*.81f),color(0x60f9ff,(1-u)*.7f));
                prev=v;
            }
        }
        for(int i=0;i<54/detalhe;i++){
            float u=cycle(rnd(i)+t*(.85f+.71f*rnd(90+i))),a=TAU*rnd(102+i)+.57f*u;
            float d=r*(.75f+u*(.26f+.89f*rnd(188+i))),z=u*L*1.27f;
            float x=d*cos(a),y=d*sin(a)-3.1f*u*u;
            var v=p(x,y,z);
            float size=.18f+.43f*rnd(i+326),alpha=sin(u*3.14159f);
            if(i%3==0&&detalhe==1)bubble(v,size*1.28f,alpha);
            else{
                bead(v,size,0xc5ffff,alpha,1.1f);
                line(v,p(x+.12f*cos(a),y-.34f*u,z+size*2.4f),size*.61f,.02f,color(0x74eafa,alpha),color(0x54d5ff,alpha*.12f));
            }
        }
    }
    private void brasas(){
        for(int i=0;i<31/detalhe;i++){
            float u=cycle(rnd(i)+t*(1.22f+.84f*rnd(80+i))),a=TAU*rnd(i+113);
            float d=r*(.62f+u*(.47f+.64f*rnd(i+317))),z=L*u*1.12f;
            float x=d*cos(a),y=d*sin(a)+1.7f*u*u;
            var v=p(x,y,z);
            float s=.14f+.25f*rnd(34+i);
            line(v,p(x+.14f*cos(a),y+.31f*u,z+.95f),s,s*.21f,color(i%3==0?0xffdc57:0xff8527,1-u*u),color(0xd82b08,(1-u)*.67f));
        }
    }
    private void umbra(){
        // Arcos entre bolsões de plasma violeta. As descargas avançam pelo mesmo eixo.
        flow(4,L,r,0xa833ff,0x5819e4,.37f);
        flow(4,L*.94f,r*.5f,0xffdafa,0xc05aff,.64f);
        for(int i=0;i<4;i++){
            float u=cycle(i*.25f+t*.66f);
            var v=p(.58f*sin(9*u+t),.53f*cos(9*u+t),L*u);
            float rad=r*(1-.72f*u);
            bead(v,rad*1.25f,0x6412d9,.34f*(1-u),1);
            bead(v,rad*.68f,0xb642ff,.82f*(1-u),1);
            bead(v,rad*.34f,0xf6dcff,1-u,1);
        }
        for(int j=0;j<(detalhe==1?5:3);j++){
            var prev=radial(j*TAU/5,r*.8f,0);
            for(int k=1;k<=18;k++){
                float u=k/18f,w=u*14-t*7,z=L*u;
                float a=j*TAU/5+u*6.7f-t*3.8f+.31f*sin(77*u+t*22+j);
                float d=r*(.58f+.33f*cos(w)+.23f*sin(k*14.27f-j+t*18))*(1-.49f*u);
                var v=p(cos(a)*d+.72f*u*sin(w),sin(a)*d+.73f*u*cos(w),z);
                float opacity=(1-u*u)*(.84f+.16f*sin(28*t+j));
                int violet=color(0x9832fc,opacity*.67f),white=color(j%2==0?0xf3cfff:0xd790ff,opacity);
                line(prev,v,.38f,.3f,violet,violet);
                line(prev,v,.145f,.102f,white,white);
                if((k+3*j)%7==0)glint(v,.75f,0xff95ff,opacity);
                prev=v;
            }
        }
    }
    private void aurea(){
        // Um feixe de luz atravessa um trem de anéis solares.
        flow(5,L,r*.65f,0xfffde7,0xfbbf20,.42f);
        var origem=p(0,0,0);var fim=p(0,0,L);
        line(origem,fim,r*.32f,.08f,color(0xffffcd,.95f),color(0xffd55d,.02f));
        for(int i=0;i<5;i++){
            float u=cycle(t*.66f+i*.2f),z=u*L,rad=r*(1.17f+.27f*sin(4.5f*u))*(1-.48f*u);
            float a=t*1.7f+i*.6f,weight=(1-u*u);
            ring(z,rad,.15f,a,0xffdc50,weight,24,0);
            ring(z+.27f,rad*.92f,.068f,-a,0xfff8cc,weight,24,4);
            for(int j=0;j<4;j++)glint(radial(a+TAU*j/4,rad,z),.9f,0xffcd33,weight);
        }
        for(int j=0;j<12;j++){
            float a=TAU*j/12+t*.45f;
            line(radial(a,r*.84f,.34f),radial(a,r*1.22f,1.58f),.24f,.01f,color(0xffb516,.98f),color(0xffef89,.6f));
        }
    }
    private void leaf(float x,float y,float z,float a,float scale,float u,int j){
        // Duas metades dobradas sobre a nervura com rotação da folha durante o voo.
        float w=scale*.62f,dx=cos(a)*w,dy=sin(a)*w;
        float ex=-dy*.86f,ey=dx*.86f,tilt=.46f*sin(11*t+j);
        var tail=p(x-ex,y-ey,z-scale*1.26f);
        var tip=p(x+ex,y+ey,z+scale*1.38f);
        var left=p(x-dx,y-dy,z+scale*tilt);
        var right=p(x+dx,y+dy,z-scale*tilt);
        var vein=p(x+dx*.13f+ex*.34f,y+dy*.13f+ey*.34f,z-.09f*scale);
        float alpha=Math.min(1,(1-u)*3.6f);
        int c=color(j%2==0?0x86f642:0x36db82,alpha),d=color(0x098353,alpha),v=color(0xe9ffa1,alpha);
        quad(tail,left,tip,vein,c,c);quad(tail,vein,tip,right,d,d);
        line(tail,vein,.04f,.095f,v,v);line(vein,tip,.095f,.01f,v,c);
    }
    private void viridia(){
        for(int j=0;j<3;j++){
            float angle=j*TAU/3-t*2.6f;
            var prev=radial(angle,r*.71f,0);
            for(int k=1;k<=16;k++){
                float u=k/16f,a=angle+u*5.3f,d=r*(.67f+.24f*sin(9*u-t*4)+.21f*u);
                var v=radial(a,d,L*u);
                float w=.83f*(1-u)+.07f;
                line(prev,v,w,w*.94f,color(0x17ec9e,.47f*(1-u)),color(0x14ac6d,.33f*(1-u)));
                line(prev,v,w*.31f,w*.25f,color(0xccff8a,1-u),color(0x62f154,1-u));prev=v;
            }
        }
        for(int j=0;j<11/detalhe;j++){
            float u=cycle(rnd(j)+t*(.65f+.36f*rnd(j+22))),a=j*TAU/3+u*4.64f-t*2.6f;
            float d=r*(.6f+.71f*u),s=(1.08f+.62f*rnd(j+16))*Math.min(1,u*6);
            leaf(cos(a)*d,sin(a)*d+u*u,L*u*1.17f,a+t*3.6f,s,u,j);
        }
        for(int i=0;i<41/detalhe;i++){
            float u=cycle(rnd(i+42)+t*(.71f+rnd(i+76))),a=TAU*rnd(i+16)+u*2.5f;
            float d=r*(.38f+rnd(i+29)+u*.42f);
            bead(radial(a,d,u*L*1.15f),.11f+.2f*rnd(i),i%2==0?0xe7ff79:0xffdd4d,sin(u*3.14159f),1.04f);
        }
    }
    private void aster(){
        // Flama azul comprida com faíscas estelares que escapam pelo contorno.
        for(int i=0;i<22/detalhe;i++){
            float u=cycle(rnd(i)+t*(1.02f+.67f*rnd(i+53))),a=TAU*rnd(i+36)+u;
            float d=r*(.73f+.64f*rnd(79+i))*(1-.4f*u);
            var v=radial(a,d,L*u);
            line(v,radial(a+.03f,d,L*(u+.12f)),.14f,.016f,color(0x69ccff,.94f*(1-u)),color(0x2e68ff,0));
            if(i%3==0)glint(v,.77f,0xa5e0ff,sin(u*3.14159f));
        }
    }
    // O plano z=0 é a entrada de cada motor. Z positivo aponta para a proa neste passe.
    private static final float[] INICIO={-1.39f,-2.35f,-2.39f,-1.67f,-1.55f,-2.78f,-3.44f,-1.59f};
    static float boca(int id){return INICIO[id];}
    void reverso(int id,int lado){
        float s=forca;
        m.scale(1,1,-s);
        switch(id){
            case 0->areia(lado);
            case 1->pressao();
            case 2->espuma();
            case 3->fornalha();
            case 4->eclipse();
            case 5->orbe(lado);
            case 6->seiva();
            // O fogo da Aster sai dos dois cubos rotativos de cada nacele.
        }
    }
    private void areia(int lado){
        // Náris: o fluxo das pás varre poeira e desenha três trilhas em espiral.
        for(int j=0;j<3;j++){
            float a=TAU*j/3+lado*t*3.5f;
            var prev=radial(a,3.15f,0);
            for(int k=1;k<=10;k++){
                float u=k*.1f;
                var v=radial(a-lado*1.9f*u,3.15f+2.5f*u,7.2f*u);
                line(prev,v,.21f*(1-u)+.045f,.13f*(1-u),color(0x6aefef,(1-u)*.82f),color(0xffe29b,(1-u)*.68f));
                prev=v;
            }
        }
        for(int i=0;i<52/detalhe;i++){
            float u=cycle(rnd(i)+t*(1.05f+.75f*rnd(i+76))),a=TAU*rnd(i+16)+lado*1.75f*u;
            float d=2.4f+2.5f*rnd(i+29)+2.5f*u;
            bead(radial(a,d,u*9),.16f+.21f*rnd(i),i%3==0?0xffe698:0xe39549,1-u*u,1.02f);
        }
    }
    private void pressao(){
        // Ferrum: coroas segmentadas ejetam limalha em pulsos curtos.
        for(int j=0;j<3;j++){
            float u=cycle(t*1.18f+j/3f),d=4.18f+.94f*u;
            ring(.22f+7.4f*u,d,.29f*(1-u)+.06f,j*.262f,0xff7224,.88f*(1-u*u),24,3);
            ring(.45f+7.4f*u,d,.095f,j*.262f,0xffdf8a,.95f*(1-u*u),24,3);
        }
        for(int i=0;i<26/detalhe;i++){
            float u=cycle(rnd(i)+t*1.63f),a=TAU*rnd(i+7),d=3.83f+rnd(i+69)+u*2.36f;
            line(radial(a,d,u*8),radial(a,d+.29f,u*8+1.19f),.105f,.024f,color(0xffe8af,1-u),color(0xff6b1e,.56f*(1-u)));
        }
    }
    private void espuma(){
        // Pelágia: jatos laterais de água nas duas metades da tomada oval.
        for(int sign:new int[]{-1,1}){
            for(int j=0;j<7;j++){
                float a=(j-3)*.31f;
                var prev=p(sign*cos(a)*4.62f,sin(a)*3.88f,0);
                for(int k=1;k<=9;k++){
                    float u=k/9f,q=sin(u*10-t*10+a);
                    var v=p(sign*(cos(a)*(4.62f+2.53f*u)+.26f*q),sin(a)*(3.88f+u*1.1f)-1.68f*u*u+.24f*q,9.3f*u);
                    line(prev,v,.56f*(1-u)+.05f,.45f*(1-u)+.03f,color(0x23cbed,.79f*(1-u)),color(0xbfffff,.75f*(1-u)));
                    prev=v;
                }
            }
            for(int i=0;i<20/detalhe;i++){
                float u=cycle(rnd(i+37)+t*(1.1f+rnd(i+86))),a=(rnd(i+32)-.5f)*2.36f;
                var v=p(sign*cos(a)*(4.7f+3.1f*u),sin(a)*(3.61f+2*u)-1.39f*u*u,11.8f*u);
                if(i%3==0&&detalhe==1)bubble(v,.56f,sin(3.14f*u));
                else bead(v,.23f+rnd(i)*.16f,0xa9ffff,sin(3.14f*u),1.2f);
            }
        }
    }
    private void fornalha(){
        for(int i=0;i<28/detalhe;i++){
            float u=cycle(rnd(i)+t*2.16f),a=TAU*(i%4+.5f)/4+.41f*(rnd(36+i)-.5f),d=3.12f+u*2;
            line(radial(a,d,7.4f*u),radial(a,d+.26f,7.4f*u+1.34f),.22f,.03f,color(0xffc447,1-u*u),color(0xff5117,.31f*(1-u)));
        }
    }
    private void eclipse(){
        // Umbra: seis polos convergem em nós de plasma lançados para a frente.
        for(int j=0;j<6;j++){
            float a=TAU*j/6+t*.45f;
            var prev=radial(a,4.81f,0);
            for(int k=1;k<=12;k++){
                float u=k/12f,d=4.81f*(1-u)+.27f*sin(t*21+k*11+j);
                var v=radial(a+u*1.58f+.15f*sin(k*17+t*23+j),d,6.9f*u);
                line(prev,v,.43f,.38f,color(0x8023ff,.45f),color(0xa94afe,.37f));
                line(prev,v,.10f,.062f,color(0xffadff,.93f),color(0xce88ff,.95f));
                prev=v;
            }
        }
        for(int i=0;i<3;i++){
            float u=cycle(t*1.48f+i/3f);
            var v=p(0,0,6.5f+u*5.6f);
            bead(v,2.18f*(1-u),0x8621ee,.66f,1);
            glint(v,1.84f*(1-u),0xe89aff,1-u);
        }
    }
    private void orbe(int lado){
        // Áurea: arcos de luz que se afastam da lente sem encobrir o rotor.
        for(int j=0;j<2;j++){
            float u=cycle(t*.91f+j*.5f),d=4.15f+1.6f*sin(u*2.9f),a=lado*(2.02f*t+u);
            ring(.18f+8.65f*u,d,.15f,a,0xffda58,.9f*(1-u*u),32,8);
            for(int k=0;k<4;k++){
                float v=a+k*TAU/4;
                glint(radial(v,d,.18f+8.65f*u),1.05f,0xffde57,1-u*u);
                line(radial(v,d,.18f+8.65f*u),radial(v-.3f*lado,d,8.65f*u),.27f,.04f,color(0xfff7da,1-u),color(0xffa806,.16f));
            }
        }
    }
    private void seiva(){
        // Virídia: os três canais partem dos pontos medidos no modelo.
        for(int j=-1;j<=1;j++){
            float x=j*3.01f,y=j==0?2.38f:-1.78f;
            var prev=p(x,y,0);
            for(int k=1;k<=14;k++){
                float u=k/14f,a=t*4.3f+j*2.1f-u*5.2f;
                var v=p(x+1.66f*j*u+cos(a)*u*1.65f,y+sin(a)*u*1.88f+1.1f*u*u,8.94f*u);
                line(prev,v,.65f*(1-u),.5f*(1-u),color(0x28df79,.64f),color(0x85ff7a,.64f));
                line(prev,v,.12f,.08f,color(0xd7ffa3,1-u),color(0xa6ff53,1-u));
                prev=v;
            }
            for(int k=0;k<6;k++){
                float u=cycle(.97f*t+k/6f+j*.25f),a=t*4.3f+j*2.1f-u*5.2f;
                float X=x+1.66f*j*u+cos(a)*u*1.65f,Y=y+sin(a)*u*1.88f+1.1f*u*u;
                if(k%3==0)leaf(X,Y,9.05f*u,a,.99f*easeLeaf(u),u,k+j);
                else bead(p(X,Y,9*u),.26f,0xeaff86,sin(3.14f*u),1);
            }
        }
    }
    private float easeLeaf(float u){return Math.min(1,u*5);}
}
