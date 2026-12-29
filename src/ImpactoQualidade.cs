using System;
using System.Collections.Generic;
using System.Drawing;
using System.Globalization;
using System.IO;
using System.Reflection;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    sealed class ImpactoQualidade : Dialogo
    {
        static readonly CultureInfo Pt = CultureInfo.GetCultureInfo("pt-BR");
        static readonly int[] Colunas = { 24, 160, 290, 420, 550, 668 };
        static Dictionary<string, object> lidos;

        public ImpactoQualidade(Func<string, string> escolha, float k) : base("Quanto cada opção ocupa", 692, 620, k)
        {
            var dados = LerDados();
            Rotulo("Texturas", 24, 14, 640, 26, 14, true, Cores.Menta);
            Rotulo("Tamanho das imagens abertas, antes de o jogo juntar e compactar. Verde marca sua seleção.", 24, 42, 644, 24, 9.5F, false, Cores.Marfim);
            Tabela(Json.Lista(dados, "texturas"), 71, "Parte", escolha, false);
            Rotulo("Formas 3D das naves", 24, 286, 640, 26, 14, true, Cores.Menta);
            Rotulo("Triângulos e tamanho dos arquivos, somando todas as versões de cada nave.", 24, 314, 644, 25, 9.5F, false, Cores.Marfim);
            Tabela(Json.Lista(dados, "modelos"), 342, "Nave", escolha, true);

            Rotulo("Medição do jogo aberto", 24, 443, 644, 26, 14, true, Cores.Menta);
            Rotulo("Feita na versão 2.10.25, com todas as partes no mesmo nível. Serve só de referência.", 24, 470, 644, 21, 9.5F, false, Cores.Marfim);
            var referencia = Json.Lista(dados, "referencia");
            Rotulo("Pico de RAM  •  " + LinhaReferencia(referencia, "ram"), 24, 496, 644, 21, 9.5F, false, Cores.Marfim);
            Rotulo("Memória de vídeo, estimada  •  " + LinhaReferencia(referencia, "atlas"), 24, 517, 644, 21, 9.5F, false, Cores.Marfim);
            var fechar = new Botao("Voltar", true, escala, 11) { Location = new Point(S(514), S(562)), Size = new Size(S(154), S(42)) };
            fechar.Click += delegate { Close(); };
            Controls.Add(fechar);
            AcceptButton = fechar;
        }

        internal static long Bytes(string id, string nivel)
        {
            foreach (var grupo in new[] { "texturas", "modelos" })
                foreach (var item in Json.Lista(LerDados(), grupo))
                    if (Json.Str(item, "id") == id) return Json.Long(Json.Lista(item, "niveis")[Array.IndexOf(Niveis.Ids, nivel)], "bytes", 0);
            throw new ArgumentException("Sem medida para " + id);
        }

        static Dictionary<string, object> LerDados()
        {
            if (lidos != null) return lidos;
            using (var leitor = new StreamReader(Assembly.GetExecutingAssembly().GetManifestResourceStream("Galaxico.impacto.json")))
                return lidos = Json.Objeto(leitor.ReadToEnd());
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
            var cabecalho = new[] { titulo, "Alta", "Média", "Baixa", modelo ? "Redução" : "Diferença" };
            for (int i = 0; i < cabecalho.Length; i++)
                Celula(cabecalho[i], i, y, 22, Cores.PlacaLuz, Cores.Marfim);
            y += 22;
            var totais = new long[3];
            foreach (var linha in linhas) {
                var niveis = Json.Lista(linha, "niveis");
                var selecionado = escolha(Json.Str(linha, "id"));
                var altura = modelo ? 31 : 26;
                Celula(Json.Str(linha, "nome"), 0, y, altura, Cores.Placa, Cores.Marfim);
                for (int i = 0; i < Niveis.Ids.Length; i++) {
                    var nivel = niveis[i];
                    long bytes = Json.Long(nivel, "bytes", 0);
                    totais[i] += bytes;
                    var texto = MiB(bytes, modelo ? 1 : 0);
                    if (modelo) texto = Quantidade(nivel) + " · " + texto;
                    bool ativo = Niveis.Ids[i] == selecionado;
                    Celula(texto, i + 1, y, altura, ativo ? Cores.PlacaLuz : Cores.Placa, ativo ? Cores.Menta : Cores.Marfim);
                }
                var max = modelo
                    ? (1 - (double)Json.Long(niveis[2], "triangulos", 0) / Json.Long(niveis[0], "triangulos", 1)).ToString("P0", Pt)
                    : MiB(Json.Long(niveis[0], "bytes", 0) - Json.Long(niveis[2], "bytes", 0), 0);
                Celula(max, 4, y, altura, Cores.Placa, Cores.Menta);
                y += altura;
            }
            if (!modelo) {
                Celula("Total", 0, y, 23, Cores.PlacaLuz, Cores.Marfim);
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

        void Celula(string texto, int coluna, int y, int h, Color fundo, Color cor)
        {
            var l = Rotulo(texto, Colunas[coluna], y, Colunas[coluna + 1] - Colunas[coluna] - 2, h - 1, 9F, false, cor);
            l.BackColor = fundo;
            l.Padding = new Padding(S(5), 0, 0, 0);
            l.TextAlign = ContentAlignment.MiddleLeft;
        }
    }
}
