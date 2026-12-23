package br.com.galaxico.cliente.armadura.movel;

/** Farol, refletores, carretel, boia e luz do Faroleiro de Nalu. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Faroleiro extends Especial{
private static final double[] K0={0.0,1.0};
private static final String[] K1={"right","left"};
private static final double[] K2={255.0,226.0,160.0};
private static final double[] K3={255.0,190.0,96.0};
private static final double[] K4={255.0,214.0,120.0};
private static final double[] K5={255.0,176.0,70.0};
private static final double[] K6={255.0,220.0,134.0};
private static final double[] K7={242.0,170.0,64.0};
private static final double[] K8={255.0,226.0,150.0};
private static final double[] K9={255.0,168.0,60.0};
private static final double[] K10={1.6,-10.3,-2.35};
private static final double[] K11={-1.0,1.0};
private static final double[] K12={255.0,206.0,120.0};
private static final double[] K13={255.0,226.0,170.0};
private static final double[] K14={255.0,186.0,80.0};
private static final double[] K15={255.0,232.0,170.0};
private static final double[] K16={255.0,206.0,110.0};
private static final double[] K17={244.0,170.0,62.0};
private static final double[] K18={255.0,234.0,176.0};
private static final double[] K19={255.0,212.0,116.0};
private static final double[] K20={255.0,170.0,64.0};
private double m_lente=Double.NaN;
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double[] f(double[] a0,double[] a1,double a2);}
private interface F1{void f(double[] a0,double a1,double a2);}
private interface F2{void f(F4 a0,double a1,double a2,double a3);}
private interface F3{void f(F5 a0,double a1,double a2,double a3);}
private interface F4{double[] f(double a0,double a1,double a2);}
private interface F5{double[] f(double a0);}
Faroleiro(){
super(new Cfg(new String[]{"farolete_right","farolete_left"},new double[][]{{-10.05,-2.55,0.0},{10.05,-2.55,0.0}},new double[][]{{-0.848,0.53,0.0},{0.848,0.53,0.0}},new double[][]{{255.0,238.0,192.0},{255.0,198.0,90.0},{199.0,122.0,34.0}},new double[][]{{255.0,250.0,226.0},{255.0,226.0,160.0}},
3.0,5.0,110.0,new double[]{0.7,1.5},0.16,new double[]{0.3,0.9},2.6,-0.12,new double[]{0.12,0.27},7,0.0055,4.0,120,
10.0,30,new double[]{2.4,4.6},new double[]{0.5,0.9}));
}
private double acaso(double k_74){
final double s_75=(Math.sin(((k_74*127.1)+11.7))*43758.5453);
return (s_75-Math.floor(s_75));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(ou(m_manual,0.0),(0.22*m_corrida)),(0.4*m_flutua)),5.0);
m_lente=((ou(m_lente,0.0)+((((60.0+(60.0*m_flutua))+(60.0*m_corrida))+(430.0*ou(m_manual,0.0)))*dt_1))%360.0);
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
final double c_3=m_corrida;
final double f_4=m_flutua;
final double[] v_5=m_v;
final double a_6=clamp(ou(m_manual,0.0),0.0,1.0);
final double q_7=suave(a_6);
final double[] rel_8=qm(qi(deE(pega("armorBody").r)),deE(pega("armorHead").r));
{
double i_9=0.0;
for(;(i_9<8.0);i_9++){
poe(("respiro_"+n(i_9)),praE(parteQ(rel_8,suave((1.0-((i_9+0.5)/8.0))))),null);
}
}
poe("lente",new double[]{0.0,ou(m_lente,0.0),0.0},null);
poe("carretel",new double[]{((((-400.0)*q_7)+(((1.5+(4.0*c_3))*Math.sin((w_2*1.1)))*(1.0-q_7)))-(24.0*f_4)),0.0,0.0},null);
pega("boia").t=new double[]{0.0,(((-1.9)*q_7)-(0.25*f_4)),0.0};
pega("boia").r=new double[]{(pega("boia").r[0]+(2.4*Math.sin((w_2*0.9)))),(pega("boia").r[1]+(3.0*Math.sin((w_2*0.6)))),(pega("boia").r[2]+((1.8+(2.0*q_7))*Math.sin(((w_2*1.1)+1.0))))};
pega("corda").r=new double[]{(pega("corda").r[0]-(1.2*(1.0+Math.sin((w_2*0.8))))),pega("corda").r[1],(pega("corda").r[2]+(2.0*Math.sin(((w_2*0.9)+2.0))))};
L_11:for(int i_10=0;i_10<2;i_10++){
final double l_12=K0[i_10];
final String n_13=K1[i_10];
{
final double b_14=(9.0+(l_12*4.0));
final double s_15=(vdd(l_12)?(-1.0):1.0);
final double z_16=(-s_15);
final double ab_17=v_5[(int)((b_14+1.0))];
final double fr_18=v_5[(int)(b_14)];
final double e_19=suave(((ab_17-16.0)/70.0));
final double[] A_20=deE(new double[]{(-fr_18),((-v_5[(int)((b_14+2.0))])*s_15),(ab_17*s_15)});
final double k2_21=(fr_18*mix(0.3,1.0,e_19));
final double[] al_22=deE(new double[]{(-k2_21),(((-v_5[(int)((b_14+2.0))])*s_15)*mix(0.6,1.0,e_19)),((ab_17*s_15)*mix(1.0,0.7,e_19))});
final double[] D_23=qm(qi(A_20),al_22);
final double[] t_24=new double[]{((1.2*z_16)*e_19),(5.8*e_19),0.0};
poe((n_13+"Drape"),praE(D_23),t_24);
final double[] pe_25=deE(new double[]{(v_5[0]*0.4),0.0,((12.0+((-45.0)*e_19))*z_16)});
poe(("refletor_"+n_13),praE(parteQ(qm(qi(al_22),pe_25),e_19)),null);
poe(("farolete_"+n_13),new double[]{0.0,(z_16*((2.5*Math.sin(((m_tempo*1.0472)+l_12)))+((q_7*46.0)*Math.sin((m_tempo*4.2))))),(z_16*((((-7.0)*q_7)*(0.5+(0.5*Math.sin((m_tempo*2.1)))))+(1.2*Math.sin((m_tempo*2.0944)))))},null);
}
}
}
@Override protected Nasce nasce(Fonte f_26,double i_27){
final double a_28=(sorte()*6.283185307179586);
final double e_29=(0.36*Math.sqrt(sorte()));
final double[] x_30=new double[]{((f_26.d[1]*f_26.u[2])-(f_26.d[2]*f_26.u[1])),((f_26.d[2]*f_26.u[0])-(f_26.d[0]*f_26.u[2])),((f_26.d[0]*f_26.u[1])-(f_26.d[1]*f_26.u[0]))};
final double t_31=Math.sin(a_28);
final double t_32=Math.cos(a_28);
final double[] d_33=new double[]{(f_26.d[0]+(((f_26.u[0]*t_31)+(x_30[0]*t_32))*e_29)),(f_26.d[1]+(((f_26.u[1]*t_31)+(x_30[1]*t_32))*e_29)),(f_26.d[2]+(((f_26.u[2]*t_31)+(x_30[2]*t_32))*e_29))};
final double l_34=hip(d_33[0],d_33[1],d_33[2]);
final double q_35=(1.4+(5.2*sorte()));
return new Nasce(new double[]{(d_33[0]/l_34),(d_33[1]/l_34),(d_33[2]/l_34)},new double[]{((d_33[0]/l_34)*q_35),((d_33[1]/l_34)*q_35),((d_33[2]/l_34)*q_35)});
}
@Override protected void perto(){
final double[] r_36=x_r;
final double[] u_37=x_u;
final double[] d_38=x_d;
final double T_39=m_tempo;
final double c_40=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_41=clamp(((-m_vy)/16.0),(-0.3),1.0);
final double ab_42=clamp(ou(m_manual,0.0),0.0,1.0);
final F0 mist_80=(double[] a_81,double[] b_82,double t_83)->{
return new double[]{(a_81[0]+((b_82[0]-a_81[0])*t_83)),(a_81[1]+((b_82[1]-a_81[1])*t_83)),(a_81[2]+((b_82[2]-a_81[2])*t_83))};
};
final F1 disco_96=(double[] p_97,double R_98,double n_99)->{
{
double k_100=1.0;
for(;(k_100<=n_99);k_100++){
{
final double h_101=((R_98*Math.pow((k_100/n_99),0.85))*0.8);
final double[] c_102=mist_80.f(K8,K9,(k_100/n_99));
{
double g_103=0.0;
for(;(g_103<3.0);g_103++){
{
final double a_104=(((g_103*30.0)+(k_100*11.0))*0.017453292519943295);
final double t_105=Math.cos(a_104);
final double t_106=Math.sin(a_104);
final double t_107=Math.cos(a_104);
final double t_108=Math.sin(a_104);
quad(p_97,new double[]{(((r_36[0]*t_105)+(u_37[0]*t_106))*h_101),(((r_36[1]*t_105)+(u_37[1]*t_106))*h_101),(((r_36[2]*t_105)+(u_37[2]*t_106))*h_101)},new double[]{(((u_37[0]*t_107)-(r_36[0]*t_108))*h_101),(((u_37[1]*t_107)-(r_36[1]*t_108))*h_101),(((u_37[2]*t_107)-(r_36[2]*t_108))*h_101)},c_102,0.0415);
}
}
}
}
}
}
};
final F2 facho_51=(F4 em_52,double h0_53,double h1_54,double op_55)->{
final double[] a_62=em_52.f(0.0,0.0,0.0);
final double[] b_63=em_52.f(1.0,0.0,0.0);
final double[] e_64=new double[]{(b_63[0]-a_62[0]),(b_63[1]-a_62[1]),(b_63[2]-a_62[2])};
final double s_65=(((e_64[0]*r_36[0])+(e_64[1]*r_36[1]))+(e_64[2]*r_36[2]));
final double w_66=(((e_64[0]*u_37[0])+(e_64[1]*u_37[1]))+(e_64[2]*u_37[2]));
final double m_67=ou(hip(s_65,w_66),1.0);
final double[] pr_68=new double[]{((((-r_36[0])*w_66)+(u_37[0]*s_65))/m_67),((((-r_36[1])*w_66)+(u_37[1]*s_65))/m_67),((((-r_36[2])*w_66)+(u_37[2]*s_65))/m_67)};
{
double n_69=0.0;
for(;(n_69<19.0);n_69++){
{
final double v_70=((((n_69+0.5)/19.0)*2.0)-1.0);
final double c_71=(1.0-(v_70*v_70));
final double q_72=Math.max(1.0,Math.floor((7.0*c_71)+.5));
{
double k_73=0.0;
for(;(k_73<q_72);k_73++){
{
final double t_76=Math.min(1.0,((((k_73+0.35)+(0.65*acaso(((n_69*7.0)+k_73))))/7.0)*(0.75+(0.35*c_71))));
final double[] x_77=em_52.f(t_76,0.0,0.0);
final double[] A_78=new double[]{(a_62[0]+((pr_68[0]*v_70)*h0_53)),(a_62[1]+((pr_68[1]*v_70)*h0_53)),(a_62[2]+((pr_68[2]*v_70)*h0_53))};
final double[] B_79=new double[]{(x_77[0]+((pr_68[0]*v_70)*(h0_53+((h1_54-h0_53)*t_76)))),(x_77[1]+((pr_68[1]*v_70)*(h0_53+((h1_54-h0_53)*t_76)))),(x_77[2]+((pr_68[2]*v_70)*(h0_53+((h1_54-h0_53)*t_76))))};
quad(new double[]{((A_78[0]+B_79[0])/2.0),((A_78[1]+B_79[1])/2.0),((A_78[2]+B_79[2])/2.0)},new double[]{((B_79[0]-A_78[0])/2.0),((B_79[1]-A_78[1])/2.0),((B_79[2]-A_78[2])/2.0)},new double[]{(((pr_68[0]*h1_54)/19.0)*(0.35+(0.65*t_76))),(((pr_68[1]*h1_54)/19.0)*(0.35+(0.65*t_76))),(((pr_68[2]*h1_54)/19.0)*(0.35+(0.65*t_76)))},mist_80.f(K2,K3,t_76),op_55);
}
}
}
}
}
}
};
final F3 facho_118=(F5 em_119,double h0_120,double h1_121,double op_122)->{
final double[] a_125=em_119.f(0.0);
final double[] b_126=em_119.f(1.0);
final double[] e_127=new double[]{(b_126[0]-a_125[0]),(b_126[1]-a_125[1]),(b_126[2]-a_125[2])};
final double s_128=(((e_127[0]*r_36[0])+(e_127[1]*r_36[1]))+(e_127[2]*r_36[2]));
final double w_129=(((e_127[0]*u_37[0])+(e_127[1]*u_37[1]))+(e_127[2]*u_37[2]));
final double m_130=ou(hip(s_128,w_129),1.0);
final double[] pr_131=new double[]{((((-r_36[0])*w_129)+(u_37[0]*s_128))/m_130),((((-r_36[1])*w_129)+(u_37[1]*s_128))/m_130),((((-r_36[2])*w_129)+(u_37[2]*s_128))/m_130)};
{
double n_132=0.0;
for(;(n_132<19.0);n_132++){
{
final double v_133=((((n_132+0.5)/19.0)*2.0)-1.0);
final double c_134=(1.0-(v_133*v_133));
final double q_135=Math.max(1.0,Math.floor((7.0*c_134)+.5));
{
double k_136=0.0;
for(;(k_136<q_135);k_136++){
{
final double t_137=Math.min(1.0,((((k_136+0.35)+(0.65*acaso(((n_132*7.0)+k_136))))/7.0)*(0.75+(0.35*c_134))));
final double[] x_138=em_119.f(t_137);
final double[] A_139=new double[]{(a_125[0]+((pr_131[0]*v_133)*h0_120)),(a_125[1]+((pr_131[1]*v_133)*h0_120)),(a_125[2]+((pr_131[2]*v_133)*h0_120))};
final double[] B_140=new double[]{(x_138[0]+((pr_131[0]*v_133)*(h0_120+((h1_121-h0_120)*t_137)))),(x_138[1]+((pr_131[1]*v_133)*(h0_120+((h1_121-h0_120)*t_137)))),(x_138[2]+((pr_131[2]*v_133)*(h0_120+((h1_121-h0_120)*t_137))))};
quad(new double[]{((A_139[0]+B_140[0])/2.0),((A_139[1]+B_140[1])/2.0),((A_139[2]+B_140[2])/2.0)},new double[]{((B_140[0]-A_139[0])/2.0),((B_140[1]-A_139[1])/2.0),((B_140[2]-A_139[2])/2.0)},new double[]{(((pr_131[0]*h1_121)/19.0)*(0.35+(0.65*t_137))),(((pr_131[1]*h1_121)/19.0)*(0.35+(0.65*t_137))),(((pr_131[2]*h1_121)/19.0)*(0.35+(0.65*t_137)))},mist_80.f(K2,K3,t_137),op_122);
}
}
}
}
}
}
};
L_44:for(int i_43=0;i_43<2;i_43++){
final double i_45=i_43;
final Fonte f_46=fonte((int)(i_45));
final double L_47=(7.6*(1.0+(0.12*ab_42)));
final double[] x_48=new double[]{((f_46.d[1]*f_46.u[2])-(f_46.d[2]*f_46.u[1])),((f_46.d[2]*f_46.u[0])-(f_46.d[0]*f_46.u[2])),((f_46.d[0]*f_46.u[1])-(f_46.d[1]*f_46.u[0]))};
final double pul_49=(0.94+(0.06*Math.sin(((T_39*2.0944)+(i_45*2.0)))));
final double forca_50=((0.055*pul_49)*(1.0+(0.3*ab_42)));
final F4 em_56=(double t_57,double a_58,double e_59)->{
final double t_60=Math.sin(a_58);
final double t_61=Math.cos(a_58);
return new double[]{((f_46.p[0]+((f_46.d[0]*L_47)*t_57))+(((f_46.u[0]*t_60)+(x_48[0]*t_61))*e_59)),(((f_46.p[1]+((f_46.d[1]*L_47)*t_57))+(((f_46.u[1]*t_60)+(x_48[1]*t_61))*e_59))+((((-2.4)*Math.max(0.0,q_41))*t_57)*t_57)),(((f_46.p[2]+((f_46.d[2]*L_47)*t_57))+(((f_46.u[2]*t_60)+(x_48[2]*t_61))*e_59))+(((2.2*c_40)*t_57)*t_57))};
};
facho_51.f(em_56,0.7,(0.7+((L_47*0.3838640350354158)*1.15)),forca_50);
{
double n_84=0.0;
for(;(n_84<44.0);n_84++){
{
final double z0_85=((T_39*(0.07+(0.07*acaso((n_84+3.0)))))+acaso((n_84+(i_45*50.0))));
final double cy_86=Math.floor(z0_85);
final double t_87=(z0_85-cy_86);
double k_88=((n_84+(i_45*50.0))+(cy_86*7.0));
final double s_89=(0.12+(0.98*Math.sqrt(acaso((k_88+0.2)))));
final double a_90=((acaso((k_88+0.4))*6.283185307179586)+(0.4*Math.sin(((T_39*0.5)+n_84))));
final double e_91=(((0.4+((s_89*L_47)*0.3838640350354158))*Math.sqrt(acaso((k_88+0.6))))*1.02);
final double[] p_92=em_56.f(s_89,a_90,e_91);
p_92[1]+=((0.9*t_87)+(0.18*Math.sin(((T_39*0.9)+n_84))));
final double pis_93=(0.55+(0.45*Math.sin(((T_39*(2.2+(2.4*acaso(n_84))))+(n_84*2.1)))));
final double op_94=((Math.min(1.0,(t_87*6.0))*Math.min(1.0,((1.0-t_87)*4.0)))*(1.0-(0.35*s_89)));
final double h_95=(0.04+(0.05*acaso((k_88+0.9))));
if(((n_84%11.0)==0.0)){
estrela(p_92,(h_95*1.8),K4,(op_94*pis_93));
}
else{
{
pt(p_92,(h_95*2.1),K5,((op_94*pis_93)*0.22));
pt(p_92,h_95,((acaso((k_88+0.7))>0.4)?K6:K7),(op_94*(0.35+(0.6*pis_93))));
}
}
}
}
}
disco_96.f(new double[]{(f_46.p[0]+(d_38[0]*0.3)),(f_46.p[1]+(d_38[1]*0.3)),(f_46.p[2]+(d_38[2]*0.3))},1.5,4.0);
}
final double[] m_109=matriz("lente");
final double[] p_110=ap(m_109,K10);
final double[] sai_111=new double[]{(p_110[0]+(d_38[0]*2.9)),(p_110[1]+(d_38[1]*2.9)),(p_110[2]+(d_38[2]*2.9))};
disco_96.f(sai_111,(2.6+(1.4*ab_42)),Math.floor((2.0+(5.0*ab_42))+.5));
if((ab_42>0.03)){
L_113:for(int i_112=0;i_112<2;i_112++){
final double s_114=K11[i_112];
{
final double[] D_115=vet(m_109,new double[]{0.0,0.0,s_114});
final double[] A_116=new double[]{(p_110[0]+(D_115[0]*2.3)),(p_110[1]+(D_115[1]*2.3)),(p_110[2]+(D_115[2]*2.3))};
final double mm_117=hip((((D_115[0]*r_36[0])+(D_115[1]*r_36[1]))+(D_115[2]*r_36[2])),(((D_115[0]*u_37[0])+(D_115[1]*u_37[1]))+(D_115[2]*u_37[2])));
final F5 f_123=(double t_124)->{
return new double[]{(A_116[0]+((D_115[0]*7.0)*t_124)),(A_116[1]+((D_115[1]*7.0)*t_124)),(A_116[2]+((D_115[2]*7.0)*t_124))};
};
facho_118.f(f_123,0.6,2.5,((0.075*ab_42)*Math.min(1.0,(mm_117*1.6))));
}
}
}
}
@Override protected boolean grao(Grao g_141){
final double T_142=g_141.t;
final boolean estouro_143=(((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-T_142)-m_tPouso))<0.03))&&(g_141.vida<0.96))&&((hip(g_141.v[0],g_141.v[2])*Math.exp((2.6*T_142)))>24.0));
if(estouro_143){
{
final double a_144=Math.atan2(g_141.v[2],g_141.v[0]);
final double k_145=(1.0-Math.pow((1.0-x_t),2.2));
final double chao_146=(24.25+(alt/0.05859375));
final double R_147=(3.2+((9.0+(5.0*g_141.s))*k_145));
final double y_148=(chao_146-((((1.2+(5.2*((g_141.s*7.0)%1.0)))*4.0)*x_t)*(1.0-x_t)));
final double o_149=(Math.min(1.0,(T_142*18.0))*Math.pow((1.0-x_t),0.7));
final double[] P_150=new double[]{(Math.cos(a_144)*R_147),y_148,(Math.sin(a_144)*R_147)};
final double R2_151=(3.0+(11.0*k_145));
final double[] q_152=new double[]{(Math.cos(a_144)*R2_151),(chao_146-0.05),(Math.sin(a_144)*R2_151)};
final double l_153=(((R2_151*6.283185307179586)/60.0)*0.75);
quad(q_152,new double[]{((-Math.sin(a_144))*l_153),0.0,(Math.cos(a_144)*l_153)},new double[]{(Math.cos(a_144)*0.42),0.0,(Math.sin(a_144)*0.42)},K12,(0.5*o_149));
quad(q_152,new double[]{((-Math.sin(a_144))*l_153),0.0,(Math.cos(a_144)*l_153)},new double[]{0.0,((0.38*(1.0-x_t))+0.1),0.0},K13,(0.4*o_149));
pt(P_150,(0.3*(1.0-(0.4*x_t))),K14,(0.3*o_149));
pt(P_150,0.16,K15,o_149);
return true;
}
}
final double pis_154=(0.7+(0.3*Math.sin(((T_142*9.0)+(g_141.s*50.0)))));
final double o_155=(Math.min(1.0,(T_142*8.0))*Math.pow((1.0-x_t),0.8));
if(g_141.e){
{
estrela(x_p,(x_h*1.7),K16,(o_155*pis_154));
return true;
}
}
final double[] co_156=((g_141.s<0.5)?K19:((g_141.s<0.8)?K17:K18));
pt(x_p,(x_h*2.2),K20,(o_155*0.2));
pt(x_p,(x_h*0.85),co_156,(o_155*pis_154));
return true;
}
}
