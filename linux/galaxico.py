"""Galáxico Launcher para Linux. Apenas biblioteca padrão do Python."""
import argparse
import errno
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import time
import urllib.error
import urllib.request
import zipfile
import uuid
from datetime import datetime, timezone
from dataclasses import dataclass
from pathlib import Path
from http.client import HTTPException

HOME = Path.home()
DADOS = Path(os.environ.get("XDG_DATA_HOME") or HOME / ".local/share")
BASE = DADOS / "galaxico"
INSTALADO = BASE / "GalaxicoLauncher-Linux.pyz"
ATALHO = DADOS / "applications/br.com.redegalaxico.Launcher.desktop"
PACOTE = Path(sys.argv[0]).resolve()
SISTEMA = PACOTE == Path("/usr/bin/galaxico-launcher")


def recurso(nome):
    with zipfile.ZipFile(PACOTE) as z:
        return z.read(nome)


def ler(p, padrao=None):
    return json.loads(p.read_bytes()) if p.exists() else padrao


def gravar(p, dados, modo=0o600):
    if not isinstance(dados, bytes):
        dados = (json.dumps(dados, ensure_ascii=False, indent=2) + "\n").encode()
    p.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=p.parent) as d:
        temp = Path(d) / "novo"
        temp.write_bytes(dados)
        temp.chmod(modo)
        temp.replace(p)


def numero(v):
    return tuple(map(int, v.split(".")))


def instalar():
    if INSTALADO.exists() and PACOTE != INSTALADO:
        with zipfile.ZipFile(INSTALADO) as z:
            anterior = json.loads(z.read("config.json"))["versao"]
        if numero(anterior) > numero(json.loads(recurso("config.json"))["versao"]):
            raise ValueError("Já existe uma versão mais recente no menu.")
    if PACOTE != INSTALADO:
        gravar(INSTALADO, PACOTE.read_bytes(), 0o755)
    icone = BASE / "icone.png"
    gravar(icone, recurso("icone.png"))
    caminho = str(INSTALADO).replace("%", "%%")
    caminho = re.sub(r'(["\\$\x60])', r'\\\1', caminho).replace("\\", "\\\\")
    gravar(ATALHO, (f'[Desktop Entry]\nType=Application\nName=Galáxico Launcher\n'
                    f'Exec=python3 "{caminho}"\nIcon={icone}\nTerminal=false\nCategories=Game;\n').encode())
    return "Galáxico Launcher instalado no menu de aplicativos."


PRISM = {"prism": "prismlauncher", "fjord": "fjordlauncher", "polymc": "polymc", "pollymc": "pollymc"}
VERSOES = {"tlauncher": "TLauncher", "legacy": "Legacy Launcher", "sklauncher": "SKlauncher", "hmcl": "HMCL"}


@dataclass
class Alvo:
    id: str
    nome: str
    pasta: Path
    comando: list

    @property
    def prism(self):
        return self.id.split("-")[0] in PRISM

    @property
    def importar(self):
        return self.id.split("-")[0] in ("modrinth", "atlauncher", "gdlauncher", "arquivo")


def detectar():
    alvos = {}
    apps = HOME / ".var/app"
    flats = set()
    if shutil.which("flatpak"):
        try:
            flats = set(subprocess.check_output(["flatpak", "list", "--app", "--columns=application"],
                                                 text=True, timeout=5, stderr=subprocess.DEVNULL).split())
        except (OSError, subprocess.SubprocessError):
            pass
    sinal_tl = (HOME / ".tlauncher/tlauncher-2.0.properties").is_file() or any(
        (HOME / ".minecraft" / nome).exists() for nome in ("TlauncherProfiles.json", "TLauncherProfiles.json"))
    if sinal_tl or shutil.which("tlauncher") or shutil.which("TLauncher"):
        alvos["tlauncher"] = alvo_tlauncher()
    prism = Path(os.environ.get("PRISMLAUNCHER_DATA_DIR") or DADOS / "PrismLauncher")
    for chave, nome, cmds, app, nativo, rel in (
        ("prism", "Prism Launcher", ["prismlauncher"], "org.prismlauncher.PrismLauncher",
         prism, "data/PrismLauncher"),
        ("oficial", "Minecraft Launcher", ["minecraft-launcher"], "com.mojang.Minecraft",
         HOME / ".minecraft", ".minecraft"),
        ("modrinth", "Modrinth App", ["ModrinthApp", "modrinth-app", "modrinth"], "com.modrinth.ModrinthApp",
         DADOS / "ModrinthApp", "data/ModrinthApp"),
        ("atlauncher", "ATLauncher", ["atlauncher", "ATLauncher"], "com.atlauncher.ATLauncher",
         DADOS / "ATLauncher", "data/ATLauncher"),
    ):
        cmd = next(([c] for c in cmds if shutil.which(c)), [])
        so_tlauncher = chave == "oficial" and "tlauncher" in alvos and not (nativo / "launcher_profiles.json").exists()
        if cmd or nativo.is_dir() and not so_tlauncher:
            alvos[chave] = Alvo(chave, nome, nativo, cmd)
        if app in flats or (apps / app / rel).is_dir():
            k = chave + "-flatpak"
            alvos[k] = Alvo(k, nome + " · Flatpak", apps / app / rel,
                            ["flatpak", "run", app] if app in flats else [])
    for chave, nome in (("fjord", "FjordLauncher"), ("polymc", "PolyMC"), ("pollymc", "PollyMC"),
                        ("gdlauncher", "GDLauncher")):
        pasta = DADOS / nome if chave != "gdlauncher" else HOME / ".config/gdlauncher_carbon"
        cmd = next(([c] for c in (PRISM.get(chave, chave), nome, chave + "_carbon") if shutil.which(c)), [])
        if pasta.is_dir() or cmd:
            alvos[chave] = Alvo(chave, nome, pasta, cmd)
    for chave, sinal in (("legacy", ".tlauncher/legacy.properties"), ("sklauncher", ".minecraft/sklauncher"),
                         ("hmcl", ".hmcl")):
        a = alvo_versoes(chave)
        if a.comando or (HOME / sinal).exists():
            alvos[chave] = a
    for raiz in (HOME / "Documents/curseforge/minecraft", HOME / "curseforge/minecraft"):
        if (raiz / "Instances").is_dir():
            comando = next(([c] for c in ("curseforge", "CurseForge") if shutil.which(c)), [])
            alvos["curseforge"] = Alvo("curseforge", "CurseForge", raiz, comando)
            break
    alvos["arquivo"] = Alvo("arquivo", "Outro launcher · exportar .mrpack", BASE, [])
    return alvos


def abrir_url(url, local=False):
    if not (url.startswith("https://") or local and url.startswith("file:")):
        raise ValueError("Endereço de download inválido.")
    req = urllib.request.Request(url, headers={"User-Agent": "GalaxicoLauncher-Linux"})
    return urllib.request.urlopen(req, timeout=60)


def hash_arquivo(p):
    h = hashlib.sha512()
    with p.open("rb") as f:
        for bloco in iter(lambda: f.read(1024 * 1024), b""):
            h.update(bloco)
    return h.hexdigest()


