package com.createplus.lanterncompat.mixin;

import com.createplus.lanterncompat.RingAccess;
import io.github.vidarrcrib.createlanterns.ring.RingItem;
import io.github.vidarrcrib.createlanterns.ring.RingService;
import io.github.vidarrcrib.createlanterns.ring.RingState;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RingService.class, remap = false)
public abstract class RingServiceMixin {
    @Inject(method = "judge", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createplus$checkPrimaryRing(ServerPlayer player, ItemStack item, boolean automatic,
            CallbackInfoReturnable<RingService.Outcome> result) {
        if (item.getItem() instanceof RingItem && RingAccess.blocked(player)) {
            if (!automatic) {
                RingAccess.notifyDenied(player);
            }
            result.setReturnValue(RingService.Outcome.REFUSED);
        }
    }

    @Inject(method = "putOnOther", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createplus$checkSecondaryRing(ServerPlayer player, ItemStack item,
            Consumer<ItemStack> replaced, CallbackInfoReturnable<RingService.Outcome> result) {
        if (item.getItem() instanceof RingItem && RingAccess.blocked(player)) {
            RingAccess.notifyDenied(player);
            result.setReturnValue(RingService.Outcome.REFUSED);
        }
    }

    @Inject(method = "light", at = @At("HEAD"), cancellable = true, require = 1)
    private static void createplus$checkActivation(ServerPlayer player, RingState state, boolean notify,
            CallbackInfoReturnable<Boolean> result) {
        if (RingAccess.blocked(player)) {
            if (notify) {
                RingAccess.notifyDenied(player);
            }
            result.setReturnValue(false);
        }
    }
}
