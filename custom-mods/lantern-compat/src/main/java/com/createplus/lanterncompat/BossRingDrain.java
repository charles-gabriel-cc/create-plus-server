package com.createplus.lanterncompat;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.vidarrcrib.createlanterns.ring.RingState;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BossRingDrain {
    public static final double BOSS_DRAIN_RADIUS = 36.0;
    private static final double BOSS_DRAIN_RADIUS_SQR = BOSS_DRAIN_RADIUS * BOSS_DRAIN_RADIUS;
    private static final int SCAN_INTERVAL_TICKS = 4;
    private static final long WARNING_COOLDOWN_TICKS = 100L;

    private static final Logger LOGGER = LoggerFactory.getLogger(BossRingDrain.class);
    private static final Gson GSON = new Gson();
    private static final ResourceLocation BOSS_IDS_RESOURCE =
        ResourceLocation.fromNamespaceAndPath("boss_checklist", "server_bosses_ids.json");
    private static final Component DRAIN_WARNING =
        Component.literal("A presença do chefe drenou toda a energia do seu anel!")
            .withStyle(ChatFormatting.RED);

    private static final Map<UUID, PlayerState> STATES = new HashMap<>();
    private static volatile ResourceManager cachedResourceManager;
    private static volatile Set<EntityType<?>> cachedBossTypes = Set.of();

    private BossRingDrain() {
    }

    public static void onTickAfterSnapshot(ServerPlayer player, RingState ring) {
        if (ring == null
                || !ring.isWorn()
                || !player.isAlive()
                || player.isSpectator()
                || player.hasInfiniteMaterials()) {
            resetTransientState(player.getUUID());
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        Set<EntityType<?>> bosses = bossTypes(server);
        if (bosses.isEmpty()) {
            resetTransientState(player.getUUID());
            return;
        }

        long gameTime = player.level().getGameTime();
        ResourceKey<Level> dimension = player.level().dimension();
        PlayerState state = STATES.computeIfAbsent(player.getUUID(), id -> new PlayerState());

        if (state.lastDimension != dimension
                || ((gameTime + (player.getId() & 3)) % SCAN_INTERVAL_TICKS) == 0
                || Math.abs(gameTime - state.lastScanAt) >= SCAN_INTERVAL_TICKS) {
            state.nearBoss = scanNearBoss(player, bosses);
            state.lastDimension = dimension;
            state.lastScanAt = gameTime;
        }

        if (!state.nearBoss) {
            state.drainingThisTick = false;
            state.wasDraining = false;
            return;
        }

        float before = ring.energy();
        if (before > 0.0f) {
            ring.setEnergy(0.0f);
        }

        state.drainingThisTick = true;

        if (!state.wasDraining && before > 0.0f && gameTime - state.lastWarnedAt >= WARNING_COOLDOWN_TICKS) {
            player.displayClientMessage(DRAIN_WARNING, true);
            state.lastWarnedAt = gameTime;
        }
        state.wasDraining = true;
    }

    public static void onTickBeforeWarnings(ServerPlayer player, RingState ring) {
        PlayerState state = STATES.get(player.getUUID());
        if (state != null
                && state.drainingThisTick
                && ring != null
                && ring.energy() > 0.0f) {
            ring.setEnergy(0.0f);
        }
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    private static void resetTransientState(UUID playerId) {
        PlayerState state = STATES.get(playerId);
        if (state != null) {
            state.drainingThisTick = false;
            state.wasDraining = false;
        }
    }

    private static boolean scanNearBoss(ServerPlayer player, Set<EntityType<?>> bosses) {
        return !player.level()
            .getEntities(
                player,
                player.getBoundingBox().inflate(BOSS_DRAIN_RADIUS),
                entity -> isBossWithinRadius(player, entity, bosses))
            .isEmpty();
    }

    private static boolean isBossWithinRadius(ServerPlayer player, Entity entity, Set<EntityType<?>> bosses) {
        Entity target = entity instanceof PartEntity<?> part ? part.getParent() : entity;
        if (!(target instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()) {
            return false;
        }
        if (!bosses.contains(living.getType())) {
            return false;
        }
        return player.distanceToSqr(entity) <= BOSS_DRAIN_RADIUS_SQR
            || player.distanceToSqr(target) <= BOSS_DRAIN_RADIUS_SQR;
    }

    private static Set<EntityType<?>> bossTypes(MinecraftServer server) {
        ResourceManager manager = server.getResourceManager();
        if (cachedResourceManager == manager) {
            return cachedBossTypes;
        }
        synchronized (BossRingDrain.class) {
            if (cachedResourceManager == manager) {
                return cachedBossTypes;
            }
            Set<EntityType<?>> loaded = loadBossTypes(manager);
            cachedBossTypes = loaded;
            cachedResourceManager = manager;
            LOGGER.info("Loaded {} installed Boss Checklist entity types for proximity ring drain", loaded.size());
            return loaded;
        }
    }

    private static Set<EntityType<?>> loadBossTypes(ResourceManager manager) {
        Set<String> rawIds = new HashSet<>();
        try {
            for (Resource resource : manager.getResourceStack(BOSS_IDS_RESOURCE)) {
                try (BufferedReader reader = resource.openAsReader()) {
                    parseBossIdArray(GSON.fromJson(reader, JsonElement.class), rawIds);
                } catch (Exception e) {
                    LOGGER.warn("Failed reading Boss Checklist resource from {}", resource.sourcePackId(), e);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed querying Boss Checklist boss IDs from ResourceManager", e);
        }

        Path overrideDir = FMLPaths.CONFIGDIR.get().resolve("boss_checklist").resolve("override");
        readStringArrayFile(overrideDir.resolve("server_bosses_ids.json"), rawIds);

        Set<String> blacklist = new HashSet<>();
        readStringArrayFile(overrideDir.resolve("blacklist.json"), blacklist);
        rawIds.removeAll(blacklist);

        Set<EntityType<?>> resolved = Collections.newSetFromMap(new IdentityHashMap<>());
        for (String id : rawIds) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(rl).ifPresent(resolved::add);
            }
        }
        return resolved;
    }

    private static void readStringArrayFile(Path path, Set<String> out) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            parseBossIdArray(GSON.fromJson(reader, JsonElement.class), out);
        } catch (Exception e) {
            LOGGER.warn("Failed reading Boss Checklist override file {}", path, e);
        }
    }

    private static void parseBossIdArray(JsonElement element, Set<String> out) {
        if (element == null || !element.isJsonArray()) {
            return;
        }
        for (JsonElement entry : element.getAsJsonArray()) {
            String raw = null;
            if (entry.isJsonObject()) {
                JsonObject obj = entry.getAsJsonObject();
                if (obj.has("id") && !obj.get("id").isJsonNull()) {
                    raw = obj.get("id").getAsString();
                }
            } else if (entry.isJsonPrimitive()) {
                raw = entry.getAsString();
            }
            if (raw != null) {
                String trimmed = raw.trim();
                if (!trimmed.isEmpty()) {
                    out.add(trimmed);
                }
            }
        }
    }

    private static final class PlayerState {
        boolean nearBoss;
        long lastScanAt = Long.MIN_VALUE;
        ResourceKey<Level> lastDimension;
        boolean wasDraining;
        boolean drainingThisTick;
        long lastWarnedAt = Long.MIN_VALUE;
    }
}
