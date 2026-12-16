package fr.citizen.nuit;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public final class CitizenNuitData extends SavedData {
    private static final String DATA_ID = "citizennuit";

    public boolean active;
    public int stage;
    public long previousDayTime;
    public boolean previousDaylightCycle = true;
    public int previousSeasonTicks;
    public boolean hadSereneSeasons;

    public static CitizenNuitData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getChunkSource().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(CitizenNuitData::new, CitizenNuitData::load, DataFixTypes.LEVEL),
                DATA_ID
        );
    }

    public static CitizenNuitData load(CompoundTag tag, HolderLookup.Provider registries) {
        CitizenNuitData data = new CitizenNuitData();
        data.active = tag.getBoolean("Active");
        data.stage = tag.getInt("Stage");
        data.previousDayTime = tag.getLong("PreviousDayTime");
        data.previousDaylightCycle = tag.getBoolean("PreviousDaylightCycle");
        data.previousSeasonTicks = tag.getInt("PreviousSeasonTicks");
        data.hadSereneSeasons = tag.getBoolean("HadSereneSeasons");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("Active", active);
        tag.putInt("Stage", stage);
        tag.putLong("PreviousDayTime", previousDayTime);
        tag.putBoolean("PreviousDaylightCycle", previousDaylightCycle);
        tag.putInt("PreviousSeasonTicks", previousSeasonTicks);
        tag.putBoolean("HadSereneSeasons", hadSereneSeasons);
        return tag;
    }
}
