package fr.citizen.starter;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Citizen Starter : kit de bienvenue du royaume.
 * Des qu'un joueur est recense (fiche validee dans Citizen Economy), il recoit une seule fois :
 * 500 écus sur son compte en banque, 5 lettres vierges et 5 beuglantes vierges (Hibou Postal).
 * Tout est reglable dans config/citizenstarter-server.toml (dossier serverconfig du monde).
 */
@Mod(CitizenStarter.MODID)
public final class CitizenStarter {
    public static final String MODID = "citizenstarter";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static StarterService service;

    public CitizenStarter(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, StarterConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(this::onCommands);
        NeoForge.EVENT_BUS.addListener(this::onStarted);
        NeoForge.EVENT_BUS.addListener(this::onStopped);
        NeoForge.EVENT_BUS.addListener(this::onTick);
    }

    public static StarterService service() { return service; }

    private void onCommands(RegisterCommandsEvent e) {
        StarterCommands.register(e.getDispatcher());
    }

    private void onStarted(ServerStartedEvent e) {
        boolean economy = ModList.get().isLoaded("citizeneconomy");
        if (!economy) LOGGER.warn("Citizen Starter : Citizen Economy est absent, aucun kit ne sera donné.");
        if (!ModList.get().isLoaded("hiboupostal")) LOGGER.warn("Citizen Starter : Hibou Postal est absent, les lettres et beuglantes ne seront pas données.");
        service = new StarterService(e.getServer(), economy);
        LOGGER.info("Citizen Starter prêt.");
    }

    private void onStopped(ServerStoppedEvent e) {
        service = null;
    }

    private void onTick(ServerTickEvent.Post e) {
        StarterService s = service;
        if (s != null) s.tick();
    }
}
