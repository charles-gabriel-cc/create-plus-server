# Decisões de Balanceamento & Revisão de Receitas — Create+

Documento vivo que registra todas as diretrizes, ajustes já aplicados, itens protegidos (vetados) e pendências da próxima rodada de balanceamento do servidor **Create+** (NeoForge 1.21.1).

---

## 1. Diretriz Central do Servidor

- **Sem grind punitivo:** não queremos deixar o jogo artificialmente difícil ou lento.
- **Foco em paridade e limpeza:**
  1. **Eliminar redundâncias** (itens, blocos, cabos e máquinas duplicadas poluindo o EMI e a progressão).
  2. **Corrigir incompatibilidades ocultas entre mods** (tags faltando, receitas quebradas/legadas, trajes não reconhecidos pelo sistema de pressão/radiação).
  3. **Nivelar caminhos onde uma opção é absurdamente superior** e anula outros mods do pack.
- **Regra do EMI:**
  - Todo **item redundante ou banido** que perder todas as receitas deve entrar em `HIDDEN_ITEMS` no [`custom-mods/recipes/build.py`](../custom-mods/recipes/build.py) (`assets/emi/index/stacks/createplus_recipes_hidden.json` + tag `c:hidden_from_recipe_viewers`), desaparecendo completamente da lista e da busca do EMI.
  - Quando apenas uma **receita de atalho** de um item normal for removida (ex.: lava ou maçã dourada), somente aquela receita some e o item continua visível no EMI com sua rota padrão.
- **Arquitetura única:** todas as sobrescritas de receitas, tags, ocultação no EMI e eventuais ajustes leves em Java ficam centralizados em [`custom-mods/recipes/`](../custom-mods/recipes/) (`mods/createplus-recipes-1.0.0.jar`).

---

## 2. ✅ Já Implementado (Rodada 1 — commits `9620a5d` e `681b397`)

- **Mods removidos:**
  - `Infinite Trading` (`infinitetrading-1.21.1-6.0.jar` + `config/serilum/infinitetrading.json`) — villagers voltaram a respeitar travamento/restock vanilla.
  - `Potion Stacks` (`potionstacks-1.0.0.jar`) — poções voltaram a ocupar 1 slot cada.
- **Encantamentos (`config/`):**
  - `config/easymagic-server.toml`: `reroll_enchantments = false`, `lenient_bookshelves = false`, `chiseled_bookshelf_enchanting_power = "NONE"`.
  - `config/easyanvils-server.toml`: restaurado para comportamento vanilla (`too_expensive_limit = 40`, `halved_book_costs = false`, `free_renames = "NAME_TAGS_ONLY"`, `rename_and_repair_costs = "VANILLA"`, `prior_work_penalty = "VANILLA"`, `penalty_free_enchants_for_books = false`, `penalty_free_renames_and_repairs = false`, `anvil_break_chance = 0.12`).
  - `config/quark-common.toml`: `"Ancient Tomes" = false` e `"Matrix Enchanting" = false`.
  - `config/create_enchantment_industry-server.toml`: `ignoreEnchantmentCompatibility = false` *(mantendo o Create: Enchantment Industry como via principal de encantamento avançado/impressão)*.
- **Sophisticated Backpacks (`config/` + `createplus-recipes`):**
  - `config/sophisticatedbackpacks-server.toml`: `maxUpgradesPerStorage = ["stack_upgrades|1", "furnace_upgrades|1", "jukebox_upgrades|1"]`.
  - `config/sophisticatedcore-common.toml` + `createplus-recipes`: banidos e ocultados no EMI `stack_upgrade_omega_tier` e `inception_upgrade`.
  - 17 receitas de upgrades utilitários integradas com componentes do Create *(tiers de mochila mantidos originais)*.
- **Aço unificado no `Alloyed` (`createplus-recipes`):**
  - Desativado o bypass sem calor `createnuclear:mixing/steel` e os 6 craftings duplicados de aço do `Create Nuclear`.
  - Ocultados no EMI `createnuclear:steel_ingot`, `createnuclear:steel_block` e `createnuclear:steel_nugget`.
  - Adicionada conversão 1:1 `createnuclear:steel_ingot` → `alloyed:steel_ingot` para estoques antigos.
- **Alex's Caves Nuclear Bomb (`config/alexscaves-general.toml` + `createplus-recipes`):**
  - `nuke_max_block_explosion_resistance = 0` (sem quebra de blocos) e `nuclear_explosion_size_modifier = 1.5`.
  - Receita endurecida exigindo `alexscaves:block_of_uranium`, `alexscaves:uranium_rod`, `alexscaves:fissile_core`, `createnuclear:enriched_yellowcake` e `#c:storage_blocks/steel`.
