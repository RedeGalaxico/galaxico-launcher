package br.com.galaxico.cliente.armadura.movel;

/** Roda-d'água, quedas de água, patas das botas e fitas de plâncton do Condutor do Rio Vivo. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class RioVivo extends Especial{
private static final double[] K0={2.24,0.9};
private static final double[] K1={50.0,190.0,215.0};
private static final double[] K2={48.0,186.0,202.0};
private static final double[] K3={-1.0,1.0};
private static final double[] K4={176.0,246.0,248.0};
private static final double[] K5={222.0,255.0,252.0};
private static final double[] K6={110.0,232.0,238.0};
private static final double[] K7={1.02,0.52};
private static final double[] K8={0.62,0.4};
private static final double[] K9={90.0,220.0,235.0};
private static final double[] K10={-0.15,0.25,0.6,0.88};
private static final double[] K11={1.0,0.92,0.66,0.34};
private static final double[] K12={0.85,0.9,0.9,0.95};
private static final double[][] K13={new double[]{118.0,226.0,236.0},new double[]{160.0,240.0,245.0},new double[]{205.0,252.0,252.0},new double[]{240.0,255.0,255.0}};
private static final double[] K14={170.0,242.0,246.0};
private static final double[] K15={0.0,0.7853981633974483};
private static final double[] K16={70.0,190.0,205.0};
private static final double[] K17={170.0,244.0,246.0};
private static final double[] K18={245.0,255.0,255.0};
private static final double[] K19={200.0,255.0,255.0};
private static final double[] K20={1.0,0.94,0.62};
private static final double[] K21={0.7,0.9,0.45};
private static final double[][] K22={new double[]{92.0,222.0,232.0},new double[]{210.0,255.0,252.0},new double[]{60.0,190.0,210.0}};
private static final double[] K23={80.0,214.0,226.0};
private static final double[] K24={225.0,255.0,252.0};
private static final double[] K25={58.0,196.0,212.0};
private static final double[] K26={205.0,252.0,250.0};
private static final double[] K27={165.0,244.0,246.0};
private static final double[] K28={240.0,255.0,255.0};
private static final double[] K29={52.0,196.0,212.0};
private double m_roda=Double.NaN;
private double m_faseAntes=Double.NaN;
private double m_vq=Double.NaN;
private boolean m_voou;
private double m_resp=Double.NaN;
private double m_respF=Double.NaN;
private interface F0{double f(double a0);}
private interface F1{double[] f(double[] a0);}
private interface F2{double[] f(double[] a0,double[] a1);}
private interface F3{void f(double[] a0,double a1,double a2);}
private interface F4{void f(double[] a0,double[] a1,double a2,double a3);}
private interface F5{double[] f(double a0,double a1);}
RioVivo(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-9.15,7.0,0.0},{9.15,7.0,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{196.0,251.0,246.0},{88.0,219.0,226.0},{31.0,143.0,166.0}},new double[][]{{235.0,255.0,252.0},{190.0,246.0,244.0}},
2.6,4.0,110.0,new double[]{0.55,1.1},0.25,new double[]{0.2,0.7},3.0,0.35,new double[]{0.16,0.36},1000,0.0055,4.0,95,
10.0,14,new double[]{1.6,3.6},new double[]{0.5,0.9}));
}
private double[] eixo(double[] k_62,double a_63){
final double w_64=Math.cos((a_63/2.0));
final double s_65=Math.sin((a_63/2.0));
final double x_66=(k_62[0]*s_65);
final double z_67=(k_62[1]*s_65);
return new double[]{(Math.atan2(((2.0*w_64)*x_66),(1.0-((2.0*x_66)*x_66)))/0.017453292519943295),(Math.asin(Math.max((-1.0),Math.min(1.0,(((-2.0)*x_66)*z_67))))/0.017453292519943295),(Math.atan2(((2.0*w_64)*z_67),(1.0-((2.0*z_67)*z_67)))/0.017453292519943295)};
}
private double[] rx(double[] p_28,double py_29,double a_30){
final double c_31=Math.cos((a_30*0.017453292519943295));
final double s_32=Math.sin((a_30*0.017453292519943295));
final double y_33=(p_28[1]-py_29);
return new double[]{p_28[0],((py_29+(y_33*c_31))-(p_28[2]*s_32)),((y_33*s_32)+(p_28[2]*c_31))};
}
private double alturaPe(String N_24,String n_25,double s_26,double[] p_27){
p_27=rx(p_27,22.0,pega((n_25+"Foot")).r[0]);
p_27=rx(p_27,18.0,pega((n_25+"BootShin")).r[0]);
final Giro q_34=pega((("armor"+N_24)+"Boot"));
final double[] t_35=q_34.r;
final double a_36=t_35[0];
final double b_37=t_35[1];
final double g_38=t_35[2];
double x_39=(p_27[0]-(2.0*s_26));
double y_40=(p_27[1]-12.0);
double z_41=p_27[2];
final double t_42=((y_40*Math.cos((a_36*0.017453292519943295)))-(z_41*Math.sin((a_36*0.017453292519943295))));
final double t_43=((y_40*Math.sin((a_36*0.017453292519943295)))+(z_41*Math.cos((a_36*0.017453292519943295))));
y_40=t_42;
z_41=t_43;
x_39=((x_39*Math.cos((b_37*0.017453292519943295)))+(z_41*Math.sin((b_37*0.017453292519943295))));
return ((((x_39*Math.sin((g_38*0.017453292519943295)))+(y_40*Math.cos((g_38*0.017453292519943295))))+12.0)+q_34.t[1]);
}
private double acaso(double n_161){
final double t_162=Math.sin(((n_161*127.1)+31.7));
final double x_163=(t_162*43758.5453);
final double t_164=Math.floor(x_163);
return (x_163-t_164);
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.3*m_corrida)),(0.75*m_flutua)),(m_pouso*0.8)),6.0);
if(Double.isNaN(m_roda)){
{
m_roda=0.0;
m_faseAntes=m_fase;
}
}
double df_2=(m_fase-m_faseAntes);
df_2-=Math.floor(df_2+.5);
m_faseAntes=m_fase;
final double an_3=m_pAnda;
final double q_4=m_flutua;
m_roda+=((((((60.0*(1.0-an_3))*(1.0-q_4))+(240.0*q_4))+(430.0*ou(m_manual,0.0)))*dt_1)+(((Math.abs(df_2)*mix(90.0,144.0,m_pCorre))*an_3)*(1.0-q_4)));
if((m_noAr>0.25)){
{
m_vq=Math.max(ou(m_vq,0.0),(-m_vy));
m_voou=true;
}
}
else{
if((m_voou&&(m_noAr==0.0))){
{
m_voou=false;
if((m_vq>10.0)){
{
m_resp=0.0;
m_respF=Math.min(1.0,(m_vq/26.0));
}
}
m_vq=0.0;
}
}
}
if(!Double.isNaN(m_resp)){
{
m_resp+=dt_1;
if((m_resp>1.0)){
m_resp=Double.NaN;
}
}
}
}
@Override protected void quadro(){
final double w_5=m_relogio;
final double t_6=m_tempo;
final double c_7=m_corrida;
final double f_8=m_flutua;
final double a_9=m_abre;
poe("roda",new double[]{0.0,0.0,(m_roda%360.0)},null);
{
double i_10=0.0;
for(;(i_10<4.0);i_10++){
{
final double s_11=Math.sin((((t_6*1.0471975511965976)*4.0)+(i_10*1.7)));
final double s2_12=Math.sin((((t_6*1.0471975511965976)*6.0)+(i_10*2.3)));
final double k_13=(((1.0+(0.8*c_7))+(1.4*f_8))+a_9);
poe(("agua_"+n(i_10)),new double[]{(((1.2*s_11)*k_13)-(3.0*c_7)),0.0,(s2_12*k_13)},null);
poe((("agua_"+n(i_10))+"_tip"),new double[]{((((1.6*s2_12)*k_13)-(4.0*c_7))-(6.0*f_8)),0.0,((1.6*s_11)*k_13)},null);
}
}
}
{
double l_14=0.0;
for(;(l_14<2.0);l_14++){
{
final double s_15=(vdd(l_14)?(-1.0):1.0);
final String n_16=(vdd(l_14)?"left":"right");
final double ab_17=Math.max(0.0,(m_v[(int)(((9.0+(l_14*4.0))+1.0))]-22.0));
final Giro k_18=pega((n_16+"Drape"));
if(k_18!=null){
{
k_18.r=new double[]{k_18.r[0],k_18.r[1],(k_18.r[2]-((ab_17*0.62)*s_15))};
k_18.t=new double[]{(((-s_15)*ab_17)*0.006),(ab_17*0.026),0.0};
}
}
}
}
}
poe("agua_luz",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(0.62*clamp(ou(m_manual,0.0),0.0,1.0))});
{
double l_19=0.0;
for(;(l_19<2.0);l_19++){
{
final double s_20=(vdd(l_19)?(-1.0):1.0);
final String N_21=(vdd(l_19)?"Left":"Right");
final String n_22=(vdd(l_19)?"left":"right");
final double S_23=(vdd(l_19)?1.0:(-1.0));
final double sola_44=alturaPe(N_21,n_22,S_23,new double[]{(S_23*2.4),24.45,(-1.0)});
final double ar_45=suave(clamp(((24.1-sola_44)/2.2),0.0,1.0));
{
final double[] d_47=new double[]{((-0.11914522061843064)*S_23),(-0.9928768384869221)};
final double[] k_48=new double[]{(-d_47[1]),d_47[0]};
final double ab_49=((0.75*clamp(ou(m_manual,0.0),0.0,1.0))*(1.0-ar_45));
final F0 alvo_52=(double th_53)->{
final double co_54=Math.cos(th_53);
final double si_55=Math.sin(th_53);
double y_56=(-9.0);
L_58:for(int i_57=0;i_57<2;i_57++){
final double al_59=K0[i_57];
{
final double h_60=((al_59*co_54)-(2.08*si_55));
final double v_61=((al_59*si_55)+(2.08*co_54));
y_56=Math.max(y_56,alturaPe(N_21,n_22,S_23,new double[]{((1.3*S_23)+(d_47[0]*(h_60+ab_49))),(22.35+v_61),((-5.0)+(d_47[1]*(h_60+ab_49)))}));
}
}
return y_56;
};
double th_50=(((-ar_45)*46.0)*0.017453292519943295);
{
double g_51=0.0;
for(;((g_51<14.0)&&(alvo_52.f(th_50)>24.5));g_51++){
th_50-=0.08726646259971647;
}
}
poe(((("pata_"+n_22)+"_")+"0"),eixo(k_48,th_50),new double[]{(d_47[0]*ab_49),0.0,(d_47[1]*ab_49)});
}
{
final double[] d_69=new double[]{(0.8645071866841927*S_23),(-0.5026204573745306)};
final double[] k_70=new double[]{(-d_69[1]),d_69[0]};
final double ab_71=((0.75*clamp(ou(m_manual,0.0),0.0,1.0))*(1.0-ar_45));
final F0 alvo_74=(double th_75)->{
final double co_76=Math.cos(th_75);
final double si_77=Math.sin(th_75);
double y_78=(-9.0);
L_80:for(int i_79=0;i_79<2;i_79++){
final double al_81=K0[i_79];
{
final double h_82=((al_81*co_76)-(2.08*si_77));
final double v_83=((al_81*si_77)+(2.08*co_76));
y_78=Math.max(y_78,alturaPe(N_21,n_22,S_23,new double[]{((4.35*S_23)+(d_69[0]*(h_82+ab_71))),(22.35+v_83),((-3.2)+(d_69[1]*(h_82+ab_71)))}));
}
}
return y_78;
};
double th_72=(((-ar_45)*46.0)*0.017453292519943295);
{
double g_73=0.0;
for(;((g_73<14.0)&&(alvo_74.f(th_72)>24.5));g_73++){
th_72-=0.08726646259971647;
}
}
poe(((("pata_"+n_22)+"_")+"1"),eixo(k_70,th_72),new double[]{(d_69[0]*ab_71),0.0,(d_69[1]*ab_71)});
}
{
final double[] d_85=new double[]{(0.8983843609192009*S_23),0.43921013200494263};
final double[] k_86=new double[]{(-d_85[1]),d_85[0]};
final double ab_87=((0.75*clamp(ou(m_manual,0.0),0.0,1.0))*(1.0-ar_45));
final F0 alvo_90=(double th_91)->{
final double co_92=Math.cos(th_91);
final double si_93=Math.sin(th_91);
double y_94=(-9.0);
L_96:for(int i_95=0;i_95<2;i_95++){
final double al_97=K0[i_95];
{
final double h_98=((al_97*co_92)-(2.08*si_93));
final double v_99=((al_97*si_93)+(2.08*co_92));
y_94=Math.max(y_94,alturaPe(N_21,n_22,S_23,new double[]{((4.35*S_23)+(d_85[0]*(h_98+ab_87))),(22.35+v_99),(1.0+(d_85[1]*(h_98+ab_87)))}));
}
}
return y_94;
};
double th_88=(((-ar_45)*46.0)*0.017453292519943295);
{
double g_89=0.0;
for(;((g_89<14.0)&&(alvo_90.f(th_88)>24.5));g_89++){
th_88-=0.08726646259971647;
}
}
poe(((("pata_"+n_22)+"_")+"2"),eixo(k_86,th_88),new double[]{(d_85[0]*ab_87),0.0,(d_85[1]*ab_87)});
}
{
final double[] d_101=new double[]{(0.09950371902099893*S_23),0.9950371902099893};
final double[] k_102=new double[]{(-d_101[1]),d_101[0]};
final double ab_103=((0.75*clamp(ou(m_manual,0.0),0.0,1.0))*(1.0-ar_45));
final F0 alvo_106=(double th_107)->{
final double co_108=Math.cos(th_107);
final double si_109=Math.sin(th_107);
double y_110=(-9.0);
L_112:for(int i_111=0;i_111<2;i_111++){
final double al_113=K0[i_111];
{
final double h_114=((al_113*co_108)-(2.08*si_109));
final double v_115=((al_113*si_109)+(2.08*co_108));
y_110=Math.max(y_110,alturaPe(N_21,n_22,S_23,new double[]{((2.0*S_23)+(d_101[0]*(h_114+ab_103))),(22.35+v_115),(2.6+(d_101[1]*(h_114+ab_103)))}));
}
}
return y_110;
};
double th_104=(((-ar_45)*46.0)*0.017453292519943295);
{
double g_105=0.0;
for(;((g_105<14.0)&&(alvo_106.f(th_104)>24.5));g_105++){
th_104-=0.08726646259971647;
}
}
poe(((("pata_"+n_22)+"_")+"3"),eixo(k_102,th_104),new double[]{(d_101[0]*ab_103),0.0,(d_101[1]*ab_103)});
}
}
}
}
}
@Override protected Nasce nasce(Fonte f_116,double i_117){
final double s_118=sorte();
final double[] d_119=new double[]{((f_116.d[0]*0.35)+((sorte()-0.5)*0.8)),(-1.0),((f_116.d[2]*0.35)+((sorte()-0.5)*0.8))};
final double l_120=hip(d_119[0],d_119[1],d_119[2]);
return new Nasce(new double[]{(d_119[0]/l_120),(d_119[1]/l_120),(d_119[2]/l_120)},new double[]{(((f_116.d[0]*1.3)*Math.sin((s_118*5.0)))+((sorte()-0.5)*0.8)),(((-5.6)*s_118)*0.8),((f_116.d[2]*1.3)+((sorte()-0.5)*0.8))});
}
@Override protected void perto(){
final double T_121=m_tempo;
final double c_122=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_123=clamp(((-m_vy)/16.0),(-0.5),1.0);
final F1 cor_153=(double[] x_154)->{
return x_154;
};
final double sg_124=((m_vf<0.0)?(-1.0):1.0);
final F1 nor_129=(double[] a_130)->{
final double l_131=ou(hip(a_130[0],a_130[1],a_130[2]),1.0);
return new double[]{(a_130[0]/l_131),(a_130[1]/l_131),(a_130[2]/l_131)};
};
final F2 cz_146=(double[] a_147,double[] b_148)->{
return new double[]{((a_147[1]*b_148[2])-(a_147[2]*b_148[1])),((a_147[2]*b_148[0])-(a_147[0]*b_148[2])),((a_147[0]*b_148[1])-(a_147[1]*b_148[0]))};
};
final F3 bolha_203=(double[] p_204,double h_205,double op_206)->{
L_208:for(int i_207=0;i_207<2;i_207++){
final double g_209=K15[i_207];
{
final double t_210=Math.cos(g_209);
final double t_211=Math.sin(g_209);
final double[] A_212=new double[]{((((x_r[0]*t_210)+(x_u[0]*t_211))*h_205)*0.93),((((x_r[1]*t_210)+(x_u[1]*t_211))*h_205)*0.93),((((x_r[2]*t_210)+(x_u[2]*t_211))*h_205)*0.93)};
final double t_213=Math.cos(g_209);
final double t_214=Math.sin(g_209);
final double[] B_215=new double[]{((((x_u[0]*t_213)-(x_r[0]*t_214))*h_205)*0.93),((((x_u[1]*t_213)-(x_r[1]*t_214))*h_205)*0.93),((((x_u[2]*t_213)-(x_r[2]*t_214))*h_205)*0.93)};
quad(p_204,A_212,B_215,cor_153.f(K16),(op_206*0.3));
}
}
{
double k_216=0.0;
for(;(k_216<8.0);k_216++){
{
final double g_217=((k_216*6.283185307179586)/8.0);
final double t_218=Math.cos(g_217);
final double t_219=Math.sin(g_217);
final double[] e_220=new double[]{((x_r[0]*t_218)+(x_u[0]*t_219)),((x_r[1]*t_218)+(x_u[1]*t_219)),((x_r[2]*t_218)+(x_u[2]*t_219))};
final double t_221=Math.cos(g_217);
final double t_222=Math.sin(g_217);
final double[] t_223=new double[]{((x_u[0]*t_221)-(x_r[0]*t_222)),((x_u[1]*t_221)-(x_r[1]*t_222)),((x_u[2]*t_221)-(x_r[2]*t_222))};
quad(new double[]{(p_204[0]+(e_220[0]*h_205)),(p_204[1]+(e_220[1]*h_205)),(p_204[2]+(e_220[2]*h_205))},new double[]{((t_223[0]*h_205)*0.42),((t_223[1]*h_205)*0.42),((t_223[2]*h_205)*0.42)},new double[]{((e_220[0]*h_205)*0.11),((e_220[1]*h_205)*0.11),((e_220[2]*h_205)*0.11)},cor_153.f(K17),(op_206*0.85));
}
}
}
pt(new double[]{(p_204[0]+(((x_u[0]*0.38)-(x_r[0]*0.35))*h_205)),(p_204[1]+(((x_u[1]*0.38)-(x_r[1]*0.35))*h_205)),(p_204[2]+(((x_u[2]*0.38)-(x_r[2]*0.35))*h_205))},(h_205*0.24),cor_153.f(K18),op_206);
pt(new double[]{(p_204[0]-(((x_u[0]*0.35)-(x_r[0]*0.4))*h_205)),(p_204[1]-(((x_u[1]*0.35)-(x_r[1]*0.4))*h_205)),(p_204[2]-(((x_u[2]*0.35)-(x_r[2]*0.4))*h_205))},(h_205*0.12),cor_153.f(K19),(op_206*0.8));
};
final F4 viva_171=(double[] p_172,double[] dir_173,double h_174,double fase_175)->{
final double[] e_176=nor_129.f(cz_146.f(dir_173,x_d));
final double pu_177=(1.0+(0.14*Math.sin(((T_121*5.0)+fase_175))));
final double w_178=(h_174*pu_177);
final double al_179=(h_174*(1.12-(0.14*Math.sin(((T_121*5.0)+fase_175)))));
pt(p_172,(h_174*1.25),cor_153.f(K9),0.08);
L_181:for(int i_180=0;i_180<4;i_180++){
final double s_182=K10[i_180];
final double m_183=K11[i_180];
final double o_184=K12[i_180];
double[] k_185=K13[i_180];
quad(new double[]{(p_172[0]+((dir_173[0]*al_179)*s_182)),(p_172[1]+((dir_173[1]*al_179)*s_182)),(p_172[2]+((dir_173[2]*al_179)*s_182))},new double[]{((e_176[0]*w_178)*m_183),((e_176[1]*w_178)*m_183),((e_176[2]*w_178)*m_183)},new double[]{((dir_173[0]*al_179)*0.2),((dir_173[1]*al_179)*0.2),((dir_173[2]*al_179)*0.2)},cor_153.f(k_185),o_184);
}
{
double n_186=0.0;
for(;(n_186<5.0);n_186++){
{
final double x0_187=(((n_186-2.0)*0.42)*w_178);
double[] a_188=new double[]{((p_172[0]-((dir_173[0]*al_179)*0.3))+(e_176[0]*x0_187)),((p_172[1]-((dir_173[1]*al_179)*0.3))+(e_176[1]*x0_187)),((p_172[2]-((dir_173[2]*al_179)*0.3))+(e_176[2]*x0_187))};
{
double k_189=1.0;
for(;(k_189<5.0);k_189++){
{
final double t_190=Math.sin(((((T_121*4.0)-(k_189*0.9))+(n_186*1.3))+fase_175));
final double[] b_191=new double[]{((p_172[0]-(dir_173[0]*((al_179*0.3)+((k_189*h_174)*0.5))))+(e_176[0]*((x0_187*(1.0+(0.16*k_189)))+((h_174*0.24)*t_190)))),((p_172[1]-(dir_173[1]*((al_179*0.3)+((k_189*h_174)*0.5))))+(e_176[1]*((x0_187*(1.0+(0.16*k_189)))+((h_174*0.24)*t_190)))),((p_172[2]-(dir_173[2]*((al_179*0.3)+((k_189*h_174)*0.5))))+(e_176[2]*((x0_187*(1.0+(0.16*k_189)))+((h_174*0.24)*t_190))))};
final double[] t_192=new double[]{((b_191[0]-a_188[0])/2.0),((b_191[1]-a_188[1])/2.0),((b_191[2]-a_188[2])/2.0)};
final double[] z_193=nor_129.f(cz_146.f(t_192,x_d));
quad(new double[]{((a_188[0]+b_191[0])/2.0),((a_188[1]+b_191[1])/2.0),((a_188[2]+b_191[2])/2.0)},t_192,new double[]{((z_193[0]*h_174)*0.075),((z_193[1]*h_174)*0.075),((z_193[2]*h_174)*0.075)},cor_153.f(K14),(0.75-(0.12*k_189)));
a_188=b_191;
}
}
}
}
}
}
};
L_126:for(int i_125=0;i_125<2;i_125++){
final double i_127=i_125;
final Fonte f_128=fonte((int)(i_127));
final double[] hz_132=nor_129.f(new double[]{((f_128.d[0]*0.9)+(vdd(i_127)?0.25:(-0.25))),0.0,(f_128.d[2]*0.9)});
final double L_133=((5.6*(1.0-(0.3*c_122)))+(4.5*Math.max(0.0,q_123)));
final F5 em_135=(double s_136,double dx_137)->{
final double env_138=Math.min(1.0,(s_136*3.2));
final double o_139=((((((1.55*((1.0-(0.25*c_122))-(0.3*Math.max(0.0,q_123))))*env_138)*Math.sin(((((s_136*6.283185307179586)*0.86)-0.15)+(((0.42*Math.sin((((T_121*6.283185307179586)*0.32)+(i_127*1.9))))*s_136)*2.0))))+((2.5*Math.min(1.0,(s_136*1.7)))*(1.0-(0.4*Math.max(0.0,q_123)))))+((0.14*s_136)*Math.sin((((T_121*2.7)-(s_136*7.0))+i_127))))+dx_137);
final double z_140=(((0.5*env_138)*Math.sin((((s_136*4.6)-(T_121*1.9))+(i_127*2.0))))*(1.0+c_122));
return new double[]{(f_128.p[0]+(hz_132[0]*o_139)),((f_128.p[1]-(L_133*s_136))+((q_123<0.0)?((1.6*(-q_123))*s_136):0.0)),(((f_128.p[2]+(hz_132[2]*o_139))+z_140)+((((5.2*c_122)*sg_124)*s_136)*s_136))};
};
double n_134=30.0;
double[] A_141=em_135.f(0.0,0.0);
{
double k_142=0.0;
for(;(k_142<n_134);k_142++){
{
final double s_143=((k_142+1.0)/n_134);
final double[] D_144=em_135.f(s_143,0.0);
final double[] t_145=new double[]{((D_144[0]-A_141[0])/2.0),((D_144[1]-A_141[1])/2.0),((D_144[2]-A_141[2])/2.0)};
final double[] e_149=nor_129.f(cz_146.f(t_145,x_d));
final double w_150=mix(0.36,0.14,Math.pow((k_142/n_134),0.8));
final double[] M_151=new double[]{((A_141[0]+D_144[0])/2.0),((A_141[1]+D_144[1])/2.0),((A_141[2]+D_144[2])/2.0)};
final double[] t2_152=new double[]{(t_145[0]*1.12),(t_145[1]*1.12),(t_145[2]*1.12)};
quad(M_151,t2_152,new double[]{((e_149[0]*w_150)*1.75),((e_149[1]*w_150)*1.75),((e_149[2]*w_150)*1.75)},cor_153.f(K1),0.1);
quad(M_151,t2_152,new double[]{(e_149[0]*w_150),(e_149[1]*w_150),(e_149[2]*w_150)},cor_153.f(K2),0.62);
L_156:for(int i_155=0;i_155<2;i_155++){
final double g_157=K3[i_155];
quad(new double[]{(M_151[0]+(((e_149[0]*w_150)*0.9)*g_157)),(M_151[1]+(((e_149[1]*w_150)*0.9)*g_157)),(M_151[2]+(((e_149[2]*w_150)*0.9)*g_157))},t2_152,new double[]{((e_149[0]*w_150)*0.13),((e_149[1]*w_150)*0.13),((e_149[2]*w_150)*0.13)},cor_153.f(K4),0.8);
}
final double v_158=(((k_142*0.62)-(T_121*3.1))+i_127);
final double fr_159=(v_158-Math.floor(v_158));
if((fr_159<0.42)){
final double t_160=Math.floor(v_158);
quad(new double[]{(M_151[0]+(((e_149[0]*w_150)*0.38)*((acaso((t_160+(i_127*9.0)))>0.5)?1.0:(-1.0)))),(M_151[1]+(((e_149[1]*w_150)*0.38)*((acaso((t_160+(i_127*9.0)))>0.5)?1.0:(-1.0)))),(M_151[2]+(((e_149[2]*w_150)*0.38)*((acaso((t_160+(i_127*9.0)))>0.5)?1.0:(-1.0))))},t_145,new double[]{((e_149[0]*w_150)*0.3),((e_149[1]*w_150)*0.3),((e_149[2]*w_150)*0.3)},cor_153.f(K5),0.85);
}
A_141=D_144;
}
}
}
pt(f_128.p,0.62,cor_153.f(K6),0.3);
L_166:for(int i_165=0;i_165<2;i_165++){
final double s_167=K7[i_165];
final double h_168=K8[i_165];
{
final double[] p_169=em_135.f(s_167,((s_167<1.0)?0.35:0.0));
final double[] p0_170=em_135.f((s_167-0.06),((s_167<1.0)?0.35:0.0));
viva_171.f(p_169,nor_129.f(new double[]{((p_169[0]-p0_170[0])+(hz_132[0]*0.4)),((p_169[1]-p0_170[1])-0.1),(p_169[2]-p0_170[2])}),h_168,((i_127*2.0)+(s_167*3.0)));
}
}
{
double k_194=0.0;
for(;(k_194<11.0);k_194++){
{
final double z_195=(((T_121*0.2)+(k_194/11.0))+(acaso((k_194+(i_127*40.0)))*0.5));
final double cy_196=Math.floor(z_195);
final double t_197=(z_195-cy_196);
final double s_198=acaso((((k_194*3.3)+(cy_196*7.7))+(i_127*13.0)));
final double lado_199=((acaso((((k_194*5.1)+cy_196)+i_127))>0.5)?1.0:(-1.0));
final double[] b_200=em_135.f(clamp((t_197*1.15),0.0,1.12),(lado_199*(0.95+(1.5*s_198))));
final double h_201=((0.13+(0.27*acaso(((k_194*9.1)+(cy_196*2.2)))))*(1.0+(0.1*Math.sin(((T_121*6.0)+k_194)))));
final double op_202=(Math.min(1.0,(t_197*7.0))*Math.min(1.0,((1.0-t_197)*5.0)));
b_200[2]+=((acaso((((k_194*2.7)+cy_196)+(i_127*3.0)))-0.5)*1.8);
bolha_203.f(b_200,h_201,op_202);
}
}
}
}
if(!Double.isNaN(m_resp)){
{
final double t_224=m_resp;
final double F_225=m_respF;
final double op_226=Math.pow((1.0-t_224),1.3);
final double R_227=(3.5+((13.0*F_225)*(1.0-Math.pow((1.0-t_224),2.4))));
double n_228=36.0;
{
double k_229=0.0;
for(;(k_229<n_228);k_229++){
{
final double g_230=((k_229/n_228)*6.283185307179586);
final double[] e_231=new double[]{Math.cos(g_230),0.0,Math.sin(g_230)};
final double[] l_232=new double[]{(-Math.sin(g_230)),0.0,Math.cos(g_230)};
final double[] t_235=new double[]{((0.5*(1.0-t_224))+0.12),0.16,0.22};
L_234:for(int i_233=0;i_233<3;i_233++){
double a_236=K20[i_233];
final double w_237=t_235[i_233];
final double o_238=K21[i_233];
final double[] k2_239=K22[i_233];
quad(new double[]{((e_231[0]*R_227)*a_236),24.36,((e_231[2]*R_227)*a_236)},new double[]{(((((l_232[0]*R_227)*a_236)*3.141592653589793)/n_228)*1.05),(((((l_232[1]*R_227)*a_236)*3.141592653589793)/n_228)*1.05),(((((l_232[2]*R_227)*a_236)*3.141592653589793)/n_228)*1.05)},new double[]{(e_231[0]*w_237),(e_231[1]*w_237),(e_231[2]*w_237)},cor_153.f(k2_239),(op_226*o_238));
}
}
}
}
{
double k_240=0.0;
for(;(k_240<30.0);k_240++){
{
final double g_241=(((k_240+(acaso(k_240)*0.6))/30.0)*6.283185307179586);
final double v_242=(0.55+(0.45*acaso((k_240+50.0))));
final double y_243=(24.2-((F_225*v_242)*((34.0*t_224)-((42.0*t_224)*t_224))));
final double R2_244=(3.0+((F_225*(9.0+(3.0*acaso((k_240+90.0)))))*t_224));
if((y_243>24.35)){
continue;
}
final double[] p_245=new double[]{(Math.cos(g_241)*R2_244),y_243,(Math.sin(g_241)*R2_244)};
final double h_246=(0.52*(1.0-(0.5*t_224)));
quad(p_245,new double[]{((x_r[0]*h_246)*0.55),((x_r[1]*h_246)*0.55),((x_r[2]*h_246)*0.55)},new double[]{((x_u[0]*h_246)*(1.7-(1.2*t_224))),((x_u[1]*h_246)*(1.7-(1.2*t_224))),((x_u[2]*h_246)*(1.7-(1.2*t_224)))},cor_153.f(K23),(op_226*0.85));
pt(new double[]{p_245[0],(p_245[1]-(h_246*0.5)),p_245[2]},(h_246*0.35),cor_153.f(K24),op_226);
}
}
}
}
}
}
@Override protected boolean grao(Grao g_247){
final F1 co_256=(double[] x_257)->{
return x_257;
};
final double h_248=g_247.r;
if(((((Math.abs(x_p[0])<5.5)&&(x_p[1]<1.5))&&(x_p[1]>(-10.0)))&&(x_p[2]<(-2.5)))){
x_op*=0.12;
}
if((g_247.s<0.3)){
{
final double a0_249=(g_247.s*40.0);
{
double k_250=0.0;
for(;(k_250<5.0);k_250++){
{
final double s_251=(((k_250-2.5)+0.5)*0.42);
final double des_252=(1.0+(x_t*1.7));
final double w_253=(0.5*Math.sin(((a0_249+(k_250*1.1))+(g_247.t*5.0))));
final double[] q_254=new double[]{(x_p[0]+((w_253*0.5)*x_r[0])),(x_p[1]-(s_251*des_252)),((x_p[2]+((w_253*0.5)*x_r[2]))+((s_251*0.5)*des_252))};
final double o_255=(x_op*((x_t>0.45)?Math.max(0.0,(1.0-((x_t-0.45)*(1.2+(k_250*0.5))))):1.0));
quad(q_254,new double[]{(((x_r[0]*h_248)*0.85)*(1.0-(0.4*x_t))),(((x_r[1]*h_248)*0.85)*(1.0-(0.4*x_t))),(((x_r[2]*h_248)*0.85)*(1.0-(0.4*x_t)))},new double[]{(x_u[0]*0.24),(x_u[1]*0.24),(x_u[2]*0.24)},co_256.f(K25),(o_255*0.6));
quad(new double[]{(q_254[0]+((x_r[0]*h_248)*0.5)),(q_254[1]+((x_r[1]*h_248)*0.5)),(q_254[2]+((x_r[2]*h_248)*0.5))},new double[]{((x_r[0]*h_248)*0.16),((x_r[1]*h_248)*0.16),((x_r[2]*h_248)*0.16)},new double[]{(x_u[0]*0.24),(x_u[1]*0.24),(x_u[2]*0.24)},co_256.f(K26),(o_255*0.8));
}
}
}
return true;
}
}
if((g_247.s<0.78)){
{
final double e_258=((x_t>0.84)?((x_t-0.84)/0.16):0.0);
final double R_259=((h_248*(1.0+(0.35*x_t)))*(1.0+(1.1*e_258)));
final double o_260=(x_op*(vdd(e_258)?(1.0-e_258):1.0));
if(!(vdd(e_258))){
pt(x_p,(R_259*0.86),co_256.f(K16),(o_260*0.28));
}
{
double k_261=0.0;
for(;(k_261<6.0);k_261++){
{
final double a_262=(((k_261*6.283185307179586)/6.0)+0.3);
final double t_263=Math.cos(a_262);
final double t_264=Math.sin(a_262);
final double[] q_265=new double[]{((x_r[0]*t_263)+(x_u[0]*t_264)),((x_r[1]*t_263)+(x_u[1]*t_264)),((x_r[2]*t_263)+(x_u[2]*t_264))};
final double t_266=Math.cos(a_262);
final double t_267=Math.sin(a_262);
final double[] l_268=new double[]{((x_u[0]*t_266)-(x_r[0]*t_267)),((x_u[1]*t_266)-(x_r[1]*t_267)),((x_u[2]*t_266)-(x_r[2]*t_267))};
quad(new double[]{(x_p[0]+(q_265[0]*R_259)),(x_p[1]+(q_265[1]*R_259)),(x_p[2]+(q_265[2]*R_259))},new double[]{((l_268[0]*R_259)*(vdd(e_258)?0.22:0.55)),((l_268[1]*R_259)*(vdd(e_258)?0.22:0.55)),((l_268[2]*R_259)*(vdd(e_258)?0.22:0.55))},new double[]{((q_265[0]*R_259)*0.14),((q_265[1]*R_259)*0.14),((q_265[2]*R_259)*0.14)},co_256.f(K27),o_260);
}
}
}
if(!(vdd(e_258))){
pt(new double[]{(x_p[0]+(((x_u[0]-x_r[0])*R_259)*0.36)),(x_p[1]+(((x_u[1]-x_r[1])*R_259)*0.36)),(x_p[2]+(((x_u[2]-x_r[2])*R_259)*0.36))},(R_259*0.24),co_256.f(K28),o_260);
}
return true;
}
}
quad(x_p,new double[]{((x_r[0]*h_248)*0.42),((x_r[1]*h_248)*0.42),((x_r[2]*h_248)*0.42)},new double[]{((x_u[0]*h_248)*(1.0-(0.4*x_t))),((x_u[1]*h_248)*(1.0-(0.4*x_t))),((x_u[2]*h_248)*(1.0-(0.4*x_t)))},co_256.f(K29),(x_op*0.9));
pt(new double[]{x_p[0],(x_p[1]-(h_248*0.25)),x_p[2]},(h_248*0.2),co_256.f(K24),x_op);
return true;
}
}
