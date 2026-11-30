package com.createplus.infinity.client;

import com.createplus.infinity.GauntletSockets;
import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityMod;
import com.createplus.infinity.StoneType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class InfinityGauntletRenderer extends GeoItemRenderer<InfinityGauntletItem> {
    public InfinityGauntletRenderer() {
        super(new DefaultedItemGeoModel<>(
            ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, "infinity_gauntlet")
        ));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void preRender(PoseStack poses, InfinityGauntletItem item, BakedGeoModel model, MultiBufferSource buffers,
                          VertexConsumer vertices, boolean rerender, float partialTick, int light, int overlay, int color) {
        super.preRender(poses, item, model, buffers, vertices, rerender, partialTick, light, overlay, color);
        int mask = GauntletSockets.installedMask(getCurrentItemStack());
        var manager = item.getAnimatableInstanceCache().getManagerForId(getInstanceId(item));
        var controller = manager.getAnimationControllers().get("main");
        var trigger = controller == null ? null : controller.getTriggeredAnimation();
        StoneType fitting = trigger == null ? null
            : GauntletSockets.fittingStone(trigger.getAnimationStages().getFirst().animationName());
        for (StoneType stone : GauntletSockets.GEMS) {
            boolean visible = GauntletSockets.allows(mask, stone) || fitting == stone;
            model.getBone(GauntletSockets.gemBone(stone)).ifPresent(gem -> gem.setHidden(!visible));
        }
    }
}