def baixar(item, destino, local=False, progresso=None):
    esperado = item["sha512"]
    if not re.fullmatch("[0-9a-f]{128}", esperado):
        raise ValueError("SHA-512 inválido.")
    if destino.is_file() and not destino.is_symlink() and hash_arquivo(destino) == esperado:
        return
    destino.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destino.parent) as d:
        temp = Path(d) / "download"
        with abrir_url(item["url"], local) as resposta, temp.open("wb") as f:
            total = int(getattr(resposta, "headers", {}).get("Content-Length") or 0)
            while bloco := resposta.read(1024 * 1024):
                f.write(bloco)
                if progresso and total:
                    progresso(min(1, f.tell() / total))
        if hash_arquivo(temp) != esperado:
            raise ValueError(f"SHA-512 incorreto em {destino.name}. Tente de novo.")
        temp.replace(destino)


def nome_jar(nome):
    if not re.fullmatch(r"[\w.+-]+\.jar", nome) or nome.startswith("."):
        raise ValueError("Nome de mod inválido.")
    return nome


def sincronizar_mods(jogo, mods, local, log, etapa):
    pasta = jogo / "mods"
    controle = jogo / "launcher/galaxico-mods.json"
    if jogo.is_symlink() or pasta.is_symlink() or controle.parent.is_symlink():
        raise ValueError("Confira os links na pasta da instância antes de atualizar.")
    antigos = ler(controle, {})
    novos = {nome_jar(m["arquivo"]): m["sha512"] for m in mods}
    if not novos or len(novos) != len(mods) or not any(m["id"] == "galaxico" for m in mods):
        raise ValueError("Lista de mods incompleta ou duplicada.")
    pasta.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=pasta) as d:
        for i, item in enumerate(mods):
            nome = item["arquivo"]
            p = pasta / nome
            rotulo = "Conferindo " + item["nome"]
            etapa("Conferindo os arquivos do jogo…", i / len(mods))
            log(rotulo)
            if p.is_symlink():
                raise ValueError(f"Link inesperado em {p}")
            if p.exists():
                atual = hash_arquivo(p)
                if atual == novos[nome]:
                    continue
                if atual != antigos.get(nome):
                    raise ValueError(f"Guarde o arquivo modificado antes de continuar: {p}")
            rotulo = "Baixando " + item["nome"]
            log(rotulo)
            etapa(rotulo, i / len(mods))
            baixar(item, Path(d) / nome, local, lambda f: etapa(rotulo, (i + f) / len(mods)))
        # Só troca a instalação após validar todos os downloads.
        for p in Path(d).iterdir():
            p.replace(pasta / p.name)
    for nome in antigos.keys() - novos.keys():
        p = pasta / nome_jar(nome)
        if p.is_file() and not p.is_symlink() and hash_arquivo(p) == antigos[nome]:
            p.unlink()
    gravar(controle, novos)
    etapa("Mods conferidos", 1)


MEMORIA_PADRAO = 7168


def ram_do_pc():
    """RAM do PC em GB, arredondada. Zero se não der para saber."""
    try:
        return round(os.sysconf("SC_PAGE_SIZE") * os.sysconf("SC_PHYS_PAGES") / 2**30)
    except (AttributeError, OSError, ValueError):
        return 0


def memoria(args, chave, padrao):
    m = re.search(rf"-{chave}(\d+)([mMgG])\b", args)
    return int(m[1]) * (1024 if m[2].lower() == "g" else 1) if m else padrao


def memoria_perfil(jogo, pacote, atuais=None):
    """Troca o heap pelo escolhido no launcher, ou pelo padrão do pacote, e mantém os outros argumentos."""
    escolhida = ler_memoria(jogo)
    if atuais is None and not escolhida:
        return pacote
    args = re.sub(r"(?:^|\s)(?:-Xm[xs]\S+|-Dgalaxico\.memoria=\S+)", "", atuais or pacote).strip()
    inicio = memoria(pacote, "Xms", 256)
    limite = escolhida or memoria(pacote, "Xmx", MEMORIA_PADRAO)
    return f"{args} -Xms{min(inicio, limite)}M -Xmx{limite}M".strip()


def pasta_prism(alvo):
    """Pasta da instância e pasta do jogo dentro dela, criadas ou não."""
    raiz = alvo.pasta
    cfg = raiz / (PRISM[alvo.id.split("-")[0]] + ".cfg")
    if not cfg.is_file():
        cfg = raiz / "prismlauncher.cfg"
    diretorio = "instances"
    if cfg.is_file():
        for linha in cfg.read_text("utf8").splitlines():
            if linha.startswith("InstanceDir=") and linha[12:].strip():
                diretorio = linha[12:].strip()
                break
    inst = raiz / Path(diretorio).expanduser() / "Galaxico"
    jogo = inst / "minecraft"
    if not jogo.exists() and (inst / ".minecraft").exists():
        jogo = inst / ".minecraft"
    return inst, jogo


def configurar_prism(alvo, man, local, log, etapa):
    raiz = alvo.pasta
    inst, jogo = pasta_prism(alvo)
    if inst.is_symlink():
        raise ValueError("A pasta Galaxico é um link. Confira sua instalação.")
    arquivo = inst / "instance.cfg"
    if arquivo.exists() and not (jogo / "launcher/galaxico-mods.json").is_file():
        raise ValueError(f"Já existe uma instância Galaxico não gerenciada. Confira a pasta {inst}")
    linhas = arquivo.read_text("utf8").splitlines() if arquivo.exists() else []
    args = memoria_perfil(jogo, man["javaArgs"])
    valores = dict(InstanceType="OneSix", name="Galáxico", iconKey="galaxico",
                   OverrideMemory="true", MinMemAlloc=memoria(args, "Xms", 256),
                   MaxMemAlloc=memoria(args, "Xmx", MEMORIA_PADRAO))
    if not arquivo.exists():
        valores.update(OverrideJavaArgs="true", JvmArgs=re.sub(r"-Xm[sx]\d+[mMgG]", "", args).strip())
    linhas = [l for l in linhas if l != "[General]" and l.partition("=")[0] not in valores]
    conteudo = ["[General]", *[f"{k}={v}" for k, v in valores.items()], *linhas]
    mc = man["minecraft"]
    componentes = [dict(uid="net.minecraft", version=mc, important=True),
                   dict(uid="net.fabricmc.intermediary", version=mc, dependencyOnly=True),
                   dict(uid="net.fabricmc.fabric-loader", version=man["fabricLoader"])]
    sincronizar_mods(jogo, man["mods"], local, log, etapa)
    gravar(raiz / "icons/galaxico.png", recurso("icone.png"))
    gravar(inst / "mmc-pack.json", dict(formatVersion=1, components=componentes))
    gravar(arquivo, ("\n".join(conteudo) + "\n").encode())
    return jogo


def pasta_tlauncher():
    """Lê só o caminho da instalação. O TLauncher mantém as contas separadas."""
    props = HOME / ".tlauncher/tlauncher-2.0.properties"
    if not props.is_file():
        return HOME / ".minecraft"
    dados = props.read_bytes()
    try:
        texto = dados.decode("utf-8-sig")
    except UnicodeDecodeError:
        texto = dados.decode("latin1")
    # java.util.Properties permite escapes Unicode e espaços protegidos.
    linhas = re.findall(r"(?m)^[ \t]*minecraft\.gamedir[ \t]*(?:[=:]|[ \t])[ \t]*(.*)$", texto)
    if not linhas or not linhas[-1].strip():
        return HOME / ".minecraft"
    valor = re.sub(r"\\u([0-9A-Fa-f]{4})|\\(.)",
                   lambda m: chr(int(m[1], 16)) if m[1] else m[2], linhas[-1].strip())
    return Path(valor).expanduser()


def alvo_tlauncher(pasta=None):
    comando = next(([c] for c in ("tlauncher", "TLauncher") if shutil.which(c)), [])
    return Alvo("tlauncher", "TLauncher", pasta if pasta is not None else pasta_tlauncher(), comando)


