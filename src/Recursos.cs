using System;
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
            new Parte("1236de2570a93a5d35f07ac2815b23abb15499ab", "7760612a4659c6029ef7f1f7d8e45aa29c4a46c9f561f758b67720d866094964955afbede6b231a4689b8db3eb6d8e3e05c9edd527eccce394103a71eb2dc332", 56543678),
            new Parte("fef9bcc89302aab594f303b485315a21d678ff92", "529c8edb468cbbe9a669521663aca871071f12f5d70b4a19b94afe45a7393ecc4328ecdc9113a70b5917d9adab7abf79a51b4ec388c922cbbc935acf6c7bf416", 56555494),
            new Parte("de222be2c4f894c68619391f2ebf11259fc8567c", "a38cb706bd23279380ce4e150f1be7286c65ed76c2bf32745652e7b59e2a2360f44c9e7aca461db38d332c9c00ec2376ba40c57afcf035d160525efaa6957506", 54543352),
            new Parte("cabecf15b04baf70e17c88b222db8e2ea61655a5", "66e98e58412554cc0ba6514e1fe70104f556fb04e1087b55fc0b7dbca04655edd3d71181e218b8007e7064c458cfe1fb1f61ec051b5fa2081b124c30b9e784d9", 56548931),
            new Parte("893ec7e969c4a34c3a951ece256802fc2675a286", "712839da5965cec0a1aaf85d1ed379bf334e06e0c3f8660eec0e91cab5915f42e8937fee7036b71c26402a76fe086a4b91c3d92876ea3e7189156031f4d7511f", 55179462),
            new Parte("07255d0f3ed389361e55fedc615c9c2abba6a7f9", "7b8bb6ecae110b74de8f0cc0669dab48ed3008ab8e75161b29856b64e2d533a394f7a5d63ffa0f2f94832a7cb72f36cd2727e7ee8897740e1703c5d013a8e153", 56101526),
            new Parte("0998d854f5f6ddae585374322495ea0df1999d10", "99b7a19b038dee075e359b8fcabb34ec70e28c367d48784de85bd5d58c05284f5438590e5852059e02c4cf0c68dcb15869c33d3d7a0f4001e706ed972aed355b", 56089292),
            new Parte("b0f161f4aa1fb265847b4c3ccf110742afc51f77", "1bc4f58a2682a6c4879694a44756f5973bf16a33d76c8dc758ad58fadc6f98936a0757c45d63c1776114117d793b76b8788ff2a4e90a20f350c8e6e30dadc318", 54632829),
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

        internal static void Preparar(string jogo, bool offline, Action<string> log, Action<string,double> etapa)
        {
            try
            {
                string dir = Path.Combine(jogo, "launcher", "packs");
                Directory.CreateDirectory(dir);
                int baixadas = 0, copiadas = 0;
                for (int i=0; i<Pilha.Length; ++i)
                {
                    Parte parte = Pilha[i];
                    string zip = Path.Combine(dir, parte.Id+".zip");
                    string label = "Texturas do Galáxico "+(i+1)+"/"+Pilha.Length;
                    etapa(label, (double)i/Pilha.Length);
                    if (parte.Ok(zip)) continue;
                    string origem = CopiaLocal(jogo, parte);
                    if (origem == null)
                    {
                        if (offline) throw new IOException("Pilha local incompleta");
                        origem = "https://packs.redegalaxico.com.br/packs/"+parte.Id+".zip";
                        ++baixadas;
                    }
                    else ++copiadas;
                    Rede.BaixarUmaVez(origem, zip, parte.Sha,
                        lidos => etapa(label, (i+(double)lidos/parte.Bytes)/Pilha.Length));
                }
                log("Texturas do Galáxico verificadas. Total "+Pilha.Length+", reaproveitadas do Minecraft "+copiadas+", baixadas "+baixadas+".");
            }
            catch (Exception ex) { log("Pré-carga indisponível. O servidor poderá oferecer os recursos ao entrar. "+ex.Message); }
        }
    }
}
