# Galáxico Launcher

Programa para Windows que instala o Galáxico no **Minecraft Launcher oficial** e mantém tudo atualizado sozinho.

O jogador baixa `GalaxicoLauncher.exe` e abre. Na primeira vez, o `.exe` baixado **se instala no PC**, sem pedir administrador:

- se copia para `%LOCALAPPDATA%\Programs\Galaxico Launcher\GalaxicoLauncher.exe`;
- cria atalhos "Galáxico Launcher" no Menu Iniciar e na Área de Trabalho;
- entra em **Configurações → Aplicativos instalados** (`HKCU\...\Uninstall\GalaxicoLauncher`), com desinstalação;
- abre a cópia instalada e fecha. O arquivo baixado pode ser apagado.

A desinstalação (`--desinstalar`) tira o programa, os atalhos e o registro. Mods, mundos e as instalações nos launchers ficam. Um `.exe` baixado mais antigo nunca rebaixa a versão instalada. `--portatil` roda sem instalar.

Depois disso, o launcher:

1. lê o `manifest.json` da última release deste repositório;
2. baixa para `%APPDATA%\.galaxico\mods` o mod Galáxico, o Fabric API, o Sodium e o Iris, conferindo o SHA-512 de cada arquivo;
3. apaga as versões antigas desses mods e mantém os jars que o jogador colocou na pasta;
4. instala o Fabric Loader em `.minecraft\versions`, do mesmo jeito que o instalador oficial;
5. cria ou atualiza a instalação **Galáxico** no `launcher_profiles.json`, com pasta de jogo própria, ícone e memória;
6. instala também nos outros launchers do computador (tabela abaixo);
7. coloca o servidor na lista de multijogador quando `servidor.endereco` estiver preenchido;
8. no botão **Jogar**, abre o launcher escolhido em **Jogar com**. A escolha fica salva em `%APPDATA%\.galaxico\launcher\preferencias.json`.

Quando a release traz um launcher mais novo, ele troca o próprio `.exe`, reinicia e avisa no registro ("O launcher se atualizou sozinho: X → Y"). Sem internet, ele usa a última versão instalada.

Não precisa instalar nada: o `.exe` usa o .NET Framework 4, que já vem no Windows 10 e 11. Ele não pede login nem senha, porque a conta fica com cada launcher.

## Launchers

Os jars do pacote ficam numa pasta só: `%APPDATA%\.galaxico\mods`. A memória vem do `-Xmx` de `javaArgs` em `pacote.json` (hoje **9G**). O launcher troca só o `-Xmx` e mantém os outros argumentos do jogador.

| Launcher | Como o Galáxico entra | Atualiza sozinho? |
|---|---|---|
| Minecraft Launcher oficial | Instalação "Galáxico" (`gameDir` = `.galaxico`) com a versão `fabric-loader-0.19.5-26.3` | Sim |
| Prism Launcher, Fjord, PollyMC, PolyMC | Instância `Galaxico` (`instance.cfg` + `mmc-pack.json`, `MaxMemAlloc=9216`), mods copiados para `minecraft\mods`. Abre com `--launch Galaxico` | Sim, sempre que o Galáxico Launcher roda |
| TLauncher, Legacy Launcher, SKlauncher, HMCL | Versão `Galaxico-26.3` em `.minecraft\versions` (cópia do perfil do Fabric com `-Dfabric.addMods=<.galaxico\mods>` e `-Xmx9G`). Legacy/TLauncher: também grava em `minecraft.gamedir` e marca `login.version` | Sim (os mods são lidos da pasta do Galáxico) |
| CurseForge | Perfil "Galáxico" em `%USERPROFILE%\curseforge\minecraft\Instances\Galáxico` (`minecraftinstance.json` no formato do app, `allocatedMemory=9216`), mods copiados para `mods`. O app pode precisar ser reaberto para mostrar o perfil | Sim, sempre que o Galáxico Launcher roda |
| Modrinth App | Importa o `Galaxico.mrpack` (o app guarda as instâncias num banco SQLite, então não dá para criar por fora) | Não: importar de novo a cada versão |
| ATLauncher, GDLauncher | Detectados; o launcher abre e mostra o `Galaxico.mrpack` para importar | Não |
| Qualquer outro | "Outro launcher" entrega o `Galaxico.mrpack` | Não |

