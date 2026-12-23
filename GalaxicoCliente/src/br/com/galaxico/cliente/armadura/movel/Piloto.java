package br.com.galaxico.cliente.armadura.movel;

/** Turbinas, jatos das botas e poeira do Piloto. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Piloto extends Especial{
private static final double[] K0={0.0,1.0};
private static final double[] K1={1.0,-1.0};
private static final String[] K2={"rightDrape","leftDrape"};
private static final String[] K3={"skirt_1","skirt_2","skirt_3"};
private static final double[][] K4={new double[]{228.0,202.0,168.0},new double[]{204.0,174.0,140.0},new double[]{176.0,146.0,116.0}};
private static final double[] K5={204.0,174.0,140.0};
private static final double[] K6={215.0,255.0,252.0};
private static final double[] K7={60.0,224.0,228.0};
private static final double[] K8={120.0,244.0,242.0};
private static final double[] K9={210.0,255.0,252.0};
private double m_fase0=Double.NaN;
private double m_gira=Double.NaN;
private double m_desde=Double.NaN;
private double m_pouso0=Double.NaN;
private double m_forcaPouso=Double.NaN;
private record R0(double[] p,double[] n){}
private interface F0{double f(double a0);}
private interface F1{double f(double a0,double a1);}
private interface F2{double[] f(double a0);}
Piloto(){
super(new Cfg(new String[]{"rightBootShin","leftBootShin"},new double[][]{{-5.6,21.75,-0.1},{5.6,21.75,-0.1}},new double[][]{{-0.8,0.6,0.0},{0.8,0.6,0.0}},new double[][]{{200.0,255.0,250.0},{39.0,214.0,222.0},{11.0,127.0,146.0}},new double[][]{{225.0,255.0,252.0},{190.0,250.0,248.0}},
3.0,5.5,150.0,new double[]{0.4,1.0},0.16,new double[]{0.5,1.5},3.0,0.0,new double[]{0.16,0.34},1000,0.0055,2.4,110,
8.0,30,new double[]{2.6,5.4},new double[]{0.5,1.0}));
}
private double[] mix3(double[] a_96,double[] b_97,double t_98){
final double t_99=mix(a_96[0],b_97[0],t_98);
final double t_100=mix(a_96[1],b_97[1],t_98);
final double t_101=mix(a_96[2],b_97[2],t_98);
return new double[]{t_99,t_100,t_101};
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),0.05),(0.55*m_corrida)),m_flutua),5.0);
double d_2=(m_fase-(Double.isNaN(m_fase0)?m_fase:m_fase0));
d_2-=Math.floor(d_2+.5);
m_fase0=m_fase;
final double no_3=(m_pAnda*(1.0-m_pAr));
m_gira=(ou(m_gira,0.0)+mix(mix(mix((60.0*dt_1),(mix(180.0,288.0,m_pCorre)*Math.abs(d_2)),no_3),(300.0*dt_1),(m_pAr*(1.0-m_flutua))),(360.0*dt_1),Math.max(m_flutua,ou(m_manual,0.0))));
m_desde=((Double.isNaN(m_desde)?9.0:m_desde)+dt_1);
if((m_pouso>(ou(m_pouso0,0.0)+0.02))){
{
if((m_desde>0.12)){
m_forcaPouso=0.0;
}
m_desde=0.0;
m_forcaPouso=Math.max(ou(m_forcaPouso,0.0),m_pouso);
}
}
m_pouso0=m_pouso;
}
@Override protected void quadro(){
final double a_4=ou(m_gira,0.0);
final double z_5=(0.42*Math.sin(((clamp(m_abre,0.0,1.0)*3.141592653589793)/2.0)));
final double vib_6=((0.03*m_abre)*Math.sin((m_tempo*9.0)));
poe("turbina_e",new double[]{0.0,0.0,a_4},null);
poe("turbina_d",new double[]{0.0,0.0,(-a_4)},null);
poe("nucleo_e",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(z_5+vib_6)});
poe("nucleo_d",new double[]{0.0,0.0,0.0},new double[]{0.0,0.0,(z_5-vib_6)});
final double k_7=Math.cos((a_4*0.017453292519943295));
final double q_8=Math.sin((a_4*0.017453292519943295));
final double[] R_9=new double[]{((0.22040354826462671*k_7)+0.7795964517353733),(0.4694715627858909*q_8),(((-0.4145187862775209)*k_7)+0.4145187862775209),((-0.4694715627858909)*q_8),k_7,(0.8829475928589269*q_8),(((-0.4145187862775209)*k_7)+0.4145187862775209),((-0.8829475928589269)*q_8),((0.7795964517353733*k_7)+0.22040354826462671)};
poe("turbina_ombro",new double[]{(Math.atan2(R_9[7],R_9[8])/0.017453292519943295),(Math.asin(clamp((-R_9[6]),(-1.0),1.0))/0.017453292519943295),(Math.atan2(R_9[3],R_9[0])/0.017453292519943295)},null);
poe("nucleo_ombro",new double[]{0.0,0.0,0.0},new double[]{(((-0.8829475928589269)*z_5)*0.9),0.0,(((-0.4694715627858909)*z_5)*0.9)});
L_11:for(int i_10=0;i_10<2;i_10++){
final double l_12=K0[i_10];
final double e_13=K1[i_10];
final String n_14=K2[i_10];
{
final double L_15=clamp((m_v[(int)(((9.0+(l_12*4.0))+1.0))]-12.0),0.0,130.0);
final double[] r_16=pega(n_14).r;
poe(n_14,new double[]{r_16[0],r_16[1],(r_16[2]-((0.26*L_15)*e_13))},new double[]{(((-0.002)*L_15)*e_13),(0.038*L_15),0.0});
}
}
final double[] v_17=m_v;
final F0 Q_18=(double l_19)->{
return ((v_17[(int)((17.0+(l_19*4.0)))]+(v_17[0]*0.6))*0.85);
};
final double q0_20=Q_18.f(0.0);
final double q1_21=Q_18.f(1.0);
final double[] t_24=new double[]{q0_20,Math.max(q0_20,q1_21),q1_21};
L_23:for(int i_22=0;i_22<3;i_22++){
final String n_25=K3[i_22];
final double x_26=t_24[i_22];
{
final double[] r_27=pega(n_25).r;
if((x_26>12.0)){
poe(n_25,new double[]{(r_27[0]-(Math.max(0.0,(x_26+r_27[0]))*clamp(((x_26-12.0)/14.0),0.0,1.0))),r_27[1],r_27[2]},null);
}
}
}
poe("fx_jato_d",new double[]{0.0,0.0,0.0},null);
poe("fx_jato_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_28,double i_29){
final double a_30=((sorte()-0.5)*0.7);
final double b_31=((sorte()-0.5)*0.5);
final double[] e_32=new double[]{((f_28.d[1]*f_28.u[2])-(f_28.d[2]*f_28.u[1])),((f_28.d[2]*f_28.u[0])-(f_28.d[0]*f_28.u[2])),((f_28.d[0]*f_28.u[1])-(f_28.d[1]*f_28.u[0]))};
final double[] t_33=f_28.d;
final double[] d_34=new double[]{((t_33[0]+(e_32[0]*a_30))+(f_28.u[0]*b_31)),((t_33[1]+(e_32[1]*a_30))+(f_28.u[1]*b_31)),((t_33[2]+(e_32[2]*a_30))+(f_28.u[2]*b_31))};
final double n_35=ou(hip(d_34[0],d_34[1],d_34[2]),1.0);
final double l_36=mix(0.3,2.4,sorte());
return new Nasce(new double[]{(d_34[0]/n_35),(d_34[1]/n_35),(d_34[2]/n_35)},new double[]{((d_34[0]/n_35)*l_36),((d_34[1]/n_35)*l_36),((d_34[2]/n_35)*l_36)});
}
@Override protected void perto(){
final double T_37=m_tempo;
final double alt_38=(alt/0.05859375);
final double chao_39=(24.42+alt_38);
final double c_40=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_41=clamp(((-m_vy)/18.0),0.0,1.0);
final double sg_42=((m_vf<0.0)?(-1.0):1.0);
final F1 sorte_49=(double a_50,double b_51)->{
final double x_52=(Math.sin(((a_50*127.1)+(b_51*311.7)))*43758.5453);
return (x_52-Math.floor(x_52));
};
final double Fp_43=clamp(ou(m_forcaPouso,0.0),0.0,1.0);
final double tp_44=(Double.isNaN(m_desde)?9.0:m_desde);
final double po_45=(chao?(Fp_43*Math.min(1.0,(Math.max(0.0,(1.0-(tp_44/0.7)))*1.7))):0.0);
if(((chao&&(tp_44<0.9))&&(Fp_43>0.15))){
{
final double t_46=(tp_44/0.9);
final double ab_47=(1.0-Math.pow((1.0-t_46),2.4));
{
double k_48=0.0;
for(;(k_48<64.0);k_48++){
{
final double a_53=sorte_49.f(k_48,3.0);
final double b_54=sorte_49.f(k_48,9.0);
final double g_55=((((k_48+(a_53*0.8))/64.0)*3.141592653589793)*2.0);
final double r_56=(mix(9.0,(23.0*(0.62+(0.38*b_54))),ab_47)*(0.55+(0.45*Fp_43)));
final double h_57=((mix(0.42,1.05,a_53)*(1.0-(0.45*t_46)))*(0.6+(0.4*Fp_43)));
final double y_58=((chao_39-h_57)-((((((k_48%3.0)==0.0)?3.4:1.3)*b_54)*Math.sin((Math.min(1.0,(t_46*1.35))*3.141592653589793)))*Fp_43));
pt(new double[]{(Math.cos(g_55)*r_56),y_58,(((Math.sin(g_55)*r_56)*0.9)+((m_vf*1.2)*t_46))},h_57,K4[(int)((k_48%3.0))],(Math.min(1.0,((1.0-t_46)*1.9))*(0.55+(0.45*Fp_43))));
if(vdd((k_48%2.0))){
pt(new double[]{((Math.cos(g_55)*r_56)*0.92),(chao_39-(h_57*1.2)),(((Math.sin(g_55)*r_56)*0.84)+((m_vf*1.2)*t_46))},(h_57*2.4),K5,((0.24*(1.0-t_46))*Fp_43));
}
}
}
}
}
}
L_60:for(int i_59=0;i_59<2;i_59++){
final double i_61=i_59;
final Fonte f_62=fonte((int)(i_61));
final double la_63=(vdd(i_61)?1.0:(-1.0));
final double[][] dr_64={new double[]{f_62.d[0],f_62.d[1],f_62.d[2]}};
dr_64[0]=new double[]{mix(dr_64[0][0],(la_63*0.42),(0.85*c_40)),mix(dr_64[0][1],0.3,(0.6*c_40)),mix(dr_64[0][2],(0.95*sg_42),(0.85*c_40))};
dr_64[0]=new double[]{mix(dr_64[0][0],la_63,(0.9*po_45)),mix(dr_64[0][1],0.12,(0.9*po_45)),(dr_64[0][2]*(1.0-(0.7*po_45)))};
dr_64[0]=new double[]{mix(dr_64[0][0],(la_63*0.75),(0.8*q_41)),mix(dr_64[0][1],0.5,(0.8*q_41)),(dr_64[0][2]*(1.0-(0.6*q_41)))};
final double[] t_65=dr_64[0];
final double n0_66=ou(hip(t_65[0],t_65[1],t_65[2]),1.0);
final double[] t_67=dr_64[0];
dr_64[0]=new double[]{(t_67[0]/n0_66),(t_67[1]/n0_66),(t_67[2]/n0_66)};
final double pulsa_68=((0.9+(0.1*Math.sin(((T_37*17.0)+(i_61*2.0)))))+(0.05*Math.sin(((T_37*41.0)+i_61))));
final double L_69=(mix(mix(mix(3.7,6.4,c_40),8.5,q_41),7.0,po_45)*pulsa_68);
final double fo_70=clamp((((0.62+(0.2*c_40))+(0.38*q_41))+(0.4*po_45)),0.0,1.0);
final double[] W_71=new double[]{0.0,((-7.5)*q_41),((1.6*c_40)*sg_42)};
final F2 em_75=(double s_76)->{
final double[] p_77=new double[]{((f_62.p[0]+((dr_64[0][0]*L_69)*s_76))+((W_71[0]*s_76)*s_76)),((f_62.p[1]+((dr_64[0][1]*L_69)*s_76))+((W_71[1]*s_76)*s_76)),((f_62.p[2]+((dr_64[0][2]*L_69)*s_76))+((W_71[2]*s_76)*s_76))};
if((p_77[1]>(chao_39-0.12))){
{
p_77[0]+=((la_63*((p_77[1]-chao_39)+0.12))*0.8);
p_77[1]=(chao_39-0.12);
}
}
return p_77;
};
final java.util.ArrayList<R0> li_72=new java.util.ArrayList<>();
{
double n_73=0.0;
for(;(n_73<=9.0);n_73++){
{
final double s_74=(n_73/9.0);
final double[] A_78=em_75.f(Math.max(0.0,(s_74-0.02)));
final double[] B_79=em_75.f((s_74+0.02));
final double[] t_80=new double[]{(B_79[0]-A_78[0]),(B_79[1]-A_78[1]),(B_79[2]-A_78[2])};
final double[] x_81=new double[]{((x_d[1]*t_80[2])-(x_d[2]*t_80[1])),((x_d[2]*t_80[0])-(x_d[0]*t_80[2])),((x_d[0]*t_80[1])-(x_d[1]*t_80[0]))};
final double l_82=ou(hip(x_81[0],x_81[1],x_81[2]),1.0);
final double w_83=(mix(0.28,0.95,s_74)*((1.0+(0.5*q_41))+po_45));
li_72.add(new R0(em_75.f(s_74),new double[]{((x_81[0]/l_82)*w_83),((x_81[1]/l_82)*w_83),((x_81[2]/l_82)*w_83)}));
}
}
}
{
double n_84=0.0;
for(;(n_84<9.0);n_84++){
{
final double s_85=((n_84+0.5)/9.0);
final R0 A_86=li_72.get((int)(n_84));
final R0 B_87=li_72.get((int)((n_84+1.0)));
{
double e_88=0.0;
for(;(e_88<6.0);e_88++){
{
final double c0_89=((((e_88+0.5)/6.0)*2.0)-1.0);
final double ce_90=(1.0-Math.abs(c0_89));
final double fim_91=(0.72+(0.28*sorte_49.f(e_88,(i_61+Math.floor((T_37*14.0))))));
final double fd_92=clamp(((fim_91-s_85)*3.2),0.0,1.0);
final double op_93=(((fo_70*fd_92)*(0.3+(0.62*ce_90)))*(1.0-(0.35*s_85)));
if((op_93<0.05)){
continue;
}
final double[] x_94=new double[]{((((B_87.p()[0]+(B_87.n()[0]*c0_89))-A_86.p()[0])-(A_86.n()[0]*c0_89))/2.0),((((B_87.p()[1]+(B_87.n()[1]*c0_89))-A_86.p()[1])-(A_86.n()[1]*c0_89))/2.0),((((B_87.p()[2]+(B_87.n()[2]*c0_89))-A_86.p()[2])-(A_86.n()[2]*c0_89))/2.0)};
final double[] y_95=new double[]{(((A_86.n()[0]+B_87.n()[0])/2.0)/6.0),(((A_86.n()[1]+B_87.n()[1])/2.0)/6.0),(((A_86.n()[2]+B_87.n()[2])/2.0)/6.0)};
quad(new double[]{(((A_86.p()[0]+B_87.p()[0])+((A_86.n()[0]+B_87.n()[0])*c0_89))/2.0),(((A_86.p()[1]+B_87.p()[1])+((A_86.n()[1]+B_87.n()[1])*c0_89))/2.0),(((A_86.p()[2]+B_87.p()[2])+((A_86.n()[2]+B_87.n()[2])*c0_89))/2.0)},x_94,y_95,(((ce_90>0.7)&&(s_85<0.55))?mix3(K6,K7,(s_85/0.55)):tom(clamp(((0.3+(s_85*0.55))+((1.0-ce_90)*0.15)),0.0,1.0))),op_93);
}
}
}
}
}
}
pt(f_62.p,((0.42+(0.1*pulsa_68))+(0.2*po_45)),K8,(0.5*fo_70));
{
double k_102=0.0;
for(;(k_102<9.0);k_102++){
{
final double z_103=(((T_37*((1.7+(1.2*c_40))+(1.6*q_41)))+(k_102*0.37))+(i_61*0.21));
final double t_104=(z_103-Math.floor(z_103));
final double g_105=Math.floor(z_103);
final double[] p_106=em_75.f((0.25+(0.8*t_104)));
final double r1_107=(sorte_49.f(k_102,g_105)-0.5);
final double r2_108=(sorte_49.f(g_105,(k_102+7.0))-0.5);
pt(new double[]{(p_106[0]+((r1_107*1.1)*t_104)),Math.min((chao_39-0.2),(p_106[1]+((r2_108*0.9)*t_104))),(p_106[2]+((r2_108*0.8)*t_104))},mix(0.16,0.36,sorte_49.f(k_102,(g_105+3.0))),tom((0.25+(0.5*t_104))),(((fo_70*0.55)*Math.min(1.0,(t_104*5.0)))*(1.0-t_104)));
}
}
}
if(chao){
{
final double pe_109=((clamp((1.0-((((chao_39-1.6)-f_62.p[1])-1.1)/3.2)),0.0,1.0)*(1.0-(0.45*c_40)))*(1.0-(0.8*po_45)));
final double ix_110=(f_62.p[0]+((la_63*(chao_39-f_62.p[1]))*(1.2-(0.5*c_40))));
final double iz_111=(f_62.p[2]+((1.8*c_40)*sg_42));
{
double k_112=0.0;
for(;(k_112<22.0);k_112++){
{
final double vi_113=(0.75+(0.5*sorte_49.f(k_112,1.0)));
final double z_114=(((T_37*vi_113)+(k_112*0.619))+(i_61*0.31));
final double t_115=(z_114-Math.floor(z_114));
final double g_116=Math.floor(z_114);
final double a_117=sorte_49.f(k_112,g_116);
final double b_118=sorte_49.f(g_116,k_112);
final double h_119=mix(0.11,0.28,(Math.pow((1.0-t_115),0.6)*(0.4+(0.6*sorte_49.f((k_112+3.0),g_116)))));
final double longe_120=(t_115*(1.4+(3.6*a_117)));
final double y_121=((chao_39-h_119)-Math.max(0.0,((((b_118*3.4)*t_115)*(1.0-t_115))*2.4)));
final double op_122=(((pe_109*Math.min(1.0,(t_115*8.0)))*Math.min(1.0,((1.0-t_115)*2.2)))*0.95);
if((op_122>0.05)){
pt(new double[]{((ix_110+((la_63*longe_120)*(0.35+(0.65*b_118))))-(la_63*0.5)),y_121,((iz_111+(((a_117-0.5)*2.6)*(1.0+t_115)))+(((t_115*2.2)*c_40)*sg_42))},h_119,K4[(int)((k_112%3.0))],op_122);
}
}
}
}
}
}
}
}
@Override protected boolean grao(Grao g_123){
final double chao_124=(24.42+(alt/0.05859375));
final boolean perto_125=(g_123.p[1]>15.420000000000002);
if((perto_125&&(g_123.s<0.58))){
{
final double q_126=(g_123.s/0.58);
final double B_127=((1.1+(3.2*q_126))*Math.exp(((-2.6)*g_123.t)));
final double y_128=((chao_124-x_h)-(B_127*Math.abs(Math.sin((3.141592653589793*((g_123.t*(1.9+q_126))+0.18))))));
pt(new double[]{x_p[0],y_128,x_p[2]},(x_h*1.25),K4[(int)(Math.floor((q_126*2.99)))],(Math.min(1.0,(g_123.t*14.0))*Math.min(1.0,((1.0-x_t)*2.4))));
return true;
}
}
final double k_129=Math.min(1.0,(x_t*1.9));
if((k_129>=1.0)){
return true;
}
final double[] vr_130=new double[]{(g_123.v[0]-vel[0]),(g_123.v[1]-vel[1]),(g_123.v[2]-vel[2])};
final double s_131=(((vr_130[0]*x_r[0])+(vr_130[1]*x_r[1]))+(vr_130[2]*x_r[2]));
final double w_132=(((vr_130[0]*x_u[0])+(vr_130[1]*x_u[1]))+(vr_130[2]*x_u[2]));
final double m_133=ou(hip(s_131,w_132),1.0);
final double R_134=Math.max((x_h*0.9),Math.min(2.4,(m_133*0.0055)));
final double[] ex_135=new double[]{(((x_r[0]*s_131)+(x_u[0]*w_132))/m_133),(((x_r[1]*s_131)+(x_u[1]*w_132))/m_133),(((x_r[2]*s_131)+(x_u[2]*w_132))/m_133)};
final double[] ey_136=new double[]{((((-x_r[0])*w_132)+(x_u[0]*s_131))/m_133),((((-x_r[1])*w_132)+(x_u[1]*s_131))/m_133),((((-x_r[2])*w_132)+(x_u[2]*s_131))/m_133)};
final double[] pp_137=new double[]{x_p[0],Math.min(x_p[1],(chao_124-0.1)),x_p[2]};
final double o_138=(Math.min(1.0,(g_123.t*18.0))*Math.pow((1.0-k_129),0.7));
quad(pp_137,new double[]{(ex_135[0]*R_134),(ex_135[1]*R_134),(ex_135[2]*R_134)},new double[]{((ey_136[0]*x_h)*0.45),((ey_136[1]*x_h)*0.45),((ey_136[2]*x_h)*0.45)},tom((0.2+(0.6*k_129))),(o_138*0.9));
pt(new double[]{(pp_137[0]-((ex_135[0]*R_134)*0.6)),(pp_137[1]-((ex_135[1]*R_134)*0.6)),(pp_137[2]-((ex_135[2]*R_134)*0.6))},(x_h*0.5),K9,o_138);
return true;
}
}
