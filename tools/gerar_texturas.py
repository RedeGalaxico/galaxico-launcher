"""Gera de forma reproduzível um ZIP de texturas por categoria e nível.

Uso: python tools/gerar_texturas.py MOD CACHE_PACKS MINECRAFT_JAR SAIDA
MOD é a raiz das fontes do GalaxicoCliente. Requer Pillow.
"""
import argparse
from contextlib import ExitStack
import hashlib
import io
import json
from pathlib import Path
import re
import struct
from zipfile import ZipFile, ZipInfo, ZIP_STORED, ZIP_DEFLATED
import zlib

from PIL import Image

GRUPOS = ("itens", "naves", "armaduras", "mobs", "npcs", "hud")
NIVEIS = {"alta": 1, "media": 2, "baixa": 4}
CAMINHO = re.compile(r"assets/([a-z0-9_.-]+)/textures/([a-z0-9_./-]+\.png)")

def categoria(ns, nome, bettermodel):
    if ns == "galaxico":
        for grupo, prefixos in (
            ("naves", ("agulhas/", "vagalumes/", "naves/")),
            ("armaduras", ("armaduras/",)),
            ("mobs", ("mobs/", "entity/mobs/")),
            ("npcs", ("npcs/", "entity/npcs/")),
            ("itens", ("item/", "itens3d/", "vanilla_3d/", "acabamento/", "equipamentos/", "jetpacks/")),
        ):
            if nome.startswith(prefixos):
                return grupo
    if ns == "bettermodel":
        return bettermodel.get(nome, (None, 0))[0]
    if ns == "galaxico_naves" and nome.startswith("item/paint/"):
        return "naves"
    if ns == "galaxicoequipamentos":
        if nome.startswith(("entity/equipment/", "item/armaduras/")):
            return "armaduras"
        if nome.startswith("item/") and not nome.startswith(("item/gui/", "item/terminal/", "item/needles/")):
            return "itens"
    if ns == "ecoitems" and nome.startswith("item/") and not nome.startswith(("item/gui/", "item/terminal/", "item/hangar/")):
        return "itens"
    return None

