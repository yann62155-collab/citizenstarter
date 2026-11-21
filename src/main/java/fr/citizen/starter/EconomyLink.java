package fr.citizen.starter;

import fr.citizen.economy.api.Recensement;
import fr.citizen.economy.domain.AccountRef;
import fr.citizen.economy.domain.TxRequest;
import fr.citizen.economy.domain.TxResult;
import fr.citizen.economy.domain.TxType;
import fr.citizen.economy.platform.EconomyRuntime;
import fr.citizen.economy.service.EconomyException;
import fr.citizen.economy.service.TransactionManager;

import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Seul endroit qui touche a Citizen Economy (charge uniquement si le mod est present).
 * L'argent passe par le grand livre officiel de Citizen Economy : la transaction apparait dans l'historique du joueur
 * et dans le journal admin, et son identifiant est fixe par joueur, donc elle ne peut jamais etre versee deux fois.
 */
final class EconomyLink {
    static final String DESCRIPTION = "Prime de bienvenue du royaume (recensement)";

    enum Outcome { GRANTED, ALREADY_PAID, OLD_CITIZEN, NOT_CENSUSED }

    private EconomyLink() { }

    static boolean ready() { return EconomyRuntime.current() != null; }

    /** Fiche validee dans le recensement (cache public de Citizen Economy, sans acces disque). */
    static boolean censused(UUID player) {
        String[] f = Recensement.fiche(player);
        return f != null && f.length >= 5 && "1".equals(f[4]);
    }

    /** Identifiant fixe de la transaction : rejouer ne verse jamais l'argent une deuxieme fois. */
    static UUID txId(UUID player, int round) {
        return UUID.nameUUIDFromBytes(("citizenstarter:" + player + ":" + round).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Verse la prime (thread de la base de Citizen Economy).
     * @param onlyAfter si > 0, un joueur dont le recensement a ete valide avant cette date ne recoit rien.
     * @param force     donne meme sans recensement valide (commande admin).
     */
    static CompletableFuture<Outcome> pay(UUID player, long amount, StarterConfig.MoneySource source, int round,
                                          long onlyAfter, boolean force) {
        EconomyRuntime rt = EconomyRuntime.current();
        if (rt == null) return CompletableFuture.failedFuture(new IllegalStateException("Citizen Economy n'est pas démarré."));
        return rt.economy().db.write(c -> {
            if (!force) {
                Long validatedAt = null;
                boolean validated = false;
                try (PreparedStatement ps = c.prepareStatement("SELECT validated, validated_at FROM census WHERE player_uuid = ?")) {
                    ps.setString(1, player.toString());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            validated = rs.getInt(1) == 1;
                            long v = rs.getLong(2);
                            validatedAt = rs.wasNull() ? null : v;
                        }
                    }
                }
                if (!validated) return Outcome.NOT_CENSUSED;
                if (onlyAfter > 0 && validatedAt != null && validatedAt < onlyAfter) return Outcome.OLD_CITIZEN;
            }
            if (amount <= 0) return Outcome.GRANTED;
            boolean fromTreasury = source == StarterConfig.MoneySource.TRESORERIE;
            TxRequest r = new TxRequest(txId(player, round),
                    fromTreasury ? TxType.ROYAL_EXPENSE : TxType.ADJUSTMENT, amount,
                    fromTreasury ? AccountRef.treasury() : AccountRef.cash(),
                    AccountRef.personal(player), DESCRIPTION, player);
            TxResult res = TransactionManager.apply(c, r);
            return res.replayed() ? Outcome.ALREADY_PAID : Outcome.GRANTED;
        });
    }

    /** Message lisible d'une erreur de Citizen Economy (tresorerie vide, joueur inconnu...). */
    static String reason(Throwable t) {
        Throwable u = EconomyException.unwrap(t);
        return u instanceof EconomyException ee ? ee.getMessage() + " (" + ee.code() + ")" : String.valueOf(u);
    }
}
