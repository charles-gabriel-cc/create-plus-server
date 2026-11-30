package com.createplus.infinity.client;

import com.createplus.infinity.GauntletSockets;
import com.createplus.infinity.InfinityGauntletItem;
import com.createplus.infinity.InfinityNetwork.RelicWheelPayload;
import com.createplus.infinity.StoneAbility;
import com.createplus.infinity.StoneType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

final class RelicWheelScreen extends Screen {
    private static final double TURN = Math.PI * 2.0;
    private static final String[] GEM_LABELS = {"Espaço", "Poder", "Tempo", "Realidade", "Alma", "Mente", "Estalo"};

    private final InteractionHand hand;
    private final ResourceLocation itemId;
    private final boolean gauntlet;
    private StoneType stone;
    private List<StoneType> gems;

    RelicWheelScreen(InteractionHand hand, ItemStack stack) {
        super(Component.literal("Roda das Joias"));
        this.hand = hand;
        this.itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        this.gauntlet = stack.getItem() instanceof InfinityGauntletItem;
        this.stone = gauntlet ? null : StoneAbility.forItem(stack);
        this.gems = gauntlet ? GauntletSockets.available(GauntletSockets.installedMask(stack)) : List.of();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !minecraft.player.isAlive()
            || !BuiltInRegistries.ITEM.getKey(minecraft.player.getItemInHand(hand).getItem()).equals(itemId)) {
            onClose();
            return;
        }
        if (gauntlet) {
            gems = GauntletSockets.available(GauntletSockets.installedMask(minecraft.player.getItemInHand(hand)));
            if (stone != null && !gems.contains(stone)) {
                stone = null;
            }
        }
    }

    private int centerX() {
        return width / 2;
    }

    private int centerY() {
        return height / 2 - 6;
    }

    private int radius() {
        return Math.max(38, Math.min(106, (Math.min(width, height) - 66) / 2));
    }

    private int innerRadius() {
        return (int) (radius() * 0.35);
    }

    private int choices() {
        return stone == null ? gems.size() : StoneAbility.forStone(stone).size() + (canRemove() ? 1 : 0);
    }

    private boolean canRemove() {
        return gauntlet && stone != null && stone != StoneType.SNAP;
    }

    private int at(double mouseX, double mouseY) {
        double dx = mouseX - centerX();
        double dy = mouseY - centerY();
        double distance = Math.hypot(dx, dy);
        if (choices() == 0 || distance < innerRadius() || distance > radius()) {
            return -1;
        }
        double angle = Math.atan2(dy, dx) + Math.PI * 0.5 + Math.PI / choices();
        return (int) Math.floor(((angle + TURN) % TURN) / TURN * choices());
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int index = at(x, y);
            if (index >= 0) {
                choose(index);
                return true;
            }
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && gauntlet && stone != null) {
            stone = null;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        int index = keyCode - GLFW.GLFW_KEY_1;
        if (index >= 0 && index < choices()) {
            choose(index);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && gauntlet && stone != null) {
            stone = null;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void choose(int index) {
        if (stone == null) {
            stone = gems.get(index);
            return;
        }
        List<StoneAbility> abilities = StoneAbility.forStone(stone);
        String action = index < abilities.size() ? abilities.get(index).name() : RelicWheelPayload.REMOVE;
        PacketDistributor.sendToServer(new RelicWheelPayload(hand, itemId, stone.ordinal(), action));
        onClose();
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fill(0, 0, width, height, 0x9D070A11);
        int cx = centerX();
        int cy = centerY();
        int outer = radius();
        int inner = innerRadius();
        if (choices() == 0) {
            gui.drawCenteredString(font, "Manopla vazia", cx, cy - 18, 0xFFF6F2E6);
            gui.drawCenteredString(font, "Segure uma joia na outra mão.", cx, cy + 1, 0xFFE8EDF3);
            gui.drawCenteredString(font, "Use Shift + clique direito para encaixar.", cx, cy + 15, 0xFFE8EDF3);
            return;
        }
        int selected = at(mouseX, mouseY);
        double span = TURN / choices();
        List<StoneAbility> abilities = stone == null ? List.of() : StoneAbility.forStone(stone);
        gui.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f transform = gui.pose().last().pose();
        BufferBuilder mesh = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        ring(mesh, transform, cx, cy, 0, inner, 0.0, TURN, 0xF0121720);
        for (int i = 0; i < choices(); i++) {
            double angle = -Math.PI / 2.0 + span * i;
            double gap = choices() > 1 ? 0.022 : 0.0;
            int color = (stone == null ? gems.get(i) : stone).colorRgb;
            int tint = (i == selected ? 0xC0000000 : 0x43000000) | color;
            ring(mesh, transform, cx, cy, inner + 1, outer, angle - span / 2 + gap, angle + span / 2 - gap, 0xF0131924);
            ring(mesh, transform, cx, cy, inner + 1, outer, angle - span / 2 + gap, angle + span / 2 - gap, tint);
            ring(mesh, transform, cx, cy, outer - 2, outer, angle - span / 2 + gap, angle + span / 2 - gap, 0xFF000000 | color);
        }
        BufferUploader.drawWithShader(mesh.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        for (int i = 0; i < choices(); i++) {
            double middle = -Math.PI / 2.0 + span * i;
            double labelRadius = inner + (outer - inner) * 0.58;
            int x = (int) Math.round(cx + Math.cos(middle) * labelRadius);
            int y = (int) Math.round(cy + Math.sin(middle) * labelRadius);
            String label = stone == null ? GEM_LABELS[gems.get(i).ordinal()]
                : i < abilities.size() ? abilities.get(i).label : "Retirar";
            int maxWidth = Math.max(40, outer - inner + 14);
            gui.drawCenteredString(font, font.plainSubstrByWidth(label, maxWidth), x, y - 4, 0xFFF8F9FB);
        }

        gui.drawCenteredString(font, stone == null ? "Escolha a joia" : stone.displayName,
            cx, Math.max(7, cy - outer - 17), 0xFFF6F2E6);
        if (selected >= 0 && stone != null) {
            String description = selected < abilities.size() ? abilities.get(selected).description
                : "Retira a joia da manopla e devolve ao inventário.";
            int y = cy + outer + 7;
            for (var line : font.split(Component.literal(description), Math.max(90, width - 32))) {
                gui.drawCenteredString(font, line, cx, y, 0xFFE8EDF3);
                y += font.lineHeight;
            }
        } else {
            String hint = gauntlet && stone != null ? "Clique para selecionar · Botão direito volta" : "Clique para selecionar";
            gui.drawCenteredString(font, hint, cx, cy + outer + 8, 0xFFE8EDF3);
        }
    }

    private static void ring(BufferBuilder mesh, Matrix4f transform, float x, float y, int inner, int outer,
                             double start, double end, int color) {
        int steps = Math.max(1, (int) Math.ceil((end - start) * 16));
        for (int i = 0; i < steps; i++) {
            double a = start + (end - start) * i / steps;
            double b = start + (end - start) * (i + 1) / steps;
            vertex(mesh, transform, x, y, inner, a, color);
            vertex(mesh, transform, x, y, outer, a, color);
            vertex(mesh, transform, x, y, outer, b, color);
            vertex(mesh, transform, x, y, inner, a, color);
            vertex(mesh, transform, x, y, outer, b, color);
            vertex(mesh, transform, x, y, inner, b, color);
        }
    }

    private static void vertex(BufferBuilder mesh, Matrix4f transform, float x, float y, int radius, double angle, int color) {
        mesh.addVertex(transform, x + (float) Math.cos(angle) * radius, y + (float) Math.sin(angle) * radius, 0)
            .setColor(color);
    }
}
