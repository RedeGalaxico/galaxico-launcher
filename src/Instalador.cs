using System;
using System.Collections;
using System.Collections.Generic;
using System.IO;
using System.Text;

namespace Galaxico.Launcher
{
    enum Resultado { Ok, Offline, Reiniciar, Falha }

    /// <summary>
    /// Lê o manifesto da última release no GitHub e deixa o computador igual a ele:
    /// mods em %APPDATA%\.galaxico\mods, perfil do Fabric em .minecraft\versions
    /// e a instalação "Galáxico" no Minecraft Launcher oficial.
    /// </summary>
    class Instalador
    {
        public const int FormatoSuportado = 1;

        readonly Opcoes op;
        readonly bool verificacaoManual;
        readonly StringBuilder registro = new StringBuilder();
        DateTime ultimoAviso = DateTime.MinValue;
        string ultimaEtapa;

        public event Action<string> AoLog;
        public event Action<string, double> AoEtapa;

        public string Erro;
        public string Pacote;
        public string PacoteAnterior;
        public string Resumo;
        public string Subtitulo;
        public int Baixados;
        /// <summary>Falso se alguma textura não baixou. O jogo abre, mas o servidor vai mandar o que falta.</summary>
        public bool TexturasProntas = true;
        // Trecho da barra usado pela etapa atual: ela só anda para a frente, do começo ao fim.
        double inicio, fim = 1;

        string versaoFabric;

        public Instalador(Opcoes op, bool verificacaoManual = false)
        {
            this.op = op;
            this.verificacaoManual = verificacaoManual;
        }

        internal bool ConferirLauncher(Dictionary<string, object> manifesto, bool offline)
        {
            Etapa("Conferindo atualização do launcher…", -1);
            if (offline) {
                Log("Launcher: não foi possível consultar atualizações sem conexão.");
                return false;
            }
            var info = Json.Obj(manifesto, "launcher");
            var versao = Json.Str(info, "versao");
            Version publicada;
            if (!Version.TryParse(versao ?? "", out publicada)) {
                Log("Launcher: a versão publicada não consta no manifesto.");
                return false;
            }
            if (!Atualizador.MaisNovo(versao, Config.Versao)) {
                Log("Launcher conferido. Instalado " + Config.Versao + ", versão publicada " + versao + ".");
                return false;
            }
            if (!op.Autoatualizar && !verificacaoManual) {
                Log("Launcher " + versao + " disponível. Clique em Verificar para atualizar.");
                return false;
            }
            Etapa("Atualizando o launcher para " + versao + "…", -1);
            return Atualizador.Aplicar(info, op, Log);
        }

        string PastaLauncher { get { return Path.Combine(op.Jogo, "launcher"); } }

        void Log(string s)
        {
            lock (registro) registro.AppendLine(DateTime.Now.ToString("HH:mm:ss") + "  " + s);
            var h = AoLog; if (h != null) h(s);
        }

        void Etapa(string s, double p)
        {
            DateTime agora = DateTime.UtcNow;
            if (s == ultimaEtapa && (agora - ultimoAviso).TotalMilliseconds < 60 && p < 1) return;
            ultimaEtapa = s; ultimoAviso = agora;
            var h = AoEtapa; if (h != null) h(s, p < 0 ? (inicio > 0 ? inicio : -1) : inicio + (fim - inicio) * p);
        }

        void Trecho(double de, double ate) { inicio = de; fim = ate; }

        public void SalvarLog()
        {
            try
            {
                Directory.CreateDirectory(PastaLauncher);
                lock (registro) File.WriteAllText(Path.Combine(PastaLauncher, "launcher.log"), registro.ToString(), Utf8.SemBom);
            }
            catch { }
        }

        public Resultado Sincronizar()
        {
            try
            {
                return Executar();
            }
            catch (Exception e)
            {
                if (Erro == null) Erro = Erros.Explicar(e);
                Log("ERRO: " + e);
                return Resultado.Falha;
            }
            finally { SalvarLog(); }
        }

