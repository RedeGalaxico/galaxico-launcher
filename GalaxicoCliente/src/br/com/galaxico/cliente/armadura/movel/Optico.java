package br.com.galaxico.cliente.armadura.movel;

/** Íris, leque do ombro e partículas do Óptico. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Optico extends Especial{
private static final double[] K0={225.0,195.0,255.0};
private interface F0{double[] f(double a0);}
Optico(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-10.05,8.45,0.0},{10.05,8.45,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{245.0,225.0,255.0},{190.0,120.0,255.0},{106.0,53.0,184.0}},new double[][]{{255.0,250.0,255.0},{250.0,240.0,255.0}},
2.4,4.0,110.0,new double[]{0.45,0.9},0.3,new double[]{0.35,1.0},3.2,0.12,new double[]{0.13,0.27},4,0.0055,4.5,90,
10.0,16,new double[]{2.0,4.2},new double[]{0.45,0.8}));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.1+(0.1*Math.sin((m_tempo*1.05))))),(0.34*m_corrida)),m_flutua),5.0);
}
@Override protected void quadro(){
final double w_2=m_relogio;
final double c_3=m_corrida;
final double f_4=m_flutua;
{
double i_5=0.0;
for(;(i_5<5.0);i_5++){
poe(("leque_"+n(i_5)),new double[]{0.0,0.0,(((2.0-i_5)*(((1.5*Math.sin(((w_2*0.8)-(i_5*0.35))))-(2.6*c_3))+(3.4*f_4)))+(((c_3+f_4)*1.6)*Math.sin(((w_2*2.1)-(i_5*0.9)))))},null);
}
}
{
double k_6=0.0;
for(;(k_6<13.0);k_6++){
poe(("iris_"+n(k_6)),new double[]{0.0,0.0,((-30.0)*m_abre)},null);
}
}
poe("fx_leque_d",new double[]{0.0,0.0,0.0},null);
poe("fx_leque_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_7,double i_8){
final double g_9=(((Math.floor((sorte()*5.0))-2.0)*13.5)*0.017453292519943295);
final double[] t_10=f_7.d;
final double t_11=Math.cos(g_9);
final double t_12=Math.sin(g_9);
final double[] d_13=new double[]{((t_10[0]*t_11)+(f_7.u[0]*t_12)),((t_10[1]*t_11)+(f_7.u[1]*t_12)),((t_10[2]*t_11)+(f_7.u[2]*t_12))};
final double al_14=(4.5*mix(0.45,1.0,sorte()));
return new Nasce(d_13,new double[]{(d_13[0]*al_14),(d_13[1]*al_14),(d_13[2]*al_14)});
}
@Override protected void perto(){
final double c_15=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_16=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double[] W_17=new double[]{0.0,((-5.0)*q_16),((3.4*c_15)*((m_vf<0.0)?(-1.0):1.0))};
final double T_18=(4.5*(1.0-(0.35*Math.max(c_15,Math.abs(q_16)))));
L_20:for(int i_19=0;i_19<2;i_19++){
final double i_21=i_19;
final Fonte f_22=fonte((int)(i_21));
{
double k_23=0.0;
for(;(k_23<5.0);k_23++){
{
final double g_24=(((k_23-2.0)*13.5)*0.017453292519943295);
final double[] t_25=f_22.d;
final double t_26=Math.cos(g_24);
final double t_27=Math.sin(g_24);
final double[] dr_28=new double[]{((t_25[0]*t_26)+(f_22.u[0]*t_27)),((t_25[1]*t_26)+(f_22.u[1]*t_27)),((t_25[2]*t_26)+(f_22.u[2]*t_27))};
final double C_29=(T_18*(1.0-(0.035*Math.abs((k_23-2.0)))));
final F0 em_31=(double s_32)->{
return new double[]{((f_22.p[0]+((dr_28[0]*C_29)*s_32))+((W_17[0]*s_32)*s_32)),((f_22.p[1]+((dr_28[1]*C_29)*s_32))+((W_17[1]*s_32)*s_32)),((f_22.p[2]+((dr_28[2]*C_29)*s_32))+((W_17[2]*s_32)*s_32))};
};
final F0 cc_33=(double t_34)->{
return tom(t_34);
};
{
double e_30=1.0;
for(;(e_30<9.0);e_30++){
pt(em_31.f((e_30/9.0)),0.045,cc_33.f(0.55),(0.55*(1.0-(e_30/11.0))));
}
}
{
double n_35=0.0;
for(;(n_35<4.0);n_35++){
{
final double z_36=((((m_tempo*0.9)+(n_35/4.0))+(k_23*0.37))+(i_21*0.21));
final double t_37=(z_36-Math.floor(z_36));
final double op_38=(Math.min(1.0,(t_37*6.0))*Math.min(1.0,((1.0-t_37)*3.0)));
if((n_35==0.0)){
estrela(em_31.f(t_37),((n_35==0.0)?0.3:0.12),cc_33.f((t_37*0.8)),op_38);
}else{
pt(em_31.f(t_37),((n_35==0.0)?0.3:0.12),cc_33.f((t_37*0.8)),op_38);
}
}
}
}
}
}
}
estrela(f_22.p,(0.42+(0.08*Math.sin(((m_tempo*5.0)+i_21)))),K0,0.8);
}
}
}
