package com.createplus.infinity;

import com.createplus.infinity.client.InfinityGauntletRenderer;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

public class InfinityGauntletItem extends Item implements GeoItem {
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
        return GauntletSockets.active(stack);
    }

    public static StoneType cycleStone(ItemStack stack, int delta) {
        List<StoneType> choices = GauntletSockets.available(GauntletSockets.installedMask(stack));
        if (choices.isEmpty()) {
            return null;
        }
        StoneType next = choices.get(Math.floorMod(choices.indexOf(getActiveStone(stack)) + delta, choices.size()));
        setActiveStone(stack, next);
        return next;
    }

    public static void setActiveStone(ItemStack stack, StoneType stone) {
        if (GauntletSockets.allows(GauntletSockets.installedMask(stack), stone)) {
            GauntletSockets.setActive(stack, stone);
        }
    }

    void installFromOtherHand(ServerPlayer player, InteractionHand gauntletHand) {
        if (player.isSpectator() || !player.isAlive() || player.getCooldowns().isOnCooldown(this)) {
            return;
        }
        ItemStack gauntlet = player.getItemInHand(gauntletHand);
        ItemStack gem = player.getItemInHand(gauntletHand == InteractionHand.MAIN_HAND
            ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (gauntlet.getItem() != this || !(gem.getItem() instanceof InfinityStoneItem gemItem)) {
            return;
        }
        StoneType stone = gemItem.stoneType();
        int mask = GauntletSockets.installedMask(gauntlet);
        if (GauntletSockets.allows(mask, stone)) {
            player.displayClientMessage(Component.literal("Esta joia já está encaixada."), true);
            return;
        }
        var storedGem = gem.copyWithCount(1).save(player.registryAccess());
        GauntletSockets.install(gauntlet, stone, storedGem);
        gem.shrink(1);
        if (mask == 0) {
            setActiveStone(gauntlet, stone);
        }
        playFitting(player, gauntlet, gauntletHand, stone, true);
    }

    void removeModule(ServerPlayer player, ItemStack stack, InteractionHand hand, StoneType stone) {
        if (stone == StoneType.SNAP || player.getCooldowns().isOnCooldown(this)
            || !GauntletSockets.allows(GauntletSockets.installedMask(stack), stone)) {
            return;
        }
        ItemStack gem = ItemStack.parseOptional(player.registryAccess(), GauntletSockets.gemData(stack, stone));
        if (!(gem.getItem() instanceof InfinityStoneItem gemItem) || gemItem.stoneType() != stone || gem.getCount() != 1) {
            return;
        }
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (player.getItemInHand(otherHand).isEmpty()) {
            player.setItemInHand(otherHand, gem);
        } else {
            int slot = player.getInventory().getFreeSlot();
            if (slot < 0) {
                player.displayClientMessage(Component.literal("Libere um espaço para guardar a joia."), true);
                return;
            }
            player.getInventory().setItem(slot, gem);
        }
        GauntletSockets.remove(stack, stone);
        StoneType active = getActiveStone(stack);
        if (active != null) {
            setActiveStone(stack, active);
        }
        playFitting(player, stack, hand, stone, false);
    }

    private void playFitting(ServerPlayer player, ItemStack stack, InteractionHand hand, StoneType stone, boolean install) {
        playGauntletAnim(player, stack, hand, GauntletSockets.fitClip(stone, install));
        player.getCooldowns().addCooldown(this, install ? 21 : 16);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.PLAYERS, 0.75f, install ? 1.45f : 0.8f);
        player.displayClientMessage(Component.literal(stone.displayName + (install ? " encaixada" : " retirada"))
            .withStyle(Style.EMPTY.withColor(stone.colorRgb)), true);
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
        var controller = new AnimationController<>(this, "main", 3, state -> state.setAndContinue(IDLE_ANIM))
            .triggerableAnim("switch_stone", SWITCH_ANIM)
            .triggerableAnim("cast_fist", CAST_FIST_ANIM)
            .triggerableAnim("snap", SNAP_ANIM);
        for (StoneType stone : GauntletSockets.GEMS) {
            String install = GauntletSockets.fitClip(stone, true);
            String remove = GauntletSockets.fitClip(stone, false);
            controller.triggerableAnim(install, RawAnimation.begin().thenPlay(install));
            controller.triggerableAnim(remove, RawAnimation.begin().thenPlay(remove));
        }
        controllers.add(controller);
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
        int count = Integer.bitCount(GauntletSockets.installedMask(stack));
        tooltip.add(Component.literal("Joias encaixadas " + count + "/6").withStyle(ChatFormatting.GRAY));
        if (active != null) {
            tooltip.add(Component.literal(active.displayName).withStyle(Style.EMPTY.withColor(active.colorRgb).withBold(true)));
        }
        tooltip.add(Component.literal("Shift + clique direito com uma joia na outra mão para encaixar")
            .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (player.isShiftKeyDown() && player.getItemInHand(otherHand).getItem() instanceof InfinityStoneItem) {
            if (player instanceof ServerPlayer serverPlayer) {
                installFromOtherHand(serverPlayer, hand);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        StoneType active = getActiveStone(stack);
        if (active == null) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.displayClientMessage(Component.literal("Encaixe uma joia para ativar a manopla."), true);
            }
            return InteractionResultHolder.pass(stack);
        }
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
