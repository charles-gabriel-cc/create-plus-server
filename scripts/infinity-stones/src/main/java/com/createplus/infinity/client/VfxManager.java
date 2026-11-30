package com.createplus.infinity.client;

import com.createplus.infinity.InfinityNetwork.VfxKind;
import com.createplus.infinity.InfinityNetwork.VfxPayload;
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
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class VfxManager {
    private static final class EffectInstance {
        final VfxKind kind;
        final Vec3 p1;
        final Vec3 p2;
        final float r, g, b;
        final float radius;
        final int maxAge;
        int age;

        EffectInstance(VfxPayload p) {
            this.kind = p.kind();
            this.p1 = new Vec3(p.x1(), p.y1(), p.z1());
            this.p2 = new Vec3(p.x2(), p.y2(), p.z2());
            this.r = ((p.colorRgb() >> 16) & 0xFF) / 255.0f;
            this.g = ((p.colorRgb() >> 8) & 0xFF) / 255.0f;
            this.b = (p.colorRgb() & 0xFF) / 255.0f;
            this.radius = p.radius();
            this.maxAge = Math.max(1, p.durationTicks());
            this.age = 0;
        }
    }

    private static final List<EffectInstance> ACTIVE = new ArrayList<>();

    private VfxManager() {
    }

    public static void spawn(VfxPayload payload) {
        ACTIVE.add(new EffectInstance(payload));
    }

    public static void tick() {
        Iterator<EffectInstance> it = ACTIVE.iterator();
        while (it.hasNext()) {
            EffectInstance fx = it.next();
            fx.age++;
            if (fx.age >= fx.maxAge) {
                it.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void renderAll(PoseStack poseStack, Camera camera, float partialTick) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        Vec3 cam = camera.getPosition();

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f mat = poseStack.last().pose();

        for (EffectInstance fx : ACTIVE) {
            float t = Math.min(1.0f, (fx.age + partialTick) / (float) fx.maxAge);
            switch (fx.kind) {
                case PORTAL -> renderSpacePortal(buf, mat, fx, t);
                case POWER_BEAM -> renderPowerBeam(buf, mat, fx, t);
                case SHOCKWAVE -> renderShockwave(buf, mat, fx, t);
                case TIME_DOME -> renderTimeClockDome(buf, mat, fx, t);
                case REALITY_WAVE -> renderRealityAetherShards(buf, mat, fx, t);
                case SOUL_TETHER -> renderSoulStream(buf, mat, fx, t);
                case MIND_WAVE -> renderMindMandala(buf, mat, fx, t);
                case SNAP_BLAST -> renderSnapSupernova(buf, mat, fx, t);
            }
        }

        MeshData mesh = buf.build();
        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        poseStack.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    /** SPACE STONE: Swirling dimensional rift with 3 counter-rotating rings + 8 jagged lightning fractures */
    private static void renderSpacePortal(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float open = t < 0.18f ? easeOutCubic(t / 0.18f) : (t > 0.76f ? 1.0f - (t - 0.76f) / 0.24f : 1.0f);
        float radius = fx.radius * open;
        if (radius <= 0.02f) {
            return;
        }
        Vec3 normal = fx.p2.lengthSqr() > 1e-4 ? fx.p2.normalize() : new Vec3(0, 0, 1);
        Vec3 upRef = Math.abs(normal.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = normal.cross(upRef).normalize();
        Vec3 up = right.cross(normal).normalize();

        // Swirling deep-blue to white-cyan vortex disc
        int segs = 28;
        float spin = t * 12.0f;
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / segs) + spin;
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / segs) + spin;
            Vec3 p0 = pointOnPlane(fx.p1, right, up, a0, radius * 0.90f);
            Vec3 p1 = pointOnPlane(fx.p1, right, up, a1, radius * 0.90f);
            Vec3 c0 = pointOnPlane(fx.p1, right, up, a0 + 0.5f, radius * 0.08f);
            Vec3 c1 = pointOnPlane(fx.p1, right, up, a1 + 0.5f, radius * 0.08f);
            quad(buf, mat, c0, c1, p1, p0, 0.85f, 0.97f, 1.0f, 0.62f * open, 0.08f, 0.35f, 1.0f, 0.32f * open);
        }

        // 3 concentric counter-rotating rings
        addOrientedRing(buf, mat, fx.p1, right, up, radius * 0.88f, radius * 1.08f, 32, spin * 1.5f, fx.r, fx.g, fx.b, 0.9f * open);
        addOrientedRing(buf, mat, fx.p1, right, up, radius * 0.62f, radius * 0.70f, 24, -spin * 2.3f, 0.7f, 0.95f, 1.0f, 0.8f * open);
        addOrientedRing(buf, mat, fx.p1, right, up, radius * 0.32f, radius * 0.37f, 18, spin * 3.1f, 1.0f, 1.0f, 1.0f, 0.7f * open);

        // 8 jagged dimensional rift fractures radiating from the rim
        for (int k = 0; k < 8; k++) {
            float angle = (float) (k * Math.PI * 0.25) + spin * 0.35f;
            float jitter = (float) Math.sin(t * 32.0f + k * 2.1f) * 0.14f;
            Vec3 base = pointOnPlane(fx.p1, right, up, angle, radius * 0.96f);
            Vec3 mid = pointOnPlane(fx.p1, right, up, angle + jitter, radius * 1.32f);
            Vec3 tip = pointOnPlane(fx.p1, right, up, angle - jitter * 0.7f, radius * 1.62f);
            Vec3 perp = pointOnPlane(Vec3.ZERO, right, up, angle + (float) (Math.PI * 0.5), 0.07f * open);
            quadFlat(buf, mat, base.subtract(perp), base.add(perp), mid.add(perp.scale(0.6)), mid.subtract(perp.scale(0.6)), 0.65f, 0.92f, 1.0f, 0.85f * open);
            quadFlat(buf, mat, mid.subtract(perp.scale(0.6)), mid.add(perp.scale(0.6)), tip, tip, 1.0f, 1.0f, 1.0f, 0.7f * open);
        }
    }

    /** POWER STONE: White-hot laser core wrapped in a spiraling double helix of purple plasma + racing shock rings */
    private static void renderPowerBeam(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float alpha = 1.0f - t * t;
        Vec3 dir = fx.p2.subtract(fx.p1);
        double len = dir.length();
        if (len < 0.05) {
            return;
        }
        Vec3 fwd = dir.scale(1.0 / len);
        Vec3 upRef = Math.abs(fwd.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        float pulse = 1.0f + 0.28f * (float) Math.sin(t * 34.0f);
        float outerR = fx.radius * pulse * (1.0f - t * 0.3f);
        float coreR = outerR * 0.44f;

        addBeamCylinder(buf, mat, fx.p1, fx.p2, right, up, outerR, 12, fx.r, fx.g, fx.b, 0.62f * alpha);
        addBeamCylinder(buf, mat, fx.p1, fx.p2, right, up, coreR, 8, 1.0f, 0.92f, 1.0f, 0.96f * alpha);

        // Double helix ribbons spiraling around the entire beam
        int steps = Math.max(12, Math.min(48, (int) (len * 1.5)));
        float helixR = outerR * 1.65f;
        for (int strand = 0; strand < 2; strand++) {
            float phase = strand * (float) Math.PI;
            for (int i = 0; i < steps; i++) {
                float f0 = i / (float) steps;
                float f1 = (i + 1) / (float) steps;
                float a0 = f0 * 14.0f - t * 22.0f + phase;
                float a1 = f1 * 14.0f - t * 22.0f + phase;
                Vec3 c0 = fx.p1.add(fwd.scale(len * f0));
                Vec3 c1 = fx.p1.add(fwd.scale(len * f1));
                Vec3 h0 = pointOnPlane(c0, right, up, a0, helixR);
                Vec3 h1 = pointOnPlane(c1, right, up, a1, helixR);
                Vec3 w0 = pointOnPlane(Vec3.ZERO, right, up, a0, 0.14f);
                Vec3 w1 = pointOnPlane(Vec3.ZERO, right, up, a1, 0.14f);
                quadFlat(buf, mat, h0.subtract(w0), h0.add(w0), h1.add(w1), h1.subtract(w1), 0.92f, 0.45f, 1.0f, 0.85f * alpha);
            }
        }

        // 5 shockwave rings racing down the beam
        for (int k = 0; k < 5; k++) {
            float prog = (t * 2.8f + k * 0.2f) % 1.0f;
            Vec3 pos = fx.p1.add(fwd.scale(len * prog));
            float ringR = outerR * (1.6f + 1.5f * prog);
            addOrientedRing(buf, mat, pos, right, up, ringR * 0.78f, ringR, 20, t * 10.0f, 0.9f, 0.4f, 1.0f, 0.8f * alpha);
        }
    }

    /** TIME STONE: Translucent emerald dome + giant mystic clock face with 12 hour ticks and 2 rotating clock hands */
    private static void renderTimeClockDome(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float open = t < 0.06f ? easeOutCubic(t / 0.06f) : (t > 0.9f ? (1.0f - t) / 0.1f : 1.0f);
        float radius = fx.radius * open;
        if (radius < 0.1f) {
            return;
        }
        float pulse = 0.85f + 0.15f * (float) Math.sin(t * 40.0f);

        // Translucent emerald dome shell
        int stacks = 7;
        int slices = 24;
        for (int s = 0; s < stacks; s++) {
            float phi0 = (float) (s * (Math.PI * 0.5) / stacks);
            float phi1 = (float) ((s + 1) * (Math.PI * 0.5) / stacks);
            float y0 = (float) Math.sin(phi0) * radius;
            float y1 = (float) Math.sin(phi1) * radius;
            float r0 = (float) Math.cos(phi0) * radius;
            float r1 = (float) Math.cos(phi1) * radius;
            for (int i = 0; i < slices; i++) {
                float a0 = (float) (i * 2.0 * Math.PI / slices);
                float a1 = (float) ((i + 1) * 2.0 * Math.PI / slices);
                Vec3 v00 = fx.p1.add(Math.cos(a0) * r0, y0, Math.sin(a0) * r0);
                Vec3 v01 = fx.p1.add(Math.cos(a1) * r0, y0, Math.sin(a1) * r0);
                Vec3 v11 = fx.p1.add(Math.cos(a1) * r1, y1, Math.sin(a1) * r1);
                Vec3 v10 = fx.p1.add(Math.cos(a0) * r1, y1, Math.sin(a0) * r1);
                quadFlat(buf, mat, v00, v01, v11, v10, fx.r, fx.g, fx.b, (s == 0 ? 0.22f : 0.09f) * open * pulse);
            }
        }

        Vec3 right = new Vec3(1, 0, 0);
        Vec3 fwd = new Vec3(0, 0, 1);
        Vec3 clockCenter = fx.p1.add(0, 0.18, 0);

        // Outer + inner clock rings
        addOrientedRing(buf, mat, clockCenter, right, fwd, radius * 0.94f, radius * 1.02f, 44, t * 8.0f, fx.r, fx.g, fx.b, 0.9f * open);
        addOrientedRing(buf, mat, clockCenter, right, fwd, radius * 0.72f, radius * 0.76f, 36, -t * 14.0f, 0.7f, 1.0f, 0.82f, 0.75f * open);

        // 12 clock hour-tick markers around the perimeter
        for (int h = 0; h < 12; h++) {
            float angle = (float) (h * Math.PI / 6.0);
            boolean major = (h % 3 == 0);
            float inner = radius * (major ? 0.76f : 0.84f);
            float outer = radius * 0.95f;
            float halfW = major ? 0.22f : 0.12f;
            Vec3 pIn = pointOnPlane(clockCenter, right, fwd, angle, inner);
            Vec3 pOut = pointOnPlane(clockCenter, right, fwd, angle, outer);
            Vec3 perp = pointOnPlane(Vec3.ZERO, right, fwd, angle + (float) (Math.PI * 0.5), halfW);
            quadFlat(buf, mat, pIn.subtract(perp), pIn.add(perp), pOut.add(perp), pOut.subtract(perp), 0.82f, 1.0f, 0.88f, 0.92f * open);
        }

        // 2 rotating clock hands (minute hand fast, hour hand slow)
        float minuteAngle = t * 28.0f;
        float hourAngle = t * 5.0f;
        drawClockHand(buf, mat, clockCenter.add(0, 0.04, 0), right, fwd, minuteAngle, radius * 0.86f, 0.16f, 0.85f, 1.0f, 0.92f, 0.95f * open);
        drawClockHand(buf, mat, clockCenter.add(0, 0.06, 0), right, fwd, hourAngle, radius * 0.54f, 0.24f, fx.r, fx.g, fx.b, 0.9f * open);
    }

    private static void drawClockHand(BufferBuilder buf, Matrix4f mat, Vec3 center, Vec3 right, Vec3 fwd, float angle, float length, float halfW, float r, float g, float b, float a) {
        Vec3 tip = pointOnPlane(center, right, fwd, angle, length);
        Vec3 perp = pointOnPlane(Vec3.ZERO, right, fwd, angle + (float) (Math.PI * 0.5), halfW);
        quadFlat(buf, mat, center.subtract(perp), center.add(perp), tip.add(perp.scale(0.25)), tip.subtract(perp.scale(0.25)), r, g, b, a);
    }

    /** REALITY STONE: 18 tumbling floating crimson Aether diamond shards spiraling out + 3 warped ruby rings */
    private static void renderRealityAetherShards(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float ease = easeOutCubic(t);
        float alpha = 1.0f - t;
        float r = fx.radius * ease;

        // 3 warped tilted crimson rings
        for (int k = 0; k < 3; k++) {
            float tilt = (k - 1) * 0.65f + t * 1.8f;
            Vec3 right = new Vec3(Math.cos(k * 1.05), Math.sin(tilt) * 0.55, Math.sin(k * 1.05)).normalize();
            Vec3 up = new Vec3(-right.z, Math.cos(tilt) * 0.5, right.x).normalize();
            addOrientedRing(buf, mat, fx.p1, right, up, Math.max(0.05f, r * 0.82f), r, 28, t * (7.0f + k * 2.5f), fx.r, fx.g, fx.b, 0.72f * alpha);
        }

        // 18 tumbling crimson diamond Aether shards floating outward
        for (int i = 0; i < 18; i++) {
            float ang = (float) (i * 2.0 * Math.PI / 18.0) + t * 2.4f;
            float dist = r * (0.45f + 0.55f * ((i % 3) / 2.0f));
            float yOff = (float) Math.sin(t * 8.0f + i * 1.3f) * 1.6f + 0.6f;
            Vec3 center = fx.p1.add(Math.cos(ang) * dist, yOff, Math.sin(ang) * dist);
            float size = 0.55f * (1.0f - t * 0.4f);
            Vec3 top = center.add(0, size * 1.5, 0);
            Vec3 bot = center.add(0, -size * 1.5, 0);
            Vec3 sideA = center.add(Math.cos(ang + t * 6.0f) * size, 0, Math.sin(ang + t * 6.0f) * size);
            Vec3 sideB = center.add(-Math.cos(ang + t * 6.0f) * size, 0, -Math.sin(ang + t * 6.0f) * size);
            quad(buf, mat, top, sideA, bot, sideB, 1.0f, 0.55f, 0.65f, 0.92f * alpha, fx.r, fx.g, fx.b, 0.78f * alpha);
        }
    }

    /** SOUL STONE: Wavy sinusoidal golden-amber soul stream + ascending ethereal soul pillar at source */
    private static void renderSoulStream(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float alpha = 1.0f - t * t;
        Vec3 dir = fx.p2.subtract(fx.p1);
        double len = dir.length();
        if (len < 0.05) {
            return;
        }
        Vec3 fwd = dir.scale(1.0 / len);
        Vec3 upRef = Math.abs(fwd.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = fwd.cross(upRef).normalize();
        Vec3 up = right.cross(fwd).normalize();

        // Wavy sinusoidal soul ribbon from enemy -> player
        int steps = 18;
        Vec3 prev = fx.p1;
        for (int i = 1; i <= steps; i++) {
            float f = i / (float) steps;
            float wave = (float) Math.sin(f * Math.PI) * 0.75f;
            float swirl = f * 9.0f - t * 14.0f;
            Vec3 curr = fx.p1.add(fwd.scale(len * f))
                .add(right.scale(Math.cos(swirl) * wave))
                .add(up.scale(Math.sin(swirl) * wave));
            Vec3 side = up.scale(0.18f * (1.0f - t * 0.3f));
            quadFlat(buf, mat, prev.subtract(side), prev.add(side), curr.add(side), curr.subtract(side), fx.r, fx.g, fx.b, 0.88f * alpha);
            Vec3 side2 = right.scale(0.10f);
            quadFlat(buf, mat, prev.subtract(side2), prev.add(side2), curr.add(side2), curr.subtract(side2), 1.0f, 0.96f, 0.78f, 0.95f * alpha);
            prev = curr;
        }

        // Ascending ethereal soul wisp pillar at the drained target
        float pillarH = 3.5f + t * 5.0f;
        addBeamCylinder(buf, mat, fx.p1, fx.p1.add(0, pillarH, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), 0.25f * (1.0f - t * 0.5f), 8, fx.r, fx.g, fx.b, 0.65f * alpha);
    }

    /** MIND STONE: 6-pointed hexagonal psionic mandala rings + hovering golden crown halo */
    private static void renderMindMandala(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float ease = easeOutCubic(t);
        float alpha = 1.0f - t;
        float r = fx.radius * ease;
        Vec3 right = new Vec3(1, 0, 0);
        Vec3 fwd = new Vec3(0, 0, 1);

        // Two counter-rotating hexagonal (6-sided) psychic rings creating a 12-pointed star mandala
        addOrientedRing(buf, mat, fx.p1, right, fwd, Math.max(0.05f, r * 0.84f), r, 6, t * 5.0f, fx.r, fx.g, fx.b, 0.9f * alpha);
        addOrientedRing(buf, mat, fx.p1.add(0, 0.15, 0), right, fwd, Math.max(0.05f, r * 0.84f), r, 6, -t * 5.0f + (float) (Math.PI / 6.0), 1.0f, 0.98f, 0.72f, 0.85f * alpha);

        // Hovering golden psionic crown rising above the caster
        addOrientedRing(buf, mat, fx.p1.add(0, 1.4 + t * 1.6, 0), right, fwd, 0.65f, 1.15f + t * 1.8f, 6, t * 9.0f, 1.0f, 0.95f, 0.55f, 0.85f * alpha);
    }

    /** SNAP: Supernova pillar + 6 colored orbital rings (one for each Stone!) exploding outward */
    private static void renderSnapSupernova(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float ease = easeOutCubic(t);
        float alpha = (1.0f - t) * (1.0f - t * 0.2f);
        float r = fx.radius * ease;
        Vec3 right = new Vec3(1, 0, 0);
        Vec3 fwd = new Vec3(0, 0, 1);

        // White-gold shockwave core
        addOrientedRing(buf, mat, fx.p1, right, fwd, Math.max(0.1f, r * 0.72f), r, 48, t * 5.0f, 1.0f, 0.96f, 0.82f, 0.95f * alpha);

        // 6 distinct tilted orbital rings — one in each Infinity Stone's color!
        StoneType[] stones = {StoneType.SPACE, StoneType.POWER, StoneType.TIME, StoneType.REALITY, StoneType.SOUL, StoneType.MIND};
        for (int i = 0; i < stones.length; i++) {
            StoneType st = stones[i];
            float tilt = (i - 2.5f) * 0.38f;
            float yaw = i * 0.52f + t * 2.2f;
            Vec3 rAxis = new Vec3(Math.cos(yaw), Math.sin(tilt) * 0.5, Math.sin(yaw)).normalize();
            Vec3 uAxis = new Vec3(-Math.sin(yaw), Math.cos(tilt) * 0.5, Math.cos(yaw)).normalize();
            float sr = r * (0.55f + i * 0.08f);
            addOrientedRing(buf, mat, fx.p1, rAxis, uAxis, Math.max(0.1f, sr * 0.86f), sr, 36, t * (4.0f + i), st.r, st.g, st.b, 0.85f * alpha);
        }

        // Towering golden-white supernova pillar
        float pillarR = (1.6f + 2.8f * ease) * (1.0f - t * 0.55f);
        addBeamCylinder(buf, mat, fx.p1.add(0, -2.0, 0), fx.p1.add(0, 56.0, 0), right, fwd, pillarR, 14, 1.0f, 0.88f, 0.45f, 0.58f * alpha);
        addBeamCylinder(buf, mat, fx.p1.add(0, -2.0, 0), fx.p1.add(0, 56.0, 0), right, fwd, pillarR * 0.42f, 10, 1.0f, 1.0f, 1.0f, 0.9f * alpha);
    }

    private static void renderShockwave(BufferBuilder buf, Matrix4f mat, EffectInstance fx, float t) {
        float ease = easeOutCubic(t);
        float alpha = (1.0f - t) * (1.0f - t * 0.4f);
        float r = fx.radius * ease;
        Vec3 right = new Vec3(1, 0, 0);
        Vec3 fwd = new Vec3(0, 0, 1);

        addOrientedRing(buf, mat, fx.p1, right, fwd, Math.max(0.05f, r * 0.72f), r, 36, t * 4.0f, fx.r, fx.g, fx.b, 0.85f * alpha);
        addOrientedRing(buf, mat, fx.p1.add(0, 0.15, 0), right, fwd, Math.max(0.05f, r * 0.88f), r * 0.96f, 36, -t * 5.0f, 1.0f, 0.98f, 1.0f, 0.7f * alpha);
        addVerticalRibbonRing(buf, mat, fx.p1, r * 0.95f, 1.4f * (1.0f - t * 0.5f), 32, fx.r, fx.g, fx.b, 0.48f * alpha);
    }

    private static void addOrientedRing(
        BufferBuilder buf, Matrix4f mat, Vec3 center, Vec3 right, Vec3 up,
        float innerR, float outerR, int segments, float angleOffset,
        float r, float g, float b, float a
    ) {
        if (a <= 0.005f || outerR <= innerR) {
            return;
        }
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / segments) + angleOffset;
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / segments) + angleOffset;
            Vec3 i0 = pointOnPlane(center, right, up, a0, innerR);
            Vec3 i1 = pointOnPlane(center, right, up, a1, innerR);
            Vec3 o1 = pointOnPlane(center, right, up, a1, outerR);
            Vec3 o0 = pointOnPlane(center, right, up, a0, outerR);
            quadFlat(buf, mat, i0, i1, o1, o0, r, g, b, a);
        }
    }

    private static void addVerticalRibbonRing(
        BufferBuilder buf, Matrix4f mat, Vec3 center, float radius, float height, int segments,
        float r, float g, float b, float a
    ) {
        if (a <= 0.005f || radius <= 0.05f) {
            return;
        }
        for (int i = 0; i < segments; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / segments);
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / segments);
            Vec3 b0 = center.add(Math.cos(a0) * radius, 0, Math.sin(a0) * radius);
            Vec3 b1 = center.add(Math.cos(a1) * radius, 0, Math.sin(a1) * radius);
            Vec3 t1 = b1.add(0, height, 0);
            Vec3 t0 = b0.add(0, height, 0);
            quad(buf, mat, b0, b1, t1, t0, r, g, b, a, r, g, b, 0.0f);
        }
    }

    private static void addBeamCylinder(
        BufferBuilder buf, Matrix4f mat, Vec3 start, Vec3 end, Vec3 right, Vec3 up,
        float radius, int sides, float r, float g, float b, float a
    ) {
        if (a <= 0.005f || radius <= 0.005f) {
            return;
        }
        for (int i = 0; i < sides; i++) {
            float a0 = (float) (i * 2.0 * Math.PI / sides);
            float a1 = (float) ((i + 1) * 2.0 * Math.PI / sides);
            Vec3 s0 = pointOnPlane(start, right, up, a0, radius);
            Vec3 s1 = pointOnPlane(start, right, up, a1, radius);
            Vec3 e1 = pointOnPlane(end, right, up, a1, radius);
            Vec3 e0 = pointOnPlane(end, right, up, a0, radius);
            quadFlat(buf, mat, s0, s1, e1, e0, r, g, b, a);
        }
    }

    private static Vec3 pointOnPlane(Vec3 center, Vec3 right, Vec3 up, float angle, float radius) {
        double c = Math.cos(angle) * radius;
        double s = Math.sin(angle) * radius;
        return new Vec3(
            center.x + right.x * c + up.x * s,
            center.y + right.y * c + up.y * s,
            center.z + right.z * c + up.z * s
        );
    }

    private static void quadFlat(BufferBuilder buf, Matrix4f mat, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, float r, float g, float b, float a) {
        quad(buf, mat, p0, p1, p2, p3, r, g, b, a, r, g, b, a);
    }

    private static void quad(
        BufferBuilder buf, Matrix4f mat, Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3,
        float r0, float g0, float b0, float a0,
        float r1, float g1, float b1, float a1
    ) {
        buf.addVertex(mat, (float) p0.x, (float) p0.y, (float) p0.z).setColor(r0, g0, b0, a0);
        buf.addVertex(mat, (float) p1.x, (float) p1.y, (float) p1.z).setColor(r0, g0, b0, a0);
        buf.addVertex(mat, (float) p2.x, (float) p2.y, (float) p2.z).setColor(r1, g1, b1, a1);
        buf.addVertex(mat, (float) p3.x, (float) p3.y, (float) p3.z).setColor(r1, g1, b1, a1);
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0f - Math.max(0.0f, Math.min(1.0f, t));
        return 1.0f - inv * inv * inv;
    }
}
