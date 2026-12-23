package br.com.galaxico.cliente.armadura.movel;

/** Grade da fornalha, volante, porta da caldeira, tenaz e partículas do Mestre do Alto-Forno. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class AltoForno extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final double[] K3={255.0,120.0,30.0};
private static final double[] K4={255.0,170.0,50.0};
private static final double[] K5={255.0,110.0,20.0};
private static final double[] K6={255.0,104.0,20.0};
private double m_gira=Double.NaN;
private double[] m_tz;
private interface F0{double f(double a0,double a1);}
private interface F1{double[] f(double a0,double a1,double a2);}
private interface F2{void f(double[] a0,double a1,double a2,double[] a3,double a4);}
private interface F3{void f(double[] a0,double a1,double a2,double a3,double[] a4,double a5);}
AltoForno(){
super(new Cfg(new String[]{"armorBody","armorBody"},new double[][]{{-4.75,-2.0,6.0},{4.75,-2.0,6.0}},new double[][]{{0.0,-1.0,0.0},{0.0,-1.0,0.0}},new double[][]{{255.0,211.0,74.0},{255.0,122.0,24.0},{122.0,28.0,10.0}},new double[][]{{255.0,238.0,178.0},{255.0,220.0,130.0}},
3.0,4.5,150.0,new double[]{0.6,1.25},0.16,new double[]{0.35,0.95},2.6,0.34,new double[]{0.15,0.34},1000,0.0055,3.0,110,
10.0,32,new double[]{2.2,4.8},new double[]{0.5,0.95}));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.05+(0.05*Math.sin((m_tempo*1.05))))),(0.32*m_corrida)),(0.85*m_flutua)),5.0);
m_gira=(ou(m_gira,0.0)+((dt_1*260.0)*Math.max(0.0,(m_abre-0.12))));
final double alvo_2=((((-m_v[0])*0.6)-(m_descida*24.0))+((3.0*m_corrida)*Math.sin(((m_fase*3.141592653589793)*4.0))));
final double lado_3=(((-m_v[1])*0.5)+((5.0*m_corrida)*Math.sin(((m_fase*3.141592653589793)*2.0))));
m_tz=(m_tz!=null?m_tz:new double[]{0.0,0.0,0.0,0.0});
{
double k_4=0.0;
for(;(k_4<2.0);k_4++){
{
final double h_5=(dt_1/2.0);
m_tz[1]+=((((alvo_2-m_tz[0])*70.0)-(m_tz[1]*5.0))*h_5);
m_tz[0]=clamp((m_tz[0]+(m_tz[1]*h_5)),(-60.0),8.0);
m_tz[3]+=((((lado_3-m_tz[2])*70.0)-(m_tz[3]*5.0))*h_5);
m_tz[2]=clamp((m_tz[2]+(m_tz[3]*h_5)),(-22.0),22.0);
}
}
}
}
@Override protected void quadro(){
final double a_6=m_abre;
final double q_7=clamp(((a_6-0.1)/0.9),0.0,1.0);
final double w_8=m_relogio;
final double t_9=m_tempo;
poe("grade_a",new double[]{0.0,0.0,0.0},new double[]{0.0,((-0.32)*q_7),((-0.1)*q_7)});
poe("grade_b",new double[]{0.0,0.0,0.0},new double[]{0.0,(0.72*q_7),((-0.1)*q_7)});
poe("grade_c",new double[]{0.0,0.0,0.0},new double[]{0.0,(0.42*q_7),((-0.1)*q_7)});
poe("arco_d",new double[]{0.0,0.0,0.0},new double[]{((-0.32)*q_7),0.0,((-0.34)*q_7)});
poe("arco_e",new double[]{0.0,0.0,0.0},new double[]{(0.32*q_7),0.0,((-0.34)*q_7)});
poe("brasas",new double[]{0.0,0.0,0.0},new double[]{0.0,(0.03*Math.sin((t_9*2.1))),(((-0.07)-(0.07*Math.sin(((t_9*1.05)*2.0))))-(0.5*q_7))});
poe("volante",new double[]{0.0,0.0,((8.0*Math.sin((t_9*1.05)))+m_gira)},null);
poe("porta",new double[]{0.0,(((1.2+(1.2*Math.sin((t_9*1.05))))+(34.0*q_7))+((1.5*m_corrida)*Math.sin((w_8*2.0)))),0.0},null);
final double s_10=Math.min(pega("skirt_3").r[0],(pega("skirt_2").r[0]*0.9));
final double x_11=Math.min((m_tz[0]+(2.2*Math.sin((t_9*1.05)))),(s_10+3.0));
final double z_12=(m_tz[2]+(1.6*Math.sin(((t_9*1.05)+0.8))));
poe("argola",new double[]{(x_11*0.7),0.0,(z_12*0.6)},null);
poe("tenaz",new double[]{(x_11*0.3),0.0,(z_12*0.5)},null);
L_14:for(int i_13=0;i_13<2;i_13++){
final double l_15=K0[i_13];
final double s1_16=K1[i_13];
final String n_17=K2[i_13];
{
final double L_18=clamp((m_v[(int)(((9.0+(l_15*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_19=pega(n_17).r;
poe(n_17,new double[]{r_19[0],r_19[1],(r_19[2]-((0.16*L_18)*s1_16))},new double[]{(((-0.006)*L_18)*s1_16),(0.045*L_18),0.0});
}
}
poe("fx_chamine_d",new double[]{0.0,0.0,0.0},null);
poe("fx_chamine_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_20,double i_21){
final double a_22=(sorte()*6.283185307179586);
final double k_23=(0.3*sorte());
final double[] d_24=new double[]{(f_20.d[0]+(Math.cos(a_22)*k_23)),f_20.d[1],(f_20.d[2]+(Math.sin(a_22)*k_23))};
final double l_25=hip(d_24[0],d_24[1],d_24[2]);
final double e_26=(sorte()*0.8);
final double b_27=(sorte()*6.283185307179586);
final double h_28=(sorte()*2.5);
return new Nasce(new double[]{(d_24[0]/l_25),(d_24[1]/l_25),(d_24[2]/l_25)},new double[]{(Math.cos(b_27)*e_26),(-h_28),(Math.sin(b_27)*e_26)});
}
@Override protected void perto(){
final double T_29=m_tempo;
final double c_30=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double v_31=clamp(((-m_vy)/20.0),(-0.4),1.0);
final double A_32=((8.2*(1.0-(0.42*Math.abs(c_30))))*(1.0+(0.75*Math.max(0.0,v_31))));
final F0 sorte_53=(double n_54,double k_55)->{
final double x_56=(Math.sin(((n_54*12.9898)+(k_55*78.233)))*43758.5453);
return (x_56-Math.floor(x_56));
};
L_34:for(int i_33=0;i_33<2;i_33++){
final double i_35=i_33;
final Fonte f_36=fonte((int)(i_35));
final F1 onde_37=(double s_38,double x_39,double z_40)->{
return new double[]{(((f_36.p[0]+((f_36.d[0]*1.2)*s_38))+x_39)+((0.35*Math.sin((((T_29*1.7)+(s_38*5.0))+(i_35*2.0))))*s_38)),(f_36.p[1]-(A_32*s_38)),(((f_36.p[2]+z_40)+((0.5*s_38)*(1.0-Math.abs(c_30))))+((8.5*c_30)*Math.pow(s_38,1.35)))};
};
final F2 giraQ_41=(double[] p_42,double h_43,double a_44,double[] cor_45,double op_46)->{
final double g_47=(Math.cos(a_44)*h_43);
final double k_48=(Math.sin(a_44)*h_43);
quad(p_42,new double[]{((x_r[0]*g_47)+(x_u[0]*k_48)),((x_r[1]*g_47)+(x_u[1]*k_48)),((x_r[2]*g_47)+(x_u[2]*k_48))},new double[]{((x_u[0]*g_47)-(x_r[0]*k_48)),((x_u[1]*g_47)-(x_r[1]*k_48)),((x_u[2]*g_47)-(x_r[2]*k_48))},cor_45,op_46);
};
giraQ_41.f(onde_37.f(0.04,0.0,0.0),0.95,0.0,K3,0.12);
giraQ_41.f(onde_37.f(0.02,0.0,0.0),0.5,0.0,K4,0.28);
{
double n_49=0.0;
for(;(n_49<15.0);n_49++){
{
final double y_50=((((T_29*0.34)*((1.0+(0.5*Math.abs(c_30)))+(0.8*Math.max(0.0,v_31))))+(n_49/15.0))+(i_35*0.43));
final double s_51=(y_50-Math.floor(y_50));
final double k_52=(((Math.floor(y_50)*13.0)+n_49)+(i_35*50.0));
final double h_57=(mix(0.42,1.2,Math.pow(s_51,0.7))*(0.8+(0.4*sorte_53.f(k_52,1.0))));
final double x_58=(((sorte_53.f(k_52,2.0)-0.5)*1.7)*s_51);
final double z_59=(((sorte_53.f(k_52,3.0)-0.5)*1.7)*s_51);
final double op_60=((0.28*Math.min(1.0,(s_51*7.0)))*Math.min(1.0,((1.0-s_51)*2.2)));
final double[] co_61=((s_51<0.22)?new double[]{mix(150.0,58.0,(s_51/0.22)),mix(66.0,48.0,(s_51/0.22)),mix(28.0,48.0,(s_51/0.22))}:new double[]{mix(58.0,40.0,s_51),mix(48.0,37.0,s_51),mix(48.0,42.0,s_51)});
final double[] p_62=onde_37.f(s_51,x_58,z_59);
giraQ_41.f(p_62,h_57,0.0,co_61,op_60);
giraQ_41.f(new double[]{(p_62[0]+((((x_r[0]*(sorte_53.f(k_52,4.0)-0.5))+(x_u[0]*(sorte_53.f(k_52,5.0)-0.5)))*h_57)*1.5)),(p_62[1]+((((x_r[1]*(sorte_53.f(k_52,4.0)-0.5))+(x_u[1]*(sorte_53.f(k_52,5.0)-0.5)))*h_57)*1.5)),(p_62[2]+((((x_r[2]*(sorte_53.f(k_52,4.0)-0.5))+(x_u[2]*(sorte_53.f(k_52,5.0)-0.5)))*h_57)*1.5))},(h_57*0.6),0.0,co_61,(op_60*0.8));
}
}
}
{
double n_63=0.0;
for(;(n_63<9.0);n_63++){
{
final double y_64=((((T_29*0.34)*(1.35+(0.25*(n_63%3.0))))+(n_63*0.618))+(i_35*0.29));
final double s_65=(y_64-Math.floor(y_64));
final double k_66=(((Math.floor(y_64)*17.0)+n_63)+(i_35*90.0));
final double h_67=(mix(0.12,0.27,sorte_53.f(k_66,1.0))*(1.0-(0.35*s_65)));
final double[] p_68=onde_37.f((s_65*(0.75+(0.3*sorte_53.f(k_66,4.0)))),((((sorte_53.f(k_66,2.0)-0.5)*2.6)*s_65)+((sorte_53.f(k_66,6.0)-0.5)*0.8)),(((sorte_53.f(k_66,3.0)-0.5)*2.6)*s_65));
final double op_69=(Math.min(1.0,(s_65*12.0))*Math.min(1.0,((1.0-s_65)*3.5)));
final double a_70=(((sorte_53.f(k_66,5.0)-0.5)*0.25)+((s_65*0.5)*(vdd((n_63%2.0))?1.0:(-1.0))));
final double[] co_71=tom((s_65*0.62));
giraQ_41.f(p_68,(h_67*2.0),a_70,K5,(op_69*0.16));
giraQ_41.f(p_68,h_67,a_70,co_71,op_69);
}
}
}
}
}
@Override protected boolean grao(Grao g_72){
final F3 gira_77=(double[] q_78,double a_79,double b_80,double al_81,double[] co_82,double o_83)->{
final double t_84=Math.cos(al_81);
final double t_85=Math.sin(al_81);
final double t_86=Math.cos(al_81);
final double t_87=Math.sin(al_81);
quad(q_78,new double[]{(((x_r[0]*t_84)+(x_u[0]*t_85))*a_79),(((x_r[1]*t_84)+(x_u[1]*t_85))*a_79),(((x_r[2]*t_84)+(x_u[2]*t_85))*a_79)},new double[]{(((x_u[0]*t_86)-(x_r[0]*t_87))*b_80),(((x_u[1]*t_86)-(x_r[1]*t_87))*b_80),(((x_u[2]*t_86)-(x_r[2]*t_87))*b_80)},co_82,o_83);
};
if((g_72.s<0.45)){
{
final double H_73=((x_h*(3.0+(9.0*x_t)))/(1.0-(0.55*x_t)));
final double[] co_74=new double[]{mix(50.0,128.0,x_t),mix(45.0,122.0,x_t),mix(47.0,124.0,x_t)};
final double o_75=((0.2*Math.min(1.0,(g_72.t*7.0)))*(1.0-x_t));
final double[] q_76=new double[]{(x_p[0]+((0.6*x_t)*Math.sin((g_72.s*90.0)))),(x_p[1]-((3.2*x_t)*x_t)),x_p[2]};
gira_77.f(q_76,H_73,H_73,0.0,co_74,o_75);
gira_77.f(new double[]{(q_76[0]+((H_73*0.5)*((g_72.s*4.0)-1.0))),(q_76[1]-(H_73*0.5)),q_76[2]},(H_73*0.62),(H_73*0.62),0.0,co_74,(o_75*0.75));
return true;
}
}
final double[] q_88=new double[]{(x_p[0]+((0.7*x_t)*Math.sin(((g_72.t*7.0)+(g_72.s*40.0))))),(x_p[1]-((5.0*x_t)*x_t)),x_p[2]};
final double[] vr_89=new double[]{(g_72.v[0]-vel[0]),(g_72.v[1]-vel[1]),(g_72.v[2]-vel[2])};
final double a_90=(((vr_89[0]*x_r[0])+(vr_89[1]*x_r[1]))+(vr_89[2]*x_r[2]));
final double b_91=(((vr_89[0]*x_u[0])+(vr_89[1]*x_u[1]))+(vr_89[2]*x_u[2]));
final double m_92=hip(a_90,b_91);
final double R_93=(Math.min(3.0,((m_92-70.0)*0.0055))*(1.0-x_t));
final double[] co_94=tom(x_t);
if((R_93>(x_h*1.3))){
gira_77.f(new double[]{(q_88[0]-(((((x_r[0]*a_90)+(x_u[0]*b_91))/m_92)*R_93)*0.6)),(q_88[1]-(((((x_r[1]*a_90)+(x_u[1]*b_91))/m_92)*R_93)*0.6)),(q_88[2]-(((((x_r[2]*a_90)+(x_u[2]*b_91))/m_92)*R_93)*0.6))},R_93,(x_h*0.42),Math.atan2(b_91,a_90),co_94,(x_op*0.5));
}
final double al_95=(((g_72.s-0.5)*2.0)+((x_t*3.0)*((g_72.s>0.72)?1.0:(-1.0))));
gira_77.f(q_88,(x_h*1.9),(x_h*1.9),al_95,K6,(x_op*0.15));
gira_77.f(q_88,x_h,x_h,al_95,co_94,x_op);
return true;
}
}
