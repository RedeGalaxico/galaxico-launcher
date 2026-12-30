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

    def test_servidor_na_lista(self):
        novo = gx.incluir_servidor(b"", "Galáxico", "redegalaxico.com.br")
        self.assertEqual(novo, bytes([10, 0, 0, 9, 0, 7]) + b"servers" + bytes([10, 0, 0, 0, 1])
                         + b"\x08\0\x04name\0\x09" + "Galáxico".encode() + b"\x08\0\x02ip\0\x13redegalaxico.com.br"
                         + b"\x01\0\x0eacceptTextures\x01\0\0")
        self.assertIsNone(gx.incluir_servidor(novo, "Galáxico", "RedeGalaxico.com.br"))
        # Lista de outro servidor, com ícone, campo aninhado e um campo a mais na raiz.
        outro = (b"\x08\0\x02ip\0\x0boutro.teste" + b"\x08\0\x04icon\0\x03abc" + b"\x0a\0\x01x\x0b\0\x01y\0\0\0\x01abcd\0\0")
        extra = b"\x04\0\x01z12345678"
        antes = b"\x0a\0\0" + extra + b"\x09\0\x07servers\x0a\0\0\0\x01" + outro + extra + b"\0"
        depois = gx.incluir_servidor(antes, "Galáxico", "redegalaxico.com.br")
        self.assertTrue(depois.endswith(outro + extra + b"\0"))
        self.assertIn(b"servers\x0a\0\0\0\x02\x08\0\x04name", depois)
        self.assertIsNone(gx.incluir_servidor(depois, "Galáxico", "redegalaxico.com.br"))
        vazia = b"\x0a\0\0\x09\0\x07servers\0\0\0\0\0\0"
        self.assertEqual(gx.incluir_servidor(vazia, "Galáxico", "redegalaxico.com.br"), novo)
        for ruim in (b"\x1f\x8b123", antes[:-1], antes[:40], b"\x0a\0\0\x63\0\0"):
            with self.assertRaises(ValueError):
                gx.incluir_servidor(ruim, "Galáxico", "redegalaxico.com.br")
        jogo = self.home / "lista"
        gx.gravar(jogo / "servers.dat", antes[:40])
        log = []
        gx.garantir_servidor(jogo, {"nome": "Galáxico", "endereco": "redegalaxico.com.br"}, log.append)
        self.assertEqual((jogo / "servers.dat").read_bytes(), antes[:40])
        self.assertIn("redegalaxico.com.br", log[-1])

    def test_servidor_na_instalacao(self):
        self.man["servidor"] = {"nome": "Galáxico", "endereco": "redegalaxico.com.br"}
        self.rodar("--sincronizar", "--launcher", "prism")
        self.assertIn(b"redegalaxico.com.br", next(self.prism.rglob("servers.dat")).read_bytes())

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

    def test_niveis_gravam_o_arquivo(self):
        esperado = {"alta": "alta alta alta alta alta alta alta", "media": "alta alta media media alta alta media",
                    "baixa": "baixa baixa baixa baixa baixa baixa baixa"}
        ordem = ("naves", "texturas.naves", "texturas.armaduras", "texturas.itens", "texturas.mobs", "texturas.npcs", "texturas.hud")
        with patch.multiple(gx, PACOTE=self.app, BASE=self.dados / "galaxico"):
            for nivel, gb in (("alta", 7), ("media", 6), ("baixa", 5)):
                gx.gravar(gx.arquivo_qualidade(self.home), b"naves.agulha=baixa\nrenderizacao=compativel\nchave.nova=1\n")
                gx.aplicar_nivel(self.home, nivel, 16)
                d = gx.ler_opcoes(self.home)
                self.assertEqual(" ".join(d[k] for k in ordem), esperado[nivel])
                self.assertNotIn("naves.agulha", d)
                self.assertEqual((d["renderizacao"], d["chave.nova"]), ("compativel", "1"))
                self.assertEqual(gx.nivel_atual(gx.ler_qualidade(self.home)), nivel)
                self.assertEqual((gx.ler_memoria(self.home) or gx.MEMORIA_PADRAO), gb * 1024)
            # A memória escolhida à mão fica, a menos que seja pouca para o nível.
            for antes, depois in ((10240, 10240), (4096, 6144)):
                gx.gravar(gx.arquivo_qualidade(self.home), f"memoria.mb={antes}\n".encode())
                gx.aplicar_nivel(self.home, "media", 32)
                self.assertEqual(gx.ler_memoria(self.home), depois)
            gx.aplicar_nivel(self.home, "baixa", 32)
            self.assertEqual(gx.ler_memoria(self.home), 5120)

    def test_personalizada_recomendacao_e_memoria(self):
        self.assertEqual(gx.nivel_atual({}), "alta")
        self.assertEqual(gx.nivel_atual({"texturas.hud": "media"}), "personalizada")
        self.assertEqual(gx.nivel_atual({"naves": "alta", "naves.vagalume": "baixa"}), "personalizada")
        self.assertEqual(gx.nivel_atual({"naves": "alta", "naves.vagalume": "alta"}), "alta")
        for ram, video, nivel in ((32, 8192, "alta"), (16, 4095, "alta"), (16, 0, "alta"), (16, 128, "media"), (12, 8192, "media"),
                                  (32, 2048, "media"), (0, 0, "media"), (8, 8192, "baixa"), (12, 512, "baixa")):
            self.assertEqual(gx.recomendar(ram, video), nivel, (ram, video))
        self.assertEqual([gx.memoria_automatica(n, r) for n, r in ((7, 8), (5, 4), (7, 16), (6, 0))], [5120, 4096, 7168, 6144])

    def test_niveis_iguais_no_windows(self):
        fonte = (build.ROOT / "src/Niveis.cs").read_text("utf8")
        for texto in (*gx.DESCRICAO.values(), *gx.REQUISITO.values(), *gx.PESAM_MUITO):
            self.assertIn(f'"{texto}"', fonte)

    def test_escolha_geral_chega_na_instalacao_nova(self):
        with patch.multiple(gx, PACOTE=self.app, BASE=self.dados / "galaxico"):
            alvo = gx.Alvo("prism", "Prism", self.prism, [])
            self.assertIsNone(gx.pasta_jogo(alvo))
            gx.aplicar_nivel(gx.BASE, "baixa", 16)
            gx.gravar(self.arq, self.man)
            inst = gx.preparar({"texturas": []}, alvo, self.arq, lambda s: None)
            self.assertEqual(gx.pasta_jogo(alvo), inst.pasta)
            self.assertEqual(gx.arquivo_qualidade(inst.pasta).read_bytes(), gx.arquivo_qualidade(gx.BASE).read_bytes())
            self.assertIn("MaxMemAlloc=5120", (inst.pasta.parent / "instance.cfg").read_text("utf8"))
            # A instalação que já tem a própria escolha fica como está.
            gx.salvar_qualidade(inst.pasta, {"naves": "alta", "texturas.hud": "media"})
            antes = gx.arquivo_qualidade(inst.pasta).read_bytes()
            etapas = []
            gx.preparar({"texturas": []}, alvo, self.arq, lambda s: None, lambda s, p: etapas.append(p))
            self.assertEqual(gx.arquivo_qualidade(inst.pasta).read_bytes(), antes)
            andamento = [p for p in etapas if p >= 0]
            self.assertEqual(andamento, sorted(andamento))
            gx.gravar_preferencia("qualidadePerguntada", "sim")
            gx.gravar_preferencia("alvo", "prism")
            self.assertEqual(gx.ler_preferencias(), {"qualidadePerguntada": "sim", "alvo": "prism"})

    def test_erros_explicados(self):
        self.assertIn("Sem conexão", gx.explicar(gx.urllib.error.URLError("getaddrinfo failed")))
        self.assertIn("429", gx.explicar(gx.urllib.error.HTTPError("u", 429, "cota", None, None)))
        self.assertIn("permissões", gx.explicar(PermissionError(13, "x")))
        self.assertIn("cheio", gx.explicar(OSError(gx.errno.ENOSPC, "x")))
        self.assertIn("inesperado", gx.explicar(KeyError("formato")))

    def abrir_janela(self, alvos, escolha="prism"):
        import time
        import tkinter as tk
        import janela
        if not alvos:
            alvos = {"prism": gx.Alvo("prism", "Prism Launcher", self.prism, ["prismlauncher"])}
        app = tk.Tk()
        tela = janela.Janela(app, {"texturas": [], "versao": "1"}, alvos, escolha, self.arq)

        def aguardar():
            limite = time.monotonic() + 8
            while tela.ocupado and time.monotonic() < limite:
                app.update()
                time.sleep(0.01)
            app.update()
            self.assertFalse(tela.ocupado)
        app.update()
        return app, tela, aguardar

    @unittest.skipUnless(os.environ.get("DISPLAY") or os.environ.get("TESTAR_TK"), "requer tela")
    def test_primeira_abertura(self):
        gx.gravar(self.arq, self.man)
        with patch.multiple(gx, BASE=self.dados / "galaxico", PACOTE=self.app), patch.object(gx, "ram_do_pc", return_value=8):
            # Fechar sem escolher não grava nada, e a pergunta volta.
            app, tela, aguardar = self.abrir_janela(None)
            self.assertTrue(tela.pergunta and not tela.ja_jogava and not tela.ocupado)
            self.assertEqual(tela.escolhido, "baixa")
            tela.fechar()
            self.assertFalse(gx.BASE.exists())
            app, tela, aguardar = self.abrir_janela(None)
            tela.cartoes[1].invocar()
            tela.continuar.invocar()
            aguardar()
            self.assertEqual(tela.nivel, "media")
            self.assertEqual(gx.nivel_atual(gx.ler_qualidade(tela.inst.pasta)), "media")
            tela.fechar()
            app, tela, aguardar = self.abrir_janela(None)
            self.assertIsNone(tela.pergunta)
            aguardar()
            tela.niveis[2].invocar()
            aguardar()
            self.assertEqual(gx.nivel_atual(gx.ler_qualidade(tela.inst.pasta)), "baixa")
            self.assertIn("Qualidade salva", tela.detalhe["text"])
            tela.fechar()

    @unittest.skipUnless(os.environ.get("DISPLAY") or os.environ.get("TESTAR_TK"), "requer tela")
    def test_jogador_antigo(self):
        gx.gravar(self.arq, self.man)
        with patch.multiple(gx, BASE=self.dados / "galaxico", PACOTE=self.app):
            alvo = gx.Alvo("prism", "Prism Launcher", self.prism, ["prismlauncher"])
            pasta = gx.preparar({"texturas": []}, alvo, self.arq, lambda s: None).pasta
            original = b"naves=alta\ntexturas.hud=media\nmemoria.mb=9216\n"
            for continuar in (False, True):
                gx.gravar(gx.BASE / "preferencias.json", {"alvo": "prism"})
                gx.gravar(gx.arquivo_qualidade(pasta), original)
                app, tela, aguardar = self.abrir_janela(None)
                self.assertTrue(tela.pergunta and tela.ja_jogava)
                self.assertEqual((tela.escolhido, len(tela.cartoes)), ("personalizada", 4))
                if continuar:
                    tela.continuar.invocar()
                    aguardar()
                tela.fechar()
                self.assertEqual(gx.arquivo_qualidade(pasta).read_bytes(), original)
                self.assertEqual(gx.ler_preferencias(), {"alvo": "prism", "qualidadePerguntada": "sim"})
            app, tela, aguardar = self.abrir_janela(None)
            self.assertIsNone(tela.pergunta)
            aguardar()
            self.assertIn("personalizada", tela.titulo_nivel["text"])
            import janela
            with patch.object(janela.messagebox, "askyesno", return_value=False) as pergunta:
                tela.niveis[2].invocar()
                pergunta.assert_called_once()
            self.assertEqual(gx.arquivo_qualidade(pasta).read_bytes(), original)
            tela.fechar()

    def test_shader(self):
        raiz = self.home / "mc"
        jogo = raiz / "versions/Galaxico-26.3"
        alvo = gx.Alvo("tlauncher", "TLauncher", raiz, [])

        def info(nome, dados):
            fonte = self.home / "fonte.zip"
            fonte.write_bytes(dados)
            return {"nome": "Teste", "arquivo": nome, "url": fonte.as_uri(), "sha512": gx.hash_arquivo(fonte),
                    "perfis": {"leve": {"SHADOW_QUALITY": "0"}}}

        def abrir(i):
            gx.aplicar_shader(jogo, alvo, i, True, False, lambda s: None, lambda s, p: None)

        def escolher(nivel):
            gx.salvar_qualidade(jogo, {"naves": "alta"}, shader=nivel)
        iris, packs = jogo / "config/iris.properties", jogo / "shaderpacks"
        gx.gravar(iris, b"shaderPack=pessoal.zip\ncolorSpace=SRGB\n")
        v1 = info("um.zip", b"abc")
        escolher("desligado")
        abrir(v1)
        self.assertIn("shaderPack=pessoal.zip", iris.read_text())
        self.assertFalse(packs.exists())
        escolher("leve")
        abrir(v1)
        for pasta in (jogo, raiz):
            texto = (pasta / "config/iris.properties").read_text()
            self.assertIn("shaderPack=um.zip", texto)
            self.assertIn("enableShaders=true", texto)
            self.assertEqual((pasta / "shaderpacks/um.zip.txt").read_text(), "SHADOW_QUALITY=0\n")
        self.assertIn("colorSpace=SRGB", iris.read_text())
        (packs / "um.zip.txt").write_bytes(b"SHADOW_QUALITY=3\n")
        abrir(v1)
        self.assertEqual((packs / "um.zip.txt").read_bytes(), b"SHADOW_QUALITY=3\n")
        (raiz / "config/iris.properties").write_bytes(b"shaderPack=pessoal.zip\n")
        v2 = info("dois.zip", b"def")
        abrir(v2)
        self.assertIn("shaderPack=dois.zip", iris.read_text())
        self.assertEqual((packs / "dois.zip.txt").read_bytes(), b"SHADOW_QUALITY=3\n")
        self.assertIn("shaderPack=pessoal.zip", (raiz / "config/iris.properties").read_text())
        escolher("desligado")
        abrir(v2)
        self.assertIn("enableShaders=false", iris.read_text())
        escolher("leve")
        abrir(info("../fora.zip", b"abc"))
        self.assertIn("enableShaders=false", iris.read_text())
        self.assertFalse((jogo / "fora.zip").exists())

    @unittest.skipUnless(os.environ.get("DISPLAY") or os.environ.get("TESTAR_TK"), "requer tela")
    def test_janela(self):
        import tkinter as tk
        import janela
        self.preparar_fabric()
        self.man["pacote"] = "1+26.3"
        gx.gravar(self.arq, self.man)
        alvos = {"curseforge": gx.Alvo("curseforge", "CurseForge", self.home / "curseforge", ["curseforge"]),
                 "prism": gx.Alvo("prism", "Prism Launcher", self.prism, ["prismlauncher"]),
                 "arquivo": gx.Alvo("arquivo", "Outro launcher", self.dados / "galaxico", [])}
        with patch.multiple(gx, BASE=self.dados / "galaxico", PACOTE=self.app), \
                patch.object(gx.subprocess, "Popen") as abrir:
            gx.gravar_preferencia("qualidadePerguntada", "sim")
            app, tela, aguardar = self.abrir_janela(alvos, "curseforge")
            self.addCleanup(app.destroy)

            def clicar(botao):
                botao.event_generate("<ButtonPress-1>", x=10, y=10)
                botao.event_generate("<ButtonRelease-1>", x=10, y=10)
                botao.event_generate("<Leave>")
            aguardar()
            self.assertEqual(app.title(), "Galáxico")
            self.assertEqual((app.winfo_width(), app.winfo_height()), (tela.s(560), tela.s(500)))
            self.assertEqual(len(tela.blocos), 40)
            self.assertTrue(tela.jogar.ativo, tela.linhas)
            self.assertEqual(tela.topo.itemcget(tela.sub, "text"), "Versão 1 · Minecraft 26.3")
            self.assertEqual(tela.status["text"], "Pronto para jogar")
            self.assertTrue(tela.niveis[0].ligada)
            if os.environ.get("PREVIA_LINUX"):
                from PIL import ImageGrab
                app.lift()
                app.update()
                x, y = app.winfo_rootx(), app.winfo_rooty()
                ImageGrab.grab((x, y, x+app.winfo_width(), y+app.winfo_height())).save("dist/janela-linux.png")
            clicar(tela.avancadas)
            app.update()
            menu = tela.dialogo_aberto
            for w in menu.winfo_children():
                if not isinstance(w, tk.Toplevel):
                    self.assertLessEqual(w.winfo_y() + w.winfo_height(), menu.winfo_height(), str(w))
                    self.assertLessEqual(w.winfo_x() + w.winfo_width(), menu.winfo_width(), str(w))
            campos = [w for w in menu.winfo_children() if w.winfo_class() == "TCombobox"]
            ordem = ("itens", "hud", "armaduras", "naves", "npcs", "mobs")
            impacto_fonte = json.loads((build.ROOT / "recursos/impacto.json").read_bytes())
            niveis = {item["id"]: item["niveis"] for item in impacto_fonte["texturas"]}
            opcoes = {
                grupo: tuple(f"{rotulo} · {nivel['bytes'] / 2**20:,.0f} MiB".replace(",", ".")
                             for rotulo, nivel in zip(("Alta", "Média", "Baixa"),
                                                     niveis["texturas." + grupo], strict=True))
                for grupo in ordem
            }
            self.assertEqual([c.get() for c in campos],
                             [*(opcoes[grupo][0] for grupo in ordem), "Alta · 40,4 MiB", "Igual às outras", "Igual às outras",
                              "Automática", "Automática", "Desligados"])
            for grupo, campo in zip(ordem, campos, strict=False):
                self.assertEqual(tuple(campo["values"]), opcoes[grupo], grupo)
            self.assertEqual([v.split(" · ")[0] for v in campos[-2]["values"][:7]], ["Automática", *(f"{n} GB" for n in range(2, 8))])
            for campo in (tela.seletor, *campos):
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
            for campo, valor in zip(campos, (0, 1, 1, 2, 2, 1, 1, 3, 0, 1, 2, 1), strict=True):
                campo.current(valor)
            menu.impacto.invocar()
            app.update()
            impacto = menu.impacto_aberto
            self.assertEqual([linha[0] for linha in impacto.tabelas["texturas"]],
                             ["Parte", "Itens", "Naves", "Criaturas", "Armaduras", "Moradores", "Telas e bancadas", "Total"])
            self.assertIn("143.960 · 8,1 MiB", impacto.tabelas["modelos"][2])
            impacto.voltar.invocar()
            self.assertFalse(impacto.winfo_exists())
            self.assertEqual(menu.grab_current(), menu)
            menu.salvar.invocar()
            aguardar()
            self.assertEqual(gx.ler_qualidade(tela.inst.pasta), {"naves": "media", "naves.agulha": "baixa",
                             "texturas.naves": "baixa", "texturas.armaduras": "media", "texturas.itens": "alta",
                             "texturas.mobs": "media", "texturas.npcs": "baixa", "texturas.hud": "media"})
            self.assertEqual(gx.ler_renderizacao(tela.inst.pasta), "compativel")
            self.assertEqual(gx.ler_memoria(tela.inst.pasta), 3072)
            self.assertEqual(gx.ler_shader(tela.inst.pasta), "leve")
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
            self.assertEqual(tela.status["text"], "Abrindo: CurseForge")
            clicar(tela.ver_registro)
            self.assertIn("clique em Jogar", tela.registro.get("1.0", "end"))
            tela.registro.winfo_toplevel().destroy()
            self.assertIsNone(tela.registro)
            self.arq.write_bytes(b"{}")
            clicar(tela.verificar)
            aguardar()
            self.assertEqual((tela.status["text"], tela.jogar.texto), ("Não deu certo", "TENTAR DE NOVO"))
            self.assertIn("ERRO", "\n".join(tela.linhas))
            gx.gravar(self.arq, self.man)
            clicar(tela.jogar)
            aguardar()
            self.assertEqual(tela.jogar.texto, "JOGAR")
            tela.seletor.current(2)
            tela.seletor.event_generate("<<ComboboxSelected>>")
            aguardar()
            self.assertFalse(tela.niveis[0].ativo or tela.avancadas.ativo)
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