def alvo_versoes(chave, pasta=None):
    if chave == "tlauncher":
        return alvo_tlauncher(pasta)
    comandos = {"legacy": ("legacy-launcher", "legacylauncher"), "sklauncher": ("sklauncher", "SKlauncher"),
                "hmcl": ("hmcl", "HMCL")}
    cmd = next(([c] for c in comandos[chave] if shutil.which(c)), [])
    return Alvo(chave, VERSOES[chave], pasta or HOME / ".minecraft", cmd)


def perfil_fabric(mc, loader, log):
    # Usa a receita original do Fabric, mesmo se o TLauncher reescrever o perfil após uma partida.
    identificador = f"fabric-loader-{loader}-{mc}"
    cache = BASE / "fabric" / (identificador + ".json")
    perfil = ler(cache)
    if perfil is None:
        log(f"Preparando Fabric {loader}")
        with abrir_url(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{loader}/profile/json") as f:
            perfil = json.load(f)
    if (perfil.get("id") != identificador or perfil.get("inheritsFrom") != mc
            or perfil.get("mainClass") != "net.fabricmc.loader.impl.launch.knot.KnotClient"
            or not any(lib.get("name") == "net.fabricmc:fabric-loader:" + loader
                       for lib in perfil.get("libraries", []))):
        raise ValueError("O perfil do Fabric não corresponde à versão solicitada.")
    if not cache.exists():
        gravar(cache, perfil)
    return perfil


def configurar_curseforge(alvo, man, local, log, etapa):
    # Mesmo formato de minecraftinstance.json de AlvoCurseForge em src/Alvos.cs.
    jogo = alvo.pasta / "Instances/Galáxico"
    arquivo = jogo / "minecraftinstance.json"
    controle = jogo / "launcher/galaxico-mods.json"
    # Uma transferência interrompida pode deixar apenas a pasta mods vazia.
    if (jogo.is_symlink() or arquivo.is_symlink() or controle.is_symlink()
            or (jogo.exists() and not controle.is_file() and
                any(p.name != "mods" or not p.is_dir() or p.is_symlink() or any(p.iterdir()) for p in jogo.iterdir()))):
        raise ValueError(f"Confira a instância Galáxico já existente em {jogo}.")
    mc, loader = man["minecraft"], man["fabricLoader"]
    fabric = perfil_fabric(mc, loader, log)
    for lib in fabric["libraries"]:
        lib["url"] = "https://fabricmc.forgecdn.net/"
    fabric["arguments"] = dict(game=[], jvm=fabric.get("arguments", {}).get("jvm", []))
    base = dict(forgeVersion=loader, name=f"fabric-{loader}-{mc}", type=4, installMethod=4,
                downloadUrl=f"https://fabricmc.forgecdn.net/net/fabricmc/fabric-loader/{loader}/fabric-loader-{loader}.jar",
                filename=f"fabric-loader-{loader}.jar", latest=True, recommended=True,
                versionJson=json.dumps(fabric), minecraftVersion=mc,
                librariesInstallLocation="{0}libraries/net/fabricmc/fabric-loader/" + loader)
    dados = ler(arquivo)
    if dados is None:
        agora = datetime.now(timezone.utc).isoformat().replace("+00:00", "Z")
        dados = dict(name="Galáxico", gameTypeID=432, guid=str(uuid.uuid4()), isUnlocked=True,
                     isValid=True, isVanilla=False, isEnabled=True, installDate=agora,
                     installedAddons=[], installedGamePrerequisites=[], modpackOverrides=[], cachedScans=[],
                     playedCount=0, timePlayed=0, projectID=0, fileID=0, preferenceReleaseType=1,
                     syncProfile=dict(PreferenceEnabled=False, PreferenceAutoSync=True, SyncProfileID=0))
    icone = jogo / "galaxico.png"
    dados.update(baseModLoader=base, gameVersion=mc, installPath=str(jogo) + "/",
                 isMemoryOverride=True, allocatedMemory=memoria(memoria_perfil(jogo, man["javaArgs"]), "Xmx", MEMORIA_PADRAO),
                 memoryAllocatedType=1, profileImagePath=str(icone))
    sincronizar_mods(jogo, man["mods"], local, log, etapa)
    gravar(icone, recurso("icone.png"))
    gravar(arquivo, dados)
    return jogo


def configurar_versoes(alvo, man, local, log, etapa):
    mc, loader = man["minecraft"], man["fabricLoader"]
    raiz = alvo.pasta
    if not raiz.is_absolute() or not raiz.is_dir():
        raise ValueError(f"Confira a pasta do {alvo.nome} ou informe --launcher {alvo.id} --minecraft PASTA.")
    nome = "Galaxico-" + mc
    versoes = raiz / "versions"
    jogo = versoes / nome
    arquivo = jogo / (nome + ".json")
    controle = jogo / "launcher/galaxico-mods.json"
    if versoes.is_symlink() or jogo.is_symlink() or arquivo.is_symlink():
        raise ValueError(f"Confira os links na pasta de versões do {alvo.nome}.")
    if arquivo.exists() and not controle.is_file():
        raise ValueError(f"Versão pessoal já existente em {arquivo}. Preserve-a antes de sincronizar.")
    perfil = perfil_fabric(mc, loader, log)
    perfil["id"] = nome
    args = perfil.setdefault("arguments", {})
    args.setdefault("game", [])
    # O TLauncher pode iniciar o cliente na pasta global em vez da pasta do perfil.
    jvm = [a for a in args.get("jvm", []) if not isinstance(a, str)
           or not a.startswith(("-Dfabric.modsFolder=", "-Dfabric.addMods="))]
    heap = memoria_perfil(jogo, man["javaArgs"])
    jvm = [a for a in jvm if not isinstance(a, str) or not a.startswith(("-Xms", "-Xmx"))]
    jvm += [f"-Xms{memoria(heap, 'Xms', 256)}M", f"-Xmx{memoria(heap, 'Xmx', MEMORIA_PADRAO)}M"]
    args["jvm"] = jvm + ["-Dfabric.modsFolder=" + str(jogo / "mods")]
    log(f"Instalando em {jogo / 'mods'}")
    sincronizar_mods(jogo, man["mods"], local, log, etapa)
    gravar(arquivo, perfil)
    return jogo


def diagnostico_tlauncher(alvo):
    """Confere arquivos e marcações do Fabric sem expor o conteúdo dos logs."""
    man = ler(BASE / "manifesto-tlauncher.json")
    if not man:
        raise ValueError("Sincronize o TLauncher antes de conferir a instalação.")
    nome = "Galaxico-" + man["minecraft"]
    jogo = alvo.pasta / "versions" / nome
    perfil = ler(jogo / (nome + ".json"), {})
    jvm = perfil.get("arguments", {}).get("jvm", [])
    print(f"Perfil {nome} em {jogo}")
    if "-Dfabric.modsFolder=" + str(jogo / "mods") not in jvm:
        print("Perfil ausente ou modificado. Feche o TLauncher e sincronize novamente.")
    logs = [p / "logs/latest.log" for p in (jogo, alvo.pasta) if (p / "logs/latest.log").is_file()]
    texto = ""
    if logs:
        ultimo = max(logs, key=lambda p: p.stat().st_mtime)
        with ultimo.open(encoding="utf8", errors="replace") as f:
            texto = f.read(1024 * 1024)
        print(f"Último log consultado: {ultimo}")
        sinal = re.search(r"\[GX_CACHE\] Pilha local conferida (\d+)", texto)
        print(f"Texturas conferidas pelo mod: {sinal[1]}." if sinal else "Sem confirmação das texturas no log.")
    for item in man["mods"]:
        p = jogo / "mods" / nome_jar(item["arquivo"])
        estado = "confere" if p.is_file() and hash_arquivo(p) == item["sha512"] else "ausente ou diferente"
        achou = re.search(r"(?m)^\s*-\s+" + re.escape(item["id"]) + r"\s+\S+", texto)
        print(f"{item['nome']} — arquivo {estado}, " +
              ("listado pelo Fabric no log" if achou else "sem confirmação no log"))


def configurar_oficial(alvo, man, local, log, etapa):
    mc, loader = man["minecraft"], man["fabricLoader"]
    versao = f"fabric-loader-{loader}-{mc}"
    raiz = alvo.pasta
    jogo = raiz / "galaxico"
    # O Flatpak monta a pasta persistente no HOME de dentro da sandbox.
    visivel = HOME / ".minecraft/galaxico" if alvo.id == "oficial-flatpak" else jogo
    arquivo = raiz / "launcher_profiles.json"
    dados = ler(arquivo, {"version": 3})
    perfil = dados.setdefault("profiles", {}).setdefault("galaxico", {})
    if perfil and perfil.get("gameDir") != str(visivel):
        raise ValueError("Já existe um perfil galaxico com outra pasta de jogo.")
    destino = raiz / "versions" / versao / (versao + ".json")
    if not destino.is_file():
        log("Preparando o Fabric Loader")
        with abrir_url(f"https://meta.fabricmc.net/v2/versions/loader/{mc}/{loader}/profile/json") as f:
            fabric = json.load(f)
        if fabric.get("id") != versao or fabric.get("inheritsFrom") != mc:
            raise ValueError("Perfil do Fabric incompatível.")
        gravar(destino, fabric)
    if ler(destino).get("id") != versao:
        raise ValueError(f"Confira o perfil do Fabric em {destino}")
    sincronizar_mods(jogo, man["mods"], local, log, etapa)
    perfil.update(name="Galáxico", type="custom", lastVersionId=versao, gameDir=str(visivel),
                  javaArgs=memoria_perfil(jogo, man["javaArgs"], perfil.get("javaArgs") or man["javaArgs"]))
    if arquivo.exists() and not arquivo.with_suffix(".antes-do-galaxico").exists():
        gravar(arquivo.with_suffix(".antes-do-galaxico"), arquivo.read_bytes())
    gravar(arquivo, dados)
    return jogo


class SemRedirecionar(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def abrir_textura(chave):
    # No máximo duas tentativas por parte ausente, exclusivamente pela rota limitada do Worker.
    url = f"https://packs.redegalaxico.com.br/packs/{chave}.zip"
    pedido = urllib.request.Request(url, headers={"User-Agent": "GalaxicoLauncher-Linux"})
    return urllib.request.build_opener(SemRedirecionar()).open(pedido, timeout=60)


def textura_valida(p, sha, tamanho):
    return (not p.is_symlink() and p.is_file() and p.stat().st_size == tamanho
            and hash_arquivo(p) == sha)


def cache_minecraft(raiz, chave, sha, tamanho):
    downloads = raiz / "downloads"
    if downloads.is_dir() and not downloads.is_symlink():
        for sub in downloads.iterdir():
            if not sub.is_symlink() and sub.is_dir() and textura_valida(sub / chave, sha, tamanho):
                return sub / chave
    return None


def copiar_textura(origem, destino, sha, tamanho, vincular):
    destino.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destino.parent) as d:
        temp = Path(d) / "parte"
        if vincular:
            try:
                os.link(origem, temp)
            except OSError:
                pass  # Sistemas de arquivos diferentes.
        if not temp.exists():
            shutil.copyfile(origem, temp)
            if not textura_valida(temp, sha, tamanho):
                raise ValueError("Cópia local de textura inválida.")
        temp.replace(destino)


def baixar_textura(destino, chave, sha, tamanho, progresso):
    destino.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destino.parent) as d:
        temp = Path(d) / "parte"
        assinatura = hashlib.sha512()
        with abrir_textura(chave) as resposta, temp.open("wb") as f:
            while bloco := resposta.read(1024 * 1024):
                if f.tell() + len(bloco) > tamanho:
                    raise ValueError("Textura maior que o tamanho previsto.")
                assinatura.update(bloco)
                f.write(bloco)
                progresso(f.tell() / tamanho)
        if temp.stat().st_size < tamanho:
            raise OSError("O download foi interrompido.")
        if temp.stat().st_size != tamanho or assinatura.hexdigest() != sha:
            raise ValueError(f"Tamanho ou SHA-512 incorreto em {chave}.zip.")
        temp.replace(destino)


