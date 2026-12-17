// Compile com as fontes do launcher usando /main:Galaxico.Launcher.TesteSeletores.
using System;
using System.Linq;
using System.IO;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    static class TesteSeletores
    {
        [STAThread]
        static void Main(string[] args)
        {
            Application.EnableVisualStyles();
            string pasta = Path.Combine(Environment.CurrentDirectory, "qa-seletor-" + Guid.NewGuid().ToString("N"));
            VerificarMemoria(pasta);
            VerificarEscala(pasta);
            if (args.Contains("--perfil")) return;
            foreach (float escala in new[] { 1f, 1.25f, 1.5f, 2f })
            {
                using (var tela = new Qualidade(pasta, escala))
                {
                    tela.ShowInTaskbar = false;
                    tela.StartPosition = FormStartPosition.Manual;
                    var area = Screen.PrimaryScreen.WorkingArea;
                    tela.Location = new System.Drawing.Point(area.Left + 12, area.Top + 24);
                    tela.Show();
                    var campos = tela.Controls.OfType<Seletor>().ToArray();
                    if (campos.Length != 10) throw new Exception("Esperados os seletores de modelos, texturas, renderização e RAM.");
                    foreach (var campo in campos)
                    {
                        if (tela.Controls.OfType<Label>().Any(l => l.Bounds.IntersectsWith(campo.Bounds)))
                            throw new Exception("Rótulo sobre " + campo.AccessibleName + " na escala " + escala);
                        tela.ActiveControl = campo;
                        campo.DroppedDown = true;
                        Application.DoEvents();
                        if (!campo.DroppedDown || campo.Height < campo.Font.Height)
                            throw new Exception("Lista ou campo cortado em " + campo.AccessibleName);
                        campo.DroppedDown = false;
                    }
                    campos[0].SelectedIndex = 1;
                    campos[1].SelectedIndex = 3;
                    campos[2].SelectedIndex = 0;
                    if (!tela.Controls.OfType<Label>().Any(l => l.Text.Contains("Agulha em baixa")
                            && l.Text.Contains("Vaga-Lume em média")))
                        throw new Exception("Falha ao seguir o nível geral.");
                    tela.Close();
                }
            }
            Console.WriteLine("Seletores de qualidade e troca do perfil de memória validados.");
        }

        static void VerificarEscala(string pasta)
        {
            var jogo = Path.Combine(pasta, "gui");
            var op = new Opcoes { Jogo = jogo, Minecraft = Path.Combine(pasta, "gui-minecraft") };
            var c = new Contexto { Op = op, VersaoFabric = "fabric-teste", Nome = "Galáxico", Log = Console.WriteLine };
            var alvo = new AlvoOficial(op);
            alvo.Instalar(c);
            var arquivo = Path.Combine(jogo, "options.txt");
            if (File.ReadAllText(arquivo).Trim() != "guiScale:3") throw new Exception("Instalação nova sem escala 3.");
            File.WriteAllText(arquivo, "guiScale:0\r\nlang:pt_br\r\nresourcePacks:[\"pessoal.zip\"]\r\n");
            alvo.Instalar(c);
            var esperado = "guiScale:3\r\nlang:pt_br\r\nresourcePacks:[\"pessoal.zip\"]\r\n";
            if (File.ReadAllText(arquivo) != esperado) throw new Exception("A escala não foi imposta ou outras opções mudaram.");
            var antes = File.GetLastWriteTimeUtc(arquivo);
            alvo.Instalar(c);
            if (File.GetLastWriteTimeUtc(arquivo) != antes) throw new Exception("A configuração foi regravada sem necessidade.");
        }

        static void VerificarMemoria(string pasta)
        {
            string manifesto = "-Xms2G -Xmx6G -XX:+UseG1GC";
            if (Memoria.LerPerfil16GB(pasta)) throw new Exception("Perfil compacto ativado sem escolha.");
            var jogo = Path.Combine(pasta, "jogo");
            var minecraft = Path.Combine(pasta, "minecraft");
            var c = new Contexto {
                Op = new Opcoes { Jogo = jogo }, Mc = "26.3", VersaoFabric = "fabric-teste",
                FabricJson = "{\"arguments\":{\"jvm\":[\"-Xms2G\",\"-Xmx6G\"]}}",
                Nome = "Galáxico", JavaArgsPacote = manifesto, Log = Console.WriteLine
            };
            using (var tela = new Qualidade(jogo, 1f))
            {
                var seletor = tela.Controls.OfType<Seletor>().Single(x => x.AccessibleName == "RAM do Java");
                if (seletor.SelectedIndex != 0) throw new Exception("Perfil inicial incorreto.");
                seletor.SelectedIndex = 1;
                tela.Gravar();
            }

            c.Perfil16GB = Memoria.LerPerfil16GB(jogo);
            if (!c.Perfil16GB || c.Xmx != "5G" || c.Xms != "1G") throw new Exception("Perfil de 5 GiB não aplicado.");
            Perfis.Garantir(minecraft, jogo, "fabric-teste", c.Nome, manifesto, c.Perfil16GB, c.Log);
            string oficial = Path.Combine(minecraft, "launcher_profiles.json");
            string perfil = Json.Str(Json.Obj(Json.Obj(Json.Objeto(File.ReadAllText(oficial)), "profiles"), "galaxico"), "javaArgs");
            if (!perfil.Contains("-Xms1G") || !perfil.Contains("-Xmx5G") || !perfil.Contains("-XX:+UseG1GC"))
                throw new Exception("Argumentos incorretos no perfil oficial.");
            Alvo.GravarVersaoPropria(minecraft, c);
            string terceiros = Path.Combine(minecraft, "versions", c.IdVersaoPropria, c.IdVersaoPropria + ".json");
            string argsTerceiros = File.ReadAllText(terceiros);
            if (!argsTerceiros.Contains("-Xmx5G") || !argsTerceiros.Contains("-Xms1G") || argsTerceiros.Contains("-Xms2G"))
                throw new Exception("Argumentos incorretos na versão para terceiros.");
            using (var tela = new Qualidade(jogo, 1f))
            {
                var seletor = tela.Controls.OfType<Seletor>().Single(x => x.AccessibleName == "RAM do Java");
                if (seletor.SelectedIndex != 1) throw new Exception("Escolha não persistiu.");
                seletor.SelectedIndex = 0;
                tela.Gravar();
            }
            if (Memoria.LerPerfil16GB(jogo)) throw new Exception("Perfil padrão não restaurado na configuração.");
            string restaurado = Memoria.Aplicar(perfil + " -Dteste=1", manifesto, false);
            if (Memoria.Inicial(restaurado) != "2G" || Memoria.Maxima(restaurado) != "6G"
                    || restaurado.Contains("-Dgalaxico.memoria=") || !restaurado.Contains("-Dteste=1"))
                throw new Exception("Retorno ao padrão alterou os argumentos errados.");
        }
    }
}
