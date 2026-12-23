package br.com.galaxico.cliente.armadura.movel;

/** Velas, esfera armilar, lente e rotas do Cartógrafo. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Cartografo extends Especial{
private static final double[] K0={20.7,36.6,46.8,57.8,68.7,80.7,90.8};
private static final double[] K1={0.5,0.5,0.45,0.3,0.15,0.0,0.0};
private static final double[][][] K2={new double[][]{new double[]{0.1,0.0},new double[]{2.1,-0.05},new double[]{2.0,1.5},new double[]{4.1,1.25}},new double[][]{new double[]{0.35,0.15},new double[]{1.25,1.15},new double[]{2.9,1.05},new double[]{2.8,-0.4}}};
private static final double[][] K3={new double[]{0.18,-0.002},new double[]{0.58,-0.012},new double[]{0.9800000000000001,-0.022000000000000006},new double[]{1.3800000000000001,-0.032},new double[]{1.7800000000000002,-0.04200000000000001},new double[]{2.095,0.02750000000000001},new double[]{2.0700000000000003,0.415},new double[]{2.045,0.8025000000000001},new double[]{2.02,1.1900000000000002},new double[]{2.084,1.49},new double[]{2.504,1.44},new double[]{2.924,1.39},new double[]{3.344,1.34},new double[]{3.764,1.29}};
private static final double[][] K4={new double[]{0.42000000000000004,-0.008},new double[]{0.82,-0.018},new double[]{1.22,-0.027999999999999997},new double[]{1.62,-0.038000000000000006},new double[]{2.02,-0.048},new double[]{2.08,0.26000000000000006},new double[]{2.055,0.6475},new double[]{2.0300000000000002,1.035},new double[]{2.005,1.4224999999999999},new double[]{2.336,1.46},new double[]{2.756,1.41},new double[]{3.1759999999999997,1.36},new double[]{3.5959999999999996,1.31},new double[]{4.016,1.26}};
private static final double[] K5={70.0,215.0,195.0};
private static final double[] K6={1.0,3.0};
private static final double[][] K7={new double[]{0.1,0.0},new double[]{2.1,-0.05},new double[]{2.0,1.5},new double[]{4.1,1.25}};
private static final double[] K8={178.0,255.0,240.0};
private static final double[] K9={38.0,150.0,138.0};
private static final double[] K10={150.0,246.0,230.0};
private static final double[] K11={92.0,226.0,207.0};
private static final double[] K12={220.0,255.0,248.0};
private static final double[][] K13={new double[]{0.41,0.21666666666666665},new double[]{0.71,0.5499999999999999},new double[]{1.01,0.8833333333333333},new double[]{1.3325,1.145},new double[]{1.7449999999999999,1.1199999999999999},new double[]{2.1574999999999998,1.095},new double[]{2.5700000000000003,1.07},new double[]{2.893333333333333,0.9533333333333334},new double[]{2.86,0.47},new double[]{2.8266666666666667,-0.01333333333333342}};
private static final double[][] K14={new double[]{0.59,0.41666666666666663},new double[]{0.89,0.7499999999999999},new double[]{1.19,1.083333333333333},new double[]{1.58,1.13},new double[]{1.9925,1.105},new double[]{2.405,1.08},new double[]{2.8175,1.0550000000000002},new double[]{2.873333333333333,0.6633333333333333},new double[]{2.84,0.17999999999999994},new double[]{2.8066666666666666,-0.30333333333333323}};
private static final double[] K15={0.0,3.0};
private static final double[][] K16={new double[]{0.35,0.15},new double[]{1.25,1.15},new double[]{2.9,1.05},new double[]{2.8,-0.4}};
private static final double[] K17={0.0,0.32,0.0};
private static final double[] K18={0.34,0.0,0.0};
private static final double[] K19={0.0,0.0,0.36};
private double m_lente=Double.NaN;
private double m_gi=Double.NaN;
private double m_gf=Double.NaN;
private double m_bracoTras=Double.NaN;
private double m_pernaE=Double.NaN;
private double m_pernaD=Double.NaN;
private interface F0{void f(double a0,double a1,double a2,double[] a3,double a4);}
private interface F1{double f(double a0);}
private interface F2{double[] f(double[] a0);}
Cartografo(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-9.05,8.2,0.0},{9.05,8.2,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{201.0,255.0,243.0},{79.0,220.0,198.0},{28.0,143.0,133.0}},new double[][]{{225.0,255.0,248.0},{190.0,255.0,240.0}},
1.2,3.8,60.0,new double[]{0.8,1.15},0.0,new double[]{0.0,0.02},6.0,0.0,new double[]{0.16,0.22},5,0.004,2.0,70,
10.0,28,new double[]{2.2,3.0},new double[]{0.8,1.0}));
}
private double[] girar(double ax_19,double ay_20,double ang_21,double rz_22){
final double a_23=(ang_21*0.017453292519943295);
final double c_24=Math.cos(a_23);
final double s_25=Math.sin(a_23);
final double t_26=(1.0-c_24);
final double z_27=(rz_22*0.017453292519943295);
final double C_28=Math.cos(z_27);
final double S_29=Math.sin(z_27);
final double[][] m_30=new double[][]{new double[]{(((t_26*ax_19)*ax_19)+c_24),((t_26*ax_19)*ay_20),(s_25*ay_20)},new double[]{((t_26*ax_19)*ay_20),(((t_26*ay_20)*ay_20)+c_24),((-s_25)*ax_19)},new double[]{((-s_25)*ay_20),(s_25*ax_19),c_24}};
final double[] t_31=m_30[0];
final double[] r0_32=new double[]{((C_28*t_31[0])-(S_29*m_30[1][0])),((C_28*t_31[1])-(S_29*m_30[1][1])),((C_28*t_31[2])-(S_29*m_30[1][2]))};
final double[] t_33=m_30[0];
final double[] r1_34=new double[]{((S_29*t_33[0])+(C_28*m_30[1][0])),((S_29*t_33[1])+(C_28*m_30[1][1])),((S_29*t_33[2])+(C_28*m_30[1][2]))};
return new double[]{(Math.atan2(m_30[2][1],m_30[2][2])/0.017453292519943295),(Math.asin(Math.max((-1.0),Math.min(1.0,(-m_30[2][0]))))/0.017453292519943295),(Math.atan2(r1_34[0],r0_32[0])/0.017453292519943295)};
}
private void faixa(double[] A_71,double[] B_72,double h_73,double[] cor_74,double op_75){
final double[] v_76=new double[]{(B_72[0]-A_71[0]),(B_72[1]-A_71[1]),(B_72[2]-A_71[2])};
final double s_77=(((v_76[0]*x_r[0])+(v_76[1]*x_r[1]))+(v_76[2]*x_r[2]));
final double w_78=(((v_76[0]*x_u[0])+(v_76[1]*x_u[1]))+(v_76[2]*x_u[2]));
final double m_79=ou(hip(s_77,w_78),0.001);
final double M_80=Math.max((m_79/2.0),h_73);
quad(new double[]{((A_71[0]+B_72[0])/2.0),((A_71[1]+B_72[1])/2.0),((A_71[2]+B_72[2])/2.0)},new double[]{((((x_r[0]*s_77)+(x_u[0]*w_78))/m_79)*M_80),((((x_r[1]*s_77)+(x_u[1]*w_78))/m_79)*M_80),((((x_r[2]*s_77)+(x_u[2]*w_78))/m_79)*M_80)},new double[]{(((((-x_r[0])*w_78)+(x_u[0]*s_77))/m_79)*h_73),(((((-x_r[1])*w_78)+(x_u[1]*s_77))/m_79)*h_73),(((((-x_r[2])*w_78)+(x_u[2]*s_77))/m_79)*h_73)},cor_74,op_75);
}
private void faixa_1(double[] A_165,double[] B_166,double h_167,double[] cor_168,double op_169){
final double[] v_170=new double[]{(B_166[0]-A_165[0]),(B_166[1]-A_165[1]),(B_166[2]-A_165[2])};
final double s_171=(((v_170[0]*x_r[0])+(v_170[1]*x_r[1]))+(v_170[2]*x_r[2]));
final double w_172=(((v_170[0]*x_u[0])+(v_170[1]*x_u[1]))+(v_170[2]*x_u[2]));
final double m_173=ou(hip(s_171,w_172),0.001);
final double M_174=Math.max((m_173/2.0),h_167);
quad(new double[]{((A_165[0]+B_166[0])/2.0),((A_165[1]+B_166[1])/2.0),((A_165[2]+B_166[2])/2.0)},new double[]{((((x_r[0]*s_171)+(x_u[0]*w_172))/m_173)*M_174),((((x_r[1]*s_171)+(x_u[1]*w_172))/m_173)*M_174),((((x_r[2]*s_171)+(x_u[2]*w_172))/m_173)*M_174)},new double[]{(((((-x_r[0])*w_172)+(x_u[0]*s_171))/m_173)*h_167),(((((-x_r[1])*w_172)+(x_u[1]*s_171))/m_173)*h_167),(((((-x_r[2])*w_172)+(x_u[2]*s_171))/m_173)*h_167)},cor_168,op_169);
}
private void cristal(double[] p_87,double h_88,double op_89,double giro_90){
final double g_91=(0.35+(0.2*Math.sin(giro_90)));
final double t_92=Math.cos(g_91);
final double t_93=Math.sin(g_91);
final double[] a_94=new double[]{(((x_r[0]*t_92)+(x_u[0]*t_93))*h_88),(((x_r[1]*t_92)+(x_u[1]*t_93))*h_88),(((x_r[2]*t_92)+(x_u[2]*t_93))*h_88)};
final double t_95=Math.sin(g_91);
final double t_96=Math.cos(g_91);
final double[] b_97=new double[]{((((-x_r[0])*t_95)+(x_u[0]*t_96))*h_88),((((-x_r[1])*t_95)+(x_u[1]*t_96))*h_88),((((-x_r[2])*t_95)+(x_u[2]*t_96))*h_88)};
pt(p_87,(h_88*1.5),K5,(0.07*op_89));
final F0 q_98=(double x_99,double y_100,double m_101,double[] c_102,double o_103)->{
quad(new double[]{((p_87[0]+(a_94[0]*x_99))+(b_97[0]*y_100)),((p_87[1]+(a_94[1]*x_99))+(b_97[1]*y_100)),((p_87[2]+(a_94[2]*x_99))+(b_97[2]*y_100))},new double[]{(a_94[0]*m_101),(a_94[1]*m_101),(a_94[2]*m_101)},new double[]{(b_97[0]*m_101),(b_97[1]*m_101),(b_97[2]*m_101)},c_102,(o_103*op_89));
};
q_98.f(0.0,0.0,1.0,K8,0.9);
q_98.f(0.0,0.0,0.8,K9,0.95);
q_98.f((-0.42),0.42,0.36,K10,0.9);
q_98.f(0.42,0.42,0.36,K11,0.9);
q_98.f((-0.42),(-0.42),0.36,K11,0.75);
q_98.f((-0.5),0.5,0.14,K12,0.95);
}
private void cristal_1(double[] p_146,double h_147,double op_148,double giro_149){
final double g_150=(0.35+(0.2*Math.sin(giro_149)));
final double t_151=Math.cos(g_150);
final double t_152=Math.sin(g_150);
final double[] a_153=new double[]{(((x_r[0]*t_151)+(x_u[0]*t_152))*h_147),(((x_r[1]*t_151)+(x_u[1]*t_152))*h_147),(((x_r[2]*t_151)+(x_u[2]*t_152))*h_147)};
final double t_154=Math.sin(g_150);
final double t_155=Math.cos(g_150);
final double[] b_156=new double[]{((((-x_r[0])*t_154)+(x_u[0]*t_155))*h_147),((((-x_r[1])*t_154)+(x_u[1]*t_155))*h_147),((((-x_r[2])*t_154)+(x_u[2]*t_155))*h_147)};
pt(p_146,(h_147*1.5),K5,(0.07*op_148));
final F0 q_157=(double x_158,double y_159,double m_160,double[] c_161,double o_162)->{
quad(new double[]{((p_146[0]+(a_153[0]*x_158))+(b_156[0]*y_159)),((p_146[1]+(a_153[1]*x_158))+(b_156[1]*y_159)),((p_146[2]+(a_153[2]*x_158))+(b_156[2]*y_159))},new double[]{(a_153[0]*m_160),(a_153[1]*m_160),(a_153[2]*m_160)},new double[]{(b_156[0]*m_160),(b_156[1]*m_160),(b_156[2]*m_160)},c_161,(o_162*op_148));
};
q_157.f(0.0,0.0,1.0,K8,0.9);
q_157.f(0.0,0.0,0.8,K9,0.95);
q_157.f((-0.42),0.42,0.36,K10,0.9);
q_157.f(0.42,0.42,0.36,K11,0.9);
q_157.f((-0.42),(-0.42),0.36,K11,0.75);
q_157.f((-0.5),0.5,0.14,K12,0.95);
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(ou(m_manual,0.0),(0.42*m_corrida)),(0.75*m_flutua)),5.0);
m_lente=ap2(ou(m_lente,0.0),ou(m_manual,0.0),6.0);
m_gi=(ou(m_gi,0.0)+((dt_1*200.0)*m_lente));
if((m_lente<0.6)){
m_gi=ap2(m_gi,(Math.floor((m_gi/360.0)+.5)*360.0),(5.0*(1.0-m_lente)));
}
m_gf=(ou(m_gf,0.0)+((dt_1*150.0)*m_lente));
if((m_lente<0.6)){
m_gf=ap2(m_gf,(Math.floor((m_gf/360.0)+.5)*360.0),(5.0*(1.0-m_lente)));
}
final double bc_2=clamp((-m_v[9]),0.0,60.0);
m_bracoTras=ap2(ou(m_bracoTras,0.0),bc_2,18.0);
m_pernaE=ap2(ou(m_pernaE,0.0),empurraTras((-1.0)),16.0);
m_pernaD=ap2(ou(m_pernaD,0.0),empurraTras(1.0),16.0);
}
@Override protected void quadro(){
final double w_3=m_relogio;
final double t_4=m_tempo;
final double c_5=m_corrida;
final double f_6=m_flutua;
final double a_7=m_abre;
final double man_8=ou(m_lente,0.0);
{
double i_9=0.0;
for(;(i_9<7.0);i_9++){
{
final double g_10=(K0[(int)(i_9)]*0.017453292519943295);
final double ax_11=Math.sin(g_10);
final double ay_12=Math.cos(g_10);
final double k_13=(i_9/6.0);
final double fase_14=((w_3*1.05)-(i_9*0.62));
final double pes_15=(1.0-(0.35*Math.abs((k_13-0.5))));
final double on_16=((0.8*Math.sin(fase_14))+(0.2*Math.sin(((fase_14*2.3)+i_9))));
final double leque_17=((((a_7*(24.0-(34.0*k_13)))*(1.0-((0.75*c_5)*(1.0-man_8))))+(((0.9+(1.2*c_5))*Math.sin((fase_14-0.7)))*pes_15))+((f_6*8.0)*(1.0-k_13)));
double sobe_18=(((((1.6+((1.6*on_16)*pes_15))+(c_5*((13.0+(3.0*k_13))+(3.2*on_16))))+(f_6*((26.0+(26.0*k_13))+(5.0*on_16))))+(((a_7*(1.0-c_5))*(1.0-f_6))*9.0))-(m_pouso*7.0));
sobe_18+=((ou(m_bracoTras,0.0)*K1[(int)(i_9)])*(1.0-f_6));
sobe_18=Math.max(sobe_18,new double[]{0.0,0.0,(0.25*ou(m_pernaD,0.0)),(0.42*ou(m_pernaD,0.0)),(0.6*ou(m_pernaD,0.0)),(0.75*Math.max(ou(m_pernaD,0.0),ou(m_pernaE,0.0))),(0.85*Math.max(ou(m_pernaD,0.0),ou(m_pernaE,0.0)))}[(int)(i_9)]);
poe(("vela_"+n(i_9)),girar(ax_11,ay_12,Math.max(0.0,sobe_18),leque_17),null);
poe((("vela_"+n(i_9))+"_tip"),girar(ax_11,ay_12,(((((1.5+((i_9>4.0)?(0.25*Math.max(ou(m_pernaD,0.0),ou(m_pernaE,0.0))):0.0))+((2.6*Math.sin((fase_14-1.3)))*pes_15))+(c_5*(5.0+(6.0*Math.sin(((fase_14*1.2)-1.3))))))+(f_6*(9.0+(8.0*Math.sin(((fase_14*1.2)-1.3))))))-(m_pouso*5.0)),0.0),null);
}
}
}
final double A_35=(t_4*60.0);
final F1 s_36=(double n_37)->{
return Math.sin(((A_35*0.017453292519943295)+n_37));
};
final F1 q_38=(double n_39)->{
return Math.cos(((A_35*0.017453292519943295)+n_39));
};
poe("esfera",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,((-2.6)*man_8)});
poe("anel_externo",new double[]{(5.0*s_36.f(0.0)),(5.0*q_38.f(0.0)),(A_35+(180.0*man_8))},null);
poe("anel_interno",new double[]{(((9.0*s_36.f(1.0))*(1.0-man_8))+ou(m_gi,0.0)),((10.0*q_38.f(1.0))*(1.0-man_8)),(-A_35)},null);
poe("anel_faixa",new double[]{((6.0*q_38.f(2.0))*(1.0-man_8)),(((14.0*s_36.f(2.0))*(1.0-man_8))+ou(m_gf,0.0)),(7.0*s_36.f(0.5))},null);
poe("lente",new double[]{0.0,0.0,((-88.0)*man_8)},new double[]{((-0.57)*man_8),(1.92*man_8),(((-0.9)*Math.sin((3.141592653589793*man_8)))-(0.35*man_8))});
{
double l_40=0.0;
for(;(l_40<2.0);l_40++){
{
final String n_41=(vdd(l_40)?"leftDrape":"rightDrape");
final double s2_42=(vdd(l_40)?(-1.0):1.0);
final double ab_43=Math.max(0.0,(m_v[(int)((10.0+(l_40*4.0)))]-18.0));
if(pega(n_41)!=null){
poe(n_41,new double[]{pega(n_41).r[0],pega(n_41).r[1],(pega(n_41).r[2]-((s2_42*ab_43)*0.74))},new double[]{((s2_42*ab_43)*0.005),(ab_43*0.013),0.0});
}
}
}
}
poe("fx_rota_d",new double[]{0.0,0.0,0.0},null);
poe("fx_rota_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_44,double i_45){
final double[][] r_46=K2[(int)(i_45)];
final double k_47=Math.min(((double)r_46.length-2.0),Math.floor((sorte()*((double)r_46.length-1.0))));
final double u_48=sorte();
final double[] t_49=r_46[(int)(k_47)];
final double[] a_50=new double[]{(t_49[0]+((r_46[(int)((k_47+1.0))][0]-t_49[0])*u_48)),(t_49[1]+((r_46[(int)((k_47+1.0))][1]-t_49[1])*u_48))};
final double[] t_51=f_44.d;
return new Nasce(f_44.d,new double[]{((t_51[0]*a_50[0])+(f_44.u[0]*a_50[1])),((t_51[1]*a_50[0])+(f_44.u[1]*a_50[1])),((t_51[2]*a_50[0])+(f_44.u[2]*a_50[1]))});
}
@Override protected void perto(){
final double c_52=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_53=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double[] W_54=new double[]{0.0,((-4.6)*q_53),((3.6*c_52)*((m_vf<0.0)?(-1.0):1.0))};
{
final Fonte f_56=fonte(0);
final double pr_57=(1.0-(0.25*Math.max(c_52,Math.abs(q_53))));
final F2 lug_64=(double[] p_65)->{
final double z_66=(p_65[0]/4.1);
return new double[]{((f_56.p[0]+(((f_56.d[0]*p_65[0])+(f_56.u[0]*p_65[1]))*pr_57))+((W_54[0]*z_66)*z_66)),((f_56.p[1]+(((f_56.d[1]*p_65[0])+(f_56.u[1]*p_65[1]))*pr_57))+((W_54[1]*z_66)*z_66)),((f_56.p[2]+(((f_56.d[2]*p_65[0])+(f_56.u[2]*p_65[1]))*pr_57))+((W_54[2]*z_66)*z_66))};
};
final double z_58=((m_tempo/3.0)%1.0);
L_60:for(int i_59=0;i_59<14;i_59++){
final double[] a_61=K3[i_59];
final double[] b_62=K4[i_59];
final double n_63=i_59;
final double[] A_67=lug_64.f(a_61);
final double[] B_68=lug_64.f(b_62);
final double d_69=((((z_58*1.35)-(n_63/14.0))+1.35)%1.35);
final double op_70=((d_69<1.0)?(0.55+(0.45*Math.exp(((-d_69)*3.2)))):0.55);
faixa(A_67,B_68,0.1,tom((0.5-(0.4*op_70))),op_70);
faixa(A_67,B_68,0.2,K5,(0.13*op_70));
}
L_82:for(int i_81=0;i_81<2;i_81++){
final double k_83=K6[i_81];
final double n_84=i_81;
final double[] p_85=lug_64.f(K7[(int)(k_83)]);
final double b_86=(0.12*Math.sin(((m_tempo*2.0)+(n_84*2.0))));
cristal(new double[]{p_85[0],(p_85[1]+b_86),p_85[2]},0.52,1.0,((m_tempo*0.9)+n_84));
}
}
{
final Fonte f_105=fonte(1);
final double pr_106=(1.0-(0.25*Math.max(c_52,Math.abs(q_53))));
final F2 lug_113=(double[] p_114)->{
final double z_115=(p_114[0]/2.9);
return new double[]{((f_105.p[0]+(((f_105.d[0]*p_114[0])+(f_105.u[0]*p_114[1]))*pr_106))+((W_54[0]*z_115)*z_115)),((f_105.p[1]+(((f_105.d[1]*p_114[0])+(f_105.u[1]*p_114[1]))*pr_106))+((W_54[1]*z_115)*z_115)),((f_105.p[2]+(((f_105.d[2]*p_114[0])+(f_105.u[2]*p_114[1]))*pr_106))+((W_54[2]*z_115)*z_115))};
};
final double z_107=(((m_tempo/3.0)+0.5)%1.0);
L_109:for(int i_108=0;i_108<10;i_108++){
final double[] a_110=K13[i_108];
final double[] b_111=K14[i_108];
final double n_112=i_108;
final double[] A_116=lug_113.f(a_110);
final double[] B_117=lug_113.f(b_111);
final double d_118=((((z_107*1.35)-(n_112/10.0))+1.35)%1.35);
final double op_119=((d_118<1.0)?(0.55+(0.45*Math.exp(((-d_118)*3.2)))):0.55);
faixa(A_116,B_117,0.1,tom((0.5-(0.4*op_119))),op_119);
faixa(A_116,B_117,0.2,K5,(0.13*op_119));
}
L_121:for(int i_120=0;i_120<2;i_120++){
final double k_122=K15[i_120];
final double n_123=i_120;
final double[] p_124=lug_113.f(K16[(int)(k_122)]);
final double b_125=(0.12*Math.sin((((m_tempo*2.0)+(n_123*2.0))+1.0)));
cristal(new double[]{p_124[0],(p_124[1]+b_125),p_124[2]},0.52,1.0,(((m_tempo*0.9)+n_123)+1.0));
}
}
}
@Override protected boolean grao(Grao g_126){
final double[] p_127=x_p;
final double t_128=x_t;
final boolean pouso_129=((hip(g_126.v[0],g_126.v[2])*Math.exp((6.0*g_126.t)))>20.0);
final double kr_130=Math.floor(((Math.atan2(g_126.v[2],g_126.v[0])-yaw)/0.7853981633974483)+.5);
final double rumo_131=(((kr_130*3.141592653589793)/4.0)+yaw);
final double longo_132=(vdd((kr_130%2.0))?7.0:12.0);
final double pos_133=(0.25+(0.75*g_126.s));
final double eixo_134=((g_126.s<0.45)?0.0:((g_126.s<0.72)?1.0:2.0));
if(pouso_129){
{
final double ab_135=(1.0-Math.pow((1.0-Math.min(1.0,(g_126.t*3.2))),3.0));
final double op_136=(Math.min(1.0,(g_126.t*12.0))*Math.min(1.0,((1.0-t_128)*2.2)));
final double R_137=(3.0+(((longo_132*1.2)*pos_133)*ab_135));
final double dx_138=Math.cos(rumo_131);
final double dz_139=Math.sin(rumo_131);
final double[] C_140=g_126.l;
final double[] a_141=new double[]{(C_140[0]+(dx_138*R_137)),(24.15+C_140[1]),(C_140[2]+(dz_139*R_137))};
final double lx_142=(((1.0-pos_133)*1.5)*((((g_126.s*40.0)%1.0)<0.5)?(-1.0):1.0));
final double[] o_143=new double[]{(a_141[0]-(dz_139*lx_142)),a_141[1],(a_141[2]+(dx_138*lx_142))};
final double[] u_144=new double[]{(dx_138*0.62),0.0,(dz_139*0.62)};
final double[] v_145=new double[]{((-dz_139)*0.17),0.0,(dx_138*0.17)};
quad(o_143,u_144,v_145,tom((0.3+(0.5*t_128))),op_136);
quad(o_143,new double[]{(u_144[0]*1.5),(u_144[1]*1.5),(u_144[2]*1.5)},new double[]{(v_145[0]*2.4),(v_145[1]*2.4),(v_145[2]*2.4)},K5,(0.16*op_136));
if((pos_133>0.9)){
cristal_1(new double[]{a_141[0],(23.7+C_140[1]),a_141[2]},((0.42*op_136)+0.1),op_136,(g_126.s*6.0));
}
return true;
}
}
final double op_163=(Math.min(1.0,(g_126.t*10.0))*Math.min(1.0,((1.0-t_128)*2.4)));
if(g_126.e){
{
cristal_1(p_127,(0.4*(1.0-(0.35*t_128))),op_163,(g_126.s*6.0));
return true;
}
}
final double[] e_164=((eixo_134==0.0)?K19:((eixo_134==1.0)?K17:K18));
faixa_1(new double[]{(p_127[0]-e_164[0]),(p_127[1]-e_164[1]),(p_127[2]-e_164[2])},new double[]{(p_127[0]+e_164[0]),(p_127[1]+e_164[1]),(p_127[2]+e_164[2])},0.085,tom((0.2+(0.7*t_128))),(op_163*0.95));
faixa_1(new double[]{(p_127[0]-e_164[0]),(p_127[1]-e_164[1]),(p_127[2]-e_164[2])},new double[]{(p_127[0]+e_164[0]),(p_127[1]+e_164[1]),(p_127[2]+e_164[2])},0.2,K5,(0.13*op_163));
return true;
}
}
