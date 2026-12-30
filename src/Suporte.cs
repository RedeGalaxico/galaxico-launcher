using System;
using System.Collections;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Drawing.Imaging;
using System.Globalization;
using System.IO;
using System.Net;
using System.Net.Cache;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    static class Utf8
    {
        public static readonly Encoding SemBom = new UTF8Encoding(false);
    }

    static class Json
    {
        static JavaScriptSerializer Novo()
        {
            var js = new JavaScriptSerializer();
            js.MaxJsonLength = int.MaxValue;
            js.RecursionLimit = 256;
            return js;
        }

        public static Dictionary<string, object> Objeto(string texto)
        {
            var d = Novo().Deserialize<Dictionary<string, object>>(texto);
            if (d == null) throw new Exception("JSON vazio.");
            return d;
        }

        public static string Escrever(object o) { return Novo().Serialize(o); }

        public static string Str(Dictionary<string, object> d, string k, string padrao = null)
        {
            object v;
            if (d != null && d.TryGetValue(k, out v) && v != null) return Convert.ToString(v, CultureInfo.InvariantCulture);
            return padrao;
        }

        public static long Long(Dictionary<string, object> d, string k, long padrao)
        {
            object v;
            if (d != null && d.TryGetValue(k, out v) && v != null) return Convert.ToInt64(v, CultureInfo.InvariantCulture);
            return padrao;
        }

        public static Dictionary<string, object> Obj(Dictionary<string, object> d, string k)
        {
            object v;
            return d != null && d.TryGetValue(k, out v) ? v as Dictionary<string, object> : null;
        }

        public static List<Dictionary<string, object>> Lista(Dictionary<string, object> d, string k)
        {
            var r = new List<Dictionary<string, object>>();
            object v;
            if (d != null && d.TryGetValue(k, out v) && v is IEnumerable && !(v is string))
                foreach (object o in (IEnumerable)v)
                {
                    var x = o as Dictionary<string, object>;
                    if (x != null) r.Add(x);
                }
            return r;
        }
    }

    static class Hash
    {
        public static string Hex(byte[] b)
        {
            var sb = new StringBuilder(b.Length * 2);
            foreach (byte x in b) sb.Append(x.ToString("x2"));
            return sb.ToString();
        }

        public static string Sha512(string arquivo)
        {
            using (var sha = SHA512.Create())
            using (var f = File.OpenRead(arquivo))
                return Hex(sha.ComputeHash(f));
        }
    }

    static class Rede
    {
        static WebRequest Criar(string url)
        {
            var r = WebRequest.Create(new Uri(url));
            var h = r as HttpWebRequest;
            if (h != null)
            {
                h.UserAgent = "GalaxicoLauncher/" + Config.Versao + " (+https://github.com/" + Config.Repositorio + ")";
                h.Timeout = 30000;
                h.ReadWriteTimeout = 60000;
                h.AutomaticDecompression = DecompressionMethods.GZip | DecompressionMethods.Deflate;
                h.CachePolicy = new HttpRequestCachePolicy(HttpRequestCacheLevel.NoCacheNoStore);
            }
            return r;
        }

        static bool Local(string url) { return url.IndexOf("://", StringComparison.Ordinal) < 0; }

        public static string Texto(string url)
        {
            if (Local(url)) return File.ReadAllText(url, Encoding.UTF8);
            using (var resp = Criar(url).GetResponse())
            using (var s = resp.GetResponseStream())
            using (var rd = new StreamReader(s, Encoding.UTF8))
                return rd.ReadToEnd();
        }

        public static void Baixar(string url, string destino, string sha512, Action<long> progresso)
        {
            if (string.IsNullOrEmpty(url)) throw new Exception("Sem endereço para " + Path.GetFileName(destino));
            Exception ultimo = null;
            for (int tentativa = 1; tentativa <= 3; tentativa++)
            {
                try { BaixarUmaVez(url, destino, sha512, progresso); return; }
                catch (Exception e) { ultimo = e; Thread.Sleep(800 * tentativa); }
            }
            throw new Exception("Falha ao baixar " + Path.GetFileName(destino) + ": " + ultimo.Message, ultimo);
        }

        internal static void BaixarUmaVez(string url, string destino, string sha512, Action<long> progresso)
        {
            string parte = destino + ".part";
            string obtido;
            using (var sha = SHA512.Create())
            {
                using (Stream s = Local(url) ? (Stream)File.OpenRead(url) : Criar(url).GetResponse().GetResponseStream())
                using (var f = File.Create(parte))
                {
                    byte[] buf = new byte[1 << 17];
                    int n; long lidos = 0;
                    while ((n = s.Read(buf, 0, buf.Length)) > 0)
                    {
                        f.Write(buf, 0, n);
                        sha.TransformBlock(buf, 0, n, null, 0);
                        lidos += n;
                        if (progresso != null) progresso(lidos);
                    }
                    sha.TransformFinalBlock(new byte[0], 0, 0);
                }
                obtido = Hash.Hex(sha.Hash);
            }
            if (!string.IsNullOrEmpty(sha512) && obtido != sha512.ToLowerInvariant())
            {
                File.Delete(parte);
                throw new Exception("o arquivo chegou diferente do esperado (hash)");
            }
            if (File.Exists(destino)) File.Delete(destino);
            File.Move(parte, destino);
        }
    }

    /// <summary>Instala o perfil do Fabric como o instalador oficial faz: JSON + jar vazio em versions\.</summary>
    static class Fabric
    {
        public static void Garantir(string minecraft, string id, string mc, string loader, bool offline, Action<string> log)
        {
            string pasta = Path.Combine(minecraft, "versions", id);
            Directory.CreateDirectory(pasta);
            string json = Path.Combine(pasta, id + ".json");
            if (!offline)
            {
                try
                {
                    string url = "https://meta.fabricmc.net/v2/versions/loader/" + Uri.EscapeDataString(mc) + "/" + Uri.EscapeDataString(loader) + "/profile/json";
                    string texto = Rede.Texto(url);
                    if (Json.Str(Json.Objeto(texto), "id") != id) throw new Exception("perfil do Fabric inesperado");
                    if (!File.Exists(json)) log("Fabric " + loader + " instalado para o Minecraft " + mc + ".");
                    File.WriteAllText(json, texto, Utf8.SemBom);
                }
                catch (Exception e)
                {
                    if (!File.Exists(json)) throw new Exception("Não consegui baixar o Fabric: " + e.Message, e);
                    log("Fabric: mantendo o perfil já instalado (" + e.Message + ").");
                }
            }
            else if (!File.Exists(json)) throw new Exception("O Fabric não está instalado e não há conexão.");

            string jar = Path.Combine(pasta, id + ".jar");
            if (!File.Exists(jar)) File.WriteAllBytes(jar, new byte[0]);
        }
    }

    static class EscalaGui
    {
        static readonly System.Text.RegularExpressions.Regex Chave =
            new System.Text.RegularExpressions.Regex(@"(?m)^(?<bom>\uFEFF?)guiScale:[^\r\n]*");

        public static void Garantir(string jogo)
        {
            string arquivo = Path.Combine(jogo, "options.txt");
            bool existe = File.Exists(arquivo);
            if (existe && (File.GetAttributes(arquivo) & FileAttributes.ReparsePoint) != 0) return;
            string atual = existe ? Utf8.SemBom.GetString(File.ReadAllBytes(arquivo)) : "";
            string novo = Chave.Replace(atual, m => m.Groups["bom"].Value + "guiScale:3");
            if (!Chave.IsMatch(atual))
            {
                string quebra = atual.Contains("\r\n") ? "\r\n" : "\n";
                if (atual.TrimStart('\uFEFF').Length > 0 && !atual.EndsWith("\n")) novo += quebra;
                novo += "guiScale:3" + quebra;
            }
            if (novo == atual) return;

            Directory.CreateDirectory(jogo);
            string temporario = arquivo + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                File.WriteAllText(temporario, novo, Utf8.SemBom);
                if (existe) File.Replace(temporario, arquivo, null);
                else File.Move(temporario, arquivo);
            }
            finally
            {
                if (File.Exists(temporario)) File.Delete(temporario);
            }
        }
    }

    /// <summary>Prepara o heap do perfil Galáxico preservando os demais argumentos do jogador.</summary>
    static class Memoria
    {
        public const string Chave = "memoria.mb";
        public const int PadraoMb = 7 * 1024;
        public const string InicialPadrao = "256M";   // o Java cresce conforme precisa, até o máximo
        const string ChaveAutomatica = "memoria.automatica";
        const string ChaveAntiga = "memoria.perfil";  // até a 1.5.16 só existia o perfil de 5 GB
        static readonly System.Text.RegularExpressions.Regex Xmx = new System.Text.RegularExpressions.Regex(@"(?:^|\s)-Xmx(\S+)");
        static readonly System.Text.RegularExpressions.Regex Xms = new System.Text.RegularExpressions.Regex(@"(?:^|\s)-Xms(\S+)");
        static readonly System.Text.RegularExpressions.Regex Marca = new System.Text.RegularExpressions.Regex(@"(?:^|\s)-Dgalaxico\.memoria=\S+");

        /// <summary>Máximo escolhido pelo jogador em MB. Sem escolha, 0: vale o padrão do pacote.</summary>
        public static int Ler(string jogo)
        {
            return Escolha(ArquivoQualidade.Ler(jogo));
        }

        public static int Escolha(Dictionary<string, string> dados)
        {
            string v; int mb;
            if (dados.TryGetValue(Chave, out v) && int.TryParse(v, out mb) && mb >= 1024 && mb <= 1024 * 1024) return mb;
            return dados.TryGetValue(ChaveAntiga, out v) && v == "5g" ? 5 * 1024 : 0;
        }

        public static void Guardar(Dictionary<string, string> dados, int mb)
        {
            dados.Remove(ChaveAntiga);
            dados.Remove(ChaveAutomatica);
            if (mb == PadraoMb) dados.Remove(Chave); else dados[Chave] = mb.ToString(CultureInfo.InvariantCulture);
        }

        /// <summary>Marca que o valor saiu da conta do launcher. Sem a marca, foi o jogador que escolheu.</summary>
        public static void GuardarAutomatica(Dictionary<string, string> dados, int mb)
        {
            Guardar(dados, mb);
            dados[ChaveAutomatica] = "sim";
        }

        public static bool Marcada(Dictionary<string, string> dados) { return dados.ContainsKey(ChaveAutomatica); }

        /// <summary>Verdadeiro também para quem nunca mexeu na memória.</summary>
        public static bool EhAutomatica(Dictionary<string, string> dados)
        {
            return Marcada(dados) || Escolha(dados) == 0;
        }

        /// <summary>Máximo seguro em GB: deixa 4 GB para o Windows, ou 3 GB num PC de 8 GB. 0 = RAM desconhecida.</summary>
        public static int Limite(int ramGb) { return ramGb <= 0 ? 0 : ramGb >= 9 ? ramGb - 4 : ramGb == 8 ? 5 : 4; }

        /// <summary>Megabytes para as texturas escolhidas, sem passar do que o computador aguenta.</summary>
        public static int Automatica(int necessarioGb, int ramGb)
        {
            int limite = Limite(ramGb);
            return (limite == 0 ? necessarioGb : Math.Min(necessarioGb, limite)) * 1024;
        }

        public static string Texto(int mb) { return (mb / 1024.0).ToString("0.#", CultureInfo.GetCultureInfo("pt-BR")) + " GB"; }

        public static string Valor(int mb) { return mb % 1024 == 0 ? mb / 1024 + "G" : mb + "M"; }

        [System.Runtime.InteropServices.StructLayout(System.Runtime.InteropServices.LayoutKind.Sequential)]
        class EstadoMemoria
        {
            public uint tamanho = 64, carga;
            public ulong total, livre, totalPagina, livrePagina, totalVirtual, livreVirtual, livreEstendida;
        }
        [System.Runtime.InteropServices.DllImport("kernel32.dll")]
        static extern bool GlobalMemoryStatusEx([System.Runtime.InteropServices.In, System.Runtime.InteropServices.Out] EstadoMemoria e);

        /// <summary>RAM do PC em GB, arredondada (um PC de 16 GB informa 15,8). 0 se não der para saber.</summary>
        public static int RamDoPc()
        {
            try { var e = new EstadoMemoria(); return GlobalMemoryStatusEx(e) ? (int)Math.Round(e.total / 1073741824.0) : 0; }
            catch { return 0; }
        }

        public static string Maxima(string args)
        {
            var m = Xmx.Match(args ?? "");
            return m.Success ? m.Groups[1].Value : null;
        }

        public static string Inicial(string args)
        {
            var m = Xms.Match(args ?? "");
            return m.Success ? m.Groups[1].Value : null;
        }

        /// <summary>Megabytes de um valor como "9G", "9216M" ou "9216m".</summary>
        public static int Megabytes(string valor)
        {
            if (string.IsNullOrEmpty(valor)) return 0;
            char u = char.ToUpperInvariant(valor[valor.Length - 1]);
            int n;
            if (!int.TryParse(char.IsDigit(u) ? valor : valor.Substring(0, valor.Length - 1), out n)) return 0;
            return u == 'G' ? n * 1024 : u == 'K' ? n / 1024 : char.IsDigit(u) ? n / (1024 * 1024) : n;
        }

        // HotSpot 25 no Windows. Evita falhas ao expandir a pilha durante a leitura dos modelos.
        public static string PrepararPilhas(string args)
        {
            args = args ?? "";
            if (Environment.OSVersion.Platform != PlatformID.Win32NT ||
                args.Contains("-XX:-UnlockDiagnosticVMOptions") || args.Contains("AlwaysPreTouchStacks")) return args;
            return (args.Trim() + (args.Contains("-XX:+UnlockDiagnosticVMOptions") ?
                " -XX:+AlwaysPreTouchStacks" : " -XX:+UnlockDiagnosticVMOptions -XX:+AlwaysPreTouchStacks")).Trim();
        }

        /// <summary>Troca só o mínimo e o máximo do heap. Os outros argumentos do jogador ficam como estão.</summary>
        public static string Aplicar(string atuais, string pacote, int mb)
        {
            string args = PrepararPilhas(string.IsNullOrWhiteSpace(atuais) ? pacote ?? "" : atuais);
            args = Marca.Replace(Xms.Replace(Xmx.Replace(args, ""), ""), "").Trim();
            string maxima = mb > 0 ? Valor(mb) : Maxima(pacote) ?? Valor(PadraoMb);
            return ("-Xms" + (Inicial(pacote) ?? InicialPadrao) + " -Xmx" + maxima + " " + args).Trim();
        }
    }

    /// <summary>Cria ou atualiza a instalação "Galáxico" no launcher_profiles.json do Minecraft Launcher.</summary>
    static class Perfis
    {
        static readonly string[] Arquivos = { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" };

        public static void Garantir(string minecraft, string jogo, string versao, string nome, string javaArgs, int memoriaMb, Action<string> log)
        {
            Directory.CreateDirectory(minecraft);
            for (int i = 0; i < Arquivos.Length; i++)
            {
                string caminho = Path.Combine(minecraft, Arquivos[i]);
                if (i > 0 && !File.Exists(caminho)) continue;
                Gravar(caminho, jogo, versao, nome, javaArgs, memoriaMb, log);
            }
        }

        static void Gravar(string caminho, string jogo, string versao, string nome, string javaArgs, int memoriaMb, Action<string> log)
        {
            Dictionary<string, object> raiz = null;
            if (File.Exists(caminho))
            {
                string bak = caminho + ".antes-do-galaxico";
                if (!File.Exists(bak)) File.Copy(caminho, bak);
                try { raiz = Json.Objeto(File.ReadAllText(caminho, Encoding.UTF8)); }
                catch (Exception e) { log("launcher_profiles ilegível, criando outro: " + e.Message); }
            }
            if (raiz == null) { raiz = new Dictionary<string, object>(); raiz["version"] = 3; }

            var perfis = Json.Obj(raiz, "profiles");
            if (perfis == null) { perfis = new Dictionary<string, object>(); raiz["profiles"] = perfis; }

            string agora = DateTime.UtcNow.ToString("yyyy-MM-dd'T'HH:mm:ss.fff'Z'", CultureInfo.InvariantCulture);
            var p = Json.Obj(perfis, Config.PerfilId);
            if (p == null)
            {
                p = new Dictionary<string, object>();
                p["created"] = agora;
                perfis[Config.PerfilId] = p;
                log("Instalação \"" + nome + "\" criada no Minecraft Launcher.");
            }
            p["javaArgs"] = Memoria.Aplicar(Json.Str(p, "javaArgs"), javaArgs, memoriaMb);
            p["name"] = nome;
            p["type"] = "custom";
            p["lastVersionId"] = versao;
            p["gameDir"] = jogo;
            p["icon"] = Icone.DataUri();
            p["lastUsed"] = agora;   // fica selecionada no botão Jogar

            string tmp = caminho + ".tmp";
            File.WriteAllText(tmp, Json.Escrever(raiz), Utf8.SemBom);
            if (File.Exists(caminho)) File.Replace(tmp, caminho, null);
            else File.Move(tmp, caminho);
        }
    }

    /// <summary>Coloca o servidor no topo da lista de multijogador e preserva os que o jogador já tem.</summary>
    static class Servidores
    {
        public static void Garantir(string jogo, string nome, string endereco, Action<string> log)
        {
            string arq = Path.Combine(jogo, "servers.dat"), temporario = arq + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                bool existe = File.Exists(arq);
                if (existe && (File.GetAttributes(arq) & FileAttributes.ReparsePoint) != 0) return;
                byte[] novo = Incluir(existe ? File.ReadAllBytes(arq) : new byte[0], nome, endereco);
                if (novo == null) return;
                Directory.CreateDirectory(jogo);
                File.WriteAllBytes(temporario, novo);
                if (existe) File.Replace(temporario, arq, null);
                else File.Move(temporario, arq);
                log("Servidor " + endereco + " adicionado à lista de multijogador.");
            }
            catch (Exception e) { log("Lista de servidores mantida como estava. Para entrar, adicione " + endereco + " em Multijogador. " + e.Message); }
            finally { try { if (File.Exists(temporario)) File.Delete(temporario); } catch { } }
        }

        /// <summary>Devolve o servers.dat com o servidor, ou null se ele já está na lista. Arquivo ilegível gera erro e não é regravado.</summary>
        public static byte[] Incluir(byte[] b, string nome, string endereco)
        {
            var item = new MemoryStream();
            Tag(item, 8, "name"); Str(item, nome);
            Tag(item, 8, "ip"); Str(item, endereco);
            Tag(item, 1, "acceptTextures"); item.WriteByte(1);  // aceitar o pacote do servidor
            item.WriteByte(0);
            if (b.Length == 0) b = new byte[] { 10, 0, 0, 0 };
            int p = 0, inicio = -1, corte = 0, total = 0;
            if (Byte(b, ref p) != 10) throw new InvalidDataException("Formato de lista desconhecido.");
            Texto(b, ref p);
            while (true)
            {
                int antes = p, tipo = Byte(b, ref p);
                if (tipo == 0) { if (inicio < 0) inicio = corte = antes; break; }
                string chave = Texto(b, ref p);
                if (tipo != 9 || chave != "servers") { Pular(b, ref p, tipo, 0); continue; }
                inicio = antes;
                int elemento = Byte(b, ref p);
                total = Inteiro(b, ref p);
                corte = p;
                if (total > 0 && elemento != 10) throw new InvalidDataException("Formato de lista desconhecido.");
                for (int i = 0; i < total; i++)
                    while ((tipo = Byte(b, ref p)) != 0)
                    {
                        chave = Texto(b, ref p);
                        if (tipo != 8 || chave != "ip") { Pular(b, ref p, tipo, 0); continue; }
                        if (string.Equals(Texto(b, ref p).Trim(), endereco, StringComparison.OrdinalIgnoreCase)) return null;
                    }
            }
            var ms = new MemoryStream();
            ms.Write(b, 0, inicio);
            Tag(ms, 9, "servers");
            ms.WriteByte(10); Int(ms, Math.Max(total, 0) + 1);
            item.WriteTo(ms);
            ms.Write(b, corte, b.Length - corte);
            return ms.ToArray();
        }

        static int Byte(byte[] b, ref int p)
        {
            if (p >= b.Length) throw new InvalidDataException("Lista de servidores incompleta.");
            return b[p++];
        }

        static int Inteiro(byte[] b, ref int p)
        {
            return Byte(b, ref p) << 24 | Byte(b, ref p) << 16 | Byte(b, ref p) << 8 | Byte(b, ref p);
        }

        static void Avancar(byte[] b, ref int p, long n)
        {
            if (n < 0 || p + n > b.Length) throw new InvalidDataException("Lista de servidores incompleta.");
            p += (int)n;
        }

        static string Texto(byte[] b, ref int p)
        {
            int n = Byte(b, ref p) << 8 | Byte(b, ref p), de = p;
            Avancar(b, ref p, n);
            return Encoding.UTF8.GetString(b, de, n);
        }

        static void Pular(byte[] b, ref int p, int tipo, int nivel)
        {
            if (nivel > 64) throw new InvalidDataException("Formato de lista desconhecido.");
            switch (tipo)
            {
                case 1: Avancar(b, ref p, 1); break;
                case 2: Avancar(b, ref p, 2); break;
                case 3: case 5: Avancar(b, ref p, 4); break;
                case 4: case 6: Avancar(b, ref p, 8); break;
                case 7: Avancar(b, ref p, Inteiro(b, ref p)); break;
                case 8: Texto(b, ref p); break;
                case 9:
                    int elemento = Byte(b, ref p), n = Inteiro(b, ref p);
                    if (n > 0 && elemento == 0) throw new InvalidDataException("Formato de lista desconhecido.");
                    for (int i = 0; i < n; i++) Pular(b, ref p, elemento, nivel + 1);
                    break;
                case 10:
                    int t;
                    while ((t = Byte(b, ref p)) != 0) { Texto(b, ref p); Pular(b, ref p, t, nivel + 1); }
                    break;
                case 11: Avancar(b, ref p, 4L * Inteiro(b, ref p)); break;
                case 12: Avancar(b, ref p, 8L * Inteiro(b, ref p)); break;
                default: throw new InvalidDataException("Formato de lista desconhecido.");
            }
        }

        static void Tag(Stream s, byte tipo, string nome) { s.WriteByte(tipo); Str(s, nome); }

        static void Str(Stream s, string t)
        {
            byte[] b = Encoding.UTF8.GetBytes(t);
            s.WriteByte((byte)(b.Length >> 8)); s.WriteByte((byte)b.Length);
            s.Write(b, 0, b.Length);
        }

        static void Int(Stream s, int v)
        {
            s.WriteByte((byte)(v >> 24)); s.WriteByte((byte)(v >> 16)); s.WriteByte((byte)(v >> 8)); s.WriteByte((byte)v);
        }
    }

    static class Recurso
    {
        public static Image Imagem(string nome)
        {
            using (var s = typeof(Recurso).Assembly.GetManifestResourceStream(nome))
                return s == null ? null : new Bitmap(Image.FromStream(s));
        }
    }

    /// <summary>Ícone planeta-bloco da identidade, usado também na instalação do Minecraft Launcher.</summary>
    static class Icone
    {
        static string uri;

        public static Image Imagem() { return Recurso.Imagem("Galaxico.icone.png"); }

        public static string DataUri()
        {
            if (uri != null) return uri;
            using (var img = Imagem())
            {
                if (img == null) return uri = "Furnace";
                using (var bmp = new Bitmap(128, 128))
                {
                    using (var g = Graphics.FromImage(bmp))
                    {
                        g.InterpolationMode = InterpolationMode.HighQualityBicubic;
                        g.PixelOffsetMode = PixelOffsetMode.HighQuality;
                        g.DrawImage(img, 0, 0, 128, 128);
                    }
                    using (var ms = new MemoryStream())
                    {
                        bmp.Save(ms, ImageFormat.Png);
                        uri = "data:image/png;base64," + Convert.ToBase64String(ms.ToArray());
                    }
                }
            }
            return uri;
        }
    }

    /// <summary>Troca o próprio .exe quando a release traz um launcher mais novo.</summary>
    static class Atualizador
    {
        public static bool MaisNovo(string a, string b)
        {
            Version va, vb;
            return Version.TryParse(a ?? "", out va) && Version.TryParse(b ?? "", out vb) && va > vb;
        }

        public static void LimparSobras()
        {
            try
            {
                string velho = Application.ExecutablePath + ".velho";
                if (File.Exists(velho)) File.Delete(velho);
            }
            catch { }
        }

        public static bool Aplicar(Dictionary<string, object> info, Opcoes op, Action<string> log)
        {
            string exe = Application.ExecutablePath;
            string novo = exe + ".novo", velho = exe + ".velho";
            try
            {
                log("Baixando o launcher " + Json.Str(info, "versao") + "…");
                Rede.Baixar(Json.Str(info, "url"), novo, Json.Str(info, "sha512"), null);
                if (File.Exists(velho)) File.Delete(velho);
                File.Move(exe, velho);
                File.Move(novo, exe);
                // --sem-autoatualizar evita laço caso a release traga um exe com versão errada.
                var psi = new ProcessStartInfo(exe, (op.LinhaOriginal() + " --sem-autoatualizar --atualizado-de " + Config.Versao).Trim());
                psi.UseShellExecute = false;
                Process.Start(psi);
                return true;
            }
            catch (Exception e)
            {
                log("Não deu para atualizar o launcher agora: " + e.Message);
                try { if (!File.Exists(exe) && File.Exists(velho)) File.Move(velho, exe); } catch { }
                try { if (File.Exists(novo)) File.Delete(novo); } catch { }
                return false;
            }
        }
    }

    /// <summary>Encontra e abre o Minecraft Launcher oficial (Microsoft Store/Xbox ou instalador clássico).</summary>
    static class MinecraftLauncher
    {
        const string Familia = "Microsoft.4297127D64EC6_8wekyb3d8bbwe";
        static readonly string[] Processos = { "MinecraftLauncher", "Minecraft" };

        public static bool Aberto()
        {
            foreach (string n in Processos)
                if (Process.GetProcessesByName(n).Length > 0) return true;
            return false;
        }

        public static void Fechar()
        {
            foreach (string n in Processos)
                foreach (var p in Process.GetProcessesByName(n))
                {
                    try
                    {
                        p.CloseMainWindow();
                        if (!p.WaitForExit(6000)) p.Kill();
                    }
                    catch { }
                }
        }

        /// <returns>null se abriu; senão, a mensagem de erro.</returns>
        public static string Abrir()
        {
            string local = Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData);
            if (Directory.Exists(Path.Combine(local, "Packages", Familia)))
            {
                Process.Start("explorer.exe", "shell:AppsFolder\\" + Familia + "!Minecraft");
                return null;
            }
            var candidatos = new List<string>();
            foreach (string pf in new[] { Environment.GetEnvironmentVariable("ProgramFiles(x86)"), Environment.GetEnvironmentVariable("ProgramFiles") })
                if (!string.IsNullOrEmpty(pf)) candidatos.Add(Path.Combine(pf, "Minecraft Launcher", "MinecraftLauncher.exe"));
            foreach (string c in candidatos)
                if (File.Exists(c))
                {
                    var psi = new ProcessStartInfo(c);
                    psi.WorkingDirectory = Path.GetDirectoryName(c);
                    Process.Start(psi);
                    return null;
                }
            return "Não encontrei o Minecraft Launcher. Instale pelo site minecraft.net/download e clique em Jogar de novo.";
        }
    }
}
