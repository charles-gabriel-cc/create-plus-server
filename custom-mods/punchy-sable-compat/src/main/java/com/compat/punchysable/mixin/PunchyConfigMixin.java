package com.compat.punchysable.mixin;

import com.compat.punchysable.CreateLanternsFlightCompat;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "punchy.config.PunchyConfig", remap = false)
public abstract class PunchyConfigMixin {
    @Inject(method = "isItemBlacklisted", at = @At("HEAD"), cancellable = true, remap = false)
    private static void punchySable$blacklistCustomRenderedItems(
            ItemStack stack,
            CallbackInfoReturnable<Boolean> cir) {
        if (CreateLanternsFlightCompat.isCustomRenderedItem(stack)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isHandBlacklisted", at = @At("HEAD"), cancellable = true, remap = false)
    private static void punchySable$hideConflictingHands(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<Boolean> cir) {
        if (CreateLanternsFlightCompat.isFlightHandsActive(player)
                || CreateLanternsFlightCompat.isCustomRenderedHand(player, hand)) {
            cir.setReturnValue(true);
        }
    }
}
