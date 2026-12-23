package br.com.galaxico.cliente.armadura.movel;

/** Binóculo articulado, bússola, ponteiros do rádio, antena e descargas do Rastreador da Antena. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Rastreador extends Especial{
private static final String[] K0={"rightDrape","leftDrape"};
private static final double[] K1={-1.0,1.0};
private static final double[] K2={9.0,13.0};
private static final double[] K3={0.2,0.2};
private static final double[] K4={-26.0,14.0,34.0,-4.0};
private static final double[] K5={8.0,-24.0,18.0,40.0};
private static final double[] K6={255.0,140.0,24.0};
private static final double[] K7={255.0,170.0,50.0};
private static final double[] K8={255.0,150.0,30.0};
private static final double[] K9={255.0,190.0,70.0};
private static final double[] K10={255.0,130.0,20.0};
private double m_agVel=Double.NaN;
private double m_ag=Double.NaN;
private double m_esforco=Double.NaN;
private double m_liftD=Double.NaN;
private double m_liftE=Double.NaN;
private double m_descarga=Double.NaN;
private interface F0{void f(double[] a0,double[] a1,double a2,double[] a3,double a4);}
private interface F1{double[] f(double a0);}
Rastreador(){
super(new Cfg(new String[]{"antena"},new double[][]{{7.2,-5.6,-0.2}},new double[][]{{0.62,-0.72,-0.31}},new double[][]{{255.0,227.0,154.0},{255.0,171.0,42.0},{181.0,82.0,12.0}},new double[][]{{255.0,246.0,208.0},{255.0,226.0,150.0}},
3.0,4.5,150.0,new double[]{0.45,0.95},0.2,new double[]{0.35,1.2},3.0,0.08,new double[]{0.15,0.3},1000,0.0055,3.0,130,
10.0,36,new double[]{2.4,5.0},new double[]{0.4,0.85}));
}
private double R9(double a_63,double b_64){
final double s_65=(Math.sin(((a_63*127.1)+(b_64*311.7)))*43758.5453);
return (s_65-Math.floor(s_65));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,ou(m_manual,0.0),7.0);
final double t_2=m_tempo;
final double alvo_3=((((((16.0*Math.sin((t_2*0.62)))+(7.0*Math.sin(((t_2*1.7)+1.0))))-(26.0*m_inercia))+((m_corrida*15.0)*Math.sin((m_relogio*1.3))))+((m_flutua*70.0)*Math.sin((m_relogio*0.55))))+(ou(m_manual,0.0)*38.0));
m_agVel=(ou(m_agVel,0.0)+((((alvo_3-ou(m_ag,0.0))*46.0)-(ou(m_agVel,0.0)*4.2))*dt_1));
m_ag=clamp((ou(m_ag,0.0)+(m_agVel*dt_1)),(-160.0),160.0);
final double e_4=Math.min(1.0,((0.5*m_corrida)+(0.85*m_flutua)));
m_esforco=ap2(ou(m_esforco,0.0),e_4,5.0);
m_liftD=ap2(ou(m_liftD,0.0),suave(((m_v[10]-16.0)/80.0)),14.0);
m_liftE=ap2(ou(m_liftE,0.0),suave(((m_v[14]-16.0)/80.0)),14.0);
}
@Override protected void quadro(){
final double w_5=m_relogio;
final double c_6=m_corrida;
final double f_7=m_flutua;
final double t_8=m_tempo;
final double[] v_9=m_v;
final double a_10=m_abre;
final double g_11=((82.0*a_10)+((1.0-a_10)*(((0.7*Math.sin((t_8*1.75)))+((1.5*c_6)*Math.sin((w_5*2.6))))+((2.2*f_7)*Math.sin((w_5*3.0))))));
final double ex_12=suave((a_10*2.2));
poe("braco_bino",new double[]{g_11,0.0,0.0},null);
poe("binoculo",new double[]{(((-82.0)*a_10)+((1.0-a_10)*(((-1.2)*c_6)*Math.sin(((w_5*2.6)-0.8))))),0.0,0.0},new double[]{0.0,((-0.694)*ex_12),((-0.72)*ex_12)});
poe("haste_bino",new double[]{0.0,0.0,0.0},new double[]{0.0,((-0.694)*ex_12),((-0.72)*ex_12)});
poe("agulha",new double[]{0.0,0.0,m_ag},null);
final double tr_13=m_esforco;
poe("ponteiro",new double[]{0.0,0.0,((((-26.0)+(6.0*Math.sin((t_8*0.9))))+((58.0*tr_13)*(0.75+(0.25*Math.sin((w_5*1.7))))))+(tr_13*((5.0*Math.sin((w_5*7.3)))+(4.0*Math.sin(((w_5*11.1)+1.0))))))},null);
poe("ponteiro_pulso",new double[]{0.0,0.0,((((-18.0)+(7.0*Math.sin(((t_8*0.8)+2.0))))+((50.0*tr_13)*(0.75+(0.25*Math.sin(((w_5*1.5)+1.0))))))+(tr_13*((5.0*Math.sin((w_5*8.1)))+(4.0*Math.sin((w_5*10.3))))))},null);
final double[] t_16=new double[]{m_liftD,m_liftE};
L_15:for(int i_14=0;i_14<2;i_14++){
final String n_17=K0[i_14];
final double s_18=K1[i_14];
final double b_19=K2[i_14];
final double kz_20=K3[i_14];
final double lf_21=t_16[i_14];
{
final double q_22=((s_18<0.0)?1.0:(-1.0));
final double[] Ra_23=giroXYZ((-v_9[(int)(b_19)]),((-v_9[(int)((b_19+2.0))])*q_22),(v_9[(int)((b_19+1.0))]*q_22));
final double ab_24=v_9[(int)((b_19+1.0))];
final double abre_25=((Math.min(ab_24,24.0)*0.85)+((Math.max(0.0,(ab_24-24.0))*kz_20)*((ab_24>24.0)?0.8:1.0)));
final double[] Rw_26=giroXYZ(((-v_9[(int)(b_19)])*0.86),(((-v_9[(int)((b_19+2.0))])*q_22)*0.8),(abre_25*q_22));
final double[] r_27=pega(n_17).r;
final double[] R_28=vezes(vezes(volta(Ra_23),Rw_26),giroXYZ(r_27[0],r_27[1],r_27[2]));
final double[] p_29=new double[]{(6.0*s_18),1.4,0.0};
final double[] d_30=new double[]{((-1.0)*s_18),0.6,0.0};
final double[] M3_31=vezes(volta(Ra_23),Rw_26);
final double[] e_32=new double[]{(Math.atan2(R_28[7],R_28[8])*57.29577951308232),(Math.asin(clamp((-R_28[6]),(-1.0),1.0))*57.29577951308232),(Math.atan2(R_28[3],R_28[0])*57.29577951308232)};
final double[] Rd_33=new double[]{(((M3_31[0]*d_30[0])+(M3_31[1]*d_30[1]))+(M3_31[2]*d_30[2])),(((M3_31[3]*d_30[0])+(M3_31[4]*d_30[1]))+(M3_31[5]*d_30[2])),(((M3_31[6]*d_30[0])+(M3_31[7]*d_30[1]))+(M3_31[8]*d_30[2]))};
final double[] sob_34=new double[]{((0.9*s_18)*lf_21),((-0.35)*lf_21),0.0};
final double[] so_35=new double[]{((Ra_23[0]*sob_34[0])+(Ra_23[3]*sob_34[1])),((Ra_23[1]*sob_34[0])+(Ra_23[4]*sob_34[1])),((Ra_23[2]*sob_34[0])+(Ra_23[5]*sob_34[1]))};
poe(n_17,e_32,new double[]{((d_30[0]-Rd_33[0])+so_35[0]),((d_30[1]-Rd_33[1])+so_35[1]),((d_30[2]-Rd_33[2])+so_35[2])});
}
}
final double l_36=m_liftE;
poe("antena",new double[]{(((((-6.0)*c_6)-(0.25*v_9[0]))+(1.6*Math.sin((t_8*1.9))))+(((2.2*c_6)+(3.0*f_7))*Math.sin((w_5*4.2)))),0.0,(((1.2*Math.sin(((t_8*1.3)+1.0)))+(8.0*l_36))+((2.0*f_7)*Math.sin((w_5*3.7))))},new double[]{(0.7*l_36),((-1.1)*l_36),0.0});
poe("fx_antena",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_37,double i_38){
final double a_39=(sorte()*6.283185307179586);
final double b_40=((sorte()*2.0)-1.0);
final double q_41=Math.sqrt((1.0-(b_40*b_40)));
final double[] e_42=new double[]{(Math.cos(a_39)*q_41),b_40,(Math.sin(a_39)*q_41)};
final double[] t_43=f_37.d;
final double[] d_44=new double[]{((t_43[0]*0.9)+(e_42[0]*0.75)),((t_43[1]*0.9)+(e_42[1]*0.75)),((t_43[2]*0.9)+(e_42[2]*0.75))};
final double l_45=ou(hip(d_44[0],d_44[1],d_44[2]),1.0);
final double[] n_46=new double[]{(d_44[0]/l_45),(d_44[1]/l_45),(d_44[2]/l_45)};
final double r_47=mix(0.4,3.4,sorte());
return new Nasce(n_46,new double[]{(n_46[0]*r_47),(n_46[1]*r_47),(n_46[2]*r_47)});
}
@Override protected void perto(){
final Fonte f_48=fonte(0);
final double T_49=m_tempo;
final double c_50=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_51=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double dn_52=ou(m_descarga,0.0);
final double[] W_53=new double[]{0.0,((-4.4)*q_51),((4.6*c_50)*((m_vf<0.0)?(-1.0):1.0))};
final double[] lado_54=new double[]{((f_48.d[1]*0.2)-(f_48.d[2]*0.6)),((f_48.d[2]*0.77)-(f_48.d[0]*0.2)),((f_48.d[0]*0.6)-(f_48.d[1]*0.77))};
final double ll_55=hip(lado_54[0],lado_54[1],lado_54[2]);
final double[] s1_56=new double[]{(lado_54[0]/ll_55),(lado_54[1]/ll_55),(lado_54[2]/ll_55)};
final double[] s2_57=new double[]{((s1_56[1]*f_48.d[2])-(s1_56[2]*f_48.d[1])),((s1_56[2]*f_48.d[0])-(s1_56[0]*f_48.d[2])),((s1_56[0]*f_48.d[1])-(s1_56[1]*f_48.d[0]))};
final F0 risca_86=(double[] A_87,double[] B_88,double w_89,double[] co_90,double op_91)->{
final double[] t_92=new double[]{(B_88[0]-A_87[0]),(B_88[1]-A_87[1]),(B_88[2]-A_87[2])};
final double[] n_93=new double[]{((x_d[1]*t_92[2])-(x_d[2]*t_92[1])),((x_d[2]*t_92[0])-(x_d[0]*t_92[2])),((x_d[0]*t_92[1])-(x_d[1]*t_92[0]))};
final double l_94=ou(hip(n_93[0],n_93[1],n_93[2]),1.0);
final double[] m_95=new double[]{((A_87[0]+B_88[0])/2.0),((A_87[1]+B_88[1])/2.0),((A_87[2]+B_88[2])/2.0)};
final double[] x_96=new double[]{(t_92[0]*0.54),(t_92[1]*0.54),(t_92[2]*0.54)};
quad(m_95,x_96,new double[]{(((n_93[0]/l_94)*w_89)*3.4),(((n_93[1]/l_94)*w_89)*3.4),(((n_93[2]/l_94)*w_89)*3.4)},K6,(op_91*0.2));
quad(m_95,x_96,new double[]{((n_93[0]/l_94)*w_89),((n_93[1]/l_94)*w_89),((n_93[2]/l_94)*w_89)},co_90,op_91);
};
{
double i_58=0.0;
for(;(i_58<4.0);i_58++){
{
final double z_59=(((T_49*8.5)*(1.0+(0.17*(i_58%3.0))))+(i_58*0.41));
double n_60=Math.floor(z_59);
final double fr_61=(z_59-n_60);
final double sd_62=((n_60*13.0)+(i_58*7.0));
final double vivo_66=((R9(sd_62,1.0)>0.12)?1.0:0.25);
final double op_67=(vivo_66*(0.95-(0.45*fr_61)));
final double ab_68=(K4[(int)((i_58%4.0))]+(24.0*(R9(sd_62,2.0)-0.5)));
final double lt_69=(K5[(int)((i_58%4.0))]+(34.0*(R9(sd_62,3.0)-0.5)));
final double t_70=Math.cos((ab_68*0.017453292519943295));
final double t_71=Math.cos((lt_69*0.017453292519943295));
final double t_72=Math.sin((ab_68*0.017453292519943295));
final double t_73=Math.sin((lt_69*0.017453292519943295));
final double[] dr_74=new double[]{((((f_48.d[0]*t_70)*t_71)+(s1_56[0]*t_72))+(s2_57[0]*t_73)),((((f_48.d[1]*t_70)*t_71)+(s1_56[1]*t_72))+(s2_57[1]*t_73)),((((f_48.d[2]*t_70)*t_71)+(s1_56[2]*t_72))+(s2_57[2]*t_73))};
final double C_75=((4.7*(0.62+(0.5*R9(sd_62,4.0))))*(1.0-(0.12*c_50)));
final F1 em_79=(double s_80)->{
return new double[]{((f_48.p[0]+(((dr_74[0]*C_75)*s_80)*(1.0-((0.45*c_50)*s_80))))+((W_53[0]*s_80)*s_80)),((f_48.p[1]+(((dr_74[1]*C_75)*s_80)*(1.0-((0.45*c_50)*s_80))))+((W_53[1]*s_80)*s_80)),((f_48.p[2]+(((dr_74[2]*C_75)*s_80)*(1.0-((0.45*c_50)*s_80))))+((W_53[2]*s_80)*s_80))};
};
double[] A_76=f_48.p;
{
double h_77=1.0;
for(;(h_77<=6.0);h_77++){
{
final double s_78=(h_77/6.0);
final double[] b_81=em_79.f(s_78);
final double qx_82=(((R9(sd_62,(h_77*3.0))-0.5)*1.15)*((h_77==6.0)?0.6:1.0));
final double qy_83=((R9(sd_62,((h_77*3.0)+1.0))-0.5)*1.15);
final double[] B_84=new double[]{((b_81[0]+(s1_56[0]*qx_82))+(s2_57[0]*qy_83)),((b_81[1]+(s1_56[1]*qx_82))+(s2_57[1]*qy_83)),((b_81[2]+(s1_56[2]*qx_82))+(s2_57[2]*qy_83))};
final double[] co_85=new double[]{255.0,mix(236.0,150.0,s_78),mix(150.0,34.0,s_78)};
risca_86.f(A_76,B_84,(0.075*(1.35-(s_78*0.85))),co_85,(op_67*(1.0-(0.35*s_78))));
if((h_77==3.0)){
{
double[] a_97=B_84;
{
double g_98=1.0;
for(;(g_98<=2.0);g_98++){
{
final double[] D_99=new double[]{(a_97[0]+((((((dr_74[0]*0.5)+((s1_56[0]*(R9(sd_62,(40.0+g_98))-0.5))*2.0))+((s2_57[0]*(R9(sd_62,(50.0+g_98))-0.5))*2.0))+(W_53[0]*0.16))*C_75)*0.17)),(a_97[1]+((((((dr_74[1]*0.5)+((s1_56[1]*(R9(sd_62,(40.0+g_98))-0.5))*2.0))+((s2_57[1]*(R9(sd_62,(50.0+g_98))-0.5))*2.0))+(W_53[1]*0.16))*C_75)*0.17)),(a_97[2]+((((((dr_74[2]*0.5)+((s1_56[2]*(R9(sd_62,(40.0+g_98))-0.5))*2.0))+((s2_57[2]*(R9(sd_62,(50.0+g_98))-0.5))*2.0))+(W_53[2]*0.16))*C_75)*0.17))};
risca_86.f(a_97,D_99,0.0465,K7,(op_67*0.8));
a_97=D_99;
}
}
}
}
}
A_76=B_84;
}
}
}
}
}
}
final double pu_100=(0.8+((0.2*Math.sin((T_49*9.0)))*Math.sin((T_49*3.3))));
pt(f_48.p,0.95,K8,(0.16*pu_100));
pt(f_48.p,0.6,K9,(0.22*pu_100));
{
double n_101=0.0;
for(;(n_101<9.0);n_101++){
{
final double z_102=((T_49*(0.34+(0.07*(n_101%4.0))))+(n_101*0.618));
final double t_103=(z_102-Math.floor(z_102));
final double k_104=((Math.floor(z_102)*17.0)+n_101);
final double R_105=mix(1.4,5.2,R9(k_104,1.0));
double A_106=(((R9(k_104,2.0)-0.5)*150.0)*0.017453292519943295);
final double B_107=(((R9(k_104,3.0)-0.5)*130.0)*0.017453292519943295);
final double s_108=((R_105/5.0)*(0.75+(0.5*t_103)));
final double t_109=Math.cos(A_106);
final double t_110=Math.cos(B_107);
final double t_111=Math.sin(A_106);
final double t_112=Math.sin(B_107);
final double[] p_113=new double[]{((f_48.p[0]+((((((f_48.d[0]*t_109)*t_110)+(s1_56[0]*t_111))+(s2_57[0]*t_112))*R_105)*(0.8+(0.35*t_103))))+((W_53[0]*s_108)*s_108)),((f_48.p[1]+((((((f_48.d[1]*t_109)*t_110)+(s1_56[1]*t_111))+(s2_57[1]*t_112))*R_105)*(0.8+(0.35*t_103))))+((W_53[1]*s_108)*s_108)),((f_48.p[2]+((((((f_48.d[2]*t_109)*t_110)+(s1_56[2]*t_111))+(s2_57[2]*t_112))*R_105)*(0.8+(0.35*t_103))))+((W_53[2]*s_108)*s_108))};
final double pis_114=((R9((k_104+Math.floor((T_49*11.0))),5.0)>0.12)?1.0:0.4);
final double op_115=((Math.min(1.0,(t_103*7.0))*Math.min(1.0,((1.0-t_103)*3.5)))*pis_114);
double h_116=mix(0.15,0.27,R9(k_104,4.0));
pt(p_113,(h_116*1.9),K6,(op_115*0.16));
pt(p_113,h_116,new double[]{255.0,mix(178.0,214.0,R9(k_104,6.0)),mix(44.0,96.0,R9(k_104,7.0))},op_115);
}
}
}
}
@Override protected boolean grao(Grao g_117){
final double pisca_118=((R9((Math.floor((g_117.t*16.0))+Math.floor((g_117.s*997.0))),(g_117.s*31.0))>(0.24+(0.3*x_t)))?1.0:0.18);
final double[] co_119=new double[]{255.0,(220.0-(90.0*x_t)),(120.0-(90.0*x_t))};
if((g_117.s>0.62)){
{
final double n_120=(g_117.s*913.0);
final double a_121=((R9(n_120,1.0)-0.5)*6.28);
final double L_122=(x_h*2.1);
final double t_123=Math.cos(a_121);
final double t_124=Math.sin(a_121);
double[] A_125=new double[]{(x_p[0]-((((x_r[0]*t_123)+(x_u[0]*t_124))*L_122)*1.4)),(x_p[1]-((((x_r[1]*t_123)+(x_u[1]*t_124))*L_122)*1.4)),(x_p[2]-((((x_r[2]*t_123)+(x_u[2]*t_124))*L_122)*1.4))};
{
double i_126=1.0;
for(;(i_126<=3.0);i_126++){
{
final double q_127=(a_121+((R9((n_120+Math.floor((g_117.t*9.0))),(i_126+2.0))-0.5)*2.4));
final double t_128=Math.cos(q_127);
final double t_129=Math.sin(q_127);
final double[] B_130=new double[]{(A_125[0]+(((x_r[0]*t_128)+(x_u[0]*t_129))*L_122)),(A_125[1]+(((x_r[1]*t_128)+(x_u[1]*t_129))*L_122)),(A_125[2]+(((x_r[2]*t_128)+(x_u[2]*t_129))*L_122))};
final double[] x_131=new double[]{((B_130[0]-A_125[0])*0.54),((B_130[1]-A_125[1])*0.54),((B_130[2]-A_125[2])*0.54)};
final double t_132=Math.cos(q_127);
final double t_133=Math.sin(q_127);
final double[] y_134=new double[]{((((x_u[0]*t_132)-(x_r[0]*t_133))*x_h)*0.26),((((x_u[1]*t_132)-(x_r[1]*t_133))*x_h)*0.26),((((x_u[2]*t_132)-(x_r[2]*t_133))*x_h)*0.26)};
final double[] m_135=new double[]{((A_125[0]+B_130[0])/2.0),((A_125[1]+B_130[1])/2.0),((A_125[2]+B_130[2])/2.0)};
quad(m_135,x_131,new double[]{(y_134[0]*3.0),(y_134[1]*3.0),(y_134[2]*3.0)},K10,((x_op*pisca_118)*0.18));
quad(m_135,x_131,y_134,co_119,(x_op*pisca_118));
A_125=B_130;
}
}
}
return true;
}
}
pt(x_p,(x_h*1.8),K10,((x_op*pisca_118)*0.15));
pt(x_p,x_h,x_c,(x_op*pisca_118));
return true;
}
}
