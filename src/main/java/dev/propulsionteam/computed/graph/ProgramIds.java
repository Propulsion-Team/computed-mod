package dev.propulsionteam.computed.graph;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ProgramIds extends SavedData {
    private static final String NAME = "computed_program_ids";

    private long next = 1;

    public static ProgramIds get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new SavedData.Factory<>(ProgramIds::new, ProgramIds::load, null), NAME);
    }

    public long next() {
        long id = next++;
        setDirty();
        return id;
    }

    private static ProgramIds load(CompoundTag tag, HolderLookup.Provider registries) {
        ProgramIds ids = new ProgramIds();
        ids.next = Math.max(1, tag.getLong("next"));
        return ids;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("next", next);
        return tag;
    }
}
