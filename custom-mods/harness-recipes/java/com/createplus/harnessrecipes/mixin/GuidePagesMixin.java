package com.createplus.harnessrecipes.mixin;

import com.kompot.adventurersharness.client.GuidePages;
import com.kompot.adventurersharness.harness.HarnessTier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Updates the in-game Harness Guide to reflect Create+'s Create-only progression
 * (Andesite -> Brass -> Netherite) and custom recipes.
 */
@Mixin(value = GuidePages.class, remap = false)
public abstract class GuidePagesMixin {
    @Inject(method = "perTier", at = @At("HEAD"), cancellable = true)
    private static void createplus$perTier(
            ToDoubleFunction<HarnessTier> fn, CallbackInfoReturnable<Component> cir) {
        MutableComponent out = Component.empty()
                .append("Andesite ")
                .append(GuidePages.num(fn.applyAsDouble(HarnessTier.IRON)))
                .append(", Brass ")
                .append(GuidePages.num(fn.applyAsDouble(HarnessTier.DIAMOND)))
                .append(", Netherite ")
                .append(GuidePages.num(fn.applyAsDouble(HarnessTier.NETHERITE)));
        cir.setReturnValue(out);
    }

    @Inject(method = "all", at = @At("RETURN"), cancellable = true)
    private static void createplus$rewriteGuidePages(
            boolean showNetherite, CallbackInfoReturnable<List<GuidePages.Page>> cir) {
        List<GuidePages.Page> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) {
            return;
        }
        List<GuidePages.Page> updated = new ArrayList<>(original.size());
        for (GuidePages.Page page : original) {
            List<GuidePages.Block> blocks = new ArrayList<>(page.blocks().size());
            for (GuidePages.Block block : page.blocks()) {
                blocks.add(new GuidePages.Block(block.kind(), createplus$rewriteComponent(block.text())));
            }
            updated.add(new GuidePages.Page(page.id(), createplus$rewriteComponent(page.title()), blocks));
        }
        cir.setReturnValue(updated);
    }

    @Unique
    private static Component createplus$rewriteComponent(Component component) {
        if (component == null) {
            return null;
        }
        MutableComponent rebuilt;
        if (component.getContents() instanceof PlainTextContents plain) {
            rebuilt = Component.literal(createplus$rewriteText(plain.text()));
        } else {
            rebuilt = component.plainCopy();
        }
        rebuilt.setStyle(component.getStyle());
        for (Component sibling : component.getSiblings()) {
            rebuilt.append(createplus$rewriteComponent(sibling));
        }
        return rebuilt;
    }

    @Unique
    private static String createplus$rewriteText(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String s = text;
        s = s.replace(
                "Crafted like the Iron and Diamond Harnesses, from Andesite or Brass Harness Arms (andesite alloy or brass where those use iron or diamond).",
                "Crafted with Create components (check EMI for the Create+ recipes).");
        s = s.replace(
                " works like the Iron Harness and ",
                " is the first tier (4 arms, Iron mining level) and ");
        s = s.replace(
                " like the Diamond Harness: same arms, reach and speeds.",
                " is the second tier (5 arms, Diamond mining level, longer reach and faster speed).");
        s = s.replace(
                "A Brass Harness upgrades to a Netherite Harness at a Smithing Table, just like a Diamond one.",
                "A Brass Harness upgrades to a Netherite Harness at a Smithing Table with a Netherite Upgrade Template and a Netherite Ingot.");
        s = s.replace(
                "(iron, diamond or netherite)",
                "(Andesite = iron, Brass = diamond, or Netherite)");
        s = s.replace("an Iron Harness", "an Andesite Harness");
        s = s.replace("a Diamond Harness", "a Brass Harness");
        s = s.replace("Iron Harness", "Andesite Harness");
        s = s.replace("Diamond Harness", "Brass Harness");
        return s;
    }
}
