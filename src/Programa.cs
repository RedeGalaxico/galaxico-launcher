using System;
using System.IO;
using System.Net;
using System.Text;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    /// <summary>Opções de linha de comando. Servem para testes; o jogador só dá dois cliques.</summary>
    class Opcoes
    {
        public string Manifesto = Config.Manifesto;
        public string Minecraft = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), ".minecraft");
        public string Jogo = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), Config.PastaJogo);
        public bool Autoatualizar = true;
        public bool Silencioso;   // --sincronizar: instala/atualiza sem janela e sai (código 0 = ok)
        public string AtualizadoDe; // posto pelo próprio launcher depois de se trocar por uma versão nova
        public bool Portatil;       // --portatil: roda de onde estiver, sem se instalar no PC
        public bool RecemInstalado; // --instalado: posto pelo .exe baixado ao abrir a cópia instalada
        public float Escala;        // --escala 1.5: tamanho da interface, para testes
        public bool Isolado;        // --isolado: não toca nos outros launchers, para testes
        public string[] Originais = new string[0];

        public static Opcoes Ler(string[] args)
        {
            var o = new Opcoes();
            o.Originais = args;
            for (int i = 0; i < args.Length; i++)
            {
                string a = args[i];
                string prox = i + 1 < args.Length ? args[i + 1] : null;
                if (a == "--manifesto" && prox != null) { o.Manifesto = prox; i++; }
                else if (a == "--minecraft" && prox != null) { o.Minecraft = Path.GetFullPath(prox); i++; }
                else if (a == "--jogo" && prox != null) { o.Jogo = Path.GetFullPath(prox); i++; }
                else if (a == "--sem-autoatualizar") o.Autoatualizar = false;
                else if (a == "--atualizado-de" && prox != null) { o.AtualizadoDe = prox; i++; }
                else if (a == "--sincronizar") o.Silencioso = true;
                else if (a == "--portatil") o.Portatil = true;
                else if (a == "--isolado") o.Isolado = true;
                else if (a == "--escala" && prox != null) { float.TryParse(prox, System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out o.Escala); i++; }
                else if (a == "--instalado") o.RecemInstalado = true;
            }
            return o;
        }

        public string LinhaOriginal()
        {
            var sb = new StringBuilder();
            for (int i = 0; i < Originais.Length; i++)
            {
                string a = Originais[i];
                if (a == "--atualizado-de" || a == "--sem-autoatualizar" || a == "--instalado") { if (a == "--atualizado-de") i++; continue; }
                if (sb.Length > 0) sb.Append(' ');
                sb.Append('"').Append(a.Replace("\"", "\\\"")).Append('"');
            }
            return sb.ToString();
        }
    }

    static class Programa
    {
        [STAThread]
        static int Main(string[] args)
        {
            ServicePointManager.SecurityProtocol = (SecurityProtocolType)3072; // TLS 1.2
            Atualizador.LimparSobras();
            Opcoes op = Opcoes.Ler(args);

            if (Array.IndexOf(args, "--desinstalar") >= 0)
            {
                Nativo.DpiAware();
                Application.EnableVisualStyles();
                Instalacao.Desinstalar(Array.IndexOf(args, "--silencioso") >= 0);
                return 0;
            }

            // O .exe baixado se instala no PC e abre a cópia instalada.
            if (!op.Silencioso && !op.Portatil && !Instalacao.RodandoInstalado && Instalacao.InstalarEAbrir(op))
                return 0;
            if (Instalacao.RodandoInstalado) Instalacao.Registrar(op.RecemInstalado);

            if (op.Silencioso)
            {
                var inst = new Instalador(op);
                Resultado r = inst.Sincronizar();
                inst.SalvarLog();
                return r == Resultado.Falha ? 1 : 0;
            }

            Nativo.DpiAware();
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new Janela(op));
            return 0;
        }
    }

    static class Nativo
    {
        [System.Runtime.InteropServices.DllImport("user32.dll")]
        static extern bool SetProcessDPIAware();

        [System.Runtime.InteropServices.DllImport("dwmapi.dll")]
        static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int valor, int tamanho);

        [System.Runtime.InteropServices.DllImport("user32.dll")]
        static extern bool SystemParametersInfo(int acao, int parametro, ref bool valor, int modo);

        /// <summary>Falso quando o jogador desligou os efeitos de animação no Windows.</summary>
        public static bool Animar()
        {
            bool ligado = true;
            try { if (!SystemParametersInfo(0x1042, 0, ref ligado, 0)) return true; } catch { }
            return ligado;
        }

        public static void DpiAware()
        {
            try { SetProcessDPIAware(); } catch { }
        }

        public static void TituloEscuro(IntPtr hwnd)
        {
            try { int sim = 1; DwmSetWindowAttribute(hwnd, 20, ref sim, 4); } catch { }
        }
    }
}
