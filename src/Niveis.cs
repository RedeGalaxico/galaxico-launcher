using System;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Text;
using Microsoft.Win32;

namespace Galaxico.Launcher
{
    /// <summary>launcher\qualidade.properties, lido também pelo mod. Chaves desconhecidas são preservadas.</summary>
    static class ArquivoQualidade
    {
        public static string Caminho(string jogo) { return Path.Combine(jogo, "launcher", "qualidade.properties"); }

        public static Dictionary<string, string> Ler(string jogo)
        {
            var dados = new Dictionary<string, string>(StringComparer.Ordinal);
            string arquivo = Caminho(jogo);
            if (File.Exists(arquivo))
                foreach (string linha in File.ReadAllLines(arquivo, Encoding.UTF8))
                {
                    int i = linha.IndexOf('=');
                    if (i > 0) dados[linha.Substring(0, i).Trim()] = linha.Substring(i + 1).Trim();
                }
            return dados;
        }

        public static void Gravar(string jogo, Dictionary<string, string> dados)
        {
            string arquivo = Caminho(jogo);
            Directory.CreateDirectory(Path.GetDirectoryName(arquivo));
            string tmp = arquivo + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                using (var w = new StreamWriter(tmp, false, Utf8.SemBom))
                    foreach (var par in dados) w.WriteLine(par.Key + "=" + par.Value);
                if (File.Exists(arquivo)) File.Replace(tmp, arquivo, null); else File.Move(tmp, arquivo);
            }
            finally { if (File.Exists(tmp)) File.Delete(tmp); }
        }
    }

    /// <summary>
    /// Os três níveis gerais. Mesmas regras de NIVEL_MEDIA e necessidade() em linux/galaxico.py.
    /// Na Média, só cai o que passa de 500 MiB no alto (itens, HUDs e armaduras: 84% do total).
    /// </summary>
    static class Niveis
    {
        public const string Personalizada = "personalizada";
        public static readonly string[] Ids = { "alta", "media", "baixa" };
        public static readonly string[] Chaves = { "naves", "texturas.naves", "texturas.armaduras", "texturas.itens", "texturas.mobs", "texturas.npcs", "texturas.hud" };
        static readonly string[] Variantes = { "naves.agulha", "naves.vagalume" };
        static readonly string[] PesamMuito = { "texturas.itens", "texturas.hud", "texturas.armaduras" };

        public static string Nome(string nivel)
        {
            return nivel == "alta" ? "Alta" : nivel == "media" ? "Média" : nivel == "baixa" ? "Baixa" : "Personalizada";
        }

        public static string Descricao(string nivel)
        {
            return nivel == "alta" ? "Tudo no máximo." :
                nivel == "media" ? "Naves, moradores e criaturas no máximo. O resto fica mais leve." :
                nivel == "baixa" ? "Tudo no mínimo, o mais leve possível." :
                "Cada parte como você deixou nas opções avançadas.";
        }

        public static string Requisito(string nivel)
        {
            return nivel == "alta" ? "Para PC com 16 GB de RAM e placa de vídeo de 4 GB." :
                nivel == "media" ? "Para PC com 12 GB de RAM, ou 16 GB sem placa de vídeo." :
                nivel == "baixa" ? "Para PC com 8 GB de RAM, ou se o jogo estiver travando." : "";
        }

        public static string Valor(string nivel, string chave)
        {
            return nivel == "media" && Array.IndexOf(PesamMuito, chave) < 0 ? "alta" : nivel;
        }

        static string Lido(Dictionary<string, string> dados, string chave, string padrao)
        {
            string v;
            return dados.TryGetValue(chave, out v) && Array.IndexOf(Ids, v) >= 0 ? v : padrao;
        }

        /// <summary>Nível geral que corresponde às escolhas gravadas, ou "personalizada".</summary>
        public static string Atual(Dictionary<string, string> dados)
        {
            string naves = Lido(dados, "naves", "alta");
            foreach (string v in Variantes)
                if (Lido(dados, v, naves) != naves) return Personalizada;
            foreach (string nivel in Ids)
                if (Array.TrueForAll(Chaves, c => Lido(dados, c, "alta") == Valor(nivel, c))) return nivel;
            return Personalizada;
        }

        /// <summary>
        /// Grava o nível geral e a memória que combina com ele. A memória que o jogador escolheu à mão
        /// só muda se for menor do que o nível precisa. O modo de renderização não muda.
        /// </summary>
        public static void Aplicar(string jogo, string nivel, int ramGb)
        {
            var dados = ArquivoQualidade.Ler(jogo);
            foreach (string c in Chaves) dados[c] = Valor(nivel, c);
            foreach (string v in Variantes) dados.Remove(v);
            int ideal = Memoria.Automatica(Necessidade(c => Valor(nivel, c)), ramGb);
            if (Memoria.EhAutomatica(dados) || Memoria.Escolha(dados) < ideal) Memoria.GuardarAutomatica(dados, ideal);
            ArquivoQualidade.Gravar(jogo, dados);
        }

        /// <summary>GB de heap para o conjunto de texturas: 5, 6 ou 7.</summary>
        public static int Necessidade(Func<string, string> escolha)
        {
            long total = 0;
            foreach (string c in Chaves)
                if (c.StartsWith("texturas.")) total += ImpactoQualidade.Bytes(c, escolha(c));
            long mib = total / 1048576;
            return mib <= 1000 ? 5 : mib <= 2300 ? 6 : 7;
        }
    }

    /// <summary>RAM e placa de vídeo, lidas só para sugerir um nível. Nada sai do computador.</summary>
    static class Computador
    {
        [System.Runtime.InteropServices.StructLayout(System.Runtime.InteropServices.LayoutKind.Sequential, CharSet = System.Runtime.InteropServices.CharSet.Unicode)]
        struct Adaptador
        {
            public int Tamanho;
            [System.Runtime.InteropServices.MarshalAs(System.Runtime.InteropServices.UnmanagedType.ByValTStr, SizeConst = 32)] public string Nome;
            [System.Runtime.InteropServices.MarshalAs(System.Runtime.InteropServices.UnmanagedType.ByValTStr, SizeConst = 128)] public string Texto;
            public int Estado;
            [System.Runtime.InteropServices.MarshalAs(System.Runtime.InteropServices.UnmanagedType.ByValTStr, SizeConst = 128)] public string Id;
            [System.Runtime.InteropServices.MarshalAs(System.Runtime.InteropServices.UnmanagedType.ByValTStr, SizeConst = 128)] public string Chave;
        }

        [System.Runtime.InteropServices.DllImport("user32.dll", CharSet = System.Runtime.InteropServices.CharSet.Unicode)]
        static extern bool EnumDisplayDevices(string nome, int i, ref Adaptador a, int modo);

        /// <summary>Memória dedicada da maior placa em MB. 0 se não der para saber.</summary>
        public static int VideoMb()
        {
            long maior = 0;
            try
            {
                for (int i = 0; i < 32; i++)
                {
                    var a = new Adaptador();
                    a.Tamanho = System.Runtime.InteropServices.Marshal.SizeOf(a);
                    if (!EnumDisplayDevices(null, i, ref a, 0)) break;
                    const string raiz = @"\Registry\Machine\";
                    if (a.Chave == null || !a.Chave.StartsWith(raiz, StringComparison.OrdinalIgnoreCase)) continue;
                    using (var maquina = RegistryKey.OpenBaseKey(RegistryHive.LocalMachine, RegistryView.Registry64))
                    using (var k = maquina.OpenSubKey(a.Chave.Substring(raiz.Length)))
                    {
                        object v = k == null ? null : k.GetValue("HardwareInformation.qwMemorySize");
                        if (v is long) maior = Math.Max(maior, (long)v);
                    }
                }
            }
            catch { }
            return (int)(maior / 1048576);
        }

        /// <summary>
        /// Zero significa desconhecido. Uma placa com menos de 2 GB é tratada como vídeo integrado, que divide a RAM com o jogo.
        /// </summary>
        public static string Recomendar(int ramGb, int videoMb)
        {
            bool integrado = videoMb > 0 && videoMb < 1900;
            if (ramGb > 0 && (ramGb < 11 || integrado && ramGb < 14)) return "baixa";
            if (ramGb == 0 || ramGb < 15 || videoMb > 0 && videoMb < 3800) return "media";
            return "alta";
        }
    }

    /// <summary>launcher\preferencias.json: o que o launcher lembra e o mod não usa.</summary>
    static class Preferencias
    {
        static string Arquivo(string jogo) { return Path.Combine(jogo, "launcher", "preferencias.json"); }

        static Dictionary<string, object> Tudo(string jogo)
        {
            try
            {
                if (File.Exists(Arquivo(jogo))) return Json.Objeto(File.ReadAllText(Arquivo(jogo), Encoding.UTF8));
            }
            catch { }
            return new Dictionary<string, object>();
        }

        public static string Ler(string jogo, string chave) { return Json.Str(Tudo(jogo), chave); }

        public static void Gravar(string jogo, string chave, string valor)
        {
            try
            {
                var d = Tudo(jogo);
                d[chave] = valor;
                Directory.CreateDirectory(Path.GetDirectoryName(Arquivo(jogo)));
                File.WriteAllText(Arquivo(jogo), Json.Escrever(d), Utf8.SemBom);
            }
            catch { }
        }

        public static bool JogadorAntigo(string jogo)
        {
            return File.Exists(Path.Combine(jogo, "launcher", "estado.json")) || File.Exists(ArquivoQualidade.Caminho(jogo));
        }
    }

    /// <summary>Troca o erro técnico por uma frase com o que fazer. O erro original vai para o registro.</summary>
    static class Erros
    {
        public static string Explicar(Exception e)
        {
            for (var x = e; x != null; x = x.InnerException)
            {
                var web = x as WebException;
                if (web != null)
                {
                    var r = web.Response as HttpWebResponse;
                    return r == null
                        ? "Sem conexão com a internet. Confira a rede e tente de novo."
                        : "O servidor de downloads recusou o pedido (código " + (int)r.StatusCode + "). Tente de novo em alguns minutos.";
                }
                if (x is UnauthorizedAccessException)
                    return "O Windows não deixou gravar na pasta do jogo. Feche o Minecraft e tente de novo.";
                if (x is IOException)
                {
                    int codigo = x.HResult & 0xFFFF;
                    if (codigo == 32 || codigo == 33) return "Um arquivo do jogo está em uso. Feche o Minecraft e tente de novo.";
                    if (codigo == 39 || codigo == 112) return "O disco está cheio. Libere cerca de 3 GB e tente de novo.";
                }
            }
            return e.Message;
        }
    }
}
