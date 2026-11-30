package com.createplus.infinity;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class InfinityItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(InfinityMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InfinityMod.MOD_ID);

    public static final DeferredItem<InfinityStoneItem> SPACE_STONE = ITEMS.register("space_stone",
        () -> new InfinityStoneItem(StoneType.SPACE));
    public static final DeferredItem<InfinityStoneItem> POWER_STONE = ITEMS.register("power_stone",
        () -> new InfinityStoneItem(StoneType.POWER));
    public static final DeferredItem<InfinityStoneItem> TIME_STONE = ITEMS.register("time_stone",
        () -> new InfinityStoneItem(StoneType.TIME));
    public static final DeferredItem<InfinityStoneItem> REALITY_STONE = ITEMS.register("reality_stone",
        () -> new InfinityStoneItem(StoneType.REALITY));
    public static final DeferredItem<InfinityStoneItem> SOUL_STONE = ITEMS.register("soul_stone",
        () -> new InfinityStoneItem(StoneType.SOUL));
    public static final DeferredItem<InfinityStoneItem> MIND_STONE = ITEMS.register("mind_stone",
        () -> new InfinityStoneItem(StoneType.MIND));
    public static final DeferredItem<InfinityGauntletItem> INFINITY_GAUNTLET = ITEMS.register("infinity_gauntlet",
        InfinityGauntletItem::new);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () ->
        CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
            .title(Component.translatable("itemGroup.createplus_infinity"))
            .icon(() -> new ItemStack(INFINITY_GAUNTLET.get()))
            .displayItems((params, output) -> {
                output.accept(INFINITY_GAUNTLET.get());
                output.accept(SPACE_STONE.get());
                output.accept(POWER_STONE.get());
                output.accept(TIME_STONE.get());
                output.accept(REALITY_STONE.get());
                output.accept(SOUL_STONE.get());
                output.accept(MIND_STONE.get());
            })
            .build()
    );

    private InfinityItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
