using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.Text;
using System.Text.RegularExpressions;
using Microsoft.Win32;

namespace Galaxico.Launcher
{
    /// <summary>O que cada alvo precisa saber do pacote já baixado.</summary>
    class Contexto
    {
        public Opcoes Op;
        public string Mc, Loader, VersaoFabric, Nome, JavaArgs, FabricJson;
        public List<string> Arquivos = new List<string>();   // jars do pacote, em Op.Jogo\mods
        public string MrpackUrl, MrpackSha512, Pacote;
        public bool Offline;
        public Action<string> Log;

        /// <summary>Pasta única com os mods do pacote (%APPDATA%\.galaxico\mods).</summary>
        public string Mods { get { return Path.Combine(Op.Jogo, "mods"); } }

        /// <summary>Ex. "9G".</summary>
        public string Xmx { get { return Memoria.Maxima(JavaArgs) ?? "9G"; } }

        /// <summary>Argumentos do pacote sem -Xmx/-Xms (para launchers que têm campo próprio de memória).</summary>
        public string ArgsSemMemoria { get { return Regex.Replace(JavaArgs ?? "", @"(^|\s)-Xm[xs]\S+", " ").Trim(); } }

        public string IdVersaoPropria { get { return "Galaxico-" + Mc; } }
    }

    /// <summary>Um launcher onde o Galáxico pode ser instalado e aberto.</summary>
    abstract class Alvo
    {
        public abstract string Id { get; }
        public abstract string Nome { get; }
        /// <summary>O launcher está neste computador?</summary>
        public abstract bool Presente();
        /// <summary>Cria/atualiza a instalação Galáxico nele. É chamado a cada sincronização.</summary>
        public virtual void Instalar(Contexto c) { }
        /// <summary>Abre o launcher. Devolve null ou a mensagem de erro.</summary>
        public abstract string Abrir(Contexto c);
        /// <summary>Dica mostrada depois de abrir.</summary>
        public virtual string Dica(Contexto c) { return "Escolha a versão " + c.IdVersaoPropria + " e clique em Jogar."; }

        public override string ToString() { return Nome; }

        public static List<Alvo> Todos(Opcoes op)
        {
            var lista = new List<Alvo> { new AlvoOficial(op) };
            lista.AddRange(AlvoPrism.Variantes());
            lista.Add(new AlvoVersoes("tlauncher", "TLauncher", new[] { "TLauncher" }, Path.Combine(AppData, ".tlauncher", "tlauncher-2.0.properties"), op));
            lista.Add(new AlvoVersoes("legacy", "Legacy Launcher", new[] { "Legacy Launcher", "LegacyLauncher" }, Path.Combine(AppData, ".tlauncher", "legacy.properties"), op));
            lista.Add(new AlvoVersoes("sklauncher", "SKlauncher", new[] { "SKlauncher" }, Path.Combine(AppData, "sklauncher"), op));
            lista.Add(new AlvoVersoes("hmcl", "HMCL", new[] { "HMCL", "Hello Minecraft" }, Path.Combine(AppData, ".hmcl"), op));
            lista.Add(new AlvoModrinth(op));
            lista.Add(new AlvoArquivo(op));
            return lista;
        }

