<p align="center">
  <img src=".github/banner.svg" alt="Create+ Server" width="100%" />
</p>

# ⚙️ Create+ — Modpack & Servidor Oficial

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=for-the-badge&logo=minecraft&logoColor=white" alt="Minecraft 1.21.1" />
  <img src="https://img.shields.io/badge/Loader-NeoForge%2021.1.265-E05A2B?style=for-the-badge" alt="NeoForge 21.1.265" />
  <img src="https://img.shields.io/badge/Mods-281%20Client%20%2B%208%20Server-3B82F6?style=for-the-badge" alt="Mods" />
  <img src="https://img.shields.io/badge/FTB%20Quests-458%20Quests%20%7C%2013%20Cap%C3%ADtulos-F59E0B?style=for-the-badge" alt="FTB Quests" />
  <img src="https://img.shields.io/badge/Deploy-EnxadaHost%20%2B%20AutoModpack-8B5CF6?style=for-the-badge" alt="EnxadaHost + AutoModpack" />
</p>

> Modpack **Create+** para **Minecraft 1.21.1 (NeoForge)** — engenharia pesada com Create, anéis de poder com **Create: Lanterns**, combate dinâmico, chefes épicos, exploração e deploy automático via **Packwiz híbrido + EnxadaHost + AutoModpack**.

---

## 📑 Índice

