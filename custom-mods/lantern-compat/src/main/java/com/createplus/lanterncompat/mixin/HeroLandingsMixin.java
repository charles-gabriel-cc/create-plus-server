package com.createplus.lanterncompat.mixin;

import io.github.vidarrcrib.createlanterns.ring.HeroLandings;
import io.github.vidarrcrib.createlanterns.ring.RingFlight;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HeroLandings.class, remap = false)
public abstract class HeroLandingsMixin {
    @Inject(method = "absorbsFall", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createplus$requireActiveFlight(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!RingFlight.carries(player)) {
            cir.setReturnValue(false);
        }
    }
}
