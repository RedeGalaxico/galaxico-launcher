package br.com.galaxico.cliente.armadura.movel;

/** Viseira, bico, pistão, mangueira e faíscas do Mestre da Queda. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class MestreQueda extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final double[] K3={-5.45,1.7,-3.95};
private static final double[] K4={-6.55,5.0,-3.0};
private static final double[] K5={-5.25,10.4,3.35};
private static final double[] K6={0.88,0.02,0.47};
private static final double[] K7={-3.55,8.42,4.45};
private static final double[][] K8={new double[]{-0.24034487074999955,0.01949757750000103,0.004566965312499782},new double[]{-0.17545862074999885,0.04479507749999989,0.002053527812499567},new double[]{-0.11954612075000082,0.06638007749999986,-0.0013083471874999475},new double[]{-0.07260737074999746,0.08425257749999737,-0.005518659687501426},new double[]{-0.034642370750001206,0.09841257750000132,-0.01057740968749954},new double[]{-0.005651120750000516,0.10886007750000104,-0.016484597187500505},new double[]{0.014366379250000172,0.11559507750000009,-0.02324022218750077},new double[]{0.02541012924999997,0.11861757750000024,-0.030844284687500334},new double[]{0.027480129249999763,0.11792757749999971,-0.039296784687500086},new double[]{0.020576379249998666,0.11352507750000207,-0.04859772218749914},new double[]{0.004698879249999344,0.1054100775000002,-0.05874709718750015},new double[]{-0.02015237075000087,0.09358257749999943,-0.06974490968750047},new double[]{-0.05397737074999931,0.07804257749999977,-0.08159115968750008},new double[]{-0.09677612074999953,0.05879007749999943,-0.09428584718750033},new double[]{-0.14854862074999975,0.03582507750000019,-0.10782897218750032},new double[]{-0.20929487074999908,0.009147577499998505,-0.12222053468750049}};
private static final double[] K9={255.0,190.0,96.0};
private static final double[] K10={255.0,238.0,196.0};
private static final double[] K11={255.0,140.0,40.0};
private static final double[] K12={255.0,236.0,190.0};
private static final double[] K13={255.0,244.0,214.0};
private static final double[] K14={255.0,120.0,30.0};
private static final double[] K15={-9.6,7.6,-1.3};
private static final double[] K16={255.0,130.0,30.0};
private static final double[] K17={255.0,190.0,90.0};
private static final double[] K18={158.0,150.0,160.0};
private static final double[] K19={150.0,143.0,152.0};
private static final double[][] K20={new double[]{255.0,246.0,220.0},new double[]{255.0,190.0,90.0},new double[]{255.0,124.0,34.0},new double[]{206.0,48.0,24.0},new double[]{120.0,26.0,20.0}};
private static final double[] K21={255.0,100.0,24.0};
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private double m_mang=Double.NaN;
private record R0(double[] a0,double[] a1,double a2,double a3){}
private interface F0{double[] f(double a0);}
MestreQueda(){
super(new Cfg(new String[]{"bico"},new double[][]{{-9.05,12.35,-0.95}},new double[][]{{0.0,1.0,0.0}},new double[][]{{255.0,240.0,204.0},{255.0,154.0,46.0},{196.0,50.0,26.0}},new double[][]{{255.0,244.0,214.0},{255.0,222.0,150.0}},
9.0,9.0,190.0,new double[]{0.6,1.25},0.16,new double[]{0.7,2.1},1.7,0.0,new double[]{0.13,0.25},1000,0.0055,2.4,170,
10.0,46,new double[]{2.4,6.0},new double[]{0.45,0.95}));
}
private double acaso(double k_68){
final double s_69=(Math.sin(((k_68*127.1)+11.7))*43758.5453);
return (s_69-Math.floor(s_69));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,ou(m_manual,0.0),7.0);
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
final double[] v_3=m_v;
poe("viseira",new double[]{(153.0*suave(a_2)),0.0,0.0},new double[]{0.0,(0.6*suave(a_2)),0.0});
final double b_4=suave(clamp(((a_2*1.6)-0.4),0.0,1.0));
poe("bico",new double[]{0.0,0.0,0.0},new double[]{0.0,b_4,0.0});
{
double i_5=0.0;
for(;(i_5<3.0);i_5++){
poe(("aleta_"+n(i_5)),new double[]{0.0,0.0,0.0},new double[]{0.0,((0.12+(0.3*i_5))*b_4),0.0});
}
}
L_7:for(int i_6=0;i_6<2;i_6++){
final double l_8=K0[i_6];
final double s_9=K1[i_6];
final String n_10=K2[i_6];
{
final double L_11=clamp((v_3[(int)(((9.0+(l_8*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_12=pega(n_10).r;
final double q_13=(suave(((v_3[(int)((12.0+(l_8*4.0)))]-18.0)/85.0))*(1.0-suave((L_11/60.0))));
poe(n_10,new double[]{r_12[0],r_12[1],(r_12[2]-((0.4*L_11)*s_9))},new double[]{((((-0.004)*L_11)-(0.35*q_13))*s_9),((0.034*L_11)+(0.35*q_13)),(0.15*q_13)});
}
}
{
final double s_14=suave(((v_3[12]-18.0)/85.0));
final double[] D_15=loc(pivo("rightDrape"),pega("rightDrape"));
final double[] t_16=new double[]{((-0.1)*s_14),((-1.7)*s_14),((-0.3)*s_14)};
final double[] A_17=ap(D_15,K3);
final double[] Q_18=new double[]{((-6.55)+t_16[0]),(5.0+t_16[1]),((-3.0)+t_16[2])};
poe("pistao_pe",new double[]{0.0,0.0,0.0},t_16);
poe("pistao_haste",euler(levaDir(men(K3,K4),men(A_17,Q_18))),null);
poe("pistao_camisa",euler(levaDir(men(K4,K3),men(ap(inv(D_15),Q_18),K3))),null);
}
{
final double[] M_19=mul(inv(loc(pivo("armorBody"),pega("armorBody"))),mul(loc(pivo("armorRightArm"),pega("armorRightArm")),loc(pivo("rightForearm"),pega("rightForearm"))));
final double[] e_20=ap(M_19,K5);
final double[] n_21=vet(M_19,K6);
final double[] t_22=men(e_20,K7);
final double d_23=hip(t_22[0],t_22[1],t_22[2]);
final double k_24=clamp((0.4*d_23),2.3,3.4);
final double[] c1_25=new double[]{((-3.55)+((-1.0)*k_24)),(8.42+(0.02*k_24)),(4.45+(0.02*k_24))};
final double t_26=clamp((0.3*d_23),2.3,2.9);
final double[] c2_27=new double[]{(e_20[0]+(n_21[0]*t_26)),(e_20[1]+(n_21[1]*t_26)),(e_20[2]+(n_21[2]*t_26))};
final java.util.ArrayList<double[]> S_28=new java.util.ArrayList<>();
final java.util.ArrayList<Double> L_29=new java.util.ArrayList<>();
L_29.add(0.0);
{
double i_30=0.0;
for(;(i_30<=52.0);i_30++){
{
final double t_31=(i_30/52.0);
final double u_32=(1.0-t_31);
final double[] p_33=new double[]{((((((u_32*u_32)*u_32)*(-3.55))+((((3.0*u_32)*u_32)*t_31)*c1_25[0]))+((((3.0*u_32)*t_31)*t_31)*c2_27[0]))+(((t_31*t_31)*t_31)*e_20[0])),((((((u_32*u_32)*u_32)*8.42)+((((3.0*u_32)*u_32)*t_31)*c1_25[1]))+((((3.0*u_32)*t_31)*t_31)*c2_27[1]))+(((t_31*t_31)*t_31)*e_20[1])),((((((u_32*u_32)*u_32)*4.45)+((((3.0*u_32)*u_32)*t_31)*c1_25[2]))+((((3.0*u_32)*t_31)*t_31)*c2_27[2]))+(((t_31*t_31)*t_31)*e_20[2]))};
final double w_34=((((suave(((4.6-Math.abs(p_33[2]))/1.6))*suave(((14.5-p_33[1])/1.5)))*suave(((p_33[1]-3.0)/2.0)))*Math.min(1.0,((1.0-t_31)*5.0)))*Math.min(1.0,(t_31*6.0)));
if((p_33[0]>(-5.7))){
p_33[0]+=(((-5.7)-p_33[0])*w_34);
}
S_28.add(p_33);
if(vdd(i_30)){
final double[] t_35=men(p_33,S_28.get((int)((i_30-1.0))));
L_29.add((L_29.get((int)((i_30-1.0)))+hip(t_35[0],t_35[1],t_35[2])));
}
}
}
}
final F0 em_39=(double x_40)->{
x_40=clamp(x_40,0.0,(L_29.get(52)-0.000001));
double i_41=0.0;
while((L_29.get((int)((i_41+1.0)))<x_40)){
i_41++;
}
final double q_42=((x_40-L_29.get((int)(i_41)))/ou((L_29.get((int)((i_41+1.0)))-L_29.get((int)(i_41))),1.0));
final double[] t_43=S_28.get((int)(i_41));
return new double[]{(t_43[0]+((S_28.get((int)((i_41+1.0)))[0]-t_43[0])*q_42)),(t_43[1]+((S_28.get((int)((i_41+1.0)))[1]-t_43[1])*q_42)),(t_43[2]+((S_28.get((int)((i_41+1.0)))[2]-t_43[2])*q_42))};
};
final double T_36=L_29.get(52);
m_mang=T_36;
{
double i_37=0.0;
for(;(i_37<16.0);i_37++){
{
double x_38=(((i_37+0.5)/16.0)*T_36);
final double[] p_44=em_39.f(x_38);
final double[] g_45=men(em_39.f((x_38+0.45)),em_39.f((x_38-0.45)));
poe(("mangueira_"+n(i_37)),euler(levaDir(K8[(int)(i_37)],g_45)),men(p_44,pivo(("mangueira_"+n(i_37)))));
}
}
}
}
}
@Override protected Nasce nasce(Fonte f_46,double i_47){
final double a_48=(sorte()*6.283);
final double b_49=((Math.pow(sorte(),0.7)*38.0)*0.017453292519943295);
final double[] d_50=f_46.d;
final double[] x_51=un(((Math.abs(d_50[1])<0.9)?new double[]{d_50[2],0.0,(-d_50[0])}:new double[]{(1.0-(d_50[0]*d_50[0])),(0.0-(d_50[1]*d_50[0])),(0.0-(d_50[2]*d_50[0]))}));
final double[] z_52=new double[]{((d_50[1]*x_51[2])-(d_50[2]*x_51[1])),((d_50[2]*x_51[0])-(d_50[0]*x_51[2])),((d_50[0]*x_51[1])-(d_50[1]*x_51[0]))};
final double t_53=Math.cos(b_49);
final double t_54=Math.cos(a_48);
final double t_55=Math.sin(a_48);
final double t_56=Math.sin(b_49);
return new Nasce(new double[]{((d_50[0]*t_53)+(((x_51[0]*t_54)+(z_52[0]*t_55))*t_56)),((d_50[1]*t_53)+(((x_51[1]*t_54)+(z_52[1]*t_55))*t_56)),((d_50[2]*t_53)+(((x_51[2]*t_54)+(z_52[2]*t_55))*t_56))},new double[]{(d_50[0]*0.3),(d_50[1]*0.3),(d_50[2]*0.3)});
}
@Override protected void perto(){
final Fonte f_57=fonte(0);
final double c_58=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_59=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_60=m_tempo;
final double[] d_61=f_57.d;
final double ab_62=clamp(m_abre,0.0,1.0);
final double[] x_63=un(((Math.abs(d_61[1])<0.9)?new double[]{d_61[2],0.0,(-d_61[0])}:new double[]{(1.0-(d_61[0]*d_61[0])),(0.0-(d_61[1]*d_61[0])),(0.0-(d_61[2]*d_61[0]))}));
final double[] z_64=new double[]{((d_61[1]*x_63[2])-(d_61[2]*x_63[1])),((d_61[2]*x_63[0])-(d_61[0]*x_63[2])),((d_61[0]*x_63[1])-(d_61[1]*x_63[0]))};
final double C_65=((6.6*(1.0-(0.25*Math.max(Math.abs(c_58),Math.abs(q_59)))))*(1.0+(0.2*ab_62)));
final java.util.ArrayList<R0> lista_66=new java.util.ArrayList<>();
{
double n_67=0.0;
for(;(n_67<46.0);n_67++){
{
final double t0_70=(((T_60*1.5)*(0.75+(0.5*acaso(n_67))))+(n_67*0.618));
final double k_71=((Math.floor(t0_70)*61.0)+n_67);
final double s_72=(t0_70-Math.floor(t0_70));
final double a_73=(acaso(k_71)*6.283);
final double b_74=((Math.pow(acaso((k_71+0.3)),0.8)*34.0)*0.017453292519943295);
final double al_75=mix(0.62,1.08,acaso((k_71+0.6)));
final double t_76=Math.cos(b_74);
final double t_77=Math.cos(a_73);
final double t_78=Math.sin(a_73);
final double t_79=Math.sin(b_74);
final double[] dr_80=new double[]{((d_61[0]*t_76)+(((x_63[0]*t_77)+(z_64[0]*t_78))*t_79)),((d_61[1]*t_76)+(((x_63[1]*t_77)+(z_64[1]*t_78))*t_79)),((d_61[2]*t_76)+(((x_63[2]*t_77)+(z_64[2]*t_78))*t_79))};
final F0 em_81=(double w_82)->{
return new double[]{(f_57.p[0]+(((dr_80[0]*C_65)*al_75)*w_82)),((f_57.p[1]+(((dr_80[1]*C_65)*al_75)*w_82))+((((1.5*w_82)*w_82)*(1.0-Math.max(0.0,q_59)))-(((6.0*q_59)*w_82)*w_82))),((f_57.p[2]+(((dr_80[2]*C_65)*al_75)*w_82))+(((5.4*c_58)*w_82)*w_82))};
};
lista_66.add(new R0(em_81.f(s_72),men(em_81.f((s_72+0.03)),em_81.f(s_72)),s_72,acaso((k_71+0.9))));
}
}
}
{
double n_83=0.0;
for(;(n_83<7.0);n_83++){
{
final double a_84=((((n_83-3.0)*9.0)*0.017453292519943295)+(0.05*Math.sin(((T_60*31.0)+(n_83*2.0)))));
final double t_85=Math.cos(a_84);
final double t_86=Math.abs((((d_61[0]*x_r[0])+(d_61[1]*x_r[1]))+(d_61[2]*x_r[2])));
final double t_87=Math.sin(a_84);
final double[] dr_88=new double[]{((d_61[0]*t_85)+(((x_r[0]*(1.0-t_86))+(x_u[0]*(((d_61[0]*x_r[0])+(d_61[1]*x_r[1]))+(d_61[2]*x_r[2]))))*t_87)),((d_61[1]*t_85)+(((x_r[1]*(1.0-t_86))+(x_u[1]*(((d_61[0]*x_r[0])+(d_61[1]*x_r[1]))+(d_61[2]*x_r[2]))))*t_87)),((d_61[2]*t_85)+(((x_r[2]*(1.0-t_86))+(x_u[2]*(((d_61[0]*x_r[0])+(d_61[1]*x_r[1]))+(d_61[2]*x_r[2]))))*t_87))};
final double l_89=((0.55+(0.35*acaso((n_83+(Math.floor((T_60*14.0))*9.0)))))*(vdd((n_83%2.0))?0.8:1.1));
final double[] W_90=new double[]{0.0,((-q_59)*0.5),(c_58*0.5)};
final double[] e_91=un(new double[]{(dr_88[0]+(W_90[0]*0.6)),(dr_88[1]+(W_90[1]*0.6)),(dr_88[2]+(W_90[2]*0.6))});
final double[] s_92=new double[]{(((e_91[0]*x_r[0])+(e_91[1]*x_r[1]))+(e_91[2]*x_r[2])),(((e_91[0]*x_u[0])+(e_91[1]*x_u[1]))+(e_91[2]*x_u[2]))};
final double m_93=ou(hip(s_92[0],s_92[1]),1.0);
quad(new double[]{(f_57.p[0]+(e_91[0]*(l_89+0.1))),(f_57.p[1]+(e_91[1]*(l_89+0.1))),(f_57.p[2]+(e_91[2]*(l_89+0.1)))},new double[]{(e_91[0]*l_89),(e_91[1]*l_89),(e_91[2]*l_89)},new double[]{(((((-x_r[0])*s_92[1])+(x_u[0]*s_92[0]))/m_93)*0.075),(((((-x_r[1])*s_92[1])+(x_u[1]*s_92[0]))/m_93)*0.075),(((((-x_r[2])*s_92[1])+(x_u[2]*s_92[0]))/m_93)*0.075)},(vdd((n_83%2.0))?K9:K10),0.85);
}
}
}
pt(f_57.p,0.62,K11,0.22);
pt(f_57.p,0.3,K12,0.9);
L_95:for(int i_94=0;i_94<lista_66.size();i_94++){
final R0 t_96=lista_66.get(i_94);
{
final double[] a_97=new double[]{(((t_96.a1()[0]*x_r[0])+(t_96.a1()[1]*x_r[1]))+(t_96.a1()[2]*x_r[2])),(((t_96.a1()[0]*x_u[0])+(t_96.a1()[1]*x_u[1]))+(t_96.a1()[2]*x_u[2]))};
final double m_98=ou(hip(a_97[0],a_97[1]),1.0);
final double[] ex_99=new double[]{(((x_r[0]*a_97[0])+(x_u[0]*a_97[1]))/m_98),(((x_r[1]*a_97[0])+(x_u[1]*a_97[1]))/m_98),(((x_r[2]*a_97[0])+(x_u[2]*a_97[1]))/m_98)};
final double[] ey_100=new double[]{((((-x_r[0])*a_97[1])+(x_u[0]*a_97[0]))/m_98),((((-x_r[1])*a_97[1])+(x_u[1]*a_97[0]))/m_98),((((-x_r[2])*a_97[1])+(x_u[2]*a_97[0]))/m_98)};
final double h_101=(mix(0.07,0.135,t_96.a2())*(0.75+(0.6*t_96.a3())));
final double op_102=(Math.min(1.0,(t_96.a2()*9.0))*Math.min(1.0,((1.0-t_96.a2())*4.0)));
final double[] co_103=((t_96.a3()>0.66)?K13:((t_96.a3()>0.3)?new double[]{255.0,mix(196.0,150.0,t_96.a2()),mix(96.0,52.0,t_96.a2())}:new double[]{mix(255.0,232.0,t_96.a2()),mix(150.0,92.0,t_96.a2()),40.0}));
quad(t_96.a0(),new double[]{((ex_99[0]*h_101)*3.2),((ex_99[1]*h_101)*3.2),((ex_99[2]*h_101)*3.2)},new double[]{((ey_100[0]*h_101)*2.2),((ey_100[1]*h_101)*2.2),((ey_100[2]*h_101)*2.2)},K14,(op_102*0.16));
quad(t_96.a0(),new double[]{((ex_99[0]*h_101)*1.75),((ex_99[1]*h_101)*1.75),((ex_99[2]*h_101)*1.75)},new double[]{(ey_100[0]*h_101),(ey_100[1]*h_101),(ey_100[2]*h_101)},co_103,op_102);
}
}
if((ab_62>0.05)){
{
final double[] o_104=matriz("bico");
final double[] p_105=ap(o_104,K15);
pt(p_105,1.9,K16,(0.16*ab_62));
pt(p_105,1.1,K17,(0.2*ab_62));
}
}
{
double n_106=0.0;
for(;(n_106<15.0);n_106++){
{
final double z0_107=((T_60*0.42)+(n_106/15.0));
final double s_108=(z0_107-Math.floor(z0_107));
final double w_109=(s_108*(1.0-(0.45*Math.abs(c_58))));
final double y_110=(((-6.4)*w_109)-((q_59>0.0)?((4.0*q_59)*s_108):0.0));
final double on_111=((0.62*Math.sin(((s_108*8.2)-(T_60*0.35))))*Math.min(1.0,(s_108*3.0)));
final double t_112=Math.pow(s_108,0.6);
final double t_113=Math.pow(s_108,1.25);
final double t_114=Math.sin(((s_108*6.0)+(T_60*0.5)));
final double[] p_115=new double[]{(f_57.p[0]+((-1.0)*((0.8+(3.0*t_112))+on_111))),((f_57.p[1]+(0.0*((0.8+(3.0*t_112))+on_111)))+(y_110-0.1)),((f_57.p[2]+(0.0*((0.8+(3.0*t_112))+on_111)))+(((7.5*c_58)*t_113)+(0.25*t_114)))};
final double h_116=(0.27+(0.2*s_108));
final double op_117=((0.24*Math.min(1.0,(s_108*8.0)))*Math.min(1.0,((1.0-s_108)*2.6)));
pt(p_115,(h_116*1.25),K18,(op_117*0.8));
pt(p_115,h_116,K18,(op_117*1.25));
}
}
}
}
@Override protected boolean grao(Grao g_118){
final double chao_119=(24.35+(alt/0.05859375));
final boolean estouro_120=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-g_118.t)-m_tPouso))<0.022))&&(hip(g_118.v[0],g_118.v[2])>4.0));
final double T_121=g_118.t;
if((!(estouro_120)&&(g_118.s<0.2))){
{
final double s_122=(g_118.s/0.2);
double y_123=(x_p[1]-((12.8*T_121)*(0.7+(0.6*s_122))));
final double H_124=(mix(0.32,1.25,Math.sqrt(x_t))*(0.8+(0.5*s_122)));
final double op_125=((0.17*Math.min(1.0,(T_121*9.0)))*(1.0-x_t));
final double a_126=((s_122*3.0)+((x_t*(s_122-0.5))*2.0));
{
double k_127=0.0;
for(;(k_127<3.0);k_127++){
{
final double w_128=(a_126+(k_127*2.1));
final double t_129=Math.cos(w_128);
final double t_130=Math.sin(w_128);
final double[] q_131=new double[]{(x_p[0]+((((x_r[0]*t_129)+(x_u[0]*t_130))*H_124)*0.55)),(y_123+((((x_r[1]*t_129)+(x_u[1]*t_130))*H_124)*0.55)),(x_p[2]+((((x_r[2]*t_129)+(x_u[2]*t_130))*H_124)*0.55))};
pt(q_131,(H_124*(1.0-(0.16*k_127))),K19,op_125);
}
}
}
return true;
}
}
double y_132=0;
double vy_133=0;
final double[] x_134=x_p.clone();
final double nas_135=Math.min(1.0,(T_121*20.0));
if(estouro_120){
{
final double v1_136=(26.0+(70.0*((g_118.s*7.0)%1.0)));
final double tt_137=T_121;
y_132=(chao_119-Math.max(0.0,((v1_136*tt_137)-((110.93333333333334*tt_137)*tt_137))));
vy_133=(-(v1_136-(221.86666666666667*tt_137)));
if((y_132>=chao_119)){
vy_133=0.0;
}
}
}
else{
{
final double alt_138=Math.max(0.05,(chao_119-x_p[1]));
final double tb_139=Math.sqrt(((2.0*alt_138)/221.86666666666667));
if((T_121<tb_139)){
{
y_132=(x_p[1]+((110.93333333333334*T_121)*T_121));
vy_133=(221.86666666666667*T_121);
}
}
else{
{
final double v1_140=((84.30933333333334*tb_139)*(0.6+(0.8*((g_118.s*13.0)%1.0))));
final double dt_141=(T_121-tb_139);
final double s_142=((v1_140*dt_141)-((110.93333333333334*dt_141)*dt_141));
y_132=(chao_119-Math.max(0.0,s_142));
vy_133=((s_142>0.0)?(-(v1_140-(221.86666666666667*dt_141))):0.0);
}
}
vy_133+=g_118.v[1];
}
}
x_134[1]=y_132;
final double[] V_143=new double[]{(g_118.v[0]-vel[0]),(vy_133-vel[1]),(g_118.v[2]-vel[2])};
final double a_144=(((V_143[0]*x_r[0])+(V_143[1]*x_r[1]))+(V_143[2]*x_r[2]));
final double b_145=(((V_143[0]*x_u[0])+(V_143[1]*x_u[1]))+(V_143[2]*x_u[2]));
final double m_146=ou(hip(a_144,b_145),1.0);
final double R_147=clamp((m_146*0.0055),(x_h*1.25),2.4);
final double[] ex_148=new double[]{(((x_r[0]*a_144)+(x_u[0]*b_145))/m_146),(((x_r[1]*a_144)+(x_u[1]*b_145))/m_146),(((x_r[2]*a_144)+(x_u[2]*b_145))/m_146)};
final double[] ey_149=new double[]{((((-x_r[0])*b_145)+(x_u[0]*a_144))/m_146),((((-x_r[1])*b_145)+(x_u[1]*a_144))/m_146),((((-x_r[2])*b_145)+(x_u[2]*a_144))/m_146)};
double k_150=(clamp(((x_t*1.12)+(0.12*(g_118.s-0.5))),0.0,0.999)*4.0);
final double i_151=Math.floor(k_150);
final double[] t_152=K20[(int)(i_151)];
final double t_153=mix(t_152[0],K20[(int)((i_151+1.0))][0],(k_150-i_151));
final double t_154=mix(t_152[1],K20[(int)((i_151+1.0))][1],(k_150-i_151));
final double t_155=mix(t_152[2],K20[(int)((i_151+1.0))][2],(k_150-i_151));
final double[] co_156=new double[]{t_153,t_154,t_155};
final double op_157=(nas_135*Math.min(1.0,((1.0-x_t)*3.2)));
final double hh_158=(g_118.r*(1.0-(0.35*x_t)));
quad(x_134,new double[]{((ex_148[0]*R_147)*1.5),((ex_148[1]*R_147)*1.5),((ex_148[2]*R_147)*1.5)},new double[]{((ey_149[0]*hh_158)*2.1),((ey_149[1]*hh_158)*2.1),((ey_149[2]*hh_158)*2.1)},K21,(op_157*0.14));
quad(x_134,new double[]{(ex_148[0]*R_147),(ex_148[1]*R_147),(ex_148[2]*R_147)},new double[]{((ey_149[0]*hh_158)*0.8),((ey_149[1]*hh_158)*0.8),((ey_149[2]*hh_158)*0.8)},co_156,op_157);
return true;
}
}
