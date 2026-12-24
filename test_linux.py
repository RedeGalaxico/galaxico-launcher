"""Exercita o pacote Linux pronto em perfis temporários, sem rede nem Minecraft."""
import json
import hashlib
import io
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
        self.assertEqual(perfil["arguments"]["jvm"], ["-XX:+UnlockDiagnosticVMOptions", "-Xms2048M", "-Xmx6144M",
                         "-Dfabric.modsFolder=" + str(jogo / "mods")])
        self.assertEqual({p.name for p in (jogo / "mods").iterdir()}, {m["arquivo"] for m in self.man["mods"]})
        self.assertEqual(props.read_bytes(), dados)
        self.assertEqual(list((raiz / "mods").iterdir()), [pessoal])
        self.assertFalse((raiz / "launcher_profiles.json").exists())
        self.assertFalse((self.home / ".minecraft").exists())
        gx.gravar(self.dados / "galaxico/manifesto-tlauncher.json", self.man)
        gx.gravar(raiz / "logs/latest.log", b"private\n[GX_CACHE] Pilha local conferida 10\n\t- galaxico 1\n\t- fabric-api 1\n")
        saida = self.rodar("--diagnostico-tlauncher")
        self.assertEqual(saida.count("listado pelo Fabric"), 2)
        self.assertEqual(saida.count("sem confirmação"), 2)
        self.assertNotIn("private", saida)
        self.assertIn("Texturas conferidas pelo mod: 10", saida)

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

    def test_verificar_atualizacao_no_portatil_e_arch(self):
        log = []
        with patch.multiple(gx, PACOTE=self.app, INSTALADO=self.home / "instalado.pyz"), \
                patch.object(gx, "abrir_url", side_effect=lambda *args: io.StringIO('{"versao":"9.9.9"}')) as abrir:
            config = {"manifesto": "https://example.invalid/manifest.json", "versao": "1.2.3"}
            gx.atualizar_launcher(config, log.append)
            abrir.assert_not_called()
            gx.atualizar_launcher(config, log.append, manual=True)
            self.assertIn("Baixe a nova versão portátil.", log[-1])
            with patch.object(gx, "SISTEMA", True):
                gx.atualizar_launcher(config, log.append, manual=True)
            self.assertIn("pacman", log[-1])

    def test_gui_tres_escala(self):
        jogo = self.home / "gui"
        jogo.mkdir()
        arquivo = jogo / "options.txt"
        gx.garantir_escala_gui(jogo)
        self.assertEqual(arquivo.read_bytes(), b"guiScale:3\n")
        original = b'\xef\xbb\xbfguiScale:0\r\nlang:pt_br\r\nresourcePacks:["pessoal.zip"]\r\n'
        arquivo.write_bytes(original)
        alvo = gx.Alvo("prism", "Prism", self.prism, [])
        inst = gx.Instalacao(alvo, jogo, self.man, False, [], "", True)
        inst.abrir()
        self.assertEqual(arquivo.read_bytes(), original.replace(b"guiScale:0", b"guiScale:3"))
        antes = arquivo.stat().st_mtime_ns
        inst.abrir()
        self.assertEqual(arquivo.stat().st_mtime_ns, antes)

    def test_memoria_escolhida(self):
        jogo = self.home / "perfil"
        padrao = "-Xms256M -Xmx7G -XX:+UseG1GC"
        self.assertEqual(gx.memoria_perfil(jogo, padrao), padrao)
        gx.salvar_qualidade(jogo, {"naves": "baixa"}, memoria_mb=4096)
        self.assertEqual(gx.ler_memoria(jogo), 4096)
        argumentos = gx.memoria_perfil(jogo, padrao, padrao + " -Dteste=1")
        self.assertEqual(gx.memoria(argumentos, "Xms", 0), 256)
        self.assertEqual(gx.memoria(argumentos, "Xmx", 0), 4096)
        self.assertIn("-Dteste=1", argumentos)
        self.assertEqual(argumentos.count("-Xmx"), 1)
        self.assertEqual(gx.memoria_perfil(jogo, padrao, argumentos), argumentos)
        gx.salvar_qualidade(jogo, {"naves": "baixa"}, memoria_mb=gx.MEMORIA_PADRAO)
        self.assertEqual(gx.ler_memoria(jogo), 0)
        antigo = "-Xms2G -Xmx6G -XX:+UseG1GC -Dgalaxico.memoria=5g -Dteste=1"
        restaurado = gx.memoria_perfil(jogo, padrao, antigo)
        self.assertEqual(gx.memoria(restaurado, "Xms", 0), 256)
        self.assertEqual(gx.memoria(restaurado, "Xmx", 0), 7168)
        self.assertNotIn("-Dgalaxico.memoria", restaurado)
        self.assertIn("-Dteste=1", restaurado)
        gx.gravar(gx.arquivo_qualidade(jogo), b"naves=baixa\nmemoria.perfil=5g\n")
        self.assertEqual(gx.ler_memoria(jogo), 5120)
        self.assertEqual(gx.ler_qualidade(jogo)["naves"], "baixa")

    def test_qualidade_naves(self):
        self.assertEqual(gx.ler_qualidade(self.home), {"naves": "alta"})
        arquivo = gx.arquivo_qualidade(self.home)
        gx.gravar(arquivo, b"itens=alta\nnaves=erro\n")
        self.assertEqual(gx.ler_qualidade(self.home), {"naves": "alta"})
        for nivel in ("alta", "media", "baixa"):
            opcoes = {"naves": nivel, "naves.agulha": "media", "naves.vagalume": "baixa"}
            gx.salvar_qualidade(self.home, opcoes)
            self.assertEqual(gx.ler_qualidade(self.home), opcoes)
        gx.salvar_qualidade(self.home, {"naves": "alta", "naves.agulha": ""})
        self.assertEqual(arquivo.read_text(), "itens=alta\nnaves=alta\n")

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

    def test_variantes(self):
        self.preparar_fabric()
        raiz = self.home / "Minecraft"
        raiz.mkdir()
        for alvo in ("sklauncher", "hmcl", "legacy"):
            self.assertIn("Galaxico-26.3", self.rodar("--sincronizar", "--launcher", alvo, "--minecraft", str(raiz)))
        for alvo, nome in (("fjord", "FjordLauncher"), ("polymc", "PolyMC"), ("pollymc", "PollyMC")):
            pasta = self.dados / nome
            gx.gravar(pasta / (nome.lower() + ".cfg"), b"InstanceDir=Jogos")
            self.rodar("--sincronizar", "--launcher", alvo)
            self.assertTrue((pasta / "Jogos/Galaxico/minecraft/mods/galaxico-1.jar").is_file())
        (self.home / ".config/gdlauncher_carbon").mkdir(parents=True)
        self.assertIn("Galaxico.mrpack", self.rodar("--sincronizar", "--launcher", "gdlauncher"))

    def test_texturas_primeira_vez_e_reparo(self):
        raiz = self.home / "Meus jogos/Minecraft"
        destino = raiz / "versions/Galaxico-26.3"
        alvo = gx.Alvo("tlauncher", "TLauncher", raiz, [])
        dados = [b"do jogo", b"da rede", b"terceira"]
        partes = [(hashlib.sha1(b).hexdigest(), hashlib.sha512(b).hexdigest(), len(b)) for b in dados]
        config = {"texturas": partes}
        logs, etapas = [], []
        def conferir(online=True):
            return gx.texturas(destino, alvo, config, logs.append, lambda s, p: etapas.append(p), online)
        cache = raiz / "downloads/id" / partes[0][0]
        gx.gravar(cache, dados[0])
        with patch.object(gx, "abrir_textura", side_effect=[io.BytesIO(dados[1]), OSError("interrompido"), OSError("de novo")]) as get, \
                patch.object(gx.time, "sleep"):
            self.assertFalse(conferir())
            self.assertEqual(get.call_count, 3)
            self.assertIn("incompleta", logs[-1])
            self.assertIn("2/3", logs[-2])
        with patch.object(gx, "abrir_textura", return_value=io.BytesIO(dados[2])) as get:
            self.assertTrue(conferir())
            get.assert_called_once_with(partes[2][0])
        self.assertEqual(etapas[-1], 1)
        for raiz_jogo in (raiz, destino):
            for (k, _, _), valor in zip(partes, dados):
                self.assertEqual((raiz_jogo / "launcher/packs" / (k + ".zip")).read_bytes(), valor)
        ultimo = partes[-1][0] + ".zip"
        with patch.object(gx, "abrir_textura") as get:
            self.assertTrue(conferir())
            (destino / "launcher/packs" / ultimo).unlink()
            self.assertTrue(conferir(False))
            for pasta in (raiz, destino):
                (pasta / "launcher/packs" / ultimo).unlink()
            self.assertFalse(conferir(False))
            get.assert_not_called()
        self.assertEqual(cache.read_bytes(), dados[0])

    def test_texturas_falha_preserva_destino(self):
        alvo = gx.Alvo("prism", "Prism", self.prism, [])
        parte = ("a" * 40, hashlib.sha512(b"bom").hexdigest(), 3)
        arq = self.prism / "launcher/packs" / (parte[0] + ".zip")
        gx.gravar(arq, b"anterior")
        for dados in (b"ruim", b"mal", b"x"):
            with patch.object(gx, "abrir_textura", return_value=io.BytesIO(dados)) as get, \
                    patch.object(gx.time, "sleep"):
                self.assertFalse(gx.texturas(self.prism, alvo, {"texturas": [parte]},
                                             lambda s: None, lambda s, p: None, True))
                # Download cortado repete uma vez. Conteúdo diferente, não.
                self.assertEqual(get.call_count, 2 if len(dados) < 3 else 1)
                self.assertEqual(arq.read_bytes(), b"anterior")

    def test_texturas_queda_repete_e_nao_para_as_outras(self):
        alvo = gx.Alvo("prism", "Prism", self.prism, [])
        dados = (b"um", b"dois")
        partes = [(c * 40, hashlib.sha512(d).hexdigest(), len(d)) for c, d in zip("ab", dados)]
        recusa = gx.urllib.error.HTTPError("u", 429, "cota", None, None)

        def conferir(respostas):
            with patch.object(gx, "abrir_textura", side_effect=respostas) as get, patch.object(gx.time, "sleep"):
                return gx.texturas(self.prism, alvo, {"texturas": partes}, lambda s: None, lambda s, p: None, True), get.call_count
        self.assertEqual(conferir([recusa, io.BytesIO(dados[1])]), (False, 2))
        self.assertEqual(conferir([OSError("queda"), io.BytesIO(dados[0])]), (True, 2))

    def test_texturas_rota_e_modo_local(self):
        chave = "b" * 40
        with patch.object(gx.urllib.request, "build_opener") as abrir:
            gx.abrir_textura(chave)
            pedido = abrir.return_value.open.call_args.args[0]
            self.assertEqual(pedido.full_url, "https://packs.redegalaxico.com.br/packs/" + chave + ".zip")
            self.assertEqual(pedido.get_method(), "GET")
            self.assertIsInstance(abrir.call_args.args[0], gx.SemRedirecionar)
        gx.gravar(self.arq, self.man)
        cfg = {"texturas": [(chave, "c" * 128, 20)]}
        with patch.multiple(gx, PACOTE=self.app, BASE=self.dados / "galaxico"), \
                patch.object(gx, "abrir_textura") as get:
            perfil = gx.Alvo("prism", "Prism", self.prism, [])
            inst = gx.preparar(cfg, perfil, self.arq, lambda s: None)
            self.assertFalse(inst.texturas_prontas)
            get.assert_not_called()

    def test_texturas_nao_segue_link(self):
        raiz = self.home / "jogo"
        raiz.mkdir()
        try:
            (raiz / "launcher").symlink_to(self.prism, target_is_directory=True)
        except OSError:
            # Windows sem privilégio para criar links.
            verificar = Path.is_symlink
            falso_link = patch.object(Path, "is_symlink", lambda p: p == raiz / "launcher" or verificar(p))
            falso_link.start()
            self.addCleanup(falso_link.stop)
        alvo = gx.Alvo("hmcl", "HMCL", raiz, [])
        with patch.object(gx, "abrir_textura") as get:
            self.assertFalse(gx.texturas(self.home / "perfil", alvo, {"texturas": [("a"*40, "b"*128, 8)]},
                                         lambda s: None, lambda s, p: None, True))
            self.assertFalse((self.prism / "packs").exists())
            get.assert_not_called()

    def test_curseforge(self):
        self.preparar_fabric()
        raiz = self.home / "Documents/curseforge/minecraft/Instances"
        raiz.mkdir(parents=True)
        self.assertIn("curseforge · CurseForge", self.rodar("--listar"))
        args = ("--sincronizar", "--launcher", "curseforge")
        jogo = raiz / "Galáxico"
        self.item["sha512"] = "0" * 128
        self.assertIn("SHA-512", self.rodar(*args, falha=True))
        self.item["sha512"] = gx.hash_arquivo(self.jar)
        self.rodar(*args)
        perfil = gx.ler(jogo / "minecraftinstance.json")
        self.assertEqual(perfil["allocatedMemory"], 6144)
        self.assertEqual(perfil["baseModLoader"]["name"], "fabric-0.19.5-26.3")
        self.assertEqual(json.loads(perfil["baseModLoader"]["versionJson"])["inheritsFrom"], "26.3")
        self.assertEqual(len(list((jogo / "mods").glob("*.jar"))), 4)
        self.rodar(*args)
        self.assertEqual(perfil, gx.ler(jogo / "minecraftinstance.json"))
        (jogo / "launcher/galaxico-mods.json").unlink()
        self.assertIn("já existente", self.rodar(*args, falha=True))

    @unittest.skipUnless(os.environ.get("DISPLAY") or os.environ.get("TESTAR_TK"), "requer tela")
    def test_janela(self):
        import time
        import tkinter as tk
        import janela
        self.preparar_fabric()
        self.man["pacote"] = "1+26.3"
        gx.gravar(self.arq, self.man)
        alvos = {"curseforge": gx.Alvo("curseforge", "CurseForge", self.home / "curseforge", ["curseforge"]),
                 "prism": gx.Alvo("prism", "Prism Launcher", self.prism, ["prismlauncher"])}
        app = tk.Tk()
        self.addCleanup(app.destroy)
        with patch.multiple(gx, BASE=self.dados / "galaxico", PACOTE=self.app), \
                patch.object(gx.subprocess, "Popen") as abrir:
            tela = janela.Janela(app, {"texturas": []}, alvos, "curseforge", self.arq)
            def aguardar():
                limite = time.monotonic() + 8
                while tela.ocupado and time.monotonic() < limite:
                    app.update()
                    time.sleep(0.01)
                app.update()
                self.assertFalse(tela.ocupado)
            def clicar(botao):
                botao.event_generate("<ButtonPress-1>", x=10, y=10)
                botao.event_generate("<ButtonRelease-1>", x=10, y=10)
                botao.event_generate("<Leave>")
            self.assertFalse(tela.jogar.ativo)
            aguardar()
            self.assertEqual(app.title(), "Galáxico")
            self.assertEqual((app.winfo_width(), app.winfo_height()), (tela.s(560), tela.s(482)))
            self.assertEqual(len(tela.blocos), 40)
            self.assertTrue(tela.jogar.ativo, tela.registro.get("1.0", "end"))
            self.assertIn("Fabric 0.19.5", tela.tela.itemcget(tela.sub, "text"))
            self.assertTrue(tela.qualidade.ativo)
            clicar(tela.qualidade)
            app.update()
            menu, = [w for w in app.winfo_children() if isinstance(w, tk.Toplevel)]
            campos = [w for w in menu.winfo_children() if w.winfo_class() == "TCombobox"]
            ordem = ("naves", "armaduras", "itens", "mobs", "npcs", "hud")
            impacto_fonte = json.loads((build.ROOT / "recursos/impacto.json").read_bytes())
            niveis = {item["id"]: item["niveis"] for item in impacto_fonte["texturas"]}
            opcoes = {
                grupo: tuple(f"{rotulo} · {nivel['bytes'] / 2**20:,.0f} MiB".replace(",", ".")
                             for rotulo, nivel in zip(("Alta", "Média", "Baixa"),
                                                     niveis["texturas." + grupo], strict=True))
                for grupo in ordem
            }
            self.assertEqual([c.get() for c in campos],
                             ["Alta · 40,4 MiB", "Seguir Naves", "Seguir Naves",
                              *(opcoes[grupo][0] for grupo in ordem),
                              "GPU automática", "7 GB · padrão"])
            for grupo, campo in zip(ordem, campos[3:9], strict=True):
                self.assertEqual(tuple(campo["values"]), opcoes[grupo], grupo)
            self.assertEqual([v.split(" · ")[0] for v in campos[-1]["values"][:6]], [f"{n} GB" for n in range(2, 8)])
            self.assertEqual(tuple(campos[1]["values"]),
                             ("Seguir Naves", "Alta · 10,2 MiB", "Média · 6,1 MiB", "Baixa · 3,1 MiB"))
            for campo in (tela.seletor, *campos):
                self.assertEqual(str(campo["style"]), "Galaxico.TCombobox")
                self.assertTrue(campo.instate(["readonly"]))
                self.assertGreaterEqual(campo.winfo_height(), tela.s(24))
            # A lista é outra janela Tk. Sua paleta precisa ser verificada separadamente.
            campo = campos[0]
            campo.tk.call("ttk::combobox::Post", str(campo))
            app.update()
            lista = str(campo) + ".popdown.f.l"
            for op, cor in (("background", janela.PLACA), ("foreground", janela.MARFIM),
                            ("selectbackground", janela.VERDE), ("selectforeground", janela.MENTA)):
                self.assertEqual(str(campo.tk.call(lista, "cget", "-" + op)), cor)
            campo.tk.call("ttk::combobox::Unpost", str(campo))
            app.update()
            self.assertTrue(menu.winfo_exists())
            campos[0].current(1)
            campos[1].current(3)
            campos[3].current(2)
            campos[4].current(1)
            campos[5].current(0)
            campos[6].current(1)
            campos[7].current(2)
            campos[8].current(1)
            campos[-2].current(1)
            campos[-1].current(1)
            ver, = [w for w in menu.winfo_children() if w.winfo_class() == "TButton" and w["text"] == "Ver impacto"]
            ver.invoke()
            app.update()
            impacto, = [w for w in menu.winfo_children() if isinstance(w, tk.Toplevel)]
            linhas = [[w["text"] for w in quadro.winfo_children()] for quadro in impacto.winfo_children()
                      if isinstance(quadro, tk.Frame)]
            self.assertEqual(len(linhas), 2)
            self.assertIn("Economia máx.", linhas[0])
            self.assertEqual([linhas[0][i] for i in (7, 12, 17, 22, 27, 32)],
                             ["Itens", "Naves", "Mobs", "Armaduras", "NPCs", "HUDs"])
            self.assertIn("Vaga-Lume", linhas[1])
            self.assertIn("143.960 · 8,1 MiB", linhas[1])
            voltar, = [w for w in impacto.winfo_children() if w.winfo_class() == "TButton"]
            voltar.invoke()
            self.assertFalse(impacto.winfo_exists())
            self.assertEqual(menu.grab_current(), menu)
            salvar, = [w for w in menu.winfo_children() if w.winfo_class() == "TButton" and w["text"] == "Salvar"]
            salvar.invoke()
            aguardar()
            self.assertEqual(gx.ler_qualidade(tela.inst.pasta), {"naves": "media", "naves.agulha": "baixa",
                             "texturas.naves": "baixa", "texturas.armaduras": "media", "texturas.itens": "alta",
                             "texturas.mobs": "media", "texturas.npcs": "baixa", "texturas.hud": "media"})
            self.assertEqual(gx.ler_renderizacao(tela.inst.pasta), "compativel")
            self.assertEqual(gx.ler_memoria(tela.inst.pasta), 3072)
            self.assertEqual(gx.ler(tela.inst.pasta / "minecraftinstance.json")["allocatedMemory"], 3072)
            self.assertIn("guiScale:3", (tela.inst.pasta / "options.txt").read_text(encoding="utf-8").splitlines())
            clicar(tela.verificar)
            self.assertTrue(tela.ocupado)
            clicar(tela.jogar)
            aguardar()
            abrir.assert_not_called()
            clicar(tela.pasta)
            abrir.assert_called_once_with(["xdg-open", str(self.home / "curseforge/Instances/Galáxico")])
            clicar(tela.jogar)
            abrir.assert_called_with(["curseforge"])
            self.assertEqual(tela.tela.itemcget(tela.status, "text"), "Abrindo: CurseForge")
            self.assertIn("clique em Jogar", tela.registro.get("1.0", "end"))
            if os.environ.get("PREVIA_LINUX"):
                from PIL import ImageGrab
                app.update()
                x, y = app.winfo_rootx(), app.winfo_rooty()
                ImageGrab.grab((x, y, x+app.winfo_width(), y+app.winfo_height())).save("dist/janela-linux.png")
            self.arq.write_bytes(b"{}")
            clicar(tela.verificar)
            aguardar()
            self.assertFalse(tela.jogar.ativo)
            self.assertTrue(tela.verificar.ativo)
            self.assertIn("ERRO", tela.registro.get("1.0", "end"))
            gx.gravar(self.arq, self.man)
            tela.seletor.current(1)
            tela.seletor.event_generate("<<ComboboxSelected>>")
            aguardar()
            self.assertEqual(tela.inst.alvo.id, "prism")
            app.focus_force()
            app.update()
            app.event_generate("<Return>")
            abrir.assert_called_with(["prismlauncher", "--launch", "Galaxico"])
            self.assertFalse(tela.jogar.ativo)


if __name__ == "__main__":
    unittest.main()
