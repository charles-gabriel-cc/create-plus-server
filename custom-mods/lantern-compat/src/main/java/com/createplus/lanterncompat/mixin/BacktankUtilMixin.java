package com.createplus.lanterncompat.mixin;

import com.createplus.lanterncompat.LanternCompat;
import com.simibubi.create.content.equipment.armor.BacktankUtil;
import io.github.vidarrcrib.createlanterns.construct.HardLightItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BacktankUtil.class, remap = false)
public abstract class BacktankUtilMixin {

    @Inject(method = "getAir", at = @At("HEAD"), cancellable = true)
    private static void createplus$hardLightGetAir(ItemStack backtank, CallbackInfoReturnable<Integer> cir) {
        if (HardLightItems.isHardLight(backtank)) {
            cir.setReturnValue(BacktankUtil.maxAir(backtank));
        }
    }

    @Inject(method = "consumeAir", at = @At("HEAD"), cancellable = true)
    private static void createplus$hardLightConsumeAir(LivingEntity entity, ItemStack backtank, int amount, CallbackInfo ci) {
        if (!HardLightItems.isHardLight(backtank)) {
            return;
        }
        if (amount > 0) {
            float cost = amount * LanternCompat.BACKTANK_ENERGY_PER_AIR;
            LanternCompat.payRingEnergy(backtank, entity, cost);
        }
        ci.cancel();
    }
}
