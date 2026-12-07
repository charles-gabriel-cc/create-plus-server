package com.createplus.lanterncompat;

import io.github.vidarrcrib.createlanterns.construct.HardLightItem;
import io.github.vidarrcrib.createlanterns.construct.HardLightItems;
import io.github.vidarrcrib.createlanterns.power.Willpower;
import io.github.vidarrcrib.createlanterns.ring.LightPowers;
import io.github.vidarrcrib.createlanterns.ring.RingService;
import io.github.vidarrcrib.createlanterns.ring.RingState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod("createplus_lantern_compat")
public final class LanternCompat {
    /** Ring energy per 1 burn tick of Adventurer's Harness fuel (1600 ticks = 1 coal = 8.0 ring energy). */
    public static final float HARNESS_ENERGY_PER_TICK = 8.0f / 1600.0f;

    /** Ring energy per 1 unit of Create Backtank air (900 air = 450.0 ring energy). */
    public static final float BACKTANK_ENERGY_PER_AIR = 0.5f;

    public LanternCompat() {
        NeoForge.EVENT_BUS.addListener(RingAccess::onLogin);
        NeoForge.EVENT_BUS.addListener(RingAccess::beforeTick);
        NeoForge.EVENT_BUS.addListener(BossRingDrain::onLogout);
    }

    /**
     * Attempts to pay {@code baseCost} ring energy from the owner of a Hard Light item.
     * Returns true if paid (or owner has infinite materials), false if the ring is missing,
     * inactive, or lacks enough energy.
     */
    public static boolean payRingEnergy(ItemStack stack, LivingEntity user, float baseCost) {
        if (baseCost <= 0.0f) {
            return true;
        }
        HardLightItem light = HardLightItems.light(stack);
        if (light == null) {
            return false;
        }
        if (user != null && user.hasInfiniteMaterials()) {
            return true;
        }
        if (user == null || user.level().isClientSide()) {
            return true;
        }
        MinecraftServer server = user.getServer();
        if (server == null) {
            return false;
        }
        ServerPlayer owner = server.getPlayerList().getPlayer(light.owner());
        if (owner == null) {
            return false;
        }
        if (owner.hasInfiniteMaterials()) {
            return true;
        }
        RingState ring = RingService.worn(owner);
        if (ring == null || !ring.isWorn()) {
            return false;
        }
        float cost = baseCost
            * Willpower.efficiency(RingService.profile(owner).willpower())
            * LightPowers.constructCost(owner);
        if (ring.energy() < cost) {
            return false;
        }
        ring.addEnergy(-cost);
        return true;
    }
}
