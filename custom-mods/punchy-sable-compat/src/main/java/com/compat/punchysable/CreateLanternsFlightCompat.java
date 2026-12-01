package com.compat.punchysable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

public final class CreateLanternsFlightCompat {
    private static final float FLIGHT_HANDS_THRESHOLD = 0.5f;
    private static final ResourceLocation THAUMOMETER_ID =
            ResourceLocation.fromNamespaceAndPath("thaumaturge", "thaumometer");

    private static volatile boolean flightInitialized = false;
    private static Method soarAmountMethod = null;

    private static volatile boolean wandClassInitialized = false;
    private static Class<?> itemWandClass = null;

    private static volatile boolean cobblemonInitialized = false;
    private static Object recallTrackerInstance = null;
    private static Method isRecallingMethod = null;
    private static Class<?> pokeBallItemClass = null;
    private static Class<?> pokedexItemClass = null;

    private CreateLanternsFlightCompat() {
    }

    public static boolean isFlightHandsActive(Player player) {
        if (!(player instanceof LocalPlayer localPlayer)) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        float partialTick = mc.getTimer().getGameTimeDeltaPartialTick(true);
        return isFlightHandsActive(localPlayer, partialTick);
    }

    public static boolean isFlightHandsActive(LocalPlayer player, float partialTick) {
        if (player == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCameraEntity() != player || player.isInvisible() || player.isScoping()) {
            return false;
        }
        Method method = getSoarAmountMethod();
        if (method == null) {
            return false;
        }
        try {
            Object result = method.invoke(null, player, partialTick);
            return result instanceof Float f && f >= FLIGHT_HANDS_THRESHOLD;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isCobblemonRecalling(Player player) {
        if (player == null) {
            return false;
        }
        initCobblemon();
        if (recallTrackerInstance == null || isRecallingMethod == null) {
            return false;
        }
        try {
            Object result = isRecallingMethod.invoke(recallTrackerInstance, player.getUUID());
            return Boolean.TRUE.equals(result);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isCobblemonPokedexUsing(Player player) {
        if (player == null || !player.isUsingItem()) {
            return false;
        }
        initCobblemon();
        ItemStack useStack = player.getUseItem();
        return pokedexItemClass != null
                && useStack != null
                && !useStack.isEmpty()
                && pokedexItemClass.isInstance(useStack.getItem());
    }

    public static boolean isCustomRenderedItem(ItemStack stack) {
        return isThaumometer(stack) || isThaumaturgeWand(stack) || isCobblemonPokeBall(stack);
    }

    public static boolean isCustomRenderedHand(Player player, InteractionHand hand) {
        if (player == null || hand == null) {
            return false;
        }
        if (hand == InteractionHand.MAIN_HAND && isCobblemonRecalling(player)) {
            return true;
        }
        if (isCobblemonPokedexUsing(player)) {
            return true;
        }
        if (isCustomRenderedItem(player.getItemInHand(hand))) {
            return true;
        }
        // Thaumometer renders two-handed when held in main hand with an empty offhand.
        return hand == InteractionHand.OFF_HAND
                && player.getOffhandItem().isEmpty()
                && isThaumometer(player.getMainHandItem());
    }

    public static boolean shouldSkipPunchyFirstPerson(Player player) {
        if (player == null) {
            return false;
        }
        if (isCobblemonRecalling(player) || isCobblemonPokedexUsing(player)) {
            return true;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (isCustomRenderedItem(main) && off.isEmpty()) {
            return true;
        }
        return isCustomRenderedItem(off) && main.isEmpty();
    }

    private static boolean isThaumometer(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return THAUMOMETER_ID.equals(id);
    }

    private static boolean isThaumaturgeWand(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Class<?> wandClass = getItemWandClass();
        return wandClass != null && wandClass.isInstance(stack.getItem());
    }

    private static boolean isCobblemonPokeBall(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        initCobblemon();
        return pokeBallItemClass != null && pokeBallItemClass.isInstance(stack.getItem());
    }

    private static void initCobblemon() {
        if (!cobblemonInitialized) {
            synchronized (CreateLanternsFlightCompat.class) {
                if (!cobblemonInitialized) {
                    try {
                        Class<?> trackerClass = Class.forName(
                                "com.cobblemon.mod.common.client.render.player.RecallArmAnimationTracker");
                        Field instanceField = trackerClass.getField("INSTANCE");
                        recallTrackerInstance = instanceField.get(null);
                        isRecallingMethod = trackerClass.getMethod("isRecalling", UUID.class);
                    } catch (Throwable ignored) {
                        recallTrackerInstance = null;
                        isRecallingMethod = null;
                    }
                    try {
                        pokeBallItemClass = Class.forName("com.cobblemon.mod.common.item.PokeBallItem");
                    } catch (Throwable ignored) {
                        pokeBallItemClass = null;
                    }
                    try {
                        pokedexItemClass = Class.forName("com.cobblemon.mod.common.item.PokedexItem");
                    } catch (Throwable ignored) {
                        pokedexItemClass = null;
                    }
                    cobblemonInitialized = true;
                }
            }
        }
    }

    private static Class<?> getItemWandClass() {
        if (!wandClassInitialized) {
            synchronized (CreateLanternsFlightCompat.class) {
                if (!wandClassInitialized) {
                    try {
                        itemWandClass = Class.forName(
                                "com.leclowndu93150.thaumaturge.content.wands.ItemWand");
                    } catch (Throwable ignored) {
                        itemWandClass = null;
                    }
                    wandClassInitialized = true;
                }
            }
        }
        return itemWandClass;
    }

    private static Method getSoarAmountMethod() {
        if (!flightInitialized) {
            synchronized (CreateLanternsFlightCompat.class) {
                if (!flightInitialized) {
                    try {
                        Class<?> flightHands = Class.forName(
                                "io.github.vidarrcrib.createlanterns.client.flight.FlightHands");
                        soarAmountMethod = flightHands.getMethod("soarAmount", LocalPlayer.class, float.class);
                    } catch (Throwable ignored) {
                        soarAmountMethod = null;
                    }
                    flightInitialized = true;
                }
            }
        }
        return soarAmountMethod;
    }
}
