"""Gera os recursos visuais do launcher a partir da identidade do Galáxico.

Fontes (cópias de ⬜ SOCIAL MEDIA\\⬜ NOVA IDENTIDADE):
    icone-planeta-bloco.png  <- "⬜ Ícone planeta-bloco.png"
    logo-principal.png       <- "⬜ Logo principal.png"
Se a identidade mudar, copie os arquivos de novo e rode este script.

Saídas: icone.png (256 px, também ícone da instalação no Minecraft Launcher),
icone.ico (exe) e cabecalho.png (logo recortado para o topo da janela).
"""
from pathlib import Path

from PIL import Image

AQUI = Path(__file__).resolve().parent


def recortar(img):
    return img.crop(img.getbbox())


def main():
    planeta = recortar(Image.open(AQUI / "icone-planeta-bloco.png").convert("RGBA"))
    lado = int(max(planeta.size) * 1.04)
    quadro = Image.new("RGBA", (lado, lado))
    quadro.paste(planeta, ((lado - planeta.width) // 2, (lado - planeta.height) // 2))
    icone = quadro.resize((256, 256), Image.LANCZOS)
    icone.save(AQUI / "icone.png", optimize=True)
    tamanhos = [16, 24, 32, 48, 64, 128, 256]
    quadros = [quadro.resize((t, t), Image.LANCZOS) for t in tamanhos]
    quadros[-1].save(AQUI / "icone.ico", sizes=[(t, t) for t in tamanhos], append_images=quadros[:-1])

    logo = recortar(Image.open(AQUI / "logo-principal.png").convert("RGBA"))
    altura = 192  # 2x a altura usada na janela a 96 dpi, para telas com escala
    logo.resize((round(logo.width * altura / logo.height), altura), Image.LANCZOS).save(AQUI / "cabecalho.png", optimize=True)
    print("icone.png, icone.ico e cabecalho.png gerados")


if __name__ == "__main__":
    main()
