package com.createplus.sablehomes;

import dev.architectury.event.CompoundEventResult;
import dev.ftb.mods.ftbessentials.api.TeleportDestination;
import dev.ftb.mods.ftbessentials.api.event.SavedTeleportEvent;
import dev.ftb.mods.ftbessentials.api.event.TeleportImmediateEvent;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.mixinterface.player_freezing.PlayerFreezeExtension;
import dev.ryanhcode.sable.network.packets.tcp.ClientboundFreezePlayerPacket;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.tracking_points.SubLevelTrackingPointSavedData;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(SableHomes.MOD_ID)
public final class SableHomes {
    public static final String MOD_ID = "createplus_sable_homes";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static final int PENDING_TTL_TICKS = 20 * 60;

    private record PendingTeleport(
        String key,
        ResourceKey<Level> dimension,
        UUID trackingPointId,
        TeleportDestination expectedDest,
        int createdTick
    ) {}

    private record WarmupAnchor(
        long when,
        Object teleportPos,
        UUID subLevelId,
        Vector3d localInitialPos
    ) {}

    private static volatile MinecraftServer currentServer;
    private static final Map<UUID, PendingTeleport> PENDING_TELEPORTS = new ConcurrentHashMap<>();
    private static final Map<UUID, WarmupAnchor> WARMUP_ANCHORS = new ConcurrentHashMap<>();

    private static volatile boolean warmupReflectionInit = false;
    private static Map<UUID, Object> ftbeWarmupsMap;
    private static Map<UUID, Object> ftbePendingAdditionsMap;
    private static Constructor<?> warmupCtor;
    private static Method warmupWhenMethod;
    private static Method warmupTeleporterMethod;
    private static Method warmupInitialPosMethod;
    private static Method warmupTeleportPosMethod;

    public SableHomes() {
        NeoForge.EVENT_BUS.addListener(SableHomes::onServerStarted);
        NeoForge.EVENT_BUS.addListener(SableHomes::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SableHomes::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SableHomes::onServerTickPost);

        SavedTeleportEvent.ADDED.register(new SavedTeleportEvent() {
            @Override
            public void onAdded(String name, TeleportDestination dest, ServerPlayer player, UUID owningPlayer) {
                handleAdded(name, player, owningPlayer);
            }

            @Override
            public void onDeleted(String name, TeleportDestination dest, UUID owningPlayer) {
                // Handled by DELETED listener below
            }
        });

        SavedTeleportEvent.DELETED.register(new SavedTeleportEvent() {
            @Override
            public void onAdded(String name, TeleportDestination dest, ServerPlayer player, UUID owningPlayer) {
                // Handled by ADDED listener above
            }

            @Override
            public void onDeleted(String name, TeleportDestination dest, UUID owningPlayer) {
                handleDeleted(name, owningPlayer);
            }
        });

        SavedTeleportEvent.PRE_TELEPORT.register(SableHomes::handlePreTeleport);
        TeleportImmediateEvent.TELEPORT.register(SableHomes::handleImmediateTeleport);
        LOGGER.info("Create+ Sable Homes initialized");
    }

    private static void onServerStarted(ServerStartedEvent event) {
        currentServer = event.getServer();
        PENDING_TELEPORTS.clear();
        WARMUP_ANCHORS.clear();
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        PENDING_TELEPORTS.clear();
        WARMUP_ANCHORS.clear();
        currentServer = null;
    }