- **Create: Lanterns — Ajustes iniciais (`config/createlanterns-server.toml`, `config/clanternsadditions-server.toml` e `createplus-recipes`):**
  - Desativadas (`enabled = false`), removidas receitas de pó e ocultadas no EMI as 5 luzes meme (`xbox`, `playstation`, `steam`, `whatsapp`, `miku` — 21 itens e 10 receitas).
  - `ringPoweredFurnaces = false` (`clanternsadditions-server.toml`).
  - `[centralBattery]`: `radius = 32.0`, `rpm = 0`, `stressCapacity = 0.0`, `heatsBurners = false` *(sem SU ou superaquecimento gratuito)*.
  - `[hardLight]`: `ringFuelsMachines = true` mantido, com `machineFuelCost = 1.0`.
- **Unificação técnica:** `createplus-harness-recipes` + `createplus-balance-recipes` unificados em [`custom-mods/recipes/`](../custom-mods/recipes/) (`mods/createplus-recipes-1.0.0.jar`).

---

## 3. ✅ Já Implementado (Rodada 2 — compatibilidade, paridade e limpeza do EMI)

### 3.1 Consertos & Incompatibilidades
- [x] **Trajes de mergulho no `Crush Depth`** (`config/crush_depth-common.toml`): registrados os trajes de *Hybrid Aquatic* (`diving_*`, `glowing_diving_*`, `reinforced_diving_*`), *Planetary Expansion* (`sea_diver_*`) e *Create: Deep Seas* (`diving_chestplate`, `diving_leggings`) em `armorBonuses`. *(Impacto EMI: nenhum)*
- [x] **Radiação `Alex's Caves` + `Create Nuclear`** (`createplus-recipes`): adicionados `alexscaves:hazmat_mask`, `hazmat_chestplate`, `hazmat_leggings`, `hazmat_boots` em `createnuclear:anti_radiation_armor` (e `hazmat_mask` em `anti_radiation_helmet`) e ocultadas no EMI as 16 variações tingidas da armadura do *Create Nuclear* (`64` ícones removidos; conjunto padrão `default_anti_radiation_*` visível).
- [x] **Ignitium Elytra no `Aileron`** (`createplus-recipes`): adicionada `cataclysm:ignitium_elytra_chestplate` na tag `data/aileron/tags/item/elytra.json`. *(Impacto EMI: nenhum)*
- [x] **Slabs lunares quebradas (`Cosmonautics`)** (`createplus-recipes`): corrigidas `lunar_regolith_slab`, `lunar_regolith_brick_slab` e `lunar_shattered_regolith_slab` para padrão `XXX` (`count: 6`). *(Impacto EMI: receita corrigida na bancada)*
- [x] **Compatibilidade legada do `Miner's Delight`** (`createplus-recipes`): portadas `empty_milk_cup`, `empty_water_cup`, `fill_milk_cup` e `fill_water_cup` para `data/minersdelight/recipe/create/...` no schema 1.21.1 do Create (`neoforge:single` / `neoforge:tag`). *(Impacto EMI: receitas exibidas no EMI)*
- [x] **Conflitos pontuais de bancada** (`createplus-recipes`): `cataclysm:purpur_tiles` movido para `2x2` `minecraft:purpur_pillar` (liberando `2x2` `purpur_block` para `brick_and_mortar:purpur_bricks`); desativados e ocultados no EMI os para-raios encerados/oxidados duplicados do `Friends & Foes` frente aos do `VanillaBackport` (com conversão 1:1 para `friendsandfoes:waxed_lightning_rod` → `minecraft:waxed_lightning_rod`).
- [x] **Duração de combustível nuclear** (`config/createnuclear-server.toml` + `CRodsMixin`): `uranium_rod_lifetime_ticks`, `graphite_rod_lifetime_ticks` e `"Thorium rod lifetime (in ticks)"` elevados de `3600` (3 min) → `36000` (30 min), com teto do `CRods` ampliado via mixin (`5000` → `720000`) para não sofrer clamp no boot. *(Impacto EMI: nenhum)*
- [x] **Proteção de TPS multiplayer** (`config/alexscaves-general.toml`): `sugar_rush_slows_time = false`. *(Impacto EMI: nenhum)*

### 3.2 Fim das Redundâncias *(com ocultação no EMI)*
- [x] **Unificar Latão no `Create`** (`createplus-recipes`): desativados os 6 craftings de latão do *Thaumaturge*, atualizadas as 5 receitas hardcoded do *Create: Thaumaturgy* (`aura_churner`, `brass_gutter_plate`, `primal_distiller`, `steam_alembic`, `vis_still`) para `#c:plates/brass`, adicionadas conversões 1:1 para estoques antigos e ocultados `thaumaturge:{ingot_brass,plate_brass,nugget_brass,metal_brass}` no EMI.
- [x] **Unificar `plant_oil` no `Create Diesel Generators`** (`createplus-recipes`): desativada `electroenergetics:compacting/plant_oil` e ocultados `electroenergetics:plant_oil_bucket` e fluido `electroenergetics:plant_oil` no EMI (`transformer_oil` já lê `#c:plantoil`).
- [x] **Remover duplicatas do `Quark`** (`config/quark-common.toml` + `createplus-recipes`): `Backpack = false`, `Crate = false`, `"Enable Beetroot/Carrot/Potato Crate" = false`, `"Enable Chorus Fruit Block" = false`, receitas de craft/uncraft desativadas e os 6 itens ocultados no EMI.
- [x] **Unificar elétrica no `Electro Energetics`** (`config/createthrusters-server.toml` + `createplus-recipes`): `alternator`, `andesite_cable` e `industrial_motor` do *Create Thrusters* desativados, com receitas removidas e itens ocultados no EMI; `createthrusters:rcs_thruster` alinhado para `#c:plates/titanium` e `createpropulsion:ion_thruster` corrigido de itens inexistentes `simulated:*` para `electroenergetics:accumulator`, `electroenergetics:inductor` e `#c:plates/platinum`.

