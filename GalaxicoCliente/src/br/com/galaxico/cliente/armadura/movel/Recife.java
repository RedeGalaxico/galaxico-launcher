package br.com.galaxico.cliente.armadura.movel;

/** Corais dos ombros, aquário, flor da válvula, nadadeiras e plâncton do Cultivador de Recife. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Recife extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final String[] K3={"e","d"};
private static final double[] K4={-3.05,3.05};
private static final double[] K5={-3.9,0.0,3.9};
private static final double[] K6={150.0,170.0,200.0};
private static final double[] K7={236.0,240.0,255.0};
private static final double[] K8={214.0,170.0,222.0};
private static final double[] K9={255.0,255.0,255.0};
private static final double[] K10={255.0,150.0,210.0};
private static final double[] K11={255.0,96.0,184.0};
private static final double[] K12={255.0,232.0,246.0};
private static final double[] K13={255.0,196.0,230.0};
private static final double[] K14={0.28,0.46,0.64};
private static final double[] K15={255.0,160.0,140.0};
private static final double[] K16={226.0,232.0,252.0};
private static final double[] K17={232.0,160.0,214.0};
private static final double[] K18={255.0,150.0,212.0};
private static final double[] K19={255.0,84.0,174.0};
private double m_flor=Double.NaN;
private double m_faseAntes=Double.NaN;
private double m_solto=Double.NaN;
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double f(double a0);}
private interface F1{double[] f(double a0,double a1,double a2);}
private interface F2{double[] f(double a0,double a1,double a2,double a3,double a4);}
private interface F3{double f(double a0,double a1,double a2);}
private interface F4{double f(double a0,double a1);}
private interface F5{double f(F0 a0,double a1);}
private interface F6{double f(F0 a0,double a1);}
private interface F7{double[] f(double[] a0);}
private interface F8{void f(double[] a0,double a1,double a2);}
private interface F9{void f(double[] a0,double a1,double a2,double a3,boolean a4);}
private interface F10{double[] f(double a0,double a1,double a2,double a3);}
Recife(){
super(new Cfg(new String[]{"coral_d","coral_e"},new double[][]{{-7.75,-4.6,0.0},{7.75,-4.6,0.0}},new double[][]{{-0.22,-0.975,0.0},{0.22,-0.975,0.0}},new double[][]{{255.0,217.0,238.0},{255.0,127.0,192.0},{196.0,58.0,134.0}},new double[][]{{255.0,240.0,250.0},{255.0,214.0,238.0}},
2.4,4.2,110.0,new double[]{0.8,1.5},0.18,new double[]{0.25,0.8},2.8,0.3,new double[]{0.13,0.3},4,0.0055,3.0,100,
10.0,34,new double[]{2.2,4.8},new double[]{0.65,1.15}));
}
private double[] eixo(double[] k_121,double a_122){
final double w_123=Math.cos(((a_122*0.017453292519943295)/2.0));
final double s_124=Math.sin(((a_122*0.017453292519943295)/2.0));
final double x_125=(k_121[0]*s_124);
final double z_126=(k_121[1]*s_124);
return new double[]{(Math.atan2(((2.0*w_123)*x_125),(1.0-((2.0*x_125)*x_125)))/0.017453292519943295),(Math.asin(Math.max((-1.0),Math.min(1.0,(((-2.0)*x_125)*z_126))))/0.017453292519943295),(Math.atan2(((2.0*w_123)*z_126),(1.0-((2.0*z_126)*z_126)))/0.017453292519943295)};
}
private double[] rx(double[] p_59,double py_60,double a_61){
final double c_62=Math.cos((a_61*0.017453292519943295));
final double s_63=Math.sin((a_61*0.017453292519943295));
final double y_64=(p_59[1]-py_60);
return new double[]{p_59[0],((py_60+(y_64*c_62))-(p_59[2]*s_63)),((y_64*s_63)+(p_59[2]*c_62))};
}
private double alturaPe(String N_55,String n_56,double s_57,double[] p_58){
p_58=rx(p_58,22.0,pega((n_56+"Foot")).r[0]);
p_58=rx(p_58,18.0,pega((n_56+"BootShin")).r[0]);
final Giro q_65=pega((("armor"+N_55)+"Boot"));
final double[] m_66=giro3(q_65.r);
final double[] v_67=leva3(m_66,new double[]{(p_58[0]-(2.0*s_57)),(p_58[1]-12.0),p_58[2]});
return ((v_67[1]+12.0)+q_65.t[1]);
}
private double[] noPe(double u_51,double y_52,double f_53){
return new double[]{((2.3+(u_51*0.9659258262890683))+(f_53*0.25881904510252074)),y_52,(((-1.3)-(f_53*0.9659258262890683))+(u_51*0.25881904510252074))};
}
private double acaso(double k_157){
final double s_158=(Math.sin(((k_157*127.1)+11.7))*43758.5453);
return (s_158-Math.floor(s_158));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.08+(0.06*Math.sin((((m_tempo*3.141592653589793)/3.0)*2.0))))),(0.26*m_corrida)),(0.42*m_flutua)),(0.6*m_pouso)),6.0);
if(Double.isNaN(m_flor)){
{
m_flor=0.0;
m_faseAntes=m_fase;
}
}
double df_2=(m_fase-m_faseAntes);
df_2-=Math.floor(df_2+.5);
m_faseAntes=m_fase;
final double an_3=m_pAnda;
final double q_4=m_flutua;
m_flor+=((((240.0*q_4)+(430.0*ou(m_manual,0.0)))*dt_1)+(((Math.abs(df_2)*mix(90.0,144.0,m_pCorre))*an_3)*(1.0-q_4)));
m_solto=((m_noAr>0.0)?Math.min(30.0,(ou(m_solto,0.0)+(dt_1*40.0))):ap2(ou(m_solto,0.0),0.0,26.0));
if((m_noAr>0.3)){
m_voava=1.0;
}
else{
if(((m_noAr==0.0)&&vdd(m_voava))){
{
m_voava=0.0;
m_tPouso=m_tempo;
}
}
}
}
@Override protected void quadro(){
final double a_5=clamp(m_abre,0.0,1.0);
final double w_6=m_relogio;
final double t_7=((m_tempo*3.141592653589793)/3.0);
final double c_8=m_corrida;
final double f_9=m_flutua;
final double[] v_10=m_v;
L_12:for(int i_11=0;i_11<2;i_11++){
double l_13=K0[i_11];
final double s_14=K1[i_11];
final String n_15=K2[i_11];
{
final double k_16=suave(((v_10[(int)(((9.0+(l_13*4.0))+1.0))]-12.0)/62.0));
final double fo_17=(0.5*Math.min(1.0,(c_8+m_noAr)));
final double K_18=Math.max(k_16,0.65);
final double[] A_19=giro3(pega((vdd(l_13)?"armorLeftArm":"armorRightArm")).r);
final double[] D0_20=giro3(pega("armorBody").r);
final double[] I_21=volta(A_19);
final double[] D_22=vezes(I_21,vezes(D0_20,giro3(new double[]{0.0,0.0,((s_14*(-8.0))*k_16)})));
final String nt_23=(n_15+"_tip");
poe(n_15,euler3(vezes(parte3(D_22,K_18),giro3(new double[]{pega(n_15).r[0],pega(n_15).r[1],(pega(n_15).r[2]-(((s_14*8.0)*fo_17)*(1.0-k_16)))}))),leva3(I_21,leva3(D0_20,new double[]{((-((3.1*k_16)+(fo_17*(1.0-k_16))))*s_14),((-0.5)*k_16),0.0})));
poe(nt_23,euler3(vezes(parte3(volta(D_22),(0.6*(K_18-k_16))),giro3(pega(nt_23).r))),null);
}
}
L_25:for(int i_24=0;i_24<2;i_24++){
String l_26=K3[i_24];
final double s_27=K1[i_24];
{
final double o_28=((s_27>0.0)?0.0:1.7);
final double tr_29=(((c_8*2.4)+(f_9*3.6))*Math.sin(((w_6*2.3)+o_28)));
poe(("coral_"+l_26),new double[]{((1.6*Math.sin((t_7+o_28)))+(tr_29*0.5)),0.0,((s_27*((1.4*Math.sin(((t_7*2.0)+o_28)))+(5.0*a_5)))+(tr_29*0.6))},null);
poe(("luz_vaso_"+l_26),new double[]{0.0,0.0,0.0},new double[]{0.0,((-0.8)*suave(((a_5-0.45)/0.45))),0.0});
final F0 os_30=(double k_31)->{
return (((2.2*Math.sin((((t_7*2.0)+(k_31*2.1))+o_28)))+((a_5*6.0)*Math.sin((((m_tempo*6.5)+(k_31*1.9))+o_28))))+tr_29);
};
poe((("ramo_"+l_26)+"0"),new double[]{((24.0*a_5)+os_30.f(0.0)),0.0,((s_27*(13.0*a_5))+(os_30.f(1.0)*0.6))},null);
poe((("ramo_"+l_26)+"1"),new double[]{(os_30.f(2.0)*0.8),0.0,((s_27*((-7.0)*a_5))+os_30.f(3.0))},null);
poe((("ramo_"+l_26)+"2"),new double[]{(((-25.0)*a_5)+os_30.f(4.0)),0.0,((s_27*(11.0*a_5))+(os_30.f(5.0)*0.6))},null);
}
}
final F0 ag_35=(double k_36)->{
return ((((3.2+(2.4*c_8))+(3.0*f_9))*Math.sin(((t_7*2.0)+k_36)))+((a_5*9.0)*Math.sin(((m_tempo*5.0)+k_36))));
};
L_33:for(int i_32=0;i_32<2;i_32++){
final double k_34=K0[i_32];
{
poe(("alga_"+n(k_34)),new double[]{(ag_35.f((k_34*2.0))*0.35),0.0,(ag_35.f(((k_34*2.0)+0.6))*0.8)},null);
poe((("alga_"+n(k_34))+"_tip"),new double[]{(ag_35.f(((k_34*2.0)-0.8))*0.5),0.0,(ag_35.f(((k_34*2.0)-0.5))*1.5)},null);
}
}
poe("aq_coral",new double[]{0.0,0.0,((1.1*Math.sin(((t_7*2.0)+1.0)))+((a_5*4.5)*Math.sin((m_tempo*4.2))))},null);
poe("aq_lilas",new double[]{0.0,0.0,((1.8*Math.sin(((t_7*2.0)+2.4)))+((a_5*6.0)*Math.sin(((m_tempo*4.6)+1.0))))},null);
poe("aq_anemona",new double[]{0.0,0.0,((1.4*Math.sin(((t_7*2.0)+3.0)))+((a_5*5.0)*Math.sin(((m_tempo*5.4)+2.0))))},new double[]{0.0,((-0.14)*a_5),0.0});
poe("flor",new double[]{0.0,0.0,(((9.0*Math.sin(t_7))+m_flor)%360.0)},null);
{
double l_37=0.0;
for(;(l_37<2.0);l_37++){
{
final double s_38=(vdd(l_37)?1.0:(-1.0));
final String N_39=(vdd(l_37)?"Left":"Right");
final String n_40=(vdd(l_37)?"left":"right");
final double lim_41=(24.5+ou(m_solto,0.0));
final double[] k_42=new double[]{0.9659258262890683,(s_38*0.25881904510252074)};
final F1 E_47=(double u_48,double y_49,double q_50)->{
final double[] p_54=noPe(u_48,y_49,q_50);
return new double[]{(p_54[0]*s_38),p_54[1],p_54[2]};
};
final F2 gira_82=(double y_83,double q_84,double D_85,double py_86,double g_87)->{
final double c0_88=Math.cos((g_87*0.017453292519943295));
final double s0_89=Math.sin((g_87*0.017453292519943295));
final double b_90=(q_84-D_85);
final double h_91=(y_83-py_86);
return new double[]{((py_86+(h_91*c0_88))+(b_90*s0_89)),((D_85+(b_90*c0_88))-(h_91*s0_89))};
};
final F3 alto_43=(double u_44,double y_45,double q_46)->{
return alturaPe(N_39,n_40,s_38,E_47.f(u_44,y_45,q_46));
};
final F0 p1_76=(double g_77)->{
double y_78=(-99.0);
L_80:for(int i_79=0;i_79<2;i_79++){
final double u_81=K4[i_79];
{
final double[] t_92=gira_82.f(24.42,5.2,2.7,23.9,g_77);
final double h_93=t_92[0];
final double q_94=t_92[1];
y_78=Math.max(y_78,alto_43.f(u_81,h_93,q_94));
}
}
return y_78;
};
final F4 p2_105=(double g1_106,double g2_107)->{
double y_108=(-99.0);
L_110:for(int i_109=0;i_109<3;i_109++){
final double u_111=K5[i_109];
{
final double[] t_112=gira_82.f(24.42,8.0,5.2,24.1,g2_107);
double h_113=t_112[0];
double q_114=t_112[1];
final double[] t_115=gira_82.f(h_113,q_114,2.7,23.9,g1_106);
h_113=t_115[0];
q_114=t_115[1];
y_108=Math.max(y_108,alto_43.f(u_111,h_113,q_114));
}
}
return y_108;
};
final F5 busca_73=(F0 alvo_74,double g0_75)->{
if((alvo_74.f(g0_75)<=lim_41)){
return g0_75;
}
double a0_95=g0_75;
double b0_96=(-85.0);
{
double i_97=0.0;
for(;(i_97<13.0);i_97++){
{
final double g_98=((a0_95+b0_96)/2.0);
if((alvo_74.f(g_98)>lim_41)){
a0_95=g_98;
}
else{
b0_96=g_98;
}
}
}
}
return b0_96;
};
final F6 busca_100=(F0 alvo_101,double g0_102)->{
if((alvo_101.f(g0_102)<=lim_41)){
return g0_102;
}
double a0_116=g0_102;
double b0_117=(-85.0);
{
double i_118=0.0;
for(;(i_118<13.0);i_118++){
{
final double g_119=((a0_116+b0_117)/2.0);
if((alvo_101.f(g_119)>lim_41)){
a0_116=g_119;
}
else{
b0_117=g_119;
}
}
}
}
return b0_117;
};
final double pe_68=alto_43.f(0.0,24.42,2.7);
final double ar_69=suave(clamp((((24.1-pe_68)/2.4)+f_9),0.0,1.0));
final double ba_70=Math.sin(((w_6*2.1)+(l_37*2.4)));
final double b1_71=(ar_69*(((7.0*ba_70)*(0.5+c_8))-(9.0*f_9)));
final double b2_72=(ar_69*(((11.0*Math.sin((((w_6*2.1)+(l_37*2.4))-1.0)))*(0.5+c_8))-(14.0*f_9)));
final double g1_99=busca_73.f(p1_76,b1_71);
final F0 f_103=(double g_104)->{
return p2_105.f(g1_99,g_104);
};
final double g2_120=busca_100.f(f_103,b2_72);
poe(("nad_"+n_40),eixo(k_42,g1_99),null);
poe((("nad_"+n_40)+"_tip"),eixo(k_42,g2_120),null);
final F0 h_128=(double g_129)->{
final double c0_130=Math.cos((g_129*0.017453292519943295));
final double s0_131=Math.sin((g_129*0.017453292519943295));
final double[] t_132=new double[]{alturaPe(N_39,n_40,s_38,new double[]{(s_38*0.0),((23.8+(0.620000000000001*c0_130))-(2.5*s0_131)),((2.3+(2.5*c0_130))+(0.620000000000001*s0_131))}),alturaPe(N_39,n_40,s_38,new double[]{(s_38*4.6),((23.8+(0.620000000000001*c0_130))-(2.5*s0_131)),((2.3+(2.5*c0_130))+(0.620000000000001*s0_131))})};
return Math.max(t_132[0],t_132[1]);
};
double g_127=0.0;
if((h_128.f(0.0)>lim_41)){
{
double a0_133=0.0;
double b0_134=85.0;
{
double i_135=0.0;
for(;(i_135<12.0);i_135++){
{
final double x_136=((a0_133+b0_134)/2.0);
if((h_128.f(x_136)>lim_41)){
a0_133=x_136;
}
else{
b0_134=x_136;
}
}
}
}
g_127=b0_134;
}
}
poe(("calc_"+n_40),new double[]{g_127,0.0,0.0},null);
}
}
}
}
@Override protected Nasce nasce(Fonte f_137,double i_138){
final double a_139=(sorte()*6.283);
final double b_140=(0.35+(0.5*sorte()));
final double[] d_141=new double[]{(f_137.d[0]+(Math.cos(a_139)*b_140)),(f_137.d[1]*0.7),(f_137.d[2]+(Math.sin(a_139)*b_140))};
final double l_142=ou(hip(d_141[0],d_141[1],d_141[2]),1.0);
final double k_143=sorte();
return new Nasce(new double[]{(d_141[0]/l_142),(d_141[1]/l_142),(d_141[2]/l_142)},new double[]{(((f_137.d[0]*k_143)*1.5)+(Math.cos(a_139)*1.8)),(((-2.6)*k_143)+1.2),(Math.sin(a_139)*1.8)});
}
@Override protected void perto(){
final double T_144=m_tempo;
final double c_145=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_146=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double ab_147=clamp(m_abre,0.0,1.0);
final double fo_148=clamp(((ab_147-0.45)/0.5),0.0,1.0);
final F7 co_178=(double[] x_179)->{
return x_179;
};
final F8 bolha_174=(double[] p_175,double h_176,double op_177)->{
pt(p_175,(h_176*0.8),co_178.f(K6),(op_177*0.13));
{
double k_180=0.0;
for(;(k_180<10.0);k_180++){
{
final double g_181=((k_180*6.283185307179586)/10.0);
final double t_182=Math.cos(g_181);
final double t_183=Math.sin(g_181);
final double[] e_184=new double[]{((x_r[0]*t_182)+(x_u[0]*t_183)),((x_r[1]*t_182)+(x_u[1]*t_183)),((x_r[2]*t_182)+(x_u[2]*t_183))};
final double t_185=Math.cos(g_181);
final double t_186=Math.sin(g_181);
final double[] t_187=new double[]{((x_u[0]*t_185)-(x_r[0]*t_186)),((x_u[1]*t_185)-(x_r[1]*t_186)),((x_u[2]*t_185)-(x_r[2]*t_186))};
final double m_188=(0.5+(0.5*Math.cos((g_181-2.4))));
quad(new double[]{(p_175[0]+(e_184[0]*h_176)),(p_175[1]+(e_184[1]*h_176)),(p_175[2]+(e_184[2]*h_176))},new double[]{((t_187[0]*h_176)*0.33),((t_187[1]*h_176)*0.33),((t_187[2]*h_176)*0.33)},new double[]{((e_184[0]*h_176)*0.085),((e_184[1]*h_176)*0.085),((e_184[2]*h_176)*0.085)},co_178.f(((m_188>0.5)?K7:K8)),(op_177*(0.5+(0.4*m_188))));
}
}
}
pt(new double[]{(p_175[0]+(((x_u[0]*0.45)-(x_r[0]*0.4))*h_176)),(p_175[1]+(((x_u[1]*0.45)-(x_r[1]*0.4))*h_176)),(p_175[2]+(((x_u[2]*0.45)-(x_r[2]*0.4))*h_176))},(h_176*0.17),co_178.f(K9),op_177);
pt(new double[]{(p_175[0]-(((x_u[0]*0.5)-(x_r[0]*0.4))*h_176)),(p_175[1]-(((x_u[1]*0.5)-(x_r[1]*0.4))*h_176)),(p_175[2]-(((x_u[2]*0.5)-(x_r[2]*0.4))*h_176))},(h_176*0.13),co_178.f(K10),(op_177*0.85));
};
final F9 vivo_197=(double[] p_198,double h_199,double g_200,double op_201,boolean est_202)->{
final double t_203=Math.cos(g_200);
final double t_204=Math.sin(g_200);
final double[] e_205=new double[]{((x_r[0]*t_203)+(x_u[0]*t_204)),((x_r[1]*t_203)+(x_u[1]*t_204)),((x_r[2]*t_203)+(x_u[2]*t_204))};
final double t_206=Math.cos(g_200);
final double t_207=Math.sin(g_200);
final double[] b_208=new double[]{((x_u[0]*t_206)-(x_r[0]*t_207)),((x_u[1]*t_206)-(x_r[1]*t_207)),((x_u[2]*t_206)-(x_r[2]*t_207))};
final double[] k_209=co_178.f(K11);
pt(p_198,(h_199*1.5),k_209,(op_201*0.12));
quad(p_198,new double[]{((e_205[0]*h_199)*1.35),((e_205[1]*h_199)*1.35),((e_205[2]*h_199)*1.35)},new double[]{((b_208[0]*h_199)*0.17),((b_208[1]*h_199)*0.17),((b_208[2]*h_199)*0.17)},k_209,op_201);
if(est_202){
{
quad(p_198,new double[]{((e_205[0]*h_199)*0.17),((e_205[1]*h_199)*0.17),((e_205[2]*h_199)*0.17)},new double[]{((b_208[0]*h_199)*1.1),((b_208[1]*h_199)*1.1),((b_208[2]*h_199)*1.1)},k_209,op_201);
pt(p_198,(h_199*0.32),co_178.f(K12),op_201);
}
}
else{
pt(new double[]{(p_198[0]+((e_205[0]*h_199)*0.8)),(p_198[1]+((e_205[1]*h_199)*0.8)),(p_198[2]+((e_205[2]*h_199)*0.8))},(h_199*0.26),co_178.f(K13),op_201);
}
};
final boolean atras_149=(x_d[2]>0.3);
L_151:for(int i_150=0;i_150<2;i_150++){
final double i_152=i_150;
final Fonte f_153=fonte((int)(i_152));
final double s_154=(vdd(i_152)?1.0:(-1.0));
final double H_155=((6.6*(1.0+(0.35*fo_148)))*(1.0-(0.35*Math.abs(c_145))));
final F10 pos_164=(double t_165,double a_166,double ra_167,double g_168)->{
final double x_169=(((f_153.p[0]+(s_154*(0.5+(0.9*t_165))))+(Math.cos(a_166)*ra_167))+(((s_154*1.4)*Math.max(0.0,q_146))*t_165));
final double z_170=((f_153.p[2]+(Math.sin(a_166)*ra_167))+(((6.0*c_145)*t_165)*t_165));
final double[] e_171=new double[]{x_169,((((f_153.p[1]+2.2)-(H_155*t_165))-((4.5*Math.max(0.0,q_146))*t_165))+(0.25*Math.sin(((T_144*2.2)+g_168)))),(z_170+(0.25*Math.sin(((T_144*1.6)+(g_168*2.0)))))};
if(((e_171[0]*s_154)<5.9)){
e_171[0]=(s_154*(5.9+((5.9-(e_171[0]*s_154))*0.3)));
}
return e_171;
};
{
double n_156=0.0;
for(;(n_156<9.0);n_156++){
{
final double z_159=((((T_144*0.2)*(1.0+(0.4*acaso((n_156+0.2)))))*(1.0+(0.35*fo_148)))+acaso((n_156+(i_152*31.0))));
double k_160=(((Math.floor(z_159)*17.0)+n_156)+(i_152*90.0));
final double t_161=(z_159-Math.floor(z_159));
final double h_162=(mix(0.16,0.62,Math.pow(acaso(k_160),1.7))*(0.75+(0.25*Math.min(1.0,(t_161*3.0)))));
final double a_163=(acaso((k_160+0.4))*6.283185307179586);
final double[] p_172=pos_164.f((0.12+(t_161*1.05)),a_163,(2.7*(0.35+(0.45*acaso((k_160+0.6))))),k_160);
final double op_173=((Math.min(1.0,(t_161*8.0))*Math.min(1.0,((1.0-t_161)*6.0)))*((atras_149&&(p_172[2]>1.0))?0.7:1.0));
bolha_174.f(p_172,(h_162*((t_161>0.93)?(1.0+((t_161-0.93)*5.0)):1.0)),op_173);
}
}
}
{
double n_189=0.0;
for(;(n_189<15.0);n_189++){
{
final double z_190=(((T_144*(0.16+(0.12*acaso((n_189+0.7)))))*(1.0+fo_148))+acaso(((n_189*3.0)+(i_152*57.0))));
double k_191=((((Math.floor(z_190)*29.0)+n_189)+(i_152*300.0))+500.0);
final double t_192=(z_190-Math.floor(z_190));
final double a_193=((acaso(k_191)*6.283185307179586)+((T_144*0.35)*(vdd((n_189%2.0))?1.0:(-1.0))));
final double[] p_194=pos_164.f((0.05+(t_192*0.85)),a_193,((2.7*(0.55+(0.6*acaso((k_191+0.3)))))*(1.0+(0.35*fo_148))),k_191);
final double pi_195=(0.55+(0.45*Math.sin(((T_144*(4.0+(4.0*acaso((k_191+0.9)))))+k_191))));
final double op_196=((Math.min(1.0,(t_192*6.0))*Math.min(1.0,((1.0-t_192)*4.0)))*pi_195);
vivo_197.f(p_194,(0.17+(0.2*acaso((k_191+0.5)))),(a_193+(T_144*0.6)),op_196,((n_189%2.0)==0.0));
}
}
}
final double[] m_210=matriz((vdd(i_152)?"luz_vaso_e":"luz_vaso_d"));
{
double n_211=0.0;
for(;(n_211<5.0);n_211++){
{
final double a_212=(((n_211*6.283185307179586)/5.0)+0.3);
L_214:for(int i_213=0;i_213<3;i_213++){
final double e_215=K14[i_213];
pt(ap(m_210,new double[]{((s_154*7.05)+(Math.cos(a_212)*2.15)),(-1.65),(Math.sin(a_212)*2.3)}),e_215,co_178.f(K15),((0.015+(0.05*fo_148))*(0.8+(0.2*Math.sin(((T_144*7.0)+n_211))))));
}
}
}
}
}
final double[] b_216=matriz("armorBody");
if(atras_149){
{
double n_217=0.0;
for(;(n_217<6.0);n_217++){
{
final double z_218=(((T_144*0.24)*(1.0+fo_148))+(n_217/6.0));
double k_219=((Math.floor(z_218)*7.0)+n_217);
final double t_220=(z_218-Math.floor(z_218));
bolha_174.f(ap(b_216,new double[]{((1.9-((2.6*acaso(k_219))*(n_217%2.0)))+(0.12*Math.sin(((T_144*3.0)+n_217)))),(4.6-(3.0*t_220)),6.65}),(0.12+(0.16*acaso((k_219+0.5)))),((Math.min(1.0,(t_220*6.0))*Math.min(1.0,((1.0-t_220)*6.0)))*0.9));
}
}
}
}
}
@Override protected boolean grao(Grao g_221){
final double T_222=g_221.t;
final F7 co_231=(double[] x_232)->{
return x_232;
};
final boolean anel_223=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-g_221.t)-m_tPouso))<0.022))&&(hip(g_221.v[0],g_221.v[2])>1.5));
final double[] x_224=x_p.clone();
final double chao_225=(24.3+(alt/0.05859375));
double h_226=g_221.r;
final double op_227=(Math.min(1.0,(T_222*10.0))*Math.min(1.0,((1.0-x_t)*3.0)));
if(anel_223){
x_224[1]=((chao_225-0.25)-((2.6*g_221.s)*Math.sin((Math.min(1.0,(x_t*1.2))*3.141592653589793))));
}
else{
{
x_224[0]+=((0.4*Math.sin(((T_222*3.0)+(g_221.s*40.0))))*Math.min(1.0,(T_222*2.0)));
x_224[2]+=((0.35*Math.cos(((T_222*2.6)+(g_221.s*31.0))))*Math.min(1.0,(T_222*2.0)));
}
}
if(((((!(anel_223)&&(Math.abs(x_224[0])<5.4))&&(x_224[1]<1.5))&&(x_224[1]>(-11.0)))&&(x_224[2]<(-2.5)))){
return true;
}
if((g_221.s<0.42)){
{
final double e_228=((x_t>0.8)?((x_t-0.8)/0.2):0.0);
final double R_229=((h_226*(1.25+(0.5*x_t)))*(1.0+(1.1*e_228)));
final double o_230=(op_227*(vdd(e_228)?(1.0-e_228):1.0));
if(!(vdd(e_228))){
pt(x_224,(R_229*0.8),co_231.f(K6),(o_230*0.14));
}
{
double k_233=0.0;
for(;(k_233<8.0);k_233++){
{
final double a_234=((k_233*6.283185307179586)/8.0);
final double t_235=Math.cos(a_234);
final double t_236=Math.sin(a_234);
final double[] q_237=new double[]{((x_r[0]*t_235)+(x_u[0]*t_236)),((x_r[1]*t_235)+(x_u[1]*t_236)),((x_r[2]*t_235)+(x_u[2]*t_236))};
final double t_238=Math.cos(a_234);
final double t_239=Math.sin(a_234);
final double[] l_240=new double[]{((x_u[0]*t_238)-(x_r[0]*t_239)),((x_u[1]*t_238)-(x_r[1]*t_239)),((x_u[2]*t_238)-(x_r[2]*t_239))};
quad(new double[]{(x_224[0]+(q_237[0]*R_229)),(x_224[1]+(q_237[1]*R_229)),(x_224[2]+(q_237[2]*R_229))},new double[]{((l_240[0]*R_229)*(vdd(e_228)?0.16:0.42)),((l_240[1]*R_229)*(vdd(e_228)?0.16:0.42)),((l_240[2]*R_229)*(vdd(e_228)?0.16:0.42))},new double[]{((q_237[0]*R_229)*0.11),((q_237[1]*R_229)*0.11),((q_237[2]*R_229)*0.11)},co_231.f((vdd((k_233%3.0))?K16:K17)),o_230);
}
}
}
if(!(vdd(e_228))){
pt(new double[]{(x_224[0]+(((x_u[0]-x_r[0])*R_229)*0.38)),(x_224[1]+(((x_u[1]-x_r[1])*R_229)*0.38)),(x_224[2]+(((x_u[2]-x_r[2])*R_229)*0.38))},(R_229*0.2),co_231.f(K9),o_230);
}
return true;
}
}
final double b_241=(0.45+(0.55*Math.sin(((T_222*13.0)+(g_221.s*30.0)))));
final double a_242=((g_221.s*9.0)+(T_222*1.6));
final double t_243=Math.cos(a_242);
final double t_244=Math.sin(a_242);
final double[] e_245=new double[]{((x_r[0]*t_243)+(x_u[0]*t_244)),((x_r[1]*t_243)+(x_u[1]*t_244)),((x_r[2]*t_243)+(x_u[2]*t_244))};
final double t_246=Math.cos(a_242);
final double t_247=Math.sin(a_242);
final double[] d_248=new double[]{((x_u[0]*t_246)-(x_r[0]*t_247)),((x_u[1]*t_246)-(x_r[1]*t_247)),((x_u[2]*t_246)-(x_r[2]*t_247))};
h_226*=(1.0-(0.3*x_t));
final double o_249=(op_227*(0.5+(0.5*b_241)));
double[] k_250=co_231.f(((b_241>0.7)?K18:K19));
pt(x_224,(h_226*1.7),k_250,(o_249*0.13));
quad(x_224,new double[]{((e_245[0]*h_226)*1.3),((e_245[1]*h_226)*1.3),((e_245[2]*h_226)*1.3)},new double[]{((d_248[0]*h_226)*0.2),((d_248[1]*h_226)*0.2),((d_248[2]*h_226)*0.2)},k_250,o_249);
if((g_221.s>0.62)){
{
quad(x_224,new double[]{((e_245[0]*h_226)*0.2),((e_245[1]*h_226)*0.2),((e_245[2]*h_226)*0.2)},new double[]{((d_248[0]*h_226)*1.15),((d_248[1]*h_226)*1.15),((d_248[2]*h_226)*1.15)},k_250,o_249);
pt(x_224,(h_226*0.36),co_231.f(K12),o_249);
}
}
return true;
}
}
