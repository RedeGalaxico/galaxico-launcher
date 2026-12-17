using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    sealed class Qualidade : Form
    {
        readonly string arquivo;
        readonly float escala;
        readonly Dictionary<string, ComboBox> opcoes = new Dictionary<string, ComboBox>();
        readonly Dictionary<string, string> dados = new Dictionary<string, string>();
        readonly Label resumo;
        int S(int n) { return (int)Math.Round(n * escala); }

        public Qualidade(string jogo, float k)
        {
            escala = k;
            arquivo = Path.Combine(jogo, "launcher", "qualidade.properties");
            if (File.Exists(arquivo))
                foreach (var linha in File.ReadAllLines(arquivo)) {
                    int i = linha.IndexOf('=');
                    if (i > 0) dados[linha.Substring(0, i).Trim()] = linha.Substring(i+1).Trim();
                }
            Text = "Galáxico · Qualidade";
            BackColor = Cores.Petroleo;
            AutoScaleMode = AutoScaleMode.None;
            ClientSize = new Size(S(460), S(368));
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = MinimizeBox = false;
            StartPosition = FormStartPosition.CenterParent;
            Rotulo("Qualidade dos modelos", 24, 18, 15, Cores.Menta);
            Rotulo("Média simplifica detalhes. Baixa corta 60% dos triângulos.", 24, 52, 9.5F, Cores.Marfim);
            Adicionar("naves", "Naves", 95, false);
            Adicionar("naves.agulha", "Agulha", 142, true);
            Adicionar("naves.vagalume", "Vaga-Lume", 186, true);
            resumo = Rotulo("", 24, 237, 10, Cores.Menta);
            Atualizar();
            Rotulo("A mudança vale ao abrir o Minecraft novamente.", 24, 264, 10, Cores.Secundario);
            var cancelar = new Botao("Cancelar", false) { Location = new Point(S(24),S(305)), Size = new Size(S(142),S(42)), Font = Fontes.Texto(11,true) };
            var salvar = new Botao("Salvar", true) { Location = new Point(S(178),S(305)), Size = new Size(S(258),S(42)), Font = Fontes.Texto(11,true) };
            cancelar.Click += delegate { Close(); };
            Action confirmar = delegate {
                try { Gravar(); DialogResult = DialogResult.OK; }
                catch (Exception e) { MessageBox.Show(this, e.Message, "Não foi possível salvar"); }
            };
            salvar.Click += delegate { confirmar(); };
            Controls.AddRange(new Control[] { cancelar, salvar });
            KeyPreview = true;
            KeyDown += (s,e) => {
                var campo = ActiveControl as ComboBox;
                if (campo != null && campo.DroppedDown) return;
                if (e.KeyCode == Keys.Escape) Close();
                if (e.KeyCode == Keys.Enter)
                    { if (ActiveControl == cancelar) Close(); else confirmar(); }
            };
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            Nativo.TituloEscuro(Handle);
        }

        Label Rotulo(string texto, int x, int y, float pt, Color cor)
        {
            var l = new Label { Text = texto, Location = new Point(S(x),S(y)), Size = new Size(S(436-x), S(29)),
                Font = Fontes.Texto(pt, pt > 10), ForeColor = cor };
            Controls.Add(l);
            return l;
        }

        void Adicionar(string chave, string nome, int y, bool herdar)
        {
            var rotulo = Rotulo(nome, herdar ? 42 : 24, y+3, 11, herdar ? Cores.Marfim : Cores.Ambar);
            // Reserve a coluna à direita para o seletor, inclusive com escala de tela fracionária.
            rotulo.Width = S(182) - rotulo.Left;
            var c = new Seletor(nome, escala) { Location = new Point(S(194), S(y)), Width = S(242) };
            if (herdar) c.Items.Add("Seguir Naves");
            c.Items.AddRange(new object[] { "Alta", "Média", "Baixa" });
            string valor;
            dados.TryGetValue(chave, out valor);
            c.SelectedIndex = valor == "baixa" ? c.Items.Count-1 : valor == "media" ? c.Items.Count-2 : valor == "alta" ? c.Items.Count-3 : 0;
            opcoes.Add(chave,c);
            c.SelectedIndexChanged += delegate { Atualizar(); };
            Controls.Add(c);
        }

        string Valor(string chave)
        {
            var c = opcoes[chave];
            return c.SelectedIndex == c.Items.Count-1 ? "baixa" : c.SelectedIndex == c.Items.Count-2 ? "media" : c.SelectedIndex == c.Items.Count-3 ? "alta" : null;
        }

        void Atualizar()
        {
            resumo.Text = "Agulha em " + (Valor("naves.agulha") ?? Valor("naves")).Replace("media","média") +
                "    ·    Vaga-Lume em " + (Valor("naves.vagalume") ?? Valor("naves")).Replace("media","média");
        }

        internal void Gravar()
        {
            foreach (var chave in opcoes.Keys) {
                var valor = Valor(chave);
                if (valor == null) dados.Remove(chave); else dados[chave] = valor;
            }
            Directory.CreateDirectory(Path.GetDirectoryName(arquivo));
            string tmp = arquivo + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try {
                using (var w = new StreamWriter(tmp, false, Utf8.SemBom))
                    foreach (var par in dados) w.WriteLine(par.Key + "=" + par.Value);
                if (File.Exists(arquivo)) File.Replace(tmp, arquivo, null); else File.Move(tmp, arquivo);
            } finally { if (File.Exists(tmp)) File.Delete(tmp); }
        }
    }
}
