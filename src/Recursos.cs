using System;
using System.Collections.Generic;
using System.IO;

namespace Galaxico.Launcher
{
    static class Recursos
    {
        sealed class Parte
        {
            internal readonly string Id, Sha;
            internal readonly long Bytes;
            internal Parte(string id, string sha, long bytes) { Id = id; Sha = sha; Bytes = bytes; }
            internal bool Ok(string path)
            {
                return File.Exists(path) && (File.GetAttributes(path) & FileAttributes.ReparsePoint)==0
                    && new FileInfo(path).Length == Bytes && Hash.Sha512(path) == Sha;
            }
        }

        static readonly Parte[] Pilha = {
            new Parte("165a6e029fb01e3e08e54611fb26ec4d1cab3094", "a359413e3bab3e0510a05d226489993e9694cc16e54e51dc9ef4a06a7b8ffc3bf9fc4f8904b8b058d4f9978e48413e60082e35869de0c20cbe8fe77bca070ef5", 56504962),
            new Parte("54db94ef66d79cec3fbeaa28fec7d989e12136aa", "b4f0aadd38a148d290cce084dae6552a327871a7d6da502415cde2807efae600e134d277054687fd16c0ea8c34ff019a1e894cff6be1e3b1c46d77b19bd0bb64", 49069317),
            new Parte("de222be2c4f894c68619391f2ebf11259fc8567c", "a38cb706bd23279380ce4e150f1be7286c65ed76c2bf32745652e7b59e2a2360f44c9e7aca461db38d332c9c00ec2376ba40c57afcf035d160525efaa6957506", 54543352),
            new Parte("cabecf15b04baf70e17c88b222db8e2ea61655a5", "66e98e58412554cc0ba6514e1fe70104f556fb04e1087b55fc0b7dbca04655edd3d71181e218b8007e7064c458cfe1fb1f61ec051b5fa2081b124c30b9e784d9", 56548931),
            new Parte("8ee866685c484654aef838d71b19df602aff747c", "82fba34d96f9d48bf0042e05734fb33636809d551d60dde96799ebf178a14f9c03ffb120eb1c9480b3c93cae8a64d7b03ce3855a44ec03a29f5ee8aa6264a74a", 48922205),
            new Parte("e2735dcc85ca443d8a08f3285b58491498a4ddfd", "789e3a20ae10c13095c187196c3a9bb13c764651c03f2b7a339b28e9f5a9636b25b9d38ffdda8475e9ef9f5eb401ea2197def03c001899cdea31bc4a176d71fa", 53099959),
            new Parte("b5877ec64fdf58ad2d9a47f65d1049d83b8df8af", "c17a5278e7aeaa27df59504b3579ec84ab6b925e7586a6b360da85dae562a84d13719300762e613347288ef76d94053acd5e8f47d925274af0461fa5d6bfe1d4", 54100588),
            new Parte("392dc04190bba31596259c335610cc0e22748147", "8d82e0ea23292e748b1a1027fc8868c95c3deb2fd9dce94b0a8bddb5fcc2beca49e9f3e501f70603117010a96b7e9e779970883a6b9011c4264f7ffe6e7b8864", 50988440),
            new Parte("3024277945ad6b8506f639e7f64dcf32fe5d2b34", "87a2ab2a476ad4916b36b19b94b0afa8e0054c497be950013102c4cc2bbb0c5c3b5a183f15b616bb5109fa102b345cccdcff5f9ef2c9985639b9c15b02caa9f3", 124461),
            new Parte("db2fd237fe1472227eac2b6fab50ac5b3c22671a", "55b43c4645bbee4490d5ef7c6a1199a978664ff733abc44c9097359fe5c7de105b7d53519cc2434f2e0daaa7b5cf6c3fbfb41d3091560fee8daca42ef2006e37", 2782707),
            new Parte("90bf8310db9b18e9632512c97e40c2b5bfdb9c34", "5984d4907929e37a27fd703b445afc9305f0ea286cd493dfead152b77f6efe1eb988e6f0edf854c839cbc1d17814bc08dd36d1f99e37214ed57fc5edf786608a", 164575),
            new Parte("dcb9af7cbeee836c56134bf830d899a91c7806d1", "761ed0f014e1416077af14296ae9a2c872fa94abcaa6ed34f2dbcbe1cf91fa7182952b59ac405ab14accd41fd0c1045511efb40ba946fa89f73ec89677023e44", 41918343),
            new Parte("fc4eabb6e1cf7f9d80be4408c0e590af7f273e2b", "b41160671d47aa9ff8b6532be435b338b70c3baed2386fbcf39c1100ca47cb66b74e2a80972e7105c65ed2d96ff87fadf1023b6e36df021a56e81a55713a43f4", 40743815),
            new Parte("5ded6184b827c4d8770ba3d64cdb7625f16aa312", "04a5f840c155a9c3330dad46345433e2fff11f1cad62499149eb815c4762fea814a54cafcf797bd15d6cfecc4aa9e0d8573ca6df48936528a2c55cf9ea4d3a97", 33537265),
            new Parte("9cabfac14f41761973dcefb3029d80b6151baa7b", "84d88fc51eff4604b987422c023a36afc03101ed11cc0c22d73a7351d988b4e8e9aa7358f437cc24557347a269f840638d1271fcfc08c322e9f7a4acd2fc8675", 8413915),
            new Parte("2fa17a069f880100db6a5701627e5e75b919003d", "3a920f4a3bbacb57974faedb08e2f104eac96b8939a0f45f9e5965ab843b0a1e556d53b7960dee27c30fac1e8d20fa2a19ae34b60428d9d055c8ff9778a5f77a", 55585896),
            new Parte("76cbf2ff2879b42f5ab3a710831818cff7a7fd0e", "6524c1dee589c982fde1a0a4813ac8fe2a9c66ba53cb38f1a84c3002771b1094e775efe94590834cf300d2ed7a19102dc1e91487369ceb8239a719173dd96c23", 869102),
            new Parte("3d66673a9ab76c90502adc904b747ff711681cb4", "f271fd66dbde87dffedef00f6e4fe75d41e2a13c340d5ab0e3213731953b1122ffb3d068c5ac0939ad980f75832cdde854909b3a297ad275565f580446cf3234", 22397620),
            new Parte("d93c4cf2bfad220b2c7bb7f9019c2dfdd3d7d9b1", "97613851067cd34a63b1087348b2099dc758759dbe059130090aa39e0b3b3cccebd9daf0da033c72942afd9c21c949a827fbdf62e163b695f5ffad6de47c670f", 55773),
            new Parte("ad7463730192e514201cc98f9c40c0a0b0f30f69", "68acfae6c8d5831ce53374d6de95a4c4ab0bdcdc87c1909a7df6c3da07a4ae25487ffeeb26397ca22ac071ea96feed7a5e32e9f1685a09c0a35f78c45d3aa67c", 24826)
        };

