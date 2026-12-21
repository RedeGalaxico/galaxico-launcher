"""Atlas dos NPCs do BetterModel. O PNG e os UVs correspondentes viajam na mesma camada."""
from collections import defaultdict
import io
import json
from pathlib import Path
from zipfile import ZIP_DEFLATED
from PIL import Image

LADOS = {"alta": 512, "media": 256, "baixa": 64}


def modelos_por_textura(modelos, ler):
    indice = json.loads(Path(__file__).with_name("npcs-uv.json").read_text("utf8"))
    ids = {"bettermodel:" + nome[:-4]: nome for nome in indice}
    arquivos = defaultdict(list)
    for caminho, origem in sorted(modelos.items()):
        texturas = json.loads(ler(origem)).get("textures", {})
        refs = {v for v in texturas.values() if isinstance(v, str) and not v.startswith("#")}
        if refs.intersection(ids):
            if len(refs) != 1:
                raise ValueError(f"Revisar materiais mistos em {caminho}")
            arquivos[ids[refs.pop()]].append((caminho, origem))
    if indice.keys() != arquivos.keys():
        raise ValueError(f"NPCs sem geometria: {indice.keys() - arquivos.keys()}")
    return indice, arquivos


def retangulo(uv, lado):
    x, y, r, b = (v * lado / 16 for v in uv)
    return min(x, r), min(y, b), max(x, r), max(y, b)


def recortar(im, area):
    x, y, r, b = area
    if all(int(v) == v for v in area):
        return im.crop(area)
    return im.transform((max(1, round(r-x)), max(1, round(b-y))), Image.Transform.EXTENT,
                        area, Image.Resampling.NEAREST)


def encaixar(blocos, lado):
    # Preencher primeiro as fileiras altas, reutilizando as sobras para as ilhas pequenas.
    fileiras = []
    pos = {}
    altura = 0
    for chave in sorted(blocos, key=lambda k: (-k[1], -k[0])):
        w, h, _ = chave
        if w > lado:
            return None
        for linha in reversed(fileiras):
            if linha[0] + w <= lado:
                break
        else:
            if altura + h > lado:
                return None
            linha = [0, altura]
            fileiras.append(linha)
            altura += h
        x, y = linha
        pos[chave] = x, y, x+w, y+h
        linha[0] += w
    return pos


def atlas(im, areas, protegidas, lado):
    if not protegidas.issubset(areas):
        raise ValueError(f"UV facial ausente: {protegidas - areas}")
    originais = {a: recortar(im, a) for a in sorted(areas)}
    reducoes = {}
    # Cada ilha é filtrada separadamente. Reutilizar ilhas idênticas, sem arredondar
    # cores de olhos, boca, pálpebras, reflexos ou qualquer outro recorte protegido.
    fatores = (2, 2.3, 2.6, 3, 4) if lado == 256 else (im.width/64, im.width/56, im.width/48, im.width/40, im.width/32, im.width/24, im.width/16, 64)
    for i, d in enumerate(fatores):
        blocos, referencia = {}, {}
        for a, original in originais.items():
            w, h = original.size
            if a not in protegidas:
                w, h = max(1, round(w/d)), max(1, round(h/d))
            k = (a, w, h)
            if k not in reducoes:
                bloco = original
                if (w, h) != original.size:
                    bloco = original.resize((w, h), Image.Resampling.BOX)
                    alfa = original.getchannel("A")
                    if alfa.getextrema() == (0, 255) and len(alfa.getcolors(256)) == 2:
                        bloco.putalpha(bloco.getchannel("A").point([0]+[255]*255))
                reducoes[k] = bloco.tobytes()
            dados = reducoes[k]
            if a not in protegidas and w == h == 1 and i and lado == 64:
                passo = (1, 4, 8, 12, 16, 24, 32, 64)[i]
                dados = bytes(min(255, round(c/passo)*passo) for c in dados[:3]) + dados[3:]
            chave = w, h, dados
            blocos[chave] = None
            referencia[a] = chave
        pos = encaixar(blocos, lado)
        if pos is not None:
            saida = Image.new("RGBA", (lado, lado))
            for (w, h, dados), (x, y, _, _) in pos.items():
                saida.paste(Image.frombytes("RGBA", (w, h), dados), (x, y))
            return saida, {a: pos[k] for a, k in referencia.items()}
    raise ValueError("Não foi possível acomodar o rosto sem perdas")


def faces(obj):
    for el in obj["elements"]:
        yield from el["faces"].values()


def preparar(nome, crc, im, png, referencias, ler, arquivos, gravar):
    indice, modelos = referencias
    if nome not in indice or int(indice[nome][0], 16) != crc or im.width != im.height:
        raise ValueError(f"Revisar a origem dos UVs de {nome}")
    protegidas = set(map(tuple, indice[nome][1]))
    dados = {p: ler(origem) for p, origem in modelos[nome]}
    areas = {retangulo(f["uv"], im.width) for raw in dados.values() for f in faces(json.loads(raw))}
    resultado = {}
    for nivel, lado in LADOS.items():
        if lado == im.width:
            resultado[nivel] = png
            continue
        if lado > im.width:
            nova = im.resize((lado, lado), Image.Resampling.NEAREST)
        elif not protegidas and im.width == 128:
            # Acessórios das profissões, sem rosto.
            nova = im.resize((lado, lado), Image.Resampling.BOX)
        else:
            nova, mapa = atlas(im, areas, protegidas, lado)
            for caminho, raw in dados.items():
                modelo = json.loads(raw)
                for face in faces(modelo):
                    u, v, a, b = face["uv"]
                    x, y, r, s = mapa[retangulo(face["uv"], im.width)]
                    if u > a:
                        x, r = r, x
                    if v > b:
                        y, s = s, y
                    face["uv"] = [n*16/lado for n in (x, y, r, s)]
                conteudo = json.dumps(modelo, separators=(",", ":")).encode()
                gravar(arquivos["npcs", nivel], caminho, conteudo, ZIP_DEFLATED)
        buf = io.BytesIO()
        nova.save(buf, "PNG")
        resultado[nivel] = buf.getvalue()
    return resultado
