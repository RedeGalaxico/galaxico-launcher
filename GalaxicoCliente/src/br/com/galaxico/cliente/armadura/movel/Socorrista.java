package br.com.galaxico.cliente.armadura.movel;

/** Válvulas, volante, alavanca, guincho, mangueira e vapor do Socorrista dos Dutos. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Socorrista extends Especial{
private static final double[] K0={0.0,1.0};
private static final String[] K1={"right","left"};
private static final double[] K2={96.0,186.0,232.0};
private static final double[] K3={150.0,222.0,250.0};
private double m_g_a=Double.NaN;
private double m_g_va=Double.NaN;
private double m_g_l=Double.NaN;
private double m_g_vl=Double.NaN;
private double m_g_f=Double.NaN;
private double m_alca=Double.NaN;
private double m_chuta=Double.NaN;
private interface F0{double f(double a0);}
private interface F1{double[] f(double a0,double a1,double a2);}
Socorrista(){
super(new Cfg(new String[]{"valvula_right","valvula_left"},new double[][]{{-10.1,-1.3,0.0},{10.1,-1.3,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{244.0,246.0,251.0},{213.0,218.0,230.0},{163.0,171.0,189.0}},new double[][]{{255.0,255.0,255.0},{190.0,232.0,252.0}},
2.2,5.0,120.0,new double[]{0.55,1.1},0.22,new double[]{0.5,1.3},2.6,0.14,new double[]{0.3,0.58},1000,0.0055,3.0,110,
10.0,34,new double[]{2.0,4.4},new double[]{0.5,0.95}));
}
private double forca(double i_14){
final double t_15=(i_14/14.0);
final F0 s_16=(double x_17)->{
x_17=Math.max(0.0,Math.min(1.0,x_17));
return ((x_17*x_17)*(3.0-(2.0*x_17)));
};
return (s_16.f((t_15/0.36))*s_16.f(((1.0-t_15)/0.28)));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.08+(0.08*Math.sin((m_tempo*1.05))))),(0.38*m_corrida)),m_flutua),m_pouso),5.0);
if(Double.isNaN(m_g_a)){
{
m_g_a=0.0;
m_g_va=0.0;
m_g_l=0.0;
m_g_vl=0.0;
m_g_f=0.0;
}
}
final double[] v_2=m_v;
final double acel_3=((m_vf-m_g_f)/Math.max(dt_1,0.0001));
m_g_f=m_vf;
final double alvo_4=(((v_2[0]+Math.max((-34.0),Math.min(34.0,((-acel_3)*1.1))))-(2.2*Math.min(6.0,Math.max(0.0,m_vf))))+Math.min(16.0,(Math.max(0.0,(-m_vy))*0.7)));
m_g_va+=((((alvo_4-m_g_a)*46.0)-(m_g_va*4.2))*dt_1);
m_g_a+=(m_g_va*dt_1);
final double lado_5=((-v_2[2])-(v_2[1]*0.45));
m_g_vl+=((((lado_5-m_g_l)*46.0)-(m_g_vl*4.2))*dt_1);
m_g_l+=(m_g_vl*dt_1);
final double co_6=Math.max(0.0,((v_2[17]+(v_2[0]*0.5))-22.0));
m_alca=ap2(ou(m_alca,0.0),Math.min(26.0,(co_6*0.62)),16.0);
m_chuta=ap2(ou(m_chuta,0.0),Math.min(74.0,(co_6*1.7)),14.0);
}
@Override protected void quadro(){
final double w_7=m_relogio;
final double c_8=m_corrida;
final double f_9=m_flutua;
final double a_10=m_abre;
final double[] v_11=m_v;
poe("volante",new double[]{0.0,0.0,(((170.0*a_10)+((3.0*Math.sin((w_7*0.8)))*(1.0-c_8)))+((5.0*c_8)*Math.sin((w_7*2.2))))},null);
poe("torneira_right",new double[]{0.0,((-82.0)*a_10),0.0},null);
poe("torneira_left",new double[]{0.0,(82.0*a_10),0.0},null);
poe("alavanca",new double[]{(((1.2+(2.5*c_8))+(3.0*f_9))*Math.sin((w_7*2.3))),0.0,(58.0*a_10)},null);
poe("ponteiro_1",new double[]{0.0,0.0,((92.0*a_10)+(((1.5+(4.0*c_8))+(7.0*f_9))*Math.sin((w_7*3.1))))},null);
poe("ponteiro_2",new double[]{0.0,0.0,((74.0*a_10)+(((2.0+(5.0*c_8))+(8.0*f_9))*Math.sin(((w_7*3.7)+1.0))))},null);
poe("guincho",new double[]{(-ou(m_alca,0.0)),0.0,0.0},null);
poe("carretel",new double[]{(((-46.0)*a_10)+(2.5*Math.sin((w_7*0.9)))),0.0,0.0},null);
poe("carretel_tras",new double[]{(40.0*a_10),0.0,0.0},null);
poe("gancho",new double[]{clamp((((ou(m_alca,0.0)+m_g_a)+((2.2*Math.sin((m_tempo*1.75)))*(1.0-c_8)))-ou(m_chuta,0.0)),(-80.0),34.0),0.0,clamp((m_g_l+(1.8*Math.sin((m_tempo*1.1)))),(-26.0),26.0)},null);
final double[] rel_12=qm(qi(deE(pega("armorBody").r)),deE(pega("armorHead").r));
{
double i_13=0.0;
for(;(i_13<15.0);i_13++){
poe(("mangueira_"+n(i_13)),praE(parteQ(rel_12,forca(i_13))),null);
}
}
L_19:for(int i_18=0;i_18<2;i_18++){
final double l_20=K0[i_18];
final String n_21=K1[i_18];
{
final double b_22=(9.0+(l_20*4.0));
final double s_23=(vdd(l_20)?(-1.0):1.0);
final double z_24=(-s_23);
final double ab_25=v_11[(int)((b_22+1.0))];
final double fr_26=v_11[(int)(b_22)];
final double e_27=suave(((ab_25-16.0)/70.0));
final double[] A_28=deE(new double[]{(-fr_26),((-v_11[(int)((b_22+2.0))])*s_23),(ab_25*s_23)});
final double k2_29=(fr_26*mix(0.62,1.0,e_27));
final double[] al_30=deE(new double[]{(-k2_29),(((-v_11[(int)((b_22+2.0))])*s_23)*mix(0.6,1.0,e_27)),((ab_25*s_23)*mix(1.0,0.84,e_27))});
final double[] D_31=qm(qi(A_28),al_30);
final double[] t_32=new double[]{((0.25*z_24)*e_27),(3.8*e_27),0.0};
final double[] c_33=new double[]{(5.0*z_24),2.0,0.0};
final double[] piv_34=new double[]{(8.75*z_24),0.0,0.0};
final double[] alvo_35=new double[]{(9.0*z_24),7.2,0.0};
poe((n_21+"Drape"),praE(D_31),t_32);
final double[] w_36=giraQ(qi(D_31),new double[]{((alvo_35[0]-c_33[0])-t_32[0]),((alvo_35[1]-c_33[1])-t_32[1]),((alvo_35[2]-c_33[2])-t_32[2])});
final double[] pe_37=deE(new double[]{(v_11[0]*0.4),0.0,(17.0*z_24)});
poe(("valvula_"+n_21),praE(parteQ(qm(qi(al_30),pe_37),e_27)),new double[]{(((w_36[0]+c_33[0])-piv_34[0])*e_27),(((w_36[1]+c_33[1])-piv_34[1])*e_27),(((w_36[2]+c_33[2])-piv_34[2])*e_27)});
}
}
}
@Override protected Nasce nasce(Fonte f_38,double i_39){
final double a_40=(sorte()*6.283185307179586);
final double e_41=(0.32*Math.sqrt(sorte()));
final double[] x_42=new double[]{((f_38.d[1]*f_38.u[2])-(f_38.d[2]*f_38.u[1])),((f_38.d[2]*f_38.u[0])-(f_38.d[0]*f_38.u[2])),((f_38.d[0]*f_38.u[1])-(f_38.d[1]*f_38.u[0]))};
final double t_43=Math.sin(a_40);
final double t_44=Math.cos(a_40);
final double[] d_45=new double[]{(f_38.d[0]+(((f_38.u[0]*t_43)+(x_42[0]*t_44))*e_41)),(f_38.d[1]+(((f_38.u[1]*t_43)+(x_42[1]*t_44))*e_41)),(f_38.d[2]+(((f_38.u[2]*t_43)+(x_42[2]*t_44))*e_41))};
final double l_46=hip(d_45[0],d_45[1],d_45[2]);
final double q_47=(1.0+(3.6*sorte()));
return new Nasce(new double[]{(d_45[0]/l_46),(d_45[1]/l_46),(d_45[2]/l_46)},new double[]{((d_45[0]/l_46)*q_47),((d_45[1]/l_46)*q_47),((d_45[2]/l_46)*q_47)});
}
@Override protected void perto(){
final double T_48=m_tempo;
final double c_49=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_50=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double[] W_51=new double[]{0.0,((-5.4)*q_50),((4.6*c_49)*((m_vf<0.0)?(-1.0):1.0))};
final double ab_52=clamp(m_abre,0.0,1.0);
final F0 acaso_66=(double n_67)->{
final double x_68=(Math.sin(((n_67*127.1)+31.7))*43758.5453);
return (x_68-Math.floor(x_68));
};
L_54:for(int i_53=0;i_53<2;i_53++){
final double i_55=i_53;
final Fonte f_56=fonte((int)(i_55));
final double[] x_57=new double[]{((f_56.d[1]*f_56.u[2])-(f_56.d[2]*f_56.u[1])),((f_56.d[2]*f_56.u[0])-(f_56.d[0]*f_56.u[2])),((f_56.d[0]*f_56.u[1])-(f_56.d[1]*f_56.u[0]))};
final double pul_58=(0.5+(0.5*Math.sin(((T_48*2.6)+(i_55*2.1)))));
final double L_59=((6.2*((0.74+(0.16*pul_58))+(0.3*ab_52)))*(1.0-(0.22*Math.max(c_49,Math.abs(q_50)))));
final F1 em_74=(double t_75,double a_76,double e_77)->{
final double t_78=Math.sin(a_76);
final double t_79=Math.cos(a_76);
return new double[]{(((f_56.p[0]+((f_56.d[0]*L_59)*t_75))+(((f_56.u[0]*t_78)+(x_57[0]*t_79))*e_77))+((W_51[0]*t_75)*t_75)),((((f_56.p[1]+((f_56.d[1]*L_59)*t_75))+(((f_56.u[1]*t_78)+(x_57[1]*t_79))*e_77))+((W_51[1]*t_75)*t_75))+(((-0.5)*t_75)*t_75)),(((f_56.p[2]+((f_56.d[2]*L_59)*t_75))+(((f_56.u[2]*t_78)+(x_57[2]*t_79))*e_77))+((W_51[2]*t_75)*t_75))};
};
{
double n_60=0.0;
for(;(n_60<22.0);n_60++){
{
final double z_61=((T_48*1.05)+(n_60/22.0));
final double cyc_62=Math.floor(z_61);
final double s_63=(z_61-cyc_62);
final double k_64=(((n_60*7.3)+(cyc_62*3.1))+(i_55*50.0));
final double t_65=Math.pow(s_63,0.8);
final double a_69=(acaso_66.f(k_64)*6.283185307179586);
final double e_70=((1.5*(0.06+(0.94*Math.pow(t_65,1.35))))*(0.25+(0.75*acaso_66.f((k_64+1.0)))));
final double h_71=(0.2+((0.85+(0.35*acaso_66.f((k_64+2.0))))*Math.pow(t_65,0.85)));
final double op_72=((((0.27-(0.1*t_65))*Math.min(1.0,((1.0-s_63)*2.8)))*Math.min(1.0,((s_63*18.0)+0.25)))*((0.72+(0.28*pul_58))+(0.25*ab_52)));
final double b_73=mix(240.0,196.0,(acaso_66.f((k_64+3.0))*(0.35+(0.65*t_65))));
pt(em_74.f(t_65,a_69,e_70),h_71,new double[]{b_73,(b_73+1.0),Math.min(255.0,(b_73+7.0))},op_72);
}
}
}
{
double n_80=0.0;
for(;(n_80<13.0);n_80++){
{
final double z_81=(((T_48*0.55)+(n_80/13.0))+(acaso_66.f((n_80+(i_55*20.0)))*0.3));
final double cyc_82=Math.floor(z_81);
final double s_83=(z_81-cyc_82);
final double k_84=(((n_80*3.7)+(cyc_82*5.9))+(i_55*31.0));
final double t_85=(0.42+(0.72*s_83));
final double a_86=(acaso_66.f(k_84)*6.283185307179586);
final double e_87=((1.5*(0.95+(0.95*acaso_66.f((k_84+1.0)))))*(0.6+(0.5*s_83)));
final double[] p_88=em_74.f(t_85,a_86,e_87);
p_88[1]+=((1.5*s_83)*s_83);
final double h_89=(0.17*(0.75+(0.6*acaso_66.f((k_84+2.0)))));
final double op_90=(Math.min(1.0,(s_83*8.0))*Math.min(1.0,((1.0-s_83)*4.0)));
pt(p_88,h_89,K2,(op_90*0.95));
pt(new double[]{p_88[0],(p_88[1]-(h_89*0.35)),p_88[2]},(h_89*0.5),K3,op_90);
}
}
}
}
}
@Override protected boolean grao(Grao g_91){
if((g_91.s<0.4)){
{
final double q_92=g_91.t;
final double y_93=(x_p[1]+((34.0*q_92)*q_92));
final double ch_94=(24.4+(alt/0.05859375));
if((y_93>ch_94)){
return true;
}
final double k_95=(Math.min(1.0,(g_91.t*12.0))*Math.min(1.0,((1.0-x_t)*4.0)));
final double h_96=(0.13+(0.12*(g_91.s/0.4)));
pt(new double[]{x_p[0],y_93,x_p[2]},h_96,K2,(k_95*0.95));
pt(new double[]{x_p[0],(y_93-(h_96*0.35)),x_p[2]},(h_96*0.5),K3,k_95);
return true;
}
}
final double h_97=(g_91.r*(1.0+(1.9*x_t)));
final double b_98=mix(244.0,200.0,((x_t*0.8)+((g_91.s-0.4)*0.3)));
final double perto_99=((((Math.abs(x_p[0])<6.5)&&(x_p[1]>(-11.0)))&&(Math.abs(x_p[2])<8.0))?0.4:1.0);
final double k_100=(((0.25*perto_99)*Math.min(1.0,(g_91.t*10.0)))*Math.pow((1.0-x_t),0.9));
pt(new double[]{x_p[0],(x_p[1]-(1.6*x_t)),x_p[2]},h_97,new double[]{b_98,(b_98+2.0),Math.min(255.0,(b_98+8.0))},k_100);
pt(new double[]{(x_p[0]+((h_97*0.45)*(((g_91.s*4.0)%1.0)-0.5))),((x_p[1]-(1.6*x_t))-(h_97*0.4)),(x_p[2]+(h_97*0.3))},(h_97*0.62),new double[]{b_98,(b_98+2.0),Math.min(255.0,(b_98+8.0))},(k_100*0.8));
return true;
}
}
