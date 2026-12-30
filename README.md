# Galáxico Launcher

O Galáxico Launcher instala e atualiza os mods do Galáxico no [Linux](#linux) e no [Windows](#windows).

## Servidor já na lista (launcher 1.7.1 e Linux 1.4.1)

O launcher coloca o Galáxico no topo da lista de Multijogador, com o endereço `redegalaxico.com.br`. Os servidores que o jogador já tinha continuam lá. Vale para todos os launchers instalados pelo Galáxico Launcher, e o `Galaxico.mrpack` também leva o servidor.

## Shaders pelo launcher (launcher 1.7.0 e Linux 1.4.0)

**Opções avançadas** tem uma opção de shaders: Desligados, Leve, Médio e Alto. Ela baixa o [Complementary Unbound](https://modrinth.com/shader/complementary-unbound) e liga no Iris. Vem desligada, porque pesa na placa de vídeo.

O pacote também traz o [Shoulder Surfing Reloaded](https://modrinth.com/mod/shoulder-surfing-reloaded): aperte F5 até a câmera ficar por cima do ombro. As teclas ficam em Opções > Controles.

## Qualidade em um clique (launcher 1.6.0 e Linux 1.3.0)

Na primeira abertura, o launcher pergunta a qualidade gráfica antes de baixar as texturas e sugere uma para o PC. Depois não pergunta mais. A tela principal tem uma escolha só:

| Nível | O que faz | Texturas abertas | Memória automática |
| --- | --- | ---: | ---: |
| Alta | Tudo na alta | 5.958 MiB | 7 GB |
| Média | Itens, telas e armaduras na média; naves, moradores e criaturas na alta | 2.078 MiB | 6 GB |
| Baixa | Tudo na baixa | 482 MiB | 5 GB |

A memória automática diminui em PCs com pouca RAM. O ajuste por parte fica em **Opções avançadas**, e uma combinação própria aparece como **Personalizada**. Quem já jogava vê a pergunta uma vez, com a escolha atual marcada. Fechar ou continuar com ela não muda nada. A sugestão lê a RAM e a memória de vídeo só no computador, sem enviar nada.

A regra da Média: só cai o que passa de 500 MiB na alta em `recursos/impacto.json`. A lista fica em `src/Niveis.cs` e em `linux/galaxico.py`, e um teste confere se as duas são iguais.

## Missões novas e árvore de habilidades (2.10.75)

O Diário tem uma árvore de missões maior, com ramos opcionais. O mouse em cima de um item mostra para que ele serve, e R abre a receita no JEI. `/skills` e `/habilidades` abrem a árvore de habilidades.

## Quatro cores nas naves, ajuda e loja (2.10.74)

A pintura das naves ganhou a cor terciária, do metal de destaque. Na Bancada de Hangar dá para escolher as quatro cores, ver a nave pronta e aplicar tudo de uma vez. Pintar exige a Licença de pintura livre, do site. A ajuda e a loja abrem em telas próprias do mod.

## Acesso da mineradora e bancadas sólidas (2.10.73)

O dono da Mineradora Automática escolhe quem entra nela na aba Acesso: ninguém, só visualizar ou acesso total. Dá para escolher quantas células colocar ao abastecer, e o Jade reconhece a máquina também pela parte de cima. As bancadas ficaram sólidas e clicáveis em todo o corpo.

## Sons novos e correções da mineradora (2.10.72)

Todas as interfaces usam o mesmo conjunto de sons, em `galaxico_sons`, e cada nível da Mineradora Automática tem um som próprio de broca. O Jade mostra o nome e o nível da máquina na base e na broca. A visualização 3D da bancada mostra também os itens novos, e 32 materiais ganharam arte própria.

## Mineradora Automática e níveis das bancadas (2.10.71)

A Mineradora Automática produz fragmentos de minério e sobe até o nível V. Os modelos ficam em `galaxico_mineradora`; a textura média está nesse espaço de nomes, e a alta e a baixa vão em `galaxico/mineradora-alta.zip` e `galaxico/mineradora-baixa.zip`, escolhidas pela qualidade de texturas dos itens. As bancadas e a Bancada de Hangar ganharam uma tela de melhoria. O visor 3D das bancadas não prende mais a pose de um item no seguinte.

## FPS com shader e rampas nos pátios (2.10.70)

Com shader ligado, as peças 3D grandes (plataformas, bancadas do hangar e enfeites) agora são calculadas na placa de vídeo, como as armaduras. Voar sobre o pátio de Náris fica bem mais leve. Os vãos entre as plataformas da beirada ganharam rampas nos oito planetas.

## Nome da Bancada de Hangar no Jade (2.10.69)

O Jade mostra "Bancada de Hangar" em qualquer parte da bancada. Antes, as partes de meia altura apareciam como "Petrified Oak Slab". A rampa das plataformas não mostra mais o nome do bloco invisível.

## Pouso acoplado e visor 3D ao vivo (2.10.68)

Com F, a nave se alinha, desce e fica acoplada sozinha, tanto nas plataformas dos spawns quanto nas quadradas dos jogadores. Decolar solta as travas. O alvo verde de pouso também aparece nas plataformas quadradas, e uma luz na base mostra se a vaga está livre (verde) ou ocupada (laranja). Nas bancadas, o item em destaque é desenhado em 3D na hora: gira sozinho, gira ao arrastar e tem zoom na roda do mouse.

## Hangar, Marco e pátios dos spawns (2.10.67)

Os spawns têm plataformas de pouso hexagonais, 67 vagas no total. Os modelos e a textura delas vão na camada `naves`, em `models/galaxico_patio/`, e o limite de voo desenha a vaga no formato certo. A plataforma quadrada dos jogadores não mudou. A bancada do hangar ganhou ícones novos e uma aba só para o berço, o Marco de Colônia aceita nomes digitados e tem mais regras, e o diário perdeu a tela de histórico.

## Botão + do JEI (2.10.66)

Na bancada de trabalho, o botão + do JEI coloca os itens da mochila na grade, também nas receitas do Galáxico. Shift + clique coloca o máximo. Quem move os itens é o plugin GalaxicoReceitas 1.1.0, pelos canais `jei:recipe_transfer*`.

## Pouso nos spawns, hangar e rotas (2.10.65)

Quem está numa nave vê o limite de voo sobre a cidade: grade azul que fica dourada perto da nave, contorno verde onde a descida é livre e luz nas vagas (verde livre, vermelha ocupada). O servidor manda a zona pelo canal `galaxico:voo`. O hangar, o jetpack e o mapa de rotas usam o visual novo das bancadas. No Espaço o Xaero fica desligado, e a tecla M abre só as rotas.

## Marcos e mapa (2.10.64)

A tela do Marco de Colônia tem as abas Terreno, Pessoas e Regras: cargos e permissões por jogador, PVP, mobs, entrada, nome e boas-vindas. O pacote inclui o Xaero's World Map 1.47.3, baixado do Modrinth (tecla M). O Jade reconhece a Bancada de Hangar e não troca mais o nome de quem está perto de uma bancada.

## Bancadas e Diário (2.10.63)

Cada bancada tem animação e sons próprios ao abrir, trabalhar e terminar. O /diario ganhou sons, textos curtos em português e a página de moradores por planeta, com os NPCs já conhecidos em 3D. Os sons ficam em `galaxico_sons` e foram sintetizados para o projeto.

## Minimapa e Jade (2.10.62)

O pacote inclui o Xaero's Minimap 26.6.3 e o Jade 26.3.5, baixados do Modrinth. O Jade reconhece os veios, as bancadas e os marcos do servidor e mostra o nome e a vida dos mobs e chefes. O servidor desliga o radar de mobs e jogadores do minimapa; o mapa e os pontos marcados continuam. Os mobs do Galáxico ficam vermelhos ao levar dano, também com shaders.

## Receitas no JEI (2.10.58)

O pacote inclui o Just Enough Items 31.24.0.132 e o MezzConfig 0.7.6, baixados do Modrinth. Com o inventário aberto e o mouse sobre um item, **R** mostra como obter, com a bancada e os ingredientes, e **U** mostra onde ele é usado. As receitas vêm do servidor. As telas usam o visual dos inventários do Galáxico.

No editor de HUD, **Espaço** esconde e mostra o painel. É possível ocultar ou exibir tudo, ocultar no jogo ou só na edição e escolher o tamanho de cada bancada.

## Brilho dos minérios com Complementary Unbound

No launcher, abra **Opções avançadas** e escolha um nível em **Shaders**. O ZIP original vem da página oficial do Complementary Unbound, de EminGT, no Modrinth. O launcher só muda o Iris quando você troca essa opção, então os ajustes feitos dentro do jogo ficam. Quem importa o pacote no Modrinth App, no ATLauncher ou no GDLauncher instala o shader por lá.

Em **Glowing Ores**, deixe **Enable Glowing Ores** em **Set By Style** ou **ON** e habilite **Glowing Modded Ores** para os veios personalizados. Use **Ore Glow Strength** para ajustar a intensidade.

A partir do mod 2.10.40, a compatibilidade é aplicada em memória ao carregar o shader. O ZIP e as preferências do jogador ficam intactos. O shader é opcional e vem desligado. A versão de referência é a r5.10.1. Outras versões podem usar uma estrutura diferente e ficar sem o efeito.

## Pacotes de textura por qualidade

Em **Opções avançadas**, escolha Alta, Média ou Baixa para cada categoria. O launcher confere os seis ZIPs selecionados ao abrir, ao salvar a qualidade ou ao clicar em Verificar arquivos. O próximo processo do Minecraft dá prioridade a essas texturas antes da decodificação. Os ZIPs já conferidos ficam no cache para reaproveitamento. O mod permite abrir com o cache incompleto e aplica a resolução escolhida durante o carregamento nesses casos.

A release publica dezoito ZIPs no GitHub. São três níveis para itens, naves, armaduras, mobs, NPCs e HUDs e bancadas. A pilha base continua com os hashes oficiais do servidor. Em Alta, os PNGs de NPCs que já têm 512 × 512 conservam os bytes originais. Os níveis menores respeitam as categorias, o tamanho mínimo e a proporção. As folhas animadas mantêm os quadros e os metadados. HUDs usam os PNGs aprovados na etapa de geração das interfaces.

### NPCs a partir da 2.10.37

Os três níveis usam 512 × 512, 256 × 256 e 64 × 64. Mapas menores que o alvo são ampliados por repetição de pixels. Para reduzir um personagem, o gerador reserva os recortes do rosto em tamanho original e redimensiona cada ilha restante separadamente. Os modelos correspondentes acompanham o PNG no mesmo ZIP, com apenas as coordenadas UV ajustadas. Acessórios sem rosto usam redução direta. Sem o ZIP válido, o cliente mantém a textura e os UVs da pilha base.

O arquivo `tools/npcs-uv.json` associa o caminho de cada textura ao CRC32 dos pixels RGBA da pilha e às áreas protegidas em pixels de origem (esquerda, topo, direita e base). Ao substituir um NPC, confira também as pálpebras e as bocas das expressões no Blockbench, atualize as coordenadas e valide todas as faces na nova pilha.

Para regenerar quando a pilha ou os recursos mudarem, use Python 3.12 com Pillow e o JAR do Minecraft correspondente à versão.

```sh
python tools/gerar_texturas.py <fonte-do-mod> <cache-da-pilha-oficial> <minecraft.jar> <pasta-dos-zips>
```

Compile o mod depois de gerar `pacotes-texturas.tsv`. Passe `--texturas <pasta-dos-zips>` a `publicar.py --preparar`, ao ensaio com `--local` e à publicação. O publicador confere os 18 hashes contra o catálogo do JAR antes de montar o manifesto. Mantenha somente a pilha base no R2.


## Qualidade de HUDs e bancadas

Em **Opções avançadas → Texturas → Telas e bancadas**, selecione **Alta**, **Média** ou **Baixa**, salve e reabra o Minecraft com o mod correspondente. A opção local é `texturas.hud=alta`, `texturas.hud=media` ou `texturas.hud=baixa`. O padrão é Alta. As letras, os números e a geometria 3D são independentes da resolução das folhas de arte. As imagens sem variante validada continuam em Alta.

A linha **Telas e bancadas** em **Ver quanto cada opção ocupa** informa o tamanho em MiB dos pixels das folhas elegíveis do pacote completo. O perfil portátil de testes possui sua própria pilha com folhas compartilhadas. Meça a RAM do processo separadamente.

## Qualidade das naves

A partir do cliente 2.10.16, abra **Opções avançadas** no launcher, escolha **Alta** (padrão), **Média** ou **Baixa** e salve antes de iniciar o Minecraft. Se ele já estiver aberto, feche e abra novamente. **Igual às outras** usa o nível geral. Também é possível escolher níveis diferentes para Agulha e Vaga-Lume. Só a geometria local dessas naves muda.

Na entrega 2.10.20, os seletores **Jogar com**, **Naves**, **Agulha** e **Vaga-Lume** usam o tema do Galáxico tanto no campo fechado quanto na lista aberta. No Windows, os rótulos da janela de qualidade ficam na coluna esquerda para manter os valores visíveis nas diferentes escalas de tela.

No Linux, a opção fica disponível após verificar uma instância com instalação direta. Na importação manual, crie o arquivo UTF-8 `launcher/qualidade.properties` na pasta do jogo importado. Use `naves=media`, por exemplo. As chaves opcionais `naves.agulha` e `naves.vagalume` aceitam os mesmos valores `alta`, `media` e `baixa`.

## Qualidade das texturas e recuperação gráfica na 2.10.25

Em **Opções avançadas**, escolha **Alta**, **Média** ou **Baixa** separadamente para cada parte. As formas 3D das naves ficam abaixo das texturas. Depois de salvar, reabra o Minecraft.

Em **Renderização**, **GPU automática** usa primeiro os caminhos gráficos otimizados. Após uma falha detectada, o cliente volta ao emissor padrão de geometria ou ao envio padrão do atlas. Se a carga inicial não terminar, a próxima abertura usa **Compatível**. Também é possível selecionar esse modo no launcher. Para tentar novamente a GPU após atualizar o driver, salve **Compatível**, depois salve **GPU automática** e abra o jogo. Os dois modos dependem da renderização OpenGL do Minecraft.

Para configurar manualmente no jogo importado, use chaves `texturas.naves`, `texturas.armaduras`, `texturas.itens`, `texturas.mobs` e `texturas.npcs` no arquivo `launcher/qualidade.properties`. Cada chave aceita `alta`, `media` ou `baixa`. Use `renderizacao=compativel` para forçar o fallback.

Nas instâncias com pasta de jogo própria gerenciadas pelo Galáxico, a escala da interface do Minecraft é configurada em **3×** ao sincronizar e ao usar **Jogar**. Isso mantém as demais opções do jogador. Se o launcher de terceiros usa uma pasta compartilhada ou importa o pacote manualmente, ajuste **Escala da interface** nas opções de vídeo dessa instância.

### Indicadores de memória nos seletores

Desde a entrega 2.10.27, os seletores das **Opções avançadas** mostram os MiB de pixels elegíveis ao lado de cada nível de textura. Os níveis de modelos mostram os MiB dos arquivos de malha. Abra **Ver quanto cada opção ocupa** para comparar categorias, triângulos e o subtotal de pixels. A medição da RAM do cliente e a estimativa da VRAM dos atlas aparecem em uma seção separada.

**Verificar arquivos** consulta a versão publicada do launcher antes de conferir o pacote do jogo. No Windows, o clique manual também pode atualizar depois de um reinício do próprio launcher. No Linux, a versão instalada pelo executável se atualiza pelo launcher. As edições portátil e Arch orientam como aplicar a versão disponível.

### Estimativa de memória

| Nível | Pico de RAM física | VRAM estimada dos atlas |
|---|---:|---:|
| Alta | 8,9 GiB | 1,81 GiB |
| Média | 8,2 GiB | 0,84 GiB |
| Baixa | 8,1 GiB | 0,63 GiB |

Os valores usam a mesma qualidade nos cinco grupos e o mesmo perfil de geometria. RAM é o pico físico do cliente até o menu no teste local. VRAM é a estimativa para os atlas de itens e blocos em RGBA8 sem mipmaps, pelas dimensões registradas no jogo. A tela **Ver quanto cada opção ocupa**, disponível desde a entrega 2.10.26, compara Alta, Média e Baixa em cada categoria de textura e por família de nave. Texturas mostram MiB de pixels RGBA8 antes de montar os atlas. Modelos mostram triângulos e MiB dos dados das malhas, somados pelas variantes de cada família. O destaque indica a seleção atual, mesmo antes de salvar. O consumo de RAM e VRAM depende da composição dos atlas, do cache e da cena. O uso total depende da GPU, dos mods, das configurações e da cena. O modo Compatível pode consumir mais RAM.

## Linux

Use Python 3.9 ou mais recente. A janela usa Tk (`python3-tk` no Ubuntu/Debian ou `python3-tkinter` no Fedora). O terminal funciona sem Tk. A conta e o Java 25 do Minecraft ficam no launcher escolhido. Abra esse launcher uma vez e feche o jogo antes de sincronizar.

### Janela do launcher

Ao abrir o Galáxico Linux 1.2.4, confira o launcher em **Jogar com**. O programa verifica automaticamente os arquivos do perfil selecionado e repete a verificação ao trocar de launcher. A barra de 40 segmentos acompanha o progresso. O registro mostra os arquivos conferidos, a pasta do jogo e as instruções de abertura.

- **JOGAR** ou **Enter** abre o launcher selecionado depois da verificação. Quando for necessária uma importação, a janela indica o arquivo.
- **Abrir pasta** usa `xdg-open` para abrir a instância verificada ou a pasta do pacote de importação. Durante a verificação, abre a pasta de dados do Galáxico.
- **Verificar arquivos** confere tudo novamente sem iniciar o jogo. Se houver erro, a janela diz o que fazer e o botão vira **TENTAR DE NOVO**. O texto técnico fica em **Ver registro**.
- A escolha geral fica em `launcher/qualidade.properties`, dentro da pasta de dados do Galáxico, e vale para as instalações novas. Uma instalação que já tem a própria escolha não muda.

A janela segue as medidas, cores e controles da versão Windows. A decoração da janela fica a cargo do ambiente gráfico. Se Bahnschrift ou Consolas não estiverem instaladas, o programa usa fontes locais equivalentes.

### Arch Linux com pacman

Na [release oficial do GitHub](https://github.com/RedeGalaxico/galaxico-launcher/releases/latest), baixe o arquivo `.pkg.tar.zst` e `SHA256SUMS` na mesma pasta. Mantenha o pacote compactado. Se usar o artefato de testes do GitHub Actions, extraia somente o ZIP externo.

Na pasta dos dois arquivos, confira o SHA-256 e instale. O exemplo usa a versão 1.2.4-1. Se o pacote tiver outra versão, ajuste o nome.

```sh
sha256sum -c SHA256SUMS && sudo pacman -U ./galaxico-launcher-1.2.4-1-any.pkg.tar.zst
```

O pacote instala o programa em `/usr/bin/galaxico-launcher`, o ícone e o atalho **Galáxico Launcher** para todos os usuários. O pacman resolve as dependências Python, Tk e xdg-utils. Escolha e instale à parte um launcher de Minecraft compatível. Para migrar de uma cópia que você instalou por usuário, retire antes o atalho pessoal com `python3 ~/.local/share/galaxico/GalaxicoLauncher-Linux.pyz --desinstalar`.

Abra o programa pelo menu ou execute **sem sudo** na conta do jogador.

```sh
galaxico-launcher
```

Para conferir a instalação e os launchers detectados, use `pacman -Q galaxico-launcher` e `galaxico-launcher --listar`. Quem usa o Minecraft Launcher oficial pode abrir o jogo pelo comando `galaxico-launcher --jogar --launcher oficial` e escolher o perfil Galáxico. Para Flatpak, use o identificador indicado por `--listar`.

**Atualização e remoção.** Para atualizar o programa, baixe a nova versão e repita a verificação e o `sudo pacman -U` com o novo arquivo. O pacote local fica sob controle do pacman. Os mods continuam atualizando na conta de cada jogador. Para remover o programa e os atalhos do sistema, preservando perfis, mods e mundos, execute

```sh
sudo pacman -R galaxico-launcher
```

**Build local.** Se o artefato do GitHub tiver expirado ou se preferir compilar, entre na raiz do clone no Arch e execute

```sh
sudo pacman -S --needed base-devel python tk xdg-utils
python3 build.py --arch
sudo pacman -U ./dist/galaxico-launcher-1.2.4-1-any.pkg.tar.zst
```

O comando de build roda como usuário comum. Ele prepara a receita de `linux/arch/PKGBUILD.in` com a versão de `launcherLinux` e os hashes dos arquivos locais, depois chama o `makepkg`. Avance `pkgrel` para revisões exclusivas do empacotamento e volte a 1 a cada nova versão do aplicativo. O fluxo do Arch gera um artefato por 90 dias, independente das releases oficiais. O pacote local não tem assinatura GPG. Baixe-o somente do projeto e mantenha as políticas de assinatura do sistema.

### Versão portátil para Linux

Baixe [GalaxicoLauncher-Linux.pyz](https://github.com/RedeGalaxico/galaxico-launcher/releases/latest/download/GalaxicoLauncher-Linux.pyz) nos arquivos da release ou extraia o ZIP do artefato **galaxico-launcher-linux** no [GitHub Actions](https://github.com/RedeGalaxico/galaxico-launcher/actions/workflows/linux.yml). Na pasta do download, execute

```sh
python3 GalaxicoLauncher-Linux.pyz
```

Para manter o aplicativo no computador, pressione **Ctrl+I** ou clique com o botão direito no logo e escolha **Instalar no menu**. Depois, use o menu de aplicativos. A instalação é por usuário, sem sudo. A cópia instalada verifica a própria atualização ao sincronizar. O arquivo portátil também atualiza os mods.

### Launchers compatíveis no Linux

| Launcher | Como jogar |
|---|---|
| [Prism Launcher](https://prismlauncher.org/wiki/getting-started/data-location/) nativo ou Flatpak | Cria a instância `Galaxico`, configura Minecraft, Fabric e memória e abre com `--launch Galaxico`. Respeita `InstanceDir` e `PRISMLAUNCHER_DATA_DIR`. |
| [Minecraft Launcher](https://www.minecraft.net/download) nativo ou [Flatpak da comunidade](https://github.com/flathub/com.mojang.Minecraft) | Instala o Fabric e cria o perfil **Galáxico**. Selecione esse perfil no launcher. Os mods ficam em `.minecraft/galaxico/mods` dentro da instalação escolhida. |
| FjordLauncher, PolyMC e PollyMC | Usam a estrutura de instâncias do Prism. |
| Legacy Launcher, SKlauncher e HMCL | Usam o perfil Fabric `Galaxico-26.3` em `~/.minecraft/versions`. Para informar a pasta correta, use `--launcher legacy`, `--launcher sklauncher` ou `--launcher hmcl` com `--minecraft "/pasta/do/jogo"`. |
| GDLauncher | Importe o arquivo `Galaxico.mrpack` indicado no registro. |
| [CurseForge](https://support.curseforge.com/support/solutions/articles/9000218572) | O launcher procura `Documents/curseforge/minecraft/Instances` ou `curseforge/minecraft/Instances` na pasta pessoal. Prepara o perfil **Galáxico** nessa pasta. No CurseForge, abra Minecraft e escolha o perfil. |
| [TLauncher](#tlauncher-no-linux) | Cria a versão Fabric `Galaxico-26.3` com diretório de mods separado. Selecione essa versão no TLauncher. |
| [Modrinth App e ATLauncher](https://support.modrinth.com/en/articles/8802250-modpacks-on-modrinth), nativos ou Flatpak | Abre o aplicativo detectado e a pasta de `Galaxico.mrpack`. Importe o arquivo pelo seletor do aplicativo a cada atualização. |
| Outros launchers compatíveis com Modrinth | Selecione **Outro launcher** e importe o arquivo indicado na janela. |

Se o executável estiver fora do PATH, por exemplo em um AppImage, a sincronização pode reconhecer a pasta de dados mesmo assim. Abra o launcher manualmente quando a janela indicar **Instalação pronta**. Para Prism portátil, defina `PRISMLAUNCHER_DATA_DIR` com a pasta de dados. Com o Flatpak, o launcher usa a pasta do aplicativo em `~/.var/app`.

No terminal, confira o identificador com `--listar`. Os exemplos abaixo usam a versão portátil. No Arch com pacman, troque `python3 GalaxicoLauncher-Linux.pyz` por `galaxico-launcher` e omita as opções `--instalar` e `--desinstalar`.

```sh
python3 GalaxicoLauncher-Linux.pyz --listar
python3 GalaxicoLauncher-Linux.pyz --instalar
python3 GalaxicoLauncher-Linux.pyz --jogar --launcher prism-flatpak
python3 GalaxicoLauncher-Linux.pyz --sincronizar --launcher oficial
python3 GalaxicoLauncher-Linux.pyz --sincronizar --launcher arquivo
python3 GalaxicoLauncher-Linux.pyz --desinstalar
```

O launcher salva preferências e o pacote de importação em `$XDG_DATA_HOME/galaxico` (por padrão `~/.local/share/galaxico`). A desinstalação preserva instâncias, mundos e mods. A sincronização verifica o SHA-512 de cada download antes da troca. Só remove versões antigas que instalou e que continuam com o hash original. Sem conexão, reutiliza o último manifesto válido da instalação escolhida.

### Texturas no Linux

A partir do launcher Linux 1.1.1, nas instalações diretas, a verificação prepara as texturas antes de habilitar **JOGAR**. O programa reutiliza arquivos válidos de `launcher/packs` e `downloads` e busca cada parte ausente uma vez pela rota oficial. Confere o tamanho e o SHA-512 antes de instalar. A pilha atual tem dez partes e ocupa cerca de 407 MiB. No TLauncher e nos demais perfis por versão, a preparação cobre tanto a pasta da versão quanto a raiz configurada do jogo.

Confira **Texturas do Galáxico verificadas 10/10** no registro. Se aparecer **texturas pendentes**, clique em **Verificar arquivos**. As partes válidas ficam salvas. Sem rede ou com `--manifesto` local, só há reaproveitamento. A importação de `.mrpack` não dá acesso à pasta final. Nesse caso, ou se o mod não confirmar a pilha ativa, o servidor pode oferecer o download na entrada.

Para investigar no TLauncher, execute `galaxico-launcher --diagnostico-tlauncher` após jogar. Procure a confirmação do mod no diagnóstico ou a linha `[GX_CACHE] Pilha local conferida 10` no `logs/latest.log` do jogo. Essa linha indica a leitura local dos arquivos. A dispensa do download também depende da ordem ativa e da comunicação com o servidor.

### TLauncher no Linux

Abra o TLauncher uma vez, confira o diretório do Minecraft nas configurações e feche o TLauncher e o jogo. Na versão 1.1.1, escolha **TLauncher** em **Jogar com**, aguarde a verificação e clique em **JOGAR**. Ao abrir o TLauncher, selecione a versão **Galaxico-26.3** para Minecraft 26.3. Se o TLauncher já estava aberto, reinicie-o para recarregar a lista. Quem usa o TLauncher em JAR pode precisar abri-lo manualmente.

O launcher lê `minecraft.gamedir` de `~/.tlauncher/tlauncher-2.0.properties` ou usa `~/.minecraft` por padrão. O perfil Fabric fica em `versions/Galaxico-26.3` dentro dessa pasta. O argumento `-Dfabric.modsFolder` aponta para a subpasta `mods` da versão. Os mods globais e o perfil do launcher oficial ficam intactos.

Para forçar a sincronização se o TLauncher não aparecer na lista, use o primeiro comando. Use o segundo se o caminho for diferente, indicando a pasta que contém `versions`. A opção `--minecraft` vale só para o comando atual. No pacote portátil, troque `galaxico-launcher` por `python3 GalaxicoLauncher-Linux.pyz`.

```sh
galaxico-launcher --sincronizar --launcher tlauncher
galaxico-launcher --sincronizar --launcher tlauncher --minecraft "$HOME/Jogos/Minecraft"
```

Após iniciar o perfil, execute `galaxico-launcher --diagnostico-tlauncher`. Se usou um caminho personalizado, repita `--minecraft` com a mesma pasta. O diagnóstico confere o SHA-512 de cada JAR e procura Galáxico, Fabric API, Iris e Sodium na lista do Fabric no log mais recente. Rode logo depois da tentativa, antes de abrir outro perfil. Se faltar confirmação, confira a versão escolhida, o diretório e o Java 25 no TLauncher. Ao pedir ajuda, envie apenas o resumo do comando, omitindo caminhos pessoais.

### Gerar e testar a build Linux

Na raiz deste repositório, use Python 3.12+ e execute `python3 build.py --linux`. O pacote fica em `dist/GalaxicoLauncher-Linux.pyz`. Também é possível gerá-lo no Windows. O pacote inclui o código de `linux/`, a identidade visual e as assinaturas das texturas de `src/Recursos.cs`. O comando `python build.py` no Windows gera as duas builds.

Para testar, execute `python3 -m unittest -v test_linux test_publicar`. Os testes usam perfis temporários. Em Linux, com tela disponível, também abrem e validam a janela. O GitHub Actions executa essa suíte no Ubuntu com Xvfb. Para ensaios com uma distribuição local, use `--manifesto /caminho/manifest.json` e um perfil de teste isolado.

Ao mudar o pacote Linux, avance `launcherLinux` em `pacote.json`. A versão do programa é independente do número da entrega oficial. A publicação inclui `GalaxicoLauncher-Linux.pyz` e `linux.json` com versão, URL e SHA-512. O programa lê os mods do mesmo `manifest.json` do Windows. A primeira build Linux também funciona com a release 2.10.10, que ainda não tem `linux.json`.

## Windows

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

### Launchers no Windows

Os jars do pacote ficam numa pasta só: `%APPDATA%\.galaxico\mods`. Em **Automática**, o launcher escolhe a memória pela qualidade e pela RAM do PC. Abra **Opções avançadas → Memória do jogo** para escolher o máximo de memória, de 2 GB até a RAM do PC. O padrão é 7 GB, com mínimo de 256 MB. O launcher recomenda 5 GB para texturas Baixa, 6 GB para Média e 7 GB para Alta, medidos com o pacote completo. Depois de salvar, use **Jogar** para aplicar. A escolha fica em `memoria.mb` no `qualidade.properties`. O CurseForge e o Modrinth App só aceitam a mudança fechados. A RAM total do processo inclui memória nativa e gráfica. Em launchers que só importam o .mrpack, ajuste a RAM na instância importada.

| Launcher | Como o Galáxico entra | Atualiza sozinho? |
|---|---|---|
| Minecraft Launcher oficial | Instalação "Galáxico" (`gameDir` = `.galaxico`) com a versão `fabric-loader-0.19.5-26.3` | Sim |
| Prism Launcher, Fjord, PollyMC, PolyMC | Instância `Galaxico` (`instance.cfg` + `mmc-pack.json`, `MaxMemAlloc=6144`), mods copiados para `minecraft\mods`. Abre com `--launch Galaxico` | Sim, sempre que o Galáxico Launcher roda |
| TLauncher, Legacy Launcher, SKlauncher, HMCL | Versão `Galaxico-26.3` em `.minecraft\versions` (cópia do perfil do Fabric com `-Dfabric.addMods=<.galaxico\mods>` e o limite de heap escolhido no Galáxico). Legacy/TLauncher: também grava em `minecraft.gamedir` e marca `login.version` | Sim (os mods são lidos da pasta do Galáxico) |
| CurseForge | Perfil "Galáxico" em `%USERPROFILE%\curseforge\minecraft\Instances\Galáxico` (`minecraftinstance.json` no formato do app, `allocatedMemory=6144`), mods copiados para `mods`. O app pode precisar ser reaberto para mostrar o perfil | Sim, sempre que o Galáxico Launcher roda |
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
- **Memória nos launchers offline:** o TLauncher e parecidos têm um controle de memória global, e o deles pode prevalecer sobre o limite de heap da versão. Selecione nele o mesmo valor escolhido no Galáxico. A dica na janela pede para ajustar.
- **TLauncher:** há denúncias de spyware ou PUP (Malwarebytes, a remoção do AUR). Para jogo offline, recomende o Legacy Launcher, o SKlauncher ou o HMCL.
- **Prism 12:** pede confirmação ao importar `.mrpack` com arquivos fora do `cdn.modrinth.com`, como o nosso jar no GitHub. A instância criada pelo Galáxico Launcher evita esse aviso.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `pacote.json` | Define o pacote: repositório, versão do launcher, Minecraft, Fabric Loader, memória, servidor e mods do Modrinth (id da versão) |
| `build.py` | Compila `dist\GalaxicoLauncher.exe` com o `csc` do Windows |
| `publicar.py` | Monta o `manifest.json` e publica a release no GitHub |
| `src\` | Código C# (C# 5, .NET Framework 4): `Programa`, `Instalador`, `Alvos` (um por launcher), `Suporte` (rede, Fabric, perfis, memória, servidores, autoatualização) `Janela`, `Niveis` (qualidade geral, recomendação e mensagens de erro), `EscolhaInicial` (primeira abertura), `Controles` (botões desenhados), `Qualidade`, `ImpactoQualidade` e `Registro` |
| `recursos\` | Identidade visual (`logo-principal.png` e `icone-planeta-bloco.png`, cópias de `⬜ SOCIAL MEDIA\⬜ NOVA IDENTIDADE`), `gerar_icone.py` (gera `icone.png`, `icone.ico` e `cabecalho.png`) e o manifesto do Windows |

O visual segue a identidade do Galáxico: fundo petróleo, texto marfim, menta e verdes do bloco, âmbar no botão Jogar e Bahnschrift, com Consolas no registro. A paleta fica em `Cores`, em `src\Controles.cs`. Se a identidade mudar, copie os PNGs de novo, rode `recursos\gerar_icone.py`, suba `"launcher"` e publique.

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

Para incluir o pacote Arch já testado, coloque o `.pkg.tar.zst` em `dist/` e passe `--arch` com o nome do arquivo nas duas etapas. O publicador compara o executável interno com a build portátil, registra o SHA-256 e inclui `SHA256SUMS`. Se a entrega usar uma versão oficial diferente da versão do mod, passe `--entrega` junto com `--mod` e `--rev`. Na entrega 2.10.27, use `--mod 2.10.25 --entrega 2.10.27 --rev 1 --arch galaxico-launcher-1.2.4-1-any.pkg.tar.zst` nas duas etapas.

### Publicar a entrega aprovada

Use os mesmos argumentos de versão nas duas etapas. O publicador exige a árvore limpa, o registro correspondente ao JAR e o mesmo commit em `main` no GitHub. Ele cria a release nesse SHA, inclui o link do código e confere a tag. Em caso de falha depois do envio, confira o estado no GitHub antes de repetir.

```powershell
python publicar.py --notas "O que mudou nesta versão"
```

O `publicar.py` pega o JAR de `GalaxicoCliente\dist` cuja versão está no `fabric.mod.json`. Ele cria a release `v<versão>-mc<minecraft>` com o JAR, o `GalaxicoLauncher.exe` e o `manifest.json`. Os jogadores recebem a versão nova na próxima vez que abrirem o launcher.

- **Mesma versão do mod, outra mudança** (por exemplo, Sodium novo). Passe `--rev 2` tanto ao preparar quanto ao publicar. Cada revisão gera um novo registro e commit.
- **Launcher novo sem levar um mod em teste**. Passe `--mod 2.7.2 --rev 1` nas duas etapas, ajustando a versão e a revisão. O preparo reutiliza a cópia versionada e exige o JAR correspondente em `dist`.
- Cada nova release leva `GalaxicoLauncher.exe`, `GalaxicoLauncher-Linux.pyz`, `linux.json`, o JAR do mod, `manifest.json` e `Galaxico.mrpack`. Os links fixos usam `releases/latest/download/<arquivo>`.
- **Mods de terceiros:** `python publicar.py --novidades` lista as versões novas no Modrinth. Para usar uma delas, troque `versao` e `modrinth` em `pacote.json`, teste na instância e publique.
- **Mudou o código do launcher:** suba `"launcher"` em `pacote.json` (por exemplo, `1.0.1`). Os launchers instalados se atualizam sozinhos.
- **Testes da janela Windows:** `python tests/rodar.py` compila e roda tudo em pasta temporária.
- **Teste sem GitHub:** `python publicar.py --local <pasta>`, depois `dist\GalaxicoLauncher.exe --manifesto <pasta>\manifest.json --minecraft <pasta-teste> --jogo <pasta-teste>`. Junte `--isolado` para não tocar nos outros launchers do PC e `--escala 1.5` para simular a escala da tela. Use `--sincronizar` para rodar sem janela (código de saída 0 = ok); o registro fica em `<jogo>\launcher\launcher.log`.

O token do GitHub vem de `GITHUB_TOKEN`/`GH_TOKEN` ou do `gh auth login`. Ele precisa de permissão **Contents: read and write** no repositório.

## Regras

- O repositório precisa ser **público**, porque o launcher baixa sem login. Cada release deve apontar para o commit enviado com suas fontes e seu registro de versão.
- Não mude `PastaJogo` nem `PerfilId` em `build.py`. Isso deixaria para trás as instalações dos jogadores.
- Não mude o formato do `manifest.json` sem subir `formato` e o launcher. Um launcher antigo que recebe um formato maior pede ao jogador para baixar o novo.
- Fabric API, Sodium e Iris são baixados direto do CDN do Modrinth e não ficam nas releases, para respeitar as licenças.
- O `.exe` não é assinado, então o Windows SmartScreen mostra um aviso na primeira vez: **Mais informações → Executar assim mesmo**.

Link fixo para os jogadores: https://github.com/RedeGalaxico/galaxico-launcher/releases/latest/download/GalaxicoLauncher.exe

## Pré-carga do cliente 2.10.10

O launcher 1.5.1 verifica cada ZIP por tamanho e SHA-512 em %APPDATA%\.galaxico\launcher\packs. Quando falta uma parte, procura no cache do Minecraft e do CurseForge antes de baixar do domínio oficial. Se a pré-carga falhar, o servidor ainda oferece a pilha na entrada. O mod usa a ordem e os SHA-1 dos dez ZIPs para confirmar a carga. A importação manual do mrpack não realiza a etapa do executável.

Quando mudar a pilha, sincronize as partes de src/Recursos.cs e de Pilha.java com o manifesto validado e avance também a versão do launcher. Uma divergência de assinatura mantém a entrega pelo servidor. Os 7 GB são o padrão do máximo do heap Java, e o uso total do processo pode ultrapassar esse valor.
