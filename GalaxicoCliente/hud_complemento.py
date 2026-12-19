"""Complemento de gerar_hud para as texturas de GUI e indicadores do jogo."""
from pathlib import Path
from hashlib import sha256
from io import BytesIO
from zipfile import ZipFile
import json
from PIL import Image

def preservar_rotulos(nome, original, reduzida, escala, nx, ny):
    """Repor só as faixas tipográficas de cada glifo. Arte com amostragem do nível escolhido."""
    arq = Path(nome).stem
    mapa = nome == "assets/galaxico_rotas/textures/mapa.png"
    diario = nome.startswith("assets/galaxico_missoes_66/")
    if not (mapa or diario or arq in ("cockpit_banco","placas","leitura_esquerda","cartao_esquerda","colunas","colunas_fim")):
        return reduzida
    w,h = original.width//nx//escala,original.height//ny//escala
    areas=[]
    for n in range(nx*ny):
        x,y = n%nx*w,n//nx*h
        def texto(l,t,r,b):
            if max(0,l)<min(w,r) and max(0,t)<min(h,b):
                areas.append(tuple(int(v*escala) for v in (x+max(0,l),y+max(0,t),x+min(w,r),y+min(h,b))))
        if mapa and n<8 and (w,h)==(26,24):
            texto(2,17,24,23)
        elif diario:
            if arq=="32-36--16-0" and n<5:
                texto(31-28*n,7,121-28*n,19)
            elif arq=="32-36--176-0" and n<3:
                texto(11-28*n,14,68-28*n,20)
            elif arq in ("32-20--22-0","15-20--22-0"):
                texto(0,5,32,14)
        elif arq=="placas":
            texto(2,1,49,9)
        elif arq in ("leitura_esquerda","cartao_esquerda"):
            texto(15,2,47,11)
        elif arq=="colunas":
            texto(4,3,48,11)
        elif arq=="cockpit_banco":
            for cx in ([6,76,146] if n<3 else [41,111]):
                texto(cx-70*(n%3),0,cx+48-70*(n%3),6)
    if not areas:return reduzida
    # Nearest mantém os blocos da versão reduzida, sem recuperar detalhes da arte.
    saida=reduzida.resize(original.size, Image.Resampling.NEAREST)
    for rect in areas:
        saida.paste(original.crop(rect),rect)
    return saida

def complemento(packs, destino):
    grades = {}
    escrita = set()
    arquivos = {}
    for caminho in sorted(packs.glob("*.zip")):
        with ZipFile(caminho) as pacote:
            for nome in pacote.namelist():
                if "/font/" in nome and nome.endswith(".json") and nome.startswith("assets/galaxico"):
                    for r in json.loads(pacote.read(nome)).get("providers", []):
                        if "chars" not in r or "file" not in r:
                            continue
                        chave = "assets/" + r["file"].replace(":", "/textures/")
                        # Um PNG pode atender a várias fontes. Se uma delas escreve
                        # texto comum, nunca substituir a folha por uma miniatura.
                        if any(ch != "\0" and not (0xe000 <= ord(ch) <= 0xf8ff or 0xf0000 <= ord(ch) <= 0x10fffd)
                               for linha in r["chars"] for ch in linha):
                            escrita.add(chave)
                        grades.setdefault(chave, set()).add((len(r["chars"][0]), len(r["chars"]), r.get("height", 8)))
                if not nome.endswith(".png") or nome+".mcmeta" in pacote.NameToInfo:
                    continue
                if nome.startswith(("assets/minecraft/textures/gui/container/", "assets/minecraft/textures/gui/sprites/container/",
                                    "assets/minecraft/textures/gui/sprites/hud/", "assets/galaxico_interface/textures/font/",
                                    "assets/galaxico_propulsao/textures/font/", "assets/galaxico_manopla/textures/font/",
                                    "assets/galaxico_bosses/textures/bars/")):
                    blob = pacote.read(nome)
                    if blob.startswith(b"\x89PNG"):
                        arquivos[nome, sha256(blob).hexdigest()] = blob

    resultados = {}
    for (nome, chave), blob in arquivos.items():
        arq = Path(nome).stem
        im = Image.open(BytesIO(blob)).convert("RGBA")
        w, h = im.size
        if nome.startswith("assets/minecraft/"):
            escala = 3 if "/sprites/hud/" in nome else 4
            if min(w,h) < 8 or w % escala or h % escala or (escala == 3 and max(w,h) < 27):
                continue
            destinos = [2,1]
            nx = ny = 1
        else:
            if not (arq in {"forja_placas","forja_barras","forja_rotulos","cartao_topo","cartao_esquerda",
                    "cartao_direita","cartao_regua","leitura_corpo","leitura_esquerda","leitura_regua",
                    "instrumentos","colunas","estados","colunas_fim","estados_fim","reguas","placas","modos","barras"}
                    or arq.startswith(("cockpit_", "hud_")) or "galaxico_bosses/" in nome):
                continue
            possiveis = [(x,y,h//(y*altura)) for x,y,altura in grades.get(nome,()) if h in (2*y*altura,3*y*altura)
                         and w % x == 0 and (w//x) % (h//(y*altura)) == 0]
            if len(possiveis) != 1:
                continue
            nx,ny,escala = possiveis[0]
            destinos = [2,1]
            # Os títulos dos medidores estão desenhados no banco da cabine.
            # As grades de níveis da Manopla seguem a resolução selecionada.
            if nome in escrita or arq in {"forja_rotulos","cartao_topo","cartao_direita","estados","estados_fim",
                    "cockpit_bussola","cockpit_coordenadas","cockpit_valor"}:
                destinos = [escala,escala]
            elif arq in {"leitura_esquerda","cartao_esquerda","colunas","colunas_fim"} or "galaxico_bosses/" in nome:
                destinos = [2,2]
        custos = [w*h*4]
        for nivel, res in zip(("media","baixa"), destinos):
            arquivo = destino/nivel/(chave+".png")
            if res >= escala:
                if arquivo.is_file(): arquivo.unlink()
                custos.append(w*h*4)
                continue
            sx,sy = w//nx, h//ny
            dx,dy = sx//escala*res, sy//escala*res
            saida = Image.new("RGBA",(dx*nx,dy*ny))
            for x in range(nx):
                for y in range(ny):
                    item = im.crop((sx*x,sy*y,sx*(x+1),sy*(y+1)))
                    reduzido = item.resize((dx,dy),Image.Resampling.BOX)
                    if not nome.startswith("assets/minecraft/"):
                        # A largura de tinta determina o avanço do caractere no cliente.
                        def av(fig, fator):
                            box=fig.getchannel("A").getbbox()
                            return (2*box[2]+fator)//(2*fator) if box else 0
                        largura=av(item,escala)
                        if av(reduzido,res)>largura:
                            reduzido.paste((0,0,0,0),(largura*res,0,dx,dy))
                        if av(reduzido,res)<largura:
                            reduzido.putpixel((largura*res-1,0),(0,0,0,1))
                        assert av(reduzido,res)==largura,nome
                    saida.paste(reduzido,(dx*x,dy*y))
            saida=preservar_rotulos(nome, im, saida, escala, nx, ny)
            for compressao in (6,9,1):
                saida.save(arquivo,compress_level=compressao)
                if not 65472 <= arquivo.stat().st_size <= 65536: break
            else: raise ValueError(nome)
            custos.append(4*saida.width*saida.height)
        resultados[chave]=[nome,*custos]
    return resultados
