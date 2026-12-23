package br.com.galaxico.cliente.armadura.movel;

/** Aletas dos ombros, manômetro, arcos da coluna e partículas do Mestre da Caldeira. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Caldeira extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"right","left"};
private static final double[] K3={-1.6,0.0,1.6};
private static final double[] K4={255.0,120.0,30.0};
private static final double[] K5={255.0,110.0,20.0};
private static final double[] K6={255.0,104.0,20.0};
private interface F0{double f(double a0);}
private interface F1{double f(double a0,double a1);}
private interface F2{double[] f(double a0,double a1);}
private interface F3{void f(double[] a0,double a1,double a2,double[] a3,double a4);}
private interface F4{void f(double[] a0,double a1,double a2,double a3,double[] a4,double a5);}
Caldeira(){
super(new Cfg(new String[]{"rightDrape","leftDrape"},new double[][]{{-8.8,-0.6,0.0},{8.8,-0.6,0.0}},new double[][]{{-0.5,-0.866,0.0},{0.5,-0.866,0.0}},new double[][]{{255.0,180.0,74.0},{242.0,112.0,26.0},{74.0,64.0,72.0}},new double[][]{{255.0,232.0,170.0},{255.0,206.0,110.0}},
3.0,4.5,150.0,new double[]{0.65,1.3},0.16,new double[]{0.35,1.0},2.6,0.3,new double[]{0.15,0.32},1000,0.0055,2.2,110,
10.0,34,new double[]{2.4,5.2},new double[]{0.55,1.0}));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.06+(0.06*Math.sin((m_tempo*1.05))))),(0.32*m_corrida)),(0.75*m_flutua)),5.0);
}
@Override protected void quadro(){
final double a_2=clamp(m_abre,0.0,1.0);
final double q_3=clamp(((a_2-0.08)/0.92),0.0,1.0);
final double t_4=m_tempo;
final double w_5=m_relogio;
poe("ponteiro",new double[]{0.0,0.0,((((3.5*Math.sin((t_4*1.05)))+(1.2*Math.sin(((t_4*3.15)+0.6))))+(40.0*q_3))+(q_3*((2.6*Math.sin((t_4*21.0)))+(1.6*Math.sin(((t_4*33.6)+1.0))))))},null);
poe("arco_0",new double[]{0.0,0.0,0.0},new double[]{0.0,((-0.12)*q_3),(0.75*q_3)});
poe("arco_1",new double[]{0.0,0.0,0.0},new double[]{0.0,(0.05*q_3),q_3});
poe("arco_2",new double[]{0.0,0.0,0.0},new double[]{0.0,(0.3*q_3),(0.75*q_3)});
L_7:for(int i_6=0;i_6<2;i_6++){
final double l_8=K0[i_6];
final double s_9=K1[i_6];
final String n_10=K2[i_6];
{
final double L_11=clamp((m_v[(int)(((9.0+(l_8*4.0))+1.0))]-8.0),0.0,130.0);
final double[] r_12=pega((n_10+"Drape")).r;
final F0 tr_14=(double k_15)->{
return ((0.5*Math.sin((((w_5*1.7)+(k_15*1.3))+l_8)))*((0.3+m_corrida)+m_flutua));
};
final double u_13=(1.0-(0.55*clamp((L_11/110.0),0.0,1.0)));
poe((n_10+"Drape"),new double[]{r_12[0],r_12[1],(r_12[2]-((0.8*L_11)*s_9))},new double[]{0.0,(0.011*L_11),0.0});
poe((n_10+"_lam_0"),new double[]{0.0,0.0,(s_9*((((15.0*q_3)*u_13)-(0.09*L_11))+tr_14.f(0.0)))},new double[]{(((-s_9)*0.35)*q_3),((-0.25)*q_3),0.0});
poe((n_10+"_lam_1"),new double[]{0.0,0.0,(s_9*((1.5*q_3)+tr_14.f(1.0)))},new double[]{(((-s_9)*0.45)*q_3),0.0,0.0});
poe((n_10+"_lam_2"),new double[]{0.0,0.0,(s_9*(((-13.0)*q_3)+tr_14.f(2.0)))},new double[]{(((-s_9)*0.4)*q_3),(0.15*q_3),0.0});
poe((n_10+"_brasa"),new double[]{0.0,0.0,((s_9*1.5)*q_3)},new double[]{(((-s_9)*0.75)*q_3),((-0.05)*q_3),0.0});
}
}
poe("fx_ombro_d",new double[]{0.0,0.0,0.0},null);
poe("fx_ombro_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_16,double i_17){
final double a_18=(sorte()*6.283185307179586);
final double k_19=(0.45*sorte());
final double[] d_20=new double[]{(f_16.d[0]+(Math.cos(a_18)*k_19)),((f_16.d[1]*0.6)-0.5),(f_16.d[2]+(Math.sin(a_18)*k_19))};
final double l_21=hip(d_20[0],d_20[1],d_20[2]);
final double h_22=(sorte()*3.0);
return new Nasce(new double[]{(d_20[0]/l_21),(d_20[1]/l_21),(d_20[2]/l_21)},new double[]{(((f_16.d[0]*h_22)*0.8)+((sorte()-0.5)*1.6)),(-h_22),((sorte()-0.5)*3.6)});
}
@Override protected void perto(){
final double T_23=m_tempo;
final double c_24=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double v_25=clamp(((-m_vy)/20.0),(-0.4),1.0);
final double A_26=((7.4*(1.0-(0.4*Math.abs(c_24))))*(1.0+(0.7*Math.max(0.0,v_25))));
final F1 sorte_44=(double n_45,double k_46)->{
final double x_47=(Math.sin(((n_45*12.9898)+(k_46*78.233)))*43758.5453);
return (x_47-Math.floor(x_47));
};
L_28:for(int i_27=0;i_27<2;i_27++){
final double i_29=i_27;
final Fonte f_30=fonte((int)(i_29));
final double l_31=(vdd(i_29)?1.0:(-1.0));
final F2 onde_55=(double s_56,double k_57)->{
final double x_58=(sorte_44.f(k_57,2.0)-0.5);
final double z_59=(sorte_44.f(k_57,3.0)-0.5);
return new double[]{(((f_30.p[0]+((l_31*((-0.3)+((3.6*Math.pow(s_56,0.9))*(0.55+(0.5*sorte_44.f(k_57,7.0))))))*(1.0-(0.35*Math.max(0.0,v_25)))))+(x_58*(1.3+(2.4*s_56))))+((0.3*Math.sin((((T_23*1.6)+(s_56*6.0))+k_57)))*s_56)),((f_30.p[1]+0.4)-(A_26*s_56)),((f_30.p[2]+(z_59*(3.2+(1.6*s_56))))+((8.0*c_24)*Math.pow(s_56,1.35)))};
};
final F3 giraQ_35=(double[] p_36,double h_37,double a_38,double[] cor_39,double op_40)->{
final double g_41=(Math.cos(a_38)*h_37);
final double k_42=(Math.sin(a_38)*h_37);
quad(p_36,new double[]{((x_r[0]*g_41)+(x_u[0]*k_42)),((x_r[1]*g_41)+(x_u[1]*k_42)),((x_r[2]*g_41)+(x_u[2]*k_42))},new double[]{((x_u[0]*g_41)-(x_r[0]*k_42)),((x_u[1]*g_41)-(x_r[1]*k_42)),((x_u[2]*g_41)-(x_r[2]*k_42))},cor_39,op_40);
};
L_33:for(int i_32=0;i_32<3;i_32++){
final double z_34=K3[i_32];
giraQ_35.f(new double[]{(f_30.p[0]+(l_31*0.2)),(f_30.p[1]+0.5),(f_30.p[2]+z_34)},0.8,0.785,K4,0.1);
}
{
double n_43=0.0;
for(;(n_43<24.0);n_43++){
{
final double y_48=(((((T_23*0.3)*((1.0+(0.6*Math.abs(c_24)))+(0.9*Math.max(0.0,v_25))))*(0.8+(0.4*sorte_44.f(n_43,9.0))))+(n_43*0.618))+(i_29*0.43));
final double s_49=(y_48-Math.floor(y_48));
final double k_50=(((Math.floor(y_48)*13.0)+(n_43*7.0))+(i_29*501.0));
final double h_51=(mix(0.11,0.31,Math.pow(sorte_44.f(k_50,1.0),1.6))*(1.1-(0.35*s_49)));
final double op_52=((0.85*Math.min(1.0,(s_49*9.0)))*Math.min(1.0,((1.0-s_49)*2.4)));
final double b_53=mix(34.0,58.0,sorte_44.f(k_50,5.0));
final double a_54=((sorte_44.f(k_50,4.0)*3.0)+((T_23*(1.2+sorte_44.f(k_50,6.0)))*(vdd((n_43%2.0))?1.0:(-1.0))));
giraQ_35.f(onde_55.f(s_49,k_50),h_51,a_54,new double[]{(b_53*1.02),(b_53*0.92),(b_53*1.02)},op_52);
}
}
}
{
double n_60=0.0;
for(;(n_60<13.0);n_60++){
{
final double y_61=(((((T_23*0.3)*(1.25+(0.2*(n_60%3.0))))*((1.0+(0.4*Math.abs(c_24)))+(0.8*Math.max(0.0,v_25))))+(n_60*0.618))+(i_29*0.29));
final double s_62=(y_61-Math.floor(y_61));
final double k_63=(((Math.floor(y_61)*17.0)+(n_60*5.0))+(i_29*903.0));
final double h_64=(mix(0.13,0.27,sorte_44.f(k_63,1.0))*(1.0-(0.3*s_62)));
final double[] p_65=onde_55.f((s_62*0.92),(k_63+77.0));
final double op_66=(Math.min(1.0,(s_62*12.0))*Math.min(1.0,((1.0-s_62)*3.0)));
final double a_67=(0.785+(0.35*Math.sin(((T_23*2.0)+k_63))));
final double[] co_68=tom((s_62*0.45));
giraQ_35.f(p_65,(h_64*2.0),a_67,K5,(op_66*0.17));
giraQ_35.f(p_65,h_64,a_67,co_68,op_66);
}
}
}
}
}
@Override protected boolean grao(Grao g_69){
final F4 gira_74=(double[] q_75,double a_76,double b_77,double al_78,double[] co_79,double o_80)->{
final double t_81=Math.cos(al_78);
final double t_82=Math.sin(al_78);
final double t_83=Math.cos(al_78);
final double t_84=Math.sin(al_78);
quad(q_75,new double[]{(((x_r[0]*t_81)+(x_u[0]*t_82))*a_76),(((x_r[1]*t_81)+(x_u[1]*t_82))*a_76),(((x_r[2]*t_81)+(x_u[2]*t_82))*a_76)},new double[]{(((x_u[0]*t_83)-(x_r[0]*t_84))*b_77),(((x_u[1]*t_83)-(x_r[1]*t_84))*b_77),(((x_u[2]*t_83)-(x_r[2]*t_84))*b_77)},co_79,o_80);
};
final double[] q_70=new double[]{(x_p[0]+((0.8*x_t)*Math.sin(((g_69.t*5.0)+(g_69.s*40.0))))),(x_p[1]-((3.0*x_t)*x_t)),x_p[2]};
final double gira1_71=(((g_69.s-0.5)*6.0)+(g_69.t*((g_69.s>0.5)?3.0:(-3.0))));
if((g_69.r>0.32)){
{
final double H_72=(g_69.r*(2.0+(4.2*Math.sqrt(x_t))));
final double[] co_73=new double[]{mix(58.0,78.0,x_t),mix(50.0,70.0,x_t),mix(56.0,76.0,x_t)};
gira_74.f(q_70,H_72,H_72,(gira1_71*0.3),co_73,((0.13*Math.min(1.0,(g_69.t*9.0)))*(1.0-x_t)));
}
}
if((g_69.s<0.34)){
{
final double b_85=mix(38.0,60.0,(g_69.s*3.0));
gira_74.f(q_70,(x_h*1.05),(x_h*1.05),gira1_71,new double[]{b_85,(b_85*0.9),b_85},(x_op*0.9));
return true;
}
}
final double[] vr_86=new double[]{(g_69.v[0]-vel[0]),(g_69.v[1]-vel[1]),(g_69.v[2]-vel[2])};
final double a_87=(((vr_86[0]*x_r[0])+(vr_86[1]*x_r[1]))+(vr_86[2]*x_r[2]));
final double b_88=(((vr_86[0]*x_u[0])+(vr_86[1]*x_u[1]))+(vr_86[2]*x_u[2]));
final double m_89=hip(a_87,b_88);
final double R_90=(Math.min(2.2,((m_89-70.0)*0.0055))*(1.0-x_t));
final double[] co_91=tom(Math.min(1.0,(x_t*1.35)));
if(((R_90>(x_h*1.3))&&(x_t<0.6))){
gira_74.f(new double[]{(q_70[0]-(((((x_r[0]*a_87)+(x_u[0]*b_88))/m_89)*R_90)*0.6)),(q_70[1]-(((((x_r[1]*a_87)+(x_u[1]*b_88))/m_89)*R_90)*0.6)),(q_70[2]-(((((x_r[2]*a_87)+(x_u[2]*b_88))/m_89)*R_90)*0.6))},R_90,(x_h*0.4),Math.atan2(b_88,a_87),co_91,(x_op*0.45));
}
if((x_t<0.55)){
gira_74.f(q_70,(x_h*1.9),(x_h*1.9),0.785,K6,((x_op*0.16)*(1.0-(x_t/0.55))));
}
gira_74.f(q_70,x_h,x_h,(0.785+((gira1_71*x_t)*0.6)),co_91,x_op);
return true;
}
}
