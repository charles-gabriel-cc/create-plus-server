package com.createplus.voxytintfix.mixin;

import com.lycoris.loconautics.content.cerisene.CeriseneBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.lycoris.loconautics.content.cerisene.CeriseneTint", remap = false)
public abstract class CeriseneTintMixin {
    @Inject(method = "color", at = @At("HEAD"), cancellable = true)
    private static void createplus$guardMissingHeat(BlockState state, CallbackInfoReturnable<Integer> cir) {
        if (state == null || !state.hasProperty(CeriseneBlock.HEAT)) {
            cir.setReturnValue(-1);
        }
    }
}
