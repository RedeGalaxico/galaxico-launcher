package br.com.galaxico.cliente.armadura.movel;

/** Colônias, viveiro e esporos do Cultivador de Micélio. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Micelio extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final String[] K3={"e","d"};
private static final double[] K4={0.1,-1.0,-1.0,1.0,1.0};
private static final double[] K5={0.4,1.0,0.2,1.0,0.2};
private static final double[] K6={255.0,184.0,40.0};
private static final double[] K7={255.0,238.0,160.0};
private static final double[] K8={255.0,208.0,66.0};
private static final double[] K9={255.0,176.0,30.0};
private static final double[] K10={255.0,246.0,190.0};
private static final double[] K11={255.0,186.0,40.0};
private static final double[] K12={255.0,226.0,120.0};
private static final double[] K13={0.0,5.9,6.9};
private static final double[] K14={255.0,170.0,40.0};
private static final double[] K15={0.0,4.4,7.1};
private static final double[] K16={255.0,190.0,70.0};
private static final double[] K17={-1.28,0.0,1.28};
private static final double[] K18={255.0,196.0,70.0};
private static final double[] K19={250.0,176.0,34.0};
private static final double[] K20={255.0,206.0,64.0};
private static final double[] K21={255.0,248.0,200.0};
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{void f(double[] a0,double a1,double[] a2,double a3,double a4);}
Micelio(){
super(new Cfg(new String[]{"colonia_d","colonia_e"},new double[][]{{-8.5,-2.1,0.0},{8.5,-2.1,0.0}},new double[][]{{-0.5,-0.86,0.0},{0.5,-0.86,0.0}},new double[][]{{255.0,240.0,168.0},{255.0,203.0,58.0},{201.0,130.0,14.0}},new double[][]{{255.0,250.0,214.0},{255.0,232.0,150.0}},
3.2,4.6,120.0,new double[]{1.1,2.1},0.1,new double[]{0.25,0.8},2.6,0.0,new double[]{0.09,0.22},7,0.0055,2.0,120,
10.0,44,new double[]{2.2,5.2},new double[]{0.7,1.25}));
}
private double acaso(double k_53){
final double s_54=(Math.sin(((k_53*127.1)+11.7))*43758.5453);
return (s_54-Math.floor(s_54));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.1+(0.08*Math.sin((m_tempo*1.4))))),(0.26*m_corrida)),(0.4*m_flutua)),6.0);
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
final double w_3=m_tempo;
final double c_4=m_corrida;
final double f_5=m_flutua;
final double[] v_6=m_v;
L_8:for(int i_7=0;i_7<2;i_7++){
final double l_9=K0[i_7];
final double s_10=K1[i_7];
final String n_11=K2[i_7];
{
final double k_12=suave(((v_6[(int)(((9.0+(l_9*4.0))+1.0))]-12.0)/62.0));
final double fo_13=(0.4*Math.min(1.0,(c_4+m_noAr)));
if((k_12<0.001)){
{
poe(n_11,pega(n_11).r,new double[]{((-fo_13)*s_10),0.0,0.0});
continue;
}
}
final double[] A_14=giro3(pega((vdd(l_9)?"armorLeftArm":"armorRightArm")).r);
final double[] B_15=giro3(pega("armorBody").r);
final double[] I_16=volta(A_14);
final double[] D_17=vezes(I_16,vezes(B_15,giro3(new double[]{0.0,0.0,((s_10*33.0)*k_12)})));
final double[] r_18=euler3(vezes(parte3(D_17,k_12),giro3(pega(n_11).r)));
poe(n_11,r_18,leva3(I_16,leva3(B_15,new double[]{((-((2.5*k_12)+(fo_13*(1.0-k_12))))*s_10),((-0.9)*k_12),0.0})));
}
}
L_20:for(int i_19=0;i_19<2;i_19++){
final String l_21=K3[i_19];
final double s_22=K1[i_19];
{
poe(("colonia_"+l_21),new double[]{0.0,0.0,(s_22*(((-3.0)*a_2)+(1.2*Math.sin((w_3*1.4)))))},new double[]{((s_22*0.12)*a_2),((-0.18)*a_2),0.0});
{
double i_23=0.0;
for(;(i_23<5.0);i_23++){
{
final double z_24=K4[(int)(i_23)];
final double o_25=K5[(int)(i_23)];
final double tr_26=((((c_4*2.6)+(f_5*3.2))*Math.sin(((w_3*17.0)+(i_23*1.9))))+(1.1*Math.sin(((w_3*1.4)-(i_23*0.7)))));
final double b_27=(a_2*(1.0+((0.12*Math.sin(((w_3*9.0)+(i_23*1.3))))*a_2)));
poe((("cog_"+l_21)+n(i_23)),new double[]{((z_24*((-15.0)*b_27))+(tr_26*0.7)),0.0,((s_22*((o_25*13.0)*b_27))+tr_26)},new double[]{(((s_22*0.38)*o_25)*b_27),(((-0.55)*b_27)*((i_23==0.0)?1.3:0.7)),((z_24*0.42)*b_27)});
}
}
}
}
}
final double er_28=clamp((f_5*1.2),0.0,1.0);
L_30:for(int i_29=0;i_29<2;i_29++){
final String l_31=K3[i_29];
final double s_32=K1[i_29];
poe(("lobo_"+l_31),new double[]{0.0,0.0,((-s_32)*((15.0*er_28)+(0.5*Math.sin((w_3*1.1)))))},null);
}
poe("fungos",new double[]{((1.6*Math.sin((w_3*1.1)))+(((c_4*1.5)+(a_2*5.0))*Math.sin((w_3*3.1)))),0.0,((2.2*Math.sin(((w_3*0.9)+1.0)))+((a_2*6.0)*Math.sin((w_3*2.6))))},null);
poe("fungo_e",new double[]{(2.0*Math.sin((w_3*1.2))),0.0,((2.4*Math.sin((w_3+2.0)))+((a_2*8.0)*Math.sin(((w_3*2.9)+1.0))))},null);
poe("fungo_d",new double[]{(2.0*Math.sin(((w_3*1.3)+1.0))),0.0,((2.4*Math.sin((w_3*1.1)))+((a_2*8.0)*Math.sin(((w_3*3.0)+2.0))))},null);
{
double i_33=0.0;
for(;(i_33<3.0);i_33++){
{
final double q_34=(0.5+(0.5*Math.sin(((w_3*2.2)+(i_33*2.1)))));
poe(("fungo_p"+n(i_33)),new double[]{0.0,0.0,((3.0+(7.0*a_2))*Math.sin(((w_3*1.6)+(i_33*2.0))))},new double[]{0.0,(((-0.1)*q_34)-((0.12*a_2)*Math.sin(((w_3*6.0)+(i_33*2.0))))),((-0.05)*q_34)});
}
}
}
poe("fx_esporos_e",new double[]{0.0,0.0,0.0},null);
poe("fx_esporos_d",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_35,double i_36){
final double a_37=(sorte()*6.283);
final double b_38=(0.3+(0.5*sorte()));
final double[] d_39=new double[]{(f_35.d[0]+(Math.cos(a_37)*b_38)),((f_35.d[1]*0.6)+((0.35*Math.sin(a_37))*b_38)),(f_35.d[2]+(Math.sin(a_37)*b_38))};
final double l_40=ou(hip(d_39[0],d_39[1],d_39[2]),1.0);
final double k_41=(1.2+(1.6*sorte()));
return new Nasce(new double[]{(d_39[0]/l_40),(d_39[1]/l_40),(d_39[2]/l_40)},new double[]{(((f_35.d[0]*k_41)*0.8)+(Math.cos(a_37)*1.3)),((f_35.d[1]*k_41)*0.7),((f_35.d[2]*k_41)+(Math.sin(a_37)*1.5))});
}
@Override protected void perto(){
final double c_42=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_43=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_44=m_tempo;
final double ab_45=clamp(m_abre,0.0,1.0);
final double forca_46=clamp(((ab_45-0.45)/0.55),0.0,1.0);
final F0 grao_66=(double[] p_67,double h_68,double[] co_69,double op_70,double g_71)->{
final double t_72=Math.cos(g_71);
final double t_73=Math.sin(g_71);
final double[] e_74=new double[]{((x_r[0]*t_72)+(x_u[0]*t_73)),((x_r[1]*t_72)+(x_u[1]*t_73)),((x_r[2]*t_72)+(x_u[2]*t_73))};
final double t_75=Math.sin(g_71);
final double t_76=Math.cos(g_71);
final double[] d_77=new double[]{(((-x_r[0])*t_75)+(x_u[0]*t_76)),(((-x_r[1])*t_75)+(x_u[1]*t_76)),(((-x_r[2])*t_75)+(x_u[2]*t_76))};
pt(p_67,(h_68*1.8),K9,(op_70*0.12));
quad(p_67,new double[]{(e_74[0]*h_68),(e_74[1]*h_68),(e_74[2]*h_68)},new double[]{(d_77[0]*h_68),(d_77[1]*h_68),(d_77[2]*h_68)},co_69,op_70);
if((h_68>0.14)){
quad(new double[]{((p_67[0]+((e_74[0]*h_68)*0.45))-((d_77[0]*h_68)*0.35)),((p_67[1]+((e_74[1]*h_68)*0.45))-((d_77[1]*h_68)*0.35)),((p_67[2]+((e_74[2]*h_68)*0.45))-((d_77[2]*h_68)*0.35))},new double[]{((e_74[0]*h_68)*0.5),((e_74[1]*h_68)*0.5),((e_74[2]*h_68)*0.5)},new double[]{((d_77[0]*h_68)*0.5),((d_77[1]*h_68)*0.5),((d_77[2]*h_68)*0.5)},K10,(op_70*0.9));
}
};
L_48:for(int i_47=0;i_47<2;i_47++){
final double i_49=i_47;
final Fonte f_50=fonte((int)(i_49));
final double s_51=(vdd(i_49)?1.0:(-1.0));
{
double n_52=0.0;
for(;(n_52<44.0);n_52++){
{
final double z_55=((((T_44*0.42)*(1.0+(0.5*forca_46)))+(acaso((n_52+(i_49*77.0)))*0.55))+(i_49*0.5));
final double k_56=(((Math.floor(z_55)*53.0)+n_52)+(i_49*400.0));
final double t_57=(z_55-Math.floor(z_55));
final double al_58=(1.0-Math.pow((1.0-t_57),2.2));
final double h1_59=(mix(0.35,1.12,acaso(k_56))*(1.0+(0.35*forca_46)));
final double a_60=(acaso((k_56+0.3))*6.283);
final double ra_61=(((Math.sqrt(acaso((k_56+0.5)))*2.7)*(0.25+(0.75*al_58)))*(1.0+(0.3*forca_46)));
final double[] p_62=new double[]{(((f_50.p[0]+(s_51*(0.45+((1.5*al_58)*h1_59))))+((Math.cos(a_60)*ra_61)*0.62))+(((s_51*((1.8*Math.max(0.0,q_43))+(0.8*Math.abs(c_42))))*al_58)*t_57)),(((f_50.p[1]-(((3.7*al_58)*h1_59)*(1.0-(0.45*Math.abs(c_42)))))-((((4.6*q_43)*t_57)*al_58)*((q_43>0.0)?(0.55+(0.45*h1_59)):0.4)))+(0.35*Math.sin(((T_44*2.0)+n_52)))),(((f_50.p[2]+((Math.sin(a_60)*ra_61)*0.9))+((((6.2*c_42)*t_57)*al_58)*(0.7+(0.5*h1_59))))+(0.2*Math.sin(((T_44*1.7)+(n_52*2.0)))))};
if((((p_62[0]-f_50.p[0])*s_51)<(-1.1))){
p_62[0]=(f_50.p[0]-(1.1*s_51));
}
final double gr_63=acaso((k_56+0.8));
final double h_64=(((gr_63>0.86)?0.24:((gr_63>0.5)?0.14:0.085))*(1.0-(0.35*t_57)));
final double op_65=((Math.min(1.0,(t_57*9.0))*Math.min(1.0,((1.0-t_57)*2.6)))*(0.72+(0.28*acaso((k_56+0.2)))));
grao_66.f(p_62,h_64,((gr_63>0.6)?K8:((gr_63>0.25)?K6:K7)),op_65,(a_60+((T_44*0.8)*(gr_63-0.5))));
}
}
}
{
double n_78=0.0;
for(;(n_78<4.0);n_78++){
pt(new double[]{(f_50.p[0]+(((s_51*0.5)*n_78)*0.6)),(f_50.p[1]-(0.5*n_78)),f_50.p[2]},(0.42+(0.2*n_78)),K11,((0.055+(0.045*forca_46))*(1.0-(0.15*n_78))));
}
}
}
final double[] m_79=matriz("armorBody");
{
double n_80=0.0;
for(;(n_80<12.0);n_80++){
{
final double a_81=((n_80*2.4)+(T_44*(0.25+(0.2*acaso(n_80)))));
final double R_82=(1.1+(1.1*acaso((n_80+0.4))));
final double[] p_83=ap(m_79,new double[]{(Math.cos(a_81)*R_82),(4.4+(2.1*Math.sin(((T_44*(0.3+(0.25*acaso((n_80+0.7)))))+(n_80*1.9))))),(6.65+(Math.sin(a_81)*R_82))});
final double b_84=(0.55+(0.45*Math.sin(((T_44*2.4)+(n_80*2.3)))));
pt(p_83,((0.07+(0.03*acaso((n_80+0.2))))+(0.03*forca_46)),K12,(0.35+(0.6*b_84)));
}
}
}
pt(ap(m_79,K13),1.9,K14,(0.07+(0.16*forca_46)));
pt(ap(m_79,K15),1.5,K16,(0.05+(0.2*forca_46)));
if((forca_46>0.02)){
L_86:for(int i_85=0;i_85<3;i_85++){
final double x_87=K17[i_85];
pt(ap(m_79,new double[]{x_87,3.4,(-4.6)}),0.75,K18,((0.22*forca_46)*(0.7+(0.3*Math.sin(((T_44*8.0)+x_87))))));
}
}
}
@Override protected boolean grao(Grao g_88){
final double T_89=g_88.t;
final double chao_90=(24.3+(alt/0.05859375));
final boolean anel_91=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-g_88.t)-m_tPouso))<0.022))&&(hip(g_88.v[0],g_88.v[2])>2.0));
final double[] x_92=x_p.clone();
double h_93=g_88.r;
double op_94=(Math.min(1.0,(T_89*9.0))*Math.min(1.0,((1.0-x_t)*2.2)));
if((anel_91&&(g_88.s<0.6))){
x_92[1]=((chao_90-0.2)-((3.2*g_88.s)*Math.sin((Math.min(1.0,(x_t*1.25))*3.141592653589793))));
}
else{
{
x_92[1]+=(((7.168*T_89)*(0.5+(T_89*0.45)))*(0.6+(0.8*g_88.s)));
x_92[0]+=((0.55*Math.sin(((T_89*2.6)+(g_88.s*40.0))))*Math.min(1.0,(T_89*2.0)));
x_92[2]+=((0.45*Math.cos(((T_89*2.1)+(g_88.s*31.0))))*Math.min(1.0,(T_89*2.0)));
if((x_92[1]>chao_90)){
x_92[1]=chao_90;
}
}
}
if((((((!Double.isNaN(m_tPouso)&&((m_tempo-m_tPouso)<1.4))&&(Math.abs(x_92[0])<5.8))&&(x_92[2]<3.0))&&(x_92[1]<1.5))&&(x_92[1]>(-9.0)))){
return true;
}
double[] co_95=((g_88.s>0.55)?K20:((g_88.s>0.25)?K19:K7));
if(g_88.e){
{
h_93*=1.75;
final double b_96=(0.5+(0.5*Math.sin(((T_89*13.0)+(g_88.s*20.0)))));
op_94*=(0.45+(0.55*b_96));
{
co_95=new double[]{255.0,mix(196.0,240.0,b_96),mix(50.0,170.0,b_96)};
}
pt(x_92,(h_93*1.7),co_95,(op_94*0.12));
}
}
else{
pt(x_92,(h_93*1.6),co_95,(op_94*0.07));
}
final double a_97=((g_88.s*6.0)+(T_89*1.4));
final double t_98=Math.cos(a_97);
final double t_99=Math.sin(a_97);
final double[] e_100=new double[]{((x_r[0]*t_98)+(x_u[0]*t_99)),((x_r[1]*t_98)+(x_u[1]*t_99)),((x_r[2]*t_98)+(x_u[2]*t_99))};
final double t_101=Math.sin(a_97);
final double t_102=Math.cos(a_97);
final double[] d_103=new double[]{(((-x_r[0])*t_101)+(x_u[0]*t_102)),(((-x_r[1])*t_101)+(x_u[1]*t_102)),(((-x_r[2])*t_101)+(x_u[2]*t_102))};
h_93*=(1.0-(0.3*x_t));
quad(x_92,new double[]{(e_100[0]*h_93),(e_100[1]*h_93),(e_100[2]*h_93)},new double[]{(d_103[0]*h_93),(d_103[1]*h_93),(d_103[2]*h_93)},co_95,op_94);
if((h_93>0.17)){
quad(new double[]{((x_92[0]+((e_100[0]*h_93)*0.45))-((d_103[0]*h_93)*0.35)),((x_92[1]+((e_100[1]*h_93)*0.45))-((d_103[1]*h_93)*0.35)),((x_92[2]+((e_100[2]*h_93)*0.45))-((d_103[2]*h_93)*0.35))},new double[]{((e_100[0]*h_93)*0.5),((e_100[1]*h_93)*0.5),((e_100[2]*h_93)*0.5)},new double[]{((d_103[0]*h_93)*0.5),((d_103[1]*h_93)*0.5),((d_103[2]*h_93)*0.5)},K21,op_94);
}
return true;
}
}
