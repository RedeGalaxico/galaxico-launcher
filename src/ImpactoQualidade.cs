using System;
using System.Collections.Generic;
using System.Drawing;
using System.Globalization;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    sealed class ImpactoQualidade : Form
    {
        static readonly CultureInfo Pt = CultureInfo.GetCultureInfo("pt-BR");
        static readonly string[] Niveis = { "alta", "media", "baixa" };
        static readonly int[] Colunas = { 24, 160, 290, 420, 550, 668 };
        readonly float escala;

        public ImpactoQualidade(Func<string, string> escolha, float k)
        {
            var area = Screen.FromPoint(Cursor.Position).WorkingArea;
            escala = Math.Min(k, Math.Min((area.Width - 40F) / 692F, (area.Height - 60F) / 616F));
            AutoScaleMode = AutoScaleMode.None;
            ClientSize = new Size(S(692), S(616));
            Text = "Galáxico · Impacto das opções";
            BackColor = Cores.Petroleo;
            FormBorderStyle = FormBorderStyle.FixedDialog;
            MaximizeBox = MinimizeBox = false;
            StartPosition = FormStartPosition.CenterParent;

            var dados = LerDados();
            Rotulo("Texturas configuráveis", 24, 14, 640, 24, 15, Cores.Menta);
            Rotulo("MiB de pixels RGBA8 antes da montagem dos atlas. Verde marca sua seleção.", 24, 42, 644, 24, 9.5F, Cores.Marfim);
            Tabela(Json.Lista(dados, "texturas"), 71, "Categoria", escolha, false);
            Rotulo("Modelos 3D das naves", 24, 260, 640, 26, 15, Cores.Menta);
            Rotulo("Triângulos e MiB dos arquivos das malhas de todas as variantes por família.", 24, 288, 644, 25, 9.5F, Cores.Marfim);
            Tabela(Json.Lista(dados, "modelos"), 316, "Nave", escolha, true);

            Rotulo("Memória medida no Minecraft", 24, 417, 644, 26, 15, Cores.Menta);
            Rotulo("Teste de abertura com a mesma qualidade nos cinco grupos de texturas.", 24, 444, 644, 21, 9.5F, Cores.Marfim);
            var referencia = Json.Lista(dados, "referencia");
            Rotulo("Pico de RAM do cliente  •  " + LinhaReferencia(referencia, "ram"), 24, 470, 644, 21, 9.5F, Cores.Marfim);
            Rotulo("VRAM est. dos atlas de itens e blocos  •  " + LinhaReferencia(referencia, "atlas"), 24, 491, 644, 21, 9.5F, Cores.Marfim);
            Rotulo("Os atlas incluem outros recursos e espaço de montagem. A RAM inclui JVM, jogo e mods.", 24, 520, 644, 31, 9.5F, Cores.Secundario);
            var fechar = new Botao("Voltar", true) { Location = new Point(S(514), S(562)), Size = new Size(S(154), S(39)), Font = Fontes.Texto(10, true) };
            fechar.Click += delegate { Close(); };
            Controls.Add(fechar);
            KeyPreview = true;
            KeyDown += (s, e) => { if (e.KeyCode == Keys.Escape) Close(); };
        }

        static Dictionary<string, object> LerDados()
        {
            using (var leitor = new StreamReader(Assembly.GetExecutingAssembly().GetManifestResourceStream("Galaxico.impacto.json")))
                return Json.Objeto(leitor.ReadToEnd());
        }

        internal static Dictionary<string, string[]> Estimativas()
        {
            var dados = LerDados();
            var estimativas = new Dictionary<string, string[]>();
            var quadro = new long[3];
            foreach (var grupo in new[] { "texturas", "modelos" }) {
                bool modelo = grupo == "modelos";
                foreach (var item in Json.Lista(dados, grupo)) {
                    var niveis = Json.Lista(item, "niveis");
                    var valores = new string[3];
                    for (int i = 0; i < valores.Length; i++) {
                        long bytes = Json.Long(niveis[i], "bytes", 0);
                        valores[i] = MiB(bytes, modelo ? 1 : 0);
                        if (modelo) quadro[i] += bytes;
                    }
                    estimativas[Json.Str(item, "id")] = valores;
                }
            }
            estimativas["naves"] = Array.ConvertAll(quadro, bytes => MiB(bytes, 1));
            return estimativas;
        }

        static string LinhaReferencia(List<Dictionary<string, object>> referencia, string campo)
        {
            return string.Join("  /  ", referencia.ConvertAll(item =>
                Json.Str(item, "nivel") + " " + MiB(Json.Long(item, campo, 0), 0)).ToArray());
        }

        void Tabela(List<Dictionary<string, object>> linhas, int y, string titulo, Func<string, string> escolha, bool modelo)
        {
            var cabecalho = new[] { titulo, "Alta", "Média", "Baixa", modelo ? "Redução" : "Economia máx." };
            for (int i = 0; i < cabecalho.Length; i++)
                Celula(cabecalho[i], i, y, 22, Cores.PlacaLuz, Cores.Marfim);
            y += 22;
            var totais = new long[3];
            foreach (var linha in linhas) {
                var niveis = Json.Lista(linha, "niveis");
                var selecionado = escolha(Json.Str(linha, "id"));
                var altura = modelo ? 31 : 26;
                Celula(Json.Str(linha, "nome"), 0, y, altura, Cores.Placa, Cores.Marfim);
                for (int i = 0; i < Niveis.Length; i++) {
                    var nivel = niveis[i];
                    long bytes = Json.Long(nivel, "bytes", 0);
                    totais[i] += bytes;
                    var texto = MiB(bytes, modelo ? 1 : 0);
                    if (modelo) texto = Quantidade(nivel) + " · " + texto;
                    bool ativo = Niveis[i] == selecionado;
                    Celula(texto, i + 1, y, altura, ativo ? Cores.PlacaLuz : Cores.Placa, ativo ? Cores.Menta : Cores.Marfim);
                }
                var max = modelo
                    ? (1 - (double)Json.Long(niveis[2], "triangulos", 0) / Json.Long(niveis[0], "triangulos", 1)).ToString("P0", Pt)
                    : MiB(Json.Long(niveis[0], "bytes", 0) - Json.Long(niveis[2], "bytes", 0), 0);
                Celula(max, 4, y, altura, Cores.Placa, Cores.Menta);
                y += altura;
            }
            if (!modelo) {
                Celula("Subtotal de pixels", 0, y, 23, Cores.PlacaLuz, Cores.Marfim);
                for (int i = 0; i < totais.Length; i++)
                    Celula(MiB(totais[i], 0), i + 1, y, 23, Cores.PlacaLuz, Cores.Marfim);
                Celula(MiB(totais[0] - totais[2], 0), 4, y, 23, Cores.PlacaLuz, Cores.Menta);
            }
        }

        static string Quantidade(Dictionary<string, object> nivel)
        {
            return Json.Long(nivel, "triangulos", 0).ToString("N0", Pt);
        }

        static string MiB(long bytes, int casas)
        {
            return (bytes / 1048576.0).ToString("N" + casas, Pt) + " MiB";
        }

        int S(int n) { return (int)Math.Round(n * escala); }

        void Celula(string texto, int coluna, int y, int h, Color fundo, Color cor)
        {
            var l = Rotulo(texto, Colunas[coluna], y, Colunas[coluna + 1] - Colunas[coluna] - 2, h - 1, 9F, cor);
            l.BackColor = fundo;
            l.Padding = new Padding(S(5), 0, 0, 0);
            l.TextAlign = ContentAlignment.MiddleLeft;
        }

        Label Rotulo(string texto, int x, int y, int w, int h, float pt, Color cor)
        {
            var l = new Label { Text = texto, Location = new Point(S(x), S(y)), Size = new Size(S(w), S(h)),
                Font = Fontes.Texto(pt, pt >= 11), ForeColor = cor };
            Controls.Add(l);
            return l;
        }
    }
}