A lista "Jogar com" mostra só os launchers instalados no computador. O Galáxico Launcher **não instala launchers**.

Detalhes que vieram da pesquisa (dez/2026):
- **Prism:**
  - Os dados ficam em `PRISMLAUNCHER_DATA_DIR`, numa pasta portátil (`UserData` ou `portable.txt` ao lado do exe) ou em `%APPDATA%\PrismLauncher`. O exe está em `HKCU\Software\PrismLauncher\InstallDir`.
  - Ele vê a instância nova sem reiniciar.
  - No Fabric de 26.x, o Prism ainda pede o componente `net.fabricmc.intermediary`, que é um stub vazio.
  - Prism, Fjord e PolyMC exigem uma conta Microsoft com o jogo. PollyMC e UltimMC aceitam conta offline.
- **Versão própria:** o `fabric.addMods` aceita pastas, separadas por `;`. O HMCL isola versões com mod (pasta de jogo `versions\<id>\`), o que não atrapalha, porque os mods vêm do `addMods`.
- **Memória nos launchers offline:** o TLauncher e parecidos têm um controle de memória global, e o deles pode prevalecer sobre o `-Xmx9G` da versão. A dica na janela pede para ajustar.
- **TLauncher:** há denúncias de spyware ou PUP (Malwarebytes, a remoção do AUR). Para jogo offline, recomende o Legacy Launcher, o SKlauncher ou o HMCL.
- **Prism 12:** pede confirmação ao importar `.mrpack` com arquivos fora do `cdn.modrinth.com`, como o nosso jar no GitHub. A instância criada pelo Galáxico Launcher evita esse aviso.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `pacote.json` | Define o pacote: repositório, versão do launcher, Minecraft, Fabric Loader, memória, servidor e mods do Modrinth (id da versão) |
| `build.py` | Compila `dist\GalaxicoLauncher.exe` com o `csc` do Windows |
| `publicar.py` | Monta o `manifest.json` e publica a release no GitHub |
| `src\` | Código C# (C# 5, .NET Framework 4): `Programa`, `Instalador`, `Alvos` (um por launcher), `Suporte` (rede, Fabric, perfis, memória, servidores, autoatualização) e `Janela` |
| `recursos\` | Identidade visual (`logo-principal.png` e `icone-planeta-bloco.png`, cópias de `⬜ SOCIAL MEDIA\⬜ NOVA IDENTIDADE`), `gerar_icone.py` (gera `icone.png`, `icone.ico` e `cabecalho.png`) e o manifesto do Windows |

O visual segue a identidade do Galáxico: fundo petróleo, texto marfim, menta e verdes do bloco, âmbar no botão Jogar e Bahnschrift, com Consolas no registro. A paleta fica em `Cores`, em `src\Janela.cs`. Se a identidade mudar, copie os PNGs de novo, rode `recursos\gerar_icone.py`, suba `"launcher"` e publique.

## Publicar uma versão nova do mod

```powershell
python ..\..\mods\GalaxicoCliente\build.py
python publicar.py --notas "O que mudou nesta versão"
```

O `publicar.py` pega o JAR de `GalaxicoCliente\dist` cuja versão está no `fabric.mod.json`. Ele cria a release `v<versão>-mc<minecraft>` com o JAR, o `GalaxicoLauncher.exe` e o `manifest.json`. Os jogadores recebem a versão nova na próxima vez que abrirem o launcher.

- **Mesma versão do mod, outra mudança** (por exemplo, Sodium novo): `python publicar.py --rev 2 --notas "..."`.
- **Launcher novo sem levar um mod ainda em teste:** `python publicar.py --mod 2.3.1 --rev N --notas "..."`. Ele usa um JAR já gerado em `GalaxicoCliente\dist`.
- Cada release leva `GalaxicoLauncher.exe`, o JAR do mod, `manifest.json` e `Galaxico.mrpack`. Os links fixos usam `releases/latest/download/<arquivo>`.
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
