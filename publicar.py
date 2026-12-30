"""Publica uma versão do pacote Galáxico numa release do GitHub.

O launcher dos jogadores lê   https://github.com/<repo>/releases/latest/download/manifest.json
e baixa o que mudou. Então, para os jogadores receberem uma versão nova do mod:

    1. gere o JAR do mod:      python "F:/⬜ IA/⬜ GALAXICO/⬜ PLUGINS E MODS DESCOMPILADOS/mods/GalaxicoCliente/build.py"
    2. prepare:                python publicar.py --preparar
    3. revise, faça commit das fontes e de versao.json e envie para main
    4. publique:               python publicar.py --notas "o que mudou"

Opções:
    --entrega X.Y.Z número oficial do pacote ao reutilizar o mod com --mod e --rev
    --arch ARQUIVO  inclui o pacote verificado de dist/ e SHA256SUMS
    --preparar      sincroniza as fontes para revisão e commit, sem publicar
    --notas TEXTO   texto da release, mostrado no registro do launcher após atualizar
    --rev N         republica a mesma versão do mod com outra revisão (ex.: trocou o Sodium)
    --local PASTA   não usa o GitHub: grava manifest.json e arquivos na PASTA (teste)
    --novidades     só lista versões novas dos mods de pacote.json no Modrinth
    --mod VERSAO    reutiliza o mod versionado e o JAR em dist (ex.: 2.7.2) em vez das fontes em teste
                    (útil para lançar um launcher novo sem levar um mod ainda em teste)

Token do GitHub: variável GITHUB_TOKEN (ou GH_TOKEN), ou `gh auth login` feito antes.
"""
import argparse
import hashlib
import io
import json
import os
import re
import shutil
import subprocess
import sys
import urllib.error
import urllib.parse
import urllib.request
import zipfile
from datetime import datetime, timezone
from pathlib import Path

import build
import versionar

sys.path.insert(0, str(Path(__file__).resolve().parent / "linux"))
from galaxico import incluir_servidor

ROOT = Path(__file__).resolve().parent
UA = "galaxico-launcher-publicar/1.0"
API = "https://api.github.com"
MRPACK = "Galaxico.mrpack"  # nome fixo: releases/latest/download/Galaxico.mrpack


# ---------------------------------------------------------------- utilidades

def pedir(url, metodo="GET", corpo=None, token=None, tipo="application/json"):
    cab = {"User-Agent": UA, "Accept": "application/vnd.github+json"}
    if token:
        cab["Authorization"] = f"Bearer {token}"
    dados = None
    if corpo is not None:
        dados = corpo if isinstance(corpo, (bytes, bytearray)) else json.dumps(corpo).encode()
        cab["Content-Type"] = tipo
    req = urllib.request.Request(url, data=dados, method=metodo, headers=cab)
    try:
        with urllib.request.urlopen(req, timeout=600) as r:
            txt = r.read()
            return json.loads(txt) if txt else None
    except urllib.error.HTTPError as e:
        if e.code == 404:
            return None
        raise SystemExit(f"{metodo} {url} -> {e.code}: {e.read().decode(errors='replace')}")


def sha512(caminho):
    h = hashlib.sha512()
    with open(caminho, "rb") as f:
        for bloco in iter(lambda: f.read(1 << 20), b""):
            h.update(bloco)
    return h.hexdigest()


def nome_asset(arquivo):
    """Nome seguro para asset do GitHub (ele troca caracteres como '+')."""
    return re.sub(r"[^A-Za-z0-9._-]", "-", arquivo)


def token_github():
    t = os.environ.get("GITHUB_TOKEN") or os.environ.get("GH_TOKEN")
    if t:
        return t.strip()
    gh = shutil.which("gh") or next((p for p in (
        Path(os.environ.get("ProgramFiles", r"C:\Program Files")) / "GitHub CLI/gh.exe",
        Path(os.environ.get("LOCALAPPDATA", "")) / "Programs/GitHub CLI/gh.exe") if p.exists()), None)
    if gh:
        r = subprocess.run([str(gh), "auth", "token"], capture_output=True, text=True)
        if r.returncode == 0 and r.stdout.strip():
            return r.stdout.strip()
    raise SystemExit("Sem token do GitHub. Rode `gh auth login` ou defina GITHUB_TOKEN (permissão Contents: read and write).")


