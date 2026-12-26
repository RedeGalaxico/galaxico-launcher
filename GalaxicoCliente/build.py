"""Compila e valida o Galáxico Cliente para Fabric 26.3."""
import json
import subprocess
import sys
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZIP_STORED, ZipFile

ROOT = Path(__file__).resolve().parent
PROJETOS = Path("D:/⬜ GALAXICO/⬜ GALAXICO PLUGINS E MODS DESCOMPILADOS")
ASSETS = Path("D:/⬜ GALAXICO/⬜ GALAXICO ASSETS")
PLANETAS = ("naris", "ferrum", "viridia", "aurea", "pelagia", "ignea", "umbra", "aster")

sys.path.insert(0, str(PROJETOS / "plugins/GalaxicoEquipamentos/art"))
from test_client import JAVA, LOADER, classpath, profile  # noqa: E402


def fabric_api():
    pasta = PROJETOS / "mods/GalaxicoArmaduras/dist"
    api = pasta / "fabric-api-0.162.0+26.3.jar"
    if not api.is_file():
        raise FileNotFoundError(api)
    return api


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
    work = ROOT / "build"
    cp = ";".join([classpath(profile("26.3"), profile(LOADER)),
                   *(str(m) for m in modulos(work)), *(str(Path(e).resolve()) for e in extra)])
    args = ["-25", "-encoding", "UTF-8", "-proc:none", "-nowarn", "-classpath", cp,
            "-d", classes, *fontes]
    lista = work / "compile.args"
    lista.write_text("\n".join(f'"{arg}"' for arg in args), encoding="utf8")
    # O caminho do projeto tem símbolos fora do código de página do Windows: caminhos relativos e cópia local do compilador.
    ecj = work / "ecj.jar"
    if not ecj.is_file():
        ecj.write_bytes((ASSETS / "ops/ferramentas/ecj.jar").read_bytes())
    subprocess.run([str(JAVA), "-jar", "build/ecj.jar", "@build/compile.args"], cwd=ROOT, check=True)


def validar_armaduras(nomes):
    nomes = set(nomes)
    modelos = {f"assets/galaxico/armaduras/{planeta}_{variante}.gxa"
               for planeta in PLANETAS for variante in range(1, 11)}
    texturas = {nome.replace("/armaduras/", "/textures/armaduras/").removesuffix(".gxa") + ".png"
                for nome in modelos}
    faltantes = sorted((modelos | texturas) - nomes)
    extras = sorted({n for n in nomes if n.endswith(".gxa")} - modelos)
    if faltantes or extras:
        raise ValueError(f"Inventário dos 80 trajes inválido. Faltam {faltantes}. Extras {extras}.")


def validar_jetpacks(nomes):
    nomes = set(nomes)
    base = "assets/galaxico/"
    ids = {f"{planeta}_{aparencia}" for planeta in ("ignea", "umbra", "aster") for aparencia in range(1, 11)}
    modelos = {f"{base}jetpacks/{ident}.gxj" for ident in ids}
    imagens = {f"{base}{pasta}/{ident}.png" for ident in ids
               for pasta in ("textures/jetpacks", "jetpack-res/media", "jetpack-res/baixa")}
    faltantes = sorted((modelos | imagens) - nomes)
    extras = sorted({nome for nome in nomes if nome.endswith(".gxj")} - modelos)
    if faltantes or extras:
        raise ValueError(f"Catálogo dos 30 jetpacks inválido. Faltam {faltantes}. Extras {extras}.")


def main():
    recursos = ROOT / "resources"
    arquivos = sorted(path for path in recursos.rglob("*") if path.is_file())
    validar_armaduras(path.relative_to(recursos).as_posix() for path in arquivos)
    classes = ROOT / "build/classes"
    for velho in classes.rglob("*.class"):
        velho.unlink()
    extras = ROOT / "build/mixinextras.jar"
    if not extras.is_file():
        carregador = next(Path(c) for c in classpath(profile("26.3"), profile(LOADER)).split(";") if "fabric-loader-" in c)
        with ZipFile(carregador) as z:
            extras.write_bytes(z.read(next(n for n in z.namelist() if "mixinextras" in n and n.endswith(".jar"))))
    jei = [next((ROOT.parent / "jei").glob("jei-*.jar")), next((ROOT.parent / "jei").glob("mezz_config-*.jar")),
           next((ROOT.parent / "mods-62/baixados").glob("Jade-*.jar"))]
    compilar(sorted((ROOT / "src").rglob("*.java")), classes, [extras, *jei])
    versao = json.loads((recursos / "fabric.mod.json").read_bytes())["version"]
    saida = ROOT / "dist" / f"galaxico-fabric-{versao}+26.3.jar"
    saida.parent.mkdir(exist_ok=True)
    temporario = saida.with_suffix(".jar.part")
    with ZipFile(temporario, "w", ZIP_DEFLATED) as jar:
        for path in sorted(classes.rglob("*.class")):
            jar.write(path, path.relative_to(classes).as_posix())
        for path in arquivos:
            jar.write(path, path.relative_to(recursos).as_posix(),
                      ZIP_STORED if path.suffix == ".png" else ZIP_DEFLATED)
    with ZipFile(temporario) as jar:
        nomes = jar.namelist()
        validar_armaduras(nomes)
        if jar.testzip() is not None:
            raise ValueError("JAR corrompido")
        validar_jetpacks(nomes)
    temporario.replace(saida)
    print(saida, saida.stat().st_size)


if __name__ == "__main__":
    main()
