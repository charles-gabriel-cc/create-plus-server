# Plano Oficial — Joias do Infinito & Colonização Espacial (Create+)

> **Mod:** `createplus_infinity` (`scripts/infinity-stones/` → `mods/createplus-infinity-1.0.0.jar`)  
> **Stack:** Minecraft **1.21.1** · **NeoForge `21.1.266`** · **GeckoLib `4.9.5`** · **Curios `9.6.1`**

---

## 1. Visão Geral

Transformar a exploração espacial do **Cosmonautics + Planetary Expansion** no grande endgame unificador do servidor **Create+**:
* Cada jogador/time precisa **colonizar os planetas** para desbloquear as **6 Joias do Infinito** e, ao conquistar todos os mundos, forjar a **Manopla do Infinito**.
* Cada Joia tem **dois papéis**:
  1. **Poder ativo + passivo no jogador** (na mão ou no slot de **Curios**), com **modelos 3D articulados (GeckoLib)** e **efeitos 3D emissivos únicos**.
  2. **Amplificador de sistemas do modpack** — podendo ser encaixada num **Pedestal Cósmico** na base ou nave para turbinar fábricas, energia, naves, anéis dos Lanternas, encantamentos e combate contra bosses.

---

## 2. Progressão por Colonização

### O que conta como "colonizar" um planeta
Para impedir que um jogador apenas pouse e saia voando de Lanterna, a colonização exige:
1. Ir até a dimensão do planeta.
2. Instalar e ativar um **Marco Colonial** (bloco próprio do mod ou `Beacon` / `Space Transporter` / `Gravity Generator` + proteção de abrigo fechada).
3. Registrar a colônia via interação no Marco (salvo em `SavedData` do servidor, visível em `/colonias`).

### Mapa de Desbloqueio das Joias (11 mundos espaciais)
| Joia | Planetas necessários para desbloquear | Tema |
| :--- | :--- | :--- |
| 🔵 **Joia do Espaço** | **Moon** + **Velo** | Viagem espacial, portais e naves |
| 🟣 **Joia do Poder** | **Venus** + **Fulgor** | Energia, radiação e força bruta |
| 🟢 **Joia do Tempo** | **Ice World** + **Titan** | Aceleração de máquinas e controle temporal |
| 🔴 **Joia da Realidade** | **Mars** + **Ferra** | Construções, matéria e distorção |
| 🟠 **Joia da Alma** | **Ignis** | Vida, anéis de poder e combate contra bosses |
| 🟡 **Joia da Mente** | **Thalassa** + **Cerulea** | Conhecimento, XP, encantamentos e radar |
| 🧤 **Manopla do Infinito** | **Todos os 11 mundos colonizados** + reunir as **6 Joias** | Une todos os poderes + **Estalo** |

*(Os 7 planetas das Tropas dos Lanternas continuam como progressão paralela do `Create: Lanterns` — opcionalmente podendo dar um título/bônus cosmético extra se colonizados.)*

---

## 3. Integração de Cada Joia com o Modpack

