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
        readonly Label resumo, conselho;
        readonly List<int> tamanhos = new List<int>();
        readonly Dictionary<string, string[]> estimativas;
        readonly Seletor renderizacao, memoriaJava;
        int S(int n) { return (int)Math.Round(n * escala); }

        public Qualidade(string jogo, float k)
        {
            var area = Screen.FromPoint(Cursor.Position).WorkingArea;
            escala = Math.Min(k, Math.Min((area.Height - 54F) / 642F, (area.Width - 32F) / 460F));
            arquivo = Path.Combine(jogo, "launcher", "qualidade.properties");
            if (File.Exists(arquivo))
                foreach (var linha in File.ReadAllLines(arquivo)) {
                    int i = linha.IndexOf('=');
                    if (i > 0) dados[linha.Substring(0, i).Trim()] = linha.Substring(i+1).Trim();
                }
            Text = "Galáxico · Qualidade";
            BackColor = Cores.Petroleo;
            AutoScaleMode = AutoScaleMode.None;
            ClientSize = new Size(S(460), S(642));
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = MinimizeBox = false;
            StartPosition = FormStartPosition.CenterParent;
            estimativas = ImpactoQualidade.Estimativas();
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
            Adicionar("texturas.hud", "HUDs e bancadas", 400, false);
            Rotulo("Renderização", 24, 449, 11, Cores.Menta, 182);
            renderizacao = new Seletor("Renderização", escala) { Location = new Point(S(194), S(446)), Width = S(242) };
            renderizacao.Items.AddRange(new object[] { "GPU automática", "Compatível" });
            string modo;
            dados.TryGetValue("renderizacao", out modo);
            renderizacao.SelectedIndex = modo == "compativel" ? 1 : 0;
            Controls.Add(renderizacao);
            Rotulo("RAM do Java", 24, 485, 11, Cores.Menta, 182);
            memoriaJava = new Seletor("RAM do Java", escala) { Location = new Point(S(194), S(482)), Width = S(242) };
            int escolhida = Memoria.Escolha(dados), ram = Memoria.RamDoPc();
            if (escolhida == 0) escolhida = Memoria.PadraoMb;
            for (int gb = 2; gb <= Math.Max(ram, 8); gb++) tamanhos.Add(gb * 1024);
            if (!tamanhos.Contains(escolhida)) { tamanhos.Add(escolhida); tamanhos.Sort(); }
            foreach (int mb in tamanhos)
                memoriaJava.Items.Add(new Seletor.Opcao((mb / 1024.0).ToString("0.#", System.Globalization.CultureInfo.GetCultureInfo("pt-BR")) + " GB",
                    mb == Memoria.PadraoMb ? "padrão" : Demais(mb, ram) ? "alto para este PC" : ""));
            memoriaJava.SelectedIndex = tamanhos.IndexOf(escolhida);
            memoriaJava.SelectedIndexChanged += delegate { Aconselhar(); };
            Controls.Add(memoriaJava);
            conselho = Rotulo("", 24, 519, 9.5F, Cores.Secundario, 304);
            conselho.Height = S(58);
            Aconselhar();
            var memoria = new Botao("Ver impacto", false) {
                Location = new Point(S(310), S(531)), Size = new Size(S(126), S(36)),
                Font = Fontes.Texto(10, true)
            };
            Action mostrarImpacto = delegate {
                using (var janela = new ImpactoQualidade(
                    chave => Valor(chave) ?? (chave.StartsWith("naves.") ? Valor("naves") : "alta"), escala))
                    janela.ShowDialog(this);
            };
            memoria.Click += delegate { mostrarImpacto(); };
            Controls.Add(memoria);
            var cancelar = new Botao("Cancelar", false) { Location = new Point(S(24),S(584)), Size = new Size(S(142),S(42)), Font = Fontes.Texto(11,true) };
            var salvar = new Botao("Salvar", true) { Location = new Point(S(178),S(584)), Size = new Size(S(258),S(42)), Font = Fontes.Texto(11,true) };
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
                if (e.KeyCode == Keys.Enter) {
                    e.SuppressKeyPress = true;
                    if (ActiveControl == memoria) mostrarImpacto();
                    else if (ActiveControl == cancelar) Close();
                    else confirmar();
                }
            };
        }

        protected override void OnHandleCreated(EventArgs e)
        {
            base.OnHandleCreated(e);
            Nativo.TituloEscuro(Handle);
        }

        Label Rotulo(string texto, int x, int y, float pt, Color cor, int limiteDireita = 436)
        {
            var l = new Label { Text = texto, Location = new Point(S(x),S(y)), Size = new Size(S(limiteDireita) - S(x), S(29)),
                Font = Fontes.Texto(pt, pt > 10), ForeColor = cor };
            Controls.Add(l);
            return l;
        }

        void Adicionar(string chave, string nome, int y, bool herdar)
        {
            Rotulo(nome, herdar ? 42 : 24, y+3, 11, herdar ? Cores.Marfim : Cores.Ambar, 182);
            var c = new Seletor(nome, escala) { Location = new Point(S(194), S(y)), Width = S(242) };
            if (herdar) c.Items.Add("Seguir Naves");
            var titulos = new[] { "Alta", "Média", "Baixa" };
            var valores = estimativas[chave];
            for (int i = 0; i < titulos.Length; i++) c.Items.Add(new Seletor.Opcao(titulos[i], valores[i]));
            string valor;
            dados.TryGetValue(chave, out valor);
            c.SelectedIndex = valor == "baixa" ? c.Items.Count-1 : valor == "media" ? c.Items.Count-2 : valor == "alta" ? c.Items.Count-3 : 0;
            opcoes.Add(chave,c);
            c.SelectedIndexChanged += delegate { Atualizar(); Aconselhar(); };
            Controls.Add(c);
        }

        string Valor(string chave)
        {
            var c = opcoes[chave];
            return c.SelectedIndex == c.Items.Count-1 ? "baixa" : c.SelectedIndex == c.Items.Count-2 ? "media" : c.SelectedIndex == c.Items.Count-3 ? "alta" : null;
        }

        // O Windows e os outros programas precisam de uns 4 GB fora do Minecraft.
        static bool Demais(int mb, int ramDoPc) { return ramDoPc > 0 && mb > Math.Max(2, ramDoPc - 4) * 1024; }

        /// <summary>Máximo recomendado em GB para o nível de textura mais alto em uso. Medido com o pacote completo.</summary>
        internal static int Recomendada(string nivel) { return nivel == "baixa" ? 5 : nivel == "media" ? 6 : 7; }

        void Aconselhar()
        {
            if (conselho == null) return;
            string maior = "baixa";
            foreach (var chave in opcoes.Keys)
            {
                if (!chave.StartsWith("texturas.")) continue;
                string v = Valor(chave);
                if (v == "alta" || (v == "media" && maior == "baixa")) maior = v;
            }
            int mb = tamanhos[memoriaJava.SelectedIndex], ideal = Recomendada(maior);
            bool demais = Demais(mb, Memoria.RamDoPc()), pouco = mb < ideal * 1024;
            conselho.ForeColor = demais || pouco ? Cores.Ambar : Cores.Secundario;
            conselho.Text = "Texturas: Baixa " + Recomendada("baixa") + " GB, Média " + Recomendada("media") + " GB, Alta " + Recomendada("alta") + " GB.\n" +
                (demais ? "Este valor é alto para a RAM deste PC." : pouco ? "Sua seleção pede " + ideal + " GB. Pode travar." : "Sua escolha atende às texturas atuais.");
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
            Memoria.Guardar(dados, tamanhos[memoriaJava.SelectedIndex]);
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
