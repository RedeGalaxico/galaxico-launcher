package br.com.galaxico.cliente.armadura.movel;

/** Lâminas dos ombros, roda de espelhos, lanterna e feixes do Lapidador do Sol. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Lapidador extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={-1.0,1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final double[] K3={30.0,22.0,14.0};
private static final double[] K4={1.25,0.75,0.35};
private static final double[] K5={-32.0,0.0,32.0};
private static final double[] K6={255.0,128.0,24.0};
private static final double[] K7={255.0,192.0,96.0};
private static final double[][] K8={new double[]{255.0,62.0,48.0},new double[]{255.0,142.0,30.0},new double[]{255.0,226.0,64.0},new double[]{74.0,222.0,96.0},new double[]{52.0,196.0,240.0},new double[]{66.0,96.0,255.0},new double[]{176.0,72.0,255.0}};
private static final double[] K9={255.0,206.0,96.0};
private static final double[] K10={222.0,150.0,48.0};
private static final double[] K11={255.0,160.0,50.0};
private static final double[] K12={255.0,206.0,120.0};
private static final String[] K13={"roda","armorBody"};
private static final double[][] K14={new double[]{0.0,3.85,5.3},new double[]{0.0,4.05,-4.35}};
private static final double[] K15={255.0,150.0,40.0};
private static final double[] K16={255.0,210.0,120.0};
private static final double[] K17={255.0,220.0,150.0};
private static final double[] K18={255.0,240.0,200.0};
private static final double[] K19={255.0,214.0,110.0};
private static final double[] K20={230.0,156.0,50.0};
private static final double[] K21={255.0,255.0,250.0};
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double[] f(String a0,double[] a1);}
private interface F1{void f(double[] a0,double[] a1,double a2,double[] a3,double a4);}
private interface F2{double[] f(double a0,double a1,double a2);}
private interface F3{double[] f(double a0);}
private interface F4{double f(double a0);}
Lapidador(){
super(new Cfg(new String[]{"lamina_d_0","lamina_e_0"},new double[][]{{-8.75,0.15,-1.5},{8.75,0.15,-1.5}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{255.0,240.0,192.0},{255.0,192.0,74.0},{196.0,112.0,28.0}},new double[][]{{255.0,248.0,226.0},{255.0,226.0,160.0}},
3.0,5.0,110.0,new double[]{0.5,1.1},0.2,new double[]{0.35,1.0},2.6,-0.18,new double[]{0.15,0.3},1000,0.0055,4.5,100,
10.0,21,new double[]{2.6,4.6},new double[]{0.5,0.85}));
}
private double[] espectro(double t_114){
t_114=((((t_114%1.0)+1.0)%1.0)*7.0);
final double i_115=(Math.floor(t_114)%7.0);
final double k_116=(t_114-Math.floor(t_114));
final double[] a_117=K8[(int)(i_115)];
final double[] b_118=K8[(int)(((i_115+1.0)%7.0))];
return new double[]{(a_117[0]+((b_118[0]-a_117[0])*k_116)),(a_117[1]+((b_118[1]-a_117[1])*k_116)),(a_117[2]+((b_118[2]-a_117[2])*k_116))};
}
private double acaso(double k_73){
final double s_74=(Math.sin(((k_73*127.1)+11.7))*43758.5453);
return (s_74-Math.floor(s_74));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.09+(0.07*Math.sin((m_tempo*1.047))))),((0.3*m_corrida)*(1.0-m_flutua))),(0.12*m_flutua)),5.0);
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
final double w_2=m_relogio;
final double[] v_3=m_v;
final double a_4=clamp(m_abre,0.0,1.0);
final double c_5=m_corrida;
final double f_6=m_flutua;
L_8:for(int i_7=0;i_7<2;i_7++){
final double l_9=K0[i_7];
final double s_10=K1[i_7];
final String n_11=K2[i_7];
{
final double b_12=(9.0+(l_9*4.0));
final double L_13=clamp((v_3[(int)((b_12+1.0))]-10.0),0.0,130.0);
final double[] r_14=pega(n_11).r;
poe(n_11,new double[]{(r_14[0]+(0.45*v_3[(int)(b_12)])),r_14[1],(r_14[2]+((0.66*L_13)*s_10))},new double[]{(((0.024*L_13)*Math.cos((L_13*0.01745)))*s_10),((0.024*L_13)*Math.sin((L_13*0.01745))),0.0});
{
double k_15=0.0;
for(;(k_15<3.0);k_15++){
{
final double q_16=suave(clamp(((a_4*1.5)-(0.25*k_15)),0.0,1.0));
final double g_17=((K3[(int)(k_15)]*q_16)+((1.3-(0.3*k_15))*Math.sin((((w_2*0.9)-(k_15*0.7))+(l_9*0.8)))));
poe(((("lamina_"+(vdd(l_9)?"e":"d"))+"_")+n(k_15)),new double[]{0.0,((s_10*(3.0-(3.0*k_15)))*q_16),((-s_10)*g_17)},new double[]{((s_10*K4[(int)(k_15)])*q_16),0.0,0.0});
}
}
}
}
}
poe("roda",new double[]{0.0,0.0,((16.0*suave(a_4))+(1.6*Math.sin((w_2*0.45))))},null);
{
double i_18=0.0;
for(;(i_18<6.0);i_18++){
{
final double s_19=((i_18<3.0)?(-1.0):1.0);
final double g_20=((K5[(int)((i_18%3.0))]*3.141592653589793)/180.0);
final double q_21=(((20.0*suave(clamp(((a_4*1.4)-(0.08*i_18)),0.0,1.0)))+(2.2*Math.sin(((w_2*0.8)+(i_18*1.05)))))+(4.0*c_5));
poe(("espelho_"+n(i_18)),new double[]{(q_21*Math.sin(g_20)),(((-s_19)*q_21)*Math.cos(g_20)),0.0},null);
}
}
}
final double fr_22=Math.min(Math.min(0.0,pega("skirt_3").r[0]),pega("skirt_2").r[0]);
poe("lanterna",new double[]{((((fr_22*1.02)-1.0)-((4.0*c_5)*(1.0+Math.sin((w_2*1.7)))))-(6.0*f_6)),0.0,(((5.0*Math.sin((w_2*0.9)))*(0.45+(0.8*c_5)))+(3.0*m_inercia))},null);
poe("grade",new double[]{((Math.max(Math.max(0.0,pega("skirt_6").r[0]),pega("skirt_7").r[0])*1.02)+((1.2*c_5)*(1.0+Math.sin((w_2*1.3))))),0.0,((1.2*Math.sin((w_2*0.8)))*(0.4+c_5))},null);
}
@Override protected Nasce nasce(Fonte f_23,double i_24){
final double s_25=(vdd(i_24)?1.0:(-1.0));
final double g_26=(mix(12.0,45.0,sorte())*0.017453292519943295);
final double z_27=((sorte()-0.5)*0.5);
final double al_28=mix(1.0,4.6,sorte());
final double[] d_29=new double[]{(s_25*Math.cos(g_26)),Math.sin(g_26),z_27};
return new Nasce(d_29,new double[]{(d_29[0]*al_28),(d_29[1]*al_28),(d_29[2]*al_28)});
}
@Override protected void perto(){
final double[] r_30=x_r;
final double[] u_31=x_u;
final double T_32=m_tempo;
final double c_33=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_34=clamp(((-m_vy)/16.0),(-0.4),1.0);
final double ab_35=clamp(m_abre,0.0,1.0);
final F0 osso_96=(String n_97,double[] p_98)->{
final double[] m_99=matriz(n_97);
return ap(m_99,p_98);
};
final F1 risca_48=(double[] a_49,double[] b_50,double h_51,double[] co_52,double op_53)->{
final double[] e_54=new double[]{((b_50[0]-a_49[0])/2.0),((b_50[1]-a_49[1])/2.0),((b_50[2]-a_49[2])/2.0)};
final double s_55=(((e_54[0]*r_30[0])+(e_54[1]*r_30[1]))+(e_54[2]*r_30[2]));
final double w_56=(((e_54[0]*u_31[0])+(e_54[1]*u_31[1]))+(e_54[2]*u_31[2]));
final double m_57=ou(hip(s_55,w_56),1.0);
quad(new double[]{((a_49[0]+b_50[0])/2.0),((a_49[1]+b_50[1])/2.0),((a_49[2]+b_50[2])/2.0)},e_54,new double[]{(((((-r_30[0])*w_56)+(u_31[0]*s_55))/m_57)*h_51),(((((-r_30[1])*w_56)+(u_31[1]*s_55))/m_57)*h_51),(((((-r_30[2])*w_56)+(u_31[2]*s_55))/m_57)*h_51)},co_52,op_53);
};
{
double i_36=0.0;
for(;(i_36<2.0);i_36++){
{
final double s_37=(vdd(i_36)?1.0:(-1.0));
final double[] p_38=fonte((int)(i_36)).p;
final double pul_39=(0.88+(0.12*Math.sin(((T_32*2.3)+(i_36*2.0)))));
final double sobe_40=((80.0*Math.max(0.0,q_34))-(14.0*Math.max(0.0,(-q_34))));
final F2 em_65=(double g_66,double t_67,double z_68)->{
final double a_69=((g_66-sobe_40)*0.017453292519943295);
final double C_70=((5.6*(1.0+(0.22*ab_35)))*t_67);
return new double[]{(p_38[0]+(((s_37*Math.cos(a_69))*C_70)*(1.0-((0.18*Math.abs(c_33))*t_67)))),(p_38[1]+(Math.sin(a_69)*C_70)),((p_38[2]+z_68)+(((4.6*c_33)*t_67)*t_67))};
};
final double af_41=((33.0*(1.0-(0.4*Math.max(0.0,q_34))))*0.017453292519943295);
final double[] D_42=new double[]{(s_37*Math.cos(af_41)),(-Math.sin(af_41)),0.0};
final F3 F_46=(double t_47)->{
return new double[]{(p_38[0]+((D_42[0]*6.2)*t_47)),(p_38[1]+((D_42[1]*6.2)*t_47)),((p_38[2]+((D_42[2]*6.2)*t_47))+(((1.6*c_33)*t_47)*t_47))};
};
{
double k_43=0.0;
for(;(k_43<14.0);k_43++){
{
final double t_44=(k_43/14.0);
final double op_45=(pul_39*Math.pow((1.0-t_44),1.3));
risca_48.f(F_46.f(t_44),F_46.f((t_44+0.07142857142857142)),(0.72*(1.0-(0.72*t_44))),K6,(op_45*0.5));
risca_48.f(F_46.f(t_44),F_46.f((t_44+0.07142857142857142)),(0.26*(1.0-(0.72*t_44))),K7,op_45);
}
}
}
final F4 gr_63=(double n_64)->{
return (mix(12.0,45.0,((n_64+0.5)/7.0))+(1.2*Math.sin(((T_32*1.1)+(n_64*0.6)))));
};
{
double n_58=0.0;
for(;(n_58<7.0);n_58++){
final double n_59=n_58;
{
double k_60=0.0;
for(;(k_60<6.0);k_60++){
{
final double t_61=(0.06+(k_60*0.157));
final double op_62=(((0.85*pul_39)*Math.min(1.0,(0.5+(k_60*0.35))))*Math.pow((1.0-(k_60/6.1)),1.3));
risca_48.f(em_65.f(gr_63.f(n_59),t_61,0.0),em_65.f(gr_63.f(n_59),(t_61+0.157),0.0),((((((t_61+0.14)*5.6)*33.0)*0.017453292519943295)/7.0)*0.52),K8[(int)(n_59)],op_62);
}
}
}
}
}
{
double n_71=0.0;
for(;(n_71<22.0);n_71++){
final double n_72=n_71;
{
final double z0_75=((T_32*(0.1+(0.08*acaso((n_72+3.0)))))+acaso((n_72+(i_36*50.0))));
final double t_76=(z0_75-Math.floor(z0_75));
double k_77=((n_72+(i_36*50.0))+(Math.floor(z0_75)*7.0));
final double g_78=(mix((-52.0),78.0,acaso((k_77+0.2)))+(16.0*Math.sin(((T_32*0.5)+n_72))));
final double R_79=mix(0.25,1.15,acaso((k_77+0.5)));
final double z_80=(((acaso((k_77+0.8))-0.5)*3.4)+(0.5*Math.sin(((T_32*0.8)+n_72))));
final double[] P0_81=em_65.f(g_78,R_79,z_80);
final boolean no_82=(((g_78>12.0)&&(g_78<45.0))&&(Math.abs(z_80)<1.1));
final double pis_83=(0.5+(0.5*Math.sin(((T_32*(5.0+(4.0*acaso(n_72))))+(n_72*2.1)))));
final double op_84=(Math.min(1.0,(t_76*6.0))*Math.min(1.0,((1.0-t_76)*4.0)));
final double h_85=(0.05+(0.06*acaso((k_77+0.9))));
P0_81[1]+=((0.8*t_76)-((q_34>0.0)?((1.2*q_34)*t_76):0.0));
final double[] t_86=K8[(int)(Math.max(0.0,Math.min(6.0,Math.floor((((g_78-12.0)/33.0)*7.0)))))];
final double t_87=mix(t_86[0],255.0,0.35);
final double t_88=mix(t_86[1],255.0,0.35);
final double t_89=mix(t_86[2],255.0,0.35);
final double[] co_90=(no_82?new double[]{t_87,t_88,t_89}:((acaso((k_77+0.7))>0.5)?K9:K10));
if((no_82&&(pis_83>0.72))){
estrela(P0_81,(h_85*1.7),co_90,(op_84*0.85));
}
else{
pt(P0_81,(h_85*(no_82?1.25:1.0)),co_90,(op_84*(0.35+(0.5*pis_83))));
}
}
}
}
pt(p_38,0.62,K11,(0.16*pul_39));
estrela(p_38,(0.5+(0.07*Math.sin(((T_32*4.0)+i_36)))),K12,(0.7*pul_39));
}
}
}
if((ab_35>0.2)){
{
double k_91=((ab_35-0.2)/0.8);
L_93:for(int i_92=0;i_92<2;i_92++){
String n_94=K13[i_92];
final double[] o_95=K14[i_92];
{
final double[] p_100=osso_96.f(n_94,o_95);
pt(p_100,1.5,K15,(0.16*k_91));
pt(p_100,0.85,K16,(0.22*k_91));
estrela(p_100,(0.9*k_91),K17,(0.6*k_91));
}
}
}
}
}
@Override protected boolean grao(Grao g_101){
final double T_102=g_101.t;
final boolean estouro_103=(((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-T_102)-m_tPouso))<0.03))&&(hip((g_101.v[0]-0.0),g_101.v[2])>1.0))&&(g_101.vida<0.86));
if(estouro_103){
{
final double a_104=Math.atan2(g_101.v[2],g_101.v[0]);
final double y_105=(24.25+(alt/0.05859375));
final double R1_106=(3.0+((15.0*(1.0-Math.pow((1.0-x_t),2.4)))*(0.75+(0.35*g_101.s))));
final double R0_107=(2.0+(((R1_106-2.0)*Math.pow(x_t,0.7))*0.8));
final double[] A_108=new double[]{(Math.cos(a_104)*R0_107),y_105,(Math.sin(a_104)*R0_107)};
final double[] B_109=new double[]{(Math.cos(a_104)*R1_106),(y_105-0.1),(Math.sin(a_104)*R1_106)};
final double[] e_110=new double[]{((B_109[0]-A_108[0])/2.0),((B_109[1]-A_108[1])/2.0),((B_109[2]-A_108[2])/2.0)};
final double s_111=(((e_110[0]*x_r[0])+(e_110[1]*x_r[1]))+(e_110[2]*x_r[2]));
final double w_112=(((e_110[0]*x_u[0])+(e_110[1]*x_u[1]))+(e_110[2]*x_u[2]));
final double m_113=ou(hip(s_111,w_112),1.0);
final double[] co_119=espectro((a_104/6.2832));
final double[] M_120=new double[]{((A_108[0]+B_109[0])/2.0),((A_108[1]+B_109[1])/2.0),((A_108[2]+B_109[2])/2.0)};
final double o_121=(Math.min(1.0,(T_102*16.0))*(1.0-x_t));
quad(M_120,e_110,new double[]{(((((-x_r[0])*w_112)+(x_u[0]*s_111))/m_113)*0.34),(((((-x_r[1])*w_112)+(x_u[1]*s_111))/m_113)*0.34),(((((-x_r[2])*w_112)+(x_u[2]*s_111))/m_113)*0.34)},co_119,(0.26*o_121));
quad(M_120,e_110,new double[]{(((((-x_r[0])*w_112)+(x_u[0]*s_111))/m_113)*0.12),(((((-x_r[1])*w_112)+(x_u[1]*s_111))/m_113)*0.12),(((((-x_r[2])*w_112)+(x_u[2]*s_111))/m_113)*0.12)},co_119,(0.75*o_121));
pt(B_109,0.12,K18,(0.8*o_121));
return true;
}
}
if((g_101.s<0.42)){
{
final double pis_122=(0.55+(0.45*Math.sin(((T_102*22.0)+(g_101.s*60.0)))));
pt(x_p,(x_h*0.55),((g_101.s<0.2)?K19:K20),(x_op*pis_122));
return true;
}
}
final double w_123=((g_101.s*40.0)+(T_102*((g_101.s>0.7)?7.0:(-6.0))));
final double ab_124=(0.3+(0.7*Math.abs(Math.cos(((T_102*(5.0+(4.0*g_101.s)))+(g_101.s*20.0))))));
final double L_125=(x_h*1.75);
final double[] co_126=espectro(((g_101.s*3.1)+(x_t*1.1)));
final double t_127=Math.cos(w_123);
final double t_128=Math.sin(w_123);
final double[] A_129=new double[]{((x_r[0]*t_127)+(x_u[0]*t_128)),((x_r[1]*t_127)+(x_u[1]*t_128)),((x_r[2]*t_127)+(x_u[2]*t_128))};
final double t_130=Math.sin(w_123);
final double t_131=Math.cos(w_123);
final double[] B_132=new double[]{(((-x_r[0])*t_130)+(x_u[0]*t_131)),(((-x_r[1])*t_130)+(x_u[1]*t_131)),(((-x_r[2])*t_130)+(x_u[2]*t_131))};
quad(x_p,new double[]{(A_129[0]*L_125),(A_129[1]*L_125),(A_129[2]*L_125)},new double[]{(((B_132[0]*x_h)*0.62)*ab_124),(((B_132[1]*x_h)*0.62)*ab_124),(((B_132[2]*x_h)*0.62)*ab_124)},co_126,(x_op*0.6));
quad(x_p,new double[]{((A_129[0]*L_125)*0.6),((A_129[1]*L_125)*0.6),((A_129[2]*L_125)*0.6)},new double[]{((B_132[0]*x_h)*ab_124),((B_132[1]*x_h)*ab_124),((B_132[2]*x_h)*ab_124)},co_126,(x_op*0.5));
if((ab_124>0.93)){
quad(x_p,new double[]{((A_129[0]*L_125)*0.75),((A_129[1]*L_125)*0.75),((A_129[2]*L_125)*0.75)},new double[]{((B_132[0]*x_h)*0.16),((B_132[1]*x_h)*0.16),((B_132[2]*x_h)*0.16)},K21,(x_op*0.9));
}
return true;
}
}
