# Guia de Otimização de FPS e Erros Conhecidos — Create+ (NeoForge 1.21.1)

Documento de referência para melhorar o desempenho no cliente (principalmente perto de farms do Create) e evitar incompatibilidades já diagnosticadas no modpack **Create+**.

---

## Por que o FPS cai perto de farms do Create mesmo olhando para o chão?

Mesmo quando a simulação principal roda no servidor e você está olhando para o chão, a **Render Thread** (single-thread) e o cliente no seu PC continuam trabalhando todo tick (20×/s) e todo frame para os chunks carregados ao redor:

1. **Client ticks das máquinas do Create:** engrenagens, esteiras, fans, deployers, pipes, contraptions e fluidos executam atualizações de animação, interpolação e áudio no cliente, mesmo fora da sua linha de visão.
2. **Reconstrução de chunks (Chunk Meshing):** cada alteração de bloco na farm (plantação crescendo/colhendo, redstone, fluido, luz dinâmica) força a CPU a reconstruir a malha do chunk.
3. **Entidades e Block Entities não oclusas:** sem *culling* adequado, a CPU continua processando e preparando itens em esteiras, drops e blocos funcionais atrás das paredes.

---

## Checklist de Otimização Dentro do Jogo

Todas as configurações abaixo são **100% client-side** — não alteram o funcionamento de nenhuma farm, redstone ou máquina no servidor.

### 1. Nowheel (maior impacto perto de farms do Create)
`Esc → Mods → Nowheel → Config`

- **Tick culling:** `ON` (`"tickCulling": true`)
- **Distance culling:** **MANTER EM `OFF`** (`"distanceCulling": false`)
- **Override Entity Culling limits:** `ON` (`"overrideEntityCulling": true`)

> O Nowheel 2.1.1 pausa o `clientTick` de block entities do Create fora da visão. O `SableCompat` do Nowheel 2.1.1 cobre apenas `Entity` (não `BlockEntity`), então `distanceCulling: true` oculta baús, ícones de *Redstone Link* e textos de placas dentro de dirigíveis do **Sable**.

### 2. EntityCulling (ocultar entidades da farm sem quebrar players no Sable)
`Esc → Mods → EntityCulling → Config → General`

- **Skip entity culling:** `OFF` (`"skipEntityCulling": false`)
- **Tick culling:** **MANTER EM `OFF`** (`"tickCulling": false`)
- **Skip Entities (`entityWhitelist`):** garantir que `minecraft:player` esteja listado (já vem configurado no pack).

### 3. Sodium (configuração de entidades compatível com Sable)
`Esc → Options → Video Settings → Performance`

- **Use Entity Culling:** **MANTER EM `OFF`** (`"use_entity_culling": false`)
- **CPU Render-Ahead Limit:** `3` (`"cpu_render_ahead_limit": 3`) — reduz bloqueios de espera em `glfwSwapBuffers` sem sacrificar compatibilidade.

### 4. MoreCulling (placas em aeronaves do Sable)
`Esc → Options → Video Settings → More Culling`

- **Sign Text Culling:** **MANTER EM `OFF`** (`signTextCulling = false`) — evita que o texto de placas em dirigíveis do Sable suma dependendo da direção em que a placa está virada.

### 5. Flywheel / Colorwheel (modo `instancing` obrigatório)

> [!IMPORTANT]
> **O modo `instancing` (`colorwheel:instancing`) DEVE permanecer ativado.** Não troque para `flywheel:indirect` nem desative o instancing.

Em `config/flywheel-client.toml` (ou via `/flywheel backend`):
- `backend = "colorwheel:instancing"`
- `limitUpdates = true`
- `lightSmoothness = "FLAT"`

### 6. Better Biome Blend (custo de rebuild de chunks)
`Esc → Options → Video Settings → Quality`

