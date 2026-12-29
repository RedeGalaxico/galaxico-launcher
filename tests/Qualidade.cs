// Três níveis gerais e a pergunta da primeira abertura. Rodado por tests/Seletores.cs.
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Windows.Forms;

namespace Galaxico.Launcher
{
    static class TesteQualidade
    {
        static void Exigir(bool ok, string erro) { if (!ok) throw new Exception(erro); }

        public static void Rodar(string pasta)
        {
            Arquivos(Path.Combine(pasta, "niveis"));
            Regras();
            Primeira(Path.Combine(pasta, "primeira"));
            Antigo(Path.Combine(pasta, "antigo"));
            Teclado();
            Console.WriteLine("Níveis, primeira abertura e escolhas antigas validados.");
        }

        static void Escrever(string jogo, string texto)
        {
            Directory.CreateDirectory(Path.Combine(jogo, "launcher"));
            File.WriteAllText(ArquivoQualidade.Caminho(jogo), texto);
        }

        static void Arquivos(string jogo)
        {
            var esperado = new Dictionary<string, string>
            {
                { "alta", "alta alta alta alta alta alta alta" },
                { "media", "alta alta media media alta alta media" },
                { "baixa", "baixa baixa baixa baixa baixa baixa baixa" },
            };
            foreach (string nivel in Niveis.Ids)
            {
                Escrever(jogo, "naves.agulha=baixa\nrenderizacao=compativel\nrenderizacao.revisao=abc\nchave.nova=1\n");
                Niveis.Aplicar(jogo, nivel, 16);
                var d = ArquivoQualidade.Ler(jogo);
                Exigir(string.Join(" ", Niveis.Chaves.Select(c => d[c]).ToArray()) == esperado[nivel], "Arquivo errado em " + nivel);
                Exigir(!d.ContainsKey("naves.agulha") && Niveis.Atual(d) == nivel, "Nível não reconhecido: " + nivel);
                Exigir(d["renderizacao"] == "compativel" && d["renderizacao.revisao"] == "abc" && d["chave.nova"] == "1", "Outras opções mudaram.");
                int gb = nivel == "alta" ? 7 : nivel == "media" ? 6 : 5;
                Exigir((Memoria.Escolha(d) == 0 ? Memoria.PadraoMb : Memoria.Escolha(d)) == gb * 1024, "Memória errada em " + nivel);
            }
            // Memória escolhida à mão: fica se for suficiente, sobe se for pouca para o nível.
            Escrever(jogo, "memoria.mb=10240\n");
            Niveis.Aplicar(jogo, "media", 32);
            Exigir(Memoria.Ler(jogo) == 10240, "Memória manual perdida.");
            Escrever(jogo, "memoria.perfil=5g\n");
            Niveis.Aplicar(jogo, "media", 32);
            Exigir(Memoria.Ler(jogo) == 6144, "Memória insuficiente mantida.");
            // A automática acompanha a troca de nível nos dois sentidos.
            Niveis.Aplicar(jogo, "baixa", 32);
            Exigir(Memoria.Ler(jogo) == 5120, "Memória automática não desceu.");
        }

        static void Regras()
        {
            Func<string, string> nivel = t => Niveis.Atual(t.Split(' ').Select(p => p.Split('=')).ToDictionary(p => p[0], p => p[1]));
            Exigir(Niveis.Atual(new Dictionary<string, string>()) == "alta", "Sem arquivo, o mod usa tudo na alta.");
            Exigir(nivel("texturas.hud=media") == "personalizada", "Uma parte diferente é personalizada.");
            Exigir(nivel("naves=alta naves.vagalume=baixa") == "personalizada", "Nave diferente é personalizada.");
            Exigir(nivel("naves=alta naves.vagalume=alta texturas.itens=invalida") == "alta", "Valor igual ou inválido não é personalizada.");

            Exigir(Computador.Recomendar(32, 8192) == "alta" && Computador.Recomendar(16, 4095) == "alta" && Computador.Recomendar(16, 0) == "alta", "Recomendação alta.");
            Exigir(Computador.Recomendar(16, 128) == "media" && Computador.Recomendar(12, 8192) == "media" && Computador.Recomendar(32, 2048) == "media" && Computador.Recomendar(0, 0) == "media", "Recomendação média.");
            Exigir(Computador.Recomendar(8, 8192) == "baixa" && Computador.Recomendar(12, 512) == "baixa", "Recomendação baixa.");
            Exigir(Memoria.Automatica(7, 8) == 5120 && Memoria.Automatica(5, 4) == 4096 && Memoria.Automatica(7, 16) == 7168 && Memoria.Automatica(6, 0) == 6144, "Memória automática insegura.");

            Exigir(Erros.Explicar(new Exception("x", new System.Net.WebException("nome remoto"))).Contains("Sem conexão"), "Erro de rede sem explicação.");
            Exigir(Erros.Explicar(new UnauthorizedAccessException()).Contains("Feche o Minecraft"), "Erro de permissão sem explicação.");
            Exigir(Erros.Explicar(new IOException("x", unchecked((int)0x80070070))).Contains("cheio"), "Disco cheio sem explicação.");
        }

