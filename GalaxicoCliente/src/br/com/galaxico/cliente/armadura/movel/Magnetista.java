package br.com.galaxico.cliente.armadura.movel;

/** Eletroímãs, alavanca, mangueiras dobráveis e ferrita do Magnetista. Gerado por conversor/converter.js a partir do movimento aprovado: altere a origem e gere de novo. */
final class Magnetista extends Especial{
private static final String[] K0={"d","e"};
private static final double[] K1={0.0,1.0};
private static final double[] K2={1.0,-1.0};
private static final String[] K3={"rightDrape","leftDrape"};
private static final double[] K4={0.0,0.0,0.0};
private static final double[] K5={-6.0,6.0,0.0};
private static final double[] K6={-5.0,2.0,0.0};
private static final double[] K7={6.0,6.0,0.0};
private static final double[] K8={5.0,2.0,0.0};
private static final double[] K9={1.9,3.1,4.3,5.4};
private static final double[] K10={5.0,8.0,10.0,6.0};
private static final double[] K11={62.0,84.0,82.0,58.0};
private static final double[] K12={-1.0,1.0};
private static final double[] K13={30.0,190.0,215.0};
private static final double[] K14={168.0,248.0,255.0};
private static final double[] K15={120.0,235.0,250.0};
private static final double[] K16={60.0,215.0,235.0};
private static final double[] K17={176.0,250.0,255.0};
private static final double[] K18={0.3,1.0,0.2};
Magnetista(){
super(new Cfg(new String[]{"rightForearm","leftForearm"},new double[][]{{-6.5,13.1,0.0},{6.5,13.1,0.0}},new double[][]{{-1.0,0.0,0.0},{1.0,0.0,0.0}},new double[][]{{143.0,244.0,255.0},{47.0,185.0,201.0},{57.0,65.0,74.0}},new double[][]{{232.0,255.0,255.0},{190.0,250.0,255.0}},
1.1,3.1,85.0,new double[]{0.8,1.5},0.2,new double[]{0.15,0.7},3.4,0.0,new double[]{0.24,0.44},6,0.0055,2.0,85,
10.0,20,new double[]{2.6,5.2},new double[]{0.6,1.05}));
mangueiras=new Mangueira[]{new Mangueira("mang_costas_d",12,new double[]{-2.95,4.9,4.35},new double[]{-0.4207580473429521,0.9016243871634688,0.10018048746260765},new double[]{-6.1,7.15,3.05},new double[]{-0.11830845100876486,0.9859037584063738,-0.11830845100876486},4.6,1),
new Mangueira("mang_braco0_d",5,new double[]{-8.75,4.0,-0.35},new double[]{-0.9119215051751063,0.41036467732879783,0.0},new double[]{-9.2,7.95,-0.3},new double[]{0.24253562503633297,0.9701425001453319,0.0},1.9,2),
new Mangueira("mang_braco1_d",5,new double[]{-8.75,4.0,0.65},new double[]{-0.9119215051751063,0.41036467732879783,0.0},new double[]{-9.2,7.95,0.7000000000000001},new double[]{0.24253562503633297,0.9701425001453319,0.0},1.9,2),
new Mangueira("mang_costas_e",12,new double[]{2.95,4.9,4.35},new double[]{0.4207580473429521,0.9016243871634688,0.10018048746260765},new double[]{6.1,7.15,3.05},new double[]{0.11830845100876486,0.9859037584063738,-0.11830845100876486},4.6,1),
new Mangueira("mang_braco0_e",5,new double[]{8.75,4.0,-0.35},new double[]{0.9119215051751063,0.41036467732879783,0.0},new double[]{9.2,7.95,-0.3},new double[]{-0.24253562503633297,0.9701425001453319,0.0},1.9,2),
new Mangueira("mang_braco1_e",5,new double[]{8.75,4.0,0.65},new double[]{0.9119215051751063,0.41036467732879783,0.0},new double[]{9.2,7.95,0.7000000000000001},new double[]{-0.24253562503633297,0.9701425001453319,0.0},1.9,2)};
}
private double h1(double n_86){
final double x_87=(Math.sin(((n_86*127.1)+11.7))*43758.5453);
return (x_87-Math.floor(x_87));
}
@Override protected void passo(double dt_1){
m_abre=ap2(m_abre,Math.max(Math.max(Math.max(ou(m_manual,0.0),(0.07+(0.07*Math.sin((m_tempo*1.05))))),(0.36*m_corrida)),m_flutua),5.0);
}
@Override protected void quadro(){
final double a_2=m_abre;
final double w_3=m_relogio;
final double vib_4=(a_2*(0.5+(0.5*Math.sin((m_tempo*2.1)))));
poe("alavanca",new double[]{(52.0*suave(a_2)),0.0,0.0},null);
poe("bobina_costas",new double[]{((150.0*a_2)+(4.0*Math.sin((w_3*0.8)))),0.0,0.0},null);
L_6:for(int i_5=0;i_5<2;i_5++){
final String l_7=K0[i_5];
{
poe(("polos_"+l_7),new double[]{0.0,0.0,0.0},new double[]{0.0,((0.6*a_2)+(0.05*Math.sin((w_3*1.3)))),0.0});
{
double i_8=0.0;
for(;(i_8<4.0);i_8++){
poe((("bobina_"+l_7)+n(i_8)),new double[]{0.0,((vdd((i_8%2.0))?(-1.0):1.0)*((19.0*a_2)+(2.0*Math.sin(((w_3*0.9)+i_8))))),0.0},new double[]{0.0,(((vdd((i_8%2.0))?(-0.22):0.22)*a_2)+((0.04*vib_4)*Math.sin(((w_3*2.0)+(i_8*1.6))))),0.0});
}
}
}
}
L_10:for(int i_9=0;i_9<2;i_9++){
final double l_11=K1[i_9];
final double s_12=K2[i_9];
final String n_13=K3[i_9];
{
final double L_14=clamp((m_v[(int)(((9.0+(l_11*4.0))+1.0))]-14.0),0.0,130.0);
final double[] r_15=pega(n_13).r;
poe(n_13,new double[]{r_15[0],r_15[1],(r_15[2]-((0.42*L_14)*s_12))},new double[]{((0.004*L_14)*s_12),(0.05*L_14),0.0});
poe(("pistao_"+(vdd(l_11)?"e":"d")),new double[]{0.0,0.0,0.0},new double[]{((0.009*L_14)*s_12),(0.004*L_14),0.0});
}
}
final double[] corpo_16=osso(K4,pega("armorBody"));
{
{
final Giro A_18=pega("armorRightArm");
final double[] f_19=osso(K5,pega("rightForearm"));
final double[] M_20=mul(inv(corpo_16),mul(osso(K6,A_18),f_19));
mangueira(0.0,M_20,null);
}
}
{
{
final Giro A_22=pega("armorRightArm");
final double[] f_23=osso(K5,pega("rightForearm"));
final double[] M_24=f_23;
final double[] dA_25=pega("pistao_d").t;
mangueira(1.0,M_24,dA_25);
}
}
{
{
final Giro A_27=pega("armorRightArm");
final double[] f_28=osso(K5,pega("rightForearm"));
final double[] M_29=f_28;
final double[] dA_30=pega("pistao_d").t;
mangueira(2.0,M_29,dA_30);
}
}
{
{
final Giro A_32=pega("armorLeftArm");
final double[] f_33=osso(K7,pega("leftForearm"));
final double[] M_34=mul(inv(corpo_16),mul(osso(K8,A_32),f_33));
mangueira(3.0,M_34,null);
}
}
{
{
final Giro A_36=pega("armorLeftArm");
final double[] f_37=osso(K7,pega("leftForearm"));
final double[] M_38=f_37;
final double[] dA_39=pega("pistao_e").t;
mangueira(4.0,M_38,dA_39);
}
}
{
{
final Giro A_41=pega("armorLeftArm");
final double[] f_42=osso(K7,pega("leftForearm"));
final double[] M_43=f_42;
final double[] dA_44=pega("pistao_e").t;
mangueira(5.0,M_43,dA_44);
}
}
poe("fx_ferrita_d",new double[]{0.0,0.0,0.0},null);
poe("fx_ferrita_e",new double[]{0.0,0.0,0.0},null);
}
@Override protected Nasce nasce(Fonte f_45,double i_46){
final double[] e_47=vx(f_45.d,f_45.u);
final double fi_48=(sorte()*6.283);
final double te_49=(mix((-80.0),80.0,sorte())*0.017453292519943295);
final double R_50=mix(1.6,5.0,sorte());
final double[] lt_51=som(esc(f_45.d,Math.cos(fi_48)),e_47,Math.sin(fi_48));
final double[] rd_52=som(esc(f_45.u,Math.cos(te_49)),lt_51,Math.sin(te_49));
final double[] tg_53=som(esc(f_45.u,(-Math.sin(te_49))),lt_51,Math.cos(te_49));
return new Nasce(un(som(tg_53,rd_52,0.5)),esc(rd_52,R_50));
}
@Override protected void perto(){
final double[] d_54=x_d;
final double[] r_55=x_r;
final double[] u_56=x_u;
final double c_57=Math.min(1.0,(Math.abs(m_vf)/5.6));
final double q_58=clamp(((-m_vy)/16.0),(-0.5),1.0);
final double T_59=m_tempo;
final double tras_60=((m_vf<0.0)?(-1.0):1.0);
final double ab_61=clamp(m_abre,0.0,1.0);
L_63:for(int i_62=0;i_62<2;i_62++){
final double i_64=i_62;
final Fonte f_65=fonte((int)(i_64));
final double k1_66=((c_57*0.75)*(1.0-Math.max(0.0,q_58)));
final double[] a_67=un(new double[]{((f_65.u[0]*(1.0-k1_66))+(new double[]{0.0,0.55,(0.95*tras_60)}[0]*k1_66)),((f_65.u[1]*(1.0-k1_66))+(new double[]{0.0,0.55,(0.95*tras_60)}[1]*k1_66)),((f_65.u[2]*(1.0-k1_66))+(new double[]{0.0,0.55,(0.95*tras_60)}[2]*k1_66))});
double[] e_68=vx(a_67,d_54);
final double le_69=hip(e_68[0],e_68[1],e_68[2]);
e_68=((le_69<0.15)?r_55:esc(e_68,(1.0/le_69)));
final double[] nz_70=vx(a_67,e_68);
final double[] W_71=new double[]{0.0,((-4.6)*q_58),((4.2*c_57)*tras_60)};
final double vies_72=(clamp((pe(e_68,f_65.d)*1.6),(-1.0),1.0)*26.0);
final double[] O_73=som(f_65.p,f_65.u,((0.6*ab_61)-0.3));
L_75:for(int i_74=0;i_74<4;i_74++){
final double R0_76=K9[i_74];
final double n_77=i_74;
final double N_78=K10[(int)(n_77)];
final double ab2_79=(K11[(int)(n_77)]*((1.0-(0.3*c_57))+(0.25*Math.max(0.0,q_58))));
final double fase_80=(((((T_59*5.0)*(vdd((n_77%2.0))?(-1.0):1.0))*(1.0+(0.6*c_57)))/((2.0*ab2_79)/N_78))+(n_77*0.37));
final double fl_81=Math.floor(fase_80);
final double fr_82=(fase_80-fl_81);
{
double k_83=0.0;
for(;(k_83<N_78);k_83++){
{
final double s_84=((k_83+fr_82)/N_78);
final double id_85=((((k_83-fl_81)*7.0)+(n_77*131.0))+(i_64*517.0));
final double z_88=h1(id_85);
final double z2_89=h1((id_85+0.5));
final double z3_90=h1((id_85+0.25));
final double te_91=((((ab2_79*((2.0*s_84)-1.0))+vies_72)+((z_88-0.5)*7.0))*0.017453292519943295);
final double R_92=((R0_76*(1.0+(0.06*Math.max(0.0,q_58))))+((z2_89-0.5)*0.45));
final double[] rd_93=som(esc(a_67,Math.cos(te_91)),e_68,Math.sin(te_91));
final double[] tg_94=som(esc(a_67,(-Math.sin(te_91))),e_68,Math.cos(te_91));
final double tr_95=(0.07*((1.0+ab_61)+c_57));
final double k2_96=(R_92/5.4);
double[] p_97=som(O_73,rd_93,R_92);
p_97=som(p_97,nz_70,((z3_90-0.5)*1.1));
p_97=som(p_97,W_71,(((k2_96*k2_96)*0.8)+0.08));
p_97=som(p_97,new double[]{Math.sin(((T_59*23.0)+id_85)),Math.sin(((T_59*19.0)+(id_85*2.0))),Math.sin(((T_59*21.0)+(id_85*3.0)))},(tr_95*0.5));
final double op_98=(Math.min(1.0,((s_84*N_78)*1.1))*Math.min(1.0,(((1.0-s_84)*N_78)*1.1)));
final double desv_99=((((z_88-0.5)*0.35)+(0.1*Math.sin(((T_59*1.7)+id_85))))+((0.35*c_57)*(z2_89-0.5)));
final double[] t2_100=som(esc(tg_94,Math.cos(desv_99)),rd_93,Math.sin(desv_99));
final double[] r2_101=vx(nz_70,t2_100);
final double ro_102=(((T_59*(0.5+z_88))*((z2_89>0.5)?1.0:(-1.0)))+(z_88*6.0));
final double le_103=mix(0.3,0.72,z3_90);
final double g_104=mix(0.17,0.33,z2_89);
marca(pe(p_97,d_54));
lasca(p_97,esc(t2_100,le_103),esc(som(esc(r2_101,Math.cos(ro_102)),nz_70,Math.sin(ro_102)),g_104),esc(som(esc(nz_70,Math.cos(ro_102)),r2_101,(-Math.sin(ro_102))),(g_104*0.85)),op_98,clamp((1.35-(R_92/3.4)),0.0,0.9));
}
}
}
}
ordena();
L_106:for(int i_105=0;i_105<2;i_105++){
final double sd_107=K12[i_105];
{
final double[] po_108=som(som(f_65.p,f_65.d,(sd_107*1.05)),f_65.u,(0.6*ab_61));
{
double b_109=0.0;
for(;(b_109<2.0);b_109++){
{
final double t_110=Math.floor(((((T_59*9.0)+(b_109*0.5))+(sd_107*0.25))+(i_64*0.3)));
final double sm_111=((((t_110*13.0)+(b_109*71.0))+((sd_107+2.0)*29.0))+(i_64*307.0));
final double vis_112=h1((sm_111+0.1));
if((vis_112<0.18)){
continue;
}
double[] p_113=som(po_108,x_d,0.15);
final double[] v_114=un(som(som(a_67,r_55,((vdd(b_109)?0.55:(-0.55))+((h1(sm_111)-0.5)*0.9))),u_56,((h1((sm_111+0.7))-0.5)*0.3)));
final double C_115=(((2.0*(0.7+(0.5*h1((sm_111+0.3)))))*(1.0+(0.35*ab_61)))/5.0);
{
double k_116=0.0;
for(;(k_116<5.0);k_116++){
{
final double g_117=((h1((sm_111+(k_116*3.1)))-0.5)*2.1);
final double[] w_118=un(som(som(v_114,r_55,g_117),W_71,(0.05*k_116)));
final double[] fim_119=som(p_113,w_118,C_115);
final double[] mei_120=som(p_113,w_118,(C_115/2.0));
final double[] x_121=esc(w_118,((C_115/2.0)+0.03));
final double[] n2_122=un(vx(w_118,d_54));
final double fd_123=(1.0-((k_116/5.0)*0.55));
quad(mei_120,x_121,esc(n2_122,(0.15*fd_123)),K13,(0.3*fd_123));
quad(mei_120,x_121,esc(n2_122,(0.05*fd_123)),K14,(0.95*fd_123));
if((k_116==2.0)){
{
final double[] y_124=un(som(w_118,r_55,((g_117>0.0)?(-1.1):1.1)));
final double[] m2_125=som(fim_119,y_124,(C_115*0.4));
quad(m2_125,esc(y_124,(C_115*0.4)),esc(un(vx(y_124,d_54)),0.04),K15,0.8);
}
}
p_113=fim_119;
}
}
}
}
}
}
pt(som(po_108,x_d,0.1),(0.42+(0.06*Math.sin(((T_59*11.0)+sd_107)))),K16,(0.22+(0.12*ab_61)));
}
}
}
}
@Override protected boolean grao(Grao g_126){
final double[] p_127=x_p;
final double t_128=x_t;
final double op_129=x_op;
final double h_130=x_h;
final double[] r_131=x_r;
final double[] u_132=x_u;
final double chao_133=((24.25-lugar()[1])-0.12);
final double q_134=(52.0*(0.75+(0.5*g_126.s)));
final double cai_135=(chao?Math.max(0.0,(chao_133-p_127[1])):1000000000.0);
final double des_136=Math.min(cai_135,((q_134*g_126.t)*g_126.t));
final double[] b_137=new double[]{p_127[0],(p_127[1]+des_136),p_127[2]};
final double tp_138=Math.min(g_126.t,Math.sqrt((cai_135/q_134)));
final double o2_139=(Math.min(1.0,(g_126.t*14.0))*Math.min(1.0,((1.0-t_128)*2.6)));
if(g_126.e){
{
final double[] v_140=new double[]{(g_126.v[0]-vel[0]),((g_126.v[1]-vel[1])+(((2.0*q_134)*g_126.t)*((des_136<cai_135)?1.0:0.0))),(g_126.v[2]-vel[2])};
final double s_141=pe(v_140,r_131);
final double w_142=pe(v_140,u_132);
final double m_143=ou(hip(s_141,w_142),1.0);
final double C_144=Math.max(0.12,Math.min(1.6,(m_143*0.0045)));
final double[] x_145=som(esc(r_131,(s_141/m_143)),u_132,(w_142/m_143));
final double[] y_146=som(esc(r_131,((-w_142)/m_143)),u_132,(s_141/m_143));
final double pi_147=(0.6+(0.4*Math.sin(((g_126.t*60.0)+(g_126.s*9.0)))));
quad(b_137,esc(x_145,(C_144*1.3)),esc(y_146,0.17),K13,((0.3*o2_139)*pi_147));
quad(b_137,esc(x_145,C_144),esc(y_146,0.06),K17,(o2_139*pi_147));
return true;
}
}
final double an_148=((g_126.s*20.0)+((tp_138*(5.0+(7.0*g_126.s)))*((g_126.s>0.5)?1.0:(-1.0))));
final double an2_149=((g_126.s*31.0)+(tp_138*(4.0+(5.0*g_126.s))));
final double[] ax_150=new double[]{(Math.cos(an_148)*Math.cos(an2_149)),Math.sin(an2_149),(Math.sin(an_148)*Math.cos(an2_149))};
final double[] e1_151=un(vx(ax_150,K18));
final double[] e2_152=vx(ax_150,e1_151);
final double z_153=(g_126.r*((des_136>=cai_135)?1.0:1.0));
final double[] lx_154=esc(ax_150,(z_153*1.55));
lasca(b_137,lx_154,esc(e1_151,(z_153*0.66)),esc(e2_152,(z_153*0.58)),o2_139,(0.55*(1.0-Math.min(1.0,(t_128*2.2)))));
return true;
}
}