- Reduzir **Biome Blend** de `29x29` (raio `14`) para **`5x5` ou `7x7`** (raio `2`–`3`).
- Com raio `14`, cada rebuild de chunk perto de uma farm calcula uma grade de 29×29 (841 blocos) para suavização de cor de bioma.

### 7. LambDynamicLights
`Esc → Options → Video Settings → Dynamic Lights` *(ou `Mods → LambDynamicLights → Config`)*

- Trocar o modo de **`Fancy`** para **`Fast`** (ou **`Off`**).

### 8. Shaders — Complementary Reimagined (maior impacto ao olhar para o horizonte)
`F10` *(ou `Esc → Options → Video Settings → Shader Packs → Shader Pack Settings`)*

- **Player Shadow:** `OFF` (`PLAYER_SHADOW=-1`) — evita renderizar o jogador e as animações do **Punchy Moves** no *Shadow Pass* (~3,5% da `Render thread` economizados mantendo todas as sombras do mundo).
- **Water Reflection Quality:** `Potato` (`WATER_REFLECT_QUALITY=1`, ou `Sky only` = `0`) — remove o *ray-tracing* em *screen-space* em grandes superfícies de água no horizonte.
- **Cloud Quality:** `Low` (`CLOUD_QUALITY=1`) — mantém as nuvens 3D Reimagined reduzindo o custo no céu do horizonte.
- **Shadow Quality:** `Low` (`SHADOW_QUALITY=1`)
- **Shadow Distance:** `4`–`5` chunks (`shadowDistance=64.0`–`80.0`, e `maxShadowRenderDistance=4`–`5` em `config/iris.properties`)
- **Block Reflection Quality:** `OFF` (`BLOCK_REFLECT_QUALITY=0`)
- Em `Esc → Options → Video Settings`: **Entity Shadows:** `OFF` (`entityShadows:false`, redundante com shaders).

### 9. Render Distance + Voxy + Whitecap (horizonte e água)
- **Render Distance:** **`8`** em `Video Settings` (`renderDistance:8`) — o **Voxy** preenche o horizonte a partir do chunk 9, cortando ~36% dos chunks reais, entidades e máquinas do Create na CPU.
- **Voxy (`config/voxy-config.json`):** `section_render_distance: 6.0` e `sub_division_size: 64.0` — reduz bastante os triângulos de LOD ao olhar para o horizonte mantendo montanhas distantes nítidas.
- **Whitecap (`config/whitecap.json`):** `radius: 256`, `quality: 2` e `distantWaveRange: 1024` — reduz o custo de varredura e renderização de ondas à distância.

### 10. Ajustes opcionais (deixar ligados por padrão)

Os itens abaixo podem permanecer ligados normalmente e só precisam ser ajustados caso um perfil do Spark indique gargalo específico:

- **Partículas e som do Create:** o modpack já conta com **AsyncParticles** para aliviar o custo de partículas na thread principal. Se houver dezenas de *Encased Fans* juntos, é possível reduzir `Fan Particle Density` (padrão `0.5`) ou desligar `Enable Ambient Sounds` em `Esc → botão do Create → Configure → Client Settings`, ou ajustar partículas no Sodium Extra.
- **Voxy (`Ingest`):** pode permanecer ligado; afeta apenas a atualização do mapa de LODs de longa distância além da *Render Distance* normal.

---

## Otimização no Modrinth App (Java 21 / Memória)

No **Modrinth App** → instância **Create+** → **Settings → Java and memory → Java arguments**:

```text
-XX:+UseZGC -XX:+ZGenerational -XX:SoftMaxHeapSize=8192M -XX:ZUncommitDelay=30
```

- Passa a valer no próximo reinício do jogo.
- O ZGC geracional do Java 21 reduz pausas de *Garbage Collector* e micro-travadas. Com 280+ mods, Voxy, OpenGL e Metaspace, o processo real (`javaw.exe`) consome **`-Xmx` + ~5 GB** no Windows. Usar **`-Xmx10240M` (10 GB)** junto com `SoftMaxHeapSize=8192M` e `ZUncommitDelay=30` evita que o ZGC segure memória ociosa após o carregamento e estoure sistemas com 16–32 GB de RAM.

