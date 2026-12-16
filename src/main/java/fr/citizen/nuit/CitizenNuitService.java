package fr.citizen.nuit;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.network.chat.Component;

final class CitizenNuitService {
    private CitizenNuitService() {}

    static Component setStage(MinecraftServer server, int stage) {
        ServerLevel level = server.overworld();
        CitizenNuitData data = CitizenNuitData.get(server);

        if (!SereneSeasonsCompat.isPresent()) {
            return Component.literal("§cSerene Seasons est requis pour lancer CitizenNuit.");
        }

        try {
            if (!data.active) {
                if (stage != 1) {
                    return Component.literal("§cLance d'abord le stade 1 : /citizennuit stade 1");
                }
                data.previousDayTime = level.getDayTime();
                data.previousDaylightCycle = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
                data.previousSeasonTicks = SereneSeasonsCompat.readSeasonCycle(level);
                data.hadSereneSeasons = true;
                data.active = true;
            }

            data.stage = stage;
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            level.setDayTime(18000L);
            SereneSeasonsCompat.forceWinter(level);
            data.setDirty();

            return Component.literal("§b☾ CitizenNuit §7— §fStade " + stage + " activé. §bL'hiver s'est installé.");
        } catch (ReflectiveOperationException exception) {
            CitizenNuit.LOGGER.error("Impossible de communiquer avec Serene Seasons.", exception);
            return Component.literal("§cErreur lors de l'activation de l'hiver Serene Seasons. Consulte la console.");
        }
    }

    static Component stop(MinecraftServer server) {
        ServerLevel level = server.overworld();
        CitizenNuitData data = CitizenNuitData.get(server);
        if (!data.active) return Component.literal("§7CitizenNuit est déjà désactivé.");

        try {
            level.setDayTime(data.previousDayTime);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(data.previousDaylightCycle, server);
            if (data.hadSereneSeasons && SereneSeasonsCompat.isPresent()) {
                SereneSeasonsCompat.restoreSeason(level, data.previousSeasonTicks);
            }
            data.active = false;
            data.stage = 0;
            data.hadSereneSeasons = false;
            data.setDirty();
            return Component.literal("§a☀ CitizenNuit désactivé. La saison et le cycle jour/nuit précédents sont restaurés.");
        } catch (ReflectiveOperationException exception) {
            CitizenNuit.LOGGER.error("Impossible de restaurer Serene Seasons.", exception);
            return Component.literal("§cL'événement a été arrêté, mais la restauration de la saison a échoué. Consulte la console.");
        }
    }

    static void applyActiveState(MinecraftServer server, CitizenNuitData data) {
        if (!SereneSeasonsCompat.isPresent()) {
            CitizenNuit.LOGGER.error("CitizenNuit est actif mais Serene Seasons est absent : impossible de réappliquer l'hiver.");
            return;
        }
        ServerLevel level = server.overworld();
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        level.setDayTime(18000L);
        try {
            SereneSeasonsCompat.forceWinter(level);
        } catch (ReflectiveOperationException exception) {
            CitizenNuit.LOGGER.error("Erreur de restauration de l'hiver CitizenNuit.", exception);
        }
    }

    static void keepNight(MinecraftServer server) {
        ServerLevel level = server.overworld();
        if (level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        }
        if (level.getDayTime() % 24000L != 18000L) {
            level.setDayTime(18000L);
        }
    }
}
