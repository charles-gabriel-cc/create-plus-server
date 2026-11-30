package com.createplus.infinity;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(InfinityMod.MOD_ID)
public final class InfinityMod {
    public static final String MOD_ID = "createplus_infinity";

    public InfinityMod(IEventBus modBus) {
        InfinityItems.register(modBus);
        modBus.addListener(InfinityNetwork::register);

        NeoForge.EVENT_BUS.addListener(InfinityPowers::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(InfinityPowers::onLevelTick);
        NeoForge.EVENT_BUS.addListener(InfinityPowers::onLivingFall);
        NeoForge.EVENT_BUS.addListener(InfinityPowers::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            com.createplus.infinity.client.InfinityClient.init(modBus);
        }
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("joias")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("dar").executes(ctx -> {
                ServerPlayer player = ctx.getSource().getPlayerOrException();
                player.addItem(new ItemStack(InfinityItems.INFINITY_GAUNTLET.get()));
                player.addItem(new ItemStack(InfinityItems.SPACE_STONE.get()));
                player.addItem(new ItemStack(InfinityItems.POWER_STONE.get()));
                player.addItem(new ItemStack(InfinityItems.TIME_STONE.get()));
                player.addItem(new ItemStack(InfinityItems.REALITY_STONE.get()));
                player.addItem(new ItemStack(InfinityItems.SOUL_STONE.get()));
                player.addItem(new ItemStack(InfinityItems.MIND_STONE.get()));
                player.sendSystemMessage(Component.literal("✦ Todas as Joias do Infinito e a Manopla foram adicionadas ao seu inventário!")
                    .withStyle(Style.EMPTY.withColor(0xFFD54F).withBold(true)));
                return 1;
            }))
        );
    }
}