# ---------------------------------------------------------------- conteúdo

def jar_galaxico(pacote, versao=None):
    """JAR do mod em GalaxicoCliente/dist. Sem versão, usa a do fabric.mod.json (a última gerada)."""
    pasta = (ROOT / pacote["galaxico"]).resolve()
    versao = versao or json.loads((pasta / "resources/fabric.mod.json").read_bytes())["version"]
    jar = pasta / "dist" / f"galaxico-fabric-{versao}+{pacote['minecraft']}.jar"
    if not jar.exists():
        raise SystemExit(f"{jar} não existe. Rode o build.py do mod antes.")
    with zipfile.ZipFile(jar) as z:
        dentro = json.loads(z.read("fabric.mod.json"))["version"]
    if dentro != versao:
        raise SystemExit(f"{jar.name} tem versão {dentro} dentro, não {versao}. Gere o JAR de novo.")
    return versao, jar


def modrinth_versao(vid):
    v = pedir(f"https://api.modrinth.com/v2/version/{vid}")
    if not v:
        raise SystemExit(f"Versão {vid} não encontrada no Modrinth.")
    return v


def mod_modrinth(m, pacote):
    v = modrinth_versao(m["modrinth"])
    if m.get("versao") and v["version_number"] != m["versao"]:
        raise SystemExit(f"{m['id']}: pacote.json diz {m['versao']}, Modrinth diz {v['version_number']}.")
    if pacote["minecraft"] not in v["game_versions"] or "fabric" not in v["loaders"]:
        raise SystemExit(f"{m['id']} {v['version_number']} não é para Fabric {pacote['minecraft']}.")
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    numeros = [n for n in re.findall(r"\d+(?:\.\d+)+", v["version_number"]) if n != pacote["minecraft"]]
    return {
        "id": m["id"], "nome": f"{m['nome']} {numeros[0] if numeros else v['version_number']}", "arquivo": f["filename"],
        "url": f["url"], "sha512": f["hashes"]["sha512"], "sha1": f["hashes"]["sha1"], "tamanho": f["size"],
    }


def perfis_shader(zip_, niveis):
    """Ajustes de cada nível, lidos dos perfis do próprio shader."""
    with zipfile.ZipFile(io.BytesIO(zip_)) as z:
        texto = z.read("shaders/shaders.properties").decode("utf8")
    perfis = {}
    for nivel, perfil in niveis.items():
        linha = re.search(rf"(?m)^\s*profile\.{re.escape(perfil)}\s*=\s*(\S.*?)\s*$", texto)
        pares = [p.split("=", 1) for p in linha[1].split()] if linha else []
        if not pares or any(len(p) != 2 for p in pares):
            raise SystemExit(f"Perfil {perfil} do shader ausente ou em formato novo.")
        perfis[nivel] = dict(pares)
    return perfis


def shader_modrinth(m, pacote):
    v = modrinth_versao(m["modrinth"])
    if v["version_number"] != m["versao"] or pacote["minecraft"] not in v["game_versions"] or "iris" not in v["loaders"]:
        raise SystemExit(f"{m['nome']}: confira versão, Minecraft e Iris no Modrinth.")
    f = next((x for x in v["files"] if x.get("primary")), v["files"][0])
    with urllib.request.urlopen(urllib.request.Request(f["url"], headers={"User-Agent": UA}), timeout=600) as r:
        dados = r.read()
    if hashlib.sha512(dados).hexdigest() != f["hashes"]["sha512"]:
        raise SystemExit(f"SHA-512 incorreto em {f['filename']}.")
    return {"nome": f"{m['nome']} {v['version_number']}", "arquivo": f["filename"], "url": f["url"],
            "sha512": f["hashes"]["sha512"], "tamanho": f["size"], "perfis": perfis_shader(dados, m["perfis"])}


def novidades(pacote):
    for m in pacote["mods"]:
        atual = modrinth_versao(m["modrinth"])
        q = urllib.parse.urlencode({"game_versions": json.dumps([pacote["minecraft"]]), "loaders": json.dumps(["fabric"])})
        lista = pedir(f"https://api.modrinth.com/v2/project/{atual['project_id']}/version?{q}") or []
        nova = lista[0] if lista else None
        if nova and nova["id"] != atual["id"]:
            print(f"{m['nome']}: {atual['version_number']} -> {nova['version_number']}  (\"versao\": \"{nova['version_number']}\", \"modrinth\": \"{nova['id']}\")")
        else:
            print(f"{m['nome']}: {atual['version_number']} (mais recente para {pacote['minecraft']})")


