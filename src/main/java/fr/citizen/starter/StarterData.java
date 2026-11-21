package fr.citizen.starter;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sauvegarde (dans le monde, data/citizenstarter.dat) des joueurs qui ont deja recu leur kit.
 * "round" s'incremente a chaque /citizenstarter reset : il entre dans l'identifiant de la transaction bancaire,
 * ce qui permet de redonner l'argent volontairement sans jamais le verser deux fois par erreur.
 */
public final class StarterData extends SavedData {
    private static final String NAME = "citizenstarter";

    public record Entry(long givenAt, int round, boolean skipped) { }

    private long installedAt;
    private final Map<UUID, Entry> given = new HashMap<>();
    private final Map<UUID, Integer> rounds = new HashMap<>();

    public static StarterData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(StarterData::fresh, StarterData::load, null), NAME);
    }

    private static StarterData fresh() {
        StarterData d = new StarterData();
        d.installedAt = System.currentTimeMillis();
        d.setDirty();
        return d;
    }

    private static StarterData load(CompoundTag tag, HolderLookup.Provider lookup) {
        StarterData d = new StarterData();
        d.installedAt = tag.getLong("installedAt");
        CompoundTag g = tag.getCompound("given");
        for (String k : g.getAllKeys()) {
            CompoundTag e = g.getCompound(k);
            d.given.put(UUID.fromString(k), new Entry(e.getLong("at"), e.getInt("round"), e.getBoolean("skipped")));
        }
        CompoundTag r = tag.getCompound("rounds");
        for (String k : r.getAllKeys()) if (r.contains(k, Tag.TAG_INT)) d.rounds.put(UUID.fromString(k), r.getInt(k));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLong("installedAt", installedAt);
        CompoundTag g = new CompoundTag();
        given.forEach((id, e) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("at", e.givenAt());
            t.putInt("round", e.round());
            t.putBoolean("skipped", e.skipped());
            g.put(id.toString(), t);
        });
        tag.put("given", g);
        CompoundTag r = new CompoundTag();
        rounds.forEach((id, n) -> r.putInt(id.toString(), n));
        tag.put("rounds", r);
        return tag;
    }

    public long installedAt() { return installedAt; }

    public Entry entry(UUID player) { return given.get(player); }

    public boolean done(UUID player) { return given.containsKey(player); }

    public int round(UUID player) { return rounds.getOrDefault(player, 0); }

    public void markGiven(UUID player) {
        given.put(player, new Entry(System.currentTimeMillis(), round(player), false));
        setDirty();
    }

    /** Joueur recense avant l'installation, quand ces joueurs ne doivent pas recevoir le kit. */
    public void markSkipped(UUID player) {
        given.put(player, new Entry(System.currentTimeMillis(), round(player), true));
        setDirty();
    }

    /** Autorise un nouveau kit (argent compris) pour ce joueur. */
    public void reset(UUID player) {
        given.remove(player);
        rounds.put(player, round(player) + 1);
        setDirty();
    }
}
