package com.createplus.infinity;

import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class InfinityNetwork {
    private static Consumer<VfxPayload> clientVfxHandler = payload -> {};

    private InfinityNetwork() {
    }

    public static void setClientVfxHandler(Consumer<VfxPayload> handler) {
        clientVfxHandler = handler;
    }

    public enum VfxKind {
        PORTAL,
        POWER_BEAM,
        SHOCKWAVE,
        TIME_DOME,
        REALITY_WAVE,
        SOUL_TETHER,
        MIND_WAVE,
        SNAP_BLAST
    }

    public record VfxPayload(
        int kindOrdinal,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        int colorRgb,
        float radius,
        int durationTicks,
        float shakeIntensity,
        float flashAlpha,
        boolean triggerHandCast
    ) implements CustomPacketPayload {
        public static final Type<VfxPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, "vfx")
        );

        public static final StreamCodec<ByteBuf, VfxPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public VfxPayload decode(ByteBuf buf) {
                return new VfxPayload(
                    buf.readInt(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readInt(),
                    buf.readFloat(),
                    buf.readInt(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readBoolean()
                );
            }

            @Override
            public void encode(ByteBuf buf, VfxPayload p) {
                buf.writeInt(p.kindOrdinal);
                buf.writeDouble(p.x1); buf.writeDouble(p.y1); buf.writeDouble(p.z1);
                buf.writeDouble(p.x2); buf.writeDouble(p.y2); buf.writeDouble(p.z2);
                buf.writeInt(p.colorRgb);
                buf.writeFloat(p.radius);
                buf.writeInt(p.durationTicks);
                buf.writeFloat(p.shakeIntensity);
                buf.writeFloat(p.flashAlpha);
                buf.writeBoolean(p.triggerHandCast);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        public VfxKind kind() {
            VfxKind[] values = VfxKind.values();
            return values[Math.floorMod(kindOrdinal, values.length)];
        }
    }

    public record CycleGauntletPayload(int delta) implements CustomPacketPayload {
        public static final Type<CycleGauntletPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(InfinityMod.MOD_ID, "cycle_gauntlet")
        );

        public static final StreamCodec<ByteBuf, CycleGauntletPayload> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public CycleGauntletPayload decode(ByteBuf buf) {
                return new CycleGauntletPayload(buf.readInt());
            }

            @Override
            public void encode(ByteBuf buf, CycleGauntletPayload p) {
                buf.writeInt(p.delta);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(VfxPayload.TYPE, VfxPayload.STREAM_CODEC, (payload, ctx) ->
            ctx.enqueueWork(() -> clientVfxHandler.accept(payload))
        );
        registrar.playToServer(CycleGauntletPayload.TYPE, CycleGauntletPayload.STREAM_CODEC, (payload, ctx) ->
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer player)) {
                    return;
                }
                ItemStack stack = player.getItemInHand(InteractionHand.MAIN_HAND);
                if (!(stack.getItem() instanceof InfinityGauntletItem)) {
                    stack = player.getItemInHand(InteractionHand.OFF_HAND);
                }
                if (!(stack.getItem() instanceof InfinityGauntletItem gauntletItem)) {
                    return;
                }
                int dir = payload.delta() >= 0 ? 1 : -1;
                StoneType active = InfinityGauntletItem.cycleStone(stack, dir);
                gauntletItem.playGauntletAnim(player, stack, "switch_stone");
                player.displayClientMessage(
                    Component.literal("✦ ").withStyle(Style.EMPTY.withColor(active.colorRgb))
                        .append(Component.literal(active.displayName).withStyle(Style.EMPTY.withColor(active.colorRgb).withBold(true))),
                    true
                );
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.15f + active.ordinal() * 0.1f);
            })
        );
    }

    public static void broadcastVfx(
        ServerLevel level,
        ServerPlayer caster,
        VfxKind kind,
        double x1, double y1, double z1,
        double x2, double y2, double z2,
        int colorRgb,
        float radius,
        int durationTicks,
        float shakeIntensity,
        float flashAlpha
    ) {
        VfxPayload forCaster = new VfxPayload(
            kind.ordinal(), x1, y1, z1, x2, y2, z2, colorRgb, radius, durationTicks, shakeIntensity, flashAlpha, true
        );
        VfxPayload forOthers = new VfxPayload(
            kind.ordinal(), x1, y1, z1, x2, y2, z2, colorRgb, radius, durationTicks, shakeIntensity * 0.45f, flashAlpha * 0.35f, false
        );
        if (caster != null) {
            PacketDistributor.sendToPlayer(caster, forCaster);
            PacketDistributor.sendToPlayersNear(level, caster, x1, y1, z1, 96.0, forOthers);
        } else {
            PacketDistributor.sendToPlayersNear(level, null, x1, y1, z1, 96.0, forOthers);
        }
    }
}
