package com.createplus.sablehomes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

public final class SableHomesData extends SavedData {
    private static final String FILE_ID = "createplus_sable_homes";
    private static final String TAG_ENTRIES = "entries";
    private static final String TAG_DIMENSION = "dimension";
    private static final String TAG_TRACKING_ID = "tracking_id";

    public record Entry(ResourceKey<Level> dimension, UUID trackingPointId) {}

    private final Map<String, Entry> entries = new HashMap<>();

    public SableHomesData() {}

    public static SableHomesData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
            new Factory<>(SableHomesData::new, SableHomesData::load, null),
            FILE_ID
        );
    }

    private static SableHomesData load(CompoundTag tag, HolderLookup.Provider registries) {
        SableHomesData data = new SableHomesData();
        CompoundTag entriesTag = tag.getCompound(TAG_ENTRIES);
        for (String key : entriesTag.getAllKeys()) {
            CompoundTag entryTag = entriesTag.getCompound(key);
            if (!entryTag.contains(TAG_DIMENSION) || !entryTag.hasUUID(TAG_TRACKING_ID)) {
                continue;
            }
            ResourceLocation dimId = ResourceLocation.tryParse(entryTag.getString(TAG_DIMENSION));
            if (dimId == null) {
                continue;
            }
            ResourceKey<Level> dimKey = ResourceKey.create(Registries.DIMENSION, dimId);
            UUID trackingId = entryTag.getUUID(TAG_TRACKING_ID);
            data.entries.put(key, new Entry(dimKey, trackingId));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag entriesTag = new CompoundTag();
        for (Map.Entry<String, Entry> pair : entries.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putString(TAG_DIMENSION, pair.getValue().dimension().location().toString());
            entryTag.putUUID(TAG_TRACKING_ID, pair.getValue().trackingPointId());
            entriesTag.put(pair.getKey(), entryTag);
        }
        tag.put(TAG_ENTRIES, entriesTag);
        return tag;
    }

    public Entry get(String key) {
        return entries.get(key);
    }

    public Entry put(String key, Entry entry) {
        Entry prev = entries.put(key, entry);
        setDirty();
        return prev;
    }

    public Entry remove(String key) {
        Entry prev = entries.remove(key);
        if (prev != null) {
            setDirty();
        }
        return prev;
    }
}