def montar_manifesto(pacote, id_pacote, notas, galaxico, exe, url_de):
    versao, jar = galaxico
    mods = [{
        "id": "galaxico", "nome": f"Galáxico {versao}", "arquivo": jar.name,
        "url": url_de(jar), "sha512": sha512(jar), "sha1": hashlib.sha1(jar.read_bytes()).hexdigest(), "tamanho": jar.stat().st_size,
    }]
    mods += [mod_modrinth(m, pacote) for m in pacote["mods"]]
    man = {
        "formato": 1,
        "pacote": id_pacote,
        "publicado": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "minecraft": pacote["minecraft"],
        "fabricLoader": pacote["fabricLoader"],
        "nomeInstalacao": pacote["nomeInstalacao"],
        "javaArgs": pacote["javaArgs"],
        "notas": notas,
        "mods": mods,
        "launcher": {"versao": pacote["launcher"], "url": url_de(exe), "sha512": sha512(exe)},
    }
    if pacote.get("shader"):
        man["shader"] = shader_modrinth(pacote["shader"], pacote)
    sv = pacote.get("servidor") or {}
    if sv.get("endereco"):
        man["servidor"] = sv
    return man


def montar_mrpack(man, id_pacote):
    """Pacote no formato do Modrinth (.mrpack) para quem usa Modrinth App, Prism, ATLauncher, HMCL etc.
    Não se atualiza sozinho: é a mesma lista de mods do manifesto, para importar à mão."""
    indice = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": id_pacote,
        "name": "Galáxico",
        "summary": "Mods do servidor Galáxico: Galáxico, Fabric API, Sodium, Iris, Just Enough Items, MezzConfig, Xaero's Minimap, Xaero's World Map, Jade e Shoulder Surfing Reloaded.",
        "files": [{
            "path": f"mods/{m['arquivo']}",
            "hashes": {"sha1": m["sha1"], "sha512": m["sha512"]},
            "env": {"client": "required", "server": "unsupported"},
            "downloads": [m["url"]],
            "fileSize": m["tamanho"],
        } for m in man["mods"]],
        "dependencies": {"minecraft": man["minecraft"], "fabric-loader": man["fabricLoader"]},
    }
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as z:
        z.writestr("modrinth.index.json", json.dumps(indice, ensure_ascii=False, indent=2))
        if man.get("servidor"):
            z.writestr("overrides/servers.dat", incluir_servidor(b"", man["servidor"]["nome"], man["servidor"]["endereco"]))
    return buf.getvalue()


# ---------------------------------------------------------------- destinos

def dados_linux(pacote, linux, url):
    # Mantém o manifesto v1 intacto para todos os executáveis Windows instalados.
    return json.dumps({"versao": pacote["launcherLinux"], "url": url,
                       "sha512": sha512(linux)}, indent=2).encode()


def arquivos_arch(pacote, linux):
    arch = pacote.get("arch")
    if not arch:
        return []
    nome = arch["arquivo"]
    pasta = ROOT / "dist"
    dados = (pasta / nome).read_bytes()
    if hashlib.sha256(dados).hexdigest() != arch["sha256"]:
        raise SystemExit("O pacote do Arch mudou após a preparação.")
    # O tar do Windows precisa receber o nome relativo em diretórios Unicode.
    resultado = subprocess.run(["tar", "-xOf", nome, "usr/bin/galaxico-launcher"],
                               cwd=pasta, capture_output=True, check=True)
    if resultado.stdout != linux.read_bytes():
        raise SystemExit("O executável do pacote Arch difere do launcher Linux desta entrega.")
    soma = (arch["sha256"] + "  " + nome + "\n").encode()
    return [(nome, dados, "application/octet-stream"), ("SHA256SUMS", soma, "text/plain")]


