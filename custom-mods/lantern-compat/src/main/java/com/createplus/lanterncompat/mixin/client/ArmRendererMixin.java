package com.createplus.lanterncompat.mixin.client;

import com.kompot.adventurersharness.client.ArmRenderer;
import com.kompot.adventurersharness.client.ClientArms;
import com.kompot.adventurersharness.harness.WornHarness;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.vidarrcrib.createlanterns.client.render.HardLightItemLooks;
import io.github.vidarrcrib.createlanterns.construct.HardLightItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ArmRenderer.class, remap = false)
public abstract class ArmRendererMixin {

    @Redirect(
        method = "drawWearer",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
        )
    )
    private static VertexConsumer createplus$hardLightArmBuffer(
        MultiBufferSource.BufferSource bufferSource,
        RenderType renderType,
        RenderLevelStageEvent event,
        Minecraft mc,
        Level level,
        Player player,
        ClientArms.Wearer wearer,
        long nanos,
        VertexConsumer recorded
    ) {
        ItemStack worn = WornHarness.find(player);
        if (HardLightItems.isHardLight(worn)) {
            return HardLightItemLooks.buffers(worn, bufferSource).getBuffer(renderType);
        }
        return bufferSource.getBuffer(renderType);
    }

    @Redirect(
        method = "drawAfterWater",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
        ),
        require = 0
    )
    private static VertexConsumer createplus$hardLightFirstPersonAfterWater(
        MultiBufferSource.BufferSource bufferSource,
        RenderType renderType
    ) {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack worn = WornHarness.find(player);
            if (HardLightItems.isHardLight(worn)) {
                return HardLightItemLooks.buffers(worn, bufferSource).getBuffer(renderType);
            }
        }
        return bufferSource.getBuffer(renderType);
    }

    @Redirect(
        method = "drawOverFinishedFrame",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"
        ),
        require = 0
    )
    private static VertexConsumer createplus$hardLightFirstPersonOverFrame(
        MultiBufferSource.BufferSource bufferSource,
        RenderType renderType
    ) {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            ItemStack worn = WornHarness.find(player);
            if (HardLightItems.isHardLight(worn)) {
                return HardLightItemLooks.buffers(worn, bufferSource).getBuffer(renderType);
            }
        }
        return bufferSource.getBuffer(renderType);
    }
}