        Resultado Executar()
        {
            Directory.CreateDirectory(PastaLauncher);
            string cache = Path.Combine(PastaLauncher, "manifesto.json");
            string arqEstado = Path.Combine(PastaLauncher, "estado.json");

            Trecho(0, 1);
            Etapa("Procurando atualizações…", -1);
            Log("Launcher " + Config.Versao + " · " + op.Manifesto);
            if (op.RecemInstalado) Log("Galáxico Launcher instalado em " + Instalacao.Pasta + ", com atalhos no Menu Iniciar e na Área de Trabalho.");
            if (op.AtualizadoDe != null && !verificacaoManual) Log("O launcher se atualizou sozinho: " + op.AtualizadoDe + " → " + Config.Versao + ".");
            Log("Pasta do jogo: " + op.Jogo);

            string texto = null;
            try { texto = Rede.Texto(op.Manifesto); }
            catch (Exception e) { Log("Sem acesso ao manifesto: " + e.Message); }

            bool offline = texto == null;
            if (offline)
            {
                if (!File.Exists(cache))
                {
                    Erro = "Sem conexão com a internet, e o jogo ainda não foi instalado. Confira a rede e tente de novo.";
                    return Resultado.Falha;
                }
                texto = File.ReadAllText(cache, Encoding.UTF8);
                Log("Usando o último manifesto salvo.");
            }

            var m = Json.Objeto(texto);
            int formato = (int)Json.Long(m, "formato", 1);

            if (ConferirLauncher(m, offline)) return Resultado.Reiniciar;
            if (formato > FormatoSuportado)
            {
                Erro = "Este launcher é antigo. Baixe o novo em github.com/" + Config.Repositorio + "/releases/latest";
                return Resultado.Falha;
            }

            var estado = Estado.Ler(arqEstado);
            PacoteAnterior = estado.Pacote;
            Pacote = Json.Str(m, "pacote", "?");

            // 1. Mods
            Trecho(0, 0.4);
            string mods = Path.Combine(op.Jogo, "mods");
            Directory.CreateDirectory(mods);
            var lista = Json.Lista(m, "mods");
            var nomes = new List<string>();
            var faltam = new List<Dictionary<string, object>>();
            var rotulos = new List<string>();
            long total = 0;
            for (int i = 0; i < lista.Count; i++)
            {
                var mod = lista[i];
                string arq = Json.Str(mod, "arquivo");
                if (string.IsNullOrEmpty(arq) || Path.GetFileName(arq) != arq || !arq.EndsWith(".jar", StringComparison.OrdinalIgnoreCase))
                    throw new Exception("Manifesto com nome de arquivo inválido: " + arq);
                nomes.Add(arq);
                rotulos.Add(Json.Str(mod, "nome", arq));
                Etapa("Conferindo os arquivos do jogo…", 0);
                string destino = Path.Combine(mods, arq);
                if (File.Exists(destino) && Hash.Sha512(destino) == Json.Str(mod, "sha512", "").ToLowerInvariant()) continue;
                if (offline) { Erro = "Falta baixar uma parte do jogo e não há internet. Confira a rede e tente de novo."; return Resultado.Falha; }
                faltam.Add(mod);
                total += Json.Long(mod, "tamanho", 0);
            }

            long feito = 0;
            foreach (var mod in faltam)
            {
                string arq = Json.Str(mod, "arquivo");
                long tamanho = Json.Long(mod, "tamanho", 0);
                Log("Baixando " + arq + " (" + (tamanho / 1048576.0).ToString("0.0") + " MB)");
                long base0 = feito;
                string rotulo = "Baixando " + Json.Str(mod, "nome", arq);
                Rede.Baixar(Json.Str(mod, "url"), Path.Combine(mods, arq), Json.Str(mod, "sha512"),
                    lidos => Etapa(rotulo, total > 0 ? Math.Min(1, (base0 + lidos) / (double)total) : -1));
                feito += tamanho;
                Baixados++;
            }

            Log("Modpack conferido. " + lista.Count + " mods verificados, " + Baixados + " baixados.");
            // Tira as versões antigas dos mods que o launcher instalou. Jars que o jogador colocou ficam.
            var atuais = new HashSet<string>(nomes, StringComparer.OrdinalIgnoreCase);
            foreach (string velho in estado.Mods)
                if (!atuais.Contains(velho)) Remover(Path.Combine(mods, velho));
            foreach (string f in Directory.GetFiles(mods, "galaxico-fabric-*.jar"))
                if (!atuais.Contains(Path.GetFileName(f))) Remover(f);

            // 2. Fabric
            string mc = Json.Str(m, "minecraft"), loader = Json.Str(m, "fabricLoader");
            if (string.IsNullOrEmpty(mc) || string.IsNullOrEmpty(loader)) throw new Exception("Manifesto sem minecraft/fabricLoader.");
            versaoFabric = "fabric-loader-" + loader + "-" + mc;
            Trecho(0.4, 0.75);
            Etapa("Preparando o Minecraft " + mc + "…", -1);
            Fabric.Garantir(op.Minecraft, versaoFabric, mc, loader, offline, Log);
            bool pilha = Recursos.Preparar(op.Jogo, offline, Log, Etapa);
            Trecho(0.75, 0.97);
            TexturasProntas = VariantesTextura.Preparar(op.Jogo, m, offline, Log, Etapa) && pilha;
            var shader = Json.Obj(m, "shader");
            Shaders.Baixar(op.Jogo, shader, offline, Log, Etapa);
            Trecho(0.97, 1);

            // 3. Instalações nos launchers deste computador
            var mr = Json.Obj(m, "mrpack");
            Ctx = new Contexto
            {
                Op = op, Mc = mc, Loader = loader, VersaoFabric = versaoFabric, Offline = offline, Log = Log,
                Nome = Json.Str(m, "nomeInstalacao", "Galáxico"), JavaArgsPacote = Json.Str(m, "javaArgs"),
                MemoriaMb = Memoria.Ler(op.Jogo),
                Arquivos = nomes, Pacote = Pacote, Shader = shader,
                MrpackUrl = Json.Str(mr, "url"), MrpackSha512 = Json.Str(mr, "sha512"),
            };
            string jsonFabric = Path.Combine(op.Minecraft, "versions", versaoFabric, versaoFabric + ".json");
            if (File.Exists(jsonFabric)) Ctx.FabricJson = File.ReadAllText(jsonFabric, Encoding.UTF8);

            Etapa("Criando a instalação no Minecraft Launcher…", -1);
            new AlvoOficial(op).Instalar(Ctx);   // o oficial é o principal: erro aqui para tudo
            Alvo.GravarVersaoPropria(op.Minecraft, Ctx);
            Alvos = Alvo.Todos(op);
            foreach (var alvo in Alvos)
            {
                if (alvo is AlvoOficial || !alvo.Presente()) continue;
                Etapa("Atualizando o " + alvo.Nome + "…", -1);
                try { alvo.Instalar(Ctx); }
                catch (Exception e) { Log(alvo.Nome + ": não deu para atualizar (" + e.Message + ")."); }
            }

            // 4. Servidor na lista de multijogador (só na primeira vez)
            var sv = Json.Obj(m, "servidor");
            if (sv != null && !string.IsNullOrEmpty(Json.Str(sv, "endereco")))
                Servidores.Garantir(op.Jogo, Json.Str(sv, "nome", "Galáxico"), Json.Str(sv, "endereco"), Log);

            estado.Pacote = Pacote;
            estado.Mods = nomes;
            estado.Salvar(arqEstado);
            if (!offline) File.WriteAllText(cache, texto, Utf8.SemBom);

            string versao = Pacote.Split('+')[0];
            Resumo = "Versão " + versao + (offline ? ", a última instalada." : ", a mais nova.");
            Subtitulo = "Versão " + versao + " · Minecraft " + mc;
            Log("Fabric " + loader + " · " + string.Join(" · ", rotulos.ToArray()));
            string notas = Json.Str(m, "notas");
            if (Baixados > 0 && !string.IsNullOrEmpty(notas)) Log("Novidades: " + notas);
            Log(Baixados > 0 ? "Atualizado para o pacote " + Pacote + "." : "Tudo em dia (pacote " + Pacote + ").");
            Etapa(offline ? "Sem internet, mas dá para jogar" : "Pronto para jogar", 1);
            return offline ? Resultado.Offline : Resultado.Ok;
        }

