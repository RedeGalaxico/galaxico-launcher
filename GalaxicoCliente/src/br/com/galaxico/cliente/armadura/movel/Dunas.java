package br.com.galaxico.cliente.armadura.movel;

/** Turbinas, abas do elmo, capa, estabilizadores e espirais de areia e sal. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Dunas extends Especial{
private static final String[] K0={"d","e"};
private static final double[] K1={1.0,-1.0};
private static final double[] K2={0.0,1.0};
private static final String[] K3={"rightDrape","leftDrape"};
private static final String[] K4={"capa_f","capa_l","capa_t"};
private static final double[] K5={1.0,0.0,-1.0};
private static final double[] K6={3.2,1.6,0.6};
private static final String[] K7={"Right","Left"};
private static final String[] K8={"right","left"};
private static final double[] K9={-1.0,1.0};
private static final double[] K10={236.0,220.0,212.0};
private static final double[] K11={226.0,164.0,78.0};
private static final double[] K12={250.0,240.0,234.0};
private static final double[] K13={244.0,192.0,110.0};
private static final double[] K14={244.0,234.0,228.0};
private static final double[] K15={214.0,190.0,178.0};
private static final double[] K16={222.0,156.0,66.0};
private static final double[] K17={170.0,108.0,44.0};
private static final double[] K18={246.0,206.0,130.0};
private static final double[] K19={232.0,216.0,206.0};
private static final double[] K20={222.0,160.0,72.0};
private static final double[] K21={206.0,160.0,104.0};
private static final double[] K22={232.0,196.0,144.0};
private static final double[] K23={240.0,184.0,96.0};
private static final double[] K24={214.0,172.0,118.0};
private static final double[] K25={186.0,142.0,94.0};
private static final double[] K26={250.0,206.0,130.0};
private static final double[] K27={214.0,150.0,66.0};
private static final double[] K28={255.0,248.0,242.0};
private static final double[] K29={250.0,222.0,208.0};
private double m_faseAntes=Double.NaN;
private double m_helice=Double.NaN;
private double m_voava=Double.NaN;
private double m_tPouso=Double.NaN;
private interface F0{void f(String a0,String a1,double a2,double a3);}
private interface F1{double f(String a0,double a1);}
private interface F2{double f(double a0);}
private interface F3{double[] f(String a0);}
private interface F4{void f(double[] a0,double a1,double[] a2,double a3,double a4);}
private interface F5{double[] f(double a0,double a1,double a2,double a3);}
Dunas(){
super(new Cfg(new String[]{"rightFoot","leftFoot"},new double[][]{{-2.25,23.7,0.4},{2.25,23.7,0.4}},new double[][]{{0.0,-1.0,0.0},{0.0,-1.0,0.0}},new double[][]{{255.0,226.0,166.0},{224.0,164.0,72.0},{154.0,100.0,38.0}},new double[][]{{255.0,250.0,244.0},{255.0,232.0,190.0}},
3.0,8.0,150.0,new double[]{0.65,1.3},0.18,new double[]{0.3,1.1},2.6,0.0,new double[]{0.13,0.26},1000,0.0055,3.0,110,
10.0,42,new double[]{2.2,5.4},new double[]{0.6,1.1}));
}
private double[] giraEixo(double[] q_14,double h_15){
final double[] I_16=giro(q_14);
final double[] V_17=new double[]{I_16[0],I_16[4],I_16[8],0.0,I_16[1],I_16[5],I_16[9],0.0,I_16[2],I_16[6],I_16[10],0.0};
final double[] M_18=mul(mul(I_16,giro(new double[]{0.0,0.0,h_15})),V_17);
final double z_19=(Math.atan2(M_18[4],M_18[0])/0.017453292519943295);
return new double[]{(Math.atan2(M_18[9],M_18[10])/0.017453292519943295),(Math.asin(Math.max((-1.0),Math.min(1.0,(-M_18[8]))))/0.017453292519943295),(z_19+(360.0*Math.floor(((h_15-z_19)/360.0)+.5)))};
}
private double acaso(double k_117){
final double s_118=(Math.sin(((k_117*127.1)+11.7))*43758.5453);
return (s_118-Math.floor(s_118));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.05+(0.05*Math.sin((m_tempo*1.05))))),(0.32*m_corrida)),(0.5*m_flutua)),5.0);
double df_2=(m_fase-(Double.isNaN(m_faseAntes)?m_fase:m_faseAntes));
if((df_2<(-0.5))){
df_2++;
}
else{
if((df_2>0.5)){
df_2--;
}
}
m_faseAntes=m_fase;
final double an_3=(m_pAnda*(1.0-m_pAr));
m_helice=((ou(m_helice,0.0)+(((1.0-an_3)*((60.0+(660.0*m_pAr))+(780.0*ou(m_manual,0.0))))*dt_1))+(((an_3*Math.abs(df_2))*360.0)*(0.5+(0.5*m_pCorre))));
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
final double a_4=clamp(m_abre,0.0,1.0);
final double[] v_5=m_v;
final double w_6=m_relogio;
final double c_7=m_corrida;
final double f_8=m_flutua;
final double man_9=suave(ou(m_manual,0.0));
L_11:for(int i_10=0;i_10<2;i_10++){
final String l_12=K0[i_10];
final double s_13=K1[i_10];
{
poe(("helice_"+l_12),giraEixo(new double[]{(-26.0),((-9.0)*s_13),0.0},(s_13*ou(m_helice,0.0))),null);
poe(("haste_"+l_12),new double[]{((-13.0)*a_4),0.0,0.0},null);
poe(("sal_"+l_12),new double[]{((((0.6+(1.6*c_7))+(1.6*f_8))*Math.sin(((w_6*1.7)+s_13)))*Math.min(1.0,((0.35+c_7)+f_8))),((((-s_13)*19.0)*a_4)+((s_13*((0.4+(1.4*c_7))+(2.2*f_8)))*Math.sin(((w_6*1.3)+(s_13*0.8))))),(s_13*((1.2*c_7)+(3.0*f_8)))},null);
}
}
final F0 segue_20=(String o_21,String saia_22,double k_23,double fs_24)->{
final double[] q_25=pega(saia_22).r;
poe(o_21,new double[]{((q_25[0]*k_23)+((0.8+(1.6*c_7))*Math.sin(((w_6*1.1)+fs_24)))),0.0,(((q_25[2]*k_23)*0.8)+((0.7+(1.4*c_7))*Math.sin((((w_6*0.9)+fs_24)+1.0))))},null);
};
segue_20.f("frascos","skirt_1",0.92,0.0);
segue_20.f("estojos","skirt_3",0.92,1.4);
segue_20.f("bolsas","skirt_5",0.7,2.2);
segue_20.f("odre","skirt_6",0.8,3.1);
pega("odre").r[0]=Math.max((-1.0),pega("odre").r[0]);
pega("bolsas").r[0]=Math.max((-1.0),pega("bolsas").r[0]);
L_27:for(int i_26=0;i_26<2;i_26++){
final double l_28=K2[i_26];
final double s_29=K1[i_26];
final String n_30=K3[i_26];
{
final double L_31=clamp((v_5[(int)(((9.0+(l_28*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_32=pega(n_30).r;
poe(n_30,new double[]{r_32[0],r_32[1],(r_32[2]-((0.47*L_31)*s_29))},new double[]{((0.004*L_31)*s_29),(0.036*L_31),0.0});
}
}
final double A_33=Math.max(0.0,(v_5[10]-5.0));
final double F_34=(-v_5[9]);
final F1 md_36=(String s_37,double i_38)->{
return (((pega(("capa_f"+s_37)).r[(int)(i_38)]+pega(("capa_l"+s_37)).r[(int)(i_38)])+pega(("capa_t"+s_37)).r[(int)(i_38)])/3.0);
};
final double e_35=suave(clamp(f_8,0.0,1.0));
final double X0_39=(md_36.f("",0.0)*0.8);
final double Z0_40=(md_36.f("",2.0)*0.5);
final double mX_41=md_36.f("_meio",0.0);
final double tX_42=md_36.f("_tip",0.0);
double g_43=((F_34*0.8)-X0_39);
final double atras_44=((X0_39+((g_43+Math.sqrt(((g_43*g_43)+36.0)))/2.0))-(1.5*(1.0-c_7)));
L_46:for(int i_45=0;i_45<3;i_45++){
final String n_47=K4[i_45];
final double i_48=i_45;
final double L_49=K5[(int)(i_48)];
final double on_50=Math.sin(((w_6*1.2)+(i_48*0.5)));
final double on2_51=Math.sin((((w_6*1.2)+(i_48*0.5))-0.9));
poe(n_47,new double[]{((atras_44*(1.0-e_35))+((6.0+(3.0*on_50))*e_35)),((62.0-(26.0*i_48))*e_35),((((Z0_40+((A_33*0.55)*(1.0-e_35)))+(2.0*c_7))*(1.0-e_35))+(((84.0+(14.0*L_49))+(2.0*on_50))*e_35))},new double[]{0.0,(0.6*e_35),(K6[(int)(i_48)]*e_35)});
poe((n_47+"_meio"),new double[]{((((mX_41*0.8)+((2.0*c_7)*on_50))*(1.0-e_35))+((5.0+(5.0*on_50))*e_35)),0.0,(((pega((n_47+"_meio")).r[2]*0.4)*(1.0-e_35))+((1.5*L_49)*e_35))},null);
poe((n_47+"_tip"),new double[]{((((tX_42*0.8)+((3.5*c_7)*on2_51))*(1.0-e_35))+((4.0+(8.0*on2_51))*e_35)),0.0,(((pega((n_47+"_tip")).r[2]*0.4)*(1.0-e_35))+((1.5*L_49)*e_35))},null);
}
L_53:for(int i_52=0;i_52<2;i_52++){
final String l_54=K0[i_52];
final double s_55=K1[i_52];
final String L_56=K7[i_52];
{
final String r_57=((s_55>0.0)?"right":"left");
final double[] B_58=mul(loc(pivo((("armor"+L_56)+"Boot")),pega((("armor"+L_56)+"Boot"))),mul(loc(pivo((r_57+"BootShin")),pega((r_57+"BootShin"))),loc(pivo((r_57+"Foot")),pega((r_57+"Foot")))));
final F2 baixo_61=(double g_62)->{
final double[] M_63=mul(B_58,loc(pivo(("estab_"+l_54)),new Giro(new double[]{0.0,0.0,(s_55*g_62)},null)));
final double[] t_64=new double[]{ap(M_63,new double[]{((-s_55)*8.15),24.42,(-0.4)})[1],ap(M_63,new double[]{((-s_55)*8.15),24.42,1.1})[1],ap(M_63,new double[]{((-s_55)*6.75),24.42,(-0.4)})[1],ap(M_63,new double[]{((-s_55)*6.75),24.42,1.1})[1]};
return Math.max(Math.max(Math.max(t_64[0],t_64[1]),t_64[2]),t_64[3]);
};
final double alto_59=clamp(((24.3-ap(B_58,new double[]{((-s_55)*2.25),24.4,0.0})[1])/3.0),0.0,1.0);
double g_60=Math.max((48.0*suave(alto_59)),(13.0*man_9));
if((baixo_61.f(g_60)>24.48)){
{
double x_65=g_60;
double y_66=95.0;
if((baixo_61.f(y_66)<24.48)){
{
double i_67=0.0;
for(;(i_67<14.0);i_67++){
{
final double k_68=((x_65+y_66)/2.0);
if((baixo_61.f(k_68)>24.48)){
x_65=k_68;
}
else{
y_66=k_68;
}
}
}
}
}
g_60=y_66;
}
}
poe(("estab_"+l_54),new double[]{0.0,0.0,(s_55*g_60)},new double[]{(((-s_55)*0.35)*man_9),(clamp((24.45-baixo_61.f(g_60)),0.0,0.75)*man_9),0.0});
}
}
poe("fx_espiral_d",new double[]{0.0,((w_6*24.0)%360.0),0.0},null);
poe("fx_espiral_e",new double[]{0.0,(((-w_6)*24.0)%360.0),0.0},null);
}
@Override protected Nasce nasce(Fonte f_69,double i_70){
final double a_71=(sorte()*6.283);
final double b_72=(0.15+(0.5*sorte()));
final double x_73=Math.cos(a_71);
final double z_74=Math.sin(a_71);
final double l_75=hip(1.0,b_72);
return new Nasce(new double[]{(x_73/l_75),((-b_72)/l_75),(z_74/l_75)},new double[]{(x_73*2.6),0.0,(z_74*3.4)});
}
@Override protected void perto(){
final double T_76=m_tempo;
final double c_77=(Math.min(1.0,(Math.abs(m_vf)/5.6))*((m_vf<0.0)?(-1.0):1.0));
final double q_78=clamp(((-m_vy)/16.0),(-0.4),1.2);
final double ca_79=Math.abs(c_77);
final F3 ix_85=(String n_86)->{
return matriz(n_86);
};
final F4 losango_125=(double[] p_126,double h_127,double[] co_128,double op_129,double a_130)->{
final double t_131=Math.cos(a_130);
final double t_132=Math.sin(a_130);
final double[] x_133=new double[]{(((x_r[0]*t_131)+(x_u[0]*t_132))*h_127),(((x_r[1]*t_131)+(x_u[1]*t_132))*h_127),(((x_r[2]*t_131)+(x_u[2]*t_132))*h_127)};
final double t_134=Math.cos(a_130);
final double t_135=Math.sin(a_130);
final double[] y_136=new double[]{(((x_u[0]*t_134)-(x_r[0]*t_135))*h_127),(((x_u[1]*t_134)-(x_r[1]*t_135))*h_127),(((x_u[2]*t_134)-(x_r[2]*t_135))*h_127)};
quad(p_126,x_133,y_136,co_128,op_129);
};
L_81:for(int i_80=0;i_80<2;i_80++){
final String L_82=K8[i_80];
final double s_83=K9[i_80];
final double b_84=i_80;
final double[] A_87=ap(ix_85.f((L_82+"Foot")),new double[]{(2.6*s_83),23.3,(-0.3)});
final double[] B_88=ap(ix_85.f((L_82+"BootShin")),new double[]{(2.6*s_83),17.8,0.0});
final double gi_89=(((((T_76*0.42)*6.283)*((1.0+(0.5*ca_79))+(0.4*Math.max(0.0,q_78))))*s_83)+(b_84*2.2));
final F2 dentro_108=(double a_109)->{
return clamp((((Math.cos(a_109)*s_83)+0.8)/0.6),0.08,1.0);
};
final F5 em_95=(double t_96,double a_97,double dr_98,double dy_99)->{
final double R_100=((mix(2.95,3.45,t_96)+dr_98)*(1.0+((0.3*ca_79)*t_96)));
final double k_101=Math.pow(t_96,1.25);
return new double[]{(mix(A_87[0],B_88[0],t_96)+(Math.cos(a_97)*R_100)),((mix(A_87[1],B_88[1],t_96)+dy_99)-((7.0*q_78)*k_101)),((mix(A_87[2],B_88[2],t_96)+((Math.sin(a_97)*R_100)*(1.0+(0.18*(1.0-t_96)))))+((5.5*c_77)*k_101))};
};
{
double fita_90=0.0;
for(;(fita_90<2.0);fita_90++){
{
final java.util.ArrayList<double[]> li_91=new java.util.ArrayList<>();
{
double n_92=0.0;
for(;(n_92<=22.0);n_92++){
final double n_93=n_92;
{
final double t_94=(n_93/22.0);
li_91.add(em_95.f(t_94,(gi_89+(s_83*(((t_94*0.95)*6.283)+(fita_90*3.1416)))),0.0,0.0));
}
}
}
{
double n_102=0.0;
for(;(n_102<22.0);n_102++){
final double n_103=n_102;
{
final double t_104=((n_103+0.5)/22.0);
final double[] A2_105=li_91.get((int)(n_103));
final double[] B2_106=li_91.get((int)((n_103+1.0)));
final double e_107=(0.12+(0.3*Math.sin((3.141592653589793*Math.min(1.0,((t_104*1.1)+0.05))))));
final double op_110=(((0.3*Math.min(1.0,(t_104*6.0)))*Math.min(1.0,((1.0-t_104)*2.6)))*dentro_108.f((gi_89+(s_83*(((t_104*0.95)*6.283)+(fita_90*3.1416))))));
quad(new double[]{((A2_105[0]+B2_106[0])/2.0),((A2_105[1]+B2_106[1])/2.0),((A2_105[2]+B2_106[2])/2.0)},new double[]{((B2_106[0]-A2_105[0])/2.0),((B2_106[1]-A2_105[1])/2.0),((B2_106[2]-A2_105[2])/2.0)},new double[]{0.0,e_107,0.0},(vdd(fita_90)?K10:K11),op_110);
quad(new double[]{((A2_105[0]+B2_106[0])/2.0),((A2_105[1]+B2_106[1])/2.0),((A2_105[2]+B2_106[2])/2.0)},new double[]{((B2_106[0]-A2_105[0])/2.0),((B2_106[1]-A2_105[1])/2.0),((B2_106[2]-A2_105[2])/2.0)},new double[]{0.0,(e_107*0.45),0.0},(vdd(fita_90)?K12:K13),(op_110*1.2));
}
}
}
{
double n_111=0.0;
for(;(n_111<84.0);n_111++){
final double n_112=n_111;
{
final double z_113=((T_76*0.2)+(n_112/84.0));
final double t_114=(z_113-Math.floor(z_113));
final double k_115=((((Math.floor(z_113)*131.0)+(n_112*7.0))+(fita_90*977.0))+(b_84*53.0));
final double a_116=(gi_89+(s_83*(((t_114*0.95)*6.283)+(fita_90*3.1416))));
final double g_119=((acaso(k_115)+acaso((k_115+0.4)))-1.0);
final double e_120=((0.5*Math.sin((3.141592653589793*Math.min(1.0,((t_114*1.1)+0.1)))))+0.12);
final double[] p_121=em_95.f(t_114,(a_116+((acaso((k_115+0.7))-0.5)*0.16)),((g_119*e_120)*1.1),(((acaso((k_115+0.2))-0.5)*e_120)*1.5));
final double op_122=((Math.min(1.0,(t_114*7.0))*Math.min(1.0,((1.0-t_114)*3.2)))*dentro_108.f(a_116));
final double x_123=acaso((k_115+0.9));
if(vdd(fita_90)){
{
final double h_124=mix(0.06,0.155,((x_123*x_123)*x_123));
losango_125.f(p_121,h_124,((x_123>0.55)?K14:K15),(op_122*0.95),(0.785+x_123));
}
}
else{
{
final double h_137=mix(0.05,0.115,x_123);
pt(p_121,h_137,((x_123>0.75)?K18:((x_123>0.3)?K16:K17)),op_122);
}
}
}
}
}
}
}
}
{
double n_138=0.0;
for(;(n_138<14.0);n_138++){
final double n_139=n_138;
{
final double z_140=((T_76*(0.13+(0.05*(n_139%3.0))))+(n_139*0.618));
final double t_141=(z_140-Math.floor(z_140));
final double k_142=(((Math.floor(z_140)*37.0)+(n_139*5.0))+(b_84*19.0));
final double x_143=acaso(k_142);
final double a_144=((acaso((k_142+0.5))*6.283)+(gi_89*0.5));
final double[] p_145=em_95.f((0.05+(t_141*0.9)),a_144,(0.3+(0.8*acaso((k_142+0.3)))),((-0.3)-(0.8*t_141)));
final double op_146=((Math.min(1.0,(t_141*5.0))*Math.min(1.0,((1.0-t_141)*3.0)))*dentro_108.f(a_144));
losango_125.f(p_145,((x_143>0.45)?mix(0.1,0.2,acaso((k_142+0.8))):0.08),((x_143>0.45)?K19:K20),op_146,((0.785+(T_76*0.8))+n_139));
}
}
}
}
final double dt_147=(Double.isNaN(m_tPouso)?9.0:(m_tempo-m_tPouso));
if((dt_147<0.95)){
{
final double k_148=(dt_147/0.95);
final double R_149=(3.0+(19.0*(1.0-Math.exp(((-3.4)*dt_147)))));
final double y_150=(24.2+(alt/0.05859375));
{
double n_151=0.0;
for(;(n_151<40.0);n_151++){
final double n_152=n_151;
{
final double a_153=(((n_152+(0.5*acaso(n_152)))/40.0)*6.283);
final double x_154=(R_149*(0.9+(0.2*acaso((n_152+0.5)))));
final double h_155=(mix(0.7,1.9,Math.sqrt(k_148))*(0.7+(0.6*acaso((n_152+0.2)))));
final double[] p_156=new double[]{(Math.cos(a_153)*x_154),(y_150-(h_155*0.75)),(Math.sin(a_153)*x_154)};
pt(p_156,h_155,(vdd((n_152%3.0))?K21:K22),((0.3*(1.0-k_148))*Math.min(1.0,(dt_147*14.0))));
if(vdd((n_152%2.0))){
pt(new double[]{(p_156[0]*1.04),((y_150-0.3)-((2.4*Math.abs(Math.sin(((dt_147*5.0)+n_152))))*(1.0-k_148))),(p_156[2]*1.04)},0.13,K23,(1.0-k_148));
}
}
}
}
}
}
}
@Override protected boolean grao(Grao g_157){
final double T_158=g_157.t;
final double chao_159=(24.35+(alt/0.05859375));
final boolean baixo_160=(g_157.p[1]>12.0);
final double nas_161=Math.min(1.0,(T_158*16.0));
final boolean est_162=((!Double.isNaN(m_tPouso)&&(Math.abs(((m_tempo-T_158)-m_tPouso))<0.03))&&((hip(g_157.v[0],g_157.v[2])*Math.exp((2.6*T_158)))>28.0));
if((g_157.s<0.4)){
{
final double s_163=(g_157.s/0.4);
final double H_164=(mix(0.55,1.9,Math.sqrt(x_t))*(0.75+(0.5*s_163)));
final double op_165=((0.085*nas_161)*(1.0-x_t));
final double[] co_166=((s_163>0.5)?K24:K25);
{
double k_167=0.0;
for(;(k_167<3.0);k_167++){
{
final double w_168=((s_163*6.0)+(k_167*2.1));
final double t_169=Math.cos(w_168);
final double[] o_170=new double[]{(x_p[0]+(((x_r[0]*t_169)*H_164)*0.7)),(x_p[1]+(((x_r[1]*t_169)*H_164)*0.7)),(x_p[2]+(((x_r[2]*t_169)*H_164)*0.7))};
if(baixo_160){
o_170[1]=(chao_159-(H_164*(0.45+(0.18*k_167))));
}
else{
o_170[1]+=((Math.sin(w_168)*H_164)*0.6);
}
pt(o_170,(H_164*(1.0-(0.2*k_167))),co_166,op_165);
}
}
}
return true;
}
}
final boolean sal_171=(g_157.s>0.7);
final double[] x_172=x_p.clone();
final double a_173=(0.785+(((g_157.s-0.5)*9.0)*T_158));
if(baixo_160){
{
final double am_174=(((3.2*(est_162?2.4:1.0))*(sal_171?1.0:0.6))*(0.6+(0.8*((g_157.s*17.0)%1.0))));
final double fr_175=(T_158/0.46);
final double n_176=Math.floor(fr_175);
final double e_177=(fr_175-n_176);
x_172[1]=((chao_159-x_h)-((((am_174*Math.pow(0.42,n_176))*4.0)*e_177)*(1.0-e_177)));
}
}
final double H_178=(sal_171?(x_h*1.05):(x_h*0.62));
final double t_179=Math.cos(a_173);
final double t_180=Math.sin(a_173);
final double[] ex_181=new double[]{(((x_r[0]*t_179)+(x_u[0]*t_180))*H_178),(((x_r[1]*t_179)+(x_u[1]*t_180))*H_178),(((x_r[2]*t_179)+(x_u[2]*t_180))*H_178)};
final double t_182=Math.cos(a_173);
final double t_183=Math.sin(a_173);
final double[] ey_184=new double[]{(((x_u[0]*t_182)-(x_r[0]*t_183))*H_178),(((x_u[1]*t_182)-(x_r[1]*t_183))*H_178),(((x_u[2]*t_182)-(x_r[2]*t_183))*H_178)};
final double[] co_185=(sal_171?K28:((x_t<0.4)?K26:K27));
final double op_186=(nas_161*Math.min(1.0,((1.0-x_t)*2.6)));
if(sal_171){
quad(x_172,new double[]{(ex_181[0]*2.1),(ex_181[1]*2.1),(ex_181[2]*2.1)},new double[]{(ey_184[0]*2.1),(ey_184[1]*2.1),(ey_184[2]*2.1)},K29,(op_186*0.14));
}
quad(x_172,ex_181,ey_184,co_185,op_186);
return true;
}
}
