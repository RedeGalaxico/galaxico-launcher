package br.com.galaxico.cliente.armadura.movel;

/** Hidrofones, antenas, diafragma, guelras e ondas de sonar da Voz do Observatório. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Voz extends Especial{
private static final String[] K0={"d","e"};
private static final double[] K1={-1.0,1.0};
private static final double[] K2={0.55,0.85,1.0,1.1};
private static final double[] K3={64.0,214.0,190.0};
private static final double[] K4={96.0,232.0,208.0};
private static final double[] K5={206.0,255.0,244.0};
private static final double[] K6={88.0,214.0,194.0};
private static final double[] K7={80.0,226.0,200.0};
private static final double[] K8={70.0,180.0,175.0};
private static final double[] K9={150.0,226.0,216.0};
private static final double[] K10={240.0,255.0,252.0};
private static final double[] K11={60.0,206.0,184.0};
private static final double[] K12={112.0,240.0,216.0};
private static final double[] K13={218.0,255.0,246.0};
private static final double[] K14={92.0,226.0,204.0};
private static final double[] K15={210.0,255.0,244.0};
private double m_sonar=Double.NaN;
private double m_vq=Double.NaN;
private boolean m_voou;
private double m_tPouso=Double.NaN;
private double m_fPouso=Double.NaN;
private interface F0{double[] f(double[] a0);}
private interface F1{double f(double[] a0,double[] a1);}
private interface F2{double[] f(double a0,double a1);}
Voz(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-10.1,8.4,0.0},{10.1,8.4,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{216.0,255.0,244.0},{111.0,240.0,216.0},{47.0,174.0,156.0}},new double[][]{{232.0,255.0,250.0},{190.0,252.0,240.0}},
1.8,3.6,95.0,new double[]{0.6,1.2},0.22,new double[]{0.25,0.8},3.0,0.3,new double[]{0.16,0.36},1000,0.0055,3.0,85,
10.0,12,new double[]{1.6,3.6},new double[]{0.5,0.95}));
mangueiras=new Mangueira[]{new Mangueira("mang_e",11,new double[]{4.7,3.3,3.5},new double[]{0.31367750046375453,-0.8962214298964415,0.31367750046375453},new double[]{2.9,-1.75,6.75},new double[]{-0.8355044182110838,0.0982946374365981,-0.5406205059012895},3.4,0),
new Mangueira("mang_c",9,new double[]{0.0,0.7,4.5},new double[]{0.0,-0.7169949188144308,0.6970783932918077},new double[]{-2.3,-2.1,6.95},new double[]{0.051434449987363975,-0.2057377999494559,-0.9772545497599154},2.6,0)};
}
private double acaso(double n_69){
final double x_70=(Math.sin(((n_69*127.1)+31.7))*43758.5453);
return (x_70-Math.floor(x_70));
}
private void bolha(double[] p_107,double h_108,double op_109){
final double[] r_110=x_r;
final double[] u_111=x_u;
final F0 c_112=(double[] x_113)->{
return x_113;
};
pt(p_107,(h_108*0.85),c_112.f(K8),(op_109*0.2));
{
double k_114=0.0;
for(;(k_114<8.0);k_114++){
{
final double g_115=((k_114*6.283185307179586)/8.0);
final double t_116=Math.cos(g_115);
final double t_117=Math.sin(g_115);
final double[] e_118=new double[]{((r_110[0]*t_116)+(u_111[0]*t_117)),((r_110[1]*t_116)+(u_111[1]*t_117)),((r_110[2]*t_116)+(u_111[2]*t_117))};
final double t_119=Math.cos(g_115);
final double t_120=Math.sin(g_115);
final double[] t_121=new double[]{((u_111[0]*t_119)-(r_110[0]*t_120)),((u_111[1]*t_119)-(r_110[1]*t_120)),((u_111[2]*t_119)-(r_110[2]*t_120))};
quad(new double[]{(p_107[0]+(e_118[0]*h_108)),(p_107[1]+(e_118[1]*h_108)),(p_107[2]+(e_118[2]*h_108))},new double[]{((t_121[0]*h_108)*0.42),((t_121[1]*h_108)*0.42),((t_121[2]*h_108)*0.42)},new double[]{((e_118[0]*h_108)*0.12),((e_118[1]*h_108)*0.12),((e_118[2]*h_108)*0.12)},c_112.f(K9),(op_109*0.85));
}
}
}
pt(new double[]{(p_107[0]+(((u_111[0]*0.38)-(r_110[0]*0.35))*h_108)),(p_107[1]+(((u_111[1]*0.38)-(r_110[1]*0.35))*h_108)),(p_107[2]+(((u_111[2]*0.38)-(r_110[2]*0.35))*h_108))},(h_108*0.22),c_112.f(K10),op_109);
}
private void bolha_1(double[] p_167,double h_168,double op_169){
final double[] r_170=x_r;
final double[] u_171=x_u;
final F0 c_172=(double[] x_173)->{
return x_173;
};
pt(p_167,(h_168*0.85),c_172.f(K8),(op_169*0.2));
{
double k_174=0.0;
for(;(k_174<8.0);k_174++){
{
final double g_175=((k_174*6.283185307179586)/8.0);
final double t_176=Math.cos(g_175);
final double t_177=Math.sin(g_175);
final double[] e_178=new double[]{((r_170[0]*t_176)+(u_171[0]*t_177)),((r_170[1]*t_176)+(u_171[1]*t_177)),((r_170[2]*t_176)+(u_171[2]*t_177))};
final double t_179=Math.cos(g_175);
final double t_180=Math.sin(g_175);
final double[] t_181=new double[]{((u_171[0]*t_179)-(r_170[0]*t_180)),((u_171[1]*t_179)-(r_170[1]*t_180)),((u_171[2]*t_179)-(r_170[2]*t_180))};
quad(new double[]{(p_167[0]+(e_178[0]*h_168)),(p_167[1]+(e_178[1]*h_168)),(p_167[2]+(e_178[2]*h_168))},new double[]{((t_181[0]*h_168)*0.42),((t_181[1]*h_168)*0.42),((t_181[2]*h_168)*0.42)},new double[]{((e_178[0]*h_168)*0.12),((e_178[1]*h_168)*0.12),((e_178[2]*h_168)*0.12)},c_172.f(K9),(op_169*0.85));
}
}
}
pt(new double[]{(p_167[0]+(((u_171[0]*0.38)-(r_170[0]*0.35))*h_168)),(p_167[1]+(((u_171[1]*0.38)-(r_170[1]*0.35))*h_168)),(p_167[2]+(((u_171[2]*0.38)-(r_170[2]*0.35))*h_168))},(h_168*0.22),c_172.f(K10),op_169);
}
@Override protected void passo(double dt_1){
final double man_2=ou(m_manual,0.0);
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(man_2,(0.07+(0.07*Math.sin((m_tempo*1.05))))),(0.26*m_corrida)),(0.6*m_flutua)),6.0);
m_sonar=((man_2>0.0)?(ou(m_sonar,0.0)+(dt_1*(1.0+(0.0*man_2)))):0.0);
if((m_noAr>0.25)){
{
m_vq=Math.max(ou(m_vq,0.0),(-m_vy));
m_voou=true;
}
}
else{
if((m_voou&&(m_noAr==0.0))){
{
m_voou=false;
if((m_vq>10.0)){
{
m_tPouso=m_tempo;
m_fPouso=Math.min(1.0,(m_vq/24.0));
}
}
m_vq=0.0;
}
}
}
}
@Override protected void quadro(){
final double a_3=clamp(m_abre,0.0,1.0);
final double man_4=suave(ou(m_manual,0.0));
final double t_5=((m_tempo*3.141592653589793)/3.0);
final double c_6=m_corrida;
final double f_7=m_flutua;
final double s0_8=ou(m_sonar,0.0);
final double[] v_9=m_v;
L_11:for(int i_10=0;i_10<2;i_10++){
final String l_12=K0[i_10];
final double s_13=K1[i_10];
{
final double varre_14=((man_4*17.0)*Math.sin(((s0_8*4.2)+((s_13>0.0)?0.0:0.5))));
poe(("antena_"+l_12),new double[]{(((((2.2*Math.sin((t_5+s_13)))*(1.0-man_4))-(10.0*man_4))+((man_4*6.0)*Math.sin((s0_8*2.1))))+(3.0*f_7)),((s_13*(((((3.0*Math.sin(((t_5*2.0)+(s_13*0.6))))*(1.0-man_4))*0.6)+(30.0*man_4))+(5.0*f_7)))+varre_14),0.0},new double[]{(s_13*((1.9*man_4)+(0.15*f_7))),((((-0.35)*man_4)+(0.45*c_6))+(0.3*f_7)),(((1.1*man_4)+(0.95*c_6))+(0.7*f_7))});
poe(("corneta_"+l_12),new double[]{((man_4*10.0)*Math.sin((s0_8*3.1))),(s_13*((((-14.0)*man_4)+((1.2*Math.sin((t_5+1.0)))*(1.0-man_4)))-(4.0*c_6))),0.0},new double[]{(s_13*((0.9*man_4)+(0.06*a_3))),0.0,((-0.3)*man_4)});
final String r_15=((s_13<0.0)?"right":"left");
{
double i_16=0.0;
for(;(i_16<4.0);i_16++){
{
final double ab_17=K2[(int)(i_16)];
final double o_18=Math.sin((((t_5*3.0)-(i_16*0.7))+((s_13>0.0)?0.8:0.0)));
poe((("guelra_"+r_15)+n(i_16)),new double[]{0.0,0.0,(((-s_13)*ab_17)*(((2.6+((2.4*o_18)*(1.0-(0.4*man_4))))+(17.0*Math.max((man_4*(0.8+(0.2*Math.sin(((s0_8*6.0)-(i_16*0.9)))))),(0.55*f_7))))+(6.0*c_6)))},new double[]{0.0,0.0,0.0});
}
}
}
final double k_19=((s_13<0.0)?0.0:1.0);
final double L_20=clamp((v_9[(int)(((9.0+(k_19*4.0))+1.0))]-12.0),0.0,130.0);
final String n_21=(r_15+"Drape");
final double[] q_22=pega(n_21).r;
poe(n_21,new double[]{q_22[0],q_22[1],(q_22[2]+((0.52*L_20)*s_13))},new double[]{((s_13*0.005)*L_20),(0.036*L_20),0.0});
}
}
poe("diafragma",new double[]{0.0,0.0,((((7.0*Math.sin((t_5*2.0)))*(1.0-man_4))+(300.0*man_4))+((14.0*c_6)*Math.sin((m_relogio*0.5))))},null);
final double[] M_23=mul(inv(osso0(pega("armorBody"))),osso0(pega("armorHead")));
{
mangueira(0.0,M_23,null);
}
{
mangueira(1.0,M_23,null);
}
}
@Override protected Nasce nasce(Fonte f_26,double i_27){
final double te_28=(mix((-60.0),60.0,sorte())*0.017453292519943295);
final double fi_29=((sorte()-0.5)*1.4);
final double[] e_30=new double[]{((f_26.u[1]*f_26.d[2])-(f_26.u[2]*f_26.d[1])),((f_26.u[2]*f_26.d[0])-(f_26.u[0]*f_26.d[2])),((f_26.u[0]*f_26.d[1])-(f_26.u[1]*f_26.d[0]))};
final double[] t_31=f_26.d;
final double t_32=Math.cos(te_28);
final double t_33=Math.cos(fi_29);
final double t_34=Math.sin(te_28);
final double t_35=Math.sin(fi_29);
final double[] d_36=new double[]{((((t_31[0]*t_32)*t_33)+(f_26.u[0]*t_34))+((e_30[0]*t_32)*t_35)),((((t_31[1]*t_32)*t_33)+(f_26.u[1]*t_34))+((e_30[1]*t_32)*t_35)),((((t_31[2]*t_32)*t_33)+(f_26.u[2]*t_34))+((e_30[2]*t_32)*t_35))};
final double R_37=mix(0.8,4.4,sorte());
return new Nasce(d_36,new double[]{(d_36[0]*R_37),(d_36[1]*R_37),(d_36[2]*R_37)});
}
@Override protected void perto(){
final double[] d_38=x_d;
final double[] r_39=x_r;
final double[] u_40=x_u;
final double T_41=m_tempo;
final double c_42=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_43=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double sg_44=((m_vf<0.0)?(-1.0):1.0);
final double man_45=clamp(ou(m_manual,0.0),0.0,1.0);
final F0 co_90=(double[] x_91)->{
return x_91;
};
final F1 dt_50=(double[] a_51,double[] b_52)->{
return (((a_51[0]*b_52[0])+(a_51[1]*b_52[1]))+(a_51[2]*b_52[2]));
};
L_47:for(int i_46=0;i_46<2;i_46++){
final double i_48=i_46;
final Fonte f_49=fonte((int)(i_48));
final double[] pj_53=new double[]{(f_49.d[0]-(d_38[0]*dt_50.f(f_49.d,d_38))),(f_49.d[1]-(d_38[1]*dt_50.f(f_49.d,d_38))),(f_49.d[2]-(d_38[2]*dt_50.f(f_49.d,d_38)))};
final double lp_54=hip(pj_53[0],pj_53[1],pj_53[2]);
final double[] a_55=((lp_54<0.05)?r_39:new double[]{(pj_53[0]/lp_54),(pj_53[1]/lp_54),(pj_53[2]/lp_54)});
final double[] e_56=new double[]{((a_55[1]*d_38[2])-(a_55[2]*d_38[1])),((a_55[2]*d_38[0])-(a_55[0]*d_38[2])),((a_55[0]*d_38[1])-(a_55[1]*d_38[0]))};
final double ab_57=(mix(178.0,62.0,suave(((lp_54-0.15)/0.45)))*(1.0-(0.12*c_42)));
final double[] W_58=new double[]{0.0,((-4.6)*q_43),((3.6*c_42)*sg_44)};
final double Rm_59=(5.6*(1.0+(0.3*man_45)));
final F2 em_74=(double R_75,double te_76)->{
final double k_77=(R_75/5.6);
final double w_78=(k_77*k_77);
final double t_79=Math.cos(te_76);
final double t_80=Math.sin(te_76);
return new double[]{(((f_49.p[0]+(((a_55[0]*t_79)+(e_56[0]*t_80))*R_75))+(W_58[0]*w_78))+(d_38[0]*0.15)),(((f_49.p[1]+(((a_55[1]*t_79)+(e_56[1]*t_80))*R_75))+(W_58[1]*w_78))+(d_38[1]*0.15)),(((f_49.p[2]+(((a_55[2]*t_79)+(e_56[2]*t_80))*R_75))+(W_58[2]*w_78))+(d_38[2]*0.15))};
};
{
double n_60=0.0;
for(;(n_60<4.0);n_60++){
{
final double z_61=((((T_41*0.42)*((1.0+(0.9*man_45))+(0.3*c_42)))+(n_60/4.0))+(i_48*0.13));
final double cy_62=Math.floor(z_61);
final double t_63=(z_61-cy_62);
final double R_64=mix(0.7,Rm_59,t_63);
final double op_65=((Math.min(1.0,(t_63*5.0))*Math.min(1.0,((1.0-t_63)*2.6)))*(0.78+(0.22*man_45)));
final double g_66=(0.17*((1.0+(0.35*t_63))+((0.9*man_45)*(1.0-(t_63*0.4)))));
{
double k_67=0.0;
for(;(k_67<5.0);k_67++){
{
final double id_68=((((cy_62*17.0)+(n_60*5.0))+(k_67*3.0))+(i_48*41.0));
final double p0_71=((-ab_57)+(((2.0*ab_57)*((k_67+0.09)+(0.1*acaso(id_68))))/5.0));
final double p1_72=((-ab_57)+(((2.0*ab_57)*((k_67+0.8)+(0.14*acaso((id_68+0.5)))))/5.0));
final double S_73=Math.max(2.0,Math.ceil(((((p1_72-p0_71)*0.017453292519943295)*R_64)/1.0)));
double[] A_81=em_74.f(R_64,(p0_71*0.017453292519943295));
{
double b_82=0.0;
for(;(b_82<S_73);b_82++){
{
final double te_83=(mix(p0_71,p1_72,((b_82+1.0)/S_73))*0.017453292519943295);
final double[] B_84=em_74.f(R_64,te_83);
final double[] tn_85=new double[]{(((B_84[0]-A_81[0])/2.0)*1.04),(((B_84[1]-A_81[1])/2.0)*1.04),(((B_84[2]-A_81[2])/2.0)*1.04)};
final double lt_86=ou(hip(tn_85[0],tn_85[1],tn_85[2]),1.0);
final double[] t_87=new double[]{((tn_85[1]*d_38[2])-(tn_85[2]*d_38[1])),((tn_85[2]*d_38[0])-(tn_85[0]*d_38[2])),((tn_85[0]*d_38[1])-(tn_85[1]*d_38[0]))};
final double[] no_88=new double[]{(t_87[0]/lt_86),(t_87[1]/lt_86),(t_87[2]/lt_86)};
final double[] M_89=new double[]{((A_81[0]+B_84[0])/2.0),((A_81[1]+B_84[1])/2.0),((A_81[2]+B_84[2])/2.0)};
quad(M_89,tn_85,new double[]{((no_88[0]*g_66)*2.6),((no_88[1]*g_66)*2.6),((no_88[2]*g_66)*2.6)},co_90.f(K3),(op_65*0.13));
quad(M_89,tn_85,new double[]{(no_88[0]*g_66),(no_88[1]*g_66),(no_88[2]*g_66)},co_90.f(K4),(op_65*0.92));
quad(new double[]{(M_89[0]+((no_88[0]*g_66)*0.45)),(M_89[1]+((no_88[1]*g_66)*0.45)),(M_89[2]+((no_88[2]*g_66)*0.45))},tn_85,new double[]{((no_88[0]*g_66)*0.3),((no_88[1]*g_66)*0.3),((no_88[2]*g_66)*0.3)},co_90.f(K5),(op_65*0.8));
A_81=B_84;
}
}
}
if((acaso((id_68+0.3))>0.45)){
{
final double te_92=(mix(p0_71,p1_72,(0.3+(0.5*acaso((id_68+0.7)))))*0.017453292519943295);
final double[] p_93=em_74.f((R_64-(g_66*2.4)),te_92);
final double[] q2_94=em_74.f((R_64-(g_66*2.4)),(te_92+(0.55/R_64)));
final double[] tn_95=new double[]{((q2_94[0]-p_93[0])/2.0),((q2_94[1]-p_93[1])/2.0),((q2_94[2]-p_93[2])/2.0)};
final double lt_96=ou(hip(tn_95[0],tn_95[1],tn_95[2]),1.0);
final double[] t_97=new double[]{((tn_95[1]*d_38[2])-(tn_95[2]*d_38[1])),((tn_95[2]*d_38[0])-(tn_95[0]*d_38[2])),((tn_95[0]*d_38[1])-(tn_95[1]*d_38[0]))};
quad(p_93,tn_95,new double[]{(((t_97[0]/lt_96)*g_66)*0.6),(((t_97[1]/lt_96)*g_66)*0.6),(((t_97[2]/lt_96)*g_66)*0.6)},co_90.f(K6),(op_65*0.6));
}
}
}
}
}
}
}
}
pt(f_49.p,(0.6+(0.1*Math.sin(((T_41*4.0)+i_48)))),co_90.f(K7),(0.1+(0.12*man_45)));
{
double k_98=0.0;
for(;(k_98<12.0);k_98++){
{
final double z_99=((T_41*(0.16+(0.05*acaso(k_98))))+(k_98/12.0));
final double cy_100=Math.floor(z_99);
final double t_101=(z_99-cy_100);
final double s_102=(((k_98*7.0)+(cy_100*13.0))+(i_48*31.0));
final double te_103=((mix((-ab_57),ab_57,acaso(s_102))*0.017453292519943295)*1.05);
final double R_104=mix(1.6,6.3,Math.sqrt(acaso((s_102+0.4))));
final double[] p_105=em_74.f(R_104,te_103);
final double h_106=mix(0.1,0.3,Math.pow(acaso((s_102+0.8)),1.6));
p_105[1]-=(t_101*1.5);
p_105[0]+=(0.18*Math.sin(((T_41*2.0)+(k_98*1.7))));
bolha(p_105,h_106,((Math.min(1.0,(t_101*6.0))*Math.min(1.0,((1.0-t_101)*4.0)))*0.9));
}
}
}
}
final double dp_122=(Double.isNaN(m_tPouso)?9.0:(m_tempo-m_tPouso));
if((dp_122<1.25)){
{
final double F_123=m_fPouso;
final double y_124=(24.32+(alt/0.05859375));
{
double n_125=0.0;
for(;(n_125<3.0);n_125++){
{
final double t_126=((dp_122-(n_125*0.16))/0.92);
if(((t_126<=0.0)||(t_126>=1.0))){
continue;
}
final double R_127=(2.6+(((15.0+(3.0*n_125))*F_123)*(1.0-Math.pow((1.0-t_126),2.1))));
final double op_128=(Math.min(1.0,(t_126*9.0))*Math.pow((1.0-t_126),1.1));
final double g_129=((0.42-(0.08*n_125))*(1.0-(0.35*t_126)));
{
double k_130=0.0;
for(;(k_130<14.0);k_130++){
{
double b_131=0.0;
for(;(b_131<3.0);b_131++){
{
final double te_132=(((((k_130+((b_131+0.5)*0.215))+0.12)+(n_125*0.31))/14.0)*6.283185307179586);
final double[] tn_133=new double[]{(-Math.sin(te_132)),0.0,Math.cos(te_132)};
final double[] no_134=new double[]{Math.cos(te_132),0.0,Math.sin(te_132)};
final double[] p_135=new double[]{(Math.cos(te_132)*R_127),y_124,(Math.sin(te_132)*R_127)};
final double hl_136=(((((R_127*6.283185307179586)/14.0)*0.215)/2.0)*1.05);
quad(p_135,new double[]{(tn_133[0]*hl_136),(tn_133[1]*hl_136),(tn_133[2]*hl_136)},new double[]{((no_134[0]*g_129)*2.0),((no_134[1]*g_129)*2.0),((no_134[2]*g_129)*2.0)},co_90.f(K11),(op_128*0.2));
quad(p_135,new double[]{(tn_133[0]*hl_136),(tn_133[1]*hl_136),(tn_133[2]*hl_136)},new double[]{(no_134[0]*g_129),(no_134[1]*g_129),(no_134[2]*g_129)},co_90.f(K12),(op_128*0.95));
quad(new double[]{(p_135[0]+((no_134[0]*g_129)*0.5)),(y_124-0.02),(p_135[2]+((no_134[2]*g_129)*0.5))},new double[]{(tn_133[0]*hl_136),(tn_133[1]*hl_136),(tn_133[2]*hl_136)},new double[]{((no_134[0]*g_129)*0.3),((no_134[1]*g_129)*0.3),((no_134[2]*g_129)*0.3)},co_90.f(K13),(op_128*0.9));
}
}
}
}
}
}
}
}
{
double k_137=0.0;
for(;(k_137<16.0);k_137++){
{
final double te_138=(((k_137+(acaso(k_137)*0.7))/16.0)*6.283185307179586);
final double R_139=(3.0+(((9.0*F_123)*Math.sqrt((dp_122/1.25)))*(0.5+(0.6*acaso((k_137+3.0))))));
bolha(new double[]{(Math.cos(te_138)*R_139),((y_124-0.4)-((3.2*dp_122)*(0.4+acaso((k_137+7.0))))),(Math.sin(te_138)*R_139)},(0.16+(0.2*acaso((k_137+5.0)))),(Math.min(1.0,(dp_122*8.0))*Math.max(0.0,(1.0-(dp_122/1.25)))));
}
}
}
}
}
}
@Override protected boolean grao(Grao g_140){
final double[] p_141=x_p;
final double t_142=x_t;
final double op_143=x_op;
final double[] r_144=x_r;
final double[] u_145=x_u;
final double[] d_146=x_d;
final double h_147=g_140.r;
final F0 ca_164=(double[] x_165)->{
return x_165;
};
if(((((Math.abs(p_141[0])<5.5)&&(p_141[1]<1.5))&&(p_141[1]>(-10.0)))&&(p_141[2]<(-2.5)))){
return true;
}
if((g_140.s<0.52)){
{
final double[] vr_148=g_140.v;
final double a0_149=Math.atan2((((vr_148[0]*u_145[0])+(vr_148[1]*u_145[1]))+(vr_148[2]*u_145[2])),(((vr_148[0]*r_144[0])+(vr_148[1]*r_144[1]))+(vr_148[2]*r_144[2])));
final double R_150=((1.5+(5.0*g_140.s))+(1.6*t_142));
final double L_151=(0.95*(1.0-(0.35*t_142)));
{
double k_152=0.0;
for(;(k_152<4.0);k_152++){
{
final double te_153=(a0_149+((((((k_152-2.0)+0.5)*L_151)/R_150)/4.0)*2.2));
final double t_154=Math.cos(te_153);
final double t_155=Math.sin(te_153);
final double[] no_156=new double[]{((r_144[0]*t_154)+(u_145[0]*t_155)),((r_144[1]*t_154)+(u_145[1]*t_155)),((r_144[2]*t_154)+(u_145[2]*t_155))};
final double t_157=Math.cos(te_153);
final double t_158=Math.sin(te_153);
final double[] tn_159=new double[]{((u_145[0]*t_157)-(r_144[0]*t_158)),((u_145[1]*t_157)-(r_144[1]*t_158)),((u_145[2]*t_157)-(r_144[2]*t_158))};
final double t_160=Math.cos(a0_149);
final double t_161=Math.sin(a0_149);
final double[] c_162=new double[]{((p_141[0]+(no_156[0]*R_150))-(((r_144[0]*t_160)+(u_145[0]*t_161))*R_150)),((p_141[1]+(no_156[1]*R_150))-(((r_144[1]*t_160)+(u_145[1]*t_161))*R_150)),((p_141[2]+(no_156[2]*R_150))-(((r_144[2]*t_160)+(u_145[2]*t_161))*R_150))};
final double o_163=(op_143*(((t_142>0.5)&&vdd((k_152%2.0)))?(1.0-((t_142-0.5)*2.0)):1.0));
quad(c_162,new double[]{(((tn_159[0]*L_151)/4.0)*1.1),(((tn_159[1]*L_151)/4.0)*1.1),(((tn_159[2]*L_151)/4.0)*1.1)},new double[]{((no_156[0]*h_147)*0.55),((no_156[1]*h_147)*0.55),((no_156[2]*h_147)*0.55)},ca_164.f(K14),(o_163*0.85));
quad(new double[]{(c_162[0]+((no_156[0]*h_147)*0.25)),(c_162[1]+((no_156[1]*h_147)*0.25)),(c_162[2]+((no_156[2]*h_147)*0.25))},new double[]{(((tn_159[0]*L_151)/4.0)*1.1),(((tn_159[1]*L_151)/4.0)*1.1),(((tn_159[2]*L_151)/4.0)*1.1)},new double[]{((no_156[0]*h_147)*0.16),((no_156[1]*h_147)*0.16),((no_156[2]*h_147)*0.16)},ca_164.f(K15),(o_163*0.8));
}
}
}
return true;
}
}
final double e_166=((t_142>0.86)?((t_142-0.86)/0.14):0.0);
bolha_1(p_141,((h_147*(1.0+(0.3*t_142)))*(1.0+e_166)),(op_143*(1.0-e_166)));
return true;
}
}