- [✨ Destaques do Modpack](#-destaques-do-modpack)
- [🏰 Mods Próprios & Server-Side](#-mods-próprios--server-side)
- [💬 Comandos do Servidor](#-comandos-do-servidor)
- [📖 Livro de Quests (FTB Quests)](#-livro-de-quests-ftb-quests)
- [⌨️ Teclas Padrão do Servidor (Create: Lanterns)](#-teclas-padrão-do-servidor-create-lanterns)
- [🎨 Resource Packs & Shaders Inclusos](#-resource-packs--shaders-inclusos)
- [🚀 Como Instalar e Jogar](#-como-instalar-e-jogar)
- [🛠️ Manutenção, Packwiz Híbrido & Deploy Automático](#-manutenção-packwiz-híbrido--deploy-automático)

---

## ✨ Destaques do Modpack

| Pilar | Conteúdo Principal |
| :--- | :--- |
| ⚙️ **Engenharia & Indústria** | **Create** e ecossistema completo: ferrovias e rotas (*Create Railways Navigator*), energia e fissão (*Create: Nuclear*), automação logística, aeronáutica/física (*Sable / Aeronautics*), submarinos (*Create: Deep Seas*), artilharia e radares (*Create Big Cannons*, *Create Radar*). |
| 💚 **Create: Lanterns 20.63** | Anéis energéticos, roda de construções (até 1024–8192 blocos com custo reduzido), roda de poderes (`Alt Esquerdo + B`), **Create: Lanterns - Additions**, **Baterias Centrais** nos planetas das Tropas (Oa, Korugar, Odym, Okaara, Ryut, Ysmault e Zamaron) e suporte espacial integrado ao Cosmonautics. |
| ⚔️ **Combate & Chefes** | **Better Combat**, **Better Mob Combat: Reimagined**, **Punchy Moves**, **L_Ender's Cataclysm**, **Mowzie's Mobs**, **Bosses of Mass Destruction** e **Deeper and Darker**. |
| 🌍 **Exploração & Dimensões** | Novos biomas, estruturas, oceanos vivos (*Hybrid Aquatic*, *Create: Deep Seas*), *The Otherside* (*Deeper and Darker*), exploração espacial (*Cosmonautics* + *Planetary Expansion*) e os 7 planetas das Tropas dos Lanternas. |
| 🍲 **Gastronomia & Economia** | **Farmer's Delight** e expansões culinárias + moeda oficial com **Create: Numismatics**. |
| 🎙️ **Social & Qualidade de Vida** | **Simple Voice Chat**, **Xaero's Minimap/World Map**, **Map Atlases**, **Sophisticated Backpacks**, **Quark**, **Supplementaries**, **Zume** (zoom) e **Sodium + Iris + Voxy** para alto desempenho visual. |

---

## 🏰 Mods Próprios & Server-Side

O servidor roda mods próprios desenvolvidos especificamente para o **Create+**, sem exigir instalações extras fora do pack:

| Módulo | Código-fonte / Destino | Função |
| :--- | :--- | :--- |
| **`createplus-balance-recipes`** | [`custom-mods/balance-recipes/`](custom-mods/balance-recipes/) → `mods/` | Remove bypass de aço do Create Nuclear, integra upgrades de mochila ao Create, endurece Nuclear Bomb e oculta itens banidos/meme no EMI. |
| **`createplus-carryon-fix`** | [`custom-mods/carryon-fix/`](custom-mods/carryon-fix/) → `mods/` | Corrige slowness infinito ao desmontar no Carry On e estabiliza a renderização de mobs carregados. |
| **`createplus-harness-recipes`** | [`custom-mods/harness-recipes/`](custom-mods/harness-recipes/) → `mods/` | Mantém apenas as versões Create do Adventurer's Harness craftáveis, oculta os demais no EMI e ajusta receitas/guia. |
| **`createplus-keybind-defaults`** | [`custom-mods/keybind-defaults/`](custom-mods/keybind-defaults/) → `mods/` | Aplica automaticamente as teclas padrão do Create+ (em instalações novas e existentes, preservando teclas já personalizadas) e ajusta o botão *Reset* dos Controles. |
| **`createplus-lantern-compat`** | [`custom-mods/lantern-compat/`](custom-mods/lantern-compat/) → `mods/` | Alimenta o Hard Light Adventurer's Harness e Backtanks do Create diretamente pelo anel de Lanterna e aplica visual Hard Light. |
| **`punchy-sable-compat`** | [`custom-mods/punchy-sable-compat/`](custom-mods/punchy-sable-compat/) → `mods/` | Corrige animações de caminhada do Punchy Moves em aeronaves do Sable e mãos duplicadas com Create: Lanterns, Thaumaturge e Cobblemon. |
| **`createplus-sculksaur-loot`** | [`custom-mods/sculksaur-loot/`](custom-mods/sculksaur-loot/) → `mods/` | Faz o Sculksaur dropar também o loot do Warden (incluindo *Heart of the Deep* e *Warden Carapace*). |
| **`createplus-sky-throttle`** | [`custom-mods/sky-throttle/`](custom-mods/sky-throttle/) → `mods/` | Pula o redesenho contínuo do plasma estelar do Cosmonautics abaixo de `Y = 320` em dimensões vanilla e reduz para `1 Hz` no espaço/alta altitude (em vez de `20 Hz`) para ganhar FPS. |
| **`createplus-required-packs`** | [`custom-mods/required-packs/`](custom-mods/required-packs/) → `server-mods/` | Envia aos jogadores ao entrar os resource packs extras definidos em `config/createplus_required_packs.json`. |
| **`createplus-sable-homes`** | [`custom-mods/sable-homes/`](custom-mods/sable-homes/) → `server-mods/` | Integra `/sethome`, `/home`, `/delhome` e warps do FTB Essentials com construções móveis (sublevels) do Sable. |
| **`createplus-server-help`** | [`custom-mods/server-help/`](custom-mods/server-help/) → `server-mods/` | Mensagem de boas-vindas ao entrar, comandos `/comandos` e `/ajuda`, feedback no `/tpaccept` e tradução PT-BR das mensagens do FTB Essentials. |
| **Segurança & Infra** | `server-mods/` | `DirectAuth` (autenticação), `AntiXray`, `MinerTrack`, `FTB Essentials` e `friendsandfoes-statue-fix`. |

---

## 💬 Comandos do Servidor

Os comandos de teleporte são fornecidos pelo **FTB Essentials** (sem cooldown) com mensagens traduzidas em português e ajuda interativa via `/comandos` ou `/ajuda`:

| Comando | Função | Observação |
| :--- | :--- | :--- |
| `/tpa <jogador>` | Pede para teleportar até um jogador | Warmup 4s |
| `/tpahere <jogador>` | Convida um jogador para teleportar até você | Warmup 4s |
| `/sethome [nome]` | Salva sua home na posição atual | Máx. 2 homes |
| `/home [nome]` | Teleporta para uma home salva | Warmup 5s |
| `/delhome [nome]` | Apaga uma home salva | — |
| `/listhomes` | Lista suas homes salvas | — |
| `/warp <nome>` | Teleporta para um warp público | Warmup 5s |
| `/comandos` ou `/ajuda` | Exibe a lista clicável de comandos no chat | — |

---

## 📖 Livro de Quests (FTB Quests)

O modpack conta com um guia completo em português com **5 grupos**, **13 capítulos** e **458 quests** (gerado por [`scripts/generate_ftb_quests.py`](scripts/generate_ftb_quests.py)):

| # | Capítulo | Foco |
| :---: | :--- | :--- |
| 01 | **Primeiros Passos** | Início no servidor, ferramentas essenciais e progressão básica |
| 02 | **Create: Era do Andesito** | Energia rotacional, prensas, misturadores e automação inicial |
| 03 | **Create: Era do Latão e Logística** | Máquinas avançadas, filtros, pacotes e logística de fábrica |
| 04 | **Create: Ferrovias e Circuitos** | Trens, sinais, rotas e automação ferroviária |
| 05 | **Create: Energia e Indústria** | Geração elétrica, processos industriais pesados |
| 06 | **Aeronáutica, Propulsão e Física** | Dirigíveis, física de veículos e propulsão |
| 07 | **Artilharia e Radares** | Canhões do Create Big Cannons e sistemas de radar |
| 08 | **Gastronomia Delight** | Culinária avançada, banquetes e buffs de combate |
| 09 | **Arquitetura, Decoração e Economia** | Construção, decoração e uso de Numismatics |
| 10 | **Exploração, Biomas e Estruturas** | Biomas, dimensões, oceanos e expedições |
| 11–12 | **Catálogo de Mods (Partes 1 e 2)** | Referência rápida de todos os mods do pack |
| 13 | **Chefes e Expedições** | Trilha de bosses (*Mowzie's Mobs*, *Cataclysm*, *Hybrid Aquatic*, *Deeper and Darker*, etc.) |

---

## ⌨️ Teclas Padrão do Servidor (Create: Lanterns)

Para evitar conflitos com os atalhos do **Create: Lanterns**, o mod [`custom-mods/keybind-defaults`](custom-mods/keybind-defaults/src/main/java/com/createplus/keybinddefaults/KeybindDefaults.java) aplica automaticamente estas teclas padrão tanto em instalações novas quanto em instalações existentes (preservando alterações já feitas pelo jogador):

### 💚 Create: Lanterns (originais mantidas)

| Ação | Tecla Padrão |
| :--- | :---: |
| Poder do Anel (`ring_power`) | `G` |
| Roda de Construções (`construct_wheel`) | `R` |
| Traje (`suit`) | `H` |
| Agarrar / Montar (`grip`) | `V` |
| Girar Construção (`grip_turn`) | `Tab` |
| Giro no Ar — Esquerda / Direita (`roll_left` / `roll_right`) | `Z` / `C` |
| Usar Poder / Roda de Poderes (`power`) | `B` / `Alt Esquerdo + B` |
| Modificadora (`modifier`) | `Alt Esquerdo` |

### 🔀 Teclas Reorganizadas (livres de conflito)

| Mod / Ação | Tecla Padrão |
| :--- | :---: |
| **Simple Voice Chat** — Falar / Grupos / Esconder ícones | `Mouse 5` / `Page Up` / `End` |
| **Zume** — Zoom | `Mouse 4` |
| **Sophisticated Backpacks** — Abrir Mochila | `O` |
| **Supplementaries** — Aljava (Quiver) | `;` (`Ç` no teclado ABNT2) |
| **Quark** — Variantes / Trocar Hotbar / Voltar | `.` / `,` / *(sem tecla)* |
| **Xaero's Map** — Novo Waypoint / Ampliar Minimapa | `Page Down` / `Ctrl Direito` |
| **Map Atlases** — Colocar Pin | `Insert` |
| **Create Railways Navigator** — Opções de Overlay | `Home` |
| **Iris Shaders** — Recarregar / Ligar-Desligar / Escolher | `F8` / `F9` / `F10` |
| **Punchy Moves** — Câmera / Emotes / Olá / Menu Principal | `Num 0` / `Num 1` / `Num 2` / `Num 9` |
| **Punchy Moves** — Câmera Livre / Emote Static | *(sem tecla)* |
| **Essential** — Roda de Emotes / Outros atalhos | `Alt Direito` / *(sem tecla)* |

> **Dica:** *Voz (`Mouse 5`)* e *Zoom (`Mouse 4`)* usam botões laterais do mouse. Se o seu mouse não tiver botões laterais, basta trocar livremente em **Opções → Controles** — o modpack preserva suas alterações pessoais.

---

## 🎨 Resource Packs & Shaders Inclusos

<details>
<summary><b>📦 Resource Packs (12)</b></summary>

- `Bare Bones 1.21.11.zip` + `Bare Bones x Fresh Animations 1.10.4.zip` + `Bare Bones x Mods.zip`
- `FreshAnimations_v1.10.4.zip` + `FA+Quivers-v2.2.zip`
- `HyperPunchy-v2.8.zip`
- `Modded Swords x Punchy! 1.21.1 v1.3.2.zip`
- `Drigo 3D Lantern's x Punchy.zip`
- `Fluid & Foolish 1.0.1.zip`
- `Visual Effects+.zip`
- `Better-Leaves-9.6.zip`
- `Just 3D Potions 1.2.zip`

</details>

<details>
<summary><b>🌅 Shader Packs (5)</b></summary>

- `Bliss_v2.1.2_(Chocapic13_Shaders_edit) + Clrwl_1.0.5.zip` *(compatível com Colorwheel)*
- `Bliss_v2.1.2_(Chocapic13_Shaders_edit).zip`
- `ComplementaryReimagined_r5.9.3.zip`
- `photon_v1.4.zip`
- `Solas Shader V3.9.zip`

</details>

---

## 🚀 Como Instalar e Jogar

1. **Baixe a versão mais recente do `Create+.mrpack`** na página de [Releases (`latest`)](https://github.com/charles-gabriel-cc/create-plus-server/releases/latest) do repositório.
2. **Importe no Modrinth App** (recomendado) ou **Prism Launcher**.
3. **Aloque entre 8 GB e 10 GB de RAM** nas configurações da instância (Java 21) — veja [`docs/OTIMIZACAO_FPS.md`](docs/OTIMIZACAO_FPS.md) para argumentos ZGC recomendados.
4. *(Opcional, mas recomendado)* **Atualização automática antes de abrir o jogo (Pre-launch):**
   - O `.mrpack` já inclui [`packwiz-installer-bootstrap.jar`](packwiz-installer-bootstrap.jar) e [`atualizar-mods.bat`](atualizar-mods.bat).
   - **Modrinth App** (*Settings → Hooks → Pre-launch*):
     ```text
     atualizar-mods.bat
     ```
     *(ou o caminho completo, ex.: `"D:\Modrinth\profiles\Create+\atualizar-mods.bat"`)*
   - **Prism Launcher** (*Settings → Custom Commands → Pre-launch command*):
     ```text
     java -jar packwiz-installer-bootstrap.jar https://raw.githubusercontent.com/charles-gabriel-cc/create-plus-server/main/pack.toml
     ```
   - Sem o *Pre-launch*, o **AutoModpack** também sincroniza tudo automaticamente ao conectar no servidor (basta reiniciar o jogo quando ele pedir).

---

## 🛠️ Manutenção, Packwiz Híbrido & Deploy Automático

Repositório sincronizado diretamente com o perfil **Create+** (`D:\Modrinth\profiles\Create+`), integrado ao **Packwiz** (modo híbrido) e com deploy automático para o servidor da **EnxadaHost** (`b31b9e05`) + **AutoModpack**.

### Como funciona

- **Packwiz híbrido ([`pack.toml`](pack.toml), [`index.toml`](index.toml), [`.packwizignore`](.packwizignore), `*.pw.toml`)**:
  - Os arquivos `.jar` e `.zip` continuam sendo versionados normalmente no Git junto com os metadados do Packwiz (`.pw.toml`, `pack.toml`, `index.toml`).
  - Você pode adicionar, atualizar ou remover mods/resourcepacks/shaderpacks tanto pela interface do **Modrinth App** quanto pelo terminal com **`packwiz`** (`packwiz modrinth add <slug>`, `packwiz update --all`, `packwiz remove <slug>`).
  - Ao fazer qualquer `git commit` (pelo VS Code, GitHub Desktop ou terminal — via hook `pre-commit` em [`scripts/pre-commit`](scripts/pre-commit)) ou ao rodar [`sincronizar-github.bat`](sincronizar-github.bat) / `python scripts/sync_packwiz.py`, a sincronização nos dois sentidos acontece automaticamente:
    - Mudanças feitas no **Modrinth App** geram, atualizam ou removem os `.pw.toml` correspondentes via API do Modrinth.
    - Mudanças feitas via **`packwiz` CLI** baixam, atualizam ou removem os `.jar`/`.zip` locais automaticamente.
    - Arquivos que não existem no Modrinth (como `mods/let_it_walk-0.1.5.jar`, `mods/toomanyrecipeviewers-0.9.0+mc.21.1.jar` e `resourcepacks/Visual Effects+.zip`) são mantidos fora da lista de ignore do `.packwizignore` para entrarem na pasta `overrides/` do `.mrpack`.
- **`mods/`** e **`server-mods/`**:
  - Durante o deploy automático ([`.github/workflows/deploy.yml`](.github/workflows/deploy.yml)), o script [`scripts/deploy_enxadahost.py`](scripts/deploy_enxadahost.py) usa os metadados `side` dos `.pw.toml` (além da inspeção dos `.jar` e API do Modrinth) para enviar mods de servidor/ambos para `/mods` e mods client-only para `/automodpack/host-modpack/main/mods`.
  - Mods exclusivos do servidor (como `DirectAuth`, `AntiXray` e `MinerTrack`) ficam em `server-mods/` e não entram no cliente nem no `.mrpack`.
- **`resourcepacks/`** e **`shaderpacks/`**: sincronizados automaticamente com `/automodpack/host-modpack/main/`.
- **`config/`**: arquivos alterados em `config/` no commit são enviados automaticamente para `/config/` no servidor.
- **AutoModpack + `.mrpack` automático**:
  - Após qualquer push na branch `main`, o GitHub Actions atualiza o servidor na EnxadaHost, dispara `automodpack generate` e gera/publica o arquivo **`Create+.mrpack`** tanto como artefato da execução quanto na release **`latest`** do GitHub.

### Scripts Úteis de Desenvolvimento

| Script | Uso |
| :--- | :--- |
| [`sincronizar-github.bat`](sincronizar-github.bat) | Sincroniza o Packwiz, cria commit e faz `git push origin main` (dispara deploy na EnxadaHost). |
| `python scripts/sync_packwiz.py` | Sincroniza manualmente os metadados do Packwiz (`*.pw.toml`, `index.toml`, `pack.toml`). |
| `python scripts/generate_ftb_quests.py` | Regera o livro de FTB Quests a partir dos mods instalados. |
| `python custom-mods/keybind-defaults/build.py` | Recompila `mods/createplus-keybind-defaults-1.0.0.jar`. |
| `python custom-mods/server-help/build.py` | Recompila `server-mods/createplus-server-help-1.0.0.jar`. |
