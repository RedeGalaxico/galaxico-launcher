// Compile e rode com: python tests/rodar.py
using System;
using System.Linq;
using System.Collections.Generic;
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
            VerificarShader(pasta);
            VerificarServidor(pasta);
            TesteQualidade.Rodar(pasta);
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
                    if (campos.Length != 12) throw new Exception("Esperados os seletores de modelos, texturas, renderização, RAM e shaders.");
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
                    foreach (Control c in tela.Controls)
                        if (!tela.ClientRectangle.Contains(c.Bounds)) throw new Exception("Fora da janela: " + c.Text);
                    tela.Close();
                }
            }
            Console.WriteLine("Seletores de qualidade e troca do perfil de memória validados.");
        }

        static void VerificarShader(string pasta)
        {
            string jogo = Path.Combine(pasta, "shader"), outro = Path.Combine(pasta, "shader-prism"), fonte = Path.Combine(pasta, "fonte.zip");
            Directory.CreateDirectory(jogo);
            string iris = Path.Combine(jogo, "config", "iris.properties"), packs = Path.Combine(jogo, "shaderpacks");
            Func<string, string, Dictionary<string, object>> info = (arquivo, conteudo) =>
            {
                File.WriteAllText(fonte, conteudo);
                var perfil = new Dictionary<string, object> { { "SHADOW_QUALITY", "0" } };
                return new Dictionary<string, object> { { "nome", "Teste" }, { "arquivo", arquivo }, { "url", new Uri(fonte).AbsoluteUri },
                    { "sha512", Hash.Sha512(fonte) }, { "tamanho", 3L }, { "perfis", new Dictionary<string, object> { { "leve", perfil } } } };
            };
            Action<Dictionary<string, object>> abrir = i =>
            {
                Shaders.Baixar(jogo, i, false, Console.WriteLine, (s, p) => { });
                foreach (string d in new[] { jogo, outro }) Shaders.Aplicar(jogo, d, i, Console.WriteLine);
            };
            Action<string> escolher = nivel =>
            {
                using (var tela = new Qualidade(jogo, 1f))
                {
                    tela.Controls.OfType<Seletor>().Single(x => x.AccessibleName == "Shaders").SelectedIndex = Array.IndexOf(Shaders.Ids, nivel);
                    tela.Gravar();
                }
            };
            var v1 = info("um.zip", "abc");
            Directory.CreateDirectory(Path.GetDirectoryName(iris));
            File.WriteAllText(iris, "shaderPack=pessoal.zip\nenableShaders=true\ncolorSpace=SRGB\n");
            escolher("desligado");
            abrir(v1);
            Exigir(File.ReadAllText(iris).Contains("shaderPack=pessoal.zip") && !Directory.Exists(packs), "Quem nunca escolheu teve o Iris alterado.");
            escolher("leve");
            abrir(v1);
            foreach (string d in new[] { jogo, outro })
                Exigir(File.ReadAllText(Path.Combine(d, "config", "iris.properties")).Contains("shaderPack=um.zip") && File.Exists(Path.Combine(d, "shaderpacks", "um.zip")) &&
                    File.ReadAllText(Path.Combine(d, "shaderpacks", "um.zip.txt")).Contains("SHADOW_QUALITY=0"), "Shader não chegou em " + d);
            Exigir(File.ReadAllText(iris).Contains("colorSpace=SRGB"), "Outra opção do Iris perdida.");
            File.WriteAllText(Path.Combine(packs, "um.zip.txt"), "SHADOW_QUALITY=3\n");
            abrir(v1);
            Exigir(File.ReadAllText(Path.Combine(packs, "um.zip.txt")) == "SHADOW_QUALITY=3\n", "Ajuste feito no jogo foi perdido.");
            var v2 = info("dois.zip", "def");
            File.WriteAllText(Path.Combine(outro, "config", "iris.properties"), "shaderPack=pessoal.zip\nenableShaders=true\n");
            abrir(v2);
            Exigir(File.ReadAllText(iris).Contains("shaderPack=dois.zip") && File.ReadAllText(Path.Combine(packs, "dois.zip.txt")) == "SHADOW_QUALITY=3\n", "A versão nova do shader não entrou.");
            Exigir(File.ReadAllText(Path.Combine(outro, "config", "iris.properties")).Contains("shaderPack=pessoal.zip"), "A versão nova trocou o shader do jogador.");
            escolher("desligado");
            abrir(v2);
            Exigir(File.ReadAllText(iris).Contains("enableShaders=false"), "Desligar não funcionou.");
            var ruim = info("..\\fora.zip", "abc");
            escolher("leve");
            abrir(ruim);
            Exigir(File.ReadAllText(iris).Contains("enableShaders=false") && !File.Exists(Path.Combine(jogo, "fora.zip")), "Nome inválido foi aceito.");
            abrir(null);
            Console.WriteLine("Shaders: escolha, ajuste do jogador, versão nova e desligar validados.");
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

        static void VerificarServidor(string pasta)
        {
            var jogo = Path.Combine(pasta, "servidor");
            var op = new Opcoes { Jogo = jogo, Minecraft = Path.Combine(pasta, "servidor-minecraft") };
            var c = new Contexto { Op = op, VersaoFabric = "fabric-teste", Nome = "Galáxico", Log = Console.WriteLine,
                Servidor = new Dictionary<string, object> { { "nome", "Galáxico" }, { "endereco", "redegalaxico.com.br" } } };
            var arquivo = Path.Combine(jogo, "servers.dat");
            Func<string, byte[]> bytes = s => System.Text.Encoding.GetEncoding(28591).GetBytes(s);
            Func<byte[], string> texto = b => System.Text.Encoding.GetEncoding(28591).GetString(b);
            string esperado = "\x0A\0\0\x09\0\x07servers\x0A\0\0\0\x01\x08\0\x04name\0\x09" + texto(System.Text.Encoding.UTF8.GetBytes("Galáxico"))
                + "\x08\0\x02ip\0\x13" + "redegalaxico.com.br\x01\0\x0E" + "acceptTextures\x01\0\0";
            new AlvoOficial(op).Instalar(c);
            Exigir(texto(File.ReadAllBytes(arquivo)) == esperado, "Lista nova diferente do esperado.");
            var data = File.GetLastWriteTimeUtc(arquivo);
            new AlvoOficial(op).Instalar(c);
            Exigir(File.GetLastWriteTimeUtc(arquivo) == data, "Lista regravada sem necessidade.");

            string outro = "\x08\0\x02ip\0\x0B" + "outro.teste\x08\0\x04icon\0\x03" + "abc\x0A\0\x01x\x0B\0\x01y\0\0\0\x01" + "abcd\0\0", extra = "\x04\0\x01z12345678";
            string antes = "\x0A\0\0" + extra + "\x09\0\x07servers\x0A\0\0\0\x01" + outro + extra + "\0";
            File.WriteAllBytes(arquivo, bytes(antes));
            c.AplicarServidor(jogo);
            string depois = texto(File.ReadAllBytes(arquivo));
            Exigir(depois.EndsWith(outro + extra + "\0", StringComparison.Ordinal) && depois.Contains("servers\x0A\0\0\0\x02\x08\0\x04name"), "Servidores do jogador não foram preservados.");
            foreach (string ruim in new[] { "\x1F\x8B" + "123", antes.Substring(0, antes.Length - 1), antes.Substring(0, 40) })
            {
                File.WriteAllBytes(arquivo, bytes(ruim));
                c.AplicarServidor(jogo);
                Exigir(texto(File.ReadAllBytes(arquivo)) == ruim, "Lista ilegível foi alterada.");
            }
            Exigir(Directory.GetFiles(jogo, "*.tmp").Length == 0, "Sobrou arquivo temporário.");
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
            Escolher(jogo, "Automática", "4 GB");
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
                var seletor = tela.Controls.OfType<Seletor>().Single(x => x.AccessibleName == "Memória do jogo");
                Exigir(((Seletor.Opcao)seletor.SelectedItem).Nome == atual, "RAM inicial incorreta: " + seletor.SelectedItem);
                seletor.SelectedIndex = seletor.Items.Cast<Seletor.Opcao>().ToList().FindIndex(o => o.Nome == nova);
                tela.Gravar();
            }
        }
    }
}
