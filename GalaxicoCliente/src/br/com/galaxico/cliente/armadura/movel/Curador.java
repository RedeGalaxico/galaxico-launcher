package br.com.galaxico.cliente.armadura.movel;

/** Jardim das costas, ombreiras em asa e partículas do Curador. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Curador extends Especial{
private static final String[] K0={"e","d"};
private static final double[] K1={1.0,-1.0};
private static final double[] K2={0.0,1.0};
private static final String[] K3={"d","e"};
private static final String[] K4={"skirt_1","skirt_2","skirt_3"};
private static final double[] K5={-1.0,0.0,0.0};
private static final double[] K6={60.0,220.0,140.0};
private static final double[] K7={176.0,255.0,214.0};
private static final double[] K8={70.0,196.0,132.0};
private static final double[] K9={38.0,150.0,96.0};
private static final double[] K10={142.0,240.0,188.0};
private static final double[] K11={50.0,210.0,130.0};
private static final double[] K12={172.0,255.0,212.0};
private static final double[] K13={66.0,190.0,128.0};
private static final double[] K14={26.0,110.0,76.0};
private static final double[] K15={196.0,255.0,224.0};
private static final double[] K16={96.0,222.0,156.0};
private static final double[] K17={30.0,120.0,82.0};
private static final double[] K18={222.0,184.0,112.0};
private static final double[] K19={70.0,84.0,48.0};
private static final double[] K20={150.0,230.0,150.0};
private static final double[] K21={1.0,0.0,0.0};
private static final double[] K22={170.0,250.0,206.0};
private interface F0{double[] f(double a0);}
private interface F1{void f(double a0,double a1,double[] a2);}
private interface F2{double f(double a0);}
private interface F3{void f(double a0,double[] a1,double a2);}
Curador(){
super(new Cfg(new String[]{"ombreira_d","ombreira_e"},new double[][]{{-8.3,-2.3,0.0},{8.3,-2.3,0.0}},new double[][]{{0.0,-1.0,0.0},{0.0,-1.0,0.0}},new double[][]{{210.0,247.0,228.0},{111.0,207.0,162.0},{47.0,127.0,92.0}},new double[][]{{232.0,255.0,242.0},{196.0,255.0,222.0}},
1.5,3.4,120.0,new double[]{0.8,1.5},0.1,new double[]{0.15,0.6},3.4,0.05,new double[]{0.2,0.36},4,0.0055,2.4,110,
10.0,20,new double[]{2.4,4.2},new double[]{0.6,1.05}));
}
private double[] mix3(double[] a_79,double[] b_80,double t_81){
return new double[]{(a_79[0]+((b_80[0]-a_79[0])*t_81)),(a_79[1]+((b_80[1]-a_79[1])*t_81)),(a_79[2]+((b_80[2]-a_79[2])*t_81))};
}
private void roseta(double[] p_85,double R_86,double ab_87,double giro_88,double op_89,double halo_90,double solta_91){
if((op_89<0.04)){
return;
}
final double af_92=((0.45+(0.55*ab_87))*(1.0+(solta_91*1.3)));
final double k0_93=(1.0-(solta_91*0.4));
final F0 Z_105=(double h_106)->{
return new double[]{(p_85[0]+(x_d[0]*h_106)),(p_85[1]+(x_d[1]*h_106)),(p_85[2]+(x_d[2]*h_106))};
};
final double L_94=(0.62+(0.38*ab_87));
if(vdd(halo_90)){
quad(p_85,new double[]{((x_r[0]*R_86)*1.25),((x_r[1]*R_86)*1.25),((x_r[2]*R_86)*1.25)},new double[]{((x_u[0]*R_86)*1.25),((x_u[1]*R_86)*1.25),((x_u[2]*R_86)*1.25)},K11,(0.1*op_89));
}
{
double i_95=0.0;
for(;(i_95<8.0);i_95++){
{
final double a_96=(giro_88+((i_95*3.141592653589793)/4.0));
final double t_97=Math.cos(a_96);
final double t_98=Math.sin(a_96);
final double[] e_99=new double[]{((x_r[0]*t_97)+(x_u[0]*t_98)),((x_r[1]*t_97)+(x_u[1]*t_98)),((x_r[2]*t_97)+(x_u[2]*t_98))};
final double t_100=Math.cos(a_96);
final double t_101=Math.sin(a_96);
final double[] n_102=new double[]{((x_u[0]*t_100)-(x_r[0]*t_101)),((x_u[1]*t_100)-(x_r[1]*t_101)),((x_u[2]*t_100)-(x_r[2]*t_101))};
if(vdd((i_95%2.0))){
{
final double o_103=((R_86*0.66)*af_92);
final double w_104=(((R_86*0.31)*L_94)*k0_93);
final double[] t_107=Z_105.f(0.02);
final double[] q_108=new double[]{(t_107[0]+(e_99[0]*o_103)),(t_107[1]+(e_99[1]*o_103)),(t_107[2]+(e_99[2]*o_103))};
final double[] A_109=new double[]{((e_99[0]+n_102[0])*w_104),((e_99[1]+n_102[1])*w_104),((e_99[2]+n_102[2])*w_104)};
final double[] B_110=new double[]{((e_99[0]-n_102[0])*w_104),((e_99[1]-n_102[1])*w_104),((e_99[2]-n_102[2])*w_104)};
quad(q_108,A_109,B_110,K12,op_89);
quad(new double[]{(q_108[0]+(x_d[0]*0.02)),(q_108[1]+(x_d[1]*0.02)),(q_108[2]+(x_d[2]*0.02))},new double[]{(A_109[0]*0.74),(A_109[1]*0.74),(A_109[2]*0.74)},new double[]{(B_110[0]*0.74),(B_110[1]*0.74),(B_110[2]*0.74)},K13,op_89);
quad(new double[]{((q_108[0]+(x_d[0]*0.03))-((e_99[0]*w_104)*0.5)),((q_108[1]+(x_d[1]*0.03))-((e_99[1]*w_104)*0.5)),((q_108[2]+(x_d[2]*0.03))-((e_99[2]*w_104)*0.5))},new double[]{(A_109[0]*0.42),(A_109[1]*0.42),(A_109[2]*0.42)},new double[]{(B_110[0]*0.42),(B_110[1]*0.42),(B_110[2]*0.42)},K14,op_89);
}
}
else{
{
final double o_111=((R_86*0.82)*af_92);
final double[] t_112=Z_105.f(0.05);
final double[] q_113=new double[]{(t_112[0]+(e_99[0]*o_111)),(t_112[1]+(e_99[1]*o_111)),(t_112[2]+(e_99[2]*o_111))};
final double l_114=(((R_86*0.24)*L_94)*k0_93);
final double w_115=((R_86*0.17)*k0_93);
final double[] A_116=new double[]{((e_99[0]*l_114)+(n_102[0]*w_115)),((e_99[1]*l_114)+(n_102[1]*w_115)),((e_99[2]*l_114)+(n_102[2]*w_115))};
final double[] B_117=new double[]{((e_99[0]*l_114)-(n_102[0]*w_115)),((e_99[1]*l_114)-(n_102[1]*w_115)),((e_99[2]*l_114)-(n_102[2]*w_115))};
quad(q_113,A_116,B_117,K15,op_89);
quad(new double[]{(q_113[0]+(x_d[0]*0.02)),(q_113[1]+(x_d[1]*0.02)),(q_113[2]+(x_d[2]*0.02))},new double[]{(A_116[0]*0.66),(A_116[1]*0.66),(A_116[2]*0.66)},new double[]{(B_117[0]*0.66),(B_117[1]*0.66),(B_117[2]*0.66)},K16,op_89);
}
}
}
}
}
final double a_118=giro_88;
final double t_119=Math.cos(a_118);
final double t_120=Math.sin(a_118);
final double[] x_121=new double[]{((x_r[0]*t_119)+(x_u[0]*t_120)),((x_r[1]*t_119)+(x_u[1]*t_120)),((x_r[2]*t_119)+(x_u[2]*t_120))};
final double t_122=Math.cos(a_118);
final double t_123=Math.sin(a_118);
final double[] y_124=new double[]{((x_u[0]*t_122)-(x_r[0]*t_123)),((x_u[1]*t_122)-(x_r[1]*t_123)),((x_u[2]*t_122)-(x_r[2]*t_123))};
final F1 S_125=(double w_126,double h_127,double[] c_128)->{
quad(Z_105.f(h_127),new double[]{((x_121[0]*R_86)*w_126),((x_121[1]*R_86)*w_126),((x_121[2]*R_86)*w_126)},new double[]{((y_124[0]*R_86)*w_126),((y_124[1]*R_86)*w_126),((y_124[2]*R_86)*w_126)},c_128,(op_89*(1.0-solta_91)));
};
S_125.f(0.4,0.07,K17);
S_125.f(0.27,0.1,K18);
S_125.f(0.15,0.12,K19);
S_125.f(0.08,0.14,K20);
}
private void roseta_1(double[] p_174,double R_175,double ab_176,double giro_177,double op_178,double halo_179,double solta_180){
if((op_178<0.04)){
return;
}
final double af_181=((0.45+(0.55*ab_176))*(1.0+(solta_180*1.3)));
final double k0_182=(1.0-(solta_180*0.4));
final F0 Z_194=(double h_195)->{
return new double[]{(p_174[0]+(x_d[0]*h_195)),(p_174[1]+(x_d[1]*h_195)),(p_174[2]+(x_d[2]*h_195))};
};
final double L_183=(0.62+(0.38*ab_176));
if(vdd(halo_179)){
quad(p_174,new double[]{((x_r[0]*R_175)*1.25),((x_r[1]*R_175)*1.25),((x_r[2]*R_175)*1.25)},new double[]{((x_u[0]*R_175)*1.25),((x_u[1]*R_175)*1.25),((x_u[2]*R_175)*1.25)},K11,(0.1*op_178));
}
{
double i_184=0.0;
for(;(i_184<8.0);i_184++){
{
final double a_185=(giro_177+((i_184*3.141592653589793)/4.0));
final double t_186=Math.cos(a_185);
final double t_187=Math.sin(a_185);
final double[] e_188=new double[]{((x_r[0]*t_186)+(x_u[0]*t_187)),((x_r[1]*t_186)+(x_u[1]*t_187)),((x_r[2]*t_186)+(x_u[2]*t_187))};
final double t_189=Math.cos(a_185);
final double t_190=Math.sin(a_185);
final double[] n_191=new double[]{((x_u[0]*t_189)-(x_r[0]*t_190)),((x_u[1]*t_189)-(x_r[1]*t_190)),((x_u[2]*t_189)-(x_r[2]*t_190))};
if(vdd((i_184%2.0))){
{
final double o_192=((R_175*0.66)*af_181);
final double w_193=(((R_175*0.31)*L_183)*k0_182);
final double[] t_196=Z_194.f(0.02);
final double[] q_197=new double[]{(t_196[0]+(e_188[0]*o_192)),(t_196[1]+(e_188[1]*o_192)),(t_196[2]+(e_188[2]*o_192))};
final double[] A_198=new double[]{((e_188[0]+n_191[0])*w_193),((e_188[1]+n_191[1])*w_193),((e_188[2]+n_191[2])*w_193)};
final double[] B_199=new double[]{((e_188[0]-n_191[0])*w_193),((e_188[1]-n_191[1])*w_193),((e_188[2]-n_191[2])*w_193)};
quad(q_197,A_198,B_199,K12,op_178);
quad(new double[]{(q_197[0]+(x_d[0]*0.02)),(q_197[1]+(x_d[1]*0.02)),(q_197[2]+(x_d[2]*0.02))},new double[]{(A_198[0]*0.74),(A_198[1]*0.74),(A_198[2]*0.74)},new double[]{(B_199[0]*0.74),(B_199[1]*0.74),(B_199[2]*0.74)},K13,op_178);
quad(new double[]{((q_197[0]+(x_d[0]*0.03))-((e_188[0]*w_193)*0.5)),((q_197[1]+(x_d[1]*0.03))-((e_188[1]*w_193)*0.5)),((q_197[2]+(x_d[2]*0.03))-((e_188[2]*w_193)*0.5))},new double[]{(A_198[0]*0.42),(A_198[1]*0.42),(A_198[2]*0.42)},new double[]{(B_199[0]*0.42),(B_199[1]*0.42),(B_199[2]*0.42)},K14,op_178);
}
}
else{
{
final double o_200=((R_175*0.82)*af_181);
final double[] t_201=Z_194.f(0.05);
final double[] q_202=new double[]{(t_201[0]+(e_188[0]*o_200)),(t_201[1]+(e_188[1]*o_200)),(t_201[2]+(e_188[2]*o_200))};
final double l_203=(((R_175*0.24)*L_183)*k0_182);
final double w_204=((R_175*0.17)*k0_182);
final double[] A_205=new double[]{((e_188[0]*l_203)+(n_191[0]*w_204)),((e_188[1]*l_203)+(n_191[1]*w_204)),((e_188[2]*l_203)+(n_191[2]*w_204))};
final double[] B_206=new double[]{((e_188[0]*l_203)-(n_191[0]*w_204)),((e_188[1]*l_203)-(n_191[1]*w_204)),((e_188[2]*l_203)-(n_191[2]*w_204))};
quad(q_202,A_205,B_206,K15,op_178);
quad(new double[]{(q_202[0]+(x_d[0]*0.02)),(q_202[1]+(x_d[1]*0.02)),(q_202[2]+(x_d[2]*0.02))},new double[]{(A_205[0]*0.66),(A_205[1]*0.66),(A_205[2]*0.66)},new double[]{(B_206[0]*0.66),(B_206[1]*0.66),(B_206[2]*0.66)},K16,op_178);
}
}
}
}
}
final double a_207=giro_177;
final double t_208=Math.cos(a_207);
final double t_209=Math.sin(a_207);
final double[] x_210=new double[]{((x_r[0]*t_208)+(x_u[0]*t_209)),((x_r[1]*t_208)+(x_u[1]*t_209)),((x_r[2]*t_208)+(x_u[2]*t_209))};
final double t_211=Math.cos(a_207);
final double t_212=Math.sin(a_207);
final double[] y_213=new double[]{((x_u[0]*t_211)-(x_r[0]*t_212)),((x_u[1]*t_211)-(x_r[1]*t_212)),((x_u[2]*t_211)-(x_r[2]*t_212))};
final F1 S_214=(double w_215,double h_216,double[] c_217)->{
quad(Z_194.f(h_216),new double[]{((x_210[0]*R_175)*w_215),((x_210[1]*R_175)*w_215),((x_210[2]*R_175)*w_215)},new double[]{((y_213[0]*R_175)*w_215),((y_213[1]*R_175)*w_215),((y_213[2]*R_175)*w_215)},c_217,(op_178*(1.0-solta_180)));
};
S_214.f(0.4,0.07,K17);
S_214.f(0.27,0.1,K18);
S_214.f(0.15,0.12,K19);
S_214.f(0.08,0.14,K20);
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.07+(0.07*Math.sin((m_tempo*1.05))))),(0.3*m_corrida)),m_flutua),5.0);
}
@Override protected void quadro(){
final double a_2=m_abre;
final double w_3=m_relogio;
final double c_4=m_corrida;
final double f_5=m_flutua;
final double[] v_6=m_v;
final double vento_7=((0.7+(1.6*c_4))+(2.4*f_5));
poe("jardim",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(0.25*a_2)});
poe("bandeja_alta",new double[]{((-5.0)*a_2),0.0,(((0.5*Math.sin((w_3*0.9)))*vento_7)*0.5)},new double[]{0.0,((-0.5)*a_2),(0.75*a_2)});
poe("bandeja_e",new double[]{((-3.0)*a_2),(9.0*a_2),((3.5*a_2)+(0.4*Math.sin((w_3*1.1))))},new double[]{(0.25*a_2),(0.1*a_2),(0.5*a_2)});
poe("bandeja_d",new double[]{((-3.0)*a_2),((-9.0)*a_2),(((-3.5)*a_2)-(0.4*Math.sin(((w_3*1.1)+0.7))))},new double[]{((-0.25)*a_2),(0.1*a_2),(0.5*a_2)});
poe("bandeja_baixa",new double[]{(4.0*a_2),0.0,0.0},new double[]{0.0,(0.35*a_2),(0.95*a_2)});
{
double i_8=0.0;
for(;(i_8<7.0);i_8++){
poe(("arbusto_"+n(i_8)),new double[]{(((1.1*Math.sin(((w_3*1.7)+(i_8*1.3))))-(1.6*c_4))*vento_7),0.0,((1.5*vento_7)*Math.sin(((w_3*1.25)+(i_8*2.1))))},null);
}
}
L_10:for(int i_9=0;i_9<2;i_9++){
final String l_11=K0[i_9];
final double s_12=K1[i_9];
{
final F2 t_13=(double k_14)->{
return ((1.1*vento_7)*Math.sin((((w_3*1.9)+(k_14*1.7))+s_12)));
};
poe(("ramo_"+l_11),new double[]{0.0,0.0,(s_12*((4.0*a_2)+(0.5*t_13.f(0.0))))},null);
poe((("folha_"+l_11)+"0"),new double[]{((-16.0)*a_2),0.0,(s_12*(((-6.0)*a_2)+t_13.f(1.0)))},null);
poe((("folha_"+l_11)+"1"),new double[]{0.0,(((-s_12)*20.0)*a_2),(s_12*((12.0*a_2)+t_13.f(2.0)))},null);
poe((("folha_"+l_11)+"2"),new double[]{0.0,((s_12*24.0)*a_2),(s_12*(((-20.0)*a_2)+t_13.f(3.0)))},null);
poe((("folha_"+l_11)+"3"),new double[]{0.0,(((-s_12)*22.0)*a_2),(s_12*((14.0*a_2)+t_13.f(4.0)))},null);
}
}
L_16:for(int i_15=0;i_15<2;i_15++){
final double l_17=K2[i_15];
final double s_18=K1[i_15];
final String n_19=K3[i_15];
{
final double b_20=(9.0+(l_17*4.0));
final double k_21=clamp(((v_6[(int)((b_20+1.0))]-12.0)/100.0),0.0,1.1);
final double q_22=Math.sin((v_6[(int)(b_20)]*0.017453292519943295));
final double sb_23=((1.3*(Math.sqrt(((q_22*q_22)+0.01))-0.1))*(1.0-Math.min(1.0,k_21)));
poe(("ombreira_"+n_19),new double[]{(((-0.12)*v_6[(int)(b_20)])*(1.0-k_21)),0.0,(s_18*clamp((0.25*(v_6[(int)((b_20+1.0))]-5.0)),0.0,2.0))},new double[]{((-((2.4*k_21)+(0.6*sb_23)))*s_18),(((-4.1)*k_21)-sb_23),(2.4*k_21)});
final double[] r_24=pega(("aba_"+n_19)).r;
poe(("aba_"+n_19),new double[]{r_24[0],r_24[1],(r_24[2]+((s_18*46.0)*k_21))},null);
}
}
final F2 q_25=(double l_26)->{
return ((v_6[(int)((17.0+(l_26*4.0)))]+(v_6[0]*0.6))*0.8);
};
final double q0_27=q_25.f(0.0);
final double q1_28=q_25.f(1.0);
final double[] t_31=new double[]{q0_27,Math.max(q0_27,q1_28),q1_28};
L_30:for(int i_29=0;i_29<3;i_29++){
final String n_32=K4[i_29];
final double g_33=t_31[i_29];
{
final double[] r_34=pega(n_32).r;
if((g_33>12.0)){
poe(n_32,new double[]{(r_34[0]-(Math.max(0.0,(g_33+r_34[0]))*clamp(((g_33-12.0)/14.0),0.0,1.0))),r_34[1],r_34[2]},null);
}
}
}
}
@Override protected Nasce nasce(Fonte f_35,double i_36){
final double h_37=sorte();
final double a_38=((sorte()*360.0)*0.017453292519943295);
final double s_39=(vdd(i_36)?1.0:(-1.0));
final double[] d_40=new double[]{((Math.cos(a_38)*0.8)+(s_39*0.3)),((-0.35)+(0.5*(sorte()-0.5))),(Math.sin(a_38)*0.8)};
final double n_41=hip(d_40[0],d_40[1],d_40[2]);
return new Nasce(new double[]{(d_40[0]/n_41),(d_40[1]/n_41),(d_40[2]/n_41)},new double[]{(((s_39*2.0)*h_37)+((sorte()-0.5)*1.4)),((-4.7)*h_37),((sorte()-0.5)*1.4)});
}
@Override protected void perto(){
final double[] r_42=x_r;
final double[] u_43=x_u;
final double[] d_44=x_d;
final double c_45=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_46=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_47=m_tempo;
{
final Fonte f_49=fonte(0);
final double[] m_50=matrizFonte(0);
final double[] ex_51=vet(m_50,K5);
final double[] up_52=f_49.d;
final double A_53=((4.7*(1.0-(0.3*c_45)))+(3.2*Math.max(0.0,q_46)));
final double rz_54=((3.6*c_45)*((m_vf<0.0)?(-1.0):1.0));
final F0 em_61=(double t_62)->{
final double b_63=Math.sin((t_62*3.141592653589793));
final double o_64=((2.0*t_62)+(((1.5*b_63)*(1.0-(0.5*Math.max(0.0,q_46))))*((t_62<0.5)?1.0:0.75)));
return new double[]{((f_49.p[0]+(ex_51[0]*o_64))+((up_52[0]*A_53)*t_62)),((f_49.p[1]+(ex_51[1]*o_64))+((up_52[1]*A_53)*t_62)),(((f_49.p[2]+(ex_51[2]*o_64))+((up_52[2]*A_53)*t_62))+((rz_54*t_62)*t_62))};
};
{
double n_55=0.0;
for(;(n_55<13.0);n_55++){
{
final double z_56=((T_47*0.14)+(n_55/13.0));
final double t_57=(z_56-Math.floor(z_56));
final double k_58=((Math.floor(z_56)*13.0)+(n_55*5.0));
final double h1_59=(Math.abs((Math.sin((k_58*12.9898))*43758.5453))%1.0);
final double h2_60=(Math.abs((Math.sin((k_58*78.233))*12543.123))%1.0);
final double[] P0_65=em_61.f((t_57*0.86));
final double es_66=(0.12+(0.75*t_57));
final double[] p_67=new double[]{(P0_65[0]+((((r_42[0]*(h1_59-0.5))+(u_43[0]*(h2_60-0.5)))*es_66)*1.6)),(P0_65[1]+((((r_42[1]*(h1_59-0.5))+(u_43[1]*(h2_60-0.5)))*es_66)*1.6)),(P0_65[2]+((((r_42[2]*(h1_59-0.5))+(u_43[2]*(h2_60-0.5)))*es_66)*1.6))};
final double h_68=(mix(0.52,0.14,Math.pow(t_57,0.45))*(0.8+(0.45*h2_60)));
final double an_69=((((T_47*0.5)*(h1_59-0.5))+((h1_59*0.9)*(1.0-t_57)))+(0.2*(h2_60-0.5)));
final double ca_70=Math.cos(an_69);
final double sa_71=Math.sin(an_69);
final double[] x_72=new double[]{((r_42[0]*ca_70)+(u_43[0]*sa_71)),((r_42[1]*ca_70)+(u_43[1]*sa_71)),((r_42[2]*ca_70)+(u_43[2]*sa_71))};
final double[] y_73=new double[]{((u_43[0]*ca_70)-(r_42[0]*sa_71)),((u_43[1]*ca_70)-(r_42[1]*sa_71)),((u_43[2]*ca_70)-(r_42[2]*sa_71))};
final double op_74=(Math.min(1.0,((t_57*7.0)+0.15))*Math.min(1.0,((1.0-t_57)*5.0)));
final F3 Q_75=(double w_76,double[] co_77,double o_78)->{
quad(p_67,new double[]{((x_72[0]*h_68)*w_76),((x_72[1]*h_68)*w_76),((x_72[2]*h_68)*w_76)},new double[]{((y_73[0]*h_68)*w_76),((y_73[1]*h_68)*w_76),((y_73[2]*h_68)*w_76)},co_77,o_78);
};
Q_75.f(1.5,K6,(op_74*0.2));
Q_75.f(1.0,K7,op_74);
Q_75.f(0.68,mix3(K8,K9,h1_59),op_74);
quad(new double[]{((p_67[0]-((x_72[0]*h_68)*0.2))+((y_73[0]*h_68)*0.2)),((p_67[1]-((x_72[1]*h_68)*0.2))+((y_73[1]*h_68)*0.2)),((p_67[2]-((x_72[2]*h_68)*0.2))+((y_73[2]*h_68)*0.2))},new double[]{((x_72[0]*h_68)*0.3),((x_72[1]*h_68)*0.3),((x_72[2]*h_68)*0.3)},new double[]{((y_73[0]*h_68)*0.3),((y_73[1]*h_68)*0.3),((y_73[2]*h_68)*0.3)},K10,(op_74*0.9));
}
}
}
final double a_82=((((T_47*16.0)*(-1.0))+((1.0-c_45)*0.0))*0.017453292519943295);
final double ab_83=(((1.0-(0.32*c_45))-(0.15*Math.max(0.0,q_46)))+(0.04*Math.sin((T_47*1.6))));
final double[] t_84=em_61.f(1.0);
roseta(new double[]{(t_84[0]+(up_52[0]*0.35)),(t_84[1]+(up_52[1]*0.35)),(t_84[2]+(up_52[2]*0.35))},0.95,ab_83,a_82,1.0,1.0,0.0);
}
{
final Fonte f_130=fonte(1);
final double[] m_131=matrizFonte(1);
final double[] ex_132=vet(m_131,K21);
final double[] up_133=f_130.d;
final double A_134=((4.7*(1.0-(0.3*c_45)))+(3.2*Math.max(0.0,q_46)));
final double rz_135=((3.6*c_45)*((m_vf<0.0)?(-1.0):1.0));
final F0 em_142=(double t_143)->{
final double b_144=Math.sin((t_143*3.141592653589793));
final double o_145=((2.0*t_143)+(((1.5*b_144)*(1.0-(0.5*Math.max(0.0,q_46))))*((t_143<0.5)?1.0:0.75)));
return new double[]{((f_130.p[0]+(ex_132[0]*o_145))+((up_133[0]*A_134)*t_143)),((f_130.p[1]+(ex_132[1]*o_145))+((up_133[1]*A_134)*t_143)),(((f_130.p[2]+(ex_132[2]*o_145))+((up_133[2]*A_134)*t_143))+((rz_135*t_143)*t_143))};
};
{
double n_136=0.0;
for(;(n_136<13.0);n_136++){
{
final double z_137=((T_47*0.14)+(n_136/13.0));
final double t_138=(z_137-Math.floor(z_137));
final double k_139=((Math.floor(z_137)*13.0)+(n_136*5.0));
final double h1_140=(Math.abs((Math.sin((k_139*12.9898))*43758.5453))%1.0);
final double h2_141=(Math.abs((Math.sin((k_139*78.233))*12543.123))%1.0);
final double[] P0_146=em_142.f((t_138*0.86));
final double es_147=(0.12+(0.75*t_138));
final double[] p_148=new double[]{(P0_146[0]+((((r_42[0]*(h1_140-0.5))+(u_43[0]*(h2_141-0.5)))*es_147)*1.6)),(P0_146[1]+((((r_42[1]*(h1_140-0.5))+(u_43[1]*(h2_141-0.5)))*es_147)*1.6)),(P0_146[2]+((((r_42[2]*(h1_140-0.5))+(u_43[2]*(h2_141-0.5)))*es_147)*1.6))};
final double h_149=(mix(0.52,0.14,Math.pow(t_138,0.45))*(0.8+(0.45*h2_141)));
final double an_150=((((T_47*0.5)*(h1_140-0.5))+((h1_140*0.9)*(1.0-t_138)))+(0.2*(h2_141-0.5)));
final double ca_151=Math.cos(an_150);
final double sa_152=Math.sin(an_150);
final double[] x_153=new double[]{((r_42[0]*ca_151)+(u_43[0]*sa_152)),((r_42[1]*ca_151)+(u_43[1]*sa_152)),((r_42[2]*ca_151)+(u_43[2]*sa_152))};
final double[] y_154=new double[]{((u_43[0]*ca_151)-(r_42[0]*sa_152)),((u_43[1]*ca_151)-(r_42[1]*sa_152)),((u_43[2]*ca_151)-(r_42[2]*sa_152))};
final double op_155=(Math.min(1.0,((t_138*7.0)+0.15))*Math.min(1.0,((1.0-t_138)*5.0)));
final F3 Q_156=(double w_157,double[] co_158,double o_159)->{
quad(p_148,new double[]{((x_153[0]*h_149)*w_157),((x_153[1]*h_149)*w_157),((x_153[2]*h_149)*w_157)},new double[]{((y_154[0]*h_149)*w_157),((y_154[1]*h_149)*w_157),((y_154[2]*h_149)*w_157)},co_158,o_159);
};
Q_156.f(1.5,K6,(op_155*0.2));
Q_156.f(1.0,K7,op_155);
Q_156.f(0.68,mix3(K8,K9,h1_140),op_155);
quad(new double[]{((p_148[0]-((x_153[0]*h_149)*0.2))+((y_154[0]*h_149)*0.2)),((p_148[1]-((x_153[1]*h_149)*0.2))+((y_154[1]*h_149)*0.2)),((p_148[2]-((x_153[2]*h_149)*0.2))+((y_154[2]*h_149)*0.2))},new double[]{((x_153[0]*h_149)*0.3),((x_153[1]*h_149)*0.3),((x_153[2]*h_149)*0.3)},new double[]{((y_154[0]*h_149)*0.3),((y_154[1]*h_149)*0.3),((y_154[2]*h_149)*0.3)},K10,(op_155*0.9));
}
}
}
final double a_160=(((T_47*16.0)+((1.0-c_45)*0.0))*0.017453292519943295);
final double ab_161=(((1.0-(0.32*c_45))-(0.15*Math.max(0.0,q_46)))+(0.04*Math.sin(((T_47*1.6)+1.0))));
final double[] t_162=em_142.f(1.0);
roseta(new double[]{(t_162[0]+(up_133[0]*0.35)),(t_162[1]+(up_133[1]*0.35)),(t_162[2]+(up_133[2]*0.35))},0.95,ab_161,a_160,1.0,1.0,0.0);
}
}
@Override protected boolean grao(Grao g_163){
final double[] p_164=x_p;
final double t_165=x_t;
final double op_166=x_op;
final double h_167=x_h;
final double[] r_168=x_r;
final double[] u_169=x_u;
final double[] c_170=x_c;
final double a_171=((g_163.s*6.283)+(((g_163.s-0.5)*4.0)*t_165));
if(g_163.e){
{
final double ab_172=Math.min(1.0,(t_165/0.35));
final double de_173=Math.max(0.0,((t_165-0.62)/0.38));
roseta_1(p_164,(g_163.r*2.5),ab_172,(a_171*0.5),((1.0-de_173)*Math.min(1.0,(t_165*12.0))),0.0,de_173);
return true;
}
}
final double t_218=Math.cos(a_171);
final double t_219=Math.sin(a_171);
final double[] x_220=new double[]{((r_168[0]*t_218)+(u_169[0]*t_219)),((r_168[1]*t_218)+(u_169[1]*t_219)),((r_168[2]*t_218)+(u_169[2]*t_219))};
final double t_221=Math.cos(a_171);
final double t_222=Math.sin(a_171);
final double[] y_223=new double[]{((u_169[0]*t_221)-(r_168[0]*t_222)),((u_169[1]*t_221)-(r_168[1]*t_222)),((u_169[2]*t_221)-(r_168[2]*t_222))};
final double H2_224=(g_163.r*(1.0-(0.45*t_165)));
if((g_163.s>0.45)){
{
final double[] A_225=new double[]{((((x_220[0]*0.95)+(y_223[0]*0.42))*H2_224)*0.8),((((x_220[1]*0.95)+(y_223[1]*0.42))*H2_224)*0.8),((((x_220[2]*0.95)+(y_223[2]*0.42))*H2_224)*0.8)};
final double[] B_226=new double[]{((((x_220[0]*0.95)-(y_223[0]*0.42))*H2_224)*0.8),((((x_220[1]*0.95)-(y_223[1]*0.42))*H2_224)*0.8),((((x_220[2]*0.95)-(y_223[2]*0.42))*H2_224)*0.8)};
quad(p_164,new double[]{(A_225[0]*1.1),(A_225[1]*1.1),(A_225[2]*1.1)},new double[]{(B_226[0]*1.1),(B_226[1]*1.1),(B_226[2]*1.1)},K22,op_166);
quad(p_164,new double[]{(A_225[0]*0.7),(A_225[1]*0.7),(A_225[2]*0.7)},new double[]{(B_226[0]*0.7),(B_226[1]*0.7),(B_226[2]*0.7)},c_170,op_166);
}
}
else{
{
quad(p_164,new double[]{(x_220[0]*H2_224),(x_220[1]*H2_224),(x_220[2]*H2_224)},new double[]{(y_223[0]*H2_224),(y_223[1]*H2_224),(y_223[2]*H2_224)},K22,op_166);
quad(p_164,new double[]{((x_220[0]*H2_224)*0.66),((x_220[1]*H2_224)*0.66),((x_220[2]*H2_224)*0.66)},new double[]{((y_223[0]*H2_224)*0.66),((y_223[1]*H2_224)*0.66),((y_223[2]*H2_224)*0.66)},c_170,op_166);
}
}
return true;
}
}
