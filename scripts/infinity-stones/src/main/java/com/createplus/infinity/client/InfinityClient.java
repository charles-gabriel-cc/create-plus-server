package com.createplus.infinity.client;

import com.createplus.infinity.GauntletSockets;
import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityNetwork;
import com.createplus.infinity.InfinityNetwork.CycleGauntletPayload;
import com.createplus.infinity.InfinityNetwork.VfxPayload;
import com.createplus.infinity.StoneAbility;
import com.createplus.infinity.StoneType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class InfinityClient {
    private static final KeyMapping CYCLE_KEY = new KeyMapping(
        "key.createplus_infinity.cycle_stone",
        GLFW.GLFW_KEY_R,
        "key.categories.createplus_infinity"
    );

    private static final KeyMapping WHEEL_KEY = new KeyMapping(
        "key.createplus_infinity.ability_wheel",
        GLFW.GLFW_KEY_J,
        "key.categories.createplus_infinity"
    );

    private static float shakeIntensity = 0.0f;
    private static float flashAlpha = 0.0f;
    private static int flashColor = 0xFFFFFF;

    private InfinityClient() {
    }

    public static void init(IEventBus modBus) {
        InfinityNetwork.setClientVfxHandler(InfinityClient::handleVfx);
        InfinityNetwork.setClientRelicAnimationHandler(TaczRelicRenderer::play);
        modBus.addListener(InfinityClient::onRegisterKeys);
        modBus.addListener(InfinityClient::onRegisterReloadListeners);

        NeoForge.EVENT_BUS.addListener(InfinityClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, TaczRelicRenderer::render);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onCameraShake);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onRenderGui);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onMouseScroll);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onDisconnect);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_KEY);
        event.register(WHEEL_KEY);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> TaczRelicRenderer.clear());
    }

    private static void handleVfx(VfxPayload payload) {
        VfxManager.spawn(payload);
        if (payload.shakeIntensity() > shakeIntensity) {
            shakeIntensity = payload.shakeIntensity();
        }
        if (payload.flashAlpha() > flashAlpha) {
            flashAlpha = payload.flashAlpha();
            flashColor = payload.colorRgb();
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        VfxManager.tick();
        shakeIntensity *= 0.80f;
        if (shakeIntensity < 0.01f) {
            shakeIntensity = 0.0f;
        }
        flashAlpha *= 0.86f;
        if (flashAlpha < 0.008f) {
            flashAlpha = 0.0f;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) {
            if (WHEEL_KEY.consumeClick() && !mc.player.isSpectator()) {
                InteractionHand hand = InteractionHand.MAIN_HAND;
                ItemStack stack = mc.player.getItemInHand(hand);
                if (!(stack.getItem() instanceof InfinityGauntletItem) && StoneAbility.forItem(stack) == null) {
                    hand = InteractionHand.OFF_HAND;
                    stack = mc.player.getItemInHand(hand);
                }
                if (stack.getItem() instanceof InfinityGauntletItem || StoneAbility.forItem(stack) != null) {
                    mc.setScreen(new RelicWheelScreen(hand, stack));
                    return;
                }
            }
            while (CYCLE_KEY.consumeClick()) {
                if (isHoldingGauntlet(mc.player)) {
                    PacketDistributor.sendToServer(new CycleGauntletPayload(1));
                }
            }
        }
    }

    private static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        VfxManager.clear();
        shakeIntensity = 0.0f;
        flashAlpha = 0.0f;
        TaczRelicRenderer.clear();
    }

    private static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) {
            return;
        }
        if (!mc.player.isShiftKeyDown() || !isHoldingGauntlet(mc.player)) {
            return;
        }
        double delta = event.getScrollDeltaY();
        if (Math.abs(delta) > 0.01) {
            PacketDistributor.sendToServer(new CycleGauntletPayload(delta > 0 ? 1 : -1));
            event.setCanceled(true);
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        VfxManager.renderAll(event.getPoseStack(), event.getCamera(), partial);
    }

    private static void onCameraShake(ViewportEvent.ComputeCameraAngles event) {
        TaczRelicRenderer.applyCamera(event);
        if (shakeIntensity <= 0.01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        double time = mc.level != null ? (mc.level.getGameTime() + event.getPartialTick()) * 1.9 : 0.0;
        float yawOffset = (float) (Math.sin(time * 2.3) * shakeIntensity * 2.6f);
        float pitchOffset = (float) (Math.cos(time * 2.9) * shakeIntensity * 2.1f);
        float rollOffset = (float) (Math.sin(time * 3.4) * shakeIntensity * 1.8f);
        event.setYaw(event.getYaw() + yawOffset);
        event.setPitch(event.getPitch() + pitchOffset);
        event.setRoll(event.getRoll() + rollOffset);
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gg = event.getGuiGraphics();
        int width = gg.guiWidth();
        int height = gg.guiHeight();

        // Full-screen cinematic energy flash
        if (flashAlpha > 0.01f) {
            int a = Math.min(230, (int) (flashAlpha * 255.0f));
            int argb = (a << 24) | (flashColor & 0xFFFFFF);
            gg.fill(0, 0, width, height, argb);
        }

        // Sleek Gauntlet Stone selector bar above the hotbar
        Player player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }
        ItemStack gauntlet = getHeldGauntlet(player);
        if (gauntlet.isEmpty()) {
            ItemStack relic = player.getMainHandItem();
            StoneType stone = StoneAbility.forItem(relic);
            if (stone == null) {
                relic = player.getOffhandItem();
                stone = StoneAbility.forItem(relic);
            }
            if (stone != null) {
                StoneAbility selected = StoneAbility.selected(relic, stone);
                String label = selected == null ? stone.displayName : selected.label;
                gg.drawCenteredString(mc.font, label + "  [" + WHEEL_KEY.getTranslatedKeyMessage().getString() + "]",
                    gg.guiWidth() / 2, gg.guiHeight() - 54, 0xFF000000 | stone.colorRgb);
            }
            return;
        }
        StoneType active = InfinityGauntletItem.getActiveStone(gauntlet);
        if (active == null) {
            gg.drawCenteredString(mc.font, "Manopla vazia  [" + WHEEL_KEY.getTranslatedKeyMessage().getString() + "]",
                gg.guiWidth() / 2, gg.guiHeight() - 54, 0xFFFFD54F);
            return;
        }
        StoneType[] all = GauntletSockets.available(GauntletSockets.installedMask(gauntlet)).toArray(StoneType[]::new);
        int boxSize = 14;
        int gap = 5;
        int totalW = all.length * boxSize + (all.length - 1) * gap;
        int startX = (width - totalW) / 2;
        int y = height - 62;

        // Subtle dark backdrop pill
        gg.fill(startX - 6, y - 4, startX + totalW + 6, y + boxSize + 4, 0x88101218);

        for (int i = 0; i < all.length; i++) {
            StoneType st = all[i];
            int x = startX + i * (boxSize + gap);
            boolean selected = (st == active);
            int border = selected ? (0xFF000000 | st.colorRgb) : 0x66444455;
            int fill = selected ? (0xEE000000 | st.colorRgb) : (0x66000000 | st.colorRgb);
            int pad = selected ? -1 : 1;
            gg.fill(x + pad - 1, y + pad - 1, x + boxSize - pad + 1, y + boxSize - pad + 1, border);
            gg.fill(x + pad, y + pad, x + boxSize - pad, y + boxSize - pad, fill);
            if (selected) {
                gg.fill(x + 4, y + 4, x + boxSize - 4, y + boxSize - 4, 0xCCFFFFFF);
            }
        }

        StoneAbility selected = StoneAbility.selected(gauntlet, active);
        String label = active.displayName + (selected == null ? "" : " · " + selected.label)
            + "  [" + WHEEL_KEY.getTranslatedKeyMessage().getString() + "]";
        int labelW = mc.font.width(label);
        gg.drawString(mc.font, label, (width - labelW) / 2, y - 14, active.colorRgb, true);
    }

    private static boolean isHoldingGauntlet(Player player) {
        return !getHeldGauntlet(player).isEmpty();
    }

    private static ItemStack getHeldGauntlet(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof InfinityGauntletItem) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (off.getItem() instanceof InfinityGauntletItem) {
            return off;
        }
        return ItemStack.EMPTY;
    }
}
