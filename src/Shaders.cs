using System;
using System.Collections.Generic;
using System.IO;
using System.Text;

namespace Galaxico.Launcher
{
    /// <summary>
    /// Shader opcional do pacote. O ZIP vem do endereço oficial no manifesto, sem alteração.
    /// O launcher só mexe no Iris quando o jogador troca a opção; o que ele mudar dentro do jogo fica.
    /// Mesmas regras de aplicar_shader() em linux/galaxico.py.
    /// </summary>
    static class Shaders
    {
        public const string Chave = "shader", Desligado = "desligado";
        const string ChaveRevisao = "shader.revisao";
        public static readonly string[] Ids = { Desligado, "leve", "medio", "alto" };
        public static readonly string[] Nomes = { "Desligados", "Leve", "Médio", "Alto" };

        /// <summary>Null se o jogador nunca escolheu: nesse caso o launcher não toca no Iris.</summary>
        public static string Escolha(Dictionary<string, string> dados)
        {
            string v;
            return dados.TryGetValue(Chave, out v) && Array.IndexOf(Ids, v) >= 0 ? v : null;
        }

        public static void Guardar(Dictionary<string, string> dados, string escolha)
        {
            if ((Escolha(dados) ?? Desligado) == escolha) return;
            dados[Chave] = escolha;
            dados[ChaveRevisao] = Guid.NewGuid().ToString("N");
        }

        static bool Vinculo(string p) { return (File.Exists(p) || Directory.Exists(p)) && (File.GetAttributes(p) & FileAttributes.ReparsePoint) != 0; }

        /// <summary>Baixa o ZIP para shaderpacks se a opção estiver ligada. Falha aqui não impede o jogo de abrir.</summary>
        public static void Baixar(string jogo, Dictionary<string, object> info, bool offline, Action<string> log, Action<string, double> etapa)
        {
            string escolha = Escolha(ArquivoQualidade.Ler(jogo));
            if (info == null || escolha == null || escolha == Desligado) return;
            string nome = Json.Str(info, "nome", "Shader");
            try
            {
                string arquivo = Arquivo(info), destino = Path.Combine(jogo, "shaderpacks", arquivo), sha = Json.Str(info, "sha512", "");
                if (File.Exists(destino) && Hash.Sha512(destino) == sha) return;
                if (offline) throw new IOException("Falta baixar o arquivo.");
                Directory.CreateDirectory(Path.GetDirectoryName(destino));
                long total = Math.Max(1, Json.Long(info, "tamanho", 1));
                Rede.Baixar(Json.Str(info, "url"), destino, sha, n => etapa("Baixando " + nome, Math.Min(1.0, (double)n / total)));
                log(nome + " baixado.");
            }
            catch (Exception e) { log(nome + ": " + e.Message + " O jogo abre sem ele."); }
        }

        static string Arquivo(Dictionary<string, object> info)
        {
            string arquivo = Json.Str(info, "arquivo", "");
            if (arquivo.Length == 0 || Path.GetFileName(arquivo) != arquivo || !arquivo.EndsWith(".zip", StringComparison.OrdinalIgnoreCase))
                throw new IOException("Manifesto com nome de shader inválido.");
            return arquivo;
        }

