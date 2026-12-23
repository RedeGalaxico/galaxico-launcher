package br.com.galaxico.cliente.armadura.movel;

/** Leques de samambaia, braços articulados, roldanas e folhinhas do Mestre da Copa. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class MestreCopa extends Especial{
private static final String[] K0={"d","e"};
private static final double[] K1={-1.0,1.0};
private static final double[] K2={0.0,1.0};
private static final double[] K3={-18.0,-9.0,6.0,23.0,43.0,64.0,112.0};
private static final double[] K4={110.0,210.0,50.0};
private static final double[] K5={150.0,240.0,60.0};
private static final double[] K6={226.0,255.0,150.0};
private static final double[] K7={160.0,220.0,50.0};
private static final double[] K8={120.0,190.0,38.0};
private static final double[] K9={206.0,242.0,72.0};
private static final double[] K10={0.0,1.0,2.0};
private static final double[] K11={240.0,255.0,170.0};
private static final double[] K12={152.0,212.0,48.0};
private static final double[] K13={104.0,166.0,34.0};
private static final double[] K14={200.0,238.0,70.0};
private static final double[] K15={236.0,252.0,160.0};
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{double[] f(double a0,double a1);}
MestreCopa(){
super(new Cfg(new String[]{"braco_d","braco_e"},new double[][]{{-10.0,-0.15,3.1},{10.0,-0.15,3.1}},new double[][]{{-0.72,0.69,0.0},{0.72,0.69,0.0}},new double[][]{{226.0,250.0,122.0},{159.0,220.0,52.0},{79.0,143.0,28.0}},new double[][]{{248.0,255.0,214.0},{226.0,250.0,140.0}},
1.6,3.2,170.0,new double[]{0.75,1.4},0.12,new double[]{0.3,1.1},2.4,0.0,new double[]{0.36,0.72},1000,0.004,2.0,110,
10.0,22,new double[]{2.0,4.5},new double[]{0.7,1.25}));
}
private double acaso(double k_71){
final double s_72=(Math.sin(((k_71*127.1)+11.7))*43758.5453);
return (s_72-Math.floor(s_72));
}
private void folhinha(double[] vz_92,double[] p_93,double[] ex_94,double[] ey_95,double L_96,double W_97,double[] c_98,double op_99,double[] claro_100){
final double[] a_101=new double[]{(((ex_94[(int)(vz_92[0])]*L_96)+(ey_95[(int)(vz_92[0])]*W_97))/2.0),(((ex_94[(int)(vz_92[1])]*L_96)+(ey_95[(int)(vz_92[1])]*W_97))/2.0),(((ex_94[(int)(vz_92[2])]*L_96)+(ey_95[(int)(vz_92[2])]*W_97))/2.0)};
final double[] b_102=new double[]{(((ex_94[(int)(vz_92[0])]*L_96)-(ey_95[(int)(vz_92[0])]*W_97))/2.0),(((ex_94[(int)(vz_92[1])]*L_96)-(ey_95[(int)(vz_92[1])]*W_97))/2.0),(((ex_94[(int)(vz_92[2])]*L_96)-(ey_95[(int)(vz_92[2])]*W_97))/2.0)};
quad(p_93,new double[]{(a_101[0]*1.45),(a_101[1]*1.45),(a_101[2]*1.45)},new double[]{(b_102[0]*1.45),(b_102[1]*1.45),(b_102[2]*1.45)},c_98,(op_99*0.16));
quad(p_93,a_101,b_102,c_98,op_99);
final double[] m_103=new double[]{(p_93[(int)(vz_92[0])]+((ey_95[(int)(vz_92[0])]*W_97)*0.02)),(p_93[(int)(vz_92[1])]+((ey_95[(int)(vz_92[1])]*W_97)*0.02)),(p_93[(int)(vz_92[2])]+((ey_95[(int)(vz_92[2])]*W_97)*0.02))};
quad(m_103,new double[]{((ex_94[0]*L_96)*0.82),((ex_94[1]*L_96)*0.82),((ex_94[2]*L_96)*0.82)},new double[]{((ey_95[0]*W_97)*0.1),((ey_95[1]*W_97)*0.1),((ey_95[2]*W_97)*0.1)},claro_100,(op_99*0.9));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,ou(m_manual,0.0),6.0);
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
final double w_3=m_relogio;
final double T_4=m_tempo;
final double c_5=(m_corrida*((m_vf<0.0)?(-1.0):1.0));
final double f_6=m_flutua;
final double[] v_7=m_v;
final double fe_8=(suave((a_2/0.3))*(1.0-suave(((a_2-0.3)/0.45))));
final double ab_9=suave(((a_2-0.3)/0.7));
L_11:for(int i_10=0;i_10<2;i_10++){
final String l_12=K0[i_10];
final double s_13=K1[i_10];
final double k_14=K2[i_10];
{
final double up_15=suave(((v_7[(int)(((9.0+(k_14*4.0))+1.0))]-18.0)/60.0));
final double ps_16=(k_14*1.7);
poe(("braco_"+l_12),new double[]{0.0,(s_13*((((30.0*ab_9)*(1.0-up_15))-(6.0*c_5))-(58.0*up_15))),(s_13*(((((-7.0)*ab_9)+(1.2*Math.sin(((T_4*1.05)+ps_16))))-((2.5*c_5)*Math.sin((w_3*2.0))))-(14.0*up_15)))},new double[]{0.0,((-0.6)*up_15),(0.4*up_15)});
poe(("leque_"+l_12),new double[]{(((-20.0)*Math.abs(c_5))*(1.0-(up_15*0.5))),(s_13*(((26.0*c_5)*(1.0-up_15))+(46.0*up_15))),(s_13*((6.0*ab_9)+(22.0*up_15)))},null);
{
double i_17=0.0;
for(;(i_17<7.0);i_17++){
{
final double g_18=K3[(int)(i_17)];
final double resp_19=((1.6+((0.5*i_17)/6.0))*Math.sin((((T_4*1.25)-(i_17*0.45))+ps_16)));
final double vento_20=(((2.6*Math.abs(c_5))+(3.6*f_6))*Math.sin((((w_3*2.4)-(i_17*0.8))+ps_16)));
final double alvo_21=((mix(g_18,30.0,(0.42*fe_8))+(ab_9*((g_18-30.0)*0.62)))+((f_6*(1.0-ab_9))*(-((g_18>10.0)?(0.34*(g_18-10.0)):0.0))));
poe(((("folha_"+l_12)+"_")+n(i_17)),new double[]{(((((-5.0)*Math.abs(c_5))+(1.2*Math.sin((((T_4*0.9)-(i_17*0.7))+ps_16))))-((3.0*f_6)*Math.sin(((w_3*1.7)-i_17))))*(1.0-(0.5*a_2))),0.0,(s_13*(((alvo_21-g_18)+resp_19)+vento_20))},null);
}
}
}
final double g_22=((a_2*560.0)+(c_5*0.0));
poe(("rold_cima_"+l_12),new double[]{(g_22+(4.0*Math.sin(((T_4*0.7)+ps_16)))),0.0,0.0},null);
poe(("rold_baixo_"+l_12),new double[]{((-g_22)*1.1),0.0,0.0},null);
final String n_23=(vdd(k_14)?"leftDrape":"rightDrape");
final double L_24=clamp((v_7[(int)(((9.0+(k_14*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_25=pega(n_23).r;
poe(n_23,new double[]{r_25[0],r_25[1],(r_25[2]+((0.45*L_24)*s_13))},new double[]{(((-0.004)*L_24)*s_13),(0.05*L_24),0.0});
final double[] pt_26=pega((n_23+"_tip")).r;
final double q_27=clamp((L_24/80.0),0.0,1.0);
poe((n_23+"_tip"),new double[]{pt_26[0],pt_26[1],((pt_26[2]*(1.0-(0.6*q_27)))+((s_13*14.0)*q_27))},null);
poe(("fx_folhas_"+l_12),new double[]{0.0,0.0,0.0},null);
}
}
poe("carretel",new double[]{(((-a_2)*620.0)+(3.0*Math.sin((T_4*0.8)))),0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_28,double i_29){
final double a_30=(((sorte()-0.5)*70.0)*0.017453292519943295);
final double b_31=((sorte()-0.5)*1.1);
final double[] t_32=f_28.d;
final double t_33=Math.cos(a_30);
final double t_34=Math.sin(a_30);
final double[] d_35=new double[]{((t_32[0]*t_33)+(f_28.u[0]*t_34)),((t_32[1]*t_33)+(f_28.u[1]*t_34)),(((t_32[2]*t_33)+(f_28.u[2]*t_34))+b_31)};
final double l_36=hip(d_35[0],d_35[1],d_35[2]);
return new Nasce(new double[]{(d_35[0]/l_36),(d_35[1]/l_36),(d_35[2]/l_36)},new double[]{((d_35[0]*sorte())*2.2),((d_35[1]*sorte())*2.2),((d_35[2]*sorte())*2.2)});
}
@Override protected void perto(){
final double c_37=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_38=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_39=m_tempo;
final double ab_40=clamp(m_abre,0.0,1.0);
final double[] mb_41=matriz("armorBody");
{
double i_42=0.0;
for(;(i_42<2.0);i_42++){
final double i_43=i_42;
{
final Fonte f_44=fonte((int)(i_43));
final double s_45=(vdd(i_43)?1.0:(-1.0));
final double[] ox_46=new double[]{(mb_41[0]*s_45),(mb_41[4]*s_45),(mb_41[8]*s_45)};
final double amp_47=((3.3*((1.0-(0.35*Math.abs(c_37)))-(0.25*Math.max(0.0,q_38))))*(1.0+(0.35*ab_40)));
final double alt_48=(9.2*(1.0-(0.45*Math.abs(c_37))));
final F0 em_51=(double t_52,double d_53)->{
final double l_54=(((amp_47+d_53)*Math.sin((3.141592653589793*Math.min(1.0,(0.06+(0.86*t_52))))))+(d_53*0.4));
final double y_55=(alt_48*((t_52*0.92)+((0.08*t_52)*t_52)));
final double t_56=Math.pow(t_52,1.15);
final double t_57=Math.pow(t_52,1.3);
final double t_58=Math.sin((((t_52*5.0)+(T_39*0.6))+i_43));
return new double[]{(f_44.p[0]+(ox_46[0]*l_54)),((f_44.p[1]+(ox_46[1]*l_54))+(y_55-(((18.0*q_38)*t_56)*((q_38>0.0)?1.25:0.5)))),((f_44.p[2]+(ox_46[2]*l_54))+(((9.0*c_37)*t_57)+(0.5*t_58)))};
};
{
double n_49=0.0;
for(;(n_49<3.0);n_49++){
{
final double d_50=(((n_49-1.0)*0.75)+(0.18*Math.sin(((T_39*0.8)+(n_49*2.0)))));
double[] A_59=em_51.f(0.0,0.0);
{
double k_60=1.0;
for(;(k_60<=22.0);k_60++){
{
final double t_61=(k_60/22.0);
final double[] B_62=em_51.f(t_61,(d_50*Math.min(1.0,(t_61*3.0))));
final double[] e_63=new double[]{((B_62[0]-A_59[0])/2.0),((B_62[1]-A_59[1])/2.0),((B_62[2]-A_59[2])/2.0)};
final double x_64=(((e_63[0]*x_r[0])+(e_63[1]*x_r[1]))+(e_63[2]*x_r[2]));
final double y_65=(((e_63[0]*x_u[0])+(e_63[1]*x_u[1]))+(e_63[2]*x_u[2]));
final double m_66=ou(hip(x_64,y_65),1.0);
final double h_67=(((n_49==1.0)?0.17:0.09)*(1.0-(0.55*t_61)));
final double[] b_68=new double[]{(((x_u[0]*x_64)-(x_r[0]*y_65))/m_66),(((x_u[1]*x_64)-(x_r[1]*y_65))/m_66),(((x_u[2]*x_64)-(x_r[2]*y_65))/m_66)};
final double op_69=((0.3*((n_49==1.0)?1.25:0.7))*Math.pow((1.0-t_61),0.8));
quad(new double[]{((A_59[0]+B_62[0])/2.0),((A_59[1]+B_62[1])/2.0),((A_59[2]+B_62[2])/2.0)},new double[]{(e_63[0]*1.08),(e_63[1]*1.08),(e_63[2]*1.08)},new double[]{(b_68[0]*h_67),(b_68[1]*h_67),(b_68[2]*h_67)},new double[]{mix(190.0,96.0,t_61),mix(250.0,190.0,t_61),mix(90.0,40.0,t_61)},op_69);
if((n_49==1.0)){
quad(new double[]{((A_59[0]+B_62[0])/2.0),((A_59[1]+B_62[1])/2.0),((A_59[2]+B_62[2])/2.0)},new double[]{(e_63[0]*1.08),(e_63[1]*1.08),(e_63[2]*1.08)},new double[]{((b_68[0]*h_67)*3.4),((b_68[1]*h_67)*3.4),((b_68[2]*h_67)*3.4)},K4,(op_69*0.3));
}
A_59=B_62;
}
}
}
}
}
}
pt(f_44.p,0.75,K5,0.22);
pt(f_44.p,0.34,K6,0.85);
{
double n_70=0.0;
for(;(n_70<13.0);n_70++){
{
final double z_73=((((T_39*0.17)*(0.85+(0.3*acaso((n_70+(i_43*40.0))))))+(n_70*0.618))+(i_43*0.31));
final double t_74=(z_73-Math.floor(z_73));
double k_75=(((Math.floor(z_73)*53.0)+n_70)+(i_43*400.0));
double A_76=acaso(k_75);
final double B_77=acaso((k_75+0.4));
final double[] p_78=em_51.f(t_74,(((A_76-0.5)*3.4)*Math.min(1.0,(t_74*2.2))));
final double[] p2_79=em_51.f(Math.min(1.0,(t_74+0.03)),(((A_76-0.5)*3.4)*Math.min(1.0,(t_74*2.2))));
final double[] e_80=new double[]{(p2_79[0]-p_78[0]),(p2_79[1]-p_78[1]),(p2_79[2]-p_78[2])};
final double g_81=((Math.atan2((((e_80[0]*x_u[0])+(e_80[1]*x_u[1]))+(e_80[2]*x_u[2])),(((e_80[0]*x_r[0])+(e_80[1]*x_r[1]))+(e_80[2]*x_r[2])))+((B_77-0.5)*1.5))+(0.5*Math.sin(((T_39*1.6)+(n_70*2.0)))));
final double L_82=mix(0.42,0.95,Math.pow(acaso((k_75+0.7)),1.5));
final double W_83=(L_82*(0.24+(0.24*Math.abs(Math.cos(((T_39*1.3)+(n_70*1.9)))))));
final double t_84=Math.cos(g_81);
final double t_85=Math.sin(g_81);
final double[] ex_86=new double[]{((x_r[0]*t_84)+(x_u[0]*t_85)),((x_r[1]*t_84)+(x_u[1]*t_85)),((x_r[2]*t_84)+(x_u[2]*t_85))};
final double t_87=Math.cos(g_81);
final double t_88=Math.sin(g_81);
final double[] ey_89=new double[]{((x_u[0]*t_87)-(x_r[0]*t_88)),((x_u[1]*t_87)-(x_r[1]*t_88)),((x_u[2]*t_87)-(x_r[2]*t_88))};
final double op_90=((0.95*Math.min(1.0,(t_74*9.0)))*Math.min(1.0,((1.0-t_74)*3.2)));
final double[] co_91=((B_77>0.6)?K9:((B_77>0.25)?K7:K8));
folhinha(K10,p_78,ex_86,ey_89,L_82,W_83,co_91,op_90,K11);
}
}
}
}
}
}
}
@Override protected boolean grao(Grao g_104){
final double T_105=g_104.t;
final double chao_106=(24.3+(alt/0.05859375));
final boolean pouso_107=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-T_105)-m_tPouso))<0.03))&&((hip(g_104.v[0],g_104.v[2])*Math.exp((2.4*T_105)))>22.0));
double[] x_108=x_p.clone();
double gi_109=(((((g_104.s>0.5)?1.0:(-1.0))*(2.2+(2.0*g_104.s)))*T_105)+(g_104.s*9.0));
double L_110=g_104.r;
double vira_111=(0.3+(0.7*Math.abs(Math.cos(((T_105*(3.0+(2.0*g_104.s)))+(g_104.s*7.0))))));
final double op_112=(Math.min(1.0,(T_105*12.0))*Math.min(1.0,((1.0-x_t)*2.6)));
if(pouso_107){
{
final double a_113=(Math.atan2(g_104.v[2],g_104.v[0])+(1.5*(1.0-Math.exp(((-2.2)*T_105)))));
final double R_114=(3.4+((8.0+(7.0*g_104.s))*(1.0-Math.exp(((-3.2)*T_105)))));
final double h_115=Math.max(0.15,((1.2+(4.0*((g_104.s*7.0)%1.0)))*Math.sin((3.141592653589793*Math.min(1.0,((x_t*1.15)+0.05))))));
x_108=new double[]{(Math.cos(a_113)*R_114),(chao_106-h_115),(Math.sin(a_113)*R_114)};
L_110*=1.15;
}
}
else{
{
final double y_116=(x_p[1]+((25.6*((T_105*0.55)+((0.45*T_105)*T_105)))*(0.7+(0.6*g_104.s))));
final double z_117=((1.5*Math.sin(((T_105*4.2)+(g_104.s*12.0))))*Math.min(1.0,(T_105*2.0)));
x_108=new double[]{(x_p[0]+z_117),(y_116-(0.35*Math.abs(z_117))),(x_p[2]+(0.4*z_117))};
if((x_108[1]>=chao_106)){
{
x_108[1]=chao_106;
vira_111=0.45;
gi_109=(g_104.s*9.0);
}
}
}
}
final double t_118=Math.cos(gi_109);
final double t_119=Math.sin(gi_109);
final double[] ex_120=new double[]{((x_r[0]*t_118)+(x_u[0]*t_119)),((x_r[1]*t_118)+(x_u[1]*t_119)),((x_r[2]*t_118)+(x_u[2]*t_119))};
final double t_121=Math.cos(gi_109);
final double t_122=Math.sin(gi_109);
final double[] ey_123=new double[]{((x_u[0]*t_121)-(x_r[0]*t_122)),((x_u[1]*t_121)-(x_r[1]*t_122)),((x_u[2]*t_121)-(x_r[2]*t_122))};
folhinha(K10,x_108,ex_120,ey_123,L_110,((L_110*0.5)*vira_111),((g_104.s>0.6)?K14:((g_104.s>0.3)?K12:K13)),op_112,K15);
return true;
}
}
