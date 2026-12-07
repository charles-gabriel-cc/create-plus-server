package com.createplus.lanterncompat.mixin;

import com.createplus.lanterncompat.BossRingDrain;
import io.github.vidarrcrib.createlanterns.ring.RingService;
import io.github.vidarrcrib.createlanterns.ring.RingTicker;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RingTicker.class, remap = false)
public abstract class RingTickerMixin {
    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lio/github/vidarrcrib/createlanterns/ring/RingState;energy()F",
            ordinal = 0,
            shift = At.Shift.AFTER
        ),
        require = 1
    )
    private static void createplus$drainNearBoss(ServerPlayer player, CallbackInfo ci) {
        BossRingDrain.onTickAfterSnapshot(player, RingService.worn(player));
    }

    @Inject(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lio/github/vidarrcrib/createlanterns/ring/RingTicker;warnOnEnergyBands(Lnet/minecraft/server/level/ServerPlayer;Lio/github/vidarrcrib/createlanterns/ring/RingState;)V"
        ),
        require = 1
    )
    private static void createplus$suppressWillTrickleNearBoss(ServerPlayer player, CallbackInfo ci) {
        BossRingDrain.onTickBeforeWarnings(player, RingService.worn(player));
    }
}
