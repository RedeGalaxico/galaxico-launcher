package br.com.galaxico.cliente.armadura.movel;

/** Anéis das costas, núcleo do peito e órbitas dos braços do Núcleo da Concordância. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Concordancia extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final double[] K3={0.0,0.72,1.5};
private static final double[] K4={150.0,226.0,236.0};
private static final double[] K5={206.0,240.0,242.0};
private double[] m_aneis;
private double m_passada=Double.NaN;
private interface F0{double[] f(double[] a0);}
private interface F1{double[] f(double a0);}
private interface F2{double[] f(double[] a0,double[] a1);}
Concordancia(){
super(new Cfg(new String[]{"rightElbow","leftElbow"},new double[][]{{-7.4,6.0,0.0},{7.4,6.0,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{201.0,247.0,251.0},{99.0,207.0,223.0},{42.0,139.0,166.0}},new double[][]{{240.0,255.0,255.0},{214.0,248.0,252.0}},
1.2,3.0,80.0,new double[]{0.6,1.15},0.2,new double[]{0.25,0.8},3.0,0.05,new double[]{0.24,0.4},3,0.0055,2.4,90,
10.0,16,new double[]{2.6,3.6},new double[]{0.55,0.85}));
}
@Override protected void passo(double dt_1){
if(!(m_aneis!=null)){
{
m_aneis=new double[]{0.0,0.0,0.0};
m_passada=0.0;
}
}
final double tot_2=(ou(m_voltas,0.0)+m_fase);
final double dp_3=clamp((tot_2-m_passada),(-0.2),0.2);
m_passada=tot_2;
m_abre=ap2(m_abre,Math.max(Math.max(ou(m_manual,0.0),(0.22*m_corrida)),m_flutua),5.0);
{
final double ar_5=ou(m_pAr,0.0);
final double gr_6=((((120.0*(1.0-m_pAnda))*(1.0-m_flutua))+(360.0*m_flutua))+(ou(m_manual,0.0)*180.0));
m_aneis[0]+=((gr_6*dt_1)+((dp_3*(180.0+(36.0*m_pCorre)))*(1.0-ar_5)));
}
{
final double ar_8=ou(m_pAr,0.0);
final double gr_9=((((60.0*(1.0-m_pAnda))*(1.0-m_flutua))+(240.0*m_flutua))+(ou(m_manual,0.0)*180.0));
m_aneis[1]+=((-1.0)*((gr_9*dt_1)+((dp_3*(90.0+(54.0*m_pCorre)))*(1.0-ar_8))));
}
{
final double ar_11=ou(m_pAr,0.0);
final double gr_12=((((60.0*(1.0-m_pAnda))*(1.0-m_flutua))+(240.0*m_flutua))+(ou(m_manual,0.0)*180.0));
m_aneis[2]+=((gr_12*dt_1)+((dp_3*(90.0+(54.0*m_pCorre)))*(1.0-ar_11)));
}
}
@Override protected void quadro(){
final double a_13=m_abre;
final double c_14=m_corrida;
final double f_15=m_flutua;
final double pu_16=((Math.sin(((m_tempo*6.283185307179586)/3.0))*(1.0-c_14))*(1.0-f_15));
final double an_17=(Math.sin((m_fase*6.283185307179586))*c_14);
final double q_18=(Math.sin((((m_tempo*6.283185307179586)*2.0)/3.0))*f_15);
poe("nucleo",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(((-0.07)-(0.07*pu_16))-(0.1*a_13))});
final double[][] inc_19=new double[][]{new double[]{((((7.0+(1.5*pu_16))+(2.0*an_17))-(4.0*c_14))-(6.0*f_15)),((((3.0*pu_16)+(5.0*an_17))+(9.0*a_13))+(4.0*q_18))},new double[]{(((((11.0+(2.0*pu_16))-(2.0*an_17))-c_14)-f_15)+(2.0*a_13)),(((-((3.0*pu_16)+(5.0*an_17)))-(8.0*a_13))+(4.0*q_18))},new double[]{((13.0+(2.0*pu_16))-(1.5*a_13)),(((2.5*pu_16)+(11.0*a_13))-(3.0*q_18))}};
L_21:for(int i_20=0;i_20<inc_19.length;i_20++){
final double[] t_22=inc_19[i_20];
poe((("anel_"+n((double)i_20))+"_eixo"),new double[]{(-t_22[0]),0.0,t_22[1]},new double[]{0.0,0.0,0.0});
poe(("anel_"+n((double)i_20)),new double[]{0.0,(m_aneis!=null?m_aneis[i_20]:0.0),0.0},null);
}
L_24:for(int i_23=0;i_23<2;i_23++){
final double l_25=K0[i_23];
final double s_26=K1[i_23];
final String n_27=K2[i_23];
{
final double L_28=clamp((m_v[(int)(((9.0+(l_25*4.0))+1.0))]-14.0),0.0,130.0);
final double[] r_29=pega(n_27).r;
poe(n_27,new double[]{r_29[0],r_29[1],(r_29[2]+((0.48*L_28)*s_26))},new double[]{(((-0.004)*L_28)*s_26),(0.011*L_28),0.0});
}
}
poe("fx_orbita_d",new double[]{0.0,0.0,0.0},null);
poe("fx_orbita_e",new double[]{0.0,0.0,0.0},null);
}
private double[] _elipse(double i_51,double t_52){
final Fonte f_53=fonte((int)(i_51));
final double c_54=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_55=clamp(((-m_vy)/16.0),(-0.4),1.0);
final double qa_56=Math.max(0.0,q_55);
final double s_57=(vdd(i_51)?(-1.0):1.0);
final double R_58=(3.8*(1.0+(0.38*qa_56)));
final double sg_59=((m_vf<0.0)?(-1.0):1.0);
final double h0_60=clamp(((0.35*c_54)+(0.85*qa_56)),0.0,0.85);
final F0 un_63=(double[] v_64)->{
final double l_65=ou(hip(v_64[0],v_64[1],v_64[2]),1.0);
return new double[]{(v_64[0]/l_65),(v_64[1]/l_65),(v_64[2]/l_65)};
};
final double[] g0_61=f_53.d.clone();
final double[] t_62=f_53.u;
f_53.u=un_63.f(new double[]{(t_62[0]*(1.0-h0_60)),((t_62[1]*(1.0-h0_60))+h0_60),(t_62[2]*(1.0-h0_60))});
final double[] t_66=f_53.d;
f_53.d=new double[]{((t_66[0]*(1.0-h0_60))+((-s_57)*h0_60)),(t_66[1]*(1.0-h0_60)),(t_66[2]*(1.0-h0_60))};
final double du_67=(((f_53.d[0]*f_53.u[0])+(f_53.d[1]*f_53.u[1]))+(f_53.d[2]*f_53.u[2]));
final double[] t_68=f_53.d;
f_53.d=un_63.f(new double[]{(t_68[0]-(f_53.u[0]*du_67)),(t_68[1]-(f_53.u[1]*du_67)),(t_68[2]-(f_53.u[2]*du_67))});
f_53.p=new double[]{(f_53.p[0]+((f_53.d[0]-g0_61[0])*1.4)),(f_53.p[1]+((f_53.d[1]-g0_61[1])*1.4)),(f_53.p[2]+((f_53.d[2]-g0_61[2])*1.4))};
final double[] e_69=new double[]{((f_53.d[1]*f_53.u[2])-(f_53.d[2]*f_53.u[1])),((f_53.d[2]*f_53.u[0])-(f_53.d[0]*f_53.u[2])),((f_53.d[0]*f_53.u[1])-(f_53.d[1]*f_53.u[0]))};
final double a_70=Math.cos(t_52);
final double b_71=(Math.sin(t_52)*s_57);
final double[] p_72=new double[]{((f_53.p[0]+(((f_53.d[0]*a_70)+(e_69[0]*b_71))*R_58))+((f_53.u[0]*b_71)*(1.0-(0.7*c_54)))),((f_53.p[1]+(((f_53.d[1]*a_70)+(e_69[1]*b_71))*R_58))+((f_53.u[1]*b_71)*(1.0-(0.7*c_54)))),((f_53.p[2]+(((f_53.d[2]*a_70)+(e_69[2]*b_71))*R_58))+((f_53.u[2]*b_71)*(1.0-(0.7*c_54))))};
final double z_73=clamp(((p_72[2]-f_53.p[2])/R_58),(-1.0),1.0);
final double h_74=((z_73+1.0)/2.0);
p_72[1]=((f_53.p[1]+((p_72[1]-f_53.p[1])*(1.0-(0.55*c_54))))-((q_55*3.4)*(0.45+((0.55*(1.0-a_70))/2.0))));
p_72[2]+=((((sg_59*3.6)*c_54)*h_74)*h_74);
return p_72;
}
@Override protected Nasce nasce(Fonte f_30,double i_31){
final double t_32=(((sorte()*2.0)-1.0)*1.9);
final double[] e_33=new double[]{((f_30.d[1]*f_30.u[2])-(f_30.d[2]*f_30.u[1])),((f_30.d[2]*f_30.u[0])-(f_30.d[0]*f_30.u[2])),((f_30.d[0]*f_30.u[1])-(f_30.d[1]*f_30.u[0]))};
final double[] t_34=f_30.d;
final double t_35=Math.cos(t_32);
final double t_36=Math.sin(t_32);
final double[] d_37=new double[]{((t_34[0]*t_35)+(e_33[0]*t_36)),((t_34[1]*t_35)+(e_33[1]*t_36)),((t_34[2]*t_35)+(e_33[2]*t_36))};
final double n_38=ou(hip(d_37[0],d_37[1],d_37[2]),1.0);
final double t_39=Math.sin(t_32);
return new Nasce(new double[]{(d_37[0]/n_38),(d_37[1]/n_38),(d_37[2]/n_38)},new double[]{((d_37[0]*3.8)+((f_30.u[0]*t_39)*0.6)),((d_37[1]*3.8)+((f_30.u[1]*t_39)*0.6)),((d_37[2]*3.8)+((f_30.u[2]*t_39)*0.6))});
}
private void _cubo(double[] p_94,double h_95,double g1_96,double g2_97,double op_98,double frio_99){
final double[] d_100=x_d;
final double[] ex_101=new double[]{Math.cos(g1_96),(Math.sin(g2_97)*Math.sin(g1_96)),(Math.cos(g2_97)*Math.sin(g1_96))};
final double[] ey_102=new double[]{0.0,Math.cos(g2_97),(-Math.sin(g2_97))};
final double[] ez_103=new double[]{(-Math.sin(g1_96)),(Math.sin(g2_97)*Math.cos(g1_96)),(Math.cos(g2_97)*Math.cos(g1_96))};
final double[][] E_104=new double[][]{ex_101,ey_102,ez_103};
pt(p_94,(h_95*1.35),K4,(0.08*op_98));
{
double k_105=0.0;
for(;(k_105<3.0);k_105++){
{
final double[] n_106=E_104[(int)(k_105)];
final double z_107=(((n_106[0]*d_100[0])+(n_106[1]*d_100[1]))+(n_106[2]*d_100[2]));
if((Math.abs(z_107)<0.04)){
continue;
}
final double s_108=((z_107>0.0)?1.0:(-1.0));
final double[] nn_109=new double[]{(n_106[0]*s_108),(n_106[1]*s_108),(n_106[2]*s_108)};
final double[] a_110=E_104[(int)(((k_105+1.0)%3.0))];
final double[] b_111=E_104[(int)(((k_105+2.0)%3.0))];
final double lu_112=((nn_109[1]<(-0.6))?1.06:((nn_109[1]>0.6)?0.5:((Math.abs(nn_109[0])>0.6)?0.74:0.88)));
final double[] co_113=new double[]{Math.min(255.0,(196.0*lu_112)),Math.min(255.0,(177.0*lu_112)),Math.min(255.0,(162.0*lu_112))};
final double[] q_114=new double[]{(p_94[0]+(nn_109[0]*h_95)),(p_94[1]+(nn_109[1]*h_95)),(p_94[2]+(nn_109[2]*h_95))};
quad(q_114,new double[]{(a_110[0]*h_95),(a_110[1]*h_95),(a_110[2]*h_95)},new double[]{(b_111[0]*h_95),(b_111[1]*h_95),(b_111[2]*h_95)},co_113,op_98);
quad(new double[]{(p_94[0]+((nn_109[0]*h_95)*1.04)),(p_94[1]+((nn_109[1]*h_95)*1.04)),(p_94[2]+((nn_109[2]*h_95)*1.04))},new double[]{((a_110[0]*h_95)*0.42),((a_110[1]*h_95)*0.42),((a_110[2]*h_95)*0.42)},new double[]{((b_111[0]*h_95)*0.42),((b_111[1]*h_95)*0.42),((b_111[2]*h_95)*0.42)},K5,(op_98*0.95));
}
}
}
}
private void _cubo_1(double[] p_125,double h_126,double g1_127,double g2_128,double op_129,double frio_130){
final double[] d_131=x_d;
final double[] ex_132=new double[]{Math.cos(g1_127),(Math.sin(g2_128)*Math.sin(g1_127)),(Math.cos(g2_128)*Math.sin(g1_127))};
final double[] ey_133=new double[]{0.0,Math.cos(g2_128),(-Math.sin(g2_128))};
final double[] ez_134=new double[]{(-Math.sin(g1_127)),(Math.sin(g2_128)*Math.cos(g1_127)),(Math.cos(g2_128)*Math.cos(g1_127))};
final double[][] E_135=new double[][]{ex_132,ey_133,ez_134};
pt(p_125,(h_126*1.35),K4,(0.08*op_129));
{
double k_136=0.0;
for(;(k_136<3.0);k_136++){
{
final double[] n_137=E_135[(int)(k_136)];
final double z_138=(((n_137[0]*d_131[0])+(n_137[1]*d_131[1]))+(n_137[2]*d_131[2]));
if((Math.abs(z_138)<0.04)){
continue;
}
final double s_139=((z_138>0.0)?1.0:(-1.0));
final double[] nn_140=new double[]{(n_137[0]*s_139),(n_137[1]*s_139),(n_137[2]*s_139)};
final double[] a_141=E_135[(int)(((k_136+1.0)%3.0))];
final double[] b_142=E_135[(int)(((k_136+2.0)%3.0))];
final double lu_143=((nn_140[1]<(-0.6))?1.06:((nn_140[1]>0.6)?0.5:((Math.abs(nn_140[0])>0.6)?0.74:0.88)));
final double[] co_144=new double[]{Math.min(255.0,(196.0*lu_143)),Math.min(255.0,(177.0*lu_143)),Math.min(255.0,(162.0*lu_143))};
final double[] q_145=new double[]{(p_125[0]+(nn_140[0]*h_126)),(p_125[1]+(nn_140[1]*h_126)),(p_125[2]+(nn_140[2]*h_126))};
quad(q_145,new double[]{(a_141[0]*h_126),(a_141[1]*h_126),(a_141[2]*h_126)},new double[]{(b_142[0]*h_126),(b_142[1]*h_126),(b_142[2]*h_126)},co_144,op_129);
quad(new double[]{(p_125[0]+((nn_140[0]*h_126)*1.04)),(p_125[1]+((nn_140[1]*h_126)*1.04)),(p_125[2]+((nn_140[2]*h_126)*1.04))},new double[]{((a_141[0]*h_126)*0.42),((a_141[1]*h_126)*0.42),((a_141[2]*h_126)*0.42)},new double[]{((b_142[0]*h_126)*0.42),((b_142[1]*h_126)*0.42),((b_142[2]*h_126)*0.42)},K5,(op_129*0.95));
}
}
}
}
@Override protected void perto(){
final double[] d_40=x_d;
final double T_41=m_tempo;
final F1 cc_87=(double t_88)->{
return tom(t_88);
};
final F2 cz_79=(double[] a_80,double[] b_81)->{
return new double[]{((a_80[1]*b_81[2])-(a_80[2]*b_81[1])),((a_80[2]*b_81[0])-(a_80[0]*b_81[2])),((a_80[0]*b_81[1])-(a_80[1]*b_81[0]))};
};
final F0 nz_82=(double[] a_83)->{
final double l_84=ou(hip(a_83[0],a_83[1],a_83[2]),1.0);
return new double[]{(a_83[0]/l_84),(a_83[1]/l_84),(a_83[2]/l_84)};
};
L_43:for(int i_42=0;i_42<2;i_42++){
final double i_44=i_42;
final F1 el_49=(double t_50)->{
return _elipse(i_44,t_50);
};
final double w_45=((T_41*0.16)*6.2832);
{
double k_46=0.0;
for(;(k_46<22.0);k_46++){
{
final double a_47=((k_46*0.2856)-(w_45*0.6));
final double l_48=(0.2856*(((k_46%3.0)==2.0)?0.5:0.8));
final double[] p0_75=el_49.f(a_47);
final double[] p1_76=el_49.f((a_47+l_48));
final double[] m_77=new double[]{((p0_75[0]+p1_76[0])/2.0),((p0_75[1]+p1_76[1])/2.0),((p0_75[2]+p1_76[2])/2.0)};
final double[] t_78=new double[]{((p1_76[0]-p0_75[0])/2.0),((p1_76[1]-p0_75[1])/2.0),((p1_76[2]-p0_75[2])/2.0)};
final double[] b_85=nz_82.f(cz_79.f(t_78,d_40));
final double br_86=(0.5+(0.5*Math.sin(((k_46*2.4)+(T_41*2.2)))));
quad(m_77,new double[]{(t_78[0]*1.05),(t_78[1]*1.05),(t_78[2]*1.05)},new double[]{(b_85[0]*0.2),(b_85[1]*0.2),(b_85[2]*0.2)},cc_87.f(0.55),0.16);
quad(m_77,t_78,new double[]{(b_85[0]*(((k_46%3.0)==2.0)?0.05:0.085)),(b_85[1]*(((k_46%3.0)==2.0)?0.05:0.085)),(b_85[2]*(((k_46%3.0)==2.0)?0.05:0.085))},cc_87.f((0.08+(0.3*(1.0-br_86)))),0.95);
}
}
}
L_90:for(int i_89=0;i_89<3;i_89++){
final double g_91=K3[i_89];
final double k_92=i_89;
final double[] p_93=el_49.f(((g_91+w_45)+(i_44*0.9)));
_cubo(p_93,(0.44*((k_92==1.0)?0.78:1.0)),(((T_41*(0.9+(0.3*k_92)))+(k_92*2.0))+i_44),(0.5+(0.35*Math.sin(((T_41*0.8)+(k_92*2.0))))),1.0,0.0);
}
}
}
@Override protected boolean grao(Grao g_115){
final double[] d_116=x_d;
final double t_117=x_t;
final double op_118=x_op;
final double h_119=x_h;
final double[] c_120=x_c;
final double ek_121=Math.exp((3.0*g_115.t));
final double[] v0_122=new double[]{(g_115.v[0]*ek_121),0.0,(g_115.v[2]*ek_121)};
final double R_123=((hip(v0_122[0],v0_122[2])*(1.0-(1.0/ek_121)))/3.0);
final boolean pouso_124=((hip((v0_122[0]-(vel[0]*0.2)),(v0_122[2]-(vel[2]*0.2)))>32.0)&&(Math.abs(m_vf)<2.0));
if((g_115.e&&!(pouso_124))){
{
_cubo_1(x_p,(h_119*1.05),((g_115.s*6.28)+(g_115.t*(2.0+(4.0*g_115.s)))),((g_115.s*3.0)+(g_115.t*3.0)),op_118,0.0);
return true;
}
}
final F2 cz_158=(double[] a_159,double[] b_160)->{
return new double[]{((a_159[1]*b_160[2])-(a_159[2]*b_160[1])),((a_159[2]*b_160[0])-(a_159[0]*b_160[2])),((a_159[0]*b_160[1])-(a_159[1]*b_160[0]))};
};
final F0 nz_161=(double[] a_162)->{
final double l_163=ou(hip(a_162[0],a_162[1],a_162[2]),1.0);
return new double[]{(a_162[0]/l_163),(a_162[1]/l_163),(a_162[2]/l_163)};
};
final double an_146=(Math.atan2(v0_122[2],v0_122[0])+(pouso_124?0.0:((g_115.t*(g_115.s-0.5))*7.0)));
final double r_147=(pouso_124?Math.max(1.0,R_123):(3.8*(0.75+(0.5*g_115.s))));
final double ab_148=(pouso_124?0.3:(0.5*(1.0-(0.35*t_117))));
final double tl_149=(pouso_124?0.0:((g_115.s-0.5)*1.4));
final double[] O_150=new double[]{(x_p[0]-(Math.cos(an_146)*r_147)),(x_p[1]+(pouso_124?(Math.max(0.0,(17.0-x_p[1]))*(1.0-Math.exp(((-8.0)*g_115.t)))):0.0)),(x_p[2]-(Math.sin(an_146)*r_147))};
final F1 q_152=(double a_153)->{
return new double[]{(O_150[0]+(Math.cos(a_153)*r_147)),(O_150[1]+((Math.sin((a_153-an_146))*r_147)*tl_149)),(O_150[2]+(Math.sin(a_153)*r_147))};
};
{
double e_151=0.0;
for(;(e_151<3.0);e_151++){
{
final double[] a_154=q_152.f((an_146+(ab_148*(((e_151*2.0)/3.0)-1.0))));
final double[] b_155=q_152.f((an_146+(ab_148*((((e_151*2.0)/3.0)-1.0)+0.52))));
final double[] m_156=new double[]{((a_154[0]+b_155[0])/2.0),((a_154[1]+b_155[1])/2.0),((a_154[2]+b_155[2])/2.0)};
final double[] tg_157=new double[]{((b_155[0]-a_154[0])/2.0),((b_155[1]-a_154[1])/2.0),((b_155[2]-a_154[2])/2.0)};
final double[] n_164=nz_161.f(cz_158.f(tg_157,d_116));
quad(m_156,tg_157,new double[]{(n_164[0]*0.2),(n_164[1]*0.2),(n_164[2]*0.2)},c_120,(op_118*0.18));
quad(m_156,tg_157,new double[]{((n_164[0]*0.085)*(1.0-(0.3*t_117))),((n_164[1]*0.085)*(1.0-(0.3*t_117))),((n_164[2]*0.085)*(1.0-(0.3*t_117)))},tom((t_117*0.75)),op_118);
}
}
}
return true;
}
}
