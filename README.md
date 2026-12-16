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

Os jars do pacote ficam numa pasta só: `%APPDATA%\.galaxico\mods`. A memória vem do `-Xmx` de `javaArgs` em `pacote.json` (hoje **6G**). O launcher troca só o `-Xmx` e mantém os outros argumentos do jogador.

| Launcher | Como o Galáxico entra | Atualiza sozinho? |
|---|---|---|
| Minecraft Launcher oficial | Instalação "Galáxico" (`gameDir` = `.galaxico`) com a versão `fabric-loader-0.19.5-26.3` | Sim |
| Prism Launcher, Fjord, PollyMC, PolyMC | Instância `Galaxico` (`instance.cfg` + `mmc-pack.json`, `MaxMemAlloc=9216`), mods copiados para `minecraft\mods`. Abre com `--launch Galaxico` | Sim, sempre que o Galáxico Launcher roda |
| TLauncher, Legacy Launcher, SKlauncher, HMCL | Versão `Galaxico-26.3` em `.minecraft\versions` (cópia do perfil do Fabric com `-Dfabric.addMods=<.galaxico\mods>` e `-Xmx6G`). Legacy/TLauncher: também grava em `minecraft.gamedir` e marca `login.version` | Sim (os mods são lidos da pasta do Galáxico) |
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
- **Memória nos launchers offline:** o TLauncher e parecidos têm um controle de memória global, e o deles pode prevalecer sobre o `-Xmx6G` da versão. A dica na janela pede para ajustar.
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

## Código e publicação

[GalaxicoCliente/](GalaxicoCliente/) contém o código Java, o script de compilação e os recursos do mod que acompanham o launcher. [versao.json](versao.json) identifica a tag, as versões e o SHA-256 do JAR. As [fontes da 2.7.2](https://github.com/RedeGalaxico/galaxico-launcher/tree/f6e514dbb61c69f8ca5da3d49cfaf29e6360d24b/GalaxicoCliente) foram recuperadas depois da publicação. As tags anteriores à adoção deste fluxo continuam nos commits originais.

O desenvolvimento do mod ocorre no projeto externo indicado em `pacote.json`. O script de compilação depende do ambiente do Galáxico, com Java 25, ECJ, Fabric API, perfis locais do Minecraft e ferramentas dos plugins. A cópia neste repositório é para revisão e histórico. Faça as alterações no projeto de origem. Use Python 3.12 ou mais recente.

### Preparar, revisar e enviar

Compile e teste a versão escolhida. Na pasta do launcher, execute os comandos abaixo. O preparo usa o classpath da compilação local, recompila em pasta temporária, compara classes e recursos com o JAR e atualiza a cópia pública. Revise também os arquivos novos antes de adicioná-los ao Git. Inclua as mudanças do próprio launcher quando houver.

```powershell
python "F:/⬜ IA/⬜ GALAXICO/⬜ PLUGINS E MODS DESCOMPILADOS/mods/GalaxicoCliente/build.py"
python publicar.py --preparar
git status --short
git diff
git add -A -- GalaxicoCliente versao.json
git diff --cached --stat
git commit -m "Descreva a mudança e a versão"
git push origin main
```

### Publicar a entrega aprovada

Use os mesmos argumentos de versão nas duas etapas. O publicador exige a árvore limpa, o registro correspondente ao JAR e o mesmo commit em `main` no GitHub. Ele cria a release nesse SHA, inclui o link do código e confere a tag. Em caso de falha depois do envio, confira o estado no GitHub antes de repetir.

```powershell
python publicar.py --notas "O que mudou nesta versão"
```

O `publicar.py` pega o JAR de `GalaxicoCliente\dist` cuja versão está no `fabric.mod.json`. Ele cria a release `v<versão>-mc<minecraft>` com o JAR, o `GalaxicoLauncher.exe` e o `manifest.json`. Os jogadores recebem a versão nova na próxima vez que abrirem o launcher.

- **Mesma versão do mod, outra mudança** (por exemplo, Sodium novo). Passe `--rev 2` tanto ao preparar quanto ao publicar. Cada revisão gera um novo registro e commit.
- **Launcher novo sem levar um mod em teste**. Passe `--mod 2.7.2 --rev 1` nas duas etapas, ajustando a versão e a revisão. O preparo reutiliza a cópia versionada e exige o JAR correspondente em `dist`.
- Cada release leva `GalaxicoLauncher.exe`, o JAR do mod, `manifest.json` e `Galaxico.mrpack`. Os links fixos usam `releases/latest/download/<arquivo>`.
- **Mods de terceiros:** `python publicar.py --novidades` lista as versões novas no Modrinth. Para usar uma delas, troque `versao` e `modrinth` em `pacote.json`, teste na instância e publique.
- **Mudou o código do launcher:** suba `"launcher"` em `pacote.json` (por exemplo, `1.0.1`). Os launchers instalados se atualizam sozinhos.
- **Teste sem GitHub:** `python publicar.py --local <pasta>`, depois `dist\GalaxicoLauncher.exe --manifesto <pasta>\manifest.json --minecraft <pasta-teste> --jogo <pasta-teste>`. Use `--sincronizar` para rodar sem janela (código de saída 0 = ok); o registro fica em `<jogo>\launcher\launcher.log`.

O token do GitHub vem de `GITHUB_TOKEN`/`GH_TOKEN` ou do `gh auth login`. Ele precisa de permissão **Contents: read and write** no repositório.

## Regras

- O repositório precisa ser **público**, porque o launcher baixa sem login. Cada release deve apontar para o commit enviado com suas fontes e seu registro de versão.
- Não mude `PastaJogo` nem `PerfilId` em `build.py`. Isso deixaria para trás as instalações dos jogadores.
- Não mude o formato do `manifest.json` sem subir `formato` e o launcher. Um launcher antigo que recebe um formato maior pede ao jogador para baixar o novo.
- Fabric API, Sodium e Iris são baixados direto do CDN do Modrinth e não ficam nas releases, para respeitar as licenças.
- O `.exe` não é assinado, então o Windows SmartScreen mostra um aviso na primeira vez: **Mais informações → Executar assim mesmo**.

Link fixo para os jogadores: https://github.com/RedeGalaxico/galaxico-launcher/releases/latest/download/GalaxicoLauncher.exe

## Pré-carga do cliente 2.10.10

O launcher 1.4.0 verifica cada ZIP por tamanho e SHA-512 em %APPDATA%\.galaxico\launcher\packs. Quando falta uma parte, procura no cache do Minecraft e do CurseForge antes de baixar do domínio oficial. Se a pré-carga falhar, o servidor ainda oferece a pilha na entrada. O mod usa a ordem e os SHA-1 dos oito ZIPs para confirmar a carga. A importação manual do mrpack não realiza a etapa do executável.

Quando mudar a pilha, sincronize as partes de src/Recursos.cs e de Pilha.java com o manifesto validado e avance também a versão do launcher. Uma divergência de assinatura mantém a entrega pelo servidor. Os 6 GiB são o máximo do heap Java, e o uso total do processo pode ultrapassar esse valor.
