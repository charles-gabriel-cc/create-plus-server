package com.createplus.infinity;

import com.createplus.infinity.client.InfinityGauntletRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animatable.SingletonGeoAnimatable;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class InfinityGauntletItem extends Item implements GeoItem {
    private static final String TAG_MODE = "ActiveStone";
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SWITCH_ANIM = RawAnimation.begin().thenPlay("switch_stone");
    private static final RawAnimation CAST_FIST_ANIM = RawAnimation.begin().thenPlay("cast_fist");
    private static final RawAnimation SNAP_ANIM = RawAnimation.begin().thenPlay("snap");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public InfinityGauntletItem() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    public static StoneType getActiveStone(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return StoneType.SPACE;
        }
        return StoneType.byOrdinal(data.copyTag().getInt(TAG_MODE));
    }

    public static StoneType cycleStone(ItemStack stack, int delta) {
        StoneType next = getActiveStone(stack).next(delta);
        setActiveStone(stack, next);
        return next;
    }

    public static void setActiveStone(ItemStack stack, StoneType stone) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(TAG_MODE, stone.ordinal()));
    }

    public void playGauntletAnim(ServerPlayer player, ItemStack stack, InteractionHand hand, String animName) {
        long id = GeoItem.getOrAssignId(stack, player.serverLevel());
        this.triggerAnim(player, id, "main", animName);
        InfinityNetwork.playRelicAnimation(player, stack, hand, animName);
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private InfinityGauntletRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
                if (this.renderer == null) {
                    this.renderer = new InfinityGauntletRenderer();
                }
                return this.renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> state.setAndContinue(IDLE_ANIM))
            .triggerableAnim("switch_stone", SWITCH_ANIM)
            .triggerableAnim("cast_fist", CAST_FIST_ANIM)
            .triggerableAnim("snap", SNAP_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal("Manopla do Infinito")
            .withStyle(Style.EMPTY.withColor(0xFFD54F).withBold(true));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        StoneType active = getActiveStone(stack);
        tooltip.add(Component.literal("Modo ativo: ")
            .withStyle(ChatFormatting.GRAY)
            .append(Component.literal(active.displayName).withStyle(Style.EMPTY.withColor(active.colorRgb).withBold(true))));
        tooltip.add(Component.literal(active.description).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Roda de habilidades nas teclas do Create+").withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        StoneType active = getActiveStone(stack);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            if (InfinityPowers.activate(serverPlayer, active, StoneAbility.selected(stack, active), player.isShiftKeyDown(), true)) {
                playGauntletAnim(serverPlayer, stack, hand, active == StoneType.SNAP ? "snap" : "cast_fist");
                player.getCooldowns().addCooldown(this, Math.max(12, active.cooldownTicks / 2));
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
