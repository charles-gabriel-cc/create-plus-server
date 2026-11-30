package com.createplus.infinity.client;

import com.createplus.infinity.InfinityMod;
import com.createplus.infinity.InfinityStoneItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class InfinityStoneRenderer extends GeoItemRenderer<InfinityStoneItem> {
    public InfinityStoneRenderer(String stoneTextureName) {
        super(new DefaultedItemGeoModel<InfinityStoneItem>(
            ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, "infinity_stone")
        ).withAltTexture(
            ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, stoneTextureName)
        ));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