NIVEIS = {"alta": "Alta", "media": "Média", "baixa": "Baixa"}
MODELOS = {"naves": "Naves", "naves.agulha": "Agulha", "naves.vagalume": "Vaga-Lume"}
TEXTURAS = {"texturas.naves": "Naves", "texturas.armaduras": "Armaduras", "texturas.itens": "Itens",
            "texturas.mobs": "Criaturas", "texturas.npcs": "Moradores", "texturas.hud": "Telas e bancadas"}
FAMILIAS = MODELOS | TEXTURAS


def ler_impacto():
    return json.loads(recurso("impacto.json"))


def formatar_mib(valor, casas=0):
    return f"{valor / 1048576:,.{casas}f}".translate(str.maketrans(",.", ".,")) + " MiB"


def estimativas_qualidade():
    dados = ler_impacto()
    estimativas = {}
    somas = [0, 0, 0]
    for grupo in ("texturas", "modelos"):
        for item in dados[grupo]:
            tamanhos = [n["bytes"] for n in item["niveis"]]
            estimativas[item["id"]] = [formatar_mib(n, int(grupo == "modelos")) for n in tamanhos]
            if grupo == "modelos":
                somas = [a + b for a, b in zip(somas, tamanhos)]
    estimativas["naves"] = [formatar_mib(n, 1) for n in somas]
    return estimativas


def arquivo_qualidade(raiz):
    arquivo = raiz / "launcher/qualidade.properties"
    if any(p.is_symlink() for p in (raiz, arquivo.parent, arquivo)):
        raise ValueError(f"Confira os links em {raiz}.")
    return arquivo


def linhas_qualidade(raiz):
    """Linhas do arquivo da instância. Sem ele, vale a escolha geral do launcher, guardada em BASE."""
    for pasta in (raiz, BASE):
        arquivo = arquivo_qualidade(pasta)
        if arquivo.is_file():
            return arquivo.read_text("utf-8").splitlines()
    return []


def ler_opcoes(raiz):
    pares = (linha.partition("=") for linha in linhas_qualidade(raiz))
    return {chave.strip(): valor.strip() for chave, igual, valor in pares if igual}


def ler_qualidade(raiz):
    lidas = {k: v for k, v in ler_opcoes(raiz).items() if k in FAMILIAS and v in NIVEIS}
    return {"naves": "alta", **lidas}


def ler_renderizacao(raiz):
    return "compativel" if ler_opcoes(raiz).get("renderizacao") == "compativel" else "auto"


def ler_memoria(raiz):
    """Máximo escolhido em MB. Zero quando vale o padrão do pacote."""
    dados = ler_opcoes(raiz)
    valor = dados.get("memoria.mb", "")
    if valor.isascii() and valor.isdigit() and 1024 <= int(valor) <= 1024 * 1024:
        return int(valor)
    return 5120 if dados.get("memoria.perfil") == "5g" else 0  # perfil das versões antigas


