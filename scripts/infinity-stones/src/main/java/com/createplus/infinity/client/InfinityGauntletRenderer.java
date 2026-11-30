package com.createplus.infinity.client;

import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityMod;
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
}
