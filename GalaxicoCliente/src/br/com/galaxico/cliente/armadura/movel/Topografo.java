package br.com.galaxico.cliente.armadura.movel;

/** Molduras das costas, ombreiras e partículas do Topógrafo. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Topografo extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final String[] K3={"skirt_1","skirt_2","skirt_3"};
private static final double[] K4={1.0,0.55};
private static final double[] K5={6.0,3.0};
private static final double[] K6={0.3,0.2};
private static final double[] K7={-8.0,20.0,-26.0,12.0,-16.0,28.0};
private static final double[] K8={-1.0,1.0};
private static final double[] K9={5.0,2.0};
private static final double[] K10={240.0,222.0,255.0};
private static final double[] K11={245.0,232.0,255.0};
private interface F0{double f(double a0);}
private interface F1{double[] f(double a0);}
private interface F2{void f(double[] a0,double a1,double a2);}
Topografo(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-9.4,8.95,0.0},{8.9,8.6,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{236.0,210.0,255.0},{176.0,108.0,244.0},{100.0,49.0,176.0}},new double[][]{{255.0,250.0,255.0},{250.0,240.0,255.0}},
1.6,3.6,130.0,new double[]{0.6,1.15},0.22,new double[]{0.2,0.8},3.0,-0.12,new double[]{0.26,0.46},3,0.0055,2.6,110,
10.0,16,new double[]{2.2,4.4},new double[]{0.5,0.9}));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.05+(0.05*Math.sin((m_tempo*1.05))))),(0.32*m_corrida)),m_flutua),5.0);
}
@Override protected void quadro(){
final double a_2=m_abre;
final double w_3=m_relogio;
final double c_4=m_corrida;
final double f_5=m_flutua;
final double z_6=Math.sin(((clamp(a_2,0.0,1.0)*3.141592653589793)/2.0));
final double tr_7=(((c_4*0.6)+f_5)*Math.sin((w_3*1.7)));
poe("moldura_ext",new double[]{0.0,0.0,(((-14.0)*a_2)+(1.2*tr_7))},new double[]{0.0,0.0,(0.35*z_6)});
poe("moldura_meio",new double[]{0.0,0.0,((42.0*a_2)-(1.6*tr_7))},new double[]{(0.12*z_6),((-0.1)*z_6),(1.5*z_6)});
poe("moldura_int",new double[]{0.0,0.0,(((-46.0)*a_2)+(2.0*tr_7))},new double[]{((-0.15)*z_6),(0.12*z_6),(2.7*z_6)});
poe("moldura_punho",new double[]{((7.0*a_2)+(1.5*tr_7)),0.0,0.0},new double[]{(((-0.55)*z_6)-(0.12*c_4)),0.0,0.0});
L_9:for(int i_8=0;i_8<2;i_8++){
final double l_10=K0[i_8];
final double s_11=K1[i_8];
final String n_12=K2[i_8];
{
final double L_13=clamp((m_v[(int)(((9.0+(l_10*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_14=pega(n_12).r;
poe(n_12,new double[]{r_14[0],r_14[1],(r_14[2]-((0.16*L_13)*s_11))},new double[]{(((-0.006)*L_13)*s_11),(0.041*L_13),0.0});
if(!(vdd(l_10))){
poe("cristal_ombro",new double[]{0.0,0.0,((-1.12)*L_13)},new double[]{0.0,(0.02*L_13),0.0});
}
}
}
final double[] v_15=m_v;
final F0 q_16=(double l_17)->{
return ((v_15[(int)((17.0+(l_17*4.0)))]+(v_15[0]*0.6))*0.8);
};
final double q0_18=q_16.f(0.0);
final double q1_19=q_16.f(1.0);
final double[] t_22=new double[]{q0_18,Math.max(q0_18,q1_19),q1_19};
L_21:for(int i_20=0;i_20<3;i_20++){
final String n_23=K3[i_20];
final double a_24=t_22[i_20];
{
final double[] r_25=pega(n_23).r;
if((a_24>12.0)){
poe(n_23,new double[]{(r_25[0]-(Math.max(0.0,(a_24+r_25[0]))*clamp(((a_24-12.0)/14.0),0.0,1.0))),r_25[1],r_25[2]},null);
}
}
}
poe("caixa_frente",new double[]{Math.min(0.0,(pega("skirt_1").r[0]*0.85)),0.0,0.0},null);
poe("caixa_costas",new double[]{Math.max(0.0,(pega("skirt_7").r[0]*0.85)),0.0,0.0},null);
poe("fx_borda_d",new double[]{0.0,0.0,0.0},null);
poe("fx_borda_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_26,double i_27){
final double g_28=(((sorte()-0.5)*70.0)*0.017453292519943295);
final double[] e_29=new double[]{((f_26.d[1]*f_26.u[2])-(f_26.d[2]*f_26.u[1])),((f_26.d[2]*f_26.u[0])-(f_26.d[0]*f_26.u[2])),((f_26.d[0]*f_26.u[1])-(f_26.d[1]*f_26.u[0]))};
final double q_30=sorte();
final double[] t_31=f_26.d;
final double t_32=Math.cos(g_28);
final double t_33=Math.sin(g_28);
final double[] d_34=new double[]{((t_31[0]*t_32)+(e_29[0]*t_33)),((t_31[1]*t_32)+(e_29[1]*t_33)),((t_31[2]*t_32)+(e_29[2]*t_33))};
final double n_35=ou(hip(d_34[0],d_34[1],d_34[2]),1.0);
final double t_36=mix(0.6,3.0,q_30);
return new Nasce(new double[]{(d_34[0]/n_35),(d_34[1]/n_35),(d_34[2]/n_35)},new double[]{(((d_34[0]*t_36)+(f_26.u[0]*mix(0.0,3.4,sorte())))*K4[(int)(i_27)]),(((d_34[1]*t_36)+(f_26.u[1]*mix(0.0,3.4,sorte())))*K4[(int)(i_27)]),(((d_34[2]*t_36)+(f_26.u[2]*mix(0.0,3.4,sorte())))*K4[(int)(i_27)])});
}
@Override protected void perto(){
final double c_37=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_38=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double[] W_39=new double[]{0.0,((-6.0)*q_38),((4.6*c_37)*((m_vf<0.0)?(-1.0):1.0))};
final double T_40=m_tempo;
L_42:for(int i_41=0;i_41<2;i_41++){
final double i_43=i_41;
final Fonte f_44=fonte((int)(i_43));
final double S_45=K4[(int)(i_43)];
final double n_46=K5[(int)(i_43)];
final double o0_47=K6[(int)(i_43)];
final double[] e_48=new double[]{((f_44.d[1]*f_44.u[2])-(f_44.d[2]*f_44.u[1])),((f_44.d[2]*f_44.u[0])-(f_44.d[0]*f_44.u[2])),((f_44.d[0]*f_44.u[1])-(f_44.d[1]*f_44.u[0]))};
final F1 cc_65=(double t_66)->{
return tom(t_66);
};
{
double k_49=0.0;
for(;(k_49<n_46);k_49++){
{
final double s_50=((k_49+1.0)/n_46);
final double g_51=(K7[(int)((k_49%6.0))]*0.017453292519943295);
final double t_52=Math.cos(g_51);
final double t_53=Math.sin(g_51);
final double[] d_54=new double[]{((f_44.d[0]*t_52)+(e_48[0]*t_53)),((f_44.d[1]*t_52)+(e_48[1]*t_53)),((f_44.d[2]*t_52)+(e_48[2]*t_53))};
final double resp_55=(0.14*Math.sin((((T_40*1.6)+(k_49*1.1))+(i_43*2.0))));
final double fora_56=(((0.2+(2.9*s_50))+resp_55)*S_45);
final double desce_57=((((-2.6)+(4.3*s_50))+(vdd((k_49%2.0))?0.7:0.0))*S_45);
final double at_58=(0.18+((0.82*s_50)*s_50));
final double[] p_59=new double[]{(((f_44.p[0]+(d_54[0]*fora_56))+(f_44.u[0]*desce_57))+(((W_39[0]*at_58)*0.72)*S_45)),(((f_44.p[1]+(d_54[1]*fora_56))+(f_44.u[1]*desce_57))+(((W_39[1]*at_58)*0.72)*S_45)),(((f_44.p[2]+(d_54[2]*fora_56))+(f_44.u[2]*desce_57))+(((W_39[2]*at_58)*0.72)*S_45))};
final double L_60=((1.85-(0.14*Math.abs((k_49-2.0))))*S_45);
final double l_61=(0.82*S_45);
final double[] a_62=new double[]{((((f_44.u[0]*0.93)+(d_54[0]*0.34))*L_60)+(((W_39[0]*0.16)*at_58)*S_45)),((((f_44.u[1]*0.93)+(d_54[1]*0.34))*L_60)+(((W_39[1]*0.16)*at_58)*S_45)),((((f_44.u[2]*0.93)+(d_54[2]*0.34))*L_60)+(((W_39[2]*0.16)*at_58)*S_45))};
final double[] b_63=new double[]{((((d_54[0]*0.86)-(f_44.u[0]*0.5))*l_61)+((W_39[0]*0.05)*at_58)),((((d_54[1]*0.86)-(f_44.u[1]*0.5))*l_61)+((W_39[1]*0.05)*at_58)),((((d_54[2]*0.86)-(f_44.u[2]*0.5))*l_61)+((W_39[2]*0.05)*at_58))};
final double op_64=(o0_47*(1.0-(0.35*s_50)));
quad(p_59,a_62,b_63,cc_65.f((0.42+(0.3*s_50))),op_64);
final double la_67=hip(a_62[0],a_62[1],a_62[2]);
final double lb_68=hip(b_63[0],b_63[1],b_63[2]);
final double h_69=(0.035+(0.02*S_45));
final double[] A_70=new double[]{((a_62[0]/la_67)*h_69),((a_62[1]/la_67)*h_69),((a_62[2]/la_67)*h_69)};
final double[] B_71=new double[]{((b_63[0]/lb_68)*h_69),((b_63[1]/lb_68)*h_69),((b_63[2]/lb_68)*h_69)};
final double eo_72=Math.min(1.0,(op_64*2.5));
L_74:for(int i_73=0;i_73<2;i_73++){
final double z_75=K8[i_73];
{
quad(new double[]{(p_59[0]+(b_63[0]*z_75)),(p_59[1]+(b_63[1]*z_75)),(p_59[2]+(b_63[2]*z_75))},a_62,B_71,cc_65.f(0.15),eo_72);
quad(new double[]{(p_59[0]+(a_62[0]*z_75)),(p_59[1]+(a_62[1]*z_75)),(p_59[2]+(a_62[2]*z_75))},A_70,b_63,cc_65.f(0.15),eo_72);
}
}
}
}
}
{
double k_76=0.0;
for(;(k_76<K9[(int)(i_43)]);k_76++){
{
final double z_77=(((T_40*0.55)+(k_76*0.37))+(i_43*0.21));
final double t_78=(z_77-Math.floor(z_77));
final double r1_79=Math.sin(((k_76*12.9)+(Math.floor(z_77)*7.7)));
final double r2_80=Math.sin(((k_76*4.1)+(Math.floor(z_77)*3.3)));
final double op_81=(Math.min(1.0,(t_78*7.0))*Math.min(1.0,((1.0-t_78)*2.6)));
final double[] p_82=new double[]{((((f_44.p[0]+((f_44.d[0]*(1.1+(0.8*r1_79)))*S_45))+(((e_48[0]*r2_80)*0.9)*S_45))+((f_44.u[0]*1.6)*S_45))+((W_39[0]*(0.4+t_78))*0.9)),(((((f_44.p[1]+((f_44.d[1]*(1.1+(0.8*r1_79)))*S_45))+(((e_48[1]*r2_80)*0.9)*S_45))+((f_44.u[1]*1.6)*S_45))+(((5.5*(1.0-Math.max(0.0,q_38)))*t_78)*(0.5+(0.5*S_45))))+((W_39[1]*(0.4+t_78))*0.9)),((((f_44.p[2]+((f_44.d[2]*(1.1+(0.8*r1_79)))*S_45))+(((e_48[2]*r2_80)*0.9)*S_45))+((f_44.u[2]*1.6)*S_45))+((W_39[2]*(0.4+t_78))*0.9))};
pt(p_82,((0.25-(0.13*t_78))*(0.6+(0.4*S_45))),cc_65.f((0.1+(0.6*t_78))),op_81);
}
}
}
}
}
@Override protected boolean grao(Grao g_83){
final double[] vr_84=new double[]{(g_83.v[0]-vel[0]),(g_83.v[1]-vel[1]),(g_83.v[2]-vel[2])};
final double s_85=(((vr_84[0]*x_r[0])+(vr_84[1]*x_r[1]))+(vr_84[2]*x_r[2]));
final double w_86=(((vr_84[0]*x_u[0])+(vr_84[1]*x_u[1]))+(vr_84[2]*x_u[2]));
final double m_87=hip(s_85,w_86);
final double R_88=Math.min(2.6,(m_87*0.0055));
if((R_88>0.75)){
{
final double[] ex_89=new double[]{(((x_r[0]*s_85)+(x_u[0]*w_86))/m_87),(((x_r[1]*s_85)+(x_u[1]*w_86))/m_87),(((x_r[2]*s_85)+(x_u[2]*w_86))/m_87)};
final double[] ey_90=new double[]{((((-x_r[0])*w_86)+(x_u[0]*s_85))/m_87),((((-x_r[1])*w_86)+(x_u[1]*s_85))/m_87),((((-x_r[2])*w_86)+(x_u[2]*s_85))/m_87)};
quad(x_p,new double[]{(ex_89[0]*R_88),(ex_89[1]*R_88),(ex_89[2]*R_88)},new double[]{((ey_90[0]*x_h)*0.75),((ey_90[1]*x_h)*0.75),((ey_90[2]*x_h)*0.75)},x_c,Math.min(1.0,(x_op*1.15)));
pt(new double[]{(x_p[0]-((ex_89[0]*R_88)*0.8)),(x_p[1]-((ex_89[1]*R_88)*0.8)),(x_p[2]-((ex_89[2]*R_88)*0.8))},(x_h*0.6),K10,x_op);
return true;
}
}
final double gira_91=((g_83.s*6.283)+((x_t*(g_83.s-0.5))*5.0));
final F2 caco_92=(double[] q_93,double z_94,double an_95)->{
if(!(g_83.e)){
{
quad(q_93,new double[]{(x_r[0]*z_94),(x_r[1]*z_94),(x_r[2]*z_94)},new double[]{(x_u[0]*z_94),(x_u[1]*z_94),(x_u[2]*z_94)},x_c,x_op);
return;
}
}
final double t_96=Math.cos(an_95);
final double t_97=Math.sin(an_95);
final double[] a_98=new double[]{((x_r[0]*t_96)+(x_u[0]*t_97)),((x_r[1]*t_96)+(x_u[1]*t_97)),((x_r[2]*t_96)+(x_u[2]*t_97))};
final double t_99=Math.sin(an_95);
final double t_100=Math.cos(an_95);
final double[] b_101=new double[]{(((-x_r[0])*t_99)+(x_u[0]*t_100)),(((-x_r[1])*t_99)+(x_u[1]*t_100)),(((-x_r[2])*t_99)+(x_u[2]*t_100))};
quad(q_93,new double[]{((a_98[0]*z_94)*1.35),((a_98[1]*z_94)*1.35),((a_98[2]*z_94)*1.35)},new double[]{(((b_101[0]*0.55)+(a_98[0]*0.45))*z_94),(((b_101[1]*0.55)+(a_98[1]*0.45))*z_94),(((b_101[2]*0.55)+(a_98[2]*0.45))*z_94)},x_c,x_op);
};
if((x_t<0.3)){
{
caco_92.f(x_p,(x_h*1.15),gira_91);
if((x_op>0.5)){
pt(x_p,(x_h*0.4),K11,(x_op*0.6));
}
return true;
}
}
final double n_102=(2.0+Math.floor((g_83.s*2.99)));
final double k_103=((x_t-0.3)/0.7);
final double ab_104=(x_h*(0.75+(3.6*k_103)));
{
double i_105=0.0;
for(;(i_105<n_102);i_105++){
{
final double an_106=((gira_91+((i_105/n_102)*6.283))+((((g_83.s*7.0)+i_105)%1.0)*0.9));
final double t_107=Math.cos(an_106);
final double t_108=Math.sin(an_106);
final double[] q_109=new double[]{(x_p[0]+(((x_r[0]*t_107)+(x_u[0]*t_108))*ab_104)),(x_p[1]+(((x_r[1]*t_107)+(x_u[1]*t_108))*ab_104)),(x_p[2]+(((x_r[2]*t_107)+(x_u[2]*t_108))*ab_104))};
caco_92.f(q_109,(x_h*(0.62-(0.1*(i_105%3.0)))),(an_106+((k_103*2.0)*(vdd((i_105%2.0))?1.0:(-1.0)))));
}
}
}
return true;
}
}