        protected static string AppData { get { return Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData); } }
        protected static string LocalAppData { get { return Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData); } }

        protected static string Existente(params string[] caminhos)
        {
            foreach (string c in caminhos)
                if (!string.IsNullOrEmpty(c) && File.Exists(c)) return c;
            return null;
        }

        /// <summary>Procura um atalho (.lnk) no Menu Iniciar e na Área de Trabalho cujo nome contenha um dos textos.</summary>
        protected static string Atalho(IEnumerable<string> nomes)
        {
            var pastas = new[]
            {
                Environment.GetFolderPath(Environment.SpecialFolder.Programs),
                Environment.GetFolderPath(Environment.SpecialFolder.CommonPrograms),
                Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),
                Environment.GetFolderPath(Environment.SpecialFolder.CommonDesktopDirectory),
            };
            foreach (string pasta in pastas)
            {
                if (string.IsNullOrEmpty(pasta) || !Directory.Exists(pasta)) continue;
                string[] lnks;
                try { lnks = Directory.GetFiles(pasta, "*.lnk", SearchOption.AllDirectories); } catch { continue; }
                foreach (string lnk in lnks)
                {
                    string n = Path.GetFileNameWithoutExtension(lnk);
                    if (n.IndexOf("uninstall", StringComparison.OrdinalIgnoreCase) >= 0 || n.IndexOf("desinstal", StringComparison.OrdinalIgnoreCase) >= 0) continue;
                    foreach (string alvo in nomes)
                        if (n.IndexOf(alvo, StringComparison.OrdinalIgnoreCase) >= 0) return lnk;
                }
            }
            return null;
        }

        protected static void Executar(string arquivo, string args)
        {
            var psi = new ProcessStartInfo(arquivo, args ?? "");
            psi.UseShellExecute = true;
            string dir = Path.GetDirectoryName(arquivo);
            if (!string.IsNullOrEmpty(dir)) psi.WorkingDirectory = dir;
            Process.Start(psi);
        }

        protected static string Aspas(string s) { return "\"" + s + "\""; }

        /// <summary>
        /// Versão própria "Galaxico-26.3" em &lt;pasta&gt;\versions: cópia do perfil do Fabric com outro id,
        /// -Dfabric.addMods apontando para a pasta de mods do Galáxico e o -Xmx do pacote.
        /// Launchers que leem a pasta versions (TLauncher, Legacy Launcher, SKlauncher, HMCL…) passam a listá-la,
        /// e os mods carregam mesmo com a pasta do jogo deles.
        /// </summary>
        public static void GravarVersaoPropria(string minecraft, Contexto c)
        {
            if (string.IsNullOrEmpty(c.FabricJson)) return;
            string id = c.IdVersaoPropria;
            var perfil = Json.Objeto(c.FabricJson);
            perfil["id"] = id;
            perfil["inheritsFrom"] = c.Mc;
            var args = Json.Obj(perfil, "arguments");
            if (args == null) { args = new Dictionary<string, object>(); perfil["arguments"] = args; }
            var jvm = new List<object>();
            object atual;
            if (args.TryGetValue("jvm", out atual) && atual is System.Collections.IEnumerable)
                foreach (object o in (System.Collections.IEnumerable)atual)
                {
                    string s = o as string;
                    if (s != null && (s.StartsWith("-Dfabric.addMods=") || s.StartsWith("-Xmx"))) continue;
                    jvm.Add(o);
                }
            jvm.Add("-Dfabric.addMods=" + c.Mods);
            jvm.Add("-Xmx" + c.Xmx);
            args["jvm"] = jvm;
            if (!args.ContainsKey("game")) args["game"] = new object[0];

            string pasta = Path.Combine(minecraft, "versions", id);
            Directory.CreateDirectory(pasta);
            string json = Path.Combine(pasta, id + ".json");
            bool nova = !File.Exists(json);
            File.WriteAllText(json, Json.Escrever(perfil), Utf8.SemBom);
            string jar = Path.Combine(pasta, id + ".jar");
            if (!File.Exists(jar)) File.WriteAllBytes(jar, new byte[0]);
            if (nova) c.Log("Versão " + id + " criada em " + minecraft + " (TLauncher, SKlauncher, HMCL e outros).");
        }

        /// <summary>Copia os mods do pacote para uma pasta mods de outro launcher e tira os que saíram do pacote.</summary>
        protected static void EspelharMods(Contexto c, string destino)
        {
            Directory.CreateDirectory(destino);
            string lista = Path.Combine(destino, ".galaxico-mods.txt");
            var antes = File.Exists(lista) ? new List<string>(File.ReadAllLines(lista)) : new List<string>();
            foreach (string arq in c.Arquivos)
            {
                string de = Path.Combine(c.Mods, arq), para = Path.Combine(destino, arq);
                if (!File.Exists(de)) continue;
                var fi = new FileInfo(para);
                if (fi.Exists && fi.Length == new FileInfo(de).Length && Hash.Sha512(para) == Hash.Sha512(de)) continue;
                File.Copy(de, para, true);
            }
            var atuais = new HashSet<string>(c.Arquivos, StringComparer.OrdinalIgnoreCase);
            foreach (string velho in antes)
                if (!atuais.Contains(velho)) { try { File.Delete(Path.Combine(destino, velho)); } catch { } }
            foreach (string f in Directory.GetFiles(destino, "galaxico-fabric-*.jar"))
                if (!atuais.Contains(Path.GetFileName(f))) { try { File.Delete(f); } catch { } }
            File.WriteAllLines(lista, c.Arquivos.ToArray(), Utf8.SemBom);
        }
    }

    /// <summary>Minecraft Launcher oficial (Microsoft Store/Xbox ou instalador clássico).</summary>
    class AlvoOficial : Alvo
    {
        readonly Opcoes op;
        public AlvoOficial(Opcoes op) { this.op = op; }
        public override string Id { get { return "oficial"; } }
        public override string Nome { get { return "Minecraft Launcher (oficial)"; } }
        public override bool Presente() { return true; }
        public override string Dica(Contexto c) { return "Se a instalação Galáxico não vier marcada, escolha-a ao lado do botão Jogar."; }

        public override void Instalar(Contexto c)
        {
            Perfis.Garantir(op.Minecraft, op.Jogo, c.VersaoFabric, c.Nome, c.JavaArgs, c.Log);
        }

        public override string Abrir(Contexto c)
        {
            Instalar(c);   // marca a instalação como a última usada
            return MinecraftLauncher.Abrir();
        }
    }

    /// <summary>
    /// Prism Launcher e launchers com o mesmo formato (PolyMC, PollyMC, Fjord, MultiMC).
    /// Cria a instância "Galaxico" com instance.cfg + mmc-pack.json; o Prism vê a pasta nova sem reiniciar.
    /// </summary>
    class AlvoPrism : Alvo
    {
        readonly string id, nome, exeNome, chaveRegistro;
        readonly string dados;   // pasta de dados (onde fica o .cfg)

        AlvoPrism(string id, string nome, string exeNome, string chaveRegistro, string dados)
        {
            this.id = id; this.nome = nome; this.exeNome = exeNome; this.chaveRegistro = chaveRegistro; this.dados = dados;
        }

        public override string Id { get { return id; } }
        public override string Nome { get { return nome; } }
        public override string Dica(Contexto c) { return "O " + nome + " abre direto na instância Galáxico."; }

        public static IEnumerable<AlvoPrism> Variantes()
        {
            var tipos = new[]
            {
                new[] { "prism", "Prism Launcher", "prismlauncher", "PrismLauncher", Environment.GetEnvironmentVariable("PRISMLAUNCHER_DATA_DIR") },
                new[] { "fjord", "Fjord Launcher", "fjordlauncher", "FjordLauncher", null },
                new[] { "pollymc", "PollyMC", "pollymc", "PollyMC", null },
                new[] { "polymc", "PolyMC", "polymc", "PolyMC", null },
            };
            foreach (var t in tipos)
            {
                string dados = !string.IsNullOrEmpty(t[4]) ? t[4] : Path.Combine(AppData, t[3]);
                string exe = ExeInstalado(t[3], t[2]);
                // Portátil: dados ao lado do exe (pasta UserData ou portable.txt).
                if (exe != null)
                {
                    string dir = Path.GetDirectoryName(exe);
                    if (Directory.Exists(Path.Combine(dir, "UserData"))) dados = Path.Combine(dir, "UserData");
                    else if (File.Exists(Path.Combine(dir, "portable.txt"))) dados = dir;
                }
                yield return new AlvoPrism(t[0], t[1], t[2], t[3], dados);
            }
        }

        static string ExeInstalado(string chave, string exeNome)
        {
            try
            {
                using (var k = Registry.CurrentUser.OpenSubKey(@"Software\" + chave))
                {
                    string dir = k == null ? null : k.GetValue("InstallDir") as string;
                    if (!string.IsNullOrEmpty(dir) && File.Exists(Path.Combine(dir, exeNome + ".exe"))) return Path.Combine(dir, exeNome + ".exe");
                }
            }
            catch { }
            string perfil = Environment.GetFolderPath(Environment.SpecialFolder.UserProfile);
            return Existente(
                Path.Combine(LocalAppData, "Programs", chave, exeNome + ".exe"),
                Path.Combine(perfil, "scoop", "apps", exeNome, "current", exeNome + ".exe"));
        }

        string Cfg { get { return Path.Combine(dados, exeNome + ".cfg"); } }

        public override bool Presente() { return File.Exists(Cfg) || ExeInstalado(chaveRegistro, exeNome) != null && Directory.Exists(dados); }

        string PastaInstancias()
        {
            string dir = "instances";
            try
            {
                foreach (string linha in File.ReadAllLines(Cfg))
                    if (linha.StartsWith("InstanceDir=")) { dir = linha.Substring(12).Trim(); break; }
            }
            catch { }
            dir = dir.Replace('/', '\\');
            return Path.IsPathRooted(dir) ? dir : Path.Combine(dados, dir);
        }

        string PastaInstancia { get { return Path.Combine(PastaInstancias(), "Galaxico"); } }

        public override void Instalar(Contexto c)
        {
            string inst = PastaInstancia;
            Directory.CreateDirectory(inst);
            string cfg = Path.Combine(inst, "instance.cfg");
            bool nova = !File.Exists(cfg);

            // Mantém o que o jogador mudou no instance.cfg; só regrava as chaves do pacote.
            var valores = new List<KeyValuePair<string, string>>();
            var definir = new Dictionary<string, string>
            {
                { "InstanceType", "OneSix" },
                { "name", c.Nome },
                { "iconKey", "galaxico" },
                { "OverrideMemory", "true" },
                { "MinMemAlloc", "2048" },
                { "MaxMemAlloc", Memoria.Megabytes(c.Xmx).ToString() },
                { "OverrideJavaArgs", "true" },
                { "JvmArgs", c.ArgsSemMemoria },
            };
            if (!nova)
                foreach (string linha in File.ReadAllLines(cfg))
                {
                    int i = linha.IndexOf('=');
                    if (i <= 0 || linha.StartsWith("[")) continue;
                    string k = linha.Substring(0, i);
                    if (!definir.ContainsKey(k)) valores.Add(new KeyValuePair<string, string>(k, linha.Substring(i + 1)));
                }
            var sb = new StringBuilder("[General]\r\n");
            foreach (var kv in definir) sb.Append(kv.Key).Append('=').Append(kv.Value).Append("\r\n");
            foreach (var kv in valores) sb.Append(kv.Key).Append('=').Append(kv.Value).Append("\r\n");
            File.WriteAllText(cfg, sb.ToString(), Utf8.SemBom);

            // Fabric em 26.x: o Prism ainda pede o componente intermediary (vazio); ele mesmo completa.
            string pack = "{\"formatVersion\":1,\"components\":[" +
                "{\"uid\":\"net.minecraft\",\"version\":\"" + c.Mc + "\",\"important\":true}," +
                "{\"uid\":\"net.fabricmc.intermediary\",\"version\":\"" + c.Mc + "\",\"dependencyOnly\":true}," +
                "{\"uid\":\"net.fabricmc.fabric-loader\",\"version\":\"" + c.Loader + "\"}]}";
            File.WriteAllText(Path.Combine(inst, "mmc-pack.json"), pack, Utf8.SemBom);

            // O Prism usa .minecraft só se ela existir e minecraft não; senão, minecraft.
            string jogo = Directory.Exists(Path.Combine(inst, ".minecraft")) && !Directory.Exists(Path.Combine(inst, "minecraft"))
                ? Path.Combine(inst, ".minecraft") : Path.Combine(inst, "minecraft");
            EspelharMods(c, Path.Combine(jogo, "mods"));

            try
            {
                string icones = Path.Combine(dados, "icons");
                Directory.CreateDirectory(icones);
                using (var img = Icone.Imagem())
                    if (img != null) img.Save(Path.Combine(icones, "galaxico.png"), System.Drawing.Imaging.ImageFormat.Png);
            }
            catch { }
            if (nova) c.Log("Instância Galáxico criada no " + nome + ".");
        }

        public override string Abrir(Contexto c)
        {
            Instalar(c);
            string exe = ExeInstalado(chaveRegistro, exeNome) ?? Existente(Path.Combine(dados, exeNome + ".exe"));
            if (exe != null) { Executar(exe, "--launch Galaxico"); return null; }
            string lnk = Atalho(new[] { nome });
            if (lnk != null) { Executar(lnk, null); return null; }
            return "Não encontrei o executável do " + nome + ". Abra-o e escolha a instância Galáxico.";
        }
    }

    /// <summary>
    /// Launchers que leem .minecraft\versions (muito usados em servidores offline/pirata):
    /// TLauncher, Legacy Launcher, SKlauncher e HMCL. Eles recebem a versão Galaxico-26.3.
    /// </summary>
    class AlvoVersoes : Alvo
    {
        readonly string id, nome, sinal;
        readonly string[] atalhos;
        readonly Opcoes op;

        public AlvoVersoes(string id, string nome, string[] atalhos, string sinal, Opcoes op)
        {
            this.id = id; this.nome = nome; this.atalhos = atalhos; this.sinal = sinal; this.op = op;
        }

        public override string Id { get { return id; } }
        public override string Nome { get { return nome; } }
        public override bool Presente() { return File.Exists(sinal) || Directory.Exists(sinal) || Atalho(atalhos) != null; }

        bool Propriedades { get { return sinal.EndsWith(".properties", StringComparison.OrdinalIgnoreCase) && File.Exists(sinal); } }

        public override void Instalar(Contexto c)
        {
            // A versão em %APPDATA%\.minecraft já é gravada pelo instalador. Aqui só a pasta de jogo própria do launcher.
            string pasta = PastaJogo();
            if (pasta != null && !string.Equals(Path.GetFullPath(pasta).TrimEnd('\\'), Path.GetFullPath(op.Minecraft).TrimEnd('\\'), StringComparison.OrdinalIgnoreCase))
                GravarVersaoPropria(pasta, c);
        }

        string PastaJogo()
        {
            if (!Propriedades) return null;
            foreach (string linha in File.ReadAllLines(sinal))
                if (linha.StartsWith("minecraft.gamedir="))
                {
                    string v = linha.Substring(18).Replace("\\:", ":").Replace("\\\\", "\\").Trim();
                    return v.Length > 0 && Directory.Exists(v) ? v : null;
                }
            return null;
        }

        /// <summary>Deixa a versão Galaxico selecionada, se o launcher guarda a escolha em login.version.</summary>
        void Selecionar(Contexto c)
        {
            if (!Propriedades) return;
            try
            {
                var linhas = new List<string>(File.ReadAllLines(sinal));
                bool mudou = false;
                for (int i = 0; i < linhas.Count; i++)
                    if (linhas[i].StartsWith("login.version=") && linhas[i] != "login.version=" + c.IdVersaoPropria)
                    {
                        linhas[i] = "login.version=" + c.IdVersaoPropria;
                        mudou = true;
                    }
                if (mudou) File.WriteAllLines(sinal, linhas.ToArray(), new UTF8Encoding(false));
            }
            catch { }
        }

        public override string Abrir(Contexto c)
        {
            Selecionar(c);
            string lnk = Atalho(atalhos);
            if (lnk == null && id == "tlauncher") lnk = Existente(Path.Combine(op.Minecraft, "TLauncher.exe"));
            if (lnk == null) return "Não encontrei o atalho do " + nome + ". Abra-o e escolha a versão " + c.IdVersaoPropria + ".";
            Executar(lnk, null);
            return null;
        }

        public override string Dica(Contexto c)
        {
            return "Escolha a versão " + c.IdVersaoPropria + " na lista do " + nome + ". Se ela não aparecer, reinicie o " + nome + ". Memória: ajuste " + c.Xmx + " nas configurações dele.";
        }
    }

    /// <summary>Modrinth App: as instâncias ficam num banco de dados, então o caminho é importar o Galaxico.mrpack.</summary>
    class AlvoModrinth : Alvo
    {
        readonly Opcoes op;
        public AlvoModrinth(Opcoes op) { this.op = op; }
        public override string Id { get { return "modrinth"; } }
        public override string Nome { get { return "Modrinth App (importar pacote)"; } }
        public override bool Presente() { return Directory.Exists(Path.Combine(AppData, "ModrinthApp")); }
        public override string Dica(Contexto c) { return "Confirme a importação no Modrinth App. A cada versão nova do pacote, importe de novo por aqui."; }

        public override string Abrir(Contexto c)
        {
            string arq = AlvoArquivo.BaixarMrpack(c, op);
            if (arq == null) return "Sem o arquivo .mrpack nesta versão do pacote.";
            string exe = Existente(Path.Combine(LocalAppData, "Modrinth App", "Modrinth App.exe"),
                                   Path.Combine(LocalAppData, "Programs", "Modrinth App", "Modrinth App.exe"));
            if (exe != null) Executar(exe, Aspas(arq));
            else Executar(arq, null);   // associação de arquivo .mrpack
            return null;
        }
    }

    /// <summary>Qualquer outro launcher (ATLauncher, GDLauncher, CurseForge…): entrega o .mrpack para importar à mão.</summary>
    class AlvoArquivo : Alvo
    {
        readonly Opcoes op;
        public AlvoArquivo(Opcoes op) { this.op = op; }
        public override string Id { get { return "arquivo"; } }
        public override string Nome { get { return "Outro launcher (arquivo .mrpack)"; } }
        public override bool Presente() { return true; }
        public override string Dica(Contexto c) { return "Importe o Galaxico.mrpack no seu launcher (ATLauncher, GDLauncher, HMCL, Prism…). Ele não se atualiza sozinho."; }

        public static string BaixarMrpack(Contexto c, Opcoes op)
        {
            if (string.IsNullOrEmpty(c.MrpackUrl)) return null;
            string arq = Path.Combine(op.Jogo, "launcher", "Galaxico-" + (c.Pacote ?? "pacote").Replace('+', '-') + ".mrpack");
            if (!File.Exists(arq) || (c.MrpackSha512 != null && Hash.Sha512(arq) != c.MrpackSha512.ToLowerInvariant()))
                Rede.Baixar(c.MrpackUrl, arq, c.MrpackSha512, null);
            return arq;
        }

        public override string Abrir(Contexto c)
        {
            string arq = BaixarMrpack(c, op);
            if (arq == null) return "Sem o arquivo .mrpack nesta versão do pacote.";
            Process.Start("explorer.exe", "/select," + Aspas(arq));
            return null;
        }
    }
}
