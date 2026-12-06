package com.createplus.recipes;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * Entry point for Create+ Recipes, registering light food-saturation tuning
 * so Farmer's Delight and Create prepared dishes remain competitive.
 */
@Mod(CreatePlusRecipesMod.MOD_ID)
public final class CreatePlusRecipesMod {
    public static final String MOD_ID = "createplus_recipes";

    public CreatePlusRecipesMod(IEventBus modBus) {
        modBus.addListener(CreatePlusRecipesMod::onModifyDefaultComponents);
    }

    private static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        setFoodStats(event, Items.GOLDEN_CARROT, 6, 0.5f);    // saturation 6.0 (vanilla 14.4)
        setFoodStats(event, Items.COOKED_BEEF, 8, 0.4375f);   // saturation 7.0 (vanilla 12.8)
        setFoodStats(event, Items.COOKED_PORKCHOP, 8, 0.4375f); // saturation 7.0 (vanilla 12.8)
        setFoodStats(event, Items.COOKED_MUTTON, 6, 0.5f);    // saturation 6.0 (vanilla 9.6)
        setFoodStats(event, Items.COOKED_SALMON, 6, 0.5f);    // saturation 6.0 (vanilla 9.6)
    }

    private static void setFoodStats(
            ModifyDefaultComponentsEvent event,
            ItemLike item,
            int nutrition,
            float saturationModifier) {
        FoodProperties tuned = new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturationModifier)
                .build();
        event.modify(item, builder -> builder.set(DataComponents.FOOD, tuned));
    }
}
