package com.createplus.mythsandlegendscompat.mixin;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.PlayerSpawnerAccessor;
import com.cobblemon.mod.common.api.spawning.SpawnCause;
import com.cobblemon.mod.common.api.spawning.SpawningZone;
import com.cobblemon.mod.common.api.spawning.detail.SpawnAction;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.api.spawning.position.AreaSpawnablePosition;
import com.cobblemon.mod.common.api.spawning.position.calculators.SpawnablePositionCalculator;
import com.cobblemon.mod.common.api.spawning.selection.SpawnSelectionData;
import com.cobblemon.mod.common.api.spawning.spawner.PlayerSpawner;
import com.cobblemon.mod.common.api.spawning.spawner.SpawningZoneInput;
import com.cobblemon.mod.common.config.CobblemonConfig;
import com.github.d0ctorleon.mythsandlegends.MythsAndLegends;
import com.github.d0ctorleon.mythsandlegends.commands.Commands;
import com.github.d0ctorleon.mythsandlegends.configs.ConfigVariables;
import com.github.d0ctorleon.mythsandlegends.utils.ForceSpawningUtils;
import com.github.d0ctorleon.mythsandlegends.utils.ItemCooldownStorage;
import com.github.d0ctorleon.mythsandlegends.utils.PlayerDataUtils;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compatibility bridge between Myths and Legends 1.9.0 (built for Cobblemon 1.7.x)
 * and Cobblemon 1.8.4, where SpawnBucket was replaced by String bucket names and
 * BestSpawnerConfig.getBuckets() was replaced by per-spawner Map<String, Float> buckets.
 */
@Mixin(value = ForceSpawningUtils.class, remap = false)
public abstract class ForceSpawningUtilsMixin {
    @Shadow
    private static void sendFeedback(CommandSourceStack source, ServerPlayer player, Component message) {
        throw new AssertionError();
    }

    @Shadow
    private static boolean isSpawnDetailForKeyItem(SpawnDetail detail, String keyItemPath) {
        throw new AssertionError();
    }

    @Shadow
    private static void consumeAdditionalItemsAfterForceSpawn(ServerPlayer player, SpawnDetail detail, int consumptionMode) {
        throw new AssertionError();
    }

    @Inject(method = "forceSpawnInternal", at = @At("HEAD"), cancellable = true)
    private static void createplus$forceSpawnInternalCobblemon18(
            Level world,
            ServerPlayer player,
            String keyItemPath,
            boolean consumeVoucher,
            boolean ignoreCooldown,
            CommandSourceStack source,
            ItemStack itemStack,
            CallbackInfoReturnable<InteractionResult> cir) {
        cir.setReturnValue(createplus$runForceSpawn(
                world, player, keyItemPath, consumeVoucher, ignoreCooldown, source, itemStack));
    }

