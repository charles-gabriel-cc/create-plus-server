package com.createplus.infinity;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class GauntletSockets {
    private static final String SOCKETS = "Sockets";
    private static final String ACTIVE_STONE = "ActiveStone";
    private static final int ALL_SOCKETS = (1 << StoneType.SNAP.ordinal()) - 1;
    private static final StoneType[] STONES = StoneType.values();

    public static final List<StoneType> GEMS = Arrays.stream(STONES)
        .filter(stone -> stone != StoneType.SNAP)
        .toList();

    private GauntletSockets() {
    }

    public static int installedMask(CompoundTag state) {
        CompoundTag sockets = state.getCompound(SOCKETS);
        int mask = 0;
        for (StoneType stone : GEMS) {
            CompoundTag gem = sockets.getCompound(stone.id);
            String expectedItem = InfinityMod.MOD_ID + ":" + stone.id + "_stone";
            if (gem.getInt("count") == 1 && expectedItem.equals(gem.getString("id"))) {
                mask |= bit(stone);
            }
        }
        return mask;
    }

    public static int installedMask(ItemStack stack) {
        return installedMask(data(stack));
    }

    public static boolean allows(int mask, StoneType stone) {
        return stone == StoneType.SNAP ? (mask & ALL_SOCKETS) == ALL_SOCKETS : (mask & bit(stone)) != 0;
    }

    public static List<StoneType> available(int mask) {
        return Arrays.stream(STONES).filter(stone -> allows(mask, stone)).toList();
    }

    public static StoneType active(int mask, int previous) {
        if (previous >= 0 && previous < STONES.length && allows(mask, STONES[previous])) {
            return STONES[previous];
        }
        for (StoneType stone : STONES) {
            if (allows(mask, stone)) {
                return stone;
            }
        }
        return null;
    }

    public static StoneType active(ItemStack stack) {
        CompoundTag data = data(stack);
        return active(installedMask(data), data.getInt(ACTIVE_STONE));
    }

    static void setActive(ItemStack stack, StoneType stone) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(ACTIVE_STONE, stone.ordinal()));
    }

    static void install(ItemStack stack, StoneType stone, Tag serialized) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag sockets = tag.getCompound(SOCKETS);
            sockets.put(stone.id, serialized);
            tag.put(SOCKETS, sockets);
        });
    }

    static CompoundTag gemData(ItemStack stack, StoneType stone) {
        return data(stack).getCompound(SOCKETS).getCompound(stone.id);
    }

    static void remove(ItemStack stack, StoneType stone) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag sockets = tag.getCompound(SOCKETS);
            sockets.remove(stone.id);
            tag.put(SOCKETS, sockets);
        });
    }

    public static String gemBone(StoneType stone) {
        return "stone_" + stone.id;
    }

    public static String installHandBone(StoneType stone) {
        return "fit_hand_" + stone.id;
    }

    public static String fitClip(StoneType stone, boolean installing) {
        return (installing ? "install_" : "remove_") + stone.id;
    }

    public static StoneType fittingStone(String clip) {
        if (!clip.startsWith("install_") && !clip.startsWith("remove_")) {
            return null;
        }
        int delimiter = clip.indexOf('_') + 1;
        for (StoneType gem : GEMS) {
            if (clip.length() - delimiter == gem.id.length() && clip.startsWith(gem.id, delimiter)) {
                return gem;
            }
        }
        return null;
    }

    private static int bit(StoneType stone) {
        return 1 << stone.ordinal();
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }
}
