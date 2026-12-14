"""Compila o mod Galáxico (Minecraft 26.3, nomes oficiais) e monta o JAR em dist/."""
import json
import subprocess
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZIP_STORED, ZipFile

ROOT = Path(__file__).resolve().parent
ASSETS = ROOT.parents[1]
ART = ASSETS / "plugins/GalaxicoEquipamentos/art"
sys.path.insert(0, str(ART))
from test_client import JAVA, LOADER, classpath, profile  # noqa: E402

ANTIGO = ASSETS / "mods/GalaxicoArmaduras"


def fabric_api():
    return next((ANTIGO / "dist").glob("fabric-api-*+26.3.jar"))


def modulos(work):
    pasta = work / "fabric"
    pasta.mkdir(parents=True, exist_ok=True)
    saida = []
    with ZipFile(fabric_api()) as fonte:
        for nome in fonte.namelist():
            if nome.startswith("META-INF/jars/") and nome.endswith(".jar"):
                destino = pasta / Path(nome).name
                destino.write_bytes(fonte.read(nome))
                saida.append(destino)
    return saida


def compilar(fontes, classes, extra=()):
    classes.mkdir(parents=True, exist_ok=True)
    rel = lambda p: Path(p).relative_to(ASSETS).as_posix()
    cp = ";".join([classpath(profile("26.3"), profile(LOADER)), *(rel(m) for m in modulos(ROOT / "build")), *(rel(e) for e in extra)])
    args = ["-25", "-encoding", "UTF-8", "-proc:none", "-nowarn", "-classpath", cp, "-d", rel(classes), *(rel(f) for f in fontes)]
    lista = ROOT / "build/compile.args"
    lista.write_text("\n".join(f'"{a}"' for a in args), encoding="utf8")
    subprocess.run([str(JAVA), "-jar", "plugins/GalaxicoBancadas/tools/ecj.jar", "@" + rel(lista)], cwd=ASSETS, check=True)


def main():
    classes = ROOT / "build/classes"
    for velho in classes.rglob("*.class"):
        velho.unlink()
    compilar(sorted((ROOT / "src").rglob("*.java")), classes)
    versao = json.loads((ROOT / "resources/fabric.mod.json").read_bytes())["version"]
    saida = ROOT / "dist" / f"galaxico-fabric-{versao}+26.3.jar"
    saida.parent.mkdir(exist_ok=True)
    with ZipFile(saida, "w", ZIP_DEFLATED) as jar:
        for path in sorted(classes.rglob("*.class")):
            jar.write(path, path.relative_to(classes).as_posix())
        for path in sorted((ROOT / "resources").rglob("*")):
            if path.is_file():
                jar.write(path, path.relative_to(ROOT / "resources").as_posix(), ZIP_STORED if path.suffix == ".png" else ZIP_DEFLATED)
    with ZipFile(saida) as jar:
        nomes = jar.namelist()
        assert jar.testzip() is None and sum(n.endswith(".gxa") for n in nomes) == 32 and sum(n.endswith(".gxj") for n in nomes) == 15, "pacote incompleto"
    print(saida.name, saida.stat().st_size)


if __name__ == "__main__":
    main()
