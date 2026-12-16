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