        /// <summary>Contexto da última sincronização (null se falhou antes de chegar aos launchers).</summary>
        public Contexto Ctx;
        /// <summary>Todos os launchers conhecidos; a janela mostra os presentes.</summary>
        public List<Alvo> Alvos = new List<Alvo>();

        void Remover(string arquivo)
        {
            if (!File.Exists(arquivo)) return;
            try
            {
                File.Delete(arquivo);
                Log("Removido " + Path.GetFileName(arquivo));
            }
            catch (IOException)
            {
                Erro = "Não consegui apagar " + Path.GetFileName(arquivo) + ". Feche o Minecraft e tente de novo.";
                throw;
            }
        }
    }

    /// <summary>O que o launcher instalou da última vez (para remover só os jars dele).</summary>
    class Estado
    {
        public string Pacote;
        public List<string> Mods = new List<string>();

        public static Estado Ler(string arquivo)
        {
            var e = new Estado();
            try
            {
                if (!File.Exists(arquivo)) return e;
                var d = Json.Objeto(File.ReadAllText(arquivo, Encoding.UTF8));
                e.Pacote = Json.Str(d, "pacote");
                object v;
                if (d.TryGetValue("mods", out v) && v is IEnumerable)
                    foreach (object o in (IEnumerable)v)
                        if (o != null) e.Mods.Add(o.ToString());
            }
            catch { }
            return e;
        }

        public void Salvar(string arquivo)
        {
            var d = new Dictionary<string, object>();
            d["pacote"] = Pacote;
            d["mods"] = Mods;
            File.WriteAllText(arquivo, Json.Escrever(d), Utf8.SemBom);
        }
    }
}
