package com.createplus.infinity;

import com.createplus.infinity.client.InfinityStoneRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class InfinityStoneItem extends Item implements GeoItem {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CAST_ANIM = RawAnimation.begin().thenPlay("cast");

    private final StoneType stoneType;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public InfinityStoneItem(StoneType stoneType) {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        this.stoneType = stoneType;
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public StoneType stoneType() {
        return stoneType;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        final String texName = stoneType.id + "_stone";
        consumer.accept(new GeoRenderProvider() {
            private InfinityStoneRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new InfinityStoneRenderer(texName);
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 2, state -> state.setAndContinue(IDLE_ANIM))
            .triggerableAnim("cast", CAST_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(stoneType.displayName)
            .withStyle(Style.EMPTY.withColor(stoneType.colorRgb).withBold(true));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(stoneType.description).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Roda de habilidades nas teclas do Create+").withStyle(Style.EMPTY.withColor(stoneType.colorRgb)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (player.isShiftKeyDown() && player.getItemInHand(otherHand).getItem() instanceof InfinityGauntletItem gauntlet) {
            if (player instanceof ServerPlayer serverPlayer) {
                gauntlet.installFromOtherHand(serverPlayer, otherHand);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (InfinityPowers.activate(serverPlayer, stoneType, StoneAbility.selected(stack, stoneType), player.isShiftKeyDown(), false)) {
                long id = GeoItem.getOrAssignId(stack, serverPlayer.serverLevel());
                this.triggerAnim(serverPlayer, id, "main", "cast");
                InfinityNetwork.playRelicAnimation(serverPlayer, stack, hand, "cast_" + stoneType.id);
                player.getCooldowns().addCooldown(this, stoneType.cooldownTicks);
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
