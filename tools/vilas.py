"""Exporta os ofícios do BetterModel sem depender da numeração ofuscada das demais entidades."""
from pathlib import Path
import json, hashlib, io, re, sys
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
from PIL import Image


def pixel(raw):
    with Image.open(io.BytesIO(raw)) as im:
        return hashlib.sha256(im.convert("RGBA").tobytes()).digest()


def exportar(build, pasta, destino):
    info = json.loads((pasta / "Ofícios.json").read_bytes())
    grupos = {"vila_" + nome: chave for chave, row in info.items() for nome in row["modelos"]}
    if len(info) != 24 or len(grupos) != 120:
        raise ValueError("Catálogo inválido")
    conteudo = {"pack.mcmeta": ZipFile(build).read("pack.mcmeta")}
    donos = {}
    mapas = {}
    for chave, row in info.items():
        base = pasta / row["planeta"]
        for prefixo, sub, lado in [("", chave, 512), ("media/", "Níveis/Média", 256), ("baixa/", "Níveis/Baixa", 64)]:
            raw = (base / sub / (chave + ".png")).read_bytes()
            if Image.open(io.BytesIO(raw)).size != (lado, lado):
                raise ValueError(chave)
            if lado == 512:
                mapas[chave] = pixel(raw)
            conteudo[prefixo + "assets/galaxico/textures/npcs/vila/" + chave + ".png"] = raw
    with ZipFile(io.BytesIO(build.read_bytes())) as pack:
        refs = {}
        verificados = {}
        for p in sorted(pack.namelist()):
            if not p.startswith("assets/bettermodel/items/c/vila_") or not p.endswith(".json"):
                continue
            nome = Path(p).stem
            dono = max((k for k in grupos if nome.startswith(k + "_")), key=len)
            chave = grupos[dono]
            donos[dono] = chave
            def modelo(m):
                ref = m.group(1)
                if ref not in refs:
                    f = "assets/bettermodel/models/" + ref + ".json"
                    obj = json.loads(pack.read(f))
                    for tag, rid in obj["textures"].items():
                        textura = "assets/bettermodel/textures/" + rid.split(":")[1] + ".png"
                        if textura not in verificados:
                            verificados[textura] = pixel(pack.read(textura))
                        if verificados[textura] != mapas[chave]:
                            raise ValueError((ref, dono, textura))
                        obj["textures"][tag] = "galaxico:npcs/vila/" + chave
                    for e in obj["elements"]:
                        if any(x < -16 or x > 32 for x in e["from"] + e["to"]):
                            raise ValueError((dono, ref, e["from"], e["to"]))
                    data = json.dumps(obj, separators=(",",":")).encode()
                    ident = "vila/" + hashlib.sha256(data).hexdigest()[:24]
                    refs[ref] = (ident, chave)
                    conteudo["assets/galaxico/models/" + ident + ".json"] = data
                if refs[ref][1] != chave:
                    raise ValueError(ref)
                return '"galaxico:' + refs[ref][0] + '"'
            raw = pack.read(p).decode()
            conteudo[p] = re.sub(r'"bettermodel:(c/[a-z0-9_./-]+)"', modelo, raw).encode()
    if donos != grupos or set(verificados.values()) != set(mapas.values()):
        raise ValueError("Modelos incompletos")
    with ZipFile(destino, "w") as z:
        for p, data in sorted(conteudo.items()):
            z.writestr(ZipInfo(p), data, ZIP_DEFLATED)
    print(len(donos), "modelos,", len(refs), "partes,", len(mapas), "mapas por nível")


if __name__ == "__main__":
    exportar(*map(Path, sys.argv[1:]))