def texturas_publicacao(pasta, galaxico):
    """Confere os ZIPs contra o catálogo da compilação do mod."""
    with zipfile.ZipFile(galaxico[1]) as jar:
        nome = "assets/galaxico/pacotes-texturas.tsv"
        esperado = set(jar.read(nome).decode().splitlines()) if nome in jar.namelist() else set()
    if not esperado and pasta is None:
        return []
    if pasta is None:
        raise SystemExit("Informe --texturas com os ZIPs de qualidade correspondentes ao mod.")
    items = json.loads((pasta / "texturas.json").read_bytes())
    obtido = set()
    arquivos = set()
    grupos = {"itens", "naves", "armaduras", "mobs", "npcs", "hud"}
    niveis = {"alta", "media", "baixa"}
    chaves = set()
    for v in items:
        categoria, nivel, arquivo = (v[k] for k in ("categoria", "nivel", "arquivo"))
        if categoria not in grupos or nivel not in niveis or arquivo != f"galaxico-texturas-{categoria}-{nivel}.zip":
            raise SystemExit(f"Nome de ZIP inválido: {arquivo!r}")
        zip_ = pasta / arquivo
        if (categoria, nivel) in chaves or arquivo in arquivos or zip_.is_symlink() or zip_.stat().st_size != v["bytes"]:
            raise SystemExit(f"Confira o catálogo de texturas em {arquivo}.")
        digest = sha512(zip_)
        if digest != v["sha512"]:
            raise SystemExit(f"SHA-512 incorreto em {arquivo}.")
        chaves.add((categoria, nivel))
        arquivos.add(arquivo)
        obtido.add(f"{categoria}\t{nivel}\t{digest}")
    if obtido != esperado or chaves != {(g, n) for g in grupos for n in niveis}:
        raise SystemExit("Os ZIPs de qualidade não correspondem ao catálogo compilado no mod.")
    return [(v, pasta / v["arquivo"]) for v in items]


def publicar_local(pasta, pacote, id_pacote, notas, galaxico, exe, linux, texturas=()):
    pasta = Path(pasta).resolve()
    pasta.mkdir(parents=True, exist_ok=True)
    for nome, dados, _ in arquivos_arch(pacote, linux):
        (pasta / nome).write_bytes(dados)
    copias = {}
    for arq in (galaxico[1], exe, linux):
        destino = pasta / nome_asset(arq.name)
        shutil.copyfile(arq, destino)
        copias[arq] = destino.as_uri()
    (pasta / "linux.json").write_bytes(dados_linux(pacote, linux, copias[linux]))
    man = montar_manifesto(pacote, id_pacote, notas, galaxico, exe, lambda a: copias[a])
    if texturas:
        for info, arq in texturas:
            shutil.copyfile(arq, pasta / info["arquivo"])
        man["texturasQualidade"] = [dict(info, url=(pasta / info["arquivo"]).as_uri()) for info, _ in texturas]
    mrpack = montar_mrpack(man, id_pacote)
    (pasta / MRPACK).write_bytes(mrpack)
    man["mrpack"] = {"url": (pasta / MRPACK).as_uri(), "sha512": hashlib.sha512(mrpack).hexdigest()}
    (pasta / "manifest.json").write_text(json.dumps(man, ensure_ascii=False, indent=2), "utf8")
    print(f"manifesto local: {pasta / 'manifest.json'}")


def conferir_destino(repo, tag, sha, token):
    ref = pedir(f"{API}/repos/{repo}/git/ref/heads/main", token=token)
    if not ref or ref["object"]["sha"] != sha:
        raise SystemExit("O commit local difere de main no GitHub. Confira o repositório e o push.")
    if pedir(f"{API}/repos/{repo}/git/ref/tags/{tag}", token=token):
        raise SystemExit(f"A tag {tag} já existe. Use outra versão ou --rev.")


