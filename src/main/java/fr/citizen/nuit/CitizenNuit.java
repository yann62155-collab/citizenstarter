package fr.citizen.nuit;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod(CitizenNuit.MODID)
public final class CitizenNuit {
    public static final String MODID = "citizennuit";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CitizenNuit(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(this::registerCommands);
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerTick);
        NeoForge.EVENT_BUS.addListener(this::onAnimalSpawnCheck);
        LOGGER.info("CitizenNuit chargé. Serene Seasons détecté : {}", ModList.get().isLoaded("sereneseasons"));
    }

    private void registerCommands(RegisterCommandsEvent event) {
        CitizenNuitCommands.register(event.getDispatcher());
    }

    private void onServerStarted(ServerStartedEvent event) {
        CitizenNuitData data = CitizenNuitData.get(event.getServer());
        if (data.active) {
            CitizenNuitService.applyActiveState(event.getServer(), data);
            LOGGER.info("CitizenNuit restauré au stade {} après redémarrage.", data.stage);
        }
    }

    private void onServerTick(ServerTickEvent.Post event) {
        CitizenNuitData data = CitizenNuitData.get(event.getServer());
        if (data.active) {
            CitizenNuitService.keepNight(event.getServer());
        }
    }

    private void onAnimalSpawnCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) return;
        if (!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;
        if (event.getSpawnType() != net.minecraft.world.entity.MobSpawnType.NATURAL) return;
        if (event.getEntityType().getCategory() != net.minecraft.world.entity.MobCategory.CREATURE) return;

        CitizenNuitData data = CitizenNuitData.get(level.getServer());
        if (!data.active || data.stage <= 1) return;

        // Probabilité qu'une tentative naturelle d'apparition d'animal soit autorisée.
        float allowedChance = switch (data.stage) {
            case 2 -> 0.70F;
            case 3 -> 0.45F;
            case 4 -> 0.20F;
            default -> 0.05F;
        };
        if (event.getRandom().nextFloat() >= allowedChance) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }
}