    private static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        PENDING_TELEPORTS.remove(id);
        WARMUP_ANCHORS.remove(id);
    }

    private static void onServerTickPost(ServerTickEvent.Post event) {
        syncWarmupAnchors(event.getServer());
    }

    @SuppressWarnings("unchecked")
    private static boolean ensureWarmupReflection() {
        if (warmupReflectionInit) {
            return ftbeWarmupsMap != null && ftbePendingAdditionsMap != null && warmupCtor != null;
        }
        warmupReflectionInit = true;
        try {
            Class<?> teleporterClass = Class.forName("dev.ftb.mods.ftbessentials.util.WarmupCooldownTeleporter");
            Class<?> warmupClass = Class.forName("dev.ftb.mods.ftbessentials.util.WarmupCooldownTeleporter$Warmup");
            Class<?> teleportPosClass = Class.forName("dev.ftb.mods.ftbessentials.util.TeleportPos");

            Field warmupsField = teleporterClass.getDeclaredField("WARMUPS");
            warmupsField.setAccessible(true);
            Field pendingField = teleporterClass.getDeclaredField("pendingAdditions");
            pendingField.setAccessible(true);

            ftbeWarmupsMap = (Map<UUID, Object>) warmupsField.get(null);
            ftbePendingAdditionsMap = (Map<UUID, Object>) pendingField.get(null);

            warmupCtor = warmupClass.getDeclaredConstructor(long.class, teleporterClass, Vec3.class, teleportPosClass);
            warmupCtor.setAccessible(true);
            warmupWhenMethod = warmupClass.getDeclaredMethod("when");
            warmupWhenMethod.setAccessible(true);
            warmupTeleporterMethod = warmupClass.getDeclaredMethod("teleporter");
            warmupTeleporterMethod.setAccessible(true);
            warmupInitialPosMethod = warmupClass.getDeclaredMethod("initialPos");
            warmupInitialPosMethod.setAccessible(true);
            warmupTeleportPosMethod = warmupClass.getDeclaredMethod("teleportPos");
            warmupTeleportPosMethod.setAccessible(true);
            return true;
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not initialize FTB Essentials warmup reflection; Sable warmup compensation disabled", e);
            ftbeWarmupsMap = null;
            ftbePendingAdditionsMap = null;
            warmupCtor = null;
            return false;
        }
    }

    private static void syncWarmupAnchors(MinecraftServer server) {
        if (!ensureWarmupReflection()) {
            return;
        }
        if (ftbeWarmupsMap.isEmpty() && ftbePendingAdditionsMap.isEmpty()) {
            if (!WARMUP_ANCHORS.isEmpty()) {
                WARMUP_ANCHORS.clear();
            }
            return;
        }

        syncWarmupMap(server, ftbePendingAdditionsMap);
        syncWarmupMap(server, ftbeWarmupsMap);

        Iterator<UUID> it = WARMUP_ANCHORS.keySet().iterator();
        while (it.hasNext()) {
            UUID playerId = it.next();
            if (!ftbeWarmupsMap.containsKey(playerId) && !ftbePendingAdditionsMap.containsKey(playerId)) {
                it.remove();
            }
        }
    }

    private static void syncWarmupMap(MinecraftServer server, Map<UUID, Object> map) {
        if (map.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Object> entry : map.entrySet()) {
            UUID playerId = entry.getKey();
            Object warmup = entry.getValue();
            if (warmup == null) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null) {
                continue;
            }
            try {
                long when = (long) warmupWhenMethod.invoke(warmup);
                Object teleportPos = warmupTeleportPosMethod.invoke(warmup);
                WarmupAnchor anchor = WARMUP_ANCHORS.get(playerId);

                if (anchor == null || anchor.when() != when || anchor.teleportPos() != teleportPos) {
                    SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(player);
                    if (subLevel instanceof ServerSubLevel serverSubLevel) {
                        Vec3 initialPos = (Vec3) warmupInitialPosMethod.invoke(warmup);
                        Vector3d localInitial = serverSubLevel.logicalPose().transformPositionInverse(
                            JOMLConversion.toJOML(initialPos)
                        );
                        anchor = new WarmupAnchor(when, teleportPos, serverSubLevel.getUniqueId(), localInitial);
                    } else {
                        anchor = new WarmupAnchor(when, teleportPos, null, null);
                    }
                    WARMUP_ANCHORS.put(playerId, anchor);
                }

                if (anchor.subLevelId() == null || anchor.localInitialPos() == null) {
                    continue;
                }

                SubLevel subLevel = SubLevelContainer.getContainer(player.serverLevel()).getSubLevel(anchor.subLevelId());
                if (subLevel == null || subLevel.isRemoved()) {
                    continue;
                }

                Vector3d movedInitial = subLevel.logicalPose().transformPosition(new Vector3d(anchor.localInitialPos()));
                Vec3 updatedInitialPos = JOMLConversion.toMojang(movedInitial);
                Object teleporter = warmupTeleporterMethod.invoke(warmup);
                Object updatedWarmup = warmupCtor.newInstance(when, teleporter, updatedInitialPos, teleportPos);
                entry.setValue(updatedWarmup);
            } catch (ReflectiveOperationException ignored) {
                // Skip silently if FTB Essentials internals change
            }
        }
    }

    private static String makeKey(String name, UUID owningPlayer) {
        String normalized = name.toLowerCase(Locale.ROOT);
        return owningPlayer != null ? "home:" + owningPlayer + ":" + normalized : "warp:" + normalized;
    }

    private static void removeTrackingPoint(MinecraftServer server, SableHomesData.Entry entry) {
        if (server == null || entry == null) {
            return;
        }
        ServerLevel level = server.getLevel(entry.dimension());
        if (level != null) {
            SubLevelTrackingPointSavedData.getOrLoad(level).removeTrackingPoint(entry.trackingPointId());
        }
    }

    private static void handleAdded(String name, ServerPlayer player, UUID owningPlayer) {
        if (player == null || player.server == null) {
            return;
        }
        MinecraftServer server = player.server;
        String key = makeKey(name, owningPlayer);
        SableHomesData data = SableHomesData.get(server);

        // Always clean up any previous Sable tracking point for this home/warp name
        SableHomesData.Entry previous = data.remove(key);
        removeTrackingPoint(server, previous);

        SubLevel subLevel = Sable.HELPER.getTrackingSubLevel(player);
        if (!(subLevel instanceof ServerSubLevel serverSubLevel)) {
            return;
        }

        Vector3d localPos = serverSubLevel.logicalPose().transformPositionInverse(
            JOMLConversion.toJOML(player.position())
        );
        ServerLevel playerLevel = player.serverLevel();
        UUID trackingId = SubLevelTrackingPointSavedData.getOrLoad(playerLevel).generateTrackingPoint(
            JOMLConversion.toMojang(localPos),
            serverSubLevel
        );
        if (trackingId == null) {
            return;
        }

        data.put(key, new SableHomesData.Entry(playerLevel.dimension(), trackingId));
        String label = owningPlayer != null ? "Home vinculada" : "Warp vinculado";
        player.displayClientMessage(
            Component.literal("⚓ ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(label + " à construção do Sable ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal("(acompanha se ela se mover).").withStyle(ChatFormatting.DARK_GRAY)),
            false
        );
    }

    private static void handleDeleted(String name, UUID owningPlayer) {
        MinecraftServer server = currentServer;
        if (server == null) {
            return;
        }
        String key = makeKey(name, owningPlayer);
        SableHomesData.Entry removed = SableHomesData.get(server).remove(key);
        removeTrackingPoint(server, removed);
    }

    private static CompoundEventResult<TeleportDestination.Outcome> handlePreTeleport(
        String name,
        ServerPlayer player,
        TeleportDestination dest,
        UUID owningPlayer
    ) {
        if (player == null || player.server == null) {
            return CompoundEventResult.pass();
        }
        MinecraftServer server = player.server;
        String key = makeKey(name, owningPlayer);
        SableHomesData data = SableHomesData.get(server);
        SableHomesData.Entry entry = data.get(key);
        if (entry == null) {
            PENDING_TELEPORTS.remove(player.getUUID());
            return CompoundEventResult.pass();
        }

        ServerLevel targetLevel = server.getLevel(entry.dimension());
        if (targetLevel == null) {
            return CompoundEventResult.pass();
        }

        SubLevelTrackingPointSavedData.TakenLoginPoint point =
            SubLevelTrackingPointSavedData.getOrLoad(targetLevel).take(entry.trackingPointId(), false);
        if (point == null) {
            data.remove(key);
            PENDING_TELEPORTS.remove(player.getUUID());
            return CompoundEventResult.pass();
        }

        Vector3dc worldPos = point.position();
        BlockPos blockPos = BlockPos.containing(worldPos.x(), worldPos.y(), worldPos.z());
        TeleportDestination updated = new TeleportDestination(
            entry.dimension(),
            blockPos,
            dest.yRot(),
            dest.xRot(),
            dest.playerId()
        );
        PENDING_TELEPORTS.put(
            player.getUUID(),
            new PendingTeleport(key, entry.dimension(), entry.trackingPointId(), updated, server.getTickCount())
        );
        return CompoundEventResult.interruptTrue(dest.success(updated));
    }

    private static CompoundEventResult<TeleportDestination.Outcome> handleImmediateTeleport(
        ServerPlayer player,
        TeleportDestination dest
    ) {
        if (player == null || player.server == null) {
            return CompoundEventResult.pass();
        }
        PendingTeleport pending = PENDING_TELEPORTS.get(player.getUUID());
        if (pending == null) {
            return CompoundEventResult.pass();
        }
        MinecraftServer server = player.server;
        if (server.getTickCount() - pending.createdTick() > PENDING_TTL_TICKS) {
            PENDING_TELEPORTS.remove(player.getUUID(), pending);
            return CompoundEventResult.pass();
        }
        if (!pending.expectedDest().equals(dest)) {
            return CompoundEventResult.pass();
        }
        PENDING_TELEPORTS.remove(player.getUUID(), pending);

        ServerLevel targetLevel = server.getLevel(pending.dimension());
        if (targetLevel == null) {
            return CompoundEventResult.pass();
        }

        SubLevelTrackingPointSavedData.TakenLoginPoint point =
            SubLevelTrackingPointSavedData.getOrLoad(targetLevel).take(pending.trackingPointId(), false);
        if (point == null) {
            SableHomesData.get(server).remove(pending.key());
            return CompoundEventResult.pass();
        }

        Vector3dc worldPos = point.position();
        double x = worldPos.x();
        double y = worldPos.y();
        double z = worldPos.z();
        BlockPos blockPos = BlockPos.containing(x, y, z);
        TeleportDestination finalDest = new TeleportDestination(
            pending.dimension(),
            blockPos,
            dest.yRot(),
            dest.xRot(),
            dest.playerId()
        );

        float yRot = dest.yRot().orElse(player.getYRot());
        float xRot = dest.xRot().orElse(player.getXRot());
        UUID subLevelId = point.subLevelId();
        Vector3d localAnchor = point.localAnchor();

        server.tell(new TickTask(server.getTickCount(), () -> {
            if (player.hasDisconnected()) {
                return;
            }
            if (!player.serverLevel().dimension().equals(pending.dimension())) {
                return;
            }
            player.teleportTo(targetLevel, x, y + 0.05, z, yRot, xRot);
            player.setDeltaMovement(Vec3.ZERO);
            if (subLevelId != null && localAnchor != null) {
                if (player instanceof PlayerFreezeExtension freezeExt) {
                    freezeExt.sable$freezeTo(subLevelId, localAnchor);
                }
                player.connection.send(
                    new ClientboundCustomPayloadPacket(new ClientboundFreezePlayerPacket(subLevelId, localAnchor))
                );
            }
        }));

        return CompoundEventResult.interruptTrue(dest.success(finalDest));
    }
}
