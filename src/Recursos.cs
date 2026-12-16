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
            new Parte("165a6e029fb01e3e08e54611fb26ec4d1cab3094", "a359413e3bab3e0510a05d226489993e9694cc16e54e51dc9ef4a06a7b8ffc3bf9fc4f8904b8b058d4f9978e48413e60082e35869de0c20cbe8fe77bca070ef5", 56504962),
            new Parte("54db94ef66d79cec3fbeaa28fec7d989e12136aa", "b4f0aadd38a148d290cce084dae6552a327871a7d6da502415cde2807efae600e134d277054687fd16c0ea8c34ff019a1e894cff6be1e3b1c46d77b19bd0bb64", 49069317),
            new Parte("a459bea13c02a65fde2e47222173acd01f718b62", "2fe7e4cc7d9f5f062d1c33150ddbe381c38c91cd3eeae1c5424ed5b5d9bbd274a974a78c5d70fe05bc73ec79dfbcbfa03a7a2d6727be51a320353d47741c3f5c", 55312755),
            new Parte("bee2f9acf8bf443837b415cb9ebf9036b9288451", "68376810395c96d25f572ba69bb1360b2bf509ca48a16cc8af3c2b1959e7d336411b4b7d8d812fbbd9b25d00a05efdb2762e2d1d1786fbb12da5b64440ccf46e", 54574723),
            new Parte("9f3789ad3bde8e188b90e9b83729746f3231d260", "834a9d03c4def1731de3d945bc07e3cf40693d7cc974376fcea42173c27c734e615aa562b9808a2972f46ca1c11d4bed9c8b44fe9d23872f8dc7bb631135bebc", 54231582),
            new Parte("24bd8363459229d94abfa8092627f445eb4aaff5", "86a8b18352816b3dd8d783894fedfa4c0529d5aabedb8f0c489985de85c67a43dbb1c990853c9ebc7f24afa2fa5a60a33fa353aa54e2c487a2c0f2af17daad57", 53099967),
            new Parte("137827a1185741efe1823388f252bf30912464e2", "cc8516196ed1fb38a2fa4804cb2c4a134e9b9e9e1c4e976575ffc9ba5fc96ce2cebd11a302313bb2aa94ba33747c9ce15835e55c49929dbfbae6cbad82dbfb5a", 48030081),
            new Parte("974097c6dd79f5ea81c232dd920e73c6f9e5c8a9", "1469c6a05363f4752ee09268e55d3553c54446b802856d72465aa3d25f245ab84bf69a30e60168bf358f91dfb78f1fd4b17ae81ce68cf9c02b74dc0eed5a7b5b", 45381638),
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
