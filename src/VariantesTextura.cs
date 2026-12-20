using System;
using System.Collections.Generic;
using System.IO;
using System.Text;
using System.Text.RegularExpressions;

namespace Galaxico.Launcher
{
    static class VariantesTextura
    {
        static readonly string[] Categorias = { "itens", "naves", "armaduras", "mobs", "npcs", "hud" };

        static string Nivel(Dictionary<string, string> escolhas, string categoria)
        {
            string nivel;
            return escolhas.TryGetValue("texturas." + categoria, out nivel) &&
                (nivel == "media" || nivel == "baixa") ? nivel : "alta";
        }

        static Dictionary<string, string> LerEscolhas(string pasta)
        {
            var opcoes = new Dictionary<string, string>(StringComparer.Ordinal);
            string arq = Path.Combine(pasta, "launcher", "qualidade.properties");
            if (File.Exists(arq))
                foreach (string linha in File.ReadLines(arq, Encoding.UTF8))
                {
                    int igual = linha.IndexOf('=');
                    if (igual > 0) opcoes[linha.Substring(0, igual).Trim()] = linha.Substring(igual + 1).Trim();
                }
            return opcoes;
        }

        static void PrepararArquivo(Dictionary<string, object> item, string pasta, bool offline, Action<long> progresso)
        {
            string sha = Json.Str(item, "sha512", "");
            long tamanho = Json.Long(item, "bytes", 0);
            if (!Regex.IsMatch(sha, "^[a-f0-9]{128}$") || tamanho < 1 || tamanho > 2147483648L)
                throw new IOException("Assinatura do ZIP inválida.");
            string zip = Path.Combine(pasta, sha + ".zip");
            var atual = new FileInfo(zip);
            if (atual.Exists && atual.Length == tamanho && (atual.Attributes & FileAttributes.ReparsePoint) == 0 &&
                Hash.Sha512(zip) == sha) return;
            if (offline) throw new IOException("ZIP escolhido ainda não está no cache.");
            Directory.CreateDirectory(pasta);
            string temp = Path.Combine(pasta, Guid.NewGuid().ToString("N") + ".tmp");
            try
            {
                Rede.Baixar(Json.Str(item, "url"), temp, sha, progresso);
                if (new FileInfo(temp).Length != tamanho) throw new IOException("Tamanho do ZIP diferente do manifesto.");
                if (File.Exists(zip)) File.Replace(temp, zip, null);
                else
                {
                    try { File.Move(temp, zip); }
                    catch (IOException) { if (!File.Exists(zip) || Hash.Sha512(zip) != sha) throw; }
                }
            }
            finally
            {
                if (File.Exists(temp)) File.Delete(temp);
                if (File.Exists(temp + ".part")) File.Delete(temp + ".part");
            }
        }

        internal static void Preparar(string jogo, Dictionary<string, object> manifesto, bool offline,
            Action<string> log, Action<string, double> etapa)
        {
            var catalogo = Json.Lista(manifesto, "texturasQualidade");
            if (catalogo.Count == 0) return;
            var escolhas = LerEscolhas(jogo);
            string pasta = Path.Combine(jogo, "launcher", "variantes-texturas");
            int prontas = 0;
            for (int i = 0; i < Categorias.Length; i++)
            {
                string categoria = Categorias[i], nivel = Nivel(escolhas, categoria);
                var item = catalogo.Find(p => Json.Str(p, "categoria") == categoria && Json.Str(p, "nivel") == nivel);
                string rotulo = "Texturas · " + categoria + " · " + nivel;
                etapa(rotulo, (double)i / Categorias.Length);
                try
                {
                    if (item == null) throw new IOException("Combinação ausente no manifesto.");
                    long total = Math.Max(1, Json.Long(item, "bytes", 1));
                    PrepararArquivo(item, pasta, offline, n => etapa(rotulo,
                        (i + Math.Min(1.0, (double)n / total)) / Categorias.Length));
                    prontas++;
                }
                catch (Exception e)
                {
                    log(rotulo + ": " + e.Message + " O Minecraft aplicará a qualidade durante a abertura.");
                }
            }
            log("Texturas por qualidade verificadas: " + prontas + "/" + Categorias.Length + ".");
        }
    }
}