        static string CopiaLocal(string jogo, Parte parte)
        {
            string cf = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile),
                @"curseforge\minecraft\Instances\Galáxico");
            foreach (string raiz in new [] { jogo, cf })
            {
                string pasta = Path.Combine(raiz, "downloads");
                if (!Directory.Exists(pasta) || (File.GetAttributes(pasta) & FileAttributes.ReparsePoint)!=0) continue;
                foreach (string sub in Directory.GetDirectories(pasta))
                {
                    if ((File.GetAttributes(sub) & FileAttributes.ReparsePoint)!=0) continue;
                    string local = Path.Combine(sub, parte.Id);
                    if (parte.Ok(local)) return local;
                }
            }
            return null;
        }

        /// <summary>Só queda de rede ou erro do servidor; o .NET entrega download cortado como arquivo menor, sem exceção. Recusa da rota (cota) e arquivo diferente não são repetidos.</summary>
        static bool Repetir(Exception ex)
        {
            var web = ex as System.Net.WebException;
            if (web == null) return ex is IOException;
            var resposta = web.Response as System.Net.HttpWebResponse;
            return resposta == null || (int)resposta.StatusCode >= 500;
        }

        /// <returns>Verdadeiro se todas as partes estão no disco.</returns>
        internal static bool Preparar(string jogo, bool offline, Action<string> log, Action<string,double> etapa)
        {
            try
            {
                string dir = Path.Combine(jogo, "launcher", "packs");
                Directory.CreateDirectory(dir);
                int baixadas = 0, copiadas = 0, prontas = 0;
                string falha = null;
                // Uma parte que falha não derruba as outras. Ela ganha só mais uma tentativa, no fim.
                var fila = new List<int>();
                for (int i=0; i<Pilha.Length; ++i) fila.Add(i);
                for (int volta=0; volta<2 && fila.Count>0; ++volta)
                {
                var pendentes = new List<int>();
                if (volta > 0) System.Threading.Thread.Sleep(1500);
                foreach (int n in fila)
                {
                    int i = n;
                    Parte parte = Pilha[i];
                    string zip = Path.Combine(dir, parte.Id+".zip");
                    string label = "Texturas do Galáxico "+(i+1)+"/"+Pilha.Length;
                    etapa(label, (double)i/Pilha.Length);
                    if (parte.Ok(zip)) { ++prontas; continue; }
                    long recebidos = -1;
                    try
                    {
                    string origem = CopiaLocal(jogo, parte);
                    if (origem == null)
                    {
                        if (offline) throw new IOException("Pilha local incompleta");
                        origem = "https://packs.redegalaxico.com.br/packs/"+parte.Id+".zip";
                    }
                    bool local = !origem.StartsWith("https://", StringComparison.Ordinal);
                    Rede.BaixarUmaVez(origem, zip, parte.Sha,
                        lidos => { recebidos = lidos; etapa(label, (i+(double)lidos/parte.Bytes)/Pilha.Length); });
                    if (local) ++copiadas; else ++baixadas;
                    ++prontas;
                    }
                    catch (Exception ex) { falha = ex.Message; if (Repetir(ex) || (recebidos >= 0 && recebidos < parte.Bytes)) pendentes.Add(i); }
                }
                fila = pendentes;
                if (offline) break;
                }
                if (prontas < Pilha.Length)
                    log("Faltam "+(Pilha.Length-prontas)+" de "+Pilha.Length+" texturas do Galáxico. Abra o launcher de novo antes de jogar, senão o servidor vai baixar tudo ao entrar. "+falha);
                else log("Texturas do Galáxico verificadas. Total "+Pilha.Length+", reaproveitadas do Minecraft "+copiadas+", baixadas "+baixadas+".");
                return prontas == Pilha.Length;
            }
            catch (Exception ex) { log("Pré-carga indisponível. O servidor poderá oferecer os recursos ao entrar. "+ex.Message); return false; }
        }
    }
}
