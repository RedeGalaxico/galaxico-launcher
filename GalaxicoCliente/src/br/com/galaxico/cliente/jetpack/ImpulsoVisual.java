package br.com.galaxico.cliente.jetpack;

/** Estado exclusivamente visual de uma nave. Unidades de tempo em segundos e velocidade em blocos/s. */
final class ImpulsoVisual {
    static final float LENTA=.18f, FIM_IGNICAO=4.8f;
    private static final float TAU=(float)(2*Math.PI);
    private static final float[] GIRO={1f,.81f,.91f,.77f,.69f,.85f,.57f,.88f};
    private final boolean agulha;
    ImpulsoVisual(){this(false);}
    ImpulsoVisual(boolean agulha){this.agulha=agulha;}
    float cauda,frente,angulo,velocidadeRotor;
    private int anterior=-1;
    private float ultimoTempo;
    private static float sat(float v){return Math.clamp(v,0f,1f);}
    static float ease(float v){v=sat(v);return v*v*(3-2*v);}
    static float curvaPartida(float tempo){return LENTA*ease((tempo-.10f)/(FIM_IGNICAO-.10f));}
    static float largura(float comprimento){
        return (.15f+.59f*ease(comprimento/.25f)+.26f*ease((comprimento-.14f)/.86f))*ease(comprimento/.036f);
    }
    private static float seguir(float v,float alvo,float dt,float hz,float limite){
        float dif=(alvo-v)*(float)-Math.expm1(-hz*dt);
        float x=v+Math.clamp(dif,-limite*dt,limite*dt);
        return Math.abs(x-alvo)<.0001f?alvo:x;
    }
    void amostra(float dt,int fase,float tempo,boolean disponivel,float velocidade,float subida,float acelerador,float turbo,float freio,float vetor){
        dt=Math.clamp(dt,0,.10f);
        boolean ligado=disponivel&&fase!=0;
        boolean partida=ligado&&fase==1;
        if(partida&&(anterior!=1||tempo<ultimoTempo-.2f)){
            cauda=frente=0;
        }
        anterior=fase;ultimoTempo=tempo;
        // O controle S também freia. O vetor sozinho não significa deslocamento de ré.
        float retorno=ligado&&fase==2?ease((vetor-.50f)/.36f)*sat((-velocidade-.025f)/(agulha?2.46f:1.90f)):0;
        float recuo=ligado&&fase==2?Math.max(sat(freio),ease(vetor/.55f)):0;
        float marcha=sat(agulha?(velocidade-1.21f)/28.79f:(velocidade-.86f)/19.14f);
        float trabalho=sat(.90f*marcha+.10f*sat(acelerador)*ease(marcha/.27f)+.075f*sat((Math.abs(subida)-.5f)/(agulha?5.5f:3.5f)));
        float cruzeiro=LENTA+(.72f+.10f*sat(turbo))*trabalho;
        float desejado=!ligado?0:partida?curvaPartida(tempo):fase==3?.12f:(1-recuo)*cruzeiro;
        // Separar descida e subida impede jatos dos dois lados no mesmo instante.
        if(retorno>0) desejado=0;
        if(frente>.001f)desejado=0;
        if(partida)cauda=seguir(cauda,desejado,dt,18,.09f);
        else cauda=seguir(cauda,desejado,dt,ligado&&recuo<.05f?5.8f:10,desejado>cauda?.72f:1.85f);
        if(cauda<.001f&&desejado==0)cauda=0;
        float frenteAlvo=cauda==0?retorno:0;
        frente=seguir(frente,frenteAlvo,dt,frenteAlvo>frente?6.2f:10.5f,frenteAlvo>frente?1.95f:3.2f);
        if(frente<.001f&&frenteAlvo==0)frente=0;
        // Girar a malha do rotor no próprio mancal. O eixo do motor não dá meia-volta.
        float alvo=ligado?(2.35f+6.45f*cauda)*(1-recuo)*(partida?ease(tempo/2):1):0;
        if(retorno>0||frente>0)alvo=-7.9f*frente;
        float ultimo=velocidadeRotor;
        velocidadeRotor=seguir(velocidadeRotor,alvo,dt,ligado?7f:3.8f,18f);
        angulo+=.5f*(ultimo+velocidadeRotor)*dt;
        if(Math.abs(angulo)>TAU*100)angulo-=Math.copySign(TAU*100,angulo);
    }
    float giro(int id){return angulo*GIRO[id];}
}