def publicar_github(pacote, tag, id_pacote, notas, galaxico, exe, linux, sha, texturas=()):
    repo = pacote["repositorio"]
    token = token_github()
    if pedir(f"{API}/repos/{repo}", token=token) is None:
        raise SystemExit(f"Repositório {repo} não encontrado (ou o token não tem acesso).")
    if pedir(f"{API}/repos/{repo}/releases/tags/{tag}", token=token):
        raise SystemExit(f"A release {tag} já existe. Suba a versão do mod ou use --rev.")

    base = f"https://github.com/{repo}/releases/download/{tag}/"
    man = montar_manifesto(pacote, id_pacote, notas, galaxico, exe, lambda a: base + nome_asset(a.name))
    if texturas:
        man["texturasQualidade"] = [dict(info, url=base + info["arquivo"]) for info, _ in texturas]
    arch = arquivos_arch(pacote, linux)
    corpo = (notas or "") + "\n\n"
    if arch:
        nome = arch[0][0]
        corpo += (f"### Arch Linux\n\nBaixe o [pacote do pacman]({base}{nome}) e "
                  f"[SHA256SUMS]({base}SHA256SUMS) na mesma pasta. Execute\n\n"
                  f"~~~sh\nsha256sum -c SHA256SUMS && sudo pacman -U ./{nome}\ngalaxico-launcher\n~~~\n\n")
    corpo += (f"### Linux portátil\n\nBaixe [{linux.name}]({base}{linux.name}). "
              f"Use Python 3.9 ou superior e Tk para a janela.\n\n~~~sh\npython3 {linux.name}\n~~~\n\n"
              "### Mods do pacote\n\n")
    corpo += "\n".join(f"- {m['nome']}" for m in man["mods"])
    if man.get("shader"):
        corpo += (f"\n\nShader opcional, desligado por padrão: {man['shader']['nome']}, de EminGT, "
                  "baixado da [página oficial](https://modrinth.com/shader/complementary-unbound). Ligue em Opções avançadas.")
    corpo += ("\n\nWindows: baixe e abra o **GalaxicoLauncher.exe**. Ele instala e atualiza tudo sozinho "
              "(Minecraft Launcher oficial, Prism e outros launchers)."
              f"\n\nQuem prefere importar à mão no Modrinth App, ATLauncher ou HMCL: **{MRPACK}** (não se atualiza sozinho).")

    metadados_linux = dados_linux(pacote, linux, base + linux.name)
    conferir_destino(repo, tag, sha, token)
    if versionar.REGISTRO.read_text("utf8") != versionar.registro(pacote, tag, galaxico):
        raise SystemExit("Registro da versão alterado durante a preparação.")
    if versionar.git("rev-parse", "HEAD") != sha or versionar.git("status", "--porcelain", "--untracked-files=all"):
        raise SystemExit("O clone mudou durante a preparação. Confira o Git e tente novamente.")
    corpo += f"\n\n[Código desta versão](https://github.com/{repo}/commit/{sha})"
    rel = pedir(f"{API}/repos/{repo}/releases", "POST", {
        "tag_name": tag, "target_commitish": sha, "name": f"Galáxico {id_pacote}", "body": corpo.strip(), "draft": True,
    }, token)
    print(f"release {tag} criada como rascunho")
    try:
        mrpack = montar_mrpack(man, id_pacote)
        man["mrpack"] = {"url": base + MRPACK, "sha512": hashlib.sha512(mrpack).hexdigest()}
        manifesto_bytes = json.dumps(man, ensure_ascii=False, indent=2).encode("utf8")
        envios = [(nome_asset(galaxico[1].name), galaxico[1].read_bytes(), "application/java-archive"),
                  (exe.name, exe.read_bytes(), "application/vnd.microsoft.portable-executable"),
                  (linux.name, linux.read_bytes(), "application/octet-stream"),
                  ("linux.json", metadados_linux, "application/json"),
                  (MRPACK, mrpack, "application/x-modrinth-modpack+zip"),
                  ("manifest.json", manifesto_bytes, "application/json")] + arch
        if (hashlib.sha512(envios[0][1]).hexdigest() != man["mods"][0]["sha512"]
                or hashlib.sha512(envios[1][1]).hexdigest() != man["launcher"]["sha512"]
                or hashlib.sha512(envios[2][1]).hexdigest() != json.loads(metadados_linux)["sha512"]
                or hashlib.sha256(envios[0][1]).hexdigest() != json.loads(versionar.REGISTRO.read_bytes())["jar_sha256"]):
            raise SystemExit("Os arquivos mudaram durante a publicação.")
        def ativos():
            yield from envios
            for info, arq in texturas:
                dados = arq.read_bytes()
                if hashlib.sha512(dados).hexdigest() != info["sha512"]:
                    raise SystemExit(f"ZIP mudou durante o envio: {arq.name}.")
                yield info["arquivo"], dados, "application/zip"

        for nome, dados, tipo in ativos():
            url = f"https://uploads.github.com/repos/{repo}/releases/{rel['id']}/assets?name={urllib.parse.quote(nome)}"
            a = pedir(url, "POST", dados, token, tipo)
            if a["name"] != nome:
                raise SystemExit(f"O GitHub renomeou {nome} para {a['name']}; o manifesto ficaria errado.")
            if a.get("digest") and a["digest"] != "sha256:" + hashlib.sha256(dados).hexdigest():
                raise SystemExit(f"Hash incorreto no GitHub para {nome}.")
            print(f"  enviado {nome} ({len(dados)} bytes)")
        conferir_destino(repo, tag, sha, token)
    except BaseException:
        print("Falhou no meio: apagando o rascunho para não deixar release quebrada.")
        pedir(f"{API}/repos/{repo}/releases/{rel['id']}", "DELETE", None, token)
        raise
    # Após o PATCH, uma falha de rede pode ocultar uma publicação bem-sucedida.
    # Nunca apagar uma release que já pode estar pública.
    pedir(f"{API}/repos/{repo}/releases/{rel['id']}", "PATCH", {"draft": False, "make_latest": "true"}, token)
    ref = pedir(f"{API}/repos/{repo}/git/ref/tags/{tag}", token=token)
    if not ref or ref["object"]["sha"] != sha:
        raise SystemExit(f"Confira a release {tag} no GitHub. Não foi possível confirmar a tag em {sha}.")
    print(f"Commit confirmado: {sha}")
    print(f"\nPublicado: https://github.com/{repo}/releases/tag/{tag}")
    print(f"Link fixo do launcher: https://github.com/{repo}/releases/latest/download/GalaxicoLauncher.exe")


