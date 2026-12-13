package fr.citizen.starter;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Toutes les 5 secondes, regarde les joueurs connectes : un joueur recense qui n'a pas encore eu son kit le recoit.
 * Un joueur recense pendant qu'il est hors ligne recoit son kit a sa prochaine connexion.
 */
public final class StarterService {
    private static final int PERIOD_TICKS = 100;          // 5 secondes
    private static final long RETRY_DELAY_MS = 5 * 60_000L; // apres un echec (tresorerie vide...)

    private final MinecraftServer server;
    private final boolean economy;
    private final Set<UUID> inFlight = new HashSet<>();
    private final Map<UUID, Long> retryAfter = new HashMap<>();
    private int ticks;

    StarterService(MinecraftServer server, boolean economy) {
        this.server = server;
        this.economy = economy;
        StarterData.get(server); // fixe la date d'installation des le premier demarrage
    }

    void tick() {
        if (++ticks % PERIOD_TICKS != 0 || !economy || !StarterConfig.ENABLED.get() || !EconomyLink.ready()) return;
        StarterData data = StarterData.get(server);
        long now = System.currentTimeMillis();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (data.done(id) || inFlight.contains(id) || retryAfter.getOrDefault(id, 0L) > now) continue;
            if (!EconomyLink.censused(id)) continue;
            grant(p, false, null);
        }
    }

    /**
     * Donne le kit. force = commande admin : donne meme sans recensement et meme a un ancien recense.
     * report recoit le resultat (pour la commande), sur le thread serveur.
     */
    public void grant(ServerPlayer player, boolean force, Consumer<Component> report) {
        UUID id = player.getUUID();
        if (!economy || !EconomyLink.ready()) {
            if (report != null) report.accept(Component.literal("Citizen Economy n'est pas disponible.").withStyle(ChatFormatting.RED));
            return;
        }
        if (!inFlight.add(id)) return;
        StarterData data = StarterData.get(server);
        long onlyAfter = StarterConfig.ALREADY_CENSUSED.get() ? 0 : data.installedAt();
        long amount = StarterConfig.MONEY.get();
        EconomyLink.pay(id, amount, StarterConfig.SOURCE.get(), data.round(id), onlyAfter, force)
                .whenComplete((outcome, err) -> server.execute(() -> {
                    inFlight.remove(id);
                    if (err != null) {
                        String why = EconomyLink.reason(err);
                        CitizenStarter.LOGGER.warn("Citizen Starter : prime de {} impossible pour l'instant : {}", player.getGameProfile().getName(), why);
                        retryAfter.put(id, System.currentTimeMillis() + RETRY_DELAY_MS);
                        if (report != null) report.accept(Component.literal("Échec : " + why).withStyle(ChatFormatting.RED));
                        return;
                    }
                    switch (outcome) {
                        case NOT_CENSUSED -> { /* le cache n'etait pas encore a jour : on reessaiera */ }
                        case OLD_CITIZEN -> {
                            data.markSkipped(id);
                            if (report != null) report.accept(Component.literal("Recensé avant l'installation : pas de kit (réglage recompenserDejaRecenses).").withStyle(ChatFormatting.YELLOW));
                        }
                        case GRANTED, ALREADY_PAID -> {
                            // ALREADY_PAID : l'argent etait deja verse (sauvegarde perdue ?) -> on ne redonne que les objets manquants.
                            ServerPlayer online = server.getPlayerList().getPlayer(id);
                            List<String> got = online == null ? List.of() : giveItems(online);
                            data.markGiven(id);
                            boolean paid = outcome == EconomyLink.Outcome.GRANTED && amount > 0;
                            if (online != null) welcome(online, paid ? amount : 0, got);
                            CitizenStarter.LOGGER.info("Citizen Starter : kit donné à {} ({} écus{})", player.getGameProfile().getName(),
                                    paid ? amount : 0, got.isEmpty() ? "" : ", " + String.join(", ", got));
                            if (report != null) report.accept(Component.literal("Kit donné à " + player.getGameProfile().getName()
                                    + (paid ? " (" + fr.citizen.starter.Monnaie.ecus(amount) + ")" : " (argent déjà versé auparavant)") + ".").withStyle(ChatFormatting.GREEN));
                        }
                    }
                }));
    }

    /** Donne les objets de la config ; inventaire plein = l'objet tombe aux pieds du joueur. Renvoie "5 x Lettre vierge"... */
    private static List<String> giveItems(ServerPlayer p) {
        List<String> out = new ArrayList<>();
        for (String line : StarterConfig.ITEMS.get()) {
            String[] parts = line.trim().split("=", 2);
            ResourceLocation rl = ResourceLocation.tryParse(parts[0].trim());
            int count;
            try { count = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 1; }
            catch (NumberFormatException e) { count = 0; }
            if (rl == null || count <= 0) {
                CitizenStarter.LOGGER.warn("Citizen Starter : objet mal écrit dans la config : {}", line);
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getOptional(rl).orElse(Items.AIR);
            if (item == Items.AIR) {
                CitizenStarter.LOGGER.warn("Citizen Starter : objet inconnu {} (mod absent ?)", rl);
                continue;
            }
            String name = new ItemStack(item).getHoverName().getString();
            int left = count;
            while (left > 0) {
                ItemStack stack = new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize()));
                left -= stack.getCount();
                if (!p.getInventory().add(stack) && !stack.isEmpty()) p.drop(stack, false);
            }
            out.add(count + " × " + name);
        }
        p.inventoryMenu.broadcastChanges();
        return out;
    }

    private static void welcome(ServerPlayer p, long amount, List<String> items) {
        MutableComponent msg = Component.literal("✦ Bienvenue, citoyen du royaume ! ✦").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        p.sendSystemMessage(msg);
        p.sendSystemMessage(Component.literal("Votre recensement est scellé. La couronne vous offre de quoi débuter :").withStyle(ChatFormatting.YELLOW));
        if (amount > 0)
            p.sendSystemMessage(Component.literal("  • " + fr.citizen.starter.Monnaie.ecus(amount) + " déposés sur votre compte en banque").withStyle(ChatFormatting.WHITE));
        for (String s : items)
            p.sendSystemMessage(Component.literal("  • " + s).withStyle(ChatFormatting.WHITE));
        if (!items.isEmpty())
            p.sendSystemMessage(Component.literal("Envoyez vos premiers courriers avec /hibou.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}