---

## Como Diagnosticar Gargalos com o Spark

Se o FPS continuar baixo em algum ponto específico da base:

1. Vá até o local do problema (inclusive olhando para o chão, se for o caso) e execute no chat:
   ```text
   /sparkc profiler start --timeout 30
   ```
2. Aguarde 30 segundos sem sair do local.
3. Abra o link `https://spark.lucko.me/...` gerado no chat e inspecione principalmente a **`Render thread`** para identificar qual mod ou rotina está consumindo mais milissegundos por frame.

---

## Erros, Incompatibilidades e Armadilhas Conhecidas no Create+

### 1. Amigo/player congelado atrás de naves (`Sable` + `EntityCulling` / `Sodium`)
- **Sintoma:** jogadores embarcados em sub-levels/naves do **Sable** ficam renderizados travados atrás da nave e não acompanham o movimento para quem está olhando de fora.
- **Causa:** `EntityCulling` com `tickCulling: true` pausa o `tick()` e a interpolação de entidades oclusas pelo casco da nave; além disso, `Sodium` com `use_entity_culling: true` testa visibilidade usando o chunk original e pode esconder entidades em sub-levels do Sable.
- **Solução aplicada (commit `2ffc8898`):** manter `tickCulling: false` no `config/entityculling.json`, `use_entity_culling: false` no `config/sodium-options.json` e `minecraft:player` nas whitelists do EntityCulling.

### 2. Flywheel / Colorwheel — obrigatoriedade do modo `instancing`
- **Regra do pack (commit `1d432673`):** `config/flywheel-client.toml` deve permanecer com `backend = "colorwheel:instancing"` (com `limitUpdates = true` e `lightSmoothness = "FLAT"`).
- **Motivo:** garante compatibilidade do Flywheel com Colorwheel / Iris no modpack; não alterar para `flywheel:indirect` nem desativar `instancing`.

### 3. Better Biome Blend no máximo (`14` / `29x29`)
- **Sintoma:** quedas bruscas de FPS e travadas sempre que blocos atualizam dentro de chunks com farms ativas.
- **Causa:** `betterBiomeBlendRadius:14` em `options.txt` força cálculo de 29×29 blocos por posição a cada reconstrução de malha de chunk.
- **Solução:** reduzir para `5x5` ou `7x7` em *Video Settings → Quality*.

### 4. `SableXaeroMaps` rasterizando contraptions na Render Thread
- **Observado nos logs:** mensagens frequentes de rasterização (`world contraption ... raster ... [trigger: contraption motion]`) rodando diretamente na `Render thread` enquanto contraptions/sub-levels do Sable se movem.
- **Ponto de atenção:** se houver engasgos ao pilotar ou ficar perto de contraptions móveis do Sable, verificar `com.sablexaeromaps` em um profile do `/sparkc`.

### 5. `Sable` UDP networking causando erros de Netty
- **Sintoma:** erros de decodificação de rede (`Netty decode errors`) com o pipeline UDP do Sable.
- **Solução aplicada (commit `e4ed50e`):** manter `attempt_udp_networking = false` em `config/sable-client.toml`.

### 6. `GPUBooster` + `Voxy`/`Roxy` e mensagens `GL_INVALID_OPERATION`
- **Observado nos logs:** `[Roxy]: Disabled GPUBooster renderbuffer depth because Voxy requires a sampleable depth texture`, além de ocorrências de `OpenGL debug message: id=1282 ... GL_INVALID_OPERATION error generated. Array object is not active.` em sessões com o stack gráfico ativo.
- **Nota:** o conflito de *renderbuffer depth* já é tratado automaticamente pelo Roxy/Voxy. Se surgirem falhas visuais ou travamentos graves de OpenGL em algum PC, vale testar desativar temporariamente o `GPUBooster`.