def divisor(w, h, minimo, d):
    while d > 1 and (w % d or h % d or min(w, h) // d < minimo):
        d //= 2
    return d

def sha(caminho, nome):
    with caminho.open("rb") as f:
        return hashlib.file_digest(f, nome).hexdigest()

def gravar(arquivo, nome, dados, compressao=ZIP_STORED):
    entrada = ZipInfo(nome)
    entrada.compress_type = compressao
    arquivo.writestr(entrada, dados)

def ler(local):
    origem, nome = local[1:]
    return origem.read(nome) if isinstance(origem, ZipFile) else (origem / nome).read_bytes()

def metadata(efetivos, caminho, prioridade):
    meta = efetivos.get(caminho + ".mcmeta")
    if meta is None or meta[0] < prioridade:
        return None, False
    dados = ler(meta)
    try:
        animado = "animation" in json.loads(dados)
    except (ValueError, UnicodeError):
        animado = True
    return dados, animado

def gerar(mod, packs, minecraft, saida):
    recursos = mod / "resources"
    assets = recursos / "assets/galaxico"
    bettermodel = {}
    for linha in (assets / "qualidade-bettermodel.tsv").read_text("utf8").splitlines():
        nome, grupo, crc = linha.split("\t")
        if grupo in GRUPOS:
            bettermodel[nome] = (grupo, int(crc, 16))
    hud = {
        nivel: {p.stem: p for p in (assets / "hud-res" / nivel).glob("*.png")}
        for nivel in ("media", "baixa")
    }
    assert all(hud.values()), "recursos de HUD ausentes"
    chaves_hud = set(hud["media"]) | set(hud["baixa"])
    hashes = re.findall(r'"([a-f0-9]{40})"', (mod / "src/br/com/galaxico/cliente/Pilha.java").read_text("utf8"))
    assert hashes and len(set(hashes)) == len(hashes)
    for h in hashes:
        assert sha(packs / (h + ".zip"), "sha1") == h, h
    saida.mkdir(parents=True, exist_ok=True)
    contagens = {g: 0 for g in GRUPOS}
    with ExitStack() as stack:
        vanilla = stack.enter_context(ZipFile(minecraft))
        partes = [stack.enter_context(ZipFile(packs / (h + ".zip"))) for h in hashes]
        meta_pack = json.loads(partes[-1].read("pack.mcmeta"))["pack"]
        efetivos = {}
        for prioridade, (fonte, nomes) in enumerate([
            (vanilla, vanilla.namelist()),
            (recursos, [p.relative_to(recursos).as_posix() for p in recursos.rglob("*") if p.is_file()]),
            *((z, z.namelist()) for z in partes),
        ]):
            efetivos.update({n: (prioridade, fonte, n) for n in nomes if n.endswith((".png", ".png.mcmeta"))})
        arquivos = {}
        for g in GRUPOS:
            for nivel in NIVEIS:
                nome = f"galaxico-texturas-{g}-{nivel}.zip"
                arq = stack.enter_context(ZipFile(saida / (nome + ".part"), "w"))
                gravar(arq, "pack.mcmeta", json.dumps({"pack": dict(meta_pack, description=f"Galáxico · {g} · {nivel}")}).encode(), ZIP_DEFLATED)
                arquivos[g, nivel] = arq
        for caminho, origem in sorted(efetivos.items()):
            m = CAMINHO.fullmatch(caminho)
            if not m or "/hud-res/" in caminho:
                continue
            ns, nome = m.groups()
            grupo = categoria(ns, nome, bettermodel)
            png = ler(origem)
            if png[:8] != b"\x89PNG\r\n\x1a\n" or len(png) < 24:
                continue
            chave = hashlib.sha256(png).hexdigest()
            if chave in chaves_hud:
                grupo = "hud"
            if grupo is None:
                continue
            w, h = struct.unpack(">II", png[16:24])
            meta, animado = metadata(efetivos, caminho, origem[0])
            preparado = {}
            if grupo == "hud":
                preparado = {n: mapa[chave].read_bytes() for n, mapa in hud.items() if chave in mapa}
            elif ns == "bettermodel" or not animado:
                with Image.open(io.BytesIO(png)) as fonte:
                    rgba = fonte.convert("RGBA")
                if ns == "bettermodel" and (zlib.crc32(rgba.tobytes()) & 0xffffffff) != bettermodel[nome][1]:
                    continue
                minimo = 64 if grupo in ("armaduras", "naves") else 32
                menores = {}
                if not animado:
                    for nivel, fator in NIVEIS.items():
                        d = divisor(w, h, minimo, fator)
                        if d == 1:
                            continue
                        if d not in menores:
                            temp = io.BytesIO()
                            rgba.resize((w // d, h // d), Image.Resampling.BOX).save(temp, "PNG", compress_level=6)
                            menores[d] = temp.getvalue()
                        preparado[nivel] = menores[d]
            for nivel in NIVEIS:
                z = arquivos[grupo, nivel]
                gravar(z, caminho, preparado.get(nivel, png))
                if meta is not None:
                    gravar(z, caminho + ".mcmeta", meta, ZIP_DEFLATED)
            contagens[grupo] += 1
    if not all(contagens.values()):
        raise SystemExit(f"Categoria sem texturas: {contagens}")
    linhas, items = [], []
    for grupo in GRUPOS:
        for nivel in NIVEIS:
            nome = f"galaxico-texturas-{grupo}-{nivel}.zip"
            final = saida / nome
            (saida / (nome + ".part")).replace(final)
            digest = sha(final, "sha512")
            items.append({"categoria": grupo, "nivel": nivel, "arquivo": nome, "sha512": digest, "bytes": final.stat().st_size})
            linhas.append(f"{grupo}\t{nivel}\t{digest}")
    (saida / "texturas.json").write_text(json.dumps(items, ensure_ascii=False, indent=2) + "\n", "utf8")
    (assets / "pacotes-texturas.tsv").write_text("\n".join(linhas) + "\n", "utf8")
    print(contagens, "ZIPs", len(items), "MiB", round(sum(x["bytes"] for x in items) / 1048576, 1))

if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__)
    for nome in ("mod", "packs", "minecraft", "saida"):
        ap.add_argument(nome, type=Path)
    a = ap.parse_args()
    gerar(a.mod, a.packs, a.minecraft, a.saida)

