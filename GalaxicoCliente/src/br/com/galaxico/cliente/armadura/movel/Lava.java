package br.com.galaxico.cliente.armadura.movel;

/** Lava corrente, comportas, grades das botas e gotas do Condutor de Lava. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Lava extends Especial{
private static final String[] K0={"d","e"};
private static final double[] K1={0.0,0.5};
private static final double[] K2={0.0,1.0};
private static final double[] K3={1.0,-1.0};
private static final String[] K4={"rightDrape","leftDrape"};
private static final double[] K5={0.0,0.0,1.0};
private static final double[] K6={1.0,0.0,0.0};
private static final double[] K7={255.0,112.0,24.0};
private static final double[] K8={255.0,128.0,18.0};
private static final double[] K9={222.0,78.0,14.0};
private static final double[] K10={52.0,38.0,42.0};
private static final double[] K11={255.0,218.0,92.0};
private static final double[] K12={255.0,104.0,20.0};
private static final double[] K13={70.0,230.0,235.0};
private static final double[] K14={190.0,74.0,20.0};
private static final double[] K15={40.0,32.0,37.0};
private static final double[] K16={132.0,112.0,112.0};
private static final double[] K17={18.0,14.0,18.0};
private static final double[] K18={255.0,206.0,84.0};
private static final double[] K19={240.0,88.0,16.0};
private static final double[] K20={120.0,255.0,140.0};
private static final double[] K21={255.0,110.0,20.0};
private static final double[] K22={255.0,170.0,60.0};
private double m_faseAntes=Double.NaN;
private double m_corre=Double.NaN;
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double[] f(double[] a0,double[] a1,double a2);}
private interface F1{double f(double a0);}
private interface F2{double[] f(double a0,double a1);}
private interface F3{double[] f(double a0);}
private interface F4{void f(double a0,double a1,double a2,double[] a3,double a4);}
Lava(){
super(new Cfg(new String[]{"rightFoot","leftFoot","rightFoot","leftFoot"},new double[][]{{-5.75,22.7,-0.2},{5.75,22.7,-0.2},{-2.8,22.7,4.2},{2.8,22.7,4.2}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0},{0.0,0.0,1.0},{0.0,0.0,1.0}},new double[][]{{255.0,211.0,74.0},{255.0,138.0,20.0},{90.0,36.0,20.0}},new double[][]{{255.0,240.0,170.0},{255.0,214.0,110.0}},
0.8,3.0,80.0,new double[]{0.75,1.3},0.12,new double[]{0.15,0.5},3.4,0.0,new double[]{0.3,0.58},1000,0.0055,3.0,80,
10.0,18,new double[]{2.2,5.0},new double[]{2.3,2.8}));
}
private double fr(double x_13){
return (x_13-Math.floor(x_13));
}
private double acaso(double k_60){
final double s_61=(Math.sin(((k_60*127.1)+11.7))*43758.5453);
return (s_61-Math.floor(s_61));
}
private void pedra(double[] p_109,double h_110,double frio_111,double op_112,double k_113,double[] cam_114){
final F0 m_116=(double[] a_117,double[] b_118,double t_119)->{
final double t_120=mix(a_117[0],b_118[0],t_119);
final double t_121=mix(a_117[1],b_118[1],t_119);
final double t_122=mix(a_117[2],b_118[2],t_119);
return new double[]{t_120,t_121,t_122};
};
final double q_115=Math.min(1.0,(frio_111*2.6));
final double[] base_123=m_116.f(K14,K15,q_115);
final double n_124=(3.0+Math.floor((k_113*2.99)));
final F1 z_132=(double i_133)->{
return acaso(((k_113*91.0)+(i_133*3.7)));
};
final F2 on_126=(double x_127,double y_128)->{
return new double[]{(p_109[0]+((x_r[0]*x_127)*h_110)),(p_109[1]-(y_128*h_110)),(p_109[2]+((x_r[2]*x_127)*h_110))};
};
final F3 R_129=(double x_130)->{
return new double[]{((x_r[0]*x_130)*h_110),0.0,((x_r[2]*x_130)*h_110)};
};
final double lu_125=(op_112*Math.max(0.0,(1.0-(frio_111*1.15))));
if((lu_125>0.1)){
quad(on_126.f(0.0,0.22),R_129.f(1.5),new double[]{0.0,(h_110*0.36),0.0},K12,(lu_125*0.08));
}
{
double i_131=0.0;
for(;(i_131<n_124);i_131++){
{
final double L_134=((i_131==0.0)?1.05:mix(0.34,0.62,z_132.f(i_131)));
final double A_135=((i_131==0.0)?0.3:mix(0.24,0.42,z_132.f((i_131+9.0))));
final double x_136=((i_131==0.0)?0.0:((vdd((i_131%2.0))?1.0:(-1.0))*mix(0.2,0.85,z_132.f((i_131+5.0)))));
final double y_137=((i_131==0.0)?0.3:((i_131==2.0)?0.72:(A_135*0.95)));
final double s_138=mix((-0.1),0.24,z_132.f((i_131+2.0)));
quad(on_126.f(x_136,y_137),R_129.f(L_134),new double[]{0.0,(h_110*A_135),0.0},m_116.f(base_123,((s_138>0.0)?K16:K17),Math.abs(s_138)),op_112);
}
}
}
final double[] lz_139=m_116.f(K18,K19,Math.min(1.0,(frio_111*1.6)));
final double x0_140=mix((-0.45),0.1,z_132.f(20.0));
quad(on_126.f(x0_140,0.62),R_129.f(0.07),new double[]{0.0,(h_110*0.26),0.0},lz_139,lu_125);
quad(on_126.f((x0_140+0.19),0.38),R_129.f(0.23),new double[]{0.0,(h_110*0.065),0.0},lz_139,lu_125);
quad(on_126.f((x0_140+0.39),0.21),R_129.f(0.065),new double[]{0.0,(h_110*0.17),0.0},lz_139,lu_125);
}
private void pedra_1(double[] p_194,double h_195,double frio_196,double op_197,double k_198,double[] cam_199){
final F0 m_201=(double[] a_202,double[] b_203,double t_204)->{
final double t_205=mix(a_202[0],b_203[0],t_204);
final double t_206=mix(a_202[1],b_203[1],t_204);
final double t_207=mix(a_202[2],b_203[2],t_204);
return new double[]{t_205,t_206,t_207};
};
final double q_200=Math.min(1.0,(frio_196*2.6));
final double[] base_208=m_201.f(K14,K15,q_200);
final double n_209=(3.0+Math.floor((k_198*2.99)));
final F1 z_217=(double i_218)->{
return acaso(((k_198*91.0)+(i_218*3.7)));
};
final F2 on_211=(double x_212,double y_213)->{
return new double[]{(p_194[0]+((x_r[0]*x_212)*h_195)),(p_194[1]-(y_213*h_195)),(p_194[2]+((x_r[2]*x_212)*h_195))};
};
final F3 R_214=(double x_215)->{
return new double[]{((x_r[0]*x_215)*h_195),0.0,((x_r[2]*x_215)*h_195)};
};
final double lu_210=(op_197*Math.max(0.0,(1.0-(frio_196*1.15))));
if((lu_210>0.1)){
quad(on_211.f(0.0,0.22),R_214.f(1.5),new double[]{0.0,(h_195*0.36),0.0},K12,(lu_210*0.08));
}
{
double i_216=0.0;
for(;(i_216<n_209);i_216++){
{
final double L_219=((i_216==0.0)?1.05:mix(0.34,0.62,z_217.f(i_216)));
final double A_220=((i_216==0.0)?0.3:mix(0.24,0.42,z_217.f((i_216+9.0))));
final double x_221=((i_216==0.0)?0.0:((vdd((i_216%2.0))?1.0:(-1.0))*mix(0.2,0.85,z_217.f((i_216+5.0)))));
final double y_222=((i_216==0.0)?0.3:((i_216==2.0)?0.72:(A_220*0.95)));
final double s_223=mix((-0.1),0.24,z_217.f((i_216+2.0)));
quad(on_211.f(x_221,y_222),R_214.f(L_219),new double[]{0.0,(h_195*A_220),0.0},m_201.f(base_208,((s_223>0.0)?K16:K17),Math.abs(s_223)),op_197);
}
}
}
final double[] lz_224=m_201.f(K18,K19,Math.min(1.0,(frio_196*1.6)));
final double x0_225=mix((-0.45),0.1,z_217.f(20.0));
quad(on_211.f(x0_225,0.62),R_214.f(0.07),new double[]{0.0,(h_195*0.26),0.0},lz_224,lu_210);
quad(on_211.f((x0_225+0.19),0.38),R_214.f(0.23),new double[]{0.0,(h_195*0.065),0.0},lz_224,lu_210);
quad(on_211.f((x0_225+0.39),0.21),R_214.f(0.065),new double[]{0.0,(h_195*0.17),0.0},lz_224,lu_210);
}
private void gota(double[] p_80,double[] v_81,double h_82,double frio_83,double op_84,double[] cam_85){
final double a_86=(((v_81[0]*x_r[0])+(v_81[1]*x_r[1]))+(v_81[2]*x_r[2]));
final double b_87=(((v_81[0]*x_u[0])+(v_81[1]*x_u[1]))+(v_81[2]*x_u[2]));
final double n_88=ou(hip(a_86,b_87),1.0);
final double[] ex_89=new double[]{(((x_r[0]*a_86)+(x_u[0]*b_87))/n_88),(((x_r[1]*a_86)+(x_u[1]*b_87))/n_88),(((x_r[2]*a_86)+(x_u[2]*b_87))/n_88)};
final double[] ey_90=new double[]{(((x_u[0]*a_86)-(x_r[0]*b_87))/n_88),(((x_u[1]*a_86)-(x_r[1]*b_87))/n_88),(((x_u[2]*a_86)-(x_r[2]*b_87))/n_88)};
final F0 m_91=(double[] x_92,double[] y_93,double t_94)->{
final double t_95=mix(x_92[0],y_93[0],t_94);
final double t_96=mix(x_92[1],y_93[1],t_94);
final double t_97=mix(x_92[2],y_93[2],t_94);
return new double[]{t_95,t_96,t_97};
};
final double[] co_98=((frio_83<0.5)?m_91.f(K8,K9,(frio_83*2.0)):m_91.f(K9,K10,((frio_83*2.0)-1.0)));
final double[] mi_99=m_91.f(K11,co_98,Math.min(1.0,(frio_83*1.3)));
final F4 q_101=(double d_102,double x_103,double y_104,double[] c_105,double o_106)->{
quad(new double[]{(p_80[0]+((ex_89[0]*d_102)*h_82)),(p_80[1]+((ex_89[1]*d_102)*h_82)),(p_80[2]+((ex_89[2]*d_102)*h_82))},new double[]{((ex_89[0]*x_103)*h_82),((ex_89[1]*x_103)*h_82),((ex_89[2]*x_103)*h_82)},new double[]{((ey_90[0]*y_104)*h_82),((ey_90[1]*y_104)*h_82),((ey_90[2]*y_104)*h_82)},c_105,o_106);
};
final double F_100=Math.min(2.2,(n_88*0.075));
q_101.f(0.0,1.7,1.7,K12,((op_84*0.12)*(1.0-frio_83)));
q_101.f(((-1.0)-(F_100*0.5)),((F_100*0.5)+0.3),0.2,m_91.f(co_98,mi_99,0.3),(op_84*0.75));
q_101.f(0.0,1.12,0.66,co_98,op_84);
q_101.f(0.0,0.72,1.0,co_98,op_84);
q_101.f(0.1,0.66,0.36,mi_99,op_84);
q_101.f(0.1,0.38,0.62,mi_99,op_84);
}
private void gota_1(double[] p_162,double[] v_163,double h_164,double frio_165,double op_166,double[] cam_167){
final double a_168=(((v_163[0]*x_r[0])+(v_163[1]*x_r[1]))+(v_163[2]*x_r[2]));
final double b_169=(((v_163[0]*x_u[0])+(v_163[1]*x_u[1]))+(v_163[2]*x_u[2]));
final double n_170=ou(hip(a_168,b_169),1.0);
final double[] ex_171=new double[]{(((x_r[0]*a_168)+(x_u[0]*b_169))/n_170),(((x_r[1]*a_168)+(x_u[1]*b_169))/n_170),(((x_r[2]*a_168)+(x_u[2]*b_169))/n_170)};
final double[] ey_172=new double[]{(((x_u[0]*a_168)-(x_r[0]*b_169))/n_170),(((x_u[1]*a_168)-(x_r[1]*b_169))/n_170),(((x_u[2]*a_168)-(x_r[2]*b_169))/n_170)};
final F0 m_173=(double[] x_174,double[] y_175,double t_176)->{
final double t_177=mix(x_174[0],y_175[0],t_176);
final double t_178=mix(x_174[1],y_175[1],t_176);
final double t_179=mix(x_174[2],y_175[2],t_176);
return new double[]{t_177,t_178,t_179};
};
final double[] co_180=((frio_165<0.5)?m_173.f(K8,K9,(frio_165*2.0)):m_173.f(K9,K10,((frio_165*2.0)-1.0)));
final double[] mi_181=m_173.f(K11,co_180,Math.min(1.0,(frio_165*1.3)));
final F4 q_183=(double d_184,double x_185,double y_186,double[] c_187,double o_188)->{
quad(new double[]{(p_162[0]+((ex_171[0]*d_184)*h_164)),(p_162[1]+((ex_171[1]*d_184)*h_164)),(p_162[2]+((ex_171[2]*d_184)*h_164))},new double[]{((ex_171[0]*x_185)*h_164),((ex_171[1]*x_185)*h_164),((ex_171[2]*x_185)*h_164)},new double[]{((ey_172[0]*y_186)*h_164),((ey_172[1]*y_186)*h_164),((ey_172[2]*y_186)*h_164)},c_187,o_188);
};
final double F_182=Math.min(2.2,(n_170*0.075));
q_183.f(0.0,1.7,1.7,K12,((op_166*0.12)*(1.0-frio_165)));
q_183.f(((-1.0)-(F_182*0.5)),((F_182*0.5)+0.3),0.2,m_173.f(co_180,mi_181,0.3),(op_166*0.75));
q_183.f(0.0,1.12,0.66,co_180,op_166);
q_183.f(0.0,0.72,1.0,co_180,op_166);
q_183.f(0.1,0.66,0.36,mi_181,op_166);
q_183.f(0.1,0.38,0.62,mi_181,op_166);
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.03+(0.03*Math.sin(((m_tempo*3.141592653589793)/3.0))))),(0.26*m_corrida)),(0.5*m_flutua)),5.0);
double df_2=(m_fase-(Double.isNaN(m_faseAntes)?m_fase:m_faseAntes));
if((df_2<(-0.5))){
df_2++;
}
else{
if((df_2>0.5)){
df_2--;
}
}
m_faseAntes=m_fase;
final double an_3=(m_pAnda*(1.0-m_pAr));
m_corre=((ou(m_corre,0.0)+(((1.0-an_3)*((0.16666666666666666+(0.5*m_pAr))+(0.55*ou(m_manual,0.0))))*dt_1))+((an_3*Math.abs(df_2))*(0.5+(0.1*m_pCorre))));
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
final double q_4=clamp(((m_abre-0.06)/0.94),0.0,1.0);
final double e_5=suave(q_4);
final double man_6=suave(ou(m_manual,0.0));
final double t_7=m_tempo;
L_9:for(int i_8=0;i_8<2;i_8++){
final String l_10=K0[i_8];
final double f0_11=K1[i_8];
{
double k_12=0.0;
for(;(k_12<6.0);k_12++){
{
final double f_14=fr((((k_12/6.0)+(f0_11/6.0))+ou(m_corre,0.0)));
final double pulso_15=((man_6*0.75)*Math.sin(((t_7*6.5)+(l_10.equals("e")?1.6:0.0))));
final double y_16=clamp((((f_14*4.1)-0.05)+(pulso_15*Math.sin((f_14*3.141592653589793)))),0.0,4.1);
final double borda_17=Math.min(f_14,(1.0-f_14));
final double some_18=(1.0-suave(clamp(((borda_17-0.05)/0.07),0.0,1.0)));
final double onda_19=(0.5+(0.5*Math.sin(((f_14*12.566)-(t_7*6.5)))));
poe((("lava_"+l_10)+n(k_12)),new double[]{0.0,0.0,0.0},new double[]{0.0,y_16,(((-0.62)*some_18)+((0.05+((0.75*e_5)*onda_19))*(1.0-some_18)))});
}
}
}
}
L_21:for(int i_20=0;i_20<2;i_20++){
final String l_22=K0[i_20];
{
poe(("comporta_c"+l_22),new double[]{(72.0*e_5),0.0,0.0},new double[]{0.0,((-0.1)*e_5),(0.25*e_5)});
poe(("comporta_b"+l_22),new double[]{((-72.0)*e_5),0.0,0.0},new double[]{0.0,(0.1*e_5),(0.25*e_5)});
}
}
final double g_23=((58.0*e_5)+((m_corrida>0.2)?0.0:(((1.2*q_4)*Math.sin((t_7*20.0)))*man_6)));
poe("grade_ld",new double[]{0.0,0.0,g_23},null);
poe("grade_le",new double[]{0.0,0.0,(-g_23)},null);
poe("grade_td",new double[]{(g_23*0.95),0.0,0.0},null);
poe("grade_te",new double[]{(g_23*0.95),0.0,0.0},null);
L_25:for(int i_24=0;i_24<2;i_24++){
final double l_26=K2[i_24];
final double s_27=K3[i_24];
final String n_28=K4[i_24];
{
final double L_29=clamp((m_v[(int)(((9.0+(l_26*4.0))+1.0))]-9.0),0.0,130.0);
final double[] r_30=pega(n_28).r;
poe(n_28,new double[]{(r_30[0]+((0.5*(1.0-m_flutua))*clamp(m_v[(int)((9.0+(l_26*4.0)))],(-60.0),60.0))),r_30[1],(r_30[2]-((0.42*L_29)*s_27))},new double[]{((0.004*L_29)*s_27),(0.046*L_29),0.0});
}
}
}
@Override protected Nasce nasce(Fonte f_31,double i_32){
final double a_33=((sorte()-0.5)*((i_32<2.0)?4.6:2.8));
final double[] lado_34=((i_32<2.0)?K5:K6);
final double k_35=(0.35+(0.4*sorte()));
final double[] v_36=new double[]{((f_31.d[0]*k_35)+((sorte()-0.5)*0.3)),0.1,((f_31.d[2]*k_35)+((sorte()-0.5)*0.3))};
final double l_37=hip(v_36[0],v_36[1],v_36[2]);
return new Nasce(new double[]{(v_36[0]/l_37),(v_36[1]/l_37),(v_36[2]/l_37)},new double[]{(lado_34[0]*a_33),0.0,(lado_34[2]*a_33)});
}
@Override protected void perto(){
final double[] r_38=x_r;
final double T_39=m_tempo;
final double vf_40=(m_vf/0.05859375);
final double ca_41=clamp((Math.abs(m_vf)/3.0),0.0,1.0);
final double qd_42=clamp((((-m_vy)-3.0)/14.0),0.0,1.0);
final double chao_43=(24.42+(alt/0.05859375));
final double man_44=ou(m_manual,0.0);
final double jato_45=(1.0+(1.1*man_44));
final boolean no_46=(alt<0.4);
L_48:for(int i_47=0;i_47<4;i_47++){
final double i_49=i_47;
final Fonte f_50=fonte((int)(i_49));
final double hd_51=ou(hip(f_50.d[0],f_50.d[2]),1.0);
final double[] D_52=new double[]{(f_50.d[0]/hd_51),0.0,(f_50.d[2]/hd_51)};
final double[] S_53=new double[]{D_52[2],0.0,(-D_52[0])};
{
double k_54=0.0;
for(;(k_54<3.0);k_54++){
{
final double b_55=((0.8+(0.2*Math.sin((((T_39*2.1)+i_49)+k_54))))*(no_46?1.0:0.5));
quad(new double[]{(f_50.p[0]+(D_52[0]*(0.6+(k_54*0.8)))),Math.min((chao_43-0.6),(f_50.p[1]+1.2)),(f_50.p[2]+(D_52[2]*(0.6+(k_54*0.8))))},new double[]{(r_38[0]*(2.5-(k_54*0.6))),0.0,(r_38[2]*(2.5-(k_54*0.6)))},new double[]{0.0,(0.75-(k_54*0.2)),0.0},K7,((0.03*b_55)*(1.0+man_44)));
}
}
}
{
double n_56=0.0;
for(;(n_56<(6.0*(((man_44>0.3)||(qd_42>0.5))?2.0:1.0)));n_56++){
{
final double z_57=((((T_39/1.7)*(vdd((n_56%2.0))?1.0:1.13))+(n_56*0.618))+(i_49*0.29));
final double id_58=(((Math.floor(z_57)*31.0)+(n_56*7.0))+(i_49*101.0));
final double a_59=(fr(z_57)*1.7);
final double s1_62=acaso(id_58);
final double s2_63=acaso((id_58+0.3));
final double s3_64=acaso((id_58+0.6));
final double h_65=mix(0.16,0.29,s2_63);
final double vo_66=((5.2*(0.55+(0.75*s1_62)))*jato_45);
final double vu_67=((3.4*(0.35+(0.9*s3_64)))*(1.0+(0.5*man_44)));
final double lado_68=((s1_62-0.5)*((i_49<2.0)?4.8:2.9));
final double li_69=((s3_64-0.5)*1.6);
final double g_70=(24.0*(1.0-qd_42));
final double y0_71=f_50.p[1];
final double alvo_72=Math.max(0.1,(chao_43-y0_71));
final double tc_73=((qd_42>0.4)?99.0:((vu_67+Math.sqrt(((vu_67*vu_67)+((2.0*g_70)*alvo_72))))/g_70));
final double te_74=Math.min(a_59,tc_73);
final double arr_75=(vf_40*((a_59<tc_73)?(a_59*0.13):((te_74*0.13)+(a_59-tc_73))));
final double[] p_76=new double[]{((f_50.p[0]+((D_52[0]*vo_66)*te_74))+(S_53[0]*(lado_68+(li_69*te_74)))),(((y0_71-(vu_67*te_74))+(((0.5*g_70)*te_74)*te_74))-(((46.0*qd_42)*te_74)*(0.5+(0.5*te_74)))),(((f_50.p[2]+((D_52[2]*vo_66)*te_74))+(S_53[2]*(lado_68+(li_69*te_74))))+arr_75)};
if((a_59<tc_73)){
{
final double[] v_77=new double[]{((D_52[0]*vo_66)+(S_53[0]*li_69)),(((-vu_67)+(g_70*te_74))-((46.0*qd_42)*(0.5+te_74))),(((D_52[2]*vo_66)+(S_53[2]*li_69))+(vf_40*0.35))};
final double op_78=(Math.min(1.0,(a_59*14.0))*((qd_42>0.05)?clamp(((1.05-a_59)*3.0),0.0,1.0):1.0));
final double frio_79=clamp(((qd_42*a_59)*1.25),0.0,1.0);
gota(p_76,v_77,(h_65*(1.0-((0.3*qd_42)*a_59))),frio_79,op_78,K13);
}
}
else{
{
final double v_107=((a_59-tc_73)/(1.7-tc_73));
final double op_108=((1.0-ca_41)*Math.min(1.0,((1.0-v_107)*3.2)));
p_76[1]=chao_43;
if((op_108>0.04)){
pedra(p_76,(h_65*2.1),(v_107*0.95),op_108,s2_63,K13);
}
}
}
}
}
}
}
final double dt_141=(Double.isNaN(m_tPouso)?9.0:(m_tempo-m_tPouso));
if((dt_141<0.8)){
{
double k_142=(dt_141/0.8);
final double R_143=(3.5+(13.0*(1.0-Math.exp(((-3.6)*dt_141)))));
{
double n_144=0.0;
for(;(n_144<26.0);n_144++){
{
final double a_145=(((n_144+(0.5*acaso(n_144)))/26.0)*6.283);
final double x_146=(R_143*(0.88+(0.24*acaso((n_144+0.5)))));
final double y_147=(chao_43-((((1.6+(3.6*acaso((n_144+0.2))))*4.0)*k_142)*(1.0-k_142)));
final double[] va_148=new double[]{(Math.cos(a_145)*10.0),((k_142-0.5)*26.0),(Math.sin(a_145)*10.0)};
gota(new double[]{(Math.cos(a_145)*x_146),y_147,(Math.sin(a_145)*x_146)},va_148,(0.3*(0.7+(0.6*acaso((n_144+0.8))))),(k_142*0.5),Math.min(1.0,((1.0-k_142)*3.0)),K20);
if(vdd((n_144%2.0))){
pt(new double[]{((Math.cos(a_145)*x_146)*0.8),(chao_43-0.5),((Math.sin(a_145)*x_146)*0.8)},1.5,K21,(0.12*(1.0-k_142)));
}
}
}
}
}
}
}
@Override protected boolean grao(Grao g_149){
final double[] p_150=x_p;
final double t_151=x_t;
final double h_152=x_h;
final double T_153=g_149.t;
final double chao_154=(24.42+(alt/0.05859375));
final boolean baixo_155=(g_149.p[1]>14.0);
final double s_156=(hip(g_149.v[0],g_149.v[2])*Math.exp((3.4*T_153)));
final boolean est_157=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-T_153)-m_tPouso))<0.03))&&(s_156>30.0));
final double op_158=(Math.min(1.0,(T_153*16.0))*Math.min(1.0,((1.0-t_151)*3.0)));
final double H_159=(h_152/(1.0-(0.55*t_151)));
if(!(baixo_155)){
{
final double[] v_160=new double[]{(g_149.v[0]-vel[0]),(g_149.v[1]-vel[1]),(g_149.v[2]-vel[2])};
final double[] q_161=p_150.clone();
q_161[1]+=((9.0*T_153)*T_153);
gota_1(q_161,new double[]{(v_160[0]*0.12),(v_160[1]*0.12),(v_160[2]*0.12)},(H_159*0.62),clamp((t_151*1.3),0.0,1.0),op_158,K22);
return true;
}
}
if(est_157){
{
final double A_189=(3.0+(6.0*g_149.s));
final double d_190=(0.34+(0.2*g_149.s));
if((T_153<d_190)){
{
final double e_191=(T_153/d_190);
gota_1(new double[]{p_150[0],(chao_154-(((A_189*4.0)*e_191)*(1.0-e_191))),p_150[2]},new double[]{(g_149.v[0]*0.12),((e_191-0.5)*22.0),(g_149.v[2]*0.12)},(H_159*0.7),0.0,op_158,K22);
return true;
}
}
}
}
final double y_192=((g_149.p[1]-0.0)+((62.0*T_153)*T_153));
if((!(est_157)&&(y_192<24.2))){
{
final double[] q_193=p_150.clone();
q_193[1]=Math.min((chao_154-0.2),(p_150[1]+((62.0*T_153)*T_153)));
gota_1(q_193,new double[]{(g_149.v[0]*0.15),(6.0+(124.0*T_153)),((g_149.v[2]-vel[2])*0.45)},(H_159*0.55),0.0,op_158,K22);
return true;
}
}
pedra_1(new double[]{p_150[0],chao_154,p_150[2]},(H_159*(1.0+(0.7*g_149.s))),(est_157?(T_153/1.9):(t_151*1.05)),op_158,g_149.s,K22);
return true;
}
}
