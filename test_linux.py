"""Exercita o pacote Linux pronto em perfis temporários, sem rede nem Minecraft."""
import json
import os
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path
from unittest.mock import patch

import build

sys.path.insert(0, str(build.ROOT / "linux"))
import galaxico as gx


class Linux(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.app = build.compilar_linux()

    def setUp(self):
        pasta = tempfile.TemporaryDirectory(dir=self.app.parent)
        self.addCleanup(pasta.cleanup)
        self.home = Path(pasta.name) / "Usuário Linux"
        self.dados = self.home / ".local/share"
        self.prism = self.dados / "PrismLauncher"
        self.prism.mkdir(parents=True)
        self.env = dict(os.environ, HOME=str(self.home), USERPROFILE=str(self.home),
                        XDG_DATA_HOME=str(self.dados), PYTHONUTF8="1")
        self.env.pop("PRISMLAUNCHER_DATA_DIR", None)
        self.arq = self.home / "manifesto.json"
        self.jar = self.home / "mod.jar"
        self.jar.write_bytes(b"teste")
        self.item = dict(arquivo="galaxico-1.jar", id="galaxico", nome="Galáxico",
                         url=self.jar.as_uri(), sha512=gx.hash_arquivo(self.jar))
        self.man = dict(formato=1, pacote="1", minecraft="26.3", fabricLoader="0.19.5",
                        mods=[self.item], javaArgs="-Xms2G -Xmx6G -XX:+UseG1GC", mrpack=self.item)

    def rodar(self, *args, falha=False):
        gx.gravar(self.arq, self.man)
        p = subprocess.run([sys.executable, str(self.app), "--manifesto", str(self.arq), *args],
                           env=self.env, capture_output=True, encoding="utf8", timeout=25)
        self.assertEqual(p.returncode != 0, falha, p.stdout + p.stderr)
        return p.stdout + p.stderr

    def test_instalar_remover(self):
        self.rodar("--instalar")
        instalado = self.dados / "galaxico" / self.app.name
        self.assertEqual(instalado.read_bytes(), self.app.read_bytes())
        atalho = self.dados / "applications/br.com.redegalaxico.Launcher.desktop"
        self.assertIn("Exec=python3", atalho.read_text("utf8"))
        self.rodar("--desinstalar")
        self.assertFalse(atalho.exists() or instalado.exists())

    def test_prism_atualizacao_e_falha(self):
        (self.prism / "prismlauncher.cfg").write_text("InstanceDir=Jogos locais\n", "utf8")
        args = ("--sincronizar", "--launcher", "prism")
        self.rodar(*args)
        inst = self.prism / "Jogos locais/Galaxico"
        self.assertIn("MaxMemAlloc=6144", (inst / "instance.cfg").read_text("utf8"))
        self.assertEqual(gx.ler(inst / "mmc-pack.json")["components"][2]["version"], "0.19.5")
        mods = inst / "minecraft/mods"
        (mods / "meu.jar").write_bytes(b"meu")
        self.item.update(arquivo="galaxico-2.jar", sha512="0" * 128)
        self.assertIn("SHA-512", self.rodar(*args, falha=True))
        self.assertTrue((mods / "galaxico-1.jar").exists())
        self.item["sha512"] = gx.hash_arquivo(self.jar)
        self.rodar(*args)
        self.assertEqual({p.name for p in mods.iterdir()}, {"meu.jar", "galaxico-2.jar"})
        self.item["arquivo"] = "../escape.jar"
        self.assertIn("inválido", self.rodar(*args, falha=True))

    def preparar_fabric(self):
        nome = "fabric-loader-0.19.5-26.3"
        fabric = {"id": nome, "inheritsFrom": "26.3",
                  "mainClass": "net.fabricmc.loader.impl.launch.knot.KnotClient",
                  "libraries": [{"name": "net.fabricmc:fabric-loader:0.19.5"}],
                  "arguments": {"jvm": ["-XX:+UnlockDiagnosticVMOptions"], "game": []}}
        gx.gravar(self.dados / "galaxico/fabric" / (nome + ".json"), fabric)
        for mod in ("fabric-api", "iris", "sodium"):
            self.man["mods"].append(dict(self.item, id=mod, nome=mod, arquivo=mod + ".jar"))

    def test_tlauncher_diretorio_personalizado(self):
        self.preparar_fabric()
        raiz = self.home / "Meus jogos" / "Galáxia"
        (raiz / "mods").mkdir(parents=True)
        pessoal = raiz / "mods/pessoal.jar"
        pessoal.write_bytes(b"pessoal")
        props = self.home / ".tlauncher/tlauncher-2.0.properties"
        dados = ("minecraft.gamedir=" + raiz.as_posix().replace("á", "\\u00e1").replace(" ", "\\ ") + "\n").encode()
        gx.gravar(props, dados)
        self.assertIn("tlauncher · TLauncher", self.rodar("--listar"))
        for _ in range(2):
            self.assertIn("Galaxico-26.3", self.rodar("--sincronizar", "--launcher", "tlauncher"))
        jogo = raiz / "versions/Galaxico-26.3"
        perfil = gx.ler(jogo / "Galaxico-26.3.json")
        self.assertEqual(perfil["id"], jogo.name)
        self.assertEqual(perfil["inheritsFrom"], "26.3")
        self.assertEqual(perfil["arguments"]["jvm"], ["-XX:+UnlockDiagnosticVMOptions",
                         "-Dfabric.modsFolder=" + str(jogo / "mods")])
        self.assertEqual({p.name for p in (jogo / "mods").iterdir()}, {m["arquivo"] for m in self.man["mods"]})
        self.assertEqual(props.read_bytes(), dados)
        self.assertEqual(list((raiz / "mods").iterdir()), [pessoal])
        self.assertFalse((raiz / "launcher_profiles.json").exists())
        self.assertFalse((self.home / ".minecraft").exists())
        gx.gravar(self.dados / "galaxico/manifesto-tlauncher.json", self.man)
        gx.gravar(raiz / "logs/latest.log", b"private\n\t- galaxico 1\n\t- fabric-api 1\n")
        saida = self.rodar("--diagnostico-tlauncher")
        self.assertEqual(saida.count("listado pelo Fabric"), 2)
        self.assertEqual(saida.count("sem confirmação"), 2)
        self.assertNotIn("private", saida)

    def test_tlauncher_padrao_e_manual(self):
        self.preparar_fabric()
        raiz = self.home / ".minecraft"
        gx.gravar(raiz / "TlauncherProfiles.json", {})
        self.assertIn("tlauncher · TLauncher", self.rodar("--listar"))
        args = ("--sincronizar", "--launcher", "tlauncher")
        self.rodar(*args)
        self.assertTrue((raiz / "versions/Galaxico-26.3/mods/galaxico-1.jar").exists())
        outra = self.home / "Instância manual"
        outra.mkdir()
        arq = outra / "versions/Galaxico-26.3/Galaxico-26.3.json"
        gx.gravar(arq, {"pessoal": True})
        self.assertIn("Versão pessoal", self.rodar(*args, "--minecraft", str(outra), falha=True))
        self.assertEqual(gx.ler(arq), {"pessoal": True})

    def test_oficial_flatpak(self):
        raiz = self.home / ".var/app/com.mojang.Minecraft/.minecraft"
        versao = "fabric-loader-0.19.5-26.3"
        gx.gravar(raiz / "versions" / versao / (versao + ".json"), {"id": versao})
        arquivo = raiz / "launcher_profiles.json"
        gx.gravar(arquivo, {"profiles": {"pessoal": {"name": "Meu jogo"}}})
        self.rodar("--sincronizar", "--launcher", "oficial-flatpak")
        perfis = gx.ler(arquivo)["profiles"]
        self.assertEqual(perfis["pessoal"]["name"], "Meu jogo")
        self.assertEqual(perfis["galaxico"]["lastVersionId"], versao)
        self.assertEqual(perfis["galaxico"]["gameDir"], str(self.home / ".minecraft/galaxico"))
        self.assertTrue((raiz / "galaxico/mods/galaxico-1.jar").is_file())

    def test_prism_flatpak_e_mrpack(self):
        raiz = self.home / ".var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher"
        raiz.mkdir(parents=True)
        self.rodar("--sincronizar", "--launcher", "prism-flatpak")
        self.assertTrue((raiz / "instances/Galaxico/instance.cfg").is_file())
        self.rodar("--sincronizar", "--launcher", "arquivo")
        self.assertEqual((self.dados / "galaxico/Galaxico.mrpack").read_bytes(), b"teste")

    def test_jogar_e_offline(self):
        destino = gx.Alvo("prism-flatpak", "Prism", self.prism,
                          ["flatpak", "run", "org.prismlauncher.PrismLauncher"])
        gx.gravar(self.dados / "manifesto-prism-flatpak.json", self.man)
        gx.gravar(self.arq, self.man)
        config = {"manifesto": "https://example.invalid", "texturas": []}
        with patch.object(gx, "BASE", self.dados), patch.object(gx, "PACOTE", self.app), \
                patch.object(gx.subprocess, "Popen") as abrir:
            gx.sincronizar(config, destino, self.arq, True)
            abrir.assert_called_once_with(destino.comando + ["--launch", "Galaxico"])
            with patch.object(gx, "abrir_url", side_effect=OSError):
                self.assertIn("offline", gx.sincronizar(config, destino, None, False))

    def test_atualizar_instalado(self):
        instalado = self.home / self.app.name
        instalado.write_bytes(b"anterior")
        dados = dict(versao=build.ler_pacote()["launcherLinux"], url=self.app.as_uri(), sha512=gx.hash_arquivo(self.app))
        gx.gravar(self.arq, dados)
        with patch.multiple(gx, INSTALADO=instalado, PACOTE=instalado, BASE=self.home), \
                patch.object(gx, "abrir_url", side_effect=lambda url, *args:
                             (self.arq if url.endswith("linux.json") else self.app).open("rb")), \
                patch.object(gx.os, "execv") as reinicio:
            gx.atualizar_launcher(dict(manifesto="https://example.invalid/manifest.json", versao="0.1.0"), print)
            reinicio.assert_called_once()
        self.assertEqual(instalado.read_bytes(), self.app.read_bytes())

    @unittest.skipUnless(sys.platform.startswith("linux") and os.environ.get("DISPLAY"), "requer tela Linux")
    def test_janela(self):
        import tkinter as tk
        import janela
        with zipfile.ZipFile(self.app) as z:
            config = json.loads(z.read("config.json"))
        def conferir(app):
            app.update()
            self.assertGreater(app.winfo_width(), 500)
            self.assertEqual(app.title(), "Galáxico Launcher")
            app.destroy()
        with patch.object(gx, "PACOTE", self.app), patch.object(tk.Tk, "mainloop", conferir):
            janela.janela(tk, config, gx.detectar(), "arquivo", None)


if __name__ == "__main__":
    unittest.main()
