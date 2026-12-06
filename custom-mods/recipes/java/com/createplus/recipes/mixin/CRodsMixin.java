package com.createplus.recipes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Raises Create Nuclear's hardcoded 5000-tick upper bound on reactor rod lifetimes
 * so server configs can set 36000 ticks (30 minutes) without NightConfig clamping.
 */
@Mixin(targets = "net.nuclearteam.createnuclear.infrastructure.config.CRods", remap = false)
public abstract class CRodsMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 5000))
    private int createplus$expandRodLifetimeMax(int original) {
        return 720000;
    }
}