SHADERS = {"desligado": "Desligados", "leve": "Leve", "medio": "Médio", "alto": "Alto"}


def ler_shader(raiz):
    """Vazio se o jogador nunca escolheu: nesse caso o launcher não toca no Iris."""
    valor = ler_opcoes(raiz).get("shader")
    return valor if valor in SHADERS else ""


def aplicar_shader(jogo, alvo, info, local, offline, log, etapa):
    """Mesmas regras de src/Shaders.cs. Só mexe no Iris quando a opção mudou ou o pacote trocou o ZIP."""
    escolha, revisao = ler_shader(jogo), ler_opcoes(jogo).get("shader.revisao", "")
    if not info or not escolha:
        return
    ligado = escolha != "desligado"
    pastas = [jogo] + ([alvo.pasta] if alvo.id in VERSOES and alvo.pasta != jogo else [])
    try:
        nome = info["arquivo"]
        if not re.fullmatch(r"[\w.+ -]+\.zip", nome) or nome.startswith("."):
            raise ValueError("Manifesto com nome de shader inválido.")
        for pasta in pastas:
            packs, iris, marca = pasta / "shaderpacks", pasta / "config/iris.properties", pasta / "launcher/shader.txt"
            if any(p.is_symlink() for p in (packs, packs / nome, iris.parent, iris, marca)):
                continue
            feito = marca.read_text("utf-8").splitlines() if marca.is_file() else []
            mesma = len(feito) == 2 and feito[0] == revisao
            anterior = feito[1] if len(feito) == 2 else ""
            if ligado:
                if offline and (not (packs / nome).is_file() or hash_arquivo(packs / nome) != info["sha512"]):
                    raise OSError("Falta baixar o arquivo.")
                if not offline:
                    baixar(info, packs / nome, local, lambda f: etapa("Baixando " + info["nome"], f))
            if mesma and (not ligado or anterior == nome):
                continue
            linhas = iris.read_text("utf-8").splitlines() if iris.is_file() else []
            opcoes = packs / (nome + ".txt")
            if ligado and mesma:
                # Só o ZIP mudou. Quem trocou de shader dentro do jogo continua com o dele.
                if "shaderPack=" + anterior in linhas:
                    if (packs / (anterior + ".txt")).is_file() and not opcoes.exists():
                        gravar(opcoes, (packs / (anterior + ".txt")).read_bytes(), 0o644)
                    trocar_linha(linhas, "shaderPack", nome)
                    gravar(iris, ("\n".join(linhas) + "\n").encode(), 0o644)
            else:
                if ligado:
                    ajustes = opcoes.read_text("utf-8").splitlines() if opcoes.is_file() else []
                    for chave, valor in info.get("perfis", {}).get(escolha, {}).items():
                        trocar_linha(ajustes, chave, valor)
                    gravar(opcoes, ("\n".join(ajustes) + "\n").encode(), 0o644)
                    trocar_linha(linhas, "shaderPack", nome)
                if ligado or linhas:
                    trocar_linha(linhas, "enableShaders", "true" if ligado else "false")
                    gravar(iris, ("\n".join(linhas) + "\n").encode(), 0o644)
                log(f"{info['nome']} ligado no nível {SHADERS[escolha].lower()}." if ligado else "Shaders desligados.")
            gravar(marca, f"{revisao}\n{nome if ligado else anterior}\n".encode())
    except (KeyError, OSError, ValueError, HTTPException) as erro:
        log(f"Shader: {erro} O jogo abre com a configuração anterior.")


def trocar_linha(linhas, chave, valor):
    for i, linha in enumerate(linhas):
        if linha.startswith(chave + "="):
            linhas[i] = f"{chave}={valor}"
            return
    linhas.append(f"{chave}={valor}")


def memoria_marcada(raiz):
    """O valor saiu da conta do launcher. Sem a marca, foi o jogador que escolheu."""
    return "memoria.automatica" in ler_opcoes(raiz)


def salvar_qualidade(raiz, opcoes, renderizacao=None, memoria_mb=None, automatica=False, shader=None):
    arquivo = arquivo_qualidade(raiz)
    linhas = [l for l in linhas_qualidade(raiz) if l.partition("=")[0].strip() not in FAMILIAS]
    linhas.extend(f"{k}={v}" for k, v in opcoes.items() if k in FAMILIAS and v in NIVEIS)
    if renderizacao is not None:
        anterior = ler_renderizacao(raiz)
        linhas = [l for l in linhas if l.partition("=")[0].strip() != "renderizacao"]
        if anterior != renderizacao:
            linhas = [l for l in linhas if l.partition("=")[0].strip() != "renderizacao.revisao"]
            linhas.append(f"renderizacao.revisao={os.urandom(16).hex()}")
        linhas.append(f"renderizacao={renderizacao}")
    if memoria_mb is not None:
        linhas = [l for l in linhas if l.partition("=")[0].strip()
                  not in ("memoria.perfil", "memoria.mb", "memoria.automatica")]
        if memoria_mb and memoria_mb != MEMORIA_PADRAO:
            linhas.append(f"memoria.mb={memoria_mb}")
        if automatica:
            linhas.append("memoria.automatica=sim")
    if shader is not None and shader != (ler_shader(raiz) or "desligado"):
        linhas = [l for l in linhas if l.partition("=")[0].strip() not in ("shader", "shader.revisao")]
        linhas += [f"shader={shader}", f"shader.revisao={os.urandom(16).hex()}"]
    gravar(arquivo, ("\n".join(linhas) + "\n").encode())


# Níveis gerais. Mesmas regras de src/Niveis.cs. Na Média, só cai o que passa de 500 MiB no alto.
PESAM_MUITO = ("texturas.itens", "texturas.hud", "texturas.armaduras")
DESCRICAO = {"alta": "Tudo no máximo.",
             "media": "Naves, moradores e criaturas no máximo. O resto fica mais leve.",
             "baixa": "Tudo no mínimo, o mais leve possível.",
             "personalizada": "Cada parte como você deixou nas opções avançadas."}
REQUISITO = {"alta": "Para PC com 16 GB de RAM e placa de vídeo de 4 GB.",
             "media": "Para PC com 12 GB de RAM, ou 16 GB sem placa de vídeo.",
             "baixa": "Para PC com 8 GB de RAM, ou se o jogo estiver travando.", "personalizada": ""}


def opcoes_nivel(nivel):
    return {k: "alta" if nivel == "media" and k not in PESAM_MUITO else nivel for k in ("naves", *TEXTURAS)}


def nivel_atual(opcoes):
    naves = opcoes.get("naves", "alta")
    if any(opcoes.get(k, naves) != naves for k in ("naves.agulha", "naves.vagalume")):
        return "personalizada"
    return next((n for n in NIVEIS if all(opcoes.get(k, "alta") == v for k, v in opcoes_nivel(n).items())),
                "personalizada")


def necessidade(opcoes):
    """GB de heap para o conjunto de texturas."""
    ordem = list(NIVEIS)
    total = sum(item["niveis"][ordem.index(opcoes.get(item["id"], "alta"))]["bytes"]
                for item in ler_impacto()["texturas"]) // 1048576
    return 5 if total <= 1000 else 6 if total <= 2300 else 7


def limite_memoria(ram):
    """Máximo seguro em GB. Zero quando a RAM é desconhecida."""
    return 0 if ram <= 0 else ram - 4 if ram >= 9 else 5 if ram == 8 else 4


def memoria_automatica(necessario, ram):
    return min(necessario, limite_memoria(ram) or necessario) * 1024


