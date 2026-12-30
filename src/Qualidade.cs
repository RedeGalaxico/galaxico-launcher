using System;
using System.Collections.Generic;
using System.Drawing;
using System.Globalization;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>Opções avançadas: qualidade por parte do jogo, renderização e memória.</summary>
    sealed class Qualidade : Dialogo
    {
        readonly string jogo;
        readonly Dictionary<string, Seletor> opcoes = new Dictionary<string, Seletor>();
        readonly Dictionary<string, string> dados;
        readonly Label conselho;
        readonly List<int> tamanhos = new List<int>();   // 0 = automática
        readonly Dictionary<string, string[]> estimativas;
        readonly Seletor renderizacao, memoriaJava, shader;
        readonly int ram = Memoria.RamDoPc();

        public Qualidade(string jogo, float k) : base("Opções avançadas", 460, 756, k)
        {
            this.jogo = jogo;
            dados = ArquivoQualidade.Ler(jogo);
            estimativas = ImpactoQualidade.Estimativas();
            Rotulo("Aqui você ajusta cada parte. Na maioria dos casos, basta a qualidade geral da tela principal.", 24, 12, 412, 36, 10, false, Cores.Secundario);

            Secao("Texturas", 52);
            Adicionar("texturas.itens", "Itens", 80, false);
            Adicionar("texturas.hud", "Telas e bancadas", 114, false);
            Adicionar("texturas.armaduras", "Armaduras", 148, false);
            Adicionar("texturas.naves", "Naves", 182, false);
            Adicionar("texturas.npcs", "Moradores", 216, false);
            Adicionar("texturas.mobs", "Criaturas", 250, false);

            Secao("Formas 3D das naves", 290);
            Adicionar("naves", "Todas as naves", 318, false);
            Adicionar("naves.agulha", "Agulha", 352, true);
            Adicionar("naves.vagalume", "Vaga-Lume", 386, true);

            Secao("Desempenho", 426);
            renderizacao = Campo("Renderização", 454);
            renderizacao.Items.AddRange(new object[] { "Automática", "Compatível" });
            string modo;
            dados.TryGetValue("renderizacao", out modo);
            renderizacao.SelectedIndex = modo == "compativel" ? 1 : 0;
            Rotulo("Use Compatível só se a tela ficar preta ou faltarem texturas.", 24, 488, 412, 20, 9.5F, false, Cores.Secundario);

            memoriaJava = Campo("Memória do jogo", 512);
            int escolhida = Memoria.Escolha(dados);
            if (escolhida == 0) escolhida = Memoria.PadraoMb;
            for (int gb = 2; gb <= Math.Max(ram, 8); gb++) tamanhos.Add(gb * 1024);
            if (!tamanhos.Contains(escolhida)) { tamanhos.Add(escolhida); tamanhos.Sort(); }
            tamanhos.Insert(0, 0);
            memoriaJava.Items.Add(new Seletor.Opcao("Automática", ""));
            for (int i = 1; i < tamanhos.Count; i++)
                memoriaJava.Items.Add(new Seletor.Opcao(Memoria.Texto(tamanhos[i]), Demais(tamanhos[i]) ? "alto para este PC" : ""));
            memoriaJava.SelectedIndex = Memoria.Marcada(dados) ||
                Memoria.EhAutomatica(dados) && escolhida == Automatica() ? 0 : tamanhos.IndexOf(escolhida);
            memoriaJava.SelectedIndexChanged += delegate { Aconselhar(); };
            conselho = Rotulo("", 24, 548, 412, 38, 9.5F, false, Cores.Secundario);
            Aconselhar();

            shader = Campo("Shaders", 594);
            shader.Items.AddRange(Shaders.Nomes);
            shader.SelectedIndex = Array.IndexOf(Shaders.Ids, Shaders.Escolha(dados) ?? Shaders.Desligado);
            Rotulo("Complementary Unbound, de EminGT: luz, sombras e água. Pesa bastante na placa de vídeo.", 24, 630, 412, 36, 9.5F, false, Cores.Secundario);

            var impacto = new Elo("Ver quanto cada opção ocupa", escala) { Location = new Point(S(20), S(664)) };
            impacto.Click += delegate
            {
                using (var janela = new ImpactoQualidade(chave => Valor(chave) ?? Valor("naves"), escala))
                    janela.ShowDialog(this);
            };
            var cancelar = new Botao("Cancelar", false, escala, 11) { Location = new Point(S(24), S(700)), Size = new Size(S(142), S(42)) };
            var salvar = new Botao("Salvar", true, escala, 11) { Location = new Point(S(178), S(700)), Size = new Size(S(258), S(42)) };
            cancelar.Click += delegate { Close(); };
            salvar.Click += delegate
            {
                try { Gravar(); DialogResult = DialogResult.OK; }
                catch (Exception e) { MessageBox.Show(this, Erros.Explicar(e), "Não foi possível salvar", MessageBoxButtons.OK, MessageBoxIcon.Warning); }
            };
            Controls.AddRange(new Control[] { impacto, cancelar, salvar });
            AcceptButton = salvar;
        }

        void Secao(string texto, int y) { Rotulo(texto, 24, y, 412, 24, 13, true, Cores.Menta); }

        Seletor Campo(string nome, int y, bool recuo = false)
        {
            Rotulo(nome, recuo ? 42 : 24, y + 5, recuo ? 146 : 164, 24, 10.5F, false, Cores.Marfim);
            var c = new Seletor(nome, escala) { Location = new Point(S(194), S(y)), Width = S(242) };
            Controls.Add(c);
            return c;
        }

        void Adicionar(string chave, string nome, int y, bool herdar)
        {
            var c = Campo(nome, y, herdar);
            c.AccessibleName = (chave.StartsWith("texturas.") ? "Texturas: " : "Formas 3D: ") + nome;
            if (herdar) c.Items.Add("Igual às outras");
            for (int i = 0; i < Niveis.Ids.Length; i++) c.Items.Add(new Seletor.Opcao(Niveis.Nome(Niveis.Ids[i]), estimativas[chave][i]));
            string valor;
            dados.TryGetValue(chave, out valor);
            int n = Array.IndexOf(Niveis.Ids, valor);
            c.SelectedIndex = n >= 0 ? n + (herdar ? 1 : 0) : 0;
            opcoes.Add(chave, c);
            c.SelectedIndexChanged += delegate { Aconselhar(); };
        }

        string Valor(string chave)
        {
            var c = opcoes[chave];
            int n = c.SelectedIndex - (c.Items.Count - Niveis.Ids.Length);
            return n < 0 ? null : Niveis.Ids[n];
        }

        bool Demais(int mb) { return ram > 0 && mb > Memoria.Limite(ram) * 1024; }
        int Automatica() { return Memoria.Automatica(Niveis.Necessidade(Valor), ram); }

        void Aconselhar()
        {
            if (conselho == null) return;
            int ideal = Niveis.Necessidade(Valor), mb = tamanhos[memoriaJava.SelectedIndex];
            bool automatica = mb == 0;
            if (automatica) mb = Automatica();
            bool demais = !automatica && Demais(mb), pouco = mb < ideal * 1024;
            conselho.ForeColor = demais || pouco ? Cores.Ambar : Cores.Secundario;
            conselho.Text = demais ? "Este valor é alto para a RAM deste PC. O Windows pode ficar lento."
                : pouco ? "Estas texturas pedem " + ideal + " GB" + (automatica ? ", e este PC tem pouca RAM. Baixe a qualidade." : ". Com menos, o jogo pode travar.")
                : automatica ? "O launcher vai usar " + Memoria.Texto(mb) + " com estas opções." : "Este valor serve para estas opções.";
        }

        internal void Gravar()
        {
            foreach (var chave in opcoes.Keys)
            {
                var valor = Valor(chave);
                if (valor == null) dados.Remove(chave); else dados[chave] = valor;
            }
            string salvo;
            dados.TryGetValue("renderizacao", out salvo);
            string selecionado = renderizacao.SelectedIndex == 1 ? "compativel" : "auto";
            if ((salvo ?? "auto") != selecionado) dados["renderizacao.revisao"] = Guid.NewGuid().ToString("N");
            dados["renderizacao"] = selecionado;
            int mb = tamanhos[memoriaJava.SelectedIndex];
            if (mb == 0) Memoria.GuardarAutomatica(dados, Automatica()); else Memoria.Guardar(dados, mb);
            Shaders.Guardar(dados, Shaders.Ids[shader.SelectedIndex]);
            ArquivoQualidade.Gravar(jogo, dados);
        }
    }
}
