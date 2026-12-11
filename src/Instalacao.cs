using System;
using System.Diagnostics;
using System.IO;
using System.Reflection;
using System.Windows.Forms;
using Microsoft.Win32;

namespace Galaxico.Launcher
{
    /// <summary>
    /// Instala o próprio launcher no PC, sem pedir administrador:
    /// %LOCALAPPDATA%\Programs\Galaxico Launcher\GalaxicoLauncher.exe, atalhos no Menu Iniciar e na Área de Trabalho
    /// e a entrada em "Aplicativos instalados" (HKCU\...\Uninstall), com desinstalação.
    /// O .exe baixado só serve para instalar: depois de copiado, ele abre a cópia instalada e fecha.
    /// </summary>
    static class Instalacao
    {
        public const string NomeExibido = "Galáxico Launcher";
        const string ChaveDesinstalar = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\GalaxicoLauncher";

        public static string Pasta
        {
            get { return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", "Galaxico Launcher"); }
        }

        public static string Exe { get { return Path.Combine(Pasta, "GalaxicoLauncher.exe"); } }

        static string AtalhoMenu
        {
            get { return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), NomeExibido + ".lnk"); }
        }

        static string AtalhoAreaDeTrabalho
        {
            get { return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), NomeExibido + ".lnk"); }
        }

        public static bool RodandoInstalado
        {
            get { return string.Equals(Path.GetFullPath(Application.ExecutablePath), Path.GetFullPath(Exe), StringComparison.OrdinalIgnoreCase); }
        }

        /// <summary>
        /// Chamado ao abrir o .exe fora da pasta de instalação. Copia, registra e abre a cópia instalada.
        /// Devolve true se a cópia instalada foi aberta (e este processo deve sair).
        /// </summary>
        public static bool InstalarEAbrir(Opcoes op)
        {
            try
            {
                Directory.CreateDirectory(Pasta);
                Version minha = Assembly.GetExecutingAssembly().GetName().Version;
                Version instalada = null;
                if (File.Exists(Exe))
                {
                    try { instalada = AssemblyName.GetAssemblyName(Exe).Version; } catch { }
                }
                bool primeira = instalada == null;
                // Só sobrescreve se o .exe baixado for igual ou mais novo; um .exe velho nunca rebaixa a instalação.
                if (instalada == null || minha >= instalada)
                {
                    try { File.Copy(Application.ExecutablePath, Exe, true); }
                    catch (IOException)
                    {
                        if (instalada == null) throw;   // em uso: a cópia instalada já está aberta; segue com ela
                    }
                }
                Registrar(primeira);
                var psi = new ProcessStartInfo(Exe, (op.LinhaOriginal() + (primeira ? " --instalado" : "")).Trim());
                psi.UseShellExecute = false;
                psi.WorkingDirectory = Pasta;
                Process.Start(psi);
                return true;
            }
            catch (Exception e)
            {
                MessageBox.Show("Não deu para instalar o Galáxico Launcher em\n" + Pasta + "\n\n" + e.Message +
                    "\n\nEle vai abrir assim mesmo, sem instalar.", NomeExibido, MessageBoxButtons.OK, MessageBoxIcon.Warning);
                return false;
            }
        }

        /// <summary>Atalhos e entrada em "Aplicativos instalados". Roda a cada abertura para manter a versão em dia.</summary>
        public static void Registrar(bool primeira)
        {
            try
            {
                Atalho(AtalhoMenu);
                using (var k = Registry.CurrentUser.CreateSubKey(ChaveDesinstalar))
                {
                    // A Área de Trabalho só ganha atalho na primeira instalação: se o jogador apagar, não volta.
                    if (primeira || k.GetValue("AtalhoCriado") == null)
                    {
                        Atalho(AtalhoAreaDeTrabalho);
                        k.SetValue("AtalhoCriado", 1, RegistryValueKind.DWord);
                    }
                    k.SetValue("DisplayName", NomeExibido);
                    k.SetValue("DisplayVersion", Config.Versao);
                    k.SetValue("Publisher", "Galáxico");
                    k.SetValue("DisplayIcon", Exe + ",0");
                    k.SetValue("InstallLocation", Pasta);
                    k.SetValue("UninstallString", "\"" + Exe + "\" --desinstalar");
                    k.SetValue("QuietUninstallString", "\"" + Exe + "\" --desinstalar --silencioso");
                    k.SetValue("URLInfoAbout", "https://github.com/" + Config.Repositorio);
                    k.SetValue("NoModify", 1, RegistryValueKind.DWord);
                    k.SetValue("NoRepair", 1, RegistryValueKind.DWord);
                    long kb = File.Exists(Exe) ? new FileInfo(Exe).Length / 1024 : 0;
                    k.SetValue("EstimatedSize", (int)kb, RegistryValueKind.DWord);
                    if (k.GetValue("InstallDate") == null) k.SetValue("InstallDate", DateTime.Now.ToString("yyyyMMdd"));
                }
            }
            catch { }
        }

        static void Atalho(string lnk)
        {
            // WScript.Shell por reflexão: não precisa de referência COM no build.
            Type tipo = Type.GetTypeFromProgID("WScript.Shell");
            object shell = Activator.CreateInstance(tipo);
            try
            {
                object a = tipo.InvokeMember("CreateShortcut", BindingFlags.InvokeMethod, null, shell, new object[] { lnk });
                Type t = a.GetType();
                t.InvokeMember("TargetPath", BindingFlags.SetProperty, null, a, new object[] { Exe });
                t.InvokeMember("WorkingDirectory", BindingFlags.SetProperty, null, a, new object[] { Pasta });
                t.InvokeMember("IconLocation", BindingFlags.SetProperty, null, a, new object[] { Exe + ",0" });
                t.InvokeMember("Description", BindingFlags.SetProperty, null, a, new object[] { "Instala e atualiza o Galáxico no Minecraft" });
                t.InvokeMember("Save", BindingFlags.InvokeMethod, null, a, null);
                System.Runtime.InteropServices.Marshal.ReleaseComObject(a);
            }
            finally { System.Runtime.InteropServices.Marshal.ReleaseComObject(shell); }
        }

        /// <summary>
        /// Desinstala o programa (atalhos, registro e a pasta do launcher). Mundos, mods e as instalações
        /// nos outros launchers ficam: são do jogador.
        /// </summary>
        public static void Desinstalar(bool silencioso)
        {
            if (!silencioso)
            {
                var r = MessageBox.Show("Desinstalar o Galáxico Launcher?\n\nOs mundos, os mods e a instalação Galáxico nos launchers continuam no PC (" +
                    Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), Config.PastaJogo) + ").",
                    NomeExibido, MessageBoxButtons.YesNo, MessageBoxIcon.Question);
                if (r != DialogResult.Yes) return;
            }
            foreach (string lnk in new[] { AtalhoMenu, AtalhoAreaDeTrabalho })
                try { if (File.Exists(lnk)) File.Delete(lnk); } catch { }
            try { Registry.CurrentUser.DeleteSubKeyTree(ChaveDesinstalar, false); } catch { }

            // O .exe em uso não se apaga sozinho: um cmd escondido espera ele fechar e remove a pasta.
            try
            {
                var psi = new ProcessStartInfo("cmd.exe", "/c ping 127.0.0.1 -n 3 > nul & rmdir /s /q \"" + Pasta + "\"");
                psi.CreateNoWindow = true;
                psi.UseShellExecute = false;
                psi.WorkingDirectory = Path.GetTempPath();
                Process.Start(psi);
            }
            catch { }
            if (!silencioso)
                MessageBox.Show("O Galáxico Launcher foi desinstalado.", NomeExibido, MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
    }
}
