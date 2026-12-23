"""Gera de forma reproduzível um ZIP de texturas por categoria e nível.

Uso: python tools/gerar_texturas.py MOD CACHE_PACKS MINECRAFT_JAR SAIDA
MOD é a raiz das fontes do GalaxicoCliente. Requer Pillow.
"""
import argparse
import npcs
from contextlib import ExitStack
import hashlib
import io
import json
from pathlib import Path
import re
import struct
from zipfile import ZipFile, ZipInfo, ZIP_STORED, ZIP_DEFLATED
import zlib

from PIL import Image, ImageChops

GRUPOS = ("itens", "naves", "armaduras", "mobs", "npcs", "hud")
NIVEIS = {"alta": 1, "media": 2, "baixa": 4}
CAMINHO = re.compile(r"assets/([a-z0-9_.-]+)/textures/([a-z0-9_./-]+\.png)")

TAMANHO_ITEM = {"alta": 512, "media": 128, "baixa": 32}

def textura_item(fonte, lado, caminho):
    # O modelo usa UV normalizado. Manter a área inteira, inclusive as margens das ilhas.
    if fonte.size == (lado, lado):
        return None
    # Mapas de shader podem guardar dados RGB mesmo quando o alfa inteiro é zero.
    dados = caminho.endswith(("_s.png", "_n.png")) or fonte.getchannel("A").getbbox() is None
    saida = fonte
    for eixo in (0, 1):
        atual = saida.size[eixo]
        if atual == lado:
            continue
        tamanho = list(saida.size)
        tamanho[eixo] = lado
        # Uma ampliação não mistura cores de faces adjacentes. BOX pondera o alfa na redução.
        filtro = Image.Resampling.NEAREST if atual < lado else Image.Resampling.BOX
        if dados:
            saida = Image.merge("RGBA", [canal.resize(tamanho, filtro) for canal in saida.split()])
        else:
            saida = saida.resize(tamanho, filtro)
    if lado < max(fonte.size):
        alfa = fonte.getchannel("A")
        hist = alfa.histogram()
        # Somente superfícies de modelos recortados. Não endurecer brilhos, vidros ou ícones.
        superficie = ("/vanilla_3d/" in caminho or "/jetpack/" in caminho
                      or "/item/v2/" in caminho or caminho.endswith("_surface.png")
                      or ("/hangar/3d/" in caminho and caminho.endswith("_0.png"))
                      or "/recipe_components/" in caminho or caminho.endswith("_palette.png")
                      or "/item/materials/" in caminho or "/item/materiais/" in caminho)
        if (superficie and not dados and hist[0] and hist[255]
                and not caminho.endswith(("_e.png", "_glass.png", "_emissive.png", "_icon.png"))):
            atual = saida.getchannel("A")
            if not sum(hist[1:255]):
                saida.putalpha(atual.point([0]+[255]*255))
            else:
                # Cobertura conservadora só onde havia uma amostra sólida.
                mascara = alfa.point([0]*128+[255]*128)
                for eixo in (0, 1):
                    tamanho = list(mascara.size)
                    filtro = Image.Resampling.NEAREST if tamanho[eixo] < lado else Image.Resampling.BOX
                    tamanho[eixo] = lado
                    mascara = mascara.resize(tamanho, filtro).point([0]+[255]*255)
                cobertura = ImageChops.darker(mascara, atual.point([0]+[128]*255))
                saida.putalpha(ImageChops.lighter(atual, cobertura))
        # Emissivos estreitos de cristais e empunhaduras não podem sumir no corte de alfa.
        if "/sabres_r3/" in caminho and caminho.endswith("_emissive.png") and hist[255]:
            atual = saida.getchannel("A")
            mascara = alfa.point([0]*128+[255]*128).resize((lado,lado),Image.Resampling.BOX)
            cobertura = ImageChops.darker(mascara.point([0]+[32]*255), atual.point([0]+[32]*255))
            saida.putalpha(ImageChops.lighter(atual, cobertura))
    buf = io.BytesIO()
    saida.save(buf, "PNG", compress_level=6)
    return buf.getvalue()

def categoria(ns, nome, bettermodel):
    if ns == "ferrum" and nome.startswith("item/metal_"):
        return "itens"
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
    if ns == "ecoitems" and nome.startswith("item/") and not nome.startswith(("item/gui/", "item/terminal/")):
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