        /// <summary>Leva a escolha para uma pasta de jogo. Só grava quando ela mudou ou quando o pacote trocou o ZIP.</summary>
        public static void Aplicar(string origem, string jogo, Dictionary<string, object> info, Action<string> log)
        {
            var dados = ArquivoQualidade.Ler(origem);
            string escolha = Escolha(dados), revisao;
            if (info == null || escolha == null) return;
            dados.TryGetValue(ChaveRevisao, out revisao);
            try
            {
                string arquivo = Arquivo(info), pasta = Path.Combine(jogo, "shaderpacks");
                string iris = Path.Combine(jogo, "config", "iris.properties"), marca = Path.Combine(jogo, "launcher", "shader.txt");
                foreach (string p in new[] { pasta, Path.GetDirectoryName(iris), iris, marca }) if (Vinculo(p)) return;
                string[] feito = File.Exists(marca) ? File.ReadAllLines(marca, Encoding.UTF8) : new string[0];
                bool mesma = feito.Length == 2 && feito[0] == (revisao ?? "");
                string anterior = feito.Length == 2 ? feito[1] : "";
                bool ligado = escolha != Desligado;
                if (ligado)
                {
                    string de = Path.Combine(origem, "shaderpacks", arquivo), para = Path.Combine(pasta, arquivo), sha = Json.Str(info, "sha512", "");
                    if (!File.Exists(de) || Hash.Sha512(de) != sha) return;   // sem o ZIP certo, tenta de novo na próxima abertura
                    if (!File.Exists(para) || Hash.Sha512(para) != sha) { Directory.CreateDirectory(pasta); File.Copy(de, para, true); }
                }
                if (mesma && (!ligado || anterior == arquivo)) return;

                var linhas = File.Exists(iris) ? new List<string>(File.ReadAllLines(iris, Encoding.UTF8)) : new List<string>();
                string opcoes = Path.Combine(pasta, arquivo + ".txt");
                if (ligado && mesma)
                {
                    // Só o ZIP mudou. Quem trocou de shader dentro do jogo continua com o dele.
                    if (Ler(linhas, "shaderPack") == anterior)
                    {
                        string velhas = Path.Combine(pasta, anterior + ".txt");
                        if (File.Exists(velhas) && !File.Exists(opcoes)) File.Copy(velhas, opcoes);
                        Trocar(linhas, "shaderPack", arquivo);
                        Escrever(iris, linhas);
                    }
                }
                else
                {
                    if (ligado)
                    {
                        var ajustes = File.Exists(opcoes) ? new List<string>(File.ReadAllLines(opcoes, Encoding.UTF8)) : new List<string>();
                        var perfil = Json.Obj(Json.Obj(info, "perfis") ?? new Dictionary<string, object>(), escolha);
                        if (perfil != null) foreach (var par in perfil) Trocar(ajustes, par.Key, Convert.ToString(par.Value));
                        Escrever(opcoes, ajustes);
                        Trocar(linhas, "shaderPack", arquivo);
                    }
                    if (ligado || linhas.Count > 0)
                    {
                        Trocar(linhas, "enableShaders", ligado ? "true" : "false");
                        Escrever(iris, linhas);
                    }
                    log(ligado ? Json.Str(info, "nome", "Shader") + " ligado no nível " + Nomes[Array.IndexOf(Ids, escolha)].ToLowerInvariant() + "." : "Shaders desligados.");
                }
                Escrever(marca, new List<string> { revisao ?? "", ligado ? arquivo : anterior });
            }
            catch (Exception e) { log("Shader: " + e.Message + " O jogo abre com a configuração anterior."); }
        }

        static string Ler(List<string> linhas, string chave)
        {
            foreach (string l in linhas) if (l.StartsWith(chave + "=")) return l.Substring(chave.Length + 1).Trim();
            return null;
        }

        static void Trocar(List<string> linhas, string chave, string valor)
        {
            int i = linhas.FindIndex(l => l.StartsWith(chave + "="));
            if (i < 0) linhas.Add(chave + "=" + valor); else linhas[i] = chave + "=" + valor;
        }

        static void Escrever(string arquivo, List<string> linhas)
        {
            Directory.CreateDirectory(Path.GetDirectoryName(arquivo));
            string tmp = arquivo + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                File.WriteAllLines(tmp, linhas.ToArray(), Utf8.SemBom);
                if (File.Exists(arquivo)) File.Replace(tmp, arquivo, null); else File.Move(tmp, arquivo);
            }
            finally { if (File.Exists(tmp)) File.Delete(tmp); }
        }
    }
}
