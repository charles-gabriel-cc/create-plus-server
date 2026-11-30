package com.createplus.lanterncompat.mixin.client;

import com.kompot.adventurersharness.client.HarnessBodyLayer;
import com.kompot.adventurersharness.harness.WornHarness;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.vidarrcrib.createlanterns.client.render.HardLightItemLooks;
import io.github.vidarrcrib.createlanterns.construct.HardLightItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = HarnessBodyLayer.class, remap = false)
public abstract class HarnessBodyLayerMixin {

    @ModifyVariable(
        method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0
    )
    private MultiBufferSource createplus$hardLightHarnessBuffer(
        MultiBufferSource buffer,
        PoseStack poseStack,
        MultiBufferSource originalBuffer,
        int packedLight,
        LivingEntity entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        ItemStack worn = WornHarness.find(entity);
        if (HardLightItems.isHardLight(worn)) {
            return HardLightItemLooks.buffers(worn, buffer);
        }
        return buffer;
    }
}
