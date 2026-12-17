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
        readonly Seletor renderizacao;
        const string MemoriaTexturas = @"Estimativa com os cinco grupos no mesmo nível.

Alta   •   RAM 8,9 GiB   •   VRAM dos atlas 1,81 GiB
Média   •   RAM 8,2 GiB   •   VRAM dos atlas 0,84 GiB
Baixa   •   RAM 8,1 GiB   •   VRAM dos atlas 0,63 GiB

RAM física no pico de abertura. VRAM estimada dos atlas de itens e blocos, sem mipmaps. O total varia por PC e cena. O modo Compatível pode usar mais RAM.";

        int S(int n) { return (int)Math.Round(n * escala); }

        public Qualidade(string jogo, float k)
        {
            var area = Screen.FromPoint(Cursor.Position).WorkingArea;
            escala = Math.Min(k, Math.Min((area.Height - 54F) / 570F, (area.Width - 32F) / 460F));
            arquivo = Path.Combine(jogo, "launcher", "qualidade.properties");
            if (File.Exists(arquivo))
                foreach (var linha in File.ReadAllLines(arquivo)) {
                    int i = linha.IndexOf('=');
                    if (i > 0) dados[linha.Substring(0, i).Trim()] = linha.Substring(i+1).Trim();
                }
            Text = "Galáxico · Qualidade";
            BackColor = Cores.Petroleo;
            AutoScaleMode = AutoScaleMode.None;
            ClientSize = new Size(S(460), S(570));
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = MinimizeBox = false;
            StartPosition = FormStartPosition.CenterParent;
            Rotulo("Modelos de naves", 24, 14, 15, Cores.Menta);
            Adicionar("naves", "Naves", 45, false);
            Adicionar("naves.agulha", "Agulha", 81, true);
            Adicionar("naves.vagalume", "Vaga-Lume", 117, true);
            resumo = Rotulo("", 24, 153, 10, Cores.Menta);
            Atualizar();
            Rotulo("Texturas", 24, 187, 15, Cores.Menta);
            Adicionar("texturas.naves", "Naves", 220, false);
            Adicionar("texturas.armaduras", "Armaduras", 256, false);
            Adicionar("texturas.itens", "Itens", 292, false);
            Adicionar("texturas.mobs", "Mobs", 328, false);
            Adicionar("texturas.npcs", "NPCs", 364, false);
            Rotulo("Renderização", 24, 413, 11, Cores.Menta);
            renderizacao = new Seletor("Renderização", escala) { Location = new Point(S(194), S(410)), Width = S(242) };
            renderizacao.Items.AddRange(new object[] { "GPU automática", "Compatível" });
            string modo;
            dados.TryGetValue("renderizacao", out modo);
            renderizacao.SelectedIndex = modo == "compativel" ? 1 : 0;
            Controls.Add(renderizacao);
            Rotulo("Abra o Minecraft novamente.", 24, 470, 10, Cores.Secundario);
            var memoria = new Botao("RAM e VRAM", false) {
                Location = new Point(S(310), S(459)), Size = new Size(S(126), S(36)),
                Font = Fontes.Texto(10, true)
            };
            memoria.Click += delegate {
                MessageBox.Show(this, MemoriaTexturas, "Memória das texturas", MessageBoxButtons.OK, MessageBoxIcon.Information);
            };
            Controls.Add(memoria);
            var cancelar = new Botao("Cancelar", false) { Location = new Point(S(24),S(512)), Size = new Size(S(142),S(42)), Font = Fontes.Texto(11,true) };
            var salvar = new Botao("Salvar", true) { Location = new Point(S(178),S(512)), Size = new Size(S(258),S(42)), Font = Fontes.Texto(11,true) };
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
            string salvo;
            dados.TryGetValue("renderizacao", out salvo);
            string selecionado = renderizacao.SelectedIndex == 1 ? "compativel" : "auto";
            if ((salvo ?? "auto") != selecionado) dados["renderizacao.revisao"] = Guid.NewGuid().ToString("N");
            dados["renderizacao"] = selecionado;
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
