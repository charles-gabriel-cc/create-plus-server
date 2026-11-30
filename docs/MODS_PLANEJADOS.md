# Mods Planejados — Create+ (NeoForge 1.21.1)

Lista de mods reservados para incluir futuramente no modpack (ainda **não** instalados).

---

## Pendentes

### 1. Cosmonautics: Deep Air
- **Link:** https://modrinth.com/mod/cosmonautics-deep-air
- **Fonte:** Modrinth (`packwiz modrinth add cosmonautics-deep-air`)
- **Compatibilidade:** Minecraft 1.21.1 — NeoForge
- **Dependências (já no pack):** `Cosmonautics`, `Create: Deep Seas`
- **O que faz:** Ponte entre *Create: Deep Seas* e *Cosmonautics* que permite respirar dentro de compartimentos selados e oxigenados usando os sistemas do *Deep Seas* para fornecer ar e gravidade localizada no espaço.
- **Observações:**
  - É uma ponte temporária até o *Cosmonautics* implementar mecânica nativa de oxigênio.
  - Por conta da limpeza de memória do *Deep Seas*, pelo menos uma sala da nave precisa conter ar para a gravidade funcionar corretamente.

### 2. Create Deep Seas: Crush Depth
- **Link:** https://www.curseforge.com/minecraft/mc-mods/crush-depth
- **Fonte:** CurseForge *(fora do Modrinth — ao instalar, colocar o `.jar` em `mods/` e verificar se entra nos overrides do `.packwizignore` via `scripts/sync_packwiz.py`)*
- **Compatibilidade:** Minecraft 1.21.1 — NeoForge
- **Dependências (já no pack):** `Create: Deep Seas`, `Create Aeronautics`
- **O que faz:** Estende a pressão oceânica do *Create: Deep Seas* (antes só em cascos de submarinos) diretamente para o jogador. Inclui dano por pressão em grandes profundidades, proteção escalonada por trajes de mergulho (ex.: cobre/netherite do Create) e encantamento *Abyssal Adaptation*, escuridão progressiva em águas profundas, correntes subaquáticas e o item *Fathometer* (medidor de profundidade).
- **Observações:**
  - Avaliar balanceamento com o *Hybrid Aquatic* (`diving_suit`) e com o *Create: Lanterns* (voo/sobrevivência subaquática) antes de subir para o servidor.

### 3. Alex's Caves (+ Alex's Caves - Tectonic Fix)
- **Link original:** https://www.curseforge.com/minecraft/mc-mods/alexs-caves
- **Complemento (datapack):** https://www.curseforge.com/minecraft/customization/alexs-caves-tectonic-fix *(corrige conflitos de geração de cavernas/biomas/fluidos com o `tectonic-3.0.28-neoforge-21.1.jar`, que já está no pack)*
- **Fonte:** CurseForge *(atenção à versão/loader — ver observações abaixo)*
- **Compatibilidade:** ⚠️ **Sem versão oficial para 1.21.1 NeoForge** até o momento. Para rodar no Create+ (1.21.1 NeoForge), será preciso aguardar release oficial ou usar um dos ports comunitários não oficiais no CurseForge:
  - **Alex's Caves Neo** *(TysonTheEmber)*
  - **Alex's Caves RENEWED** *(Hooneybadgers)*
  - **Alex's Caves (Unofficial Port)** *(Raguto)*
- **Dependências:** `Citadel` (ou equivalente exigido pelo port escolhido)
- **O que faz:** Adiciona 6 biomas subterrâneos massivos e exclusivos (*Magnetic Caves*, *Primordial Caves*, *Toxic Caves*, *Abyssal Chasm*, *Forlorn Hollows* e *Candy Cavity*), com chefes, mobs, itens e mecânicas próprias.
- **Observações:**
  - **Worldgen & Tectonic:** por adicionar biomas subterrâneos grandes, só gera em chunks ainda não explorados (ou em um mundo novo / após limpeza de chunks). Instalar junto com o datapack **Alex's Caves - Tectonic Fix** (em `moonlight-global-datapacks/` ou `datapacks/`, verificando `pack_format` 48 da 1.21.1 e compatibilidade com o Tectonic 3.0.28).
  - **Sinergia:** o traje de mergulho do *Abyssal Chasm* tem suporte integrado no **Create Deep Seas: Crush Depth**.
  - Por ser port não oficial (se não houver release oficial até lá), testar bem estabilidade/compatibilidade com `Create 6`, `Sable`/`Aeronautics`, `Voxy` e `Sodium/Iris` antes de subir para a EnxadaHost.
  - Por vir do CurseForge, entrará como `.jar` em `mods/` + override no `.packwizignore` via `scripts/sync_packwiz.py`.

