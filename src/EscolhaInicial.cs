using System;
using System.Drawing;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>A pergunta da primeira abertura. Fica no lugar da tela principal até o jogador continuar.</summary>
    sealed class EscolhaInicial : Panel
    {
        public readonly bool JaJogava;
        public readonly Botao Continuar;
        public string Escolhido { get; private set; }

        /// <param name="atual">Nível de quem já jogava, ou null na primeira instalação.</param>
        public EscolhaInicial(string atual, int ramGb, int videoMb, float k)
        {
            JaJogava = atual != null;
            string sugerido = Computador.Recomendar(ramGb, videoMb);
            Escolhido = atual ?? sugerido;
            BackColor = Cores.Petroleo;
            Func<double, int> S = v => (int)Math.Round(v * k);
            Action<string, int, int, float, bool, Color> rotulo = (texto, y, h, pt, forte, cor) => Controls.Add(new Label
            {
                Text = texto, UseMnemonic = false, Location = new Point(S(24), S(y)), Size = new Size(S(512), S(h)),
                Font = Fontes.Texto(pt, forte, k), ForeColor = cor
            });
            rotulo("Escolha a qualidade gráfica", 8, 28, 15, true, Cores.Menta);
            bool personalizada = atual == Niveis.Personalizada;   // são quatro cartões: a linha de apoio dá lugar
            if (!personalizada) rotulo("Você pode trocar quando quiser na tela do launcher.", 38, 20, 10, false, Cores.Secundario);

            int n = 0, y0 = personalizada ? 40 : 66, passo = personalizada ? 81 : 86;
            foreach (string nivel in Niveis.Ids)
            {
                string selo = nivel == atual ? "Sua escolha atual" : "";
                if (nivel == sugerido) selo = selo == "" ? "Recomendada para este PC" : "Atual e recomendada para este PC";
                Incluir(new Opcao(nivel, true, k) { Selo = selo, Location = new Point(S(24), S(y0 + passo * n++)), Size = new Size(S(512), S(78)) });
            }
            if (personalizada)
                Incluir(new Opcao(atual, true, k) { Selo = "Sua escolha atual", Location = new Point(S(24), S(y0 + passo * n)), Size = new Size(S(512), S(58)) });

            Continuar = new Botao("CONTINUAR", true, k, 13) { Location = new Point(S(24), S(330)), Size = new Size(S(512), S(48)) };
            if (personalizada) { Continuar.Top = S(346); Continuar.Height = S(38); }
            Controls.Add(Continuar);
        }

        void Incluir(Opcao o)
        {
            o.Ligada = o.Nivel == Escolhido;
            o.AccessibleName = o.Text + (o.Selo == "" ? "" : ", " + o.Selo.ToLowerInvariant());
            o.Click += delegate
            {
                Escolhido = o.Nivel;
                foreach (Control c in Controls)
                {
                    var outra = c as Opcao;
                    if (outra != null) outra.Ligada = outra == o;
                }
            };
            Controls.Add(o);
        }
    }
}