# ---------------------------------------------------------------- principal

def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--notas", default="")
    ap.add_argument("--entrega", help="versão oficial da entrega quando for diferente do mod")
    ap.add_argument("--arch", help="nome do pacote .pkg.tar.zst em dist")
    ap.add_argument("--rev", type=int, default=0)
    ap.add_argument("--texturas", type=Path, help="pasta dos ZIPs de qualidade e texturas.json")
    modo = ap.add_mutually_exclusive_group()
    modo.add_argument("--preparar", action="store_true")
    modo.add_argument("--local")
    modo.add_argument("--novidades", action="store_true")
    ap.add_argument("--mod", help="versão do mod já gerada em dist (padrão: a do fabric.mod.json)")
    a = ap.parse_args()

    pacote = build.ler_pacote()
    if a.novidades:
        novidades(pacote)
        return
    if not a.local and not pacote["repositorio"]:
        raise SystemExit('Defina "repositorio" (dono/nome) em pacote.json.')

    galaxico = jar_galaxico(pacote, a.mod)
    texturas = texturas_publicacao(a.texturas, galaxico)
    if a.entrega and (not a.mod or a.rev < 1 or not re.fullmatch(r"\d+\.\d+\.\d+", a.entrega)):
        ap.error("--entrega exige X.Y.Z, --mod e --rev positivo.")
    entrega = a.entrega or galaxico[0]
    if a.arch:
        versao_linux = re.escape(pacote["launcherLinux"])
        if not re.fullmatch(rf"galaxico-launcher-{versao_linux}-\d+-any\.pkg\.tar\.zst", a.arch):
            ap.error("--arch deve indicar o nome do pacote em dist da versão Linux escolhida.")
        arquivo = ROOT / "dist" / a.arch
        if not arquivo.is_file() or arquivo.is_symlink():
            ap.error("Pacote do Arch ausente ou link inesperado.")
        pacote["arch"] = {"arquivo": a.arch, "sha256": hashlib.sha256(arquivo.read_bytes()).hexdigest()}
        if a.preparar:
            arquivos_arch(pacote, build.compilar_linux())
    id_pacote = f"{entrega}+{pacote['minecraft']}" + (f"-r{a.rev}" if a.rev else "")
    tag = f"v{entrega}-mc{pacote['minecraft']}" + (f"-r{a.rev}" if a.rev else "")
    if a.preparar:
        versionar.preparar(pacote, tag, galaxico, reutilizar=a.mod is not None)
        return
    if not a.local:
        sha = versionar.validar(pacote, tag, galaxico)
    exe = build.compilar()
    linux = build.compilar_linux()

    if a.local:
        publicar_local(a.local, pacote, id_pacote, a.notas, galaxico, exe, linux, texturas)
    else:
        publicar_github(pacote, tag, id_pacote, a.notas, galaxico, exe, linux, sha, texturas)


if __name__ == "__main__":
    sys.exit(main())
