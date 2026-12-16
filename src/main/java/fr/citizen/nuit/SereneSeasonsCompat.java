package fr.citizen.nuit;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

final class SereneSeasonsCompat {
    private SereneSeasonsCompat() {}

    static boolean isPresent() {
        return net.neoforged.fml.ModList.get().isLoaded("sereneseasons");
    }

    static int readSeasonCycle(ServerLevel level) throws ReflectiveOperationException {
        Object savedData = getSeasonSavedData(level);
        Field field = savedData.getClass().getField("seasonCycleTicks");
        return field.getInt(savedData);
    }

    static void forceWinter(ServerLevel level) throws ReflectiveOperationException {
        Class<?> seasonTimeClass = Class.forName("sereneseasons.season.SeasonTime");
        Field zeroField = seasonTimeClass.getField("ZERO");
        Object zero = zeroField.get(null);
        Method durationMethod = seasonTimeClass.getMethod("getSubSeasonDuration");
        int subSeasonDuration = (int) durationMethod.invoke(zero);

        // Index 10 = MID_WINTER dans les 12 sous-saisons de Serene Seasons.
        writeSeasonCycle(level, 10 * subSeasonDuration);
    }

    static void restoreSeason(ServerLevel level, int previousTicks) throws ReflectiveOperationException {
        writeSeasonCycle(level, previousTicks);
    }

    private static Object getSeasonSavedData(ServerLevel level) throws ReflectiveOperationException {
        Class<?> handler = Class.forName("sereneseasons.season.SeasonHandler");
        Method method = handler.getMethod("getSeasonSavedData", Level.class);
        return method.invoke(null, level);
    }

    private static void writeSeasonCycle(ServerLevel level, int ticks) throws ReflectiveOperationException {
        Object savedData = getSeasonSavedData(level);
        Field field = savedData.getClass().getField("seasonCycleTicks");
        field.setInt(savedData, ticks);
        ((net.minecraft.world.level.saveddata.SavedData) savedData).setDirty();

        Class<?> handler = Class.forName("sereneseasons.season.SeasonHandler");
        Method update = handler.getMethod("sendSeasonUpdate", Level.class);
        update.invoke(null, level);
    }
}