| Joia | Mods Integrados | Efeito no Portador (Mão / Curios) | Efeito no Pedestal Cósmico (Base / Nave) |
| :--- | :--- | :--- | :--- |
| 🔵 **Espaço** | `Cosmonautics`, `Planetary Expansion`, `Aeronautics` | • Portal circular 3D (40m) + **Âncora Interplanetária** entre colônias.<br>• Sem dano de queda. | • **Na nave:** reduz drasticamente (ou zera) o consumo de combustível dos propulsores e do *Warp Drive*. |
| 🟣 **Poder** | `Create`, `Create: Nuclear`, `PowerGrid`, `Big Cannons`, `Cataclysm` | • Feixe cósmico 3D em dupla hélice + onda de choque.<br>• **Imunidade à radiação do Create Nuclear** + Força II / Haste II + bônus em armas pesadas. | • **Na fábrica:** Pedestal Cinético que gera **SU/RPM de altíssimo nível** (motor cósmico balanceado) para a linha de produção. |
| 🟢 **Tempo** | `Create`, `Diesel Generators`, Plantações | • Cúpula temporal 3D com relógio místico (congela mobs e projéteis) + **Rebobinar 5s**.<br>• Velocidade e Haste temporários. | • **Na fábrica:** **Zona Temporal** (raio 8 blocos) que acelera ticks de máquinas do Create, fornalhas e plantações em **2x–3x**. |
| 🔴 **Realidade** | `Create: Lanterns` (Hard Light), `Thaumaturge` | • Onda de 18 fragmentos rubi que dissolve projéteis inimigos, limpa debuffs e dá escudo/regeneração.<br>• **Aumenta o limite de blocos e reduz o custo** de construções *Hard Light* do anel. | • **No laboratório:** reduz instabilidade/fluxo na *Infusion Matrix* (*Thaumaturge*) e libera transmutação de blocos raros. |
| 🟠 **Alma** | `Create: Lanterns` (Anéis), `Cataclysm`, `Deeper & Darker` | • Fluxos senoidais de dreno de vida + **Segunda Chance** contra morte (cooldown 60s).<br>• **Amplifica o anel dos Lanternas** (regeneração mais rápida e menor consumo de energia) + roubo de vida extra contra bosses. | • **Na base:** aura de cura contínua para aliados e proteção contra spawn hostil num grande raio. |
| 🟡 **Mente** | `Create: Enchantment Industry`, `Thaumaturge` | • Telecinese + controle mental (mobs lutam entre si) + mandala hexagonal.<br>• **Multiplicador de XP** (e XP líquido) + **Radar Mental** (revela minérios raros, baús e mobs). | • **Na sala de encantamento:** reduz custo de XP em bigornas/encantamentos e acelera geração de XP líquido. |
| 🧤 **Manopla** | Todos acima | • Alterna entre as 6 Joias (`R` ou `Shift + Scroll`) com HUD dedicado + **Estalo do Infinito** (desintegra metade dos inimigos em 40m + cura total). | • **Pedestal da Manopla:** exibe a Manopla 3D girando como troféu máximo e ativa uma aura reduzida na base. |

---

## 4. Regras de Multiplayer & Balanceamento

Configurável em `config/createplus_infinity-server.toml`:
* **Modo de Exclusividade:**
  * `UNIQUE_SERVER` *(padrão recomendado)*: só existe **1 unidade de cada Joia** no servidor inteiro. Se o dono morrer em PvP (ou ficar inativo por X dias), a Joia pode trocar de dono; se cair no void/lava, retorna com segurança ao Marco Colonial ou ao inventário do dono (nunca é perdida).
  * `PER_PLAYER`: cada jogador que colonizar os planetas ganha as suas (modo PvE cooperativo).
* **Balanceamento:**
  * Cooldowns configuráveis por Joia (e cooldown longo no Estalo).
  * Opção de desabilitar o Estalo contra jogadores em PvP (afeta apenas mobs hostis) e respeitar áreas protegidas/arenas de boss (`boss-arena-guard`).
  * Comandos administrativos: `/joias dar`, `/joias status` (mostra onde está cada Joia única), `/joias resetar`, `/colonias`.

---

## 5. Visual 3D e animações

**Encaixar e retirar módulos.** A manopla começa vazia, inclusive nas versões que ainda não guardavam módulos. Segure a manopla em uma mão e a joia na outra. Use **Shift + clique direito** para encaixar. A joia fica guardada na manopla, com seus dados originais. Para recuperar a joia, abra a roda, escolha a joia e selecione **Retirar**. A outra mão recebe a joia se estiver livre. Caso contrário, é preciso ter espaço no inventário.

