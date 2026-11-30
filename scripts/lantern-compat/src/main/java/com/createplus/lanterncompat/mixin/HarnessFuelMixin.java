package com.createplus.lanterncompat.mixin;

import com.createplus.lanterncompat.LanternCompat;
import com.kompot.adventurersharness.harness.HarnessFuel;
import io.github.vidarrcrib.createlanterns.construct.HardLightItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HarnessFuel.class, remap = false)
public abstract class HarnessFuelMixin {

    @Inject(method = "canPay", at = @At("HEAD"), cancellable = true)
    private static void createplus$hardLightCanPay(ItemStack harness, int amount, CallbackInfoReturnable<Boolean> cir) {
        if (HardLightItems.isHardLight(harness)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "total", at = @At("HEAD"), cancellable = true)
    private static void createplus$hardLightTotal(ItemStack harness, CallbackInfoReturnable<Long> cir) {
        if (HardLightItems.isHardLight(harness)) {
            cir.setReturnValue(1600L);
        }
    }

    @Inject(method = "pay", at = @At("HEAD"), cancellable = true)
    private static void createplus$hardLightPay(ItemStack harness, int amount, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!HardLightItems.isHardLight(harness)) {
            return;
        }
        if (amount <= 0) {
            cir.setReturnValue(true);
            return;
        }
        float cost = amount * LanternCompat.HARNESS_ENERGY_PER_TICK;
        cir.setReturnValue(LanternCompat.payRingEnergy(harness, player, cost));
    }
}