    @Unique
    private static InteractionResult createplus$runForceSpawn(
            Level world,
            ServerPlayer player,
            String keyItemPath,
            boolean consumeVoucher,
            boolean ignoreCooldown,
            CommandSourceStack source,
            ItemStack itemStack) {
        ConfigVariables config = MythsAndLegends.getConfigManager().getConfig();
        ItemCooldownStorage cooldownStorage = MythsAndLegends.getItemCooldownStorage();

        if (!config.enable_force_spawning) {
            sendFeedback(source, player, Component.translatable("commands.mythsandlegends.forcespawn.error.disabled"));
            return InteractionResult.FAIL;
        }
        if (world.isClientSide) {
            return InteractionResult.FAIL;
        }

        UUID playerUuid = player.getUUID();
        Item heldItem = itemStack.getItem();
        ResourceLocation heldItemId = BuiltInRegistries.ITEM.getKey(heldItem);
        ResourceLocation expectedKeyId = ResourceLocation.fromNamespaceAndPath("mythsandlegends", keyItemPath);
        Item expectedKeyItem = BuiltInRegistries.ITEM.getOptional(expectedKeyId).orElse(null);
        if (expectedKeyItem == null) {
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.internal", "Invalid Key Item Path"));
            return InteractionResult.FAIL;
        }

        if (heldItem == Items.AIR) {
            heldItem = expectedKeyItem;
            heldItemId = expectedKeyId;
        } else if (!com.github.d0ctorleon.mythsandlegends.items.Items.KEY_ITEM_IDS.contains(heldItemId)) {
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.invalid_item", heldItemId.toString()));
            return InteractionResult.FAIL;
        }

        if (!PlayerDataUtils.getPlayerData(player).hasItem(expectedKeyItem)) {
            String itemName = expectedKeyItem.getDescription().getString();
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.missing_key_item", itemName));
            return InteractionResult.FAIL;
        }

        int cooldownSeconds = config.force_spawn_item_cooldown;
        int requiredVouchers = config.force_spawning_vouchers;
        if (!ignoreCooldown) {
            int remainingTicks = ItemCooldownStorage.calculateRemainingCooldownTicks(
                    cooldownStorage, playerUuid, heldItem, cooldownSeconds);
            if (remainingTicks > 0) {
                String formatted = Commands.formatTicksToTime(remainingTicks);
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.error.cooldown", formatted));
                return InteractionResult.FAIL;
            }
        }

        if (config.enable_vouchers && consumeVoucher) {
            if (!cooldownStorage.hasEnoughVouchers(playerUuid, heldItem, 1, requiredVouchers)) {
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.error.no_vouchers", requiredVouchers));
                return InteractionResult.FAIL;
            }
        }

        cooldownStorage.saveCooldownTimestamp(playerUuid, heldItem);
        if (cooldownSeconds > 0) {
            player.getCooldowns().addCooldown(heldItem, cooldownSeconds * 20);
        }

        MythsAndLegends.getLogger().debug(
                "Attempting force spawn for key item condition {} triggered by {}",
                keyItemPath, player.getName().getString());

        PlayerSpawner playerSpawner = ((PlayerSpawnerAccessor) player).getPlayerSpawner();
        if (playerSpawner == null) {
            MythsAndLegends.getLogger().error("No PlayerSpawner found for player {}", playerUuid);
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.internal", "No Spawner"));
            return InteractionResult.FAIL;
        }

        // Cobblemon 1.8.4: buckets are String keys in Map<String, Float> instead of SpawnBucket objects.
        String configuredBucket = null;
        String configuredPoolName = config.force_spawning_spawn_pool;
        if (configuredPoolName != null && !configuredPoolName.isEmpty()) {
            Map<String, Float> buckets = playerSpawner.getBuckets();
            if (buckets == null || buckets.isEmpty()) {
                buckets = Cobblemon.INSTANCE.getBestSpawner().getConfig().getWorldBuckets();
            }
            if (buckets != null) {
                for (String bucketName : buckets.keySet()) {
                    if (configuredPoolName.equalsIgnoreCase(bucketName)) {
                        configuredBucket = bucketName;
                        break;
                    }
                }
            }
        }
        if (configuredBucket == null) {
            MythsAndLegends.getLogger().warn(
                    "Configured force spawn pool '{}' not found. Falling back to normal bucket selection.",
                    configuredPoolName);
        }

        CobblemonConfig cobblemonConfig = Cobblemon.INSTANCE.getConfig();
        int width = config.force_spawn_check_width == -1
                ? cobblemonConfig.getSpawningZoneDiameter()
                : config.force_spawn_check_width;
        int height = config.force_spawn_check_height == -1
                ? cobblemonConfig.getSpawningZoneHeight()
                : config.force_spawn_check_height;

        if (width <= 0 || height <= 0) {
            MythsAndLegends.getLogger().warn(
                    "Invalid slice dimensions configured or defaulted: height={}, diameter={}. Aborting spawn.",
                    height, width);
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.invalid_dimensions"));
            return InteractionResult.FAIL;
        }

        int baseX = (int) Math.floor(player.getX() - (width / 2.0f));
        int baseY = (int) Math.floor(player.getY() - (height / 2.0f));
        int baseZ = (int) Math.floor(player.getZ() - (width / 2.0f));
        int minY = world.getMinBuildHeight();
        int maxY = Math.min(world.getMaxBuildHeight() - 1, player.level().getHeight()) - height;
        baseY = Math.max(minY, Math.min(baseY, maxY));

        SpawnCause spawnCause = new SpawnCause(playerSpawner, player);
        SpawningZoneInput zoneInput = new SpawningZoneInput(
                spawnCause, (ServerLevel) world, baseX, baseY, baseZ, width, height, width);
        MythsAndLegends.getLogger().debug("Calculated SpawningArea input for force spawn: {}", zoneInput);

        try {
            SpawningZone zone = playerSpawner.getGenerator().generate(playerSpawner, zoneInput);
            MythsAndLegends.getLogger().debug("Generated SpawningZone for force spawn: {}", zone);

            List<AreaSpawnablePosition> positions = playerSpawner.getResolver().resolve(
                    playerSpawner,
                    SpawnablePositionCalculator.Companion.getPrioritizedAreaCalculators(),
                    zone);
            if (positions.isEmpty()) {
                MythsAndLegends.getLogger().debug(
                        "No spawnable contexts found after resolving slice for area: {}", zoneInput);
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.error.no_context"));
                return InteractionResult.FAIL;
            }

            MythsAndLegends.getLogger().debug("Found {} spawnable contexts for force spawn.", positions.size());

            Random random = new Random();
            final int maxAttempts = 400;
            SpawnAction<?> selectedAction = null;
            SpawnDetail selectedDetail = null;

            for (int attempt = 0; attempt < maxAttempts && selectedAction == null; attempt++) {
                AreaSpawnablePosition position = positions.get(random.nextInt(positions.size()));
                position.getInfluences().clear();
                position.getInfluences().addAll(playerSpawner.copyInfluences());

                String bucket = configuredBucket != null
                        ? configuredBucket
                        : playerSpawner.chooseBucket(spawnCause, position.getInfluences());
                if (bucket == null) {
                    continue;
                }

                List<SpawnDetail> matchingSpawns = playerSpawner.getMatchingSpawns(bucket, position);
                if (matchingSpawns == null || matchingSpawns.isEmpty()) {
                    continue;
                }

                for (SpawnDetail detail : matchingSpawns) {
                    if (detail == null) {
                        continue;
                    }
                    if (configuredBucket != null) {
                        String detailBucket = detail.getBucket();
                        if (detailBucket == null || !detailBucket.equalsIgnoreCase(configuredBucket)) {
                            continue;
                        }
                    }
                    if (!isSpawnDetailForKeyItem(detail, keyItemPath)) {
                        continue;
                    }
                    MythsAndLegends.getLogger().debug(
                            "[ForceSpawn] Attempt {}: Found matching SpawnDetail '{}' for key item '{}'",
                            attempt + 1, detail.getId(), keyItemPath);
                    selectedAction = detail.choose(
                            position, detail.getBucket(), SpawnSelectionData.Companion.getEMPTY());
                    selectedDetail = detail;
                    break;
                }
            }

            if (selectedAction == null || selectedDetail == null) {
                MythsAndLegends.getLogger().debug(
                        "[ForceSpawn] No matching SpawnDetail found for keyItem='{}' after {} attempts.",
                        keyItemPath, maxAttempts);
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.error.no_match", keyItemPath));
                return InteractionResult.FAIL;
            }

            try {
                ForceSpawningUtils.executeSpawnAction(selectedAction);
            } catch (Exception ex) {
                MythsAndLegends.getLogger().error("Error executing spawn action for key item {}", keyItemPath, ex);
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.error.action_failed"));
                return InteractionResult.FAIL;
            }

            consumeAdditionalItemsAfterForceSpawn(player, selectedDetail, config.item_consumption_mode);
            String displayName = selectedDetail.getDisplayName();
            if (displayName != null) {
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.success_spawned", displayName));
            } else {
                MythsAndLegends.getLogger().warn(
                        "SpawnDetail {} provided a null display name. Using generic success message.",
                        selectedDetail.getId());
                sendFeedback(source, player, Component.translatable(
                        "commands.mythsandlegends.forcespawn.success"));
            }
            return InteractionResult.SUCCESS;
        } catch (IllegalStateException ex) {
            MythsAndLegends.getLogger().error("Failed to prospect area during force spawn: {}", zoneInput, ex);
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.invalid_area"));
            return InteractionResult.FAIL;
        } catch (Exception ex) {
            MythsAndLegends.getLogger().error("Unexpected error during force spawn process for key item {}", keyItemPath, ex);
            sendFeedback(source, player, Component.translatable(
                    "commands.mythsandlegends.forcespawn.error.internal", "Unexpected Error"));
            return InteractionResult.FAIL;
        }
    }
}