def aplicar_nivel(raiz, nivel, ram):
    """Grava o nível e a memória que combina. A escolhida à mão só muda se for menor que a necessária."""
    opcoes = opcoes_nivel(nivel)
    ideal = memoria_automatica(necessidade(opcoes), ram)
    trocar = memoria_marcada(raiz) or ler_memoria(raiz) < ideal
    salvar_qualidade(raiz, opcoes, memoria_mb=ideal if trocar else None, automatica=trocar)


def video_mb():
    """Memória da maior placa, lida só neste computador para sugerir um nível. Zero se não der para saber."""
    maior, integrado = 0, False
    for placa in Path("/sys/class/drm").glob("card[0-9]/device"):
        try:
            integrado |= (placa / "vendor").read_text().strip() == "0x8086"
            maior = max(maior, int((placa / "mem_info_vram_total").read_text()) // 1048576)
        except (OSError, ValueError):
            pass
    if shutil.which("nvidia-smi"):
        try:
            saida = subprocess.check_output(["nvidia-smi", "--query-gpu=memory.total", "--format=csv,noheader,nounits"],
                                            text=True, timeout=3, stderr=subprocess.DEVNULL)
            maior = max(maior, *(int(n) for n in saida.split() if n.isdigit()))
        except (OSError, ValueError, TypeError, subprocess.SubprocessError):
            pass
    return maior or int(integrado)


def recomendar(ram, video):
    """Zero é desconhecido. Menos de 2 GB de vídeo é tratado como integrado, que divide a RAM com o jogo."""
    integrado = 0 < video < 1900
    if ram > 0 and (ram < 11 or integrado and ram < 14):
        return "baixa"
    if ram == 0 or ram < 15 or 0 < video < 3800:
        return "media"
    return "alta"


def pasta_jogo(alvo):
    """Pasta do Galáxico já instalado nesse launcher, ou None."""
    if alvo.importar:
        return None
    if alvo.id == "curseforge":
        pastas = [alvo.pasta / "Instances/Galáxico"]
    elif alvo.id in VERSOES:
        pastas = sorted((alvo.pasta / "versions").glob("Galaxico-*"), reverse=True)
    elif alvo.prism:
        pastas = [pasta_prism(alvo)[1]]
    else:
        pastas = [alvo.pasta / "galaxico"]
    return next((p for p in pastas if (p / "launcher/galaxico-mods.json").is_file()), None)


def pastas_qualidade(alvo):
    """Onde gravar: a escolha geral e a instalação do launcher selecionado, se ela já existe."""
    jogo = pasta_jogo(alvo)
    pastas = [BASE] + ([jogo] if jogo else [])
    if jogo and alvo.id in VERSOES and alvo.pasta != jogo:
        pastas.append(alvo.pasta)
    return pastas


def herdar_qualidade(alvo):
    """Uma instalação nova recebe a escolha geral, porque o mod só lê a pasta do jogo."""
    geral = arquivo_qualidade(BASE)
    if not geral.is_file():
        return
    jogo = pasta_jogo(alvo)
    for pasta in pastas_qualidade(alvo)[1:]:
        arquivo = arquivo_qualidade(pasta)
        if not arquivo.exists():
            gravar(arquivo, (arquivo_qualidade(jogo) if arquivo_qualidade(jogo).is_file() else geral).read_bytes())


def ler_preferencias():
    try:
        return ler(BASE / "preferencias.json", {})
    except (OSError, ValueError):
        return {}


def gravar_preferencia(chave, valor):
    gravar(BASE / "preferencias.json", {**ler_preferencias(), chave: valor})


def explicar(erro):
    """Troca o erro técnico por uma frase com o que fazer. O original fica no registro."""
    if isinstance(erro, urllib.error.HTTPError):
        return f"O servidor de downloads recusou o pedido (código {erro.code}). Tente de novo em alguns minutos."
    if isinstance(erro, PermissionError):
        return "O sistema não deixou gravar na pasta do jogo. Confira as permissões e tente de novo."
    if isinstance(erro, OSError) and erro.errno == errno.ENOSPC:
        return "O disco está cheio. Libere cerca de 3 GB e tente de novo."
    if isinstance(erro, (urllib.error.URLError, TimeoutError, ConnectionError, HTTPException)):
        return "Sem conexão com a internet. Confira a rede e tente de novo."
    if isinstance(erro, (KeyError, json.JSONDecodeError)):
        return "O servidor respondeu algo inesperado. Tente de novo em alguns minutos."
    return str(erro)


def variantes_textura(jogo, alvo, man, local, offline, log, etapa):
    catalogo = {(v["categoria"], v["nivel"]): v for v in man.get("texturasQualidade", [])}
    if not catalogo:
        return True
    escolhas = ler_qualidade(jogo)
    pasta = jogo / "launcher/variantes-texturas"
    extra = alvo.pasta / "launcher/variantes-texturas" if alvo.id in VERSOES and alvo.pasta != jogo else None
    prontas = 0
    for i, chave in enumerate(TEXTURAS):
        categoria = chave.split(".", 1)[1]
        nivel = escolhas.get(chave, "alta")
        rotulo = f"Texturas: {TEXTURAS[chave].lower()}, qualidade {NIVEIS[nivel].lower()}"
        etapa(rotulo, i / len(TEXTURAS))
        try:
            item = catalogo[categoria, nivel]
            sha = item["sha512"]
            if not re.fullmatch("[0-9a-f]{128}", sha) or not 0 < item["bytes"] <= 2147483648:
                raise ValueError("Assinatura do ZIP inválida.")
            zip_ = pasta / (sha + ".zip")
            if any(p.is_symlink() for p in (pasta.parent, pasta, zip_)):
                raise ValueError("Link inesperado na pasta de texturas.")
            if offline and (not zip_.is_file() or hash_arquivo(zip_) != sha):
                raise OSError("ZIP escolhido ainda não está no cache.")
            if not offline:
                baixar(item, zip_, local, lambda f: etapa(rotulo, (i + f) / len(TEXTURAS)))
            if zip_.stat().st_size != item["bytes"]:
                raise ValueError("Tamanho do ZIP diferente do manifesto.")
            if extra is not None:
                espelho = extra / zip_.name
                if any(p.is_symlink() for p in (extra.parent, extra, espelho)):
                    raise ValueError("Link inesperado na pasta do jogo.")
                if not espelho.is_file() or (not espelho.samefile(zip_) and hash_arquivo(espelho) != sha):
                    extra.mkdir(parents=True, exist_ok=True)
                    with tempfile.TemporaryDirectory(dir=extra) as temp:
                        vinculo = Path(temp) / zip_.name
                        try:
                            os.link(zip_, vinculo)
                        except OSError:
                            shutil.copyfile(zip_, vinculo)
                        vinculo.replace(espelho)
            prontas += 1
        except (KeyError, OSError, ValueError, HTTPException) as erro:
            log(f"{rotulo}. {erro} O Minecraft aplicará a qualidade durante a abertura.")
    log(f"Texturas por qualidade verificadas: {prontas}/{len(TEXTURAS)}.")
    return prontas == len(TEXTURAS)


def texturas(jogo, alvo, config, log, etapa, online):
    partes = config["texturas"]
    if not partes:
        return True
    # Pilha.java procura launcher/packs no gameDir real. Launchers de versões
    # podem usar a raiz configurada mesmo com os mods na pasta da versão.
    raizes = [jogo]
    if alvo.id in VERSOES and alvo.pasta != jogo:
        raizes.append(alvo.pasta)
    total = len(partes)
    prontas = copiadas = baixadas = 0
    try:
        for raiz in raizes:
            if any(p.is_symlink() for p in (raiz, raiz / "launcher", raiz / "launcher/packs")):
                raise ValueError(f"Confira os links em {raiz}.")
        for i, (chave, sha, tamanho) in enumerate(partes):
            if not re.fullmatch("[a-f0-9]{40}", chave) or not re.fullmatch("[a-f0-9]{128}", sha) or tamanho <= 0:
                raise ValueError("Assinatura de textura inválida.")
            rotulo = f"Texturas do Galáxico {i+1}/{total}"
            etapa(rotulo, i / total)
            caminhos = [raiz / "launcher/packs" / (chave + ".zip") for raiz in raizes]
            if any(p.is_symlink() for p in caminhos):
                raise ValueError("Link inesperado na pasta de texturas.")
            origem = next((p for p in caminhos if textura_valida(p, sha, tamanho)), None)
            if origem is None:
                for raiz in raizes:
                    cache = cache_minecraft(raiz, chave, sha, tamanho)
                    if cache:
                        copiar_textura(cache, caminhos[0], sha, tamanho, False)
                        origem = caminhos[0]
                        copiadas += 1
                        break
            if origem is None:
                if not online:
                    continue
                log(f"Baixando texturas do Galáxico {i+1}/{total}")
                origem = caminhos[0]
                progresso = lambda f: etapa(rotulo, (i + f) / total)
                try:
                    baixar_textura(origem, chave, sha, tamanho, progresso)
                except (OSError, ValueError, HTTPException) as erro:
                    # Recusa da rota (cota) e arquivo diferente não são repetidos.
                    if isinstance(erro, ValueError) or getattr(erro, "code", 500) < 500:
                        log(f"Textura {i+1}/{total} não baixou. {erro}")
                        continue
                    time.sleep(1.5)
                    try:
                        baixar_textura(origem, chave, sha, tamanho, progresso)
                    except (OSError, ValueError, HTTPException) as de_novo:
                        log(f"Textura {i+1}/{total} não baixou. {de_novo}")
                        continue
                baixadas += 1
            for p in caminhos:
                if p != origem and not (p.is_file() and (p.samefile(origem) or textura_valida(p, sha, tamanho))):
                    copiar_textura(origem, p, sha, tamanho, True)
            prontas += 1
            etapa(rotulo, (i+1) / total)
    except (OSError, ValueError, HTTPException) as erro:
        log(f"Pré-carga interrompida. {erro}")
    log(f"Texturas do Galáxico verificadas {prontas}/{total}. "
        f"Reaproveitadas do Minecraft {copiadas}, baixadas {baixadas}.")
    if prontas < total:
        log("Pré-carga incompleta. Clique em Verificar arquivos para tentar de novo ou baixe as texturas ao entrar.")
    return prontas == total


def atualizar_launcher(config, log, manual=False):
    if PACOTE != INSTALADO and not manual:
        return
    try:
        base = config["manifesto"].rsplit("/", 1)[0]
        with abrir_url(base + "/linux.json") as f:
            info = json.load(f)
        versao = info["versao"]
        if numero(versao) > numero(config["versao"]):
            if PACOTE != INSTALADO:
                dica = "Use o pacote da nova versão com pacman." if SISTEMA else "Baixe a nova versão portátil."
                log(f"Launcher {versao} disponível. {dica}")
                return
            log("Atualizando o Galáxico Launcher")
            with tempfile.TemporaryDirectory(dir=BASE) as d:
                novo = Path(d) / "novo.pyz"
                baixar(info, novo)
                with zipfile.ZipFile(novo) as z:
                    if json.loads(z.read("config.json"))["versao"] != info["versao"] or z.testzip():
                        raise ValueError("Build Linux inválida.")
                novo.chmod(0o755)
                novo.replace(INSTALADO)
            os.execv(sys.executable, [sys.executable, str(INSTALADO), *sys.argv[1:]])
        else:
            log(f"Launcher conferido. Instalado {config['versao']}, versão publicada {versao}.")
    except (OSError, ValueError, KeyError, zipfile.BadZipFile):
        log("Launcher: não foi possível consultar ou instalar a atualização.")


def garantir_escala_gui(jogo):
    arquivo = jogo / "options.txt"
    if arquivo.is_symlink():
        return
    atual = arquivo.read_bytes().decode("utf-8") if arquivo.is_file() else ""
    chave = r"(?m)^(\ufeff?)guiScale:[^\r\n]*"
    novo, encontrados = re.subn(chave, r"\g<1>guiScale:3", atual)
    if not encontrados:
        quebra = "\r\n" if "\r\n" in atual else "\n"
        if atual.lstrip("\ufeff") and not atual.endswith("\n"):
            novo += quebra
        novo += "guiScale:3" + quebra
    if novo != atual:
        gravar(arquivo, novo.encode("utf-8"))


def incluir_servidor(b, nome, endereco):
    """Devolve o servers.dat com o servidor no topo, ou None se ele já está na lista. Arquivo ilegível gera ValueError."""
    p = 0

    def ler_bytes(n):
        nonlocal p
        if n < 0 or p + n > len(b):
            raise ValueError("Lista de servidores incompleta.")
        p += n
        return b[p-n:p]

    def inteiro(n=4):
        return int.from_bytes(ler_bytes(n), "big", signed=n == 4)

    def texto():
        return ler_bytes(inteiro(2)).decode("utf-8", "replace")

    def pular(tipo, nivel=0):
        if nivel > 64:
            raise ValueError("Formato de lista desconhecido.")
        if tipo in (1, 2, 3, 4, 5, 6):
            ler_bytes((1, 2, 4, 8, 4, 8)[tipo-1])
        elif tipo in (7, 11, 12):
            ler_bytes(inteiro() * {7: 1, 11: 4, 12: 8}[tipo])
        elif tipo == 8:
            texto()
        elif tipo == 9:
            elemento, n = inteiro(1), inteiro()
            if n > 0 and elemento == 0:
                raise ValueError("Formato de lista desconhecido.")
            for _ in range(n):
                pular(elemento, nivel + 1)
        elif tipo == 10:
            while t := inteiro(1):
                texto()
                pular(t, nivel + 1)
        else:
            raise ValueError("Formato de lista desconhecido.")

    def campo(tipo, chave):
        chave = chave.encode()
        return bytes([tipo]) + len(chave).to_bytes(2, "big") + chave

    def valor(t):
        return len(t.encode()).to_bytes(2, "big") + t.encode()

    b = b or bytes([10, 0, 0, 0])
    if inteiro(1) != 10:
        raise ValueError("Formato de lista desconhecido.")
    texto()
    inicio, total = None, 0
    while True:
        antes, tipo = p, inteiro(1)
        if not tipo:
            if inicio is None:
                inicio = corte = antes
            break
        if (texto(), tipo) != ("servers", 9):
            pular(tipo)
            continue
        inicio, elemento, total = antes, inteiro(1), inteiro()
        corte = p
        if total > 0 and elemento != 10:
            raise ValueError("Formato de lista desconhecido.")
        for _ in range(total):
            while tipo := inteiro(1):
                if (texto(), tipo) != ("ip", 8):
                    pular(tipo)
                elif texto().strip().lower() == endereco.lower():
                    return None
    item = (campo(8, "name") + valor(nome) + campo(8, "ip") + valor(endereco)
            + campo(1, "acceptTextures") + b"\x01\x00")
    return (b[:inicio] + campo(9, "servers") + bytes([10]) + (max(total, 0) + 1).to_bytes(4, "big")
            + item + b[corte:])


def garantir_servidor(jogo, servidor, log):
    endereco = (servidor or {}).get("endereco")
    arquivo = jogo / "servers.dat"
    if not endereco or arquivo.is_symlink():
        return
    try:
        novo = incluir_servidor(arquivo.read_bytes() if arquivo.is_file() else b"", servidor.get("nome") or "Galáxico", endereco)
        if novo:
            gravar(arquivo, novo)
            log(f"Servidor {endereco} adicionado à lista de multijogador.")
    except (OSError, ValueError) as erro:
        log(f"Lista de servidores mantida como estava. Para entrar, adicione {endereco} em Multijogador. {erro}")


@dataclass
class Instalacao:
    alvo: Alvo
    pasta: Path
    manifesto: dict
    offline: bool
    comando: list
    dica: str
    texturas_prontas: bool

    def abrir(self):
        if self.alvo.importar and shutil.which("xdg-open"):
            abrir_pasta(self.pasta)
        if not self.alvo.importar:
            garantir_escala_gui(self.pasta)
        if self.comando:
            subprocess.Popen(self.comando)


def abrir_pasta(pasta):
    subprocess.Popen(["xdg-open", str(pasta)])


def preparar(config, alvo, manifesto, log=print, etapa=lambda texto, fracao: None):
    def trecho(de, ate):
        """Cada parte ocupa um pedaço da barra, que só anda para a frente."""
        return lambda texto, fracao: etapa(texto, (de or -1) if fracao < 0 else de + (ate-de) * fracao)
    mods = trecho(0, 0.4)
    etapa("Procurando atualizações…", -1)
    local = manifesto is not None
    cache = BASE / ("manifesto-" + alvo.id + ".json")
    offline = False
    if local:
        man = json.loads(manifesto.read_bytes())
    else:
        log("Manifesto: " + config["manifesto"])
        try:
            with abrir_url(config["manifesto"]) as f:
                man = json.load(f)
        except OSError:
            if not cache.exists():
                raise
            man = ler(cache)
            offline = True
            log("Sem conexão. Conferindo o pacote instalado.")
    if man["formato"] != 1 or not all(re.fullmatch(r"\d[\w.-]*", man[k]) for k in ("minecraft", "fabricLoader")):
        raise ValueError("Manifesto incompatível. Baixe o launcher mais recente.")
    etapa("Preparando " + alvo.nome + "…", -1)
    cmd = list(alvo.comando)
    if alvo.importar:
        destino = BASE / "Galaxico.mrpack"
        baixar(man["mrpack"], destino, local, lambda f: etapa("Baixando Galaxico.mrpack", f))
        dica = f"Importe o arquivo {destino} no launcher escolhido."
        destino = destino.parent
    elif alvo.id == "curseforge":
        destino = configurar_curseforge(alvo, man, local, log, mods)
        dica = ("No CurseForge, abra Minecraft e clique em Jogar no perfil Galáxico. "
                "Se ele não aparecer, feche e abra o CurseForge de novo.")
    elif alvo.id in VERSOES:
        destino = configurar_versoes(alvo, man, local, log, mods)
        dica = f"Selecione {destino.name} no {alvo.nome}. Se necessário, feche e reabra o {alvo.nome}."
    elif alvo.prism:
        destino = configurar_prism(alvo, man, local, log, mods)
        if cmd:
            cmd += ["--launch", "Galaxico"]
        dica = f"Selecione a instância Galáxico no {alvo.nome}."
    else:
        destino = configurar_oficial(alvo, man, local, log, mods)
        dica = "Selecione Galáxico no Minecraft Launcher."
    log("Pasta do jogo: " + str(destino))
    prontas = False
    if alvo.importar:
        log("Importação .mrpack sem acesso à pasta do jogo. As texturas serão oferecidas pelo servidor.")
    else:
        garantir_escala_gui(destino)
        garantir_servidor(destino, man.get("servidor"), log)
        herdar_qualidade(alvo)
        aplicar_shader(destino, alvo, man.get("shader"), local, offline, log, trecho(0.4, 0.42))
        prontas = texturas(destino, alvo, config, log, trecho(0.4, 0.75), online=not (offline or local))
        prontas = variantes_textura(destino, alvo, man, local, offline, log, trecho(0.75, 1)) and prontas
    if not local:
        gravar(cache, man)
        gravar_preferencia("alvo", alvo.id)
    log(f"Pacote {man['pacote']} conferido.")
    return Instalacao(alvo, destino, man, offline, cmd, dica, prontas)


def sincronizar(config, alvo, manifesto, jogar, log=print):
    inst = preparar(config, alvo, manifesto, log)
    if jogar:
        inst.abrir()
    return f"{inst.manifesto['pacote']}{' · offline' if inst.offline else ''}  ·  {inst.dica}"


def main():
    config = json.loads(recurso("config.json"))
    ap = argparse.ArgumentParser(description="Galáxico Launcher para Linux")
    ap.add_argument("--versao", action="version", version=config["versao"])
    modo = ap.add_mutually_exclusive_group()
    for acao in ("listar", "sincronizar", "jogar", "instalar", "desinstalar"):
        modo.add_argument("--" + acao, action="store_true")
    modo.add_argument("--diagnostico-tlauncher", action="store_true", help="confere os JARs e o último log do Fabric")
    ap.add_argument("--minecraft", type=Path, help="pasta do jogo que contém versions/")
    ap.add_argument("--launcher", help="identificador mostrado por --listar")
    ap.add_argument("--manifesto", type=Path, help="manifesto de teste em disco")
    a = ap.parse_args()
    if SISTEMA and (a.instalar or a.desinstalar):
        ap.error("O pacman gerencia esta instalação. Use sudo pacman -U para atualizar ou sudo pacman -R galaxico-launcher para remover.")
    if a.instalar:
        print(instalar())
        return
    if a.desinstalar:
        for p in (INSTALADO, ATALHO, BASE / "icone.png"):
            p.unlink(missing_ok=True)
        print("Atalho e launcher removidos. Suas instalações foram preservadas.")
        return
    if a.diagnostico_tlauncher:
        a.launcher = "tlauncher"
    if a.minecraft and a.launcher not in VERSOES:
        ap.error("Use --minecraft com --launcher tlauncher, legacy, sklauncher ou hmcl.")
    alvos = detectar()
    if a.launcher in VERSOES:
        alvos[a.launcher] = alvo_versoes(a.launcher, a.minecraft.expanduser().absolute() if a.minecraft else None)
    if a.diagnostico_tlauncher:
        diagnostico_tlauncher(alvos["tlauncher"])
        return
    if a.listar:
        for k, alvo in alvos.items():
            print(k, "·", alvo.nome)
        return
    escolha = a.launcher or ler_preferencias().get("alvo")
    if a.launcher and escolha not in alvos:
        ap.error("Launcher não detectado. Use --listar para consultar os disponíveis.")
    if escolha not in alvos:
        escolha = next(iter(alvos))
    if a.sincronizar or a.jogar:
        if not a.manifesto:
            atualizar_launcher(config, print)
        print(sincronizar(config, alvos[escolha], a.manifesto, a.jogar))
    else:
        try:
            import tkinter as tk
            from janela import janela
        except ImportError:
            ap.error("Instale o Tk para Python 3 ou use --listar e --jogar --launcher ID.")
        try:
            janela(tk, config, alvos, escolha, a.manifesto)
        except tk.TclError as e:
            ap.error(f"{e}. Sem interface gráfica, use --sincronizar ou --jogar.")
