"""Sincronização revisável das fontes do mod e validação da entrega."""
import hashlib
import json
import os
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent
COPIA = ROOT / "GalaxicoCliente"
REGISTRO = ROOT / "versao.json"
FONTES_GERACAO = ("gerar_diario_3d.py", "gerar_hud.py", "hud_complemento.py")


def git(*args):
    r = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, encoding="utf8", errors="replace")
    if r.returncode:
        raise SystemExit(r.stderr.strip() or "Falha ao consultar o Git.")
    return r.stdout.strip()


def arquivos(pasta, raiz=None):
    """Restringe a cópia ao código e a recursos distribuídos pelo mod."""
    if pasta.is_symlink() or pasta.is_junction():
        raise SystemExit(f"Link de diretório inesperado: {pasta}")
    if not pasta.is_dir():
        raise SystemExit(f"Pasta ausente: {pasta}")
    resultado = {}
    for base, dirs, nomes in pasta.walk():
        for nome in dirs + nomes:
            p = base / nome
            if p.is_symlink() or p.is_junction():
                raise SystemExit(f"Link inesperado: {p}")
        for nome in nomes:
            p = base / nome
            rel = p.relative_to(raiz or pasta).as_posix()
            if (rel in ("build.py", *FONTES_GERACAO) or rel.startswith("src/") and p.suffix == ".java"
                    or rel.startswith("resources/") and p.suffix in {".json", ".png", ".bin", ".gxa", ".gxj", ".vsh", ".fsh"}
                    or rel in {"resources/assets/galaxico/qualidade-bettermodel.tsv", "resources/assets/galaxico/diario3d/indice.tsv",
                               "resources/assets/galaxico/pacotes-texturas.tsv", "resources/assets/galaxico/itens-atlas.tsv",
                               "resources/assets/galaxico/mobs.tsv",
                               "resources/assets/galaxico/mineradora-alta.zip", "resources/assets/galaxico/mineradora-baixa.zip",
                               "resources/assets/galaxico/bancada_talismas-alta.zip", "resources/assets/galaxico/bancada_talismas-baixa.zip",
                               "resources/assets/galaxico/capsulas-alta.zip", "resources/assets/galaxico/capsulas-baixa.zip",
                               "resources/assets/galaxico/talismas-alta.zip", "resources/assets/galaxico/talismas-baixa.zip",
                               "resources/assets/galaxico/pecas-alta.zip", "resources/assets/galaxico/pecas-baixa.zip",
                               "resources/assets/galaxico/rostos.zip"}
                    or rel.startswith("resources/assets/") and rel.endswith(".png.mcmeta")
                    or rel == "resources/assets/galaxico/placar/sinal.ttf"
                    or rel.startswith("resources/resourcepacks/jei_galaxico/") and p.suffix == ".mcmeta"
                    or rel.startswith("resources/assets/galaxico/diario3d/") and p.suffix == ".mesh"
                    or rel.startswith("resources/assets/galaxico_sabres/") and p.suffix in {".gxs", ".ogg"}
                    or rel.startswith("resources/assets/galaxico_sons/") and p.suffix == ".ogg"):
                resultado[rel] = p
            else:
                raise SystemExit(f"Arquivo inesperado na cópia pública: {rel}")
    return resultado


def registro(pacote, tag, galaxico):
    versao, jar = galaxico
    dados = {"tag": tag, "launcherLinux": pacote["launcherLinux"], "launcher": pacote["launcher"], "minecraft": pacote["minecraft"],
             "mod": versao, "jar_sha256": hashlib.sha256(jar.read_bytes()).hexdigest()}
    if pacote.get("arch"):
        dados["arch"] = pacote["arch"]
    return json.dumps(dados, indent=2, ensure_ascii=False) + "\n"