### 3.3 Paridade Leve, Trens, Chunk Loading e Limites
- [x] **Atalhos do `Create Diesel Generators`** (`createplus-recipes`): desativadas `bulk_fermenting/lava`, `basin_fermenting/golden_apple` e `basin_fermenting/golden_carrot`. *(Impacto EMI: somem só os atalhos; itens seguem visíveis)*
- [x] **Comida Vanilla vs. *Farmer's Delight* / *Create: Factory*** (`CreatePlusRecipesMod` via `ModifyDefaultComponentsEvent`): ajustada a saturação de `minecraft:golden_carrot` (`14.4` → `6.0`), `cooked_beef`/`cooked_porkchop` (`12.8` → `7.0`) e `cooked_mutton`/`cooked_salmon` (`9.6` → `6.0`). *(Impacto EMI: nenhum)*
- [x] **Buff de velocidade dos Trens** (`config/create-server.toml`): `trainTopSpeed = 36.0`, `trainTurningTopSpeed = 18.0`, `poweredTrainTopSpeed = 56.0`, `poweredTrainTurningTopSpeed = 28.0`. *(Impacto EMI: nenhum)*
- [x] **Chunk Loading** (`config/openpartiesandclaims-server.toml` + `config/create_power_loader-server.toml`): `maxPlayerClaimForceloads = 2` e `[andesite].enableStatic = false` *(mantendo `[brass].enableStatic = true`)*. *(Impacto EMI: nenhum)*
- [x] **Limites anti-exploit leves**: `limitCaptureBlocks = true` e `maxCaptureBlocks = 2048` em `config/create_aeronautics_toolgun-container.toml`; `pickupPlayers = false` e `stackableEntities = false` em `config/carryon-common.toml`. *(Impacto EMI: nenhum)*

### 3.4 `Create: Lanterns` — Paridade com Armaduras, Submarinos e Espaço
- [x] **Desabilitar bloqueio de dano do traje** (`config/createlanterns-server.toml` e `defaultconfigs/createlanterns-server.toml`, `[suit]`): `protectionUntried = 0.0`, `protectionMaster = 0.0`, `costPerDamage = 0.0`, `upkeepPerSecond = 0.0` (mantendo `enabled = true` para visual na tecla `H`).
- [x] **Ajustar nichos** (`config/createlanterns-server.toml`, `defaultconfigs/createlanterns-server.toml` e `config/clanternsadditions-server.toml`): `ring.waterBreathing = false`, `powers.shoulderLaser.breakBlocks = false`, `flight.topSpeed = 55`, `flight.gears = [20, 35, 55]` e `suitNeededForProtection = true`.
- [x] **Remover imunidade passiva a dano de queda fora do voo ativo** (`custom-mods/lantern-compat`: `HeroLandingsMixin` + `FlightPoseMixin`): `HeroLandings.absorbsFall` passa a retornar `false` quando `!RingFlight.carries(player)` (mantendo pousos suaves em voo ativo e restaurando dano de queda vanilla e pose normal a pé/em combate).
- [x] **Dreno de energia perto de chefes do `Boss Checklist`** (`custom-mods/lantern-compat`: `BossRingDrain` + `RingTickerMixin`): carrega dinamicamente a lista completa do `Boss Checklist` (`boss_checklist:server_bosses_ids.json` + overrides/blacklist) e zera instantaneamente (`100% → 0%`) a energia do anel num raio de `36` blocos de qualquer boss vivo, suprimindo `willTrickle`/recarga e disparando `RingService.deplete`.

---

## 4. ❌ Vetado / Decidido NÃO Mexer (Regras Protegidas)

- **Tiers de mochila (`Sophisticated Backpacks`):** manter receitas originais de `backpack`, `copper_backpack`, `iron_backpack`, `gold_backpack`, `diamond_backpack` e `netherite_backpack`.
- **Teleporte (`config/ftbessentials.snbt`):** manter `/home`, `/tpa`, `/warp` e `blacklists` exatamente como estão (sem cooldown extra e sem bloqueio dimensional).
- **Farm de Ferro (`Iron Golem`):** não alterar a loot table do Iron Golem.
- **Economia, Villagers e FTB Quests:** não alterar trocas de Villagers (manter *Mending* e equipamentos de diamante), não mexer em drops de moedas *Numismatics* nem nas recompensas das *FTB Quests*.
- **`createlanterns:laser_cell`:** manter a taxa de falha original de 50% na *Sequenced Assembly*.