def materiais_compartilhados(modelos, fontes, arquivos):
    """Reaproveita as ilhas RGBA iguais, sem mudar os limites amostrados pelas faces."""
    total = 0
    def salvar_modelo(caminho, modelo):
        dados = json.dumps(modelo, separators=(",", ":"), ensure_ascii=False).encode()
        for nivel in NIVEIS:
            gravar(arquivos["itens", nivel], caminho, dados, ZIP_DEFLATED)
    for material in ("diamond", "iron", "golden", "copper", "wooden", "stone", "netherite"):
        atlas = Image.new("RGBA", (512, 512))
        indice = {}
        novo = f"textures/vanilla_3d/materiais/{material}.png"
        for ferramenta in ("axe", "hoe", "pickaxe", "shovel", "spear", "sword"):
            nome = f"assets/galaxico/itens3d/vanilla_{material}_{ferramenta}.gxi.json"
            modelo = json.loads(ler(modelos[nome]))
            local = "assets/galaxico/" + modelo["texture"].split(":", 1)[1]
            with Image.open(io.BytesIO(ler(fontes[local]))) as img:
                original = img.convert("RGBA")
            assert original.size == tuple(modelo["texture_size"]) == (256, 256), nome
            origens = {}
            for osso in modelo["bones"]:
                for cubo in osso.get("cubes", []):
                    for face in cubo["faces"].values():
                        uv = face["uv"]
                        x, y, a, b = uv
                        left = int((min(x, a)-2)//50)*50+2
                        top = int((min(y, b)-2)//50)*50+2
                        assert 0 <= left <= max(x, a) <= left+48 <= 256, nome
                        assert 0 <= top <= max(y, b) <= top+48 <= 256, nome
                        if (left, top) not in origens:
                            ilha = original.crop((left, top, left+48, top+48))
                            chave = ilha.tobytes()
                            if chave not in indice:
                                pos = len(indice)
                                assert pos < 16, nome
                                px, py = pos%4*128, pos//4*128
                                # 96 px úteis e 16 px de borda por lado. A 32 px ainda sobra um texel.
                                expandida = ilha.resize((96, 96), Image.Resampling.NEAREST)
                                bloco = Image.new("RGBA", (128,128))
                                bloco.paste(expandida, (16,16))
                                for u, v in ((0,0), (95,112)):
                                    bloco.paste(expandida.crop((u,0,u+1,96)).resize((16,96)), (v,16))
                                # Completar também os cantos após preencher as laterais.
                                for u, v in ((16,0), (111,112)):
                                    bloco.paste(bloco.crop((0,u,128,u+1)).resize((128,16)), (0,v))
                                atlas.paste(bloco,(px,py))
                                indice[chave] = px+16,py+16
                            origens[left,top] = indice[chave]
                        dx, dy = origens[left,top]
                        face["uv"] = [dx+2*(x-left),dy+2*(y-top),dx+2*(a-left),dy+2*(b-top)]
            modelo["texture"] = "galaxico:" + novo
            modelo["texture_size"] = [512,512]
            salvar_modelo(nome, modelo)
        for nivel, lado in TAMANHO_ITEM.items():
            buf = io.BytesIO()
            atlas.resize((lado,lado), Image.Resampling.BOX).save(buf, "PNG")
            gravar(arquivos["itens",nivel],"assets/galaxico/"+novo,buf.getvalue())
        total += 1
    for destino, origem in (("vanilla_water_bucket", "vanilla_bucket"),
                             ("shield_turno_ferrita", "escudo_de_ferrita")):
        path = "assets/galaxico/itens3d/"
        nome = path + destino + ".gxi.json"
        dst = json.loads(ler(modelos[nome]))
        src = json.loads(ler(modelos[path + origem + ".gxi.json"]))
        def dados(obj):
            return ler(fontes["assets/galaxico/"+obj["texture"].split(":", 1)[1]])
        if dst["texture_size"] == src["texture_size"] and dados(dst) == dados(src):
            dst["texture"] = src["texture"]
            salvar_modelo(nome, dst)
    return total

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
    atlas_itens = []
    with ExitStack() as stack:
        vanilla = stack.enter_context(ZipFile(minecraft))
        partes = [stack.enter_context(ZipFile(packs / (h + ".zip"))) for h in hashes]
        meta_pack = json.loads(partes[-1].read("pack.mcmeta"))["pack"]
        efetivos = {}
        modelos = {}
        modelos_npc = {}
        for prioridade, (fonte, nomes) in enumerate([
            (vanilla, vanilla.namelist()),
            (recursos, [p.relative_to(recursos).as_posix() for p in recursos.rglob("*") if p.is_file()]),
            *((z, z.namelist()) for z in partes),
        ]):
            modelos_npc.update({n: (prioridade, fonte, n) for n in nomes
                                if n.startswith("assets/bettermodel/models/") and n.endswith(".json")})
            modelos.update({n: (prioridade, fonte, n) for n in nomes if n.endswith(".gxi.json")})
            efetivos.update({n: (prioridade, fonte, n) for n in nomes if n.endswith((".png", ".png.mcmeta"))})
        referencias = npcs.modelos_por_textura(modelos_npc, ler)
        arquivos = {}
        for g in GRUPOS:
            for nivel in NIVEIS:
                nome = f"galaxico-texturas-{g}-{nivel}.zip"
                arq = stack.enter_context(ZipFile(saida / (nome + ".part"), "w"))
                gravar(arq, "pack.mcmeta", json.dumps({"pack": dict(meta_pack, description=f"Galáxico · {g} · {nivel}")}).encode(), ZIP_DEFLATED)
                arquivos[g, nivel] = arq
        # Os itens de cada osso têm IDs estáveis. Os modelos internos são privados
        # do pacote e as cinco variantes compartilham o PNG de cada profissão.
        with ZipFile(assets / "vilas.bin") as vilas:
            for n in sorted(vilas.namelist()):
                if not n.startswith("assets/"):
                    continue
                for nivel in NIVEIS:
                    ref = nivel + "/" + n if nivel != "alta" and n.endswith(".png") else n
                    gravar(arquivos["npcs", nivel], n, vilas.read(ref),
                           ZIP_STORED if n.endswith(".png") else ZIP_DEFLATED)
                if n.endswith(".png"):
                    contagens["npcs"] += 1
        contagens["itens"] += materiais_compartilhados(modelos, efetivos, arquivos)
        jetpacks = assets / "jetpack-res"
        variantes_jato = {}
        for nivel, lado in (("media", 256), ("baixa", 32)):
            arquivos_jato = {p.stem: p for p in (jetpacks / nivel).glob("*.png")}
            if jetpacks.is_dir():
                ids = {f"{familia}_{id_}" for familia in ("ignea", "umbra", "aster")
                       for id_ in range(1, 11)}
                if set(arquivos_jato) != ids:
                    raise ValueError(f"Catálogo de jetpacks incompleto em {nivel}")
            for id_, png_jato in arquivos_jato.items():
                with Image.open(png_jato) as img:
                    if img.size != (lado, lado):
                        raise ValueError(f"Dimensões do jetpack {id_}/{nivel}: {img.size}")
                variantes_jato.setdefault(id_, {})[nivel] = png_jato.read_bytes()
        # Armaduras com arte própria por nível: 256 em Média e 64 em Baixa.
        variantes_traje = {}
        for nivel, lado in (("media", 256), ("baixa", 64)):
            for p in sorted((assets / "armadura-res" / nivel).glob("*.png")):
                with Image.open(p) as img:
                    if img.size != (lado, lado):
                        raise ValueError(f"Dimensões da armadura {p.stem}/{nivel}: {img.size}")
                variantes_traje.setdefault(p.stem, {})[nivel] = p.read_bytes()
        if any(len(v) != 2 for v in variantes_traje.values()):
            raise ValueError("Armadura sem os dois níveis próprios")
        for caminho, origem in sorted(efetivos.items()):
            m = CAMINHO.fullmatch(caminho)
            if not m or "/hud-res/" in caminho or "/jetpack-res/" in caminho or "/armadura-res/" in caminho:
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
                if grupo == "npcs" and ns == "bettermodel" and not animado:
                    preparado = npcs.preparar(nome, bettermodel[nome][1], rgba, png, referencias,
                                              ler, arquivos, gravar)
                elif ns == "galaxico" and nome.startswith("armaduras/") and Path(nome).stem in variantes_traje:
                    if animado or (w, h) != (1024, 1024):
                        raise ValueError(f"Textura Alta da armadura inválida: {caminho}")
                    preparado = variantes_traje[Path(nome).stem]
                elif grupo == "itens" and nome.startswith("jetpacks/") and Path(nome).stem in variantes_jato:
                    if ns != "galaxico" or animado or (w, h) != (1024, 1024):
                        raise ValueError(f"Textura Alta do jetpack inválida: {caminho}")
                    preparado = variantes_jato[Path(nome).stem]
                elif grupo == "itens" and not animado:
                    for nivel, lado in TAMANHO_ITEM.items():
                        preparado[nivel] = textura_item(rgba, lado, caminho) or png
                    if nome.startswith("item/"):
                        # Atlas de inventário: não reservar blocos de pixels repetidos no nível alto.
                        atlas_itens.append(f"{ns}:{nome[:-4]}\t{min(w,512)}\t{min(h,512)}")
                elif not animado:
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
    if contagens["npcs"] < len(referencias[0]) + 24:
        raise ValueError("Faltam texturas validadas de NPCs")
    if not all(contagens.values()):
        raise SystemExit(f"Categoria sem texturas: {contagens}")
    (assets / "itens-atlas.tsv").write_text("\n".join(atlas_itens) + "\n", "utf8")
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

