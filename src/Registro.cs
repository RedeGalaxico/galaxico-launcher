using System;
using System.Drawing;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>O registro técnico, fora da tela principal, com um botão para copiar e mandar no suporte.</summary>
    sealed class Registro : Dialogo
    {
        readonly TextBox texto;

        public Registro(string inicial, float k) : base("Registro", 640, 420, k)
        {
            Rotulo("O que o launcher fez. Se pedir ajuda no Discord, copie e cole este texto.", 20, 14, 600, 22, 10, false, Cores.Secundario);
            var poco = new Panel { Location = new Point(S(20), S(42)), Size = new Size(S(600), S(310)), BackColor = Cores.Poco, Padding = new Padding(S(10)) };
            texto = new TextBox
            {
                Multiline = true, ReadOnly = true, BorderStyle = BorderStyle.None, ScrollBars = ScrollBars.Vertical, Dock = DockStyle.Fill,
                BackColor = Cores.Poco, ForeColor = Cores.Marfim, Font = Fontes.Tecnica(9, escala), Text = inicial, AccessibleName = "Registro"
            };
            texto.Select(0, 0);
            poco.Controls.Add(texto);
            var copiar = new Botao("Copiar texto", true, escala, 11) { Location = new Point(S(20), S(366)), Size = new Size(S(180), S(40)) };
            copiar.Click += delegate
            {
                // O caminho do perfil leva o nome do usuário do Windows.
                string perfil = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
                string t = perfil.Length > 0 ? texto.Text.Replace(perfil, "%USERPROFILE%") : texto.Text;
                try { Clipboard.SetText(t.Length > 0 ? t : " "); copiar.Text = "Copiado"; }
                catch (System.Runtime.InteropServices.ExternalException) { copiar.Text = "Tente de novo"; }
            };
            var fechar = new Botao("Fechar", false, escala, 11) { Location = new Point(S(480), S(366)), Size = new Size(S(140), S(40)) };
            fechar.Click += delegate { Close(); };
            Controls.AddRange(new Control[] { poco, copiar, fechar });
            ActiveControl = copiar;
        }

        public void Adicionar(string s) { texto.AppendText(s + Environment.NewLine); }
        public void Limpar() { texto.Clear(); }
    }
}
