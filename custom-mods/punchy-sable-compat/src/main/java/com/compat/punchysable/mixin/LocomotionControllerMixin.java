package com.compat.punchysable.mixin;

import com.compat.punchysable.SableRelativeMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import punchymoves.client.animation.AnimationLibrary;

@Mixin(targets = "punchymoves.client.animation.LocomotionController", remap = false)
public abstract class LocomotionControllerMixin {
    @ModifyVariable(
            method = "groundStrideDistance",
            at = @At("STORE"),
            ordinal = 0,
            remap = false)
    private static float punchySable$relativeGroundStride(
            float originalDistance,
            AbstractClientPlayer player,
            AnimationLibrary library) {
        Vec3 localDelta = SableRelativeMotion.relativeLocalDelta(player);
        if (localDelta == null) {
            return originalDistance;
        }
        return (float) Math.hypot(localDelta.x, localDelta.z);
    }
}
