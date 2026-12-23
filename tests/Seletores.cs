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
                    if (campos.Length != 11) throw new Exception("Esperados os seletores de modelos, texturas, renderização e RAM.");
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

        static void Exigir(bool ok, string erro) { if (!ok) throw new Exception(erro); }

        static void VerificarMemoria(string pasta)
        {
            string manifesto = "-Xms256M -Xmx7G -XX:+UseG1GC";
            var jogo = Path.Combine(pasta, "jogo");
            var minecraft = Path.Combine(pasta, "minecraft");
            Exigir(Memoria.Ler(jogo) == 0, "Memória escolhida sem escolha.");
            var c = new Contexto {
                Op = new Opcoes { Jogo = jogo }, Mc = "26.3", VersaoFabric = "fabric-teste",
                FabricJson = "{\"arguments\":{\"jvm\":[\"-Xms2G\",\"-Xmx6G\"]}}",
                Nome = "Galáxico", JavaArgsPacote = manifesto, Log = Console.WriteLine
            };
            Exigir(c.Xmx == "7G" && c.Xms == "256M", "Padrão diferente de 7 GB com mínimo de 256 MB.");
            Escolher(jogo, "7 GB", "4 GB");
            c.MemoriaMb = Memoria.Ler(jogo);
            Exigir(c.MemoriaMb == 4096 && c.Xmx == "4G" && c.Xms == "256M", "Escolha de 4 GB não aplicada.");
            Perfis.Garantir(minecraft, jogo, "fabric-teste", c.Nome, manifesto, c.MemoriaMb, c.Log);
            string oficial = Path.Combine(minecraft, "launcher_profiles.json");
            string perfil = Json.Str(Json.Obj(Json.Obj(Json.Objeto(File.ReadAllText(oficial)), "profiles"), "galaxico"), "javaArgs");
            Exigir(perfil.Contains("-Xms256M") && perfil.Contains("-Xmx4G") && perfil.Contains("-XX:+UseG1GC"), "Argumentos incorretos no perfil oficial.");
            Alvo.GravarVersaoPropria(minecraft, c);
            string terceiros = File.ReadAllText(Path.Combine(minecraft, "versions", c.IdVersaoPropria, c.IdVersaoPropria + ".json"));
            Exigir(terceiros.Contains("-Xmx4G") && terceiros.Contains("-Xms256M") && !terceiros.Contains("-Xms2G") && !terceiros.Contains("-Xmx6G"), "Argumentos incorretos na versão para terceiros.");
            // Perfil gravado por uma versão anterior: troca o heap e mantém o resto.
            string antigo = Memoria.Aplicar("-Xms2G -Xmx9G -Dteste=1 -Dgalaxico.memoria=5g", manifesto, 0);
            Exigir(Memoria.Inicial(antigo) == "256M" && Memoria.Maxima(antigo) == "7G" && antigo.Contains("-Dteste=1") && !antigo.Contains("galaxico.memoria"), "Migração alterou os argumentos errados.");
            Exigir(Memoria.Aplicar(antigo, manifesto, 0) == antigo, "Os argumentos mudam a cada abertura.");
            Escolher(jogo, "4 GB", "7 GB");
            Exigir(Memoria.Ler(jogo) == 0, "Padrão não restaurado.");
            File.WriteAllText(Path.Combine(jogo, "launcher", "qualidade.properties"), "memoria.perfil=5g\n");
            Exigir(Memoria.Ler(jogo) == 5120, "Perfil antigo de 5 GB perdido.");

            // CurseForge: instância e lista interna dele, sem tocar nas outras instâncias.
            c.MemoriaMb = 6144;
            string lista = Path.Combine(pasta, "MinecraftGameInstance.json"), alvo = @"C:\cf\Instances\Galáxico";
            File.WriteAllText(lista, "[{\"name\":\"Outra\",\"installPath\":\"C:\\\\cf\\\\Instances\\\\Outra\\\\\",\"isMemoryOverride\":true,\"allocatedMemory\":9000,\"javaArgsOverride\":null}," +
                "{\"name\":\"Galáxico\",\"installPath\":\"C:\\\\cf\\\\Instances\\\\Galáxico\\\\\",\"isMemoryOverride\":true,\"allocatedMemory\":9216,\"javaArgsOverride\":null,\"lastPlayed\":\"2026-12-23T15:40:45.521Z\"}]");
            string original = File.ReadAllText(lista);
            Exigir(AlvoCurseForge.AjustarCache(lista, alvo, c, false) && File.ReadAllText(lista) == original, "Consulta gravou no CurseForge.");
            Exigir(AlvoCurseForge.AjustarCache(lista, alvo, c, true), "Diferença do CurseForge não percebida.");
            var itens = Json.Lista(Json.Objeto("{\"i\":" + File.ReadAllText(lista) + "}"), "i");
            Exigir(Json.Long(itens[0], "allocatedMemory", 0) == 9000 && Json.Str(itens[0], "javaArgsOverride") == null, "Outra instância do CurseForge alterada.");
            Exigir(Json.Long(itens[1], "allocatedMemory", 0) == 6144 && Json.Str(itens[1], "javaArgsOverride").Contains("-Xms256M") && Json.Str(itens[1], "lastPlayed") == "2026-12-23T15:40:45.521Z", "Memória do CurseForge incorreta.");
            Exigir(!AlvoCurseForge.AjustarCache(lista, alvo, c, false), "CurseForge pediria para reabrir sem necessidade.");
            string banco = Environment.GetEnvironmentVariable("GX_MODRINTH_TESTE");
            if (banco != null) Console.WriteLine("Modrinth alteradas: " + ModrinthBanco.Aplicar(banco, c.Nome, 6144) + ", de novo: " + ModrinthBanco.Aplicar(banco, c.Nome, 6144));
        }

        static void Escolher(string jogo, string atual, string nova)
        {
            using (var tela = new Qualidade(jogo, 1f))
            {
                var seletor = tela.Controls.OfType<Seletor>().Single(x => x.AccessibleName == "RAM do Java");
                Exigir(((Seletor.Opcao)seletor.SelectedItem).Nome == atual, "RAM inicial incorreta: " + seletor.SelectedItem);
                seletor.SelectedIndex = seletor.Items.Cast<Seletor.Opcao>().ToList().FindIndex(o => o.Nome == nova);
                tela.Gravar();
            }
        }
    }
}
