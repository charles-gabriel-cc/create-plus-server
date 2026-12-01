package com.compat.punchysable.mixin;

import com.compat.punchysable.SableRelativeMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "punchymoves.client.animation.ClientPlayerMotion", remap = false)
public abstract class ClientPlayerMotionMixin {
    @Inject(method = "velocity", at = @At("HEAD"), cancellable = true, remap = false)
    private static void punchySable$relativeVelocity(
            AbstractClientPlayer player,
            CallbackInfoReturnable<Vec3> cir) {
        Vec3 relative = SableRelativeMotion.relativeWorldVelocity(player);
        if (relative != null) {
            cir.setReturnValue(relative);
        }
    }
}
