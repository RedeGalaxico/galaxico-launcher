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
    pacote = json.loads((ROOT / "pacote.json").read_text("utf-8-sig"))
    # GALAXICO_MOD aponta para outra pasta do mod sem mudar o caminho padrão do projeto.
    pacote["galaxico"] = os.environ.get("GALAXICO_MOD") or pacote["galaxico"]
    return pacote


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
        f"/resource:{rec / 'impacto.json'},Galaxico.impacto.json",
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
    for nome in ("icone.png", "cabecalho.png", "impacto.json"):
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



def compilar_arch():
    """Empacota o launcher portátil via makepkg como usuário comum."""
    import hashlib
    import re
    import shutil
    import tempfile

    if not shutil.which("makepkg"):
        raise SystemExit("Execute --arch no Arch Linux com base-devel ou use o workflow Launcher Linux.")
    if os.geteuid() == 0:
        raise SystemExit("Use sua conta normal para gerar o pacote com makepkg.")
    app = compilar_linux()
    versao = ler_pacote()["launcherLinux"]
    if not re.fullmatch(r"\d+\.\d+\.\d+", versao):
        raise SystemExit("Versão Linux inválida em pacote.json.")
    origem = ROOT / "linux/arch"
    receita = (origem / "PKGBUILD.in").read_text("utf8").replace("@VERSION@", versao)
    with tempfile.TemporaryDirectory(dir=app.parent) as tmp:
        pasta = Path(tmp)
        for chave, arquivo in (("PYZ", app), ("DESKTOP", origem / "galaxico-launcher.desktop"),
                               ("ICON", ROOT / "recursos/icone.png")):
            dados = arquivo.read_bytes()
            (pasta / arquivo.name).write_bytes(dados)
            receita = receita.replace(f"@{chave}@", hashlib.sha256(dados).hexdigest())
        (pasta / "PKGBUILD").write_text(receita, "utf8")
        env = dict(os.environ, PKGDEST=tmp, PKGEXT=".pkg.tar.zst", SRCDEST=tmp,
                   PACKAGER="RedeGalaxico")
        subprocess.run(["makepkg", "--cleanbuild", "--clean", "--nosign"], cwd=tmp, env=env, check=True)
        pacote, = pasta.glob("galaxico-launcher-*-any.pkg.tar.zst")
        destino = app.parent / pacote.name
        pacote.replace(destino)
        print(destino)
        return destino


if __name__ == "__main__":
    import argparse
    ap = argparse.ArgumentParser()
    modo = ap.add_mutually_exclusive_group()
    modo.add_argument("--arch", action="store_true", help="gera o pacote do pacman com makepkg")
    modo.add_argument("--linux", action="store_true", help="gera somente o launcher para Linux")
    args = ap.parse_args()
    if args.arch:
        compilar_arch()
    elif args.linux:
        compilar_linux()
    else:
        compilar()
        compilar_linux()
