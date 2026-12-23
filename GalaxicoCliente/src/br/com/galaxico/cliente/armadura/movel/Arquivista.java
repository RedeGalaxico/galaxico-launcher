package br.com.galaxico.cliente.armadura.movel;

/** Oito lâminas, colunas de luz e partículas do Arquivista. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Arquivista extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final String[] K3={"skirt_1","skirt_2","skirt_3"};
private static final double[][] K4={new double[]{-9.75,8.2,0.0},new double[]{9.75,8.2,0.0}};
private static final double[] K5={0.0,1.0,0.0};
private static final double[] K6={0.72,1.18,0.9};
private static final double[] K7={0.0,1.0,2.0};
private static final double[] K8={232.0,255.0,252.0};
private interface F0{double f(double a0);}
private interface F1{double[] f(double a0);}
Arquivista(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-9.75,8.2,0.0},{9.75,8.2,0.0}},new double[][]{{0.0,-1.0,0.0},{0.0,-1.0,0.0}},new double[][]{{200.0,255.0,250.0},{79.0,216.0,214.0},{26.0,127.0,138.0}},new double[][]{{225.0,255.0,252.0},{200.0,255.0,250.0}},
1.1,3.4,110.0,new double[]{0.6,1.15},0.2,new double[]{0.15,0.6},3.4,0.16,new double[]{0.17,0.33},3,0.0055,2.0,90,
10.0,18,new double[]{2.4,4.6},new double[]{0.45,0.8}));
}
private void cubo(double[] vz_49,double[] d_50,double[] p_51,double h_52,double[] c_53,double op_54,double gira_55){
final double C_56=Math.cos(gira_55);
final double S_57=Math.sin(gira_55);
final double[][] E_58=new double[][]{new double[]{C_56,0.0,S_57},K5,new double[]{(-S_57),0.0,C_56}};
{
double e_59=0.0;
for(;(e_59<3.0);e_59++){
{
final double[] n_60=E_58[(int)(e_59)];
final double s_61=(((n_60[0]*d_50[0])+(n_60[1]*d_50[1]))+(n_60[2]*d_50[2]));
if((Math.abs(s_61)<0.03)){
continue;
}
final double g_62=((s_61>0.0)?1.0:(-1.0));
final double[] a_63=E_58[(int)(((e_59+1.0)%3.0))];
final double[] b_64=E_58[(int)(((e_59+2.0)%3.0))];
quad(new double[]{(p_51[(int)(vz_49[0])]+((n_60[(int)(vz_49[0])]*h_52)*g_62)),(p_51[(int)(vz_49[1])]+((n_60[(int)(vz_49[1])]*h_52)*g_62)),(p_51[(int)(vz_49[2])]+((n_60[(int)(vz_49[2])]*h_52)*g_62))},new double[]{(a_63[0]*h_52),(a_63[1]*h_52),(a_63[2]*h_52)},new double[]{(b_64[0]*h_52),(b_64[1]*h_52),(b_64[2]*h_52)},new double[]{Math.min(255.0,(c_53[0]*K6[(int)(e_59)])),Math.min(255.0,(c_53[1]*K6[(int)(e_59)])),Math.min(255.0,(c_53[2]*K6[(int)(e_59)]))},op_54);
}
}
}
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.02+(0.02*Math.sin((m_tempo*1.05))))),(0.42*m_corrida)),m_flutua),5.0);
}
@Override protected void quadro(){
final double a_2=m_abre;
final double w_3=m_relogio;
final double c_4=m_corrida;
final double f_5=m_flutua;
{
double k_6=0.0;
for(;(k_6<8.0);k_6++){
{
final double e_7=suave(clamp(((a_2*2.25)-(k_6*0.17)),0.0,1.0));
poe(("lamina_"+n(k_6)),new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(((0.05*(1.0+Math.sin(((m_tempo*1.05)-(k_6*0.7)))))+(1.2*e_7))+(((0.12*c_4)+(0.14*f_5))*(1.0+Math.sin(((w_3*1.3)-(k_6*0.75))))))});
}
}
}
L_9:for(int i_8=0;i_8<2;i_8++){
final double l_10=K0[i_8];
final double s_11=K1[i_8];
final String n_12=K2[i_8];
{
final double L_13=clamp((m_v[(int)(((9.0+(l_10*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_14=pega(n_12).r;
poe(n_12,new double[]{r_14[0],r_14[1],(r_14[2]-((0.16*L_13)*s_11))},new double[]{(((-0.006)*L_13)*s_11),(0.048*L_13),0.0});
}
}
final double[] v_15=m_v;
final F0 q_16=(double l_17)->{
return ((v_15[(int)((17.0+(l_17*4.0)))]+(v_15[0]*0.6))*0.8);
};
final double q0_18=q_16.f(0.0);
final double q1_19=q_16.f(1.0);
final double[] t_22=new double[]{q0_18,Math.max(q0_18,q1_19),q1_19};
L_21:for(int i_20=0;i_20<3;i_20++){
final String n_23=K3[i_20];
final double g_24=t_22[i_20];
{
final double[] r_25=pega(n_23).r;
if((g_24>12.0)){
poe(n_23,new double[]{(r_25[0]-(Math.max(0.0,(g_24+r_25[0]))*clamp(((g_24-12.0)/14.0),0.0,1.0))),r_25[1],r_25[2]},null);
}
}
}
poe("fx_coluna_d",new double[]{0.0,0.0,0.0},null);
poe("fx_coluna_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_26,double i_27){
final double a_28=(sorte()*6.283);
final double q_29=sorte();
final double[] e_30=new double[]{(Math.cos(a_28)*0.6),(-0.8),(Math.sin(a_28)*0.6)};
return new Nasce(e_30,new double[]{(Math.cos(a_28)*0.5),(((-5.4)*q_29)*0.8),(Math.sin(a_28)*0.5)});
}
@Override protected void perto(){
final double c_31=clamp((m_vf/5.6),(-1.0),1.0);
final double q_32=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double al_33=(5.4*((1.0+(0.75*q_32))+((-0.12)*Math.abs(c_31))));
L_35:for(int i_34=0;i_34<2;i_34++){
final double i_36=i_34;
final Fonte f_37=fonte((int)(i_36));
final F1 cc_38=(double t_39)->{
return tom(t_39);
};
pt(f_37.p,0.75,cc_38.f(0.35),0.12);
{
double k_40=0.0;
for(;(k_40<11.0);k_40++){
{
final double z_41=((((m_tempo*0.32)*(1.0+(0.6*Math.max(0.0,q_32))))+(k_40/11.0))+(i_36*0.37));
final double t_42=(z_41-Math.floor(z_41));
final double h1_43=Math.sin(((k_40*12.9)+(i_36*4.1)));
final double h2_44=Math.sin(((k_40*7.7)+(i_36*2.3)));
final double ab_45=(0.62*(1.0-(0.45*t_42)));
final double[] p_46=new double[]{((f_37.p[0]+(h1_43*ab_45))+(((Math.signum(K4[(int)(i_36)][0])*2.0)*Math.abs(c_31))*Math.min(1.0,(0.2+(t_42*3.5))))),(f_37.p[1]-(al_33*t_42)),((f_37.p[2]+(h2_44*ab_45))+(((6.0*c_31)*t_42)*t_42))};
final double h_47=(mix(0.34,0.09,t_42)*(((k_40%3.0)==1.0)?0.55:1.0));
final double op_48=(Math.min(1.0,(t_42*9.0))*Math.min(1.0,((1.0-t_42)*2.6)));
cubo(K7,x_d,p_46,h_47,cc_38.f((0.12+(0.5*t_42))),(op_48*0.92),(0.5+k_40));
if(((k_40%3.0)!=1.0)){
{
pt(p_46,(h_47*2.1),cc_38.f(0.4),(op_48*0.13));
pt(new double[]{(p_46[0]+((x_d[0]*h_47)*1.8)),(p_46[1]+((x_d[1]*h_47)*1.8)),(p_46[2]+((x_d[2]*h_47)*1.8))},(h_47*0.34),K8,(op_48*0.8));
}
}
}
}
}
}
}
@Override protected boolean grao(Grao g_65){
final double vh_66=((hip(g_65.v[0],g_65.v[2])*Math.exp((3.4*g_65.t)))*0.05859375);
if(((vh_66>2.2)&&chao)){
x_p=new double[]{x_p[0],mix(x_p[1],23.7,Math.pow(clamp((x_t*2.6),0.0,1.0),1.5)),x_p[2]};
}
final double an_67=((g_65.s*6.283)+((x_t*(g_65.s-0.5))*3.0));
cubo(K7,x_d,x_p,x_h,x_c,x_op,an_67);
pt(x_p,(x_h*2.0),x_c,(x_op*0.1));
if(g_65.e){
{
final double[] z_68=new double[]{(x_p[0]+((g_65.s-0.5)*x_h)),(x_p[1]-(x_h*(2.5+(2.0*x_t)))),(x_p[2]+(((g_65.s-0.5)*x_h)*0.8))};
cubo(K7,x_d,z_68,(x_h*0.68),x_c,(x_op*0.9),(an_67+0.6));
}
}
return true;
}
}
