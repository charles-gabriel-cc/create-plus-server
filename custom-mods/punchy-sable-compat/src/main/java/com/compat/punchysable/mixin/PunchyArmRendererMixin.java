package com.compat.punchysable.mixin;

import com.compat.punchysable.CreateLanternsFlightCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "punchy.client.render.PunchyArmRenderer", remap = false)
public abstract class PunchyArmRendererMixin {
    @Inject(method = "renderFirstPerson", at = @At("HEAD"), cancellable = true, remap = false)
    private static void punchySable$skipArmDuringCustomHandRender(
            ItemInHandRenderer renderer,
            LocalPlayer player,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            CallbackInfo ci) {
        if (CreateLanternsFlightCompat.isFlightHandsActive(player, partialTick)
                || CreateLanternsFlightCompat.shouldSkipPunchyFirstPerson(player)) {
            ci.cancel();
        }
    }
}
