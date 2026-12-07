package com.createplus.lanterncompat.mixin.client;

import io.github.vidarrcrib.createlanterns.client.flight.FlightPose;
import io.github.vidarrcrib.createlanterns.ring.RingFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FlightPose.class, remap = false)
public abstract class FlightPoseMixin {
    @Shadow
    private Player player;

    @Inject(method = "falling", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createplus$disableFreefallPose(Player player, FlightPose pose, Minecraft mc,
            CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }

    @Inject(method = "fall", at = @At("HEAD"), cancellable = true, require = 1)
    private void createplus$disableLandingPoseWhenNotFlying(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (!RingFlight.carries(this.player)) {
            cir.setReturnValue(0.0f);
        }
    }
}
