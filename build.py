"""Compila dist/GalaxicoLauncher.exe com o csc do .NET Framework 4, que já vem no Windows.

Uso: python build.py
Lê o repositório e a versão do launcher em pacote.json.
"""
import json
import os
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent
CSC = Path(os.environ.get("WINDIR", r"C:\Windows")) / "Microsoft.NET/Framework64/v4.0.30319/csc.exe"


def ler_pacote():
    return json.loads((ROOT / "pacote.json").read_text("utf-8-sig"))


def manifesto_url(repo):
    return f"https://github.com/{repo}/releases/latest/download/manifest.json" if repo else ""


def config_cs(repo, versao):
    num = ".".join((versao.split("-")[0].split(".") + ["0"] * 4)[:4])
    return f'''// Gerado por build.py. Não edite: mude pacote.json.
using System.Reflection;
[assembly: AssemblyTitle("Galáxico Launcher")]
[assembly: AssemblyProduct("Galáxico")]
[assembly: AssemblyDescription("Instala e atualiza o Galáxico no Minecraft Launcher")]
[assembly: AssemblyVersion("{num}")]
[assembly: AssemblyFileVersion("{num}")]
[assembly: AssemblyInformationalVersion("{versao}")]

namespace Galaxico.Launcher
{{
    static class Config
    {{
        public const string Versao = "{versao}";
        public const string Repositorio = "{repo}";
        public const string Manifesto = "{manifesto_url(repo)}";
        public const string PastaJogo = ".galaxico";
        public const string PerfilId = "galaxico";
    }}
}}
'''


def compilar():
    pacote = ler_pacote()
    if not CSC.exists():
        raise SystemExit(f"csc não encontrado em {CSC}")
    build = ROOT / "build"
    build.mkdir(exist_ok=True)
    (build / "Config.cs").write_text(config_cs(pacote["repositorio"], pacote["launcher"]), "utf8")
    saida = ROOT / "dist" / "GalaxicoLauncher.exe"
    saida.parent.mkdir(exist_ok=True)
    fontes = sorted((ROOT / "src").glob("*.cs")) + [build / "Config.cs"]
    rec = ROOT / "recursos"
    args = [
        str(CSC), "/nologo", "/target:winexe", "/optimize+", "/platform:anycpu", "/codepage:65001",
        f"/out:{saida}", f"/win32icon:{rec / 'icone.ico'}", f"/win32manifest:{rec / 'app.manifest'}",
        f"/resource:{rec / 'icone.png'},Galaxico.icone.png",
        f"/resource:{rec / 'cabecalho.png'},Galaxico.cabecalho.png",
        "/r:System.Web.Extensions.dll", "/r:System.Windows.Forms.dll", "/r:System.Drawing.dll",
        *map(str, fontes),
    ]
    r = subprocess.run(args, capture_output=True, text=True, encoding="utf-8", errors="replace")
    if r.returncode:
        raise SystemExit(r.stdout + r.stderr)
    print(f"{saida.name} {pacote['launcher']} ({saida.stat().st_size} bytes)")
    return saida



def compilar_linux():
    """Zip executável e reproduzível em Linux e Windows, sem dependências de pip."""
    import re
    import zipfile

    pacote = ler_pacote()
    recursos = (ROOT / "src/Recursos.cs").read_text("utf8")
    partes = re.findall(r'new Parte\("([a-f0-9]{40})",\s*"([a-f0-9]{128})",\s*(\d+)\)', recursos)
    if not partes or len(partes) != recursos.count("new Parte("):
        raise SystemExit("Confira a lista de texturas em Recursos.cs.")
    config = {"versao": pacote["launcherLinux"], "manifesto": manifesto_url(pacote["repositorio"]),
              "texturas": [(k, h, int(n)) for k, h, n in partes]}
    saida = ROOT / "dist/GalaxicoLauncher-Linux.pyz"
    saida.parent.mkdir(exist_ok=True)
    arquivos = {"config.json": json.dumps(config).encode(),
                "__main__.py": b"import galaxico, sys\ntry:\n    galaxico.main()\nexcept Exception as e:\n    sys.exit(str(e))\n"}
    for nome in ("galaxico.py", "janela.py"):
        dados = (ROOT / "linux" / nome).read_text("utf8")
        compile(dados, nome, "exec")
        arquivos[nome] = dados.encode()
    for nome in ("icone.png", "cabecalho.png"):
        arquivos[nome] = (ROOT / "recursos" / nome).read_bytes()
    with saida.open("wb") as f:
        f.write(b"#!/usr/bin/env python3\n")
        with zipfile.ZipFile(f, "w") as z:
            for nome, dados in arquivos.items():
                entrada = zipfile.ZipInfo(nome)
                entrada.create_system = 3
                z.writestr(entrada, dados)
    saida.chmod(0o755)
    print(f"{saida.name} {config['versao']} ({saida.stat().st_size} bytes)")
    return saida


if __name__ == "__main__":
    import argparse
    ap = argparse.ArgumentParser()
    ap.add_argument("--linux", action="store_true", help="gera somente o launcher para Linux")
    if ap.parse_args().linux:
        compilar_linux()
    else:
        compilar()
        compilar_linux()
