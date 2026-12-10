# Galáxico Launcher

Programa para Windows que instala o Galáxico no **Minecraft Launcher oficial** e mantém tudo atualizado sozinho.

O jogador baixa `GalaxicoLauncher.exe` e abre. O launcher:

1. lê o `manifest.json` da última release deste repositório;
2. baixa para `%APPDATA%\.galaxico\mods` o mod Galáxico, o Fabric API, o Sodium e o Iris, conferindo o SHA-512 de cada arquivo;
3. apaga as versões antigas desses mods e mantém os jars que o jogador colocou na pasta;
4. instala o Fabric Loader em `.minecraft\versions`, do mesmo jeito que o instalador oficial;
5. cria ou atualiza a instalação **Galáxico** no `launcher_profiles.json`, com pasta de jogo própria, ícone e memória;
6. coloca o servidor na lista de multijogador quando `servidor.endereco` estiver preenchido;
7. no botão **Jogar**, abre o Minecraft Launcher com a instalação Galáxico selecionada.

Quando a release traz um launcher mais novo, ele troca o próprio `.exe` e reinicia. Sem internet, ele usa a última versão instalada.

Não precisa instalar nada: o `.exe` usa o .NET Framework 4, que já vem no Windows 10 e 11. Ele não pede login nem senha, porque a conta fica com o Minecraft Launcher oficial.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `pacote.json` | Define o pacote: repositório, versão do launcher, Minecraft, Fabric Loader, memória, servidor e mods do Modrinth (id da versão) |
| `build.py` | Compila `dist\GalaxicoLauncher.exe` com o `csc` do Windows |
| `publicar.py` | Monta o `manifest.json` e publica a release no GitHub |
| `src\` | Código C# (C# 5, .NET Framework 4): `Programa`, `Instalador`, `Suporte` (rede, Fabric, perfis, servidores, autoatualização) e `Janela` |
| `recursos\` | Identidade visual (`logo-principal.png` e `icone-planeta-bloco.png`, cópias de `⬜ SOCIAL MEDIA\⬜ NOVA IDENTIDADE`), `gerar_icone.py` (gera `icone.png`, `icone.ico` e `cabecalho.png`) e o manifesto do Windows |

O visual segue a identidade do Galáxico: fundo petróleo, texto marfim, menta e verdes do bloco, âmbar no botão Jogar e Bahnschrift, com Consolas no registro. A paleta fica em `Cores`, em `src\Janela.cs`. Se a identidade mudar, copie os PNGs de novo, rode `recursos\gerar_icone.py`, suba `"launcher"` e publique.

## Publicar uma versão nova do mod

```powershell
python ..\..\mods\GalaxicoCliente\build.py
python publicar.py --notas "O que mudou nesta versão"
```

O `publicar.py` pega o JAR de `GalaxicoCliente\dist` cuja versão está no `fabric.mod.json`. Ele cria a release `v<versão>-mc<minecraft>` com o JAR, o `GalaxicoLauncher.exe` e o `manifest.json`. Os jogadores recebem a versão nova na próxima vez que abrirem o launcher.

- **Mesma versão do mod, outra mudança** (por exemplo, Sodium novo): `python publicar.py --rev 2 --notas "..."`.
- **Mods de terceiros:** `python publicar.py --novidades` lista as versões novas no Modrinth. Para usar uma delas, troque `versao` e `modrinth` em `pacote.json`, teste na instância e publique.
- **Mudou o código do launcher:** suba `"launcher"` em `pacote.json` (por exemplo, `1.0.1`). Os launchers instalados se atualizam sozinhos.
- **Teste sem GitHub:** `python publicar.py --local <pasta>`, depois `dist\GalaxicoLauncher.exe --manifesto <pasta>\manifest.json --minecraft <pasta-teste> --jogo <pasta-teste>`. Use `--sincronizar` para rodar sem janela (código de saída 0 = ok); o registro fica em `<jogo>\launcher\launcher.log`.

O token do GitHub vem de `GITHUB_TOKEN`/`GH_TOKEN` ou do `gh auth login`. Ele precisa de permissão **Contents: read and write** no repositório.

## Regras

- O repositório precisa ser **público**, porque o launcher baixa sem login. A release só pode ser publicada depois que o repositório tiver pelo menos um commit.
- Não mude `PastaJogo` nem `PerfilId` em `build.py`. Isso deixaria para trás as instalações dos jogadores.
- Não mude o formato do `manifest.json` sem subir `formato` e o launcher. Um launcher antigo que recebe um formato maior pede ao jogador para baixar o novo.
- Fabric API, Sodium e Iris são baixados direto do CDN do Modrinth e não ficam nas releases, para respeitar as licenças.
- O `.exe` não é assinado, então o Windows SmartScreen mostra um aviso na primeira vez: **Mais informações → Executar assim mesmo**.

Link fixo para os jogadores: https://github.com/RedeGalaxico/galaxico-launcher/releases/latest/download/GalaxicoLauncher.exe
