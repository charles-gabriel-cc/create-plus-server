#!/usr/bin/env python3
"""
Gera o livro de quests reformulado do Create+ (Minecraft 1.21.1, FTB Quests v13).
Organizado por objetivo/intenção do jogador, com Guia Rápido no início e botões
clicáveis integrados ao Ponder 3D (/verponder) e ao menu de ajuda (/guia).

Use --output para gerar uma cópia de teste fora do perfil.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import zipfile
from dataclasses import dataclass, field
from graphlib import TopologicalSorter
from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent
MODS_DIR = ROOT / "mods"
QUESTS_DIR = ROOT / "config" / "ftbquests" / "quests"

# Itens vanilla 1.21.1 usados como ícones/tarefas/recompensas.
VANILLA_ITEMS = {
    "minecraft:andesite",
    "minecraft:apple",
    "minecraft:baked_potato",
    "minecraft:barrel",
    "minecraft:beacon",
    "minecraft:blaze_rod",
    "minecraft:book",
    "minecraft:bookshelf",
    "minecraft:bowl",
    "minecraft:bread",
    "minecraft:bucket",
    "minecraft:campfire",
    "minecraft:chest",
    "minecraft:coal",
    "minecraft:cobblestone",
    "minecraft:compass",
    "minecraft:cooked_beef",
    "minecraft:copper_ingot",
    "minecraft:crafting_table",
    "minecraft:diamond",
    "minecraft:diamond_pickaxe",
    "minecraft:diamond_sword",
    "minecraft:elytra",
    "minecraft:emerald",
    "minecraft:enchanted_book",
    "minecraft:enchanting_table",
    "minecraft:ender_eye",
    "minecraft:ender_pearl",
    "minecraft:experience_bottle",
    "minecraft:firework_rocket",
    "minecraft:flint",
    "minecraft:furnace",
    "minecraft:glass",
    "minecraft:gold_ingot",
    "minecraft:golden_apple",
    "minecraft:golden_carrot",
    "minecraft:gunpowder",
    "minecraft:heart_of_the_sea",
    "minecraft:hopper",
    "minecraft:iron_ingot",
    "minecraft:iron_pickaxe",
    "minecraft:kelp",
    "minecraft:lantern",
    "minecraft:lapis_lazuli",
    "minecraft:leather",
    "minecraft:lectern",
    "minecraft:map",
    "minecraft:nether_star",
    "minecraft:netherite_ingot",
    "minecraft:oak_log",
    "minecraft:obsidian",
    "minecraft:paper",
    "minecraft:quartz",
    "minecraft:rail",
    "minecraft:recovery_compass",
    "minecraft:red_bed",
    "minecraft:redstone",
    "minecraft:shield",
    "minecraft:spyglass",
    "minecraft:torch",
    "minecraft:wet_sponge",
    "minecraft:wheat",
}


@dataclass
class TaskSpec:
    kind: str  # "item" | "checkmark" | "dimension" | "advancement" | "kill"
    value: str = ""
    count: int = 1
    title: str = ""


@dataclass
class RewardSpec:
    kind: str  # "xp" | "item"
    xp: int = 0
    item: str = ""
    count: int = 1


@dataclass
class QuestSpec:
    key: str
    title: str
    subtitle: str
    desc: list[str]
    x: float
    y: float
    icon: str
    shape: str = "rsquare"
    size: float = 1.0
    deps: list[str] = field(default_factory=list)
    tasks: list[TaskSpec] = field(default_factory=list)
    rewards: list[RewardSpec] = field(default_factory=list)
    optional: bool = False


@dataclass
class ChapterSpec:
    filename: str
    group_key: str
    title: str
    subtitle: str
    icon: str
    default_shape: str = "rsquare"
    quests: list[QuestSpec] = field(default_factory=list)


def guia_btn(topic: str, label: str) -> str:
    """Botão clicável na descrição da quest que abre um submenu do /guia no chat."""
    cmd = f"/guia {topic}".strip()
    return json.dumps(
        {
            "text": f"[★ {label}]",
            "color": "gold",
            "bold": True,
            "clickEvent": {"action": "run_command", "value": cmd},
            "hoverEvent": {
                "action": "show_text",
                "value": {"text": f"Clique para executar {cmd} no chat", "color": "yellow"},
            },
        },
        ensure_ascii=False,
    )


def check_q(
    key: str,
    title: str,
    subtitle: str,
    icon: str,
    x: float,
    y: float,
    desc: list[str],
    deps: list[str] | None = None,
    xp: int = 25,
    reward_item: tuple[str, int] | None = None,
    shape: str = "rsquare",
    size: float = 1.0,
    check_title: str = "Entendi!",
) -> QuestSpec:
    rewards = [RewardSpec("xp", xp=xp)]
    if reward_item:
        rewards.append(RewardSpec("item", item=reward_item[0], count=reward_item[1]))
    return QuestSpec(
        key=key,
        title=title,
        subtitle=subtitle,
        desc=desc,
        x=x,
        y=y,
        icon=icon,
        shape=shape,
        size=size,
        deps=deps or [],
        tasks=[TaskSpec("checkmark", title=check_title)],
        rewards=rewards,
    )


def item_q(
    key: str,
    title: str,
    subtitle: str,
    item_id: str,
    x: float,
    y: float,
    desc: list[str],
    count: int = 1,
    deps: list[str] | None = None,
    xp: int = 40,
    reward_item: tuple[str, int] | None = None,
    icon: str | None = None,
    shape: str = "rsquare",
    size: float = 1.0,
    optional: bool = False,
) -> QuestSpec:
    rewards = [RewardSpec("xp", xp=xp)]
    if reward_item:
        rewards.append(RewardSpec("item", item=reward_item[0], count=reward_item[1]))
    return QuestSpec(
        key=key,
        title=title,
        subtitle=subtitle,
        desc=desc,
        x=x,
        y=y,
        icon=icon or item_id,
        shape=shape,
        size=size,
        deps=deps or [],
        tasks=[TaskSpec("item", value=item_id, count=count)],
        rewards=rewards,
        optional=optional,
    )


def dim_q(
    key: str,
    title: str,
    subtitle: str,
    dim_id: str,
    icon: str,
    x: float,
    y: float,
    desc: list[str],
    deps: list[str] | None = None,
    xp: int = 80,
    optional: bool = True,
) -> QuestSpec:
    return QuestSpec(
        key=key,
        title=title,
        subtitle=subtitle,
        desc=desc,
        x=x,
        y=y,
        icon=icon,
        shape="hexagon",
        size=1.2,
        deps=deps or [],
        tasks=[TaskSpec("dimension", value=dim_id, title=f"Visitar {title}")],
        rewards=[RewardSpec("xp", xp=xp)],
        optional=optional,
    )


def stable_id(prefix_digit: int, key: str) -> str:
    digest = hashlib.sha1(key.encode("utf-8")).hexdigest().upper()
    return f"{prefix_digit}{digest[:15]}"


def quest_text(value: str) -> str:
    stripped = value.strip()
    if stripped.startswith("{") and stripped.endswith("}"):
        return value
    return re.sub(r"&(?=\s|$)", r"\&", value)


def snbt_str(value: str) -> str:
    escaped = (
        value.replace("\\", "\\\\")
        .replace('"', '\\"')
        .replace("\n", "\\n")
        .replace("\r", "")
    )
    return f'"{escaped}"'


def snbt_float_d(val: float) -> str:
    return f"{float(val):.1f}d" if float(val).is_integer() else f"{val}d"


def write_snbt_file(path: Path, lines: list[str]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("\n".join(lines) + "\n", encoding="utf-8")


def scan_installed_items() -> set[str]:
    all_items = set(VANILLA_ITEMS)
    item_pat = re.compile(r"^assets/([^/]+)/models/item/([^/]+)\.json$")
    blockstate_pat = re.compile(r"^assets/([^/]+)/blockstates/([^/]+)\.json$")
    for jar in sorted(MODS_DIR.glob("*.jar")):
        try:
            with zipfile.ZipFile(jar, "r") as z:
                for name in z.namelist():
                    m = item_pat.match(name) or blockstate_pat.match(name)
                    if m:
                        all_items.add(f"{m.group(1)}:{m.group(2)}")
        except Exception:
            continue
    return all_items


def build_chapters() -> list[ChapterSpec]:
    # =========================================================================
    # 01 - GUIA RÁPIDO DO SERVIDOR
    # =========================================================================
    ch01 = ChapterSpec(
        filename="01_guia_rapido",
        group_key="grp_inicio",
        title="Guia Rápido do Servidor",
        subtitle="Comece por aqui! 6 cartões curtinhos com comandos, teclas, Ponder 3D e sua primeira mochila.",
        icon="ftbquests:book",
        default_shape="rsquare",
        quests=[
            check_q(
                "guia_boas_vindas",
                "1. Bem-vindo ao Create+!",
                "Seu ponto de partida no servidor",
                "ftbquests:book",
                0.0,
                0.0,
                [
                    "Este livro foi organizado por objetivo — você não precisa decorar nomes de mods!",
                    "Siga os 6 cartões desta linha para dominar o básico em 2 minutos e depois escolha qualquer aba à esquerda.",
                    "",
                    "Dica: segure W sobre qualquer bloco do Create no inventário ou no EMI para ver animações 3D no Ponder!",
                    guia_btn("", "Abrir menu /guia no chat"),
                ],
                xp=30,
                reward_item=("minecraft:bread", 8),
                shape="hexagon",
                size=1.5,
                check_title="Vamos começar!",
            ),
            check_q(
                "guia_comandos",
                "2. Casas & Teleporte",
                "/sethome, /home, /tpa e /warp",
                "minecraft:compass",
                2.0,
                0.0,
                [
                    "Comandos essenciais liberados para todos:",
                    "- /sethome [nome] — salva até 2 casas",
                    "- /home [nome] — volta para sua casa",
                    "- /tpa <jogador> — pede para ir até um amigo",
                    "- /tpahere <jogador> — convida um amigo até você",
                    "- /warp <local> — vai para pontos públicos do servidor",
                    "",
                    guia_btn("comandos", "Ver todos os comandos no chat"),
                ],
                deps=["guia_boas_vindas"],
                xp=25,
                reward_item=("minecraft:torch", 16),
                check_title="Anotei os comandos!",
            ),
            check_q(
                "guia_ponder_jade",
                "3. Aprenda Vendo: Ponder & Jade",
                "Segure W em itens e olhe para blocos",
                "create:goggles",
                4.0,
                0.0,
                [
                    "Não gosta de ler paredão de texto? O servidor tem dois aliados visuais:",
                    "- Ponder (segure W sobre um item no inventário ou EMI): abre um tutorial 3D animado mostrando como o bloco funciona!",
                    "- Jade (olhe para qualquer bloco/máquina): mostra energia, conteúdo e progresso no topo da tela.",
                    "",
                ],
                deps=["guia_comandos"],
                xp=25,
                reward_item=("minecraft:cooked_beef", 4),
                check_title="Vou usar o Ponder!",
            ),
            check_q(
                "guia_teclas",
                "4. Atalhos & Teclas Prontas",
                "Mochila (O), Voz (Mouse 5), Zoom (Mouse 4) e Lanternas",
                "minecraft:spyglass",
                6.0,
                0.0,
                [
                    "Já deixamos os principais atalhos organizados para evitar conflitos:",
                    "- O: Abre sua Mochila equipada nas costas",
                    "- Mouse 5: Falar no Voice Chat",
                    "- Mouse 4: Zoom",
                    "- Create: Lanterns: G (habilidades), R (alternar/recarregar), Alt + B (bateria)",
                    "",
                    "Não tem botões laterais no mouse? Você pode trocar qualquer tecla livremente em Opções -> Controles!",
                    guia_btn("teclas", "Ver resumo de teclas no chat"),
                ],
                deps=["guia_ponder_jade"],
                xp=25,
                reward_item=("minecraft:lantern", 2),
                check_title="Teclas entendidas!",
            ),
            item_q(
                "guia_mochila",
                "5. Sua Primeira Mochila",
                "Aperte O para abrir a qualquer hora",
                "sophisticatedbackpacks:backpack",
                8.0,
                0.0,
                [
                    "Crie uma Mochila (Sophisticated Backpacks) e equipe no slot das costas (ícone de anel no inventário).",
                    "Depois, basta apertar O para abrir sem precisar colocar no chão!",
                    "Mais pra frente você pode colocar upgrades de Ímã, Coleta Automática, Alimentação e Pilha.",
                    "",
                ],
                deps=["guia_teclas"],
                xp=40,
                reward_item=("minecraft:leather", 4),
            ),
            item_q(
                "guia_ferro",
                "6. Pronto para Escolher!",
                "Consiga seu primeiro Lingote de Ferro",
                "minecraft:iron_ingot",
                10.0,
                0.0,
                [
                    "Com ferro em mãos, o servidor se abre! Escolha na barra esquerda o que mais te anima:",
                    "- Quer automatizar? -> Create Básico",
                    "- Quer cozinhar pratos com buffs? -> Gastronomia",
                    "- Quer ganhar dinheiro ou usar Anéis de Poder? -> Economia & Lanternas",
                    "- Quer voar, construir canhões ou enfrentar chefes? -> Aventura & Combate",
                ],
                deps=["guia_mochila"],
                xp=40,
                reward_item=("minecraft:coal", 16),
                shape="hexagon",
                size=1.3,
            ),
            # Upgrades opcionais da mochila logo abaixo do passo 5
            item_q(
                "mochila_ferro",
                "Mochila de Ferro",
                "Mais espaço e mais slots de upgrade",
                "sophisticatedbackpacks:iron_backpack",
                7.0,
                2.0,
                [
                    "Evolua sua mochila na bancada cercada de Ferro para ganhar mais fileiras e slots de upgrade.",
                ],
                deps=["guia_mochila"],
                xp=45,
                optional=True,
            ),
            item_q(
                "mochila_upgrade_coleta",
                "Upgrade de Coleta / Ímã",
                "Itens do chão direto para a mochila",
                "sophisticatedbackpacks:pickup_upgrade",
                9.0,
                2.0,
                [
                    "O Pickup Upgrade puxa automaticamente itens minerados direto para dentro da mochila.",
                    "Dica: combine depois com Magnet Upgrade e Feeding Upgrade (come sozinho por você!).",
                ],
                deps=["guia_mochila"],
                xp=45,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 02 - CREATE BÁSICO
    # =========================================================================
    ch02 = ChapterSpec(
        filename="02_create_basico",
        group_key="grp_engenharia",
        title="Create Básico",
        subtitle="Do primeiro Andesito até sua primeira oficina automatizada — tudo com tutoriais 3D!",
        icon="create:andesite_alloy",
        quests=[
            item_q(
                "create_andesito",
                "Liga de Andesito",
                "A base de quase todas as máquinas do Create",
                "create:andesite_alloy",
                0.0,
                0.0,
                [
                    "Combine Andesito com Pepitas de Ferro ou Zinco na bancada.",
                    "Dica: mais tarde, fazendo no Misturador Mecânico (Mixer) você gasta metade dos recursos!",
                    "",
                    guia_btn("create", "Ver guia rápido do Create no chat"),
                ],
                count=8,
                xp=35,
                reward_item=("create:andesite_alloy", 8),
                shape="hexagon",
                size=1.3,
            ),
            item_q(
                "create_ferramentas",
                "Chave Inglesa & Óculos",
                "Essenciais para girar peças e ver energia (SU)",
                "create:wrench",
                2.0,
                -1.5,
                [
                    "A Wrench gira blocos do Create e desmonta máquinas instantaneamente com Shift + Clique Direito.",
                    "Faça também os Óculos do Engenheiro (Engineer's Goggles) para enxergar RPM e estresse (SU)!",
                    "",
                ],
                deps=["create_andesito"],
                xp=35,
                reward_item=("create:goggles", 1),
            ),
            item_q(
                "create_roda_agua",
                "Primeira Energia: Roda d'Água",
                "Geração de rotação infinita com água",
                "create:water_wheel",
                2.0,
                0.5,
                [
                    "Coloque água correndo ao redor da Roda d'Água para gerar força rotacional (SU).",
                    "Use Eixos (Shafts) e Engrenagens (Cogwheels) para levar essa rotação até suas máquinas.",
                    "",
                ],
                deps=["create_andesito"],
                xp=45,
                reward_item=("create:cogwheel", 4),
            ),
            item_q(
                "create_prensa",
                "Prensa Mecânica",
                "Transforma lingotes em chapas metálicas",
                "create:mechanical_press",
                4.5,
                0.5,
                [
                    "Coloque a Prensa 2 blocos acima de um Depósito (Depot) ou Esteira e alimente com rotação.",
                    "É assim que você produz Chapas de Ferro, Cobre, Ouro e Latão!",
                    "",
                ],
                deps=["create_roda_agua"],
                xp=55,
                reward_item=("minecraft:iron_ingot", 4),
            ),
            item_q(
                "create_misturador",
                "Misturador & Bacia",
                "Misture ligas, poções e receitas com eficiência",
                "create:mechanical_mixer",
                7.0,
                0.5,
                [
                    "Coloque o Misturador 2 blocos acima de uma Bacia (Basin).",
                    "Atenção: o Misturador exige velocidade mínima (30 RPM) — use uma engrenagem grande girando uma pequena para dobrar o RPM!",
                    "",
                ],
                deps=["create_prensa"],
                xp=60,
                reward_item=("create:basin", 1),
            ),
            item_q(
                "create_esteira",
                "Esteiras & Funis",
                "Transporte itens automaticamente pela oficina",
                "create:belt_connector",
                4.5,
                2.5,
                [
                    "Clique com o Belt Connector entre dois Eixos alinhados para criar uma Esteira Mecânica.",
                    "Combine com Funis de Andesito (Andesite Funnel) para tirar e colocar itens em baús automaticamente.",
                    "",
                ],
                deps=["create_roda_agua"],
                xp=45,
                reward_item=("create:andesite_funnel", 2),
                optional=True,
            ),
            item_q(
                "create_serra_furadeira",
                "Serra & Furadeira Mecânica",
                "Derrube árvores inteiras ou escave túneis",
                "create:mechanical_saw",
                7.0,
                2.5,
                [
                    "A Serra Mecânica derruba uma árvore inteira de uma só vez e processa madeira sem desperdiçar!",
                    "A Furadeira Mecânica (Mechanical Drill) quebra blocos à frente — ótima em carrinhos e geradores de pedra.",
                    "",
                ],
                deps=["create_prensa"],
                xp=50,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 03 - LATÃO, LOGÍSTICA & TRENS
    # =========================================================================
    ch03 = ChapterSpec(
        filename="03_latao_logistica_trens",
        group_key="grp_engenharia",
        title="Latão, Logística & Trens",
        subtitle="Blaze Burner, caldeiras a vapor, rede de pacotes do Create 6.0 e ferrovias pelo mapa inteiro.",
        icon="create:precision_mechanism",
        quests=[
            item_q(
                "latao_blaze",
                "Queimador de Blaze",
                "Calor industrial para fundir Latão",
                "create:blaze_burner",
                0.0,
                0.0,
                [
                    "Crafte um Empty Blaze Burner e clique direito em um Blaze (ou Spawner de Blaze) no Nether para capturá-lo!",
                    "Coloque o Queimador embaixo de uma Bacia com Misturador e alimente com carvão ou lava.",
                    "",
                ],
                deps=["create_misturador"],
                xp=65,
                shape="hexagon",
                size=1.3,
            ),
            item_q(
                "latao_lingote",
                "Era do Latão",
                "Misture Cobre + Zinco na Bacia aquecida",
                "create:brass_ingot",
                2.5,
                0.0,
                [
                    "O Latão destrava automação inteligente: filtros avançados, braços mecânicos, logística de pacotes e computadores de trem.",
                ],
                count=8,
                deps=["latao_blaze"],
                xp=60,
                reward_item=("create:brass_ingot", 4),
            ),
            item_q(
                "latao_precisao",
                "Mecanismo de Precisão",
                "Linha de montagem sequencial",
                "create:precision_mechanism",
                5.0,
                0.0,
                [
                    "Montado em sequência sobre uma Esteira com Deployers e Prensa (Chapa de Ouro + Engrenagens + Pepita de Ferro).",
                    "É o coração das máquinas avançadas do Create!",
                ],
                deps=["latao_lingote"],
                xp=85,
                shape="hexagon",
                size=1.25,
            ),
            item_q(
                "latao_vapor",
                "Motor a Vapor",
                "Energia rotacional em escala industrial",
                "create:steam_engine",
                5.0,
                -2.0,
                [
                    "Monte um Tanque de Fluido com água bombeada e Queimadores de Blaze embaixo, depois acoplando Motores a Vapor.",
                    "Uma única caldeira alimenta uma fábrica inteira!",
                    "",
                ],
                deps=["latao_lingote"],
                xp=75,
                optional=True,
            ),
            item_q(
                "logistica_packager",
                "Rede de Pacotes (Create 6.0)",
                "Envie caixas por correntes e Frogports",
                "create:packager",
                7.5,
                -1.0,
                [
                    "O Create 6.0 trouxe logística por pacotes! Conecte um Packager a um baú/cofre, despache por Package Frogport e peça itens de qualquer lugar com um Stock Ticker.",
                    "",
                ],
                deps=["latao_precisao"],
                xp=80,
                reward_item=("create:package_frogport", 1),
                optional=True,
            ),
            item_q(
                "logistica_ticker",
                "Central de Estoque (Stock Ticker)",
                "Peça qualquer item da sua base em 1 tela",
                "create:stock_ticker",
                10.0,
                -1.0,
                [
                    "Vincule Stock Links aos seus Packagers e use o Stock Ticker (com um Blaze Burner ou assento ao lado) para pesquisar e pedir itens da base inteira!",
                    "",
                ],
                deps=["logistica_packager"],
                xp=85,
                optional=True,
            ),
            item_q(
                "trens_trilhos",
                "Ferrovias do Create",
                "Trilhos largos, curvas suaves e pontes",
                "create:track",
                7.5,
                1.5,
                [
                    "Trens do Create viajam até por chunks descarregados e podem atravessar portais do Nether!",
                    "Comece colocando Trilhos e uma Estação de Trem (Train Station) para montar sua locomotiva.",
                    "",
                ],
                count=16,
                deps=["latao_precisao"],
                xp=75,
                reward_item=("create:track", 16),
                optional=True,
            ),
            item_q(
                "trens_estacao",
                "Estação & Cronograma de Trem",
                "Automatize rotas de carga e passageiros",
                "create:track_station",
                10.0,
                1.5,
                [
                    "Monte o trem na Estação, coloque Controles (Train Controls) e entregue um Train Schedule a um Blaze Burner ou mob sentado atrás dos controles para dirigir sozinho!",
                    "",
                ],
                deps=["trens_trilhos"],
                xp=90,
                reward_item=("create:schedule", 1),
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 04 - ENERGIA PESADA (DIESEL & NUCLEAR)
    # =========================================================================
    ch04 = ChapterSpec(
        filename="04_energia_pesada",
        group_key="grp_engenharia",
        title="Energia Pesada",
        subtitle="Petróleo, motores a diesel de alta potência e reatores nucleares do Create Nuclear.",
        icon="createdieselgenerators:diesel_engine",
        quests=[
            item_q(
                "ind_diesel_bomba",
                "Petróleo & Destilação",
                "Encontre poços e refine Diesel e Gasolina",
                "createdieselgenerators:distillation_controller",
                0.0,
                0.0,
                [
                    "Com o Create: Diesel Generators você pode extrair petróleo bruto (Pumpjack) ou produzir Biodiesel a partir de plantas e sementes.",
                    "Aplique o Distillation Controller em um Tanque de Fluido aquecido para separar Diesel e Gasolina!",
                ],
                deps=["latao_lingote"],
                xp=70,
                optional=True,
            ),
            item_q(
                "ind_diesel_motor",
                "Motor a Diesel",
                "Muita potência em espaço compacto",
                "createdieselgenerators:diesel_engine",
                2.5,
                0.0,
                [
                    "Abasteça o Motor a Diesel com Diesel ou Biodiesel para gerar altíssima força rotacional sem precisar de caldeiras gigantes.",
                    "",
                ],
                deps=["ind_diesel_bomba"],
                xp=85,
                optional=True,
            ),
            item_q(
                "ind_nuclear",
                "Energia Nuclear",
                "Reator de urânio do Create Nuclear",
                "createnuclear:reactor_controller",
                0.0,
                2.0,
                [
                    "Para projetos realmente colossais: monte um reator nuclear com barras de urânio e grafite (e não esqueça do traje contra radiação!).",
                ],
                deps=["latao_precisao"],
                xp=100,
                shape="hexagon",
                size=1.2,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 05 - VEÍCULOS (AR & MAR)
    # =========================================================================
    ch05 = ChapterSpec(
        filename="05_veiculos_ar_e_mar",
        group_key="grp_engenharia",
        title="Veículos (Ar & Mar)",
        subtitle="Dirigíveis, aeronaves, propulsores (Aeronautics/Propulsion) e submarinos (Create: Submarine).",
        icon="createpropulsion:thruster",
        quests=[
            item_q(
                "aero_propulsao",
                "Propulsão & Aviação",
                "Construa aeronaves e propulsores com física real",
                "createpropulsion:thruster",
                0.0,
                0.0,
                [
                    "Use peças do Create Aeronautics e Create Propulsion (como Thrusters e Wings) para construir dirigíveis, aviões e veículos com física real.",
                    "Dica: segure W nos blocos no EMI para ver exemplos de montagem.",
                ],
                deps=["latao_lingote"],
                xp=75,
                optional=True,
            ),
            item_q(
                "aero_asas",
                "Asas & Aerodinâmica",
                "Estabilidade e sustentação para voar",
                "createpropulsion:copycat_wing",
                2.5,
                0.0,
                [
                    "As Copycat Wings aceitam textura de outros blocos e dão sustentação real para aviões e planadores.",
                ],
                deps=["aero_propulsao"],
                xp=70,
                optional=True,
            ),
            item_q(
                "aero_submarino",
                "Exploração Submarina",
                "Tanques de lastro e mergulho profundo",
                "create_submarine:ballast_tank",
                0.0,
                2.0,
                [
                    "Com o Create: Submarine você monta submarinos de verdade com Ballast Tanks, pressurizadores e trajes de mergulho para explorar o fundo do oceano.",
                ],
                deps=["latao_lingote"],
                xp=75,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 06 - ARTILHARIA & RADARES
    # =========================================================================
    ch06 = ChapterSpec(
        filename="06_artilharia_e_radares",
        group_key="grp_engenharia",
        title="Artilharia & Radares",
        subtitle="Canhões balísticos (Create Big Cannons) e torres guiadas automaticamente (Create: Radars).",
        icon="createbigcannons:cannon_mount",
        quests=[
            item_q(
                "combate_canhao",
                "Artilharia Pesada (Big Cannons)",
                "Monte e dispare canhões realistas",
                "createbigcannons:cannon_mount",
                0.0,
                0.0,
                [
                    "O Cannon Mount gira e eleva seu canhão usando rotação do Create. Combine com canos de ferro fundido ou aço e munições balísticas!",
                    "",
                ],
                deps=["latao_lingote"],
                xp=80,
                optional=True,
            ),
            item_q(
                "combate_radar",
                "Radares & Mira Automática",
                "Detecte alvos e guie seus canhões",
                "create_radar:radar_bearing",
                2.5,
                0.0,
                [
                    "Monte uma antena giratória no Radar Bearing, conecte a um Monitor e use Auto Yaw/Pitch Controllers para apontar canhões automaticamente!",
                    "",
                ],
                deps=["combate_canhao"],
                xp=90,
                reward_item=("create_radar:monitor", 1),
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 07 - COZINHA & FAZENDAS (FARMER'S DELIGHT)
    # =========================================================================
    ch07 = ChapterSpec(
        filename="07_cozinha_e_fazendas",
        group_key="grp_vida",
        title="Cozinha & Fazendas",
        subtitle="Prepare refeições com Farmer's Delight que regeneram vida e seguram a fome por muito mais tempo!",
        icon="farmersdelight:cooking_pot",
        quests=[
            item_q(
                "cozinha_faca",
                "Faca & Tábua de Corte",
                "Renda mais ingredientes e corte palha",
                "farmersdelight:cutting_board",
                0.0,
                0.0,
                [
                    "Faça uma Faca (Knife) e uma Tábua de Corte (Cutting Board).",
                    "Coloque alimentos na tábua e clique com a faca para fatiar — rende muito mais comida e libera ingredientes especiais!",
                    "",
                ],
                deps=["guia_ferro"],
                xp=35,
                reward_item=("farmersdelight:iron_knife", 1),
            ),
            item_q(
                "cozinha_fogao",
                "Fogão (Stove)",
                "Cozinha 6 alimentos ao mesmo tempo e aquece a panela",
                "farmersdelight:stove",
                2.5,
                0.0,
                [
                    "O Fogão assa até 6 carnes/alimentos de uma vez sem gastar carvão, e serve como a base perfeita de calor para a Panela!",
                    "",
                ],
                deps=["cozinha_faca"],
                xp=40,
            ),
            item_q(
                "cozinha_panela",
                "Panela (Cooking Pot)",
                "Pratos completos com Conforto e Nutrição",
                "farmersdelight:cooking_pot",
                5.0,
                0.0,
                [
                    "Coloque a Panela em cima do Fogão (ou Fogueira). Combine até 6 ingredientes e coloque tigelas no slot inferior.",
                    "Refeições quentes dão Conforto (regenera vida continuamente) e Nutrição (evita perder saturação)!",
                    "",
                ],
                deps=["cozinha_fogao"],
                xp=55,
                reward_item=("minecraft:bowl", 8),
                shape="hexagon",
                size=1.3,
            ),
            item_q(
                "cozinha_solo_rico",
                "Solo Rico (Rich Soil)",
                "Plantações crescem mais rápido e sem precisar de água",
                "farmersdelight:organic_compost",
                2.5,
                2.0,
                [
                    "Coloque Organic Compost no chão (perto de água ou cogumelos acelera) até virar Rich Soil.",
                    "Depois are com a enxada para ter Rich Soil Farmland — suas colheitas voam!",
                ],
                deps=["cozinha_faca"],
                xp=45,
                optional=True,
            ),
            item_q(
                "cozinha_banquete",
                "Primeiro Prato Completo",
                "Cozinhe um Ensopado de Carne (Beef Stew)",
                "farmersdelight:beef_stew",
                7.5,
                0.0,
                [
                    "Prepare um Beef Stew na Panela e sinta a diferença dos buffs em cavernas e chefes!",
                    "Explore também os addons instalados: Miner's Delight (cavernas), My Nether's Delight (Nether) e End's Delight (End).",
                ],
                deps=["cozinha_panela"],
                xp=60,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 08 - ECONOMIA & LOJAS (NUMISMATICS)
    # =========================================================================
    ch08 = ChapterSpec(
        filename="08_economia_e_lojas",
        group_key="grp_vida",
        title="Economia & Lojas",
        subtitle="Moedas do servidor, conta bancária com cartões e lojas automáticas (Numismatics).",
        icon="numismatics:bank_terminal",
        quests=[
            item_q(
                "econ_moedas",
                "Moedas do Servidor",
                "Spur -> Bevel -> Sprocket -> Cog -> Crown -> Sun",
                "numismatics:spur",
                0.0,
                0.0,
                [
                    "O servidor usa Create: Numismatics como sistema monetário.",
                    "Moedas podem ser trocadas entre si no Banco e usadas para comprar/vender itens em lojas de jogadores!",
                    "",
                ],
                deps=["guia_ferro"],
                xp=35,
                reward_item=("numismatics:cog", 2),
            ),
            item_q(
                "econ_banco",
                "Terminal Bancário",
                "Guarde seu saldo com segurança e faça cartões",
                "numismatics:bank_terminal",
                2.5,
                0.0,
                [
                    "No Bank Terminal você deposita moedas na sua conta pessoal, saca troco exato e vincula Cartões Bancários para pagar sem carregar moedas.",
                    "",
                ],
                deps=["econ_moedas"],
                xp=55,
            ),
            item_q(
                "econ_cartao",
                "Cartão Bancário",
                "Pague em lojas direto da sua conta",
                "numismatics:white_card",
                2.5,
                2.0,
                [
                    "Vincule um Cartão Bancário no Bank Terminal para pagar em qualquer loja ou máquina do servidor sem precisar carregar moedas soltas no inventário.",
                ],
                deps=["econ_banco"],
                xp=45,
                optional=True,
            ),
            item_q(
                "econ_loja",
                "Abra sua Própria Loja (Vendor)",
                "Venda itens até enquanto estiver offline!",
                "numismatics:vendor",
                5.0,
                0.0,
                [
                    "Coloque um Vendor, defina o item à venda, o preço em moedas e abasteça o estoque.",
                    "Outros jogadores podem comprar na sua loja a qualquer hora e o dinheiro vai direto para você!",
                    "",
                ],
                deps=["econ_banco"],
                xp=70,
                shape="hexagon",
                size=1.25,
                optional=True,
            ),
            item_q(
                "econ_depositor",
                "Catraca / Cobrança Automática",
                "Cobre moedas para ativar portas ou máquinas",
                "numismatics:andesite_depositor",
                5.0,
                2.0,
                [
                    "O Depositor emite um sinal de redstone quando um jogador paga a quantia configurada — ótimo para áreas VIP, minigames ou serviços pagos!",
                ],
                deps=["econ_banco"],
                xp=50,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 09 - CONSTRUÇÃO & DECORAÇÃO
    # =========================================================================
    ch09 = ChapterSpec(
        filename="09_construcao_e_decoracao",
        group_key="grp_vida",
        title="Construção & Decoração",
        subtitle="Copycats+, móveis (Another Furniture), Supplementaries e detalhes arquitetônicos.",
        icon="copycats:copycat_block",
        quests=[
            item_q(
                "dec_copycat",
                "Blocos Camaleão (Copycats+)",
                "Aplique qualquer textura em escadas, vigas e painéis",
                "copycats:copycat_block",
                0.0,
                0.0,
                [
                    "Com o Copycats+ você cria painéis, vigas, degraus, cercas e até engrenagens que copiam a textura de qualquer bloco que você clicar com o botão direito!",
                ],
                deps=["guia_ferro"],
                xp=40,
                reward_item=("copycats:copycat_block", 8),
                optional=True,
            ),
            item_q(
                "dec_moveis",
                "Móveis & Interiores",
                "Mesas, cadeiras, prateleiras e bancos funcionais",
                "another_furniture:oak_chair",
                2.5,
                0.0,
                [
                    "O mod Another Furniture adiciona cadeiras onde você realmente senta, mesas que se conectam, prateleiras e venezianas em todas as madeiras.",
                ],
                deps=["guia_ferro"],
                xp=35,
                optional=True,
            ),
            item_q(
                "dec_supplementaries",
                "Detalhes & Iluminação (Supplementaries)",
                "Globos, placas, jarros e mecanismos decorativos",
                "supplementaries:globe",
                5.0,
                0.0,
                [
                    "O Supplementaries traz dezenas de blocos charmosos e funcionais: Globos, Placas de Direção, Arandelas, Relógios de Pêndulo e muito mais!",
                ],
                deps=["guia_ferro"],
                xp=40,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 10 - ENCANTAMENTOS INDUSTRIAIS
    # =========================================================================
    ch10 = ChapterSpec(
        filename="10_encantamentos_industriais",
        group_key="grp_aventura",
        title="Encantamentos Industriais",
        subtitle="Fábrica de XP líquido, Blaze Enchanter e Blaze Forger (Create: Enchantment Industry).",
        icon="create_enchantment_industry:blaze_enchanter",
        quests=[
            item_q(
                "ind_xp_enchanter",
                "Fábrica de Encantamentos",
                "Encante itens com XP líquido (Enchantment Industry)",
                "create_enchantment_industry:blaze_enchanter",
                0.0,
                0.0,
                [
                    "Chega de perder níveis ou depender da sorte na mesa de encantamento!",
                    "Use o Blaze Enchanter com XP líquido para encantar ferramentas e livros de forma controlada.",
                    "",
                ],
                deps=["latao_blaze"],
                xp=75,
                optional=True,
            ),
            item_q(
                "ind_xp_forger",
                "Bigorna Industrial (Blaze Forger)",
                "Combine livros e supere o limite de encantamentos",
                "create_enchantment_industry:blaze_forger",
                2.5,
                0.0,
                [
                    "O Blaze Forger funciona como uma bigorna automatizada movida a XP líquido — ideal para criar equipamentos perfeitos sem o erro 'Muito Caro!'.",
                ],
                deps=["ind_xp_enchanter"],
                xp=85,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 11 - CREATE: LANTERNS
    # =========================================================================
    ch11 = ChapterSpec(
        filename="11_create_lanterns",
        group_key="grp_aventura",
        title="Create: Lanterns",
        subtitle="Anéis de Poder, Baterias e habilidades das Tropas de Lanternas (G, R e Alt + B).",
        icon="createlanterns:power_ring",
        quests=[
            item_q(
                "lantern_livro",
                "Livro de Oa (Book of Oa)",
                "Conheça as Tropas de Lanternas e suas receitas",
                "createlanterns:book_of_oa",
                0.0,
                0.0,
                [
                    "Quer voar, criar construtos de energia e usar poderes das Tropas de Lanternas?",
                    "Comece pelo Livro de Oa (Book of Oa) para ver as receitas e diferenças de cada cor!",
                    "",
                    guia_btn("lanternas", "Ver teclas dos Lanternas no chat"),
                ],
                deps=["guia_ferro"],
                xp=45,
            ),
            item_q(
                "lantern_bateria",
                "Bateria de Poder",
                "Essencial para recarregar seu Anel",
                "createlanterns:power_battery",
                2.5,
                0.0,
                [
                    "Todo Anel de Poder precisa ser recarregado na Bateria da sua cor.",
                    "Deixe sua bateria em casa (ou carregue quando precisar) e recarregue sempre que a energia baixar!",
                    "",
                ],
                deps=["lantern_livro"],
                xp=70,
                optional=True,
            ),
            item_q(
                "lantern_anel",
                "Seu Primeiro Anel de Poder",
                "Teclas: G (habilidades), R (alternar), Alt + B (bateria)",
                "createlanterns:power_ring",
                5.0,
                0.0,
                [
                    "Equipe seu Anel de Poder! Lembre das 3 teclas principais:",
                    "- G: abrir/usar habilidades do anel",
                    "- R: alternar modo / recarregar",
                    "- Alt + B: menu rápido da bateria/anel",
                    "",
                ],
                deps=["lantern_bateria"],
                xp=100,
                shape="hexagon",
                size=1.3,
                optional=True,
            ),
        ],
    )

    # =========================================================================
    # 12 - EXPLORAÇÃO & CHEFES
    # =========================================================================
    ch12 = ChapterSpec(
        filename="12_exploracao_e_chefes",
        group_key="grp_aventura",
        title="Exploração & Chefes",
        subtitle="Biomas épicos, super-estruturas do YUNG, novas dimensões e os chefes opcionais do servidor.",
        icon="minecraft:diamond_sword",
        quests=[
            check_q(
                "exp_guia",
                "Preparação para Expedições",
                "Dicas antes de sair explorando ou encarar chefes",
                "minecraft:ender_eye",
                0.0,
                0.0,
                [
                    "O mundo conta com biomas do Terralith/Tectonic e todas as estruturas reformuladas do YUNG.",
                    "Antes de enfrentar um chefe: marque um /sethome seguro perto, leve pratos do Farmer's Delight e sua Mochila equipada!",
                    "",
                ],
                deps=["guia_ferro"],
                xp=35,
                reward_item=("minecraft:golden_apple", 2),
                shape="hexagon",
                size=1.3,
                check_title="Estou pronto!",
            ),
            dim_q(
                "exp_nether",
                "O Nether",
                "Fortalezas, Blazes e novos biomas",
                "minecraft:the_nether",
                "minecraft:obsidian",
                2.5,
                -1.5,
                [
                    "Visite o Nether para capturar um Blaze Burner (para o Create) e explorar fortalezas reformuladas.",
                ],
                deps=["exp_guia"],
                xp=60,
            ),
            dim_q(
                "exp_end",
                "O End",
                "Dragão do End, Elytra e cidades reformuladas",
                "minecraft:the_end",
                "minecraft:elytra",
                5.0,
                -1.5,
                [
                    "Entre no End para derrotar o Dragão e conquistar sua Elytra!",
                ],
                deps=["exp_nether"],
                xp=100,
            ),
            dim_q(
                "exp_otherside",
                "The Otherside",
                "Dimensão sombria além da Cidade Ancestral",
                "deeperdarker:otherside",
                "deeperdarker:heart_of_the_deep",
                7.5,
                -1.5,
                [
                    "Use um Heart of the Deep no portal central da Cidade Ancestral. Leve muita luz, comida e uma rota de volta!",
                ],
                deps=["exp_guia"],
                xp=90,
            ),
        ],
    )

    def add_boss(
        key: str,
        title: str,
        icon: str,
        x: float,
        y: float,
        kind: str,
        value: str,
        desc: str,
        xp: int = 100,
    ) -> None:
        ch12.quests.append(
            QuestSpec(
                key=key,
                title=title,
                subtitle="Chefe opcional",
                desc=[desc],
                x=x,
                y=y,
                icon=icon,
                shape="hexagon",
                size=1.15,
                deps=["exp_guia"],
                tasks=[TaskSpec(kind, value)],
                rewards=[RewardSpec("xp", xp=xp)],
                optional=True,
            )
        )

    # Linha 1 de Chefes (Superfície & Mowzie's Mobs)
    add_boss(
        "boss_frostmaw",
        "Frostmaw",
        "mowziesmobs:ice_crystal",
        2.5,
        1.0,
        "advancement",
        "mowziesmobs:kill_frostmaw",
        "Encontrado em biomas nevados. Desvie do sopro de gelo e conquiste o Ice Crystal!",
    )
    add_boss(
        "boss_wroughtnaut",
        "Ferrous Wroughtnaut",
        "mowziesmobs:wrought_axe",
        4.5,
        1.0,
        "advancement",
        "mowziesmobs:kill_ferrous_wroughtnaut",
        "Vive em câmaras subterrâneas. Acerte suas costas logo após ele cravar o machado no chão!",
    )
    add_boss(
        "boss_umvuthi",
        "Umvuthi, o Pássaro do Sol",
        "mowziesmobs:sol_visage",
        6.5,
        1.0,
        "advancement",
        "mowziesmobs:kill_umvuthi",
        "Fica no trono da savana. Elimine os seguidores que o curam para conquistar a máscara Sol Visage.",
    )
    add_boss(
        "boss_sculptor",
        "Desafio de Tongbi",
        "mowziesmobs:earthrend_gauntlet",
        8.5,
        1.0,
        "advancement",
        "mowziesmobs:sculptor_challenge",
        "Encontre o mosteiro, entregue um Bluff Rod ao Sculptor e complete o parkour para ganhar a Earthrend Gauntlet.",
    )

    # Linha 2 de Chefes (Oceanos, Profundezas & Cataclysm)
    add_boss(
        "boss_elder_guardian",
        "Elder Guardian",
        "minecraft:wet_sponge",
        2.5,
        3.0,
        "kill",
        "minecraft:elder_guardian",
        "Guardião dos Monumentos Oceânicos. Leve respiração aquática e baldes de leite!",
        xp=80,
    )
    add_boss(
        "boss_karkinos",
        "Karkinos",
        "hybrid_aquatic:karkinos_claw",
        4.5,
        3.0,
        "kill",
        "hybrid_aquatic:karkinos",
        "Caranguejo gigante dos oceanos (Hybrid Aquatic). Derrotá-lo rende a Karkinos Claw!",
    )
    add_boss(
        "boss_leviathan",
        "The Leviathan",
        "cataclysm:tidal_claws",
        6.5,
        3.0,
        "advancement",
        "cataclysm:kill_leviathan",
        "Chefe abissal do Cataclysm. Prepare equipamento de mergulho e poções antes de invocá-lo!",
        xp=140,
    )
    add_boss(
        "boss_warden",
        "Warden",
        "deeperdarker:heart_of_the_deep",
        8.5,
        3.0,
        "kill",
        "minecraft:warden",
        "Terror do Deep Dark. Rende o Heart of the Deep para abrir o portal do Otherside!",
        xp=130,
    )

    return [ch01, ch02, ch03, ch04, ch05, ch06, ch07, ch08, ch09, ch10, ch11, ch12]


def validate_and_emit(chapters: list[ChapterSpec], all_items: set[str], output_dir: Path) -> None:
    missing_items: list[str] = []
    for ch in chapters:
        if ch.icon not in all_items:
            missing_items.append(f"{ch.filename} chapter_icon={ch.icon}")
        for q in ch.quests:
            if q.icon and q.icon not in all_items:
                missing_items.append(f"{ch.filename}/{q.key} icon={q.icon}")
            for t in q.tasks:
                if t.kind == "item" and t.value not in all_items:
                    missing_items.append(f"{ch.filename}/{q.key} task={t.value}")
            for r in q.rewards:
                if r.kind == "item" and r.item not in all_items:
                    missing_items.append(f"{ch.filename}/{q.key} reward={r.item}")

    if missing_items:
        raise ValueError("Itens inválidos encontrados nos mod jars:\n  - " + "\n  - ".join(missing_items))

    quests = {q.key: q for ch in chapters for q in ch.quests}
    if len(quests) != sum(len(ch.quests) for ch in chapters):
        raise ValueError("Chave de quest duplicada no livro")

    missing_deps = {dep for q in quests.values() for dep in q.deps if dep not in quests}
    if missing_deps:
        raise ValueError(f"Dependências sem quest: {sorted(missing_deps)}")

    # Garante grafo acíclico
    tuple(TopologicalSorter({key: q.deps for key, q in quests.items()}).static_order())

    quest_ids = {key: stable_id(3, f"quest:{key}") for key in quests}
    if len(set(quest_ids.values())) != len(quests):
        raise ValueError("Colisão de IDs de quest")

    groups_meta = [
        ("grp_inicio", "Comece por Aqui"),
        ("grp_engenharia", "Engenharia & Automação"),
        ("grp_vida", "Vida no Servidor"),
        ("grp_aventura", "Poderes, Aventura & Combate"),
    ]
    group_ids: dict[str, str] = {}
    lang_entries: list[tuple[str, str | list[str]]] = [
        ("file.0000000000000001.title", "Create+ | Guia & Quests"),
    ]

    for gkey, gtitle in groups_meta:
        gid = stable_id(1, f"group:{gkey}")
        group_ids[gkey] = gid
        lang_entries.append((f"chapter_group.{gid}.title", gtitle))

    # Limpa capítulos antigos para evitar sobras do livro antigo
    chapters_dir = output_dir / "chapters"
    chapters_dir.mkdir(parents=True, exist_ok=True)
    for old_file in chapters_dir.glob("*.snbt"):
        old_file.unlink()

    # data.snbt
    write_snbt_file(
        output_dir / "data.snbt",
        [
            "{",
            '\tdefault_autoclaim_rewards: "disabled"',
            "\tdefault_consume_items: false",
            "\tdefault_quest_disable_jei: false",
            '\tdefault_quest_shape: "rsquare"',
            "\tdefault_reward_team: false",
            "\tdetection_delay: 20",
            "\tdisable_gui: false",
            "\tdrop_book_on_death: false",
            "\tdrop_loot_crates: false",
            "\temergency_items_cooldown: 0",
            '\tfallback_locale: "pt_br"',
            "\tgrid_scale: 0.5d",
            "\thide_excluded_quests: false",
            "\ticon: {",
            '\t\tid: "create:brass_hand"',
            "\t}",
            '\tlock_message: ""',
            "\tloot_crate_no_drop: { boss: 0, monster: 600, passive: 4000 }",
            "\tpause_game: false",
            "\tpresets: {",
            '\t\tgoal: { shape: "hexagon", size: 1.5d }',
            '\t\tinfo: { shape: "gear", size: 1.0d }',
            '\t\tnormal: { shape: "rsquare", size: 1.0d }',
            "\t}",
            '\tprogression_mode: "flexible"',
            "\tshow_lock_icons: true",
            "\tverify_on_load: false",
            "\tversion: 13",
            "}",
        ],
    )

    # chapter_groups.snbt
    cg_lines = ["{", "\tchapter_groups: ["]
    for gkey, _ in groups_meta:
        cg_lines.append(f'\t\t{{ id: "{group_ids[gkey]}" }}')
    cg_lines.extend(["\t]", "}"])
    write_snbt_file(output_dir / "chapter_groups.snbt", cg_lines)

    total_quests = 0
    for order_idx, ch in enumerate(chapters):
        cid = stable_id(2, f"chapter:{ch.filename}")
        gid = group_ids[ch.group_key]
        lang_entries.append((f"chapter.{cid}.title", ch.title))
        lang_entries.append((f"chapter.{cid}.chapter_subtitle", [ch.subtitle]))

        ch_lines = [
            "{",
            "\tdefault_hide_dependency_lines: false",
            f"\tdefault_quest_shape: {snbt_str(ch.default_shape)}",
            f"\tfilename: {snbt_str(ch.filename)}",
            f"\tgroup: {snbt_str(gid)}",
            "\ticon: {",
            f"\t\tid: {snbt_str(ch.icon)}",
            "\t}",
            f"\tid: {snbt_str(cid)}",
            "\timages: [ ]",
            f"\torder_index: {order_idx}",
            "\tquest_links: [ ]",
            "\tquests: [",
        ]

        for q in ch.quests:
            total_quests += 1
            qid = quest_ids[q.key]
            lang_entries.append((f"quest.{qid}.title", q.title))
            if q.subtitle:
                lang_entries.append((f"quest.{qid}.quest_subtitle", q.subtitle))
            if q.desc:
                lang_entries.append((f"quest.{qid}.quest_desc", q.desc))

            ch_lines.append("\t\t{")
            if q.deps:
                dep_ids = [snbt_str(quest_ids[d]) for d in q.deps]
                ch_lines.append(f"\t\t\tdependencies: [ {', '.join(dep_ids)} ]")
            if q.icon:
                ch_lines.append("\t\t\ticon: {")
                ch_lines.append(f"\t\t\t\tid: {snbt_str(q.icon)}")
                ch_lines.append("\t\t\t}")
            ch_lines.append(f"\t\t\tid: {snbt_str(qid)}")
            if q.optional:
                ch_lines.append("\t\t\toptional: true")

            if q.rewards:
                ch_lines.append("\t\t\trewards: [")
                for idx, rw in enumerate(q.rewards):
                    rid = stable_id(5, f"reward:{q.key}:{rw.kind}:{rw.item}:{idx}")
                    ch_lines.append("\t\t\t\t{")
                    if rw.kind == "xp":
                        ch_lines.append(f"\t\t\t\t\tid: {snbt_str(rid)}")
                        ch_lines.append('\t\t\t\t\ttype: "xp"')
                        ch_lines.append(f"\t\t\t\t\txp: {rw.xp}")
                    elif rw.kind == "item":
                        if rw.count > 1:
                            ch_lines.append(f"\t\t\t\t\tcount: {rw.count}")
                        ch_lines.append(f"\t\t\t\t\tid: {snbt_str(rid)}")
                        ch_lines.append("\t\t\t\t\titem: {")
                        ch_lines.append("\t\t\t\t\t\tcount: 1")
                        ch_lines.append(f"\t\t\t\t\t\tid: {snbt_str(rw.item)}")
                        ch_lines.append("\t\t\t\t\t}")
                        ch_lines.append('\t\t\t\t\ttype: "item"')
                    ch_lines.append("\t\t\t\t}")
                ch_lines.append("\t\t\t]")

            ch_lines.append(f"\t\t\tshape: {snbt_str(q.shape)}")
            ch_lines.append(f"\t\t\tsize: {snbt_float_d(q.size)}")

            ch_lines.append("\t\t\ttasks: [")
            for idx, tk in enumerate(q.tasks):
                tid = stable_id(4, f"task:{q.key}:{tk.kind}:{tk.value}:{idx}")
                ch_lines.append("\t\t\t\t{")
                if tk.kind == "item":
                    if tk.count != 1:
                        ch_lines.append(f"\t\t\t\t\tcount: {tk.count}L")
                    ch_lines.append(f"\t\t\t\t\tid: {snbt_str(tid)}")
                    ch_lines.append("\t\t\t\t\titem: {")
                    ch_lines.append("\t\t\t\t\t\tcount: 1")
                    ch_lines.append(f"\t\t\t\t\t\tid: {snbt_str(tk.value)}")
                    ch_lines.append("\t\t\t\t\t}")
                    ch_lines.append('\t\t\t\t\ttype: "item"')
                elif tk.kind == "checkmark":
                    ch_lines.append(f"\t\t\t\t\tid: {snbt_str(tid)}")
                    ch_lines.append('\t\t\t\t\ttype: "checkmark"')
                    if tk.title:
                        lang_entries.append((f"task.{tid}.title", tk.title))
                elif tk.kind == "dimension":
                    ch_lines.append(f"\t\t\t\t\tdimension: {snbt_str(tk.value)}")
                    ch_lines.append(f"\t\t\t\t\tid: {snbt_str(tid)}")
                    ch_lines.append('\t\t\t\t\ttype: "dimension"')
                    if tk.title:
                        lang_entries.append((f"task.{tid}.title", tk.title))
                elif tk.kind == "advancement":
                    ch_lines.append(f"\t\t\t\t\tadvancement: {snbt_str(tk.value)}")
                    ch_lines.append(f"\t\t\t\t\tid: {snbt_str(tid)}")
                    ch_lines.append('\t\t\t\t\ttype: "advancement"')
                elif tk.kind == "kill":
                    ch_lines.append(f"\t\t\t\t\tentity: {snbt_str(tk.value)}")
                    ch_lines.append(f"\t\t\t\t\tid: {snbt_str(tid)}")
                    ch_lines.append('\t\t\t\t\ttype: "kill"')
                    ch_lines.append(f"\t\t\t\t\tvalue: {tk.count}L")
                else:
                    raise ValueError(f"Tipo de tarefa desconhecido: {tk.kind}")
                ch_lines.append("\t\t\t\t}")
            ch_lines.append("\t\t\t]")

            ch_lines.append(f"\t\t\tx: {snbt_float_d(q.x)}")
            ch_lines.append(f"\t\t\ty: {snbt_float_d(q.y)}")
            ch_lines.append("\t\t}")

        ch_lines.extend(["\t]", "}"])
        write_snbt_file(chapters_dir / f"{ch.filename}.snbt", ch_lines)

    # Lang files (pt_br e en_us com os textos PT-BR)
    lang_lines = ["{"]
    for k, val in sorted(lang_entries, key=lambda kv: kv[0]):
        if isinstance(val, list):
            if len(val) == 1:
                lang_lines.append(f"\t{k}: [ {snbt_str(quest_text(val[0]))} ]")
            else:
                lang_lines.append(f"\t{k}: [")
                for line in val:
                    lang_lines.append(f"\t\t{snbt_str(quest_text(line))}")
                lang_lines.append("\t]")
        else:
            lang_lines.append(f"\t{k}: {snbt_str(quest_text(val))}")
    lang_lines.append("}")

    write_snbt_file(output_dir / "lang" / "pt_br.snbt", lang_lines)
    write_snbt_file(output_dir / "lang" / "en_us.snbt", lang_lines)

    print(
        f"Livro de Quests gerado com sucesso: "
        f"{len(groups_meta)} grupos, {len(chapters)} capítulos, {total_quests} quests!"
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="Gera o livro de quests reformulado do Create+.")
    parser.add_argument("--output", type=Path, default=QUESTS_DIR)
    args = parser.parse_args()
    all_items = scan_installed_items()
    chapters = build_chapters()
    validate_and_emit(chapters, all_items, args.output)


if __name__ == "__main__":
    main()
