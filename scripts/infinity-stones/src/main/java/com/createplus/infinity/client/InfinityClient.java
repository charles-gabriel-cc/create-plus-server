package com.createplus.infinity.client;

import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityNetwork;
import com.createplus.infinity.InfinityNetwork.CycleGauntletPayload;
import com.createplus.infinity.InfinityNetwork.VfxPayload;
import com.createplus.infinity.InfinityStoneItem;
import com.createplus.infinity.StoneType;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public final class InfinityClient {
    private static final KeyMapping CYCLE_KEY = new KeyMapping(
        "key.createplus_infinity.cycle_stone",
        GLFW.GLFW_KEY_R,
        "key.categories.createplus_infinity"
    );

    private static float shakeIntensity = 0.0f;
    private static float flashAlpha = 0.0f;
    private static int flashColor = 0xFFFFFF;
    private static float handCastAnim = 0.0f;
    private static int handCastColor = 0xFFD54F;

    private InfinityClient() {
    }

    public static void init(IEventBus modBus) {
        InfinityNetwork.setClientVfxHandler(InfinityClient::handleVfx);
        modBus.addListener(InfinityClient::onRegisterKeys);

        NeoForge.EVENT_BUS.addListener(InfinityClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onRenderHand);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onCameraShake);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onRenderGui);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onMouseScroll);
        NeoForge.EVENT_BUS.addListener(InfinityClient::onDisconnect);
    }

    private static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_KEY);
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
        if (payload.triggerHandCast()) {
            handCastAnim = 1.0f;
            handCastColor = payload.colorRgb();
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
        handCastAnim *= 0.82f;
        if (handCastAnim < 0.01f) {
            handCastAnim = 0.0f;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null) {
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
        handCastAnim = 0.0f;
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

    private static void onRenderHand(RenderHandEvent event) {
        ItemStack stack = event.getItemStack();
        StoneType stone = null;
        if (stack.getItem() instanceof InfinityGauntletItem) {
            stone = InfinityGauntletItem.getActiveStone(stack);
        } else if (stack.getItem() instanceof InfinityStoneItem stoneItem) {
            stone = stoneItem.stoneType();
        }
        if (stone == null) {
            return;
        }

        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick();
        Minecraft mc = Minecraft.getInstance();
        float time = mc.level != null ? (mc.level.getGameTime() + partial) * 0.12f : 0.0f;

        // Smooth raise & thrust recoil animation when casting
        if (handCastAnim > 0.01f) {
            float punch = (float) Math.sin(handCastAnim * Math.PI);
            pose.translate(0.0f, punch * 0.10f, -punch * 0.16f);
            pose.mulPose(Axis.XP.rotationDegrees(punch * 22.0f));
        }

        // Subtle glowing 3D energy ring around the held stone / gauntlet
        pose.pushPose();
        boolean mainHand = event.getHand() == InteractionHand.MAIN_HAND;
        float side = mainHand ? 0.52f : -0.52f;
        pose.translate(side, -0.42f, -0.78f);
        pose.mulPose(Axis.ZP.rotation(time * 1.3f));
        pose.mulPose(Axis.XP.rotationDegrees(35.0f + (float) Math.sin(time) * 10.0f));

        float ringScale = 0.15f + handCastAnim * 0.14f;
        int color = handCastAnim > 0.05f ? handCastColor : stone.colorRgb;
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;
        float alpha = 0.42f + handCastAnim * 0.48f;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = pose.last().pose();
        int segs = 24;
        float innerR = ringScale * 0.78f;
        float outerR = ringScale;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / segs);
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / segs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            buf.addVertex(mat, c0 * innerR, s0 * innerR, 0).setColor(r, g, b, alpha);
            buf.addVertex(mat, c1 * innerR, s1 * innerR, 0).setColor(r, g, b, alpha);
            buf.addVertex(mat, c1 * outerR, s1 * outerR, 0).setColor(1.0f, 1.0f, 1.0f, alpha * 0.9f);
            buf.addVertex(mat, c0 * outerR, s0 * outerR, 0).setColor(1.0f, 1.0f, 1.0f, alpha * 0.9f);
        }
        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        pose.popPose();
    }

    private static void onCameraShake(ViewportEvent.ComputeCameraAngles event) {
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
            return;
        }
        StoneType active = InfinityGauntletItem.getActiveStone(gauntlet);
        StoneType[] all = StoneType.values();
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

        String label = active.displayName + "  [R / Shift+Scroll]";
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