### 4. Create Encased
- **Link:** https://modrinth.com/mod/create-encased
- **Fonte:** Modrinth (`packwiz modrinth add create-encased`)
- **Compatibilidade:** Minecraft 1.21.1 — NeoForge (suporta Create 6.x; o pack está em `create-1.21.1-6.0.10.jar`)
- **Dependências (já no pack):** `Create`
- **O que faz:** Permite revestir (*encase*) eixos (*shafts*), engrenagens (*cogwheels* pequenas/grandes), dutos/tubos de fluido e outros componentes do Create com qualquer tipo de *casing* (além de trazer variantes estéticas e blocos extras de acabamento para fábricas).
- **Observações:**
  - Verificar compatibilidade com `aeroencasedpipe-1.0.8.jar` (*Create Aeronautics: Encased Fluid Pipes*), que já está no pack, ao testar.

### 5. Create: Thaumaturgy
- **Link:** https://www.curseforge.com/minecraft/mc-mods/createthaumaturgy
- **Fonte:** CurseForge *(fora do Modrinth — ao instalar, colocar o `.jar` em `mods/` e garantir entrada de override no `.packwizignore` via `scripts/sync_packwiz.py`)*
- **Compatibilidade:** Minecraft 1.21.1 — NeoForge (Create `6.0.10+` + Thaumaturge; o pack já tem `create-1.21.1-6.0.10.jar` e `thaumaturge-1.21.1-NeoForge-1.1.0.jar`)
- **Dependências (já no pack):** `Create` (`6.0.10+`), `Thaumaturge`, `Lithostitched`, `Curios`
- **O que faz:** Integra **Create** e **Thaumaturge** — converte *Vis* em energia rotacional, transforma *Essentia* em fluido transportável por tubos, adiciona máquinas híbridas (*Golem Treadwheel*, *Golem Crank*, *Node Dynamo*, *Thaumium Mainspring*, *Void Metal Gearbox*, giroscópios para estabilizar infusões, *Smart Essentia Tubes* e automação de infusão/crafting), além de seção própria no Thaumonomicon e cenas de *Ponder*.
- **Observações:**
  - Ótima ponte entre as profissões **Engenheiro** e **Taumaturgo** no planejamento de sistemas (`docs/PLANO_SISTEMAS_SERVIDOR.md`).

### 6. Arts & Crafts (+ Arts & Crafts Compatibility)
- **Links:**
  - https://modrinth.com/mod/artsandcrafts
  - https://modrinth.com/mod/artsandcrafts-compatibility
- **Fonte:** Modrinth (`packwiz modrinth add artsandcrafts`)
- **Compatibilidade:**
  - **Arts & Crafts:** Minecraft 1.21.1 — NeoForge (suportado oficialmente).
  - **Arts & Crafts Compatibility:** ⚠️ era focado na **1.20.1** — a partir da 1.21.1 boa parte da compatibilidade foi integrada diretamente no mod principal *Arts & Crafts* (confirmar na hora da instalação se existe build 1.21.1 NeoForge ou se apenas o mod principal já basta).
- **O que faz:** Adiciona blocos e materiais decorativos e de construção (giz/*chalk*, pedra-sabão/*soapstone*, telhas de terracota, tijolos de barro pintados, pincéis/*paintbrushes*, vasos, etc.).
- **Observações:**
  - Entra na categoria 100% livre de construção/decoração (sem trava de profissão).




