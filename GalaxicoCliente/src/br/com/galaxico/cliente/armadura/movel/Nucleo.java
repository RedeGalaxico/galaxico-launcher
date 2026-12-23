package br.com.galaxico.cliente.armadura.movel;

/** Íris das costas, núcleo do peito, jatos dos antebraços e vapor do Guardião do Núcleo. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Nucleo extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final double[] K3={255.0,120.0,24.0};
private static final double[] K4={255.0,186.0,56.0};
private static final double[] K5={255.0,240.0,170.0};
private static final double[] K6={255.0,150.0,40.0};
private static final double[] K7={0.0,3.25,-4.35};
private static final double[] K8={0.0,0.0,-1.0};
private static final double[] K9={0.0,4.7,4.5};
private static final double[] K10={0.0,0.0,1.0};
private static final double[] K11={255.0,214.0,150.0};
private static final double[] K12={255.0,196.0,70.0};
private static final double[] K13={255.0,240.0,180.0};
private static final double[] K14={255.0,190.0,70.0};
private static final double[] K15={255.0,140.0,30.0};
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double f();}
private interface F1{double[] f(String a0,double[] a1);}
private interface F2{void f(double[] a0,double[] a1,double a2,double[] a3,double a4);}
private interface F3{double[] f(double a0);}
private interface F4{void f(double[] a0,double[] a1,String a2,double a3,double a4);}
Nucleo(){
super(new Cfg(new String[]{"rightForearm","rightForearm","rightForearm","leftForearm","leftForearm","leftForearm"},new double[][]{{-9.6,6.3999999999999995,0.0},{-9.6,7.5,0.0},{-9.6,8.600000000000001,0.0},{9.6,6.3999999999999995,0.0},{9.6,7.5,0.0},{9.6,8.600000000000001,0.0}},new double[][]{{-0.941,-0.338,0.0},{-0.941,-0.338,0.0},{-0.941,-0.338,0.0},{0.941,-0.338,0.0},{0.941,-0.338,0.0},{0.941,-0.338,0.0}},new double[][]{{255.0,224.0,122.0},{255.0,171.0,46.0},{184.0,72.0,14.0}},new double[][]{{255.0,248.0,214.0},{255.0,224.0,140.0}},
0.9,1.6,40.0,new double[]{0.6,1.25},0.16,new double[]{0.35,1.0},2.6,0.26,new double[]{0.14,0.3},1000,0.0055,3.0,34,
10.0,12,new double[]{2.6,4.8},new double[]{0.55,0.95}));
}
private double acaso(double k_65){
final double s_66=(Math.sin(((k_65*127.1)+11.7))*43758.5453);
return (s_66-Math.floor(s_66));
}
private double rajada(double t_34,double k_35){
final double f_36=((t_34*0.62)+k_35);
final double q_37=(f_36-Math.floor(f_36));
return (0.2+((0.8*Math.min(1.0,(q_37*9.0)))*Math.pow(Math.max(0.0,(1.0-(Math.max(0.0,(q_37-0.22))/0.62))),1.4)));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.045+(0.045*Math.sin((m_tempo*1.047))))),((0.3*m_corrida)*(1.0-m_flutua))),(0.8*m_flutua)),5.0);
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
final double a_2=clamp(m_abre,0.0,1.0);
final double t_3=m_tempo;
{
double k_4=0.0;
for(;(k_4<10.0);k_4++){
{
final double g_5=((((18.0+(36.0*k_4))*3.141592653589793)/180.0)+1.5707963267948966);
final double q_6=clamp(((a_2*1.12)-(0.012*k_4)),0.0,1.0);
final double e_7=(0.62*q_6);
poe(("petala_"+n(k_4)),new double[]{0.0,0.0,((-46.0)*q_6)},new double[]{(Math.cos(g_5)*e_7),(Math.sin(g_5)*e_7),(0.12*q_6)});
}
}
}
poe("iris",new double[]{0.0,0.0,(14.0*suave(a_2))},null);
poe("raios_iris",new double[]{0.0,0.0,((7.0*Math.sin((t_3*1.047)))-(150.0*suave(a_2)))},null);
poe("estrela_iris",new double[]{0.0,0.0,(100.0*suave(a_2))},new double[]{0.0,0.0,((0.04+suave((a_2*1.25)))+((0.05*a_2)*Math.sin((t_3*6.0))))});
poe("grade_iris",new double[]{0.0,0.0,((-14.0)*suave(a_2))},new double[]{0.0,0.0,((-1.1)*suave(clamp(((a_2*1.6)-0.12),0.0,1.0)))});
poe("nucleo_peito",new double[]{0.0,0.0,((6.0*Math.sin((t_3*1.047)))+(90.0*suave(a_2)))},new double[]{0.0,0.0,(((-0.06)-(0.09*Math.sin((t_3*2.094))))-(0.16*a_2))});
poe("raios_peito",new double[]{0.0,0.0,(((-5.0)*Math.sin(((t_3*1.047)+0.6)))-(120.0*suave(a_2)))},null);
L_9:for(int i_8=0;i_8<2;i_8++){
final double l_10=K0[i_8];
final double s_11=K1[i_8];
final String n_12=K2[i_8];
{
final double L_13=clamp((m_v[(int)(((9.0+(l_10*4.0))+1.0))]-10.0),0.0,130.0);
final double D_14=clamp((m_v[(int)(((9.0+(l_10*4.0))+3.0))]-20.0),0.0,90.0);
final double[] r_15=pega(n_12).r;
poe(n_12,new double[]{((r_15[0]+(0.3*m_v[(int)((9.0+(l_10*4.0)))]))-(0.2*D_14)),r_15[1],(r_15[2]-((0.8*L_13)*s_11))},new double[]{(((0.004*L_13)*s_11)-((0.01*D_14)*s_11)),((0.031*L_13)-(0.014*D_14)),0.0});
}
}
poe("fx_jatos_d",new double[]{0.0,0.0,0.0},null);
poe("fx_jatos_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_16,double i_17){
final F0 v_18=()->{
return ((sorte()-0.5)*0.6);
};
final double[] d_19=new double[]{(f_16.d[0]+v_18.f()),(f_16.d[1]+v_18.f()),(f_16.d[2]+v_18.f())};
final double l_20=hip(d_19[0],d_19[1],d_19[2]);
final double al_21=mix(0.6,2.6,sorte());
final double[] t_22=f_16.d;
return new Nasce(new double[]{(d_19[0]/l_20),(d_19[1]/l_20),(d_19[2]/l_20)},new double[]{(t_22[0]*al_21),(t_22[1]*al_21),(t_22[2]*al_21)});
}
@Override protected void perto(){
final double[] r_23=x_r;
final double[] u_24=x_u;
final double T_25=m_tempo;
final double c_26=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double v_27=clamp(((-m_vy)/20.0),(-0.4),1.0);
final double am_28=clamp(m_abre,0.0,1.0);
final F1 osso_76=(String n_77,double[] p_78)->{
return ap(matriz(n_77),p_78);
};
final F2 risca_50=(double[] a_51,double[] b_52,double h_53,double[] co_54,double op_55)->{
final double[] e_56=new double[]{((b_52[0]-a_51[0])/2.0),((b_52[1]-a_51[1])/2.0),((b_52[2]-a_51[2])/2.0)};
final double s_57=(((e_56[0]*r_23[0])+(e_56[1]*r_23[1]))+(e_56[2]*r_23[2]));
final double w_58=(((e_56[0]*u_24[0])+(e_56[1]*u_24[1]))+(e_56[2]*u_24[2]));
final double m_59=ou(hip(s_57,w_58),1.0);
quad(new double[]{((a_51[0]+b_52[0])/2.0),((a_51[1]+b_52[1])/2.0),((a_51[2]+b_52[2])/2.0)},e_56,new double[]{(((((-r_23[0])*w_58)+(u_24[0]*s_57))/m_59)*h_53),(((((-r_23[1])*w_58)+(u_24[1]*s_57))/m_59)*h_53),(((((-r_23[2])*w_58)+(u_24[2]*s_57))/m_59)*h_53)},co_54,op_55);
};
L_30:for(int i_29=0;i_29<6;i_29++){
final double i_31=i_29;
final Fonte f_32=fonte((int)(i_31));
final double fase_33=(((i_31%3.0)*0.334)+((i_31>2.0)?0.17:0.0));
final double I_38=rajada(T_25,fase_33);
final double C_39=(2.9*(0.45+(0.55*I_38)));
final F3 vento_45=(double s_46)->{
return new double[]{0.0,((((-1.2800000000000002)*v_27)*s_46)*s_46),(((1.5*c_26)*s_46)*s_46)};
};
final F3 em_43=(double s_44)->{
final double[] t_47=vento_45.f(s_44);
return new double[]{((f_32.p[0]+((f_32.d[0]*C_39)*s_44))+t_47[0]),((f_32.p[1]+((f_32.d[1]*C_39)*s_44))+t_47[1]),((f_32.p[2]+((f_32.d[2]*C_39)*s_44))+t_47[2])};
};
{
double k_40=0.0;
for(;(k_40<6.0);k_40++){
{
final double s_41=(k_40/6.0);
final double h_42=(0.3*(1.0-(0.75*s_41)));
final double[] A_48=em_43.f(s_41);
final double[] B_49=em_43.f((s_41+0.16666666666666666));
risca_50.f(A_48,B_49,(h_42*2.3),K3,((0.2*I_38)*(1.0-s_41)));
risca_50.f(A_48,B_49,h_42,K4,((0.85*I_38)*(1.0-(0.7*s_41))));
risca_50.f(A_48,B_49,(h_42*0.45),K5,((0.95*I_38)*(1.0-s_41)));
}
}
}
pt(f_32.p,0.62,K6,(0.22*I_38));
{
double n_60=0.0;
for(;(n_60<7.0);n_60++){
final double n_61=n_60;
{
final double y_62=((((T_25*0.36)*((1.0+(0.5*Math.abs(c_26)))+(0.7*Math.max(0.0,v_27))))+(n_61/7.0))+(i_31*0.29));
final double s_63=(y_62-Math.floor(y_62));
double k_64=(((Math.floor(y_62)*13.0)+n_61)+(i_31*40.0));
final double h_67=(mix(0.34,1.05,Math.pow(s_63,0.75))*(0.8+(0.4*acaso(k_64))));
final double[] B_68=em_43.f(0.8);
final double w_69=(((s_63*5.2)+(i_31*1.7))+(T_25*0.8));
final double g_70=ou(Math.signum(f_32.d[0]),1.0);
final double sobe_71=((5.6*(1.0-(0.55*Math.abs(c_26))))*(1.0+(0.8*Math.max(0.0,v_27))));
final double[] p_72=new double[]{((B_68[0]+(((0.45*Math.sin(w_69))+((acaso((k_64+0.3))-0.5)*0.5))*(0.3+s_63)))+((g_70*0.5)*s_63)),(B_68[1]-(sobe_71*Math.pow(s_63,1.15))),((B_68[2]+((0.35*Math.sin(((w_69*1.3)+1.0)))*s_63))+((6.5*c_26)*Math.pow(s_63,1.3)))};
final double op_73=((0.2*Math.min(1.0,(s_63*7.0)))*Math.min(1.0,((1.0-s_63)*1.9)));
final double[] co_74=((s_63<0.14)?new double[]{mix(255.0,206.0,(s_63/0.14)),mix(196.0,198.0,(s_63/0.14)),mix(120.0,196.0,(s_63/0.14))}:new double[]{mix(206.0,168.0,s_63),mix(198.0,162.0,s_63),mix(196.0,164.0,s_63)});
pt(p_72,h_67,co_74,op_73);
pt(new double[]{(p_72[0]+((((r_23[0]*(acaso((k_64+0.5))-0.5))+(u_24[0]*(acaso((k_64+0.7))-0.5)))*h_67)*1.5)),(p_72[1]+((((r_23[1]*(acaso((k_64+0.5))-0.5))+(u_24[1]*(acaso((k_64+0.7))-0.5)))*h_67)*1.5)),(p_72[2]+((((r_23[2]*(acaso((k_64+0.5))-0.5))+(u_24[2]*(acaso((k_64+0.7))-0.5)))*h_67)*1.5))},(h_67*0.62),co_74,(op_73*0.85));
}
}
}
}
final double pu_75=(0.5+(0.5*Math.sin((T_25*2.094))));
final double[] pp_79=osso_76.f("nucleo_peito",K7);
final F4 cinti_80=(double[] p_81,double[] n_82,String no_83,double h_84,double op_85)->{
final double[] e_86=vet(matriz(no_83),n_82);
final double k_87=(clamp((((((e_86[0]*x_d[0])+(e_86[1]*x_d[1]))+(e_86[2]*x_d[2]))-0.35)/0.45),0.0,1.0)*op_85);
if((k_87<=0.0)){
return;
}
{
double i_88=0.0;
for(;(i_88<4.0);i_88++){
{
final double L_89=(h_84*(1.0-(i_88*0.22)));
final double w_90=(h_84*(0.05+(0.055*i_88)));
final double[] co_91=new double[]{255.0,mix(176.0,240.0,(i_88/3.0)),mix(60.0,180.0,(i_88/3.0))};
quad(p_81,new double[]{(r_23[0]*L_89),(r_23[1]*L_89),(r_23[2]*L_89)},new double[]{(u_24[0]*w_90),(u_24[1]*w_90),(u_24[2]*w_90)},co_91,(k_87*0.42));
quad(p_81,new double[]{(r_23[0]*w_90),(r_23[1]*w_90),(r_23[2]*w_90)},new double[]{(u_24[0]*L_89),(u_24[1]*L_89),(u_24[2]*L_89)},co_91,(k_87*0.42));
}
}
}
};
cinti_80.f(pp_79,K8,"nucleo_peito",((0.95+(0.25*pu_75))+(0.3*am_28)),(0.7+(0.3*pu_75)));
if((am_28>0.12)){
{
double k_92=((am_28-0.12)/0.88);
final double[] pc_93=osso_76.f("iris",K9);
cinti_80.f(pc_93,K10,"iris",(2.6*k_92),(0.6*k_92));
}
}
}
@Override protected boolean grao(Grao g_94){
final double T_95=g_94.t;
final double tp_96=m_tPouso;
final boolean anel_97=(((!Double.isNaN(tp_96)&&(Math.abs(((m_tempo-T_95)-tp_96))<0.03))&&(hip(g_94.v[0],g_94.v[2])>1.0))&&(g_94.vida<=0.95));
if(anel_97){
{
final double a_98=Math.atan2(g_94.v[2],g_94.v[0]);
final double y_99=(24.2+(alt/0.05859375));
final double R_100=(2.5+((13.0*(1.0-Math.pow((1.0-x_t),2.6)))*(0.8+(0.35*g_94.s))));
final double[] q_101=new double[]{(Math.cos(a_98)*R_100),y_99,(Math.sin(a_98)*R_100)};
if((g_94.s<0.6)){
{
final double H_102=(1.0+(2.0*x_t));
final double[] co_103=((x_t<0.18)?K11:new double[]{mix(212.0,170.0,x_t),mix(202.0,164.0,x_t),mix(198.0,166.0,x_t)});
final double o_104=((0.26*Math.min(1.0,(T_95*14.0)))*(1.0-x_t));
q_101[1]-=((H_102*0.55)+(1.6*x_t));
pt(q_101,H_102,co_103,o_104);
pt(new double[]{(q_101[0]+((H_102*0.7)*((g_94.s*3.0)-1.0))),(q_101[1]-(H_102*0.35)),q_101[2]},(H_102*0.6),co_103,(o_104*0.8));
}
}
else{
{
final double[] B_105=new double[]{(Math.cos(a_98)*(R_100+(2.2*(1.0-x_t)))),(y_99-0.2),(Math.sin(a_98)*(R_100+(2.2*(1.0-x_t))))};
final double[] e_106=new double[]{((B_105[0]-q_101[0])/2.0),((B_105[1]-q_101[1])/2.0),((B_105[2]-q_101[2])/2.0)};
final double s_107=(((e_106[0]*x_r[0])+(e_106[1]*x_r[1]))+(e_106[2]*x_r[2]));
final double w_108=(((e_106[0]*x_u[0])+(e_106[1]*x_u[1]))+(e_106[2]*x_u[2]));
final double m_109=ou(hip(s_107,w_108),1.0);
final double o_110=(Math.min(1.0,(T_95*18.0))*(1.0-x_t));
q_101[1]-=0.2;
quad(new double[]{((q_101[0]+B_105[0])/2.0),((q_101[1]+B_105[1])/2.0),((q_101[2]+B_105[2])/2.0)},e_106,new double[]{(((((-x_r[0])*w_108)+(x_u[0]*s_107))/m_109)*0.22),(((((-x_r[1])*w_108)+(x_u[1]*s_107))/m_109)*0.22),(((((-x_r[2])*w_108)+(x_u[2]*s_107))/m_109)*0.22)},K12,(0.8*o_110));
pt(B_105,0.2,K13,(0.9*o_110));
}
}
if((T_95<0.2)){
pt(new double[]{(Math.cos(a_98)*2.6),(y_99-0.7),(Math.sin(a_98)*2.6)},(1.5*(1.0-(T_95*3.0))),K14,(0.2*(1.0-(T_95/0.2))));
}
return true;
}
}
if((g_94.s<0.3)){
{
final double n_111=(6.0+Math.floor((g_94.s*13.3)));
final double hb_112=(g_94.r*(1.7+(1.3*x_t)));
final double Rv_113=(g_94.r*(2.4+(6.5*x_t)));
final double lado_114=((((g_94.s*1000.0)%2.0)<1.0)?1.0:(-1.0));
{
double i_115=0.0;
for(;(i_115<n_111);i_115++){
{
final double f_116=(i_115/(n_111-1.0));
final double a_117=((lado_114*((f_116*5.4)+(T_95*4.2)))+(g_94.s*70.0));
final double k_118=(Rv_113*(0.18+(0.82*f_116)));
final double op1_119=(((0.27*Math.min(1.0,(T_95*8.0)))*Math.pow((1.0-x_t),1.15))*(1.0-(0.45*f_116)));
final double l_120=(1.0-(0.12*f_116));
final double[] q_121=new double[]{x_p[0],((x_p[1]-((3.6*x_t)*x_t))-((f_116*g_94.r)*(4.2+(7.0*x_t)))),x_p[2]};
final double s_122=(hb_112*(1.15-(0.5*f_116)));
final double t_123=Math.cos(a_117);
final double t_124=Math.sin(a_117);
pt(new double[]{((q_121[0]+((x_r[0]*t_123)*k_118))+(((x_u[0]*t_124)*k_118)*0.75)),((q_121[1]+((x_r[1]*t_123)*k_118))+(((x_u[1]*t_124)*k_118)*0.75)),((q_121[2]+((x_r[2]*t_123)*k_118))+(((x_u[2]*t_124)*k_118)*0.75))},s_122,new double[]{(mix(212.0,172.0,x_t)*l_120),(mix(204.0,166.0,x_t)*l_120),(mix(200.0,166.0,x_t)*l_120)},op1_119);
}
}
}
return true;
}
}
final double[] q_125=new double[]{x_p[0],(x_p[1]+((7.0*T_95)*T_95)),x_p[2]};
final double[] vr_126=new double[]{(g_94.v[0]-vel[0]),(g_94.v[1]-vel[1]),(g_94.v[2]-vel[2])};
final double a_127=(((vr_126[0]*x_r[0])+(vr_126[1]*x_r[1]))+(vr_126[2]*x_r[2]));
final double b_128=(((vr_126[0]*x_u[0])+(vr_126[1]*x_u[1]))+(vr_126[2]*x_u[2]));
final double m_129=ou(hip(a_127,b_128),1.0);
final double R_130=(Math.min(3.0,(m_129*0.0055))*(1.0-x_t));
final double[] co_131=tom((x_t*0.8));
final double pis_132=(0.7+(0.3*Math.sin(((T_95*24.0)+(g_94.s*60.0)))));
if((R_130>(x_h*1.2))){
{
final double[] x_133=new double[]{(((x_r[0]*a_127)+(x_u[0]*b_128))/m_129),(((x_r[1]*a_127)+(x_u[1]*b_128))/m_129),(((x_r[2]*a_127)+(x_u[2]*b_128))/m_129)};
final double[] y_134=new double[]{((((-x_r[0])*b_128)+(x_u[0]*a_127))/m_129),((((-x_r[1])*b_128)+(x_u[1]*a_127))/m_129),((((-x_r[2])*b_128)+(x_u[2]*a_127))/m_129)};
quad(new double[]{(q_125[0]-((x_133[0]*R_130)*0.6)),(q_125[1]-((x_133[1]*R_130)*0.6)),(q_125[2]-((x_133[2]*R_130)*0.6))},new double[]{(x_133[0]*R_130),(x_133[1]*R_130),(x_133[2]*R_130)},new double[]{((y_134[0]*x_h)*0.4),((y_134[1]*x_h)*0.4),((y_134[2]*x_h)*0.4)},co_131,(x_op*0.5));
}
}
pt(q_125,(x_h*1.8),K15,(x_op*0.14));
pt(q_125,(x_h*0.85),co_131,(x_op*pis_132));
return true;
}
}