**Roda de habilidades.** Pressione **J** segurando uma joia ou a manopla. Uma joia avulsa abre suas três habilidades. A manopla abre a roda com as joias instaladas e libera o Estalo quando todos os seis encaixes estão ocupados. Na segunda roda, escolha a habilidade da joia. O botão direito volta à roda de joias enquanto o menu está aberto. Depois da seleção, o clique direito no jogo ativa a habilidade. A última escolha de cada joia é guardada no item.

| Joia | Habilidades |
|---|---|
| Espaço | Portal, Marcar âncora, Retornar |
| Poder | Feixe, Impacto, Sobrecarga |
| Tempo | Cúpula, Rebobinar, Acelerar |
| Realidade | Distorção, Escudo rubi, Desvanecer |
| Alma | Dreno, Restaurar, Proteção |
| Mente | Controle, Levitar, Revelar |

A manopla e as joias usam o TACZ 1.2.0-hotfix em primeira pessoa, incluindo os ossos que posicionam a mão do jogador e movimentam a câmera. O GeckoLib 4.9.5 renderiza os itens no inventário, no chão e em terceira pessoa. Os dois mods estão no Packwiz.

Os projetos editáveis da manopla e das joias ficam em `scripts/infinity-stones/blockbench/`. Ao exportar do Blockbench, use geometria e animação Bedrock (.geo.json e .animation.json). A joia usa um modelo com seis variações de textura e seis clipes de ativação. Para compilar e conferir se o TACZ lê os clipes do JAR, rode `python scripts/infinity-stones/build.py --check`.

* **Já implementado (`v1.0.0`):**
  * Manopla articulada com punho de bronze e ouro, placas dos dedos e seis encaixes separados. Cada joia entra e sai com seu próprio clipe no TACZ.
  * Camada emissiva (`AutoGlowingGeoLayer` + `_glowmask.png`).
  * Animações por keyframes: `idle`, `switch_stone`, `cast_fist`, `snap` e `cast` das Joias.
  * Efeitos 3D emissivos únicos por Joia (portal com rachaduras, feixe em dupla hélice, relógio místico na cúpula, 18 fragmentos rubi de Éter, fluxos senoidais da Alma, mandala hexagonal da Mente e supernova de 6 anéis coloridos no Estalo).
* **Melhorias planejadas:**
  * Destacar o brilho da joia ativa na manopla.
  * Modelo 3D animado do **Pedestal Cósmico** (com a Joia encaixada levitando e girando acima dele).
  * Sons customizados `.ogg` para o Estalo, abertura de portal e troca de Joia.

---

## 6. Roadmap de Implementação

* **Fase 1 — Protótipo Jogável 3D *(Concluída)*:** 6 Joias + Manopla em GeckoLib 3D, animações articuladas, 7 efeitos 3D exclusivos, HUD, *screen shake* e `/joias dar` prontos para teste singleplayer.
* **Fase 2 — Integrações com o Modpack:** conectar os bônus reais de cada Joia com `Create` (SU/tick acceleration), `Create: Lanterns` (energia/Hard Light), `Create: Nuclear` (imunidade à radiação), `Cosmonautics` (âncora interplanetária + economia de combustível), `Enchantment Industry` (XP) e `Curios` (slot de Relíquia).
* **Fase 3 — Bloco Pedestal Cósmico:** bloco 3D animado para encaixar Joias na base/nave e ativar os amplificadores de fábrica/nave.
* **Fase 4 — Sistema de Colonização & Unicidade:** Marco Colonial, rastreamento por planeta (`/colonias`), desbloqueio automático das Joias/Manopla, regra de exclusividade no servidor (`UNIQUE_SERVER` / `PER_PLAYER`), proteção anti-perda e arquivo de config TOML.
* **Fase 5 — Polimento & Deploy:** ajuste fino de balanceamento/cooldowns, sons customizados, testes em multiplayer e publicação via Packwiz/AutoModpack na EnxadaHost.
