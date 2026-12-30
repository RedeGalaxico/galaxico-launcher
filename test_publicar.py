"""Testes do fluxo de release sem acesso à rede."""
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import publicar
import versionar


class Publicacao(unittest.TestCase):
    def setUp(self):
        (versionar.ROOT / "build").mkdir(exist_ok=True)
        pasta = tempfile.TemporaryDirectory(dir=versionar.ROOT / "build")
        self.addCleanup(pasta.cleanup)
        self.raiz = Path(pasta.name)
        self.pacote = dict(repositorio="teste/launcher", launcher="1", launcherLinux="1.0.0", minecraft="26.3",
                           fabricLoader="teste", nomeInstalacao="teste", javaArgs="", mods=[],
                           galaxico=str(self.raiz / "origem"))
        self.exe = self.raiz / "launcher.exe"
        self.exe.write_bytes(b"exe")
        self.linux = self.raiz / "linux.pyz"
        self.linux.write_bytes(b"linux")
        self.jar = self.raiz / "mod.jar"
        self.jar.write_bytes(b"mod")
        self.mod = ("2", self.jar)
        self.tag = "v2-mc26.3"
        self.sha = "a" * 40
        self.registro = self.raiz / "versao.json"
        self.registro.write_text(versionar.registro(self.pacote, self.tag, self.mod), "utf8")
        self.enterContext(patch.object(versionar, "REGISTRO", self.registro))
        self.enterContext(patch.object(publicar, "token_github", return_value="teste"))
        self.git = self.enterContext(patch.object(versionar, "git"))
        self.api = self.enterContext(patch.object(publicar, "pedir"))

    def test_perfis_do_shader(self):
        import io
        import zipfile
        buf = io.BytesIO()
        with zipfile.ZipFile(buf, "w") as z:
            z.writestr("shaders/shaders.properties", "    profile.LOW   = A=0 dist=96.0\r\n    profile.LOWER = A=9\r\n")
        self.assertEqual(publicar.perfis_shader(buf.getvalue(), {"leve": "LOW"}), {"leve": {"A": "0", "dist": "96.0"}})
        with self.assertRaises(SystemExit):
            publicar.perfis_shader(buf.getvalue(), {"alto": "HIGH"})

    def test_pendencias(self):
        self.git.side_effect = [self.sha, "main", " M publicar.py"]
        with self.assertRaisesRegex(SystemExit, "limpa"):
            versionar.validar(self.pacote, self.tag, self.mod)
        self.api.assert_not_called()

    def test_jar_ou_revisao_diferente(self):
        for tag, dados in [(self.tag + "-r1", b"mod"), (self.tag, b"outro")]:
            self.git.side_effect = [self.sha, "main", ""]
            self.jar.write_bytes(dados)
            with self.assertRaisesRegex(SystemExit, "preparar"):
                versionar.validar(self.pacote, tag, self.mod)

    def test_remoto_divergente_ou_tag_existente(self):
        for respostas in [[{"object": {"sha": "outro"}}], [{"object": {"sha": self.sha}}, {"tag": "existe"}]]:
            self.api.side_effect = respostas
            with self.assertRaises(SystemExit):
                publicar.conferir_destino("teste/launcher", self.tag, self.sha, "teste")

    def test_sincronizacao(self):
        origem = Path(self.pacote["galaxico"])
        copia = self.raiz / "copia"
        for p in (origem / "src", origem / "resources", copia / "src"):
            p.mkdir(parents=True)
        (origem / "build.py").touch()
        (origem / "src/X.java").touch()
        (origem / "resources/fabric.mod.json").write_text("{}")
        (copia / "src/Y.java").touch()
        self.git.side_effect = ["", "GalaxicoCliente/src/Y.java\0"]
        with patch.object(versionar, "COPIA", copia), patch.object(versionar, "conferir_jar"):
            versionar.preparar(self.pacote, self.tag, self.mod, False)
        self.assertEqual(set(versionar.arquivos(copia)), {"src/X.java", "resources/fabric.mod.json", "build.py"})

    def test_arch_rejeita_binario_diferente(self):
        import hashlib
        (self.raiz / "dist").mkdir()
        (self.raiz / "dist/arch.pkg.tar.zst").write_bytes(b"pacote")
        self.pacote["arch"] = dict(arquivo="arch.pkg.tar.zst", sha256=hashlib.sha256(b"pacote").hexdigest())
        with patch.object(publicar, "ROOT", self.raiz), patch.object(publicar.subprocess, "run") as tar:
            tar.return_value.stdout = b"antigo"
            with self.assertRaisesRegex(SystemExit, "difere"):
                publicar.arquivos_arch(self.pacote, self.linux)
            tar.return_value.stdout = self.linux.read_bytes()
            saida = publicar.arquivos_arch(self.pacote, self.linux)
            self.assertEqual(saida[1][0], "SHA256SUMS")
            self.assertIn(b"  arch.pkg.tar.zst", saida[1][1])

    def test_publicacao_fixa_commit(self):
        ref = {"object": {"sha": self.sha}}
        self.git.side_effect = [self.sha, ""]
        self.api.side_effect = [{}, None, ref, None, {"id": 1},
                                *[{"name": n} for n in ("mod.jar", "launcher.exe", "linux.pyz", "linux.json", "Galaxico.mrpack", "manifest.json")],
                                ref, None, {}, ref]
        publicar.publicar_github(self.pacote, self.tag, "2", "teste", self.mod, self.exe, self.linux, self.sha)
        corpo = self.api.call_args_list[4].args[2]
        self.assertEqual(corpo["target_commitish"], self.sha)
        self.assertIn("/commit/" + self.sha, corpo["body"])
        self.assertTrue(self.api.call_args.args[0].endswith("/git/ref/tags/" + self.tag))


if __name__ == "__main__":
    unittest.main()