def conferir_jar(fonte, jar, projeto):
    """Recompila em uma pasta temporária e compara todas as entradas do JAR."""
    import tempfile
    from zipfile import ZipFile
    from collections import Counter

    # O build do mod já resolveu os JARs do Minecraft, Loader e Fabric API.
    argumentos = projeto / "build/compile.args"
    if not argumentos.is_file():
        raise SystemExit("Falta build/compile.args. Execute o build.py do mod.")
    linhas = [s.strip('"') for s in argumentos.read_text("utf8").splitlines()]
    base = projeto.parents[1]
    cp = ";".join(str(base / p) for p in linhas[linhas.index("-classpath") + 1].split(";"))
    java = Path(os.environ["LOCALAPPDATA"]) / "Galaxico/Java25"
    java = next(java.glob("jdk-25*/bin/java.exe"), "java")
    (ROOT / "build").mkdir(exist_ok=True)
    # O Java não abre caminhos com símbolos: o compilador e a lista ficam em caminhos relativos ao clone.
    ecj = ROOT / "build/ecj.jar"
    if not ecj.is_file():
        origem = next((p for p in (projeto / "build/ecj.jar", *(p / "ops/ferramentas/ecj.jar" for p in ROOT.parents)) if p.is_file()), None)
        if origem is None:
            raise SystemExit("Falta build/ecj.jar. Execute o build.py do mod.")
        shutil.copyfile(origem, ecj)
    with tempfile.TemporaryDirectory(dir=ROOT / "build") as d:
        temp = Path(d)
        classes = temp / "classes"
        args = ["-25", "-encoding", "UTF-8", "-proc:none", "-nowarn", "-classpath", cp,
                "-d", classes, *sorted((fonte / "src").rglob("*.java"))]
        lista = temp / "conferir.args"
        lista.write_text("\n".join(f'"{a}"' for a in args), "utf8")
        subprocess.run([str(java), "-jar", "build/ecj.jar",
                        "@" + lista.relative_to(ROOT).as_posix()], cwd=ROOT, check=True)
        arquivos = {p.relative_to(pasta).as_posix(): p for pasta in (classes, fonte / "resources")
                    for p in pasta.rglob("*") if p.is_file()}
        with ZipFile(jar) as z:
            if Counter(z.namelist()) != Counter(arquivos.keys()):
                raise SystemExit("Lista de arquivos diferente no JAR. Verifique as fontes e a versão.")
            for nome, caminho in arquivos.items():
                if z.read(nome) != caminho.read_bytes():
                    raise SystemExit(f"{nome} difere do JAR. Recompile e teste antes de publicar.")
    print(f"JAR conferido: {len(arquivos)} classes e recursos.")


def preparar(pacote, tag, galaxico, reutilizar):
    projeto = Path(pacote["galaxico"]).resolve()
    if git("status", "--porcelain", "--untracked-files=all", "--", COPIA.name, REGISTRO.name):
        raise SystemExit("Há uma preparação pendente. Revise GalaxicoCliente/ e versao.json antes de continuar.")
    antigos = arquivos(COPIA)
    rastreados = set(git("ls-files", "-z").split("\0"))
    if any(f"GalaxicoCliente/{rel}" not in rastreados for rel in antigos):
        raise SystemExit("Há arquivos locais fora do Git na cópia pública. Revise antes de preparar.")
    if reutilizar:
        anterior = json.loads(REGISTRO.read_bytes())
        if anterior["mod"] != galaxico[0] or anterior["jar_sha256"] != hashlib.sha256(galaxico[1].read_bytes()).hexdigest():
            raise SystemExit("--mod exige o JAR da cópia já versionada. Recupere as fontes correspondentes antes de trocar de versão.")
        conferir_jar(COPIA, galaxico[1], projeto)
    else:
        if (projeto / "build.py").is_symlink():
            raise SystemExit("build.py não pode ser link.")
        novos = {"build.py": projeto / "build.py"}
        for nome in FONTES_GERACAO:
            script = projeto / nome
            if script.exists() or script.is_symlink():
                if script.is_symlink() or not script.is_file():
                    raise SystemExit(f"Fonte de geração inválida: {nome}")
                novos[nome] = script
        for nome in ("src", "resources"):
            pasta = projeto / nome
            novos.update(arquivos(pasta, projeto))
        conferir_jar(projeto, galaxico[1], projeto)
        for rel, p in novos.items():
            destino = COPIA / rel
            destino.parent.mkdir(parents=True, exist_ok=True)
            if not destino.exists() or destino.read_bytes() != p.read_bytes():
                shutil.copyfile(p, destino)
        for rel in antigos.keys() - novos.keys():
            antigos[rel].unlink()
    REGISTRO.write_text(registro(pacote, tag, galaxico), "utf8")
    print(f"{tag} preparada. Revise git status e git diff, faça commit e push para main antes de publicar.")


def validar(pacote, tag, galaxico):
    sha = git("rev-parse", "HEAD")
    if git("branch", "--show-current") != "main" or git("status", "--porcelain", "--untracked-files=all"):
        raise SystemExit("Use main com a árvore limpa. Revise as mudanças, faça commit e push antes de publicar.")
    if not REGISTRO.exists() or REGISTRO.read_text("utf8") != registro(pacote, tag, galaxico):
        raise SystemExit("Versão ou JAR diferente do commit. Rode --preparar com a versão e a revisão corretas.")
    copia = arquivos(COPIA)
    rastreados = set(git("ls-files", "-z").split("\0"))
    exigidos = {REGISTRO.name, "pacote.json", "build.py", "publicar.py", "versionar.py", "GalaxicoCliente/build.py"}
    exigidos.update(("linux/galaxico.py", "linux/janela.py", "src/Recursos.cs"))
    exigidos.update(f"GalaxicoCliente/{rel}" for rel in copia)
    exigidos.update(p.relative_to(ROOT).as_posix() for p in (ROOT / "src").glob("*.cs"))
    exigidos.update("recursos/" + nome for nome in ("icone.png", "icone.ico", "cabecalho.png", "app.manifest"))
    if not exigidos <= rastreados:
        raise SystemExit("Faltam arquivos da entrega no Git.")
    conferir_jar(COPIA, galaxico[1], Path(pacote["galaxico"]).resolve())
    return sha
