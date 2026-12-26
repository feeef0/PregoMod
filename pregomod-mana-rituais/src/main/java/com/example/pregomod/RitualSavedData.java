package com.example.pregomod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Rituais ativos de uma dimensão, salvos junto com o mundo. */
public class RitualSavedData extends SavedData {
    private static final String NAME = "pregomod_rituals";

    private final Map<String, Ritual> rituals = new HashMap<>();

    public static RitualSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(RitualSavedData::load, RitualSavedData::new, NAME);
    }

    public static RitualSavedData load(CompoundTag tag) {
        RitualSavedData data = new RitualSavedData();
        ListTag list = tag.getList("Rituals", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            Ritual ritual = Ritual.load(list.getCompound(i));
            if (ritual != null) {
                data.rituals.put(ritual.key(), ritual);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Ritual ritual : rituals.values()) {
            list.add(ritual.save());
        }
        tag.put("Rituals", list);
        return tag;
    }

    public List<Ritual> all() {
        return new ArrayList<>(rituals.values());
    }

    public Ritual get(BlockPos pos, Direction face) {
        return rituals.get(Ritual.key(pos, face));
    }

    public void add(Ritual ritual) {
        rituals.put(ritual.key(), ritual);
        setDirty();
    }

    public void remove(Ritual ritual) {
        if (rituals.remove(ritual.key()) != null) {
            setDirty();
        }
    }

    public int countOwnedBy(UUID owner) {
        int count = 0;
        for (Ritual ritual : rituals.values()) {
            if (ritual.owner.equals(owner)) {
                count++;
            }
        }
        return count;
    }
}
