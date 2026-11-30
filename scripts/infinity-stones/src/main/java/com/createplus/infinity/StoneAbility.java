package com.createplus.infinity;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public enum StoneAbility {
    PORTAL(StoneType.SPACE, "Portal", "Teleporta até o ponto mirado, a até 40 blocos."),
    MARK_ANCHOR(StoneType.SPACE, "Marcar âncora", "Salva a posição atual como destino do retorno."),
    RETURN_ANCHOR(StoneType.SPACE, "Retornar", "Volta à âncora salva na dimensão atual."),
    BEAM(StoneType.POWER, "Feixe", "Dispara um feixe com impacto em área."),
    BURST(StoneType.POWER, "Impacto", "Afasta e causa dano a inimigos ao seu redor."),
    OVERCHARGE(StoneType.POWER, "Sobrecarga", "Concede força e resistência temporárias."),
    DOME(StoneType.TIME, "Cúpula", "Desacelera inimigos e projéteis na área."),
    REWIND(StoneType.TIME, "Rebobinar", "Recupera posição e vida do seu histórico recente."),
    ACCELERATE(StoneType.TIME, "Acelerar", "Aumenta velocidade de movimento e mineração."),
    DISTORT(StoneType.REALITY, "Distorção", "Dissolve projéteis, debilita criaturas e recarrega seu escudo."),
    RUBY_SHIELD(StoneType.REALITY, "Escudo rubi", "Concede absorção e resistência por alguns segundos."),
    PHASE(StoneType.REALITY, "Desvanecer", "Concede invisibilidade e velocidade breves."),
    DRAIN(StoneType.SOUL, "Dreno", "Drena vida das criaturas próximas."),
    RESTORE(StoneType.SOUL, "Restaurar", "Cura você e jogadores aliados ou mascotes próximos."),
    GUARD_SOUL(StoneType.SOUL, "Proteção", "Concede absorção, regeneração e resistência ao fogo."),
    CONTROL(StoneType.MIND, "Controle", "Faz inimigos próximos lutarem entre si."),
    LIFT(StoneType.MIND, "Levitar", "Ergue a criatura que você estiver mirando."),
    REVEAL(StoneType.MIND, "Revelar", "Marca inimigos próximos com brilho."),
    SNAP(StoneType.SNAP, "Estalo", "Desintegra parte dos inimigos próximos e recupera sua vida.");

    private static final Map<StoneType, List<StoneAbility>> BY_STONE = Arrays.stream(values())
        .collect(Collectors.groupingBy(ability -> ability.stone, Collectors.toUnmodifiableList()));

    public final StoneType stone;
    public final String label;
    public final String description;

    StoneAbility(StoneType stone, String label, String description) {
        this.stone = stone;
        this.label = label;
        this.description = description;
    }

    public static List<StoneAbility> forStone(StoneType stone) {
        return BY_STONE.get(stone);
    }

    public static StoneAbility resolve(StoneType stone, String name) {
        for (StoneAbility ability : forStone(stone)) {
            if (ability.name().equals(name)) {
                return ability;
            }
        }
        return null;
    }

    public static StoneType forItem(ItemStack stack) {
        if (stack.getItem() instanceof InfinityGauntletItem) {
            return InfinityGauntletItem.getActiveStone(stack);
        }
        return stack.getItem() instanceof InfinityStoneItem stoneItem ? stoneItem.stoneType() : null;
    }

    public static StoneAbility selected(ItemStack stack, StoneType stone) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : resolve(stone, data.copyTag().getString("Ability_" + stone.id));
    }

    public void select(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString("Ability_" + stone.id, name()));
    }
}
