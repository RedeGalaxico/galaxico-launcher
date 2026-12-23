package br.com.galaxico.cliente.armadura.movel;

/** Venezianas, manivela, engrenagem e partículas do Farol Partido. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Farol extends Especial{
private static final double[] K0={2.0,4.0,0.0,1.5,5.2,6.0};
private static final double[] K1={2.5,2.6,2.7,3.2,3.2,2.2};
private static final double[] K2={0.0,0.0,1.0,1.0,1.0,1.0};
private static final double[][] K3={new double[]{-2.7,27.0,-9.0},new double[]{-1.35,10.0,12.0},new double[]{-0.1,-6.0,-16.0},new double[]{1.15,-22.0,8.0},new double[]{2.05,-36.0,-6.0}};
private static final double[] K4={-2.7,-1.35,-0.1,1.15,2.05};
private static final double[] K5={27.0,10.0,-6.0,-22.0,-36.0};
private static final double[] K6={-9.0,12.0,-16.0,8.0,-6.0};
private static final double[] K7={255.0,160.0,40.0};
private double m_capa=Double.NaN;
private double m_capaB=Double.NaN;
private record R0(double[] p,double[] n){}
private interface F0{double[] f(double a0,double a1,double a2);}
private interface F1{void f(String a0,double a1,double a2);}
private interface F2{double[] f(double a0);}
Farol(){
super(new Cfg(new String[]{"farol"},new double[][]{{-8.9,-4.4,1.5}},new double[][]{{-1.0,0.0,0.0}},new double[][]{{255.0,224.0,138.0},{255.0,163.0,38.0},{168.0,72.0,12.0}},new double[][]{{255.0,240.0,196.0},{255.0,226.0,150.0}},
4.0,5.0,200.0,new double[]{0.55,1.1},0.22,new double[]{0.3,0.95},2.8,0.16,new double[]{0.15,0.32},1000,0.0055,3.4,175,
10.0,34,new double[]{2.0,4.6},new double[]{0.5,0.95}));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.09+(0.09*Math.sin((m_tempo*1.05))))),(0.36*m_corrida)),m_flutua),5.5);
final double[] v_2=m_v;
final double a_3=((-v_2[9])*0.017453292519943295);
final double b_4=((-v_2[12])*0.017453292519943295);
final F0 gira_13=(double y_14,double z_15,double q_16)->{
return new double[]{((y_14*Math.cos(q_16))-(z_15*Math.sin(q_16))),((y_14*Math.sin(q_16))+(z_15*Math.cos(q_16)))};
};
final double sol_5=(1.0-suave(((v_2[10]-22.0)/75.0)));
double k_6=0.0;
L_8:for(int i_7=0;i_7<6;i_7++){
final double y0_9=K0[i_7];
final double z0_10=K1[i_7];
final double f_11=K2[i_7];
{
double[] p_12=new double[]{y0_9,z0_10};
if(vdd(f_11)){
{
p_12=gira_13.f(y0_9,z0_10,b_4);
p_12[0]+=4.0;
}
}
p_12=gira_13.f(p_12[0],p_12[1],a_3);
final double Y_17=(p_12[0]+1.5);
if((Y_17>1.2)){
k_6=Math.max(k_6,(Math.atan2((p_12[1]-2.6),Y_17)/0.017453292519943295));
}
}
}
k_6*=sol_5;
m_capa=(Double.isNaN(m_capa)?k_6:(m_capa+((k_6-m_capa)*(1.0-Math.exp(((-((k_6>m_capa)?34.0:9.0))*dt_1))))));
m_capaB=ap2(ou(m_capaB,0.0),m_capa,7.0);
}
@Override protected void quadro(){
final double w_18=m_relogio;
final double c_19=m_corrida;
final double f_20=m_flutua;
final double[] v_21=m_v;
final double g_22=(w_18*20.0);
{
double i_23=0.0;
for(;(i_23<4.0);i_23++){
poe(("veneziana_"+n(i_23)),new double[]{0.0,0.0,((50.0*m_abre)+((((1.1+(5.5*c_19))+(4.0*f_20))*((0.6*Math.sin(((w_18*2.6)-(i_23*1.1))))+(0.4*Math.sin(((w_18*5.2)+(i_23*2.0))))))*Math.min(1.0,(m_abre*3.0))))},null);
}
}
poe("manivela",new double[]{g_22,0.0,0.0},null);
poe("engrenagem",new double[]{0.0,0.0,((-g_22)*1.4)},null);
final double s_24=suave(((v_21[10]-22.0)/75.0));
poe("farol",new double[]{((-0.3)*v_21[0]),0.0,0.0},new double[]{0.0,((-3.1)*s_24),0.0});
pega("capa").r[0]=Math.max(pega("capa").r[0],m_capa);
final F1 cai_25=(String o_26,double k_27,double q_28)->{
final double[] r_29=pega(o_26).r;
poe(o_26,new double[]{((((r_29[0]>0.0)?(r_29[0]*0.55):r_29[0])-(k_27*m_capa))-(q_28*m_capaB)),r_29[1],r_29[2]},new double[]{0.05,0.0,0.0});
};
cai_25.f("capa_meio",0.2,0.1);
cai_25.f("capa_tip",0.26,0.2);
poe("fx_farol",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_30,double i_31){
final double[] k_32=K3[(int)(Math.floor((sorte()*5.0)))];
final double a_33=(k_32[1]*0.017453292519943295);
final double z_34=((sorte()-0.5)*1.5);
final double q_35=mix(0.2,2.4,sorte());
final double[] e_36=new double[]{((f_30.d[1]*f_30.u[2])-(f_30.d[2]*f_30.u[1])),((f_30.d[2]*f_30.u[0])-(f_30.d[0]*f_30.u[2])),((f_30.d[0]*f_30.u[1])-(f_30.d[1]*f_30.u[0]))};
final double t_37=Math.cos(a_33);
final double t_38=Math.sin(a_33);
final double[] d_39=new double[]{(((f_30.d[0]*t_37)-(f_30.u[0]*t_38))+((e_36[0]*z_34)*0.35)),(((f_30.d[1]*t_37)-(f_30.u[1]*t_38))+((e_36[1]*z_34)*0.35)),(((f_30.d[2]*t_37)-(f_30.u[2]*t_38))+((e_36[2]*z_34)*0.35))};
final double l_40=hip(d_39[0],d_39[1],d_39[2]);
return new Nasce(new double[]{(d_39[0]/l_40),(d_39[1]/l_40),(d_39[2]/l_40)},new double[]{(((f_30.u[0]*k_32[0])+(e_36[0]*z_34))+((d_39[0]/l_40)*q_35)),(((f_30.u[1]*k_32[0])+(e_36[1]*z_34))+((d_39[1]/l_40)*q_35)),(((f_30.u[2]*k_32[0])+(e_36[2]*z_34))+((d_39[2]/l_40)*q_35))});
}
@Override protected void perto(){
final Fonte f_41=fonte(0);
final double ab_42=clamp(m_abre,0.0,1.0);
final double c_43=Math.min(1.0,(Math.abs(m_vf)/5.6));
double q_44=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_45=m_tempo;
final double[] e_46=new double[]{((f_41.d[1]*f_41.u[2])-(f_41.d[2]*f_41.u[1])),((f_41.d[2]*f_41.u[0])-(f_41.d[0]*f_41.u[2])),((f_41.d[0]*f_41.u[1])-(f_41.d[1]*f_41.u[0]))};
final double[] W_47=new double[]{0.0,((-4.6)*q_44),((3.6*c_43)*((m_vf<0.0)?(-1.0):1.0))};
final double L_48=((6.4*(0.86+(0.3*ab_42)))*(1.0-(0.3*Math.max(c_43,(Math.abs(q_44)*0.6)))));
L_50:for(int i_49=0;i_49<5;i_49++){
final double h_51=K4[i_49];
final double a0_52=K5[i_49];
final double b0_53=K6[i_49];
final double i_54=i_49;
final double a_55=(((a0_52*(0.85+(0.25*ab_42)))+(1.6*Math.sin(((T_45*0.7)+(i_54*1.9)))))*0.017453292519943295);
final double b_56=((b0_53+(2.0*Math.sin(((T_45*0.5)+i_54))))*0.017453292519943295);
final double t_57=Math.cos(a_55);
final double t_58=Math.sin(a_55);
final double t_59=Math.cos(b_56);
final double t_60=Math.sin(b_56);
final double[] dr_61=new double[]{((((f_41.d[0]*t_57)-(f_41.u[0]*t_58))*t_59)+(e_46[0]*t_60)),((((f_41.d[1]*t_57)-(f_41.u[1]*t_58))*t_59)+(e_46[1]*t_60)),((((f_41.d[2]*t_57)-(f_41.u[2]*t_58))*t_59)+(e_46[2]*t_60))};
final double[] o_62=new double[]{(f_41.p[0]+(f_41.u[0]*h_51)),(f_41.p[1]+(f_41.u[1]*h_51)),(f_41.p[2]+(f_41.u[2]*h_51))};
final double C_63=(L_48*(1.0-(0.07*Math.abs((i_54-2.0)))));
final F2 em_69=(double s_70)->{
return new double[]{((o_62[0]+((dr_61[0]*C_63)*s_70))+((((W_47[0]*s_70)*s_70)*C_63)/6.4)),((o_62[1]+((dr_61[1]*C_63)*s_70))+((((W_47[1]*s_70)*s_70)*C_63)/6.4)),((o_62[2]+((dr_61[2]*C_63)*s_70))+((((W_47[2]*s_70)*s_70)*C_63)/6.4))};
};
final double pu_64=(0.86+(0.14*Math.sin(((T_45*2.3)+(i_54*2.1)))));
final double op_65=(mix(0.44,0.72,ab_42)*pu_64);
final java.util.ArrayList<R0> li_66=new java.util.ArrayList<>();
{
double n_67=0.0;
for(;(n_67<=10.0);n_67++){
{
final double s_68=(n_67/10.0);
final double[] A_71=em_69.f(Math.max(0.0,(s_68-0.02)));
final double[] B_72=em_69.f((s_68+0.02));
final double[] t_73=new double[]{(B_72[0]-A_71[0]),(B_72[1]-A_71[1]),(B_72[2]-A_71[2])};
final double[] nx_74=new double[]{((x_d[1]*t_73[2])-(x_d[2]*t_73[1])),((x_d[2]*t_73[0])-(x_d[0]*t_73[2])),((x_d[0]*t_73[1])-(x_d[1]*t_73[0]))};
final double l_75=ou(hip(nx_74[0],nx_74[1],nx_74[2]),1.0);
final double w_76=(mix(0.14,0.78,s_68)*(0.85+(0.4*ab_42)));
li_66.add(new R0(em_69.f(s_68),new double[]{((nx_74[0]/l_75)*w_76),((nx_74[1]/l_75)*w_76),((nx_74[2]/l_75)*w_76)}));
}
}
}
{
double n_77=0.0;
for(;(n_77<10.0);n_77++){
{
final double s_78=((n_77+0.5)/10.0);
final R0 A_79=li_66.get((int)(n_77));
final R0 B_80=li_66.get((int)((n_77+1.0)));
final double fd_81=Math.pow((1.0-s_78),1.2);
{
double q_82=0.0;
for(;(q_82<5.0);q_82++){
{
final double c0_83=((((q_82+0.5)/5.0)*2.0)-1.0);
final double[] x_84=new double[]{((((B_80.p()[0]+(B_80.n()[0]*c0_83))-A_79.p()[0])-(A_79.n()[0]*c0_83))/2.0),((((B_80.p()[1]+(B_80.n()[1]*c0_83))-A_79.p()[1])-(A_79.n()[1]*c0_83))/2.0),((((B_80.p()[2]+(B_80.n()[2]*c0_83))-A_79.p()[2])-(A_79.n()[2]*c0_83))/2.0)};
final double[] y_85=new double[]{(((A_79.n()[0]+B_80.n()[0])/2.0)/5.0),(((A_79.n()[1]+B_80.n()[1])/2.0)/5.0),(((A_79.n()[2]+B_80.n()[2])/2.0)/5.0)};
final double m_86=(1.0-Math.abs(c0_83));
final double[] co_87=new double[]{mix(255.0,236.0,s_78),mix(mix(190.0,224.0,m_86),mix(130.0,160.0,m_86),s_78),mix(mix(70.0,150.0,m_86),40.0,s_78)};
quad(new double[]{(((A_79.p()[0]+B_80.p()[0])+((A_79.n()[0]+B_80.n()[0])*c0_83))/2.0),(((A_79.p()[1]+B_80.p()[1])+((A_79.n()[1]+B_80.n()[1])*c0_83))/2.0),(((A_79.p()[2]+B_80.p()[2])+((A_79.n()[2]+B_80.n()[2])*c0_83))/2.0)},x_84,y_85,co_87,((op_65*fd_81)*(0.45+(0.85*m_86))));
}
}
}
}
}
}
}
{
double n_88=0.0;
for(;(n_88<14.0);n_88++){
{
final double z_89=((T_45*(0.16+(0.05*(n_88%3.0))))+(n_88*0.618));
final double t_90=(z_89-Math.floor(z_89));
final double k_91=((Math.floor(z_89)*7.0)+n_88);
final double s1_92=(Math.abs((Math.sin((k_91*12.9898))*43758.5453))%1.0);
final double s2_93=(Math.abs((Math.sin((k_91*78.233))*12543.123))%1.0);
final double s3_94=(Math.abs((Math.sin((k_91*37.719))*24634.634))%1.0);
final double R_95=mix(0.9,5.4,s1_92);
final double Y_96=(mix((-5.2),3.6,s2_93)-(t_90*1.3));
final double Z_97=mix((-2.4),2.4,s3_94);
final double s_98=(R_95/6.4);
final double[] p_99=new double[]{((((f_41.p[0]+(f_41.d[0]*(R_95+(t_90*0.7))))+(f_41.u[0]*Y_96))+(e_46[0]*Z_97))+((W_47[0]*s_98)*s_98)),((((f_41.p[1]+(f_41.d[1]*(R_95+(t_90*0.7))))+(f_41.u[1]*Y_96))+(e_46[1]*Z_97))+((W_47[1]*s_98)*s_98)),((((f_41.p[2]+(f_41.d[2]*(R_95+(t_90*0.7))))+(f_41.u[2]*Y_96))+(e_46[2]*Z_97))+((W_47[2]*s_98)*s_98))};
final double op_100=(Math.min(1.0,(t_90*5.0))*Math.min(1.0,((1.0-t_90)*3.0)));
final double h_101=(mix(0.12,0.24,((s1_92*7.0)%1.0))*(1.0+(0.25*ab_42)));
final double g_102=(0.25*Math.sin(((T_45*0.8)+n_88)));
final double t_103=Math.cos(g_102);
final double t_104=Math.sin(g_102);
final double[] x_105=new double[]{(((x_r[0]*t_103)+(x_u[0]*t_104))*h_101),(((x_r[1]*t_103)+(x_u[1]*t_104))*h_101),(((x_r[2]*t_103)+(x_u[2]*t_104))*h_101)};
final double t_106=Math.cos(g_102);
final double t_107=Math.sin(g_102);
final double[] y_108=new double[]{(((x_u[0]*t_106)-(x_r[0]*t_107))*h_101),(((x_u[1]*t_106)-(x_r[1]*t_107))*h_101),(((x_u[2]*t_106)-(x_r[2]*t_107))*h_101)};
quad(p_99,new double[]{(x_105[0]*1.9),(x_105[1]*1.9),(x_105[2]*1.9)},new double[]{(y_108[0]*1.9),(y_108[1]*1.9),(y_108[2]*1.9)},K7,(op_100*0.2));
quad(p_99,x_105,y_108,new double[]{255.0,mix(236.0,180.0,s3_94),mix(150.0,60.0,s3_94)},op_100);
}
}
}
}
@Override protected boolean grao(Grao g_109){
final double[] vr_110=new double[]{(g_109.v[0]-vel[0]),(g_109.v[1]-vel[1]),(g_109.v[2]-vel[2])};
final double s_111=(((vr_110[0]*x_r[0])+(vr_110[1]*x_r[1]))+(vr_110[2]*x_r[2]));
final double w_112=(((vr_110[0]*x_u[0])+(vr_110[1]*x_u[1]))+(vr_110[2]*x_u[2]));
final double m_113=hip(s_111,w_112);
final double R_114=Math.min(3.4,((m_113-90.0)*0.0055));
if((R_114>(x_h*1.4))){
{
final double[] x_115=new double[]{(((x_r[0]*s_111)+(x_u[0]*w_112))/m_113),(((x_r[1]*s_111)+(x_u[1]*w_112))/m_113),(((x_r[2]*s_111)+(x_u[2]*w_112))/m_113)};
final double[] y_116=new double[]{((((-x_r[0])*w_112)+(x_u[0]*s_111))/m_113),((((-x_r[1])*w_112)+(x_u[1]*s_111))/m_113),((((-x_r[2])*w_112)+(x_u[2]*s_111))/m_113)};
quad(x_p,new double[]{(x_115[0]*R_114),(x_115[1]*R_114),(x_115[2]*R_114)},new double[]{((y_116[0]*x_h)*0.62),((y_116[1]*x_h)*0.62),((y_116[2]*x_h)*0.62)},x_c,(x_op*0.85));
return true;
}
}
final double a_117=(((g_109.s-0.5)*1.4)+((((g_109.s>0.5)?1.0:(-1.0))*x_t)*1.3));
final double t_118=Math.cos(a_117);
final double t_119=Math.sin(a_117);
final double[] x_120=new double[]{(((x_r[0]*t_118)+(x_u[0]*t_119))*x_h),(((x_r[1]*t_118)+(x_u[1]*t_119))*x_h),(((x_r[2]*t_118)+(x_u[2]*t_119))*x_h)};
final double t_121=Math.cos(a_117);
final double t_122=Math.sin(a_117);
final double[] y_123=new double[]{(((x_u[0]*t_121)-(x_r[0]*t_122))*x_h),(((x_u[1]*t_121)-(x_r[1]*t_122))*x_h),(((x_u[2]*t_121)-(x_r[2]*t_122))*x_h)};
quad(x_p,new double[]{(x_120[0]*1.8),(x_120[1]*1.8),(x_120[2]*1.8)},new double[]{(y_123[0]*1.8),(y_123[1]*1.8),(y_123[2]*1.8)},x_c,(x_op*0.16));
quad(x_p,x_120,y_123,x_c,x_op);
return true;
}
}
