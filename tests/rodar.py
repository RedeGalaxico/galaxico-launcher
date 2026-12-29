"""Compila as fontes do launcher com os testes e roda tudo numa pasta temporária. Uso: python tests/rodar.py"""
import subprocess
import sys
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))
import build

if __name__ == "__main__":
    pacote = build.ler_pacote()
    rec = ROOT / "recursos"
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as d:
        config = Path(d) / "Config.cs"
        config.write_text(build.config_cs(pacote["repositorio"], pacote["launcher"]), "utf8")
        exe = Path(d) / "testes.exe"
        subprocess.run([str(build.CSC), "/nologo", "/target:exe", "/codepage:65001", f"/out:{exe}",
                        "/main:Galaxico.Launcher.TesteSeletores",
                        *[f"/resource:{rec / n},Galaxico.{n}" for n in ("icone.png", "cabecalho.png", "impacto.json")],
                        "/r:System.Web.Extensions.dll", "/r:System.Windows.Forms.dll", "/r:System.Drawing.dll",
                        *map(str, sorted((ROOT / "src").glob("*.cs"))), *map(str, sorted((ROOT / "tests").glob("*.cs"))),
                        str(config)], check=True)
        sys.exit(subprocess.run([str(exe)], cwd=d, timeout=180).returncode)