### 7. NVIDIA + Sodium (`NVIDIA_THREADED_OPTIMIZATIONS_BROKEN`) e overlays
- **Observado nos logs:** `[Sodium]: Sodium has applied one or more workarounds to prevent crashes or other issues on your system: [NVIDIA_THREADED_OPTIMIZATIONS_BROKEN]` e `RivaTuner Statistics Server (RTSS) has injected into the process!`.
- **Recomendação:** manter o driver da GPU NVIDIA atualizado e **não** forçar *Threaded Optimization = On* no Painel de Controle da NVIDIA para o executável `javaw.exe`. Overlays externos injetados em OpenGL (como **RTSS** / RivaTuner) também podem adicionar *overhead* e sincronização de quadros.

### 8. Avisos esperados na inicialização (não são erro)
- **`Sable` + `Flywheel`:** o log exibe `NOTE: Sable is loaded with Flywheel. Sable contains extensive shader overrides and a full light-storage replacement.` — aviso esperado no modpack.
- **`PowerGrid`:** o log exibe `Native backend failed to load. Accelerated solver will not be available!` — fallback automático para o solver em Java.

### 9. Baús invisíveis, ícones do Redstone Link e texto de placas sumindo em aeronaves (`Sable` + `Nowheel`)
- **Sintoma:** baús ficam invisíveis, ícones de filtro/itens em *Redstone Links* somem e textos de placas desaparecem dentro de dirigíveis/sub-levels do **Sable**.
- **Causa:** o `Distance culling` do Nowheel 2.1.1 (`nowheel-2.1.1`) compara o `BlockPos` bruto do *plot* do Sable (a milhares de chunks do jogador) contra o raio de 8 chunks em volta do jogador. O `SableCompat` do Nowheel 2.1.1 só registra whitelist dinâmica para `Entity`, esquecendo `BlockEntity`, fazendo o `BlockEntityRenderDispatcherMixin` cancelar a renderização de todos os *Block Entities* da aeronave (e pausando o `clientTick` dos blocos do Create nela).
- **Solução aplicada:** manter `"distanceCulling": false` em `config/nowheel.json` (`Esc → Mods → Nowheel → Config → Distance culling: OFF`). `tickCulling` e `overrideEntityCulling` continuam ligados.

### 10. Texto de placas sumindo conforme a direção na aeronave (`Sable` + `MoreCulling`)
- **Sintoma:** mesmo com o `Distance culling` do Nowheel desligado, algumas placas no dirigível ficam sem texto enquanto outras (viradas para outra direção) mostram o texto normalmente.
- **Causa:** o `SignRenderer_textMixin` do MoreCulling (`signTextCulling = true`) decide se o jogador está na frente ou atrás da placa comparando `camera.getPosition()` (mundo normal) com `blockPos.getCenter()` (coordenadas brutas do *plot* do Sable) e `FACING`. Placas viradas para o lado oposto à direção do *plot* são consideradas "de costas" e têm o texto ocultado.
- **Solução aplicada:** manter `signTextCulling = false` em `config/moreculling.toml` (`Esc → Options → Video Settings → More Culling → Sign Text Culling: OFF`).

### 11. `Cosmonautics` redesenhando textura de plasma estelar no Overworld (`createplus-sky-throttle`)
- **Sintoma:** `SkyHandler.ensureStarPlasmaTexture` (`StarNoise.fbm`) consumindo **3%–9%** da `Render thread` mesmo em terra firme no Overworld (inclusive com `enableCustomSky = false`).
- **Solução aplicada (`custom-mods/sky-throttle`):** o mod `createplus-sky-throttle` pula o redesenho contínuo da textura `STAR_PLASMA` em dimensões `minecraft:*` abaixo de `Y = 320` após a criação inicial e limita a atualização para **1 Hz** (`INTERVAL_TICKS = 20`) no espaço/alta altitude.