        static Opcoes Op(string jogo)
        {
            return new Opcoes { Jogo = jogo, Minecraft = Path.Combine(jogo, "mc"), Manifesto = Path.Combine(jogo, "nao-existe.json"), Autoatualizar = false, Isolado = true, Escala = 1 };
        }

        static void Abrir(string jogo, Action<Janela> acao)
        {
            using (var j = new Janela(Op(jogo)))
            {
                j.ShowInTaskbar = false;
                j.Show();
                Application.DoEvents();
                acao(j);
                var limite = DateTime.UtcNow.AddSeconds(2);
                while (DateTime.UtcNow < limite && !j.IsDisposed && j.Pergunta == null && !j.Livre) { Application.DoEvents(); System.Threading.Thread.Sleep(10); }
                j.Close();
            }
        }

        static void Primeira(string jogo)
        {
            // Fechar sem escolher: nada gravado, e a pergunta volta.
            Abrir(jogo, j => Exigir(j.Pergunta != null && !j.Pergunta.JaJogava && j.Livre, "Primeira abertura sem pergunta."));
            Exigir(!File.Exists(ArquivoQualidade.Caminho(jogo)) && Preferencias.Ler(jogo, "qualidadePerguntada") == null, "Fechar sem escolher gravou algo.");
            Abrir(jogo, j =>
            {
                Exigir(j.Pergunta != null, "A pergunta não voltou.");
                j.Pergunta.Controls.OfType<Opcao>().Single(o => o.Nivel == "baixa").PerformClick();
                j.Pergunta.Continuar.PerformClick();
                Exigir(j.Pergunta == null, "A pergunta não saiu.");
            });
            Exigir(Niveis.Atual(ArquivoQualidade.Ler(jogo)) == "baixa", "A escolha não foi gravada.");
            Abrir(jogo, j => Exigir(j.Pergunta == null, "A segunda abertura perguntou de novo."));
            // A outra preferência convive no mesmo arquivo.
            Preferencias.Gravar(jogo, "abrirCom", "prism");
            Exigir(Preferencias.Ler(jogo, "qualidadePerguntada") == "sim", "Uma preferência apagou a outra.");
        }

        static void Antigo(string raiz)
        {
            string original = "naves=alta\ntexturas.hud=media\nmemoria.mb=9216\n";
            foreach (bool fechar in new[] { true, false })
            {
                string jogo = Path.Combine(raiz, fechar ? "fechar" : "manter");
                Escrever(jogo, original);
                File.WriteAllText(Path.Combine(jogo, "launcher", "preferencias.json"), "{\"abrirCom\":\"tlauncher\"}");
                Abrir(jogo, j =>
                {
                    Exigir(j.Pergunta != null && j.Pergunta.JaJogava && j.Pergunta.Escolhido == "personalizada", "Escolha antiga não veio marcada.");
                    if (!fechar) j.Pergunta.Continuar.PerformClick();
                });
                Exigir(File.ReadAllText(ArquivoQualidade.Caminho(jogo)) == original, "A escolha antiga mudou.");
                Exigir(Preferencias.Ler(jogo, "abrirCom") == "tlauncher", "O launcher preferido foi perdido.");
                Abrir(jogo, j => Exigir(j.Pergunta == null, "Jogador antigo viu a pergunta duas vezes."));
            }
            // Só jogou, nunca abriu a tela de qualidade.
            string semArquivo = Path.Combine(raiz, "sem-arquivo");
            Directory.CreateDirectory(Path.Combine(semArquivo, "launcher"));
            File.WriteAllText(Path.Combine(semArquivo, "launcher", "estado.json"), "{\"pacote\":\"1\",\"mods\":[]}");
            Abrir(semArquivo, j => { Exigir(j.Pergunta.JaJogava && j.Pergunta.Escolhido == "alta", "Padrão antigo é Alta."); j.Pergunta.Continuar.PerformClick(); });
            Exigir(!File.Exists(ArquivoQualidade.Caminho(semArquivo)), "Manter a escolha gravou um arquivo.");
        }

        static void Teclado()
        {
            using (var f = new Form { ShowInTaskbar = false })
            {
                var b = new Botao("Teste", true, 1, 10);
                f.Controls.Add(b);
                f.Show();
                int cliques = 0;
                b.Click += delegate { cliques++; };
                b.AccessibilityObject.DoDefaultAction();
                Exigir(cliques == 1 && b.AccessibilityObject.Name == "Teste" && b.AccessibilityObject.Role == AccessibleRole.PushButton, "Botão sem acesso para leitor de tela.");
                b.Enabled = false;
                b.PerformClick();
                Exigir(cliques == 1, "Botão desligado respondeu.");
                f.Close();
            }
        }
    }
}
