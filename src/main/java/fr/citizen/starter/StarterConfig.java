package fr.citizen.starter;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/** Reglages serveur (modifiables a chaud dans serverconfig/citizenstarter-server.toml). */
public final class StarterConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.LongValue MONEY;
    public static final ModConfigSpec.EnumValue<MoneySource> SOURCE;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ITEMS;
    public static final ModConfigSpec.BooleanValue ALREADY_CENSUSED;

    public enum MoneySource { CREATION, TRESORERIE }

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("kit");
        ENABLED = b.comment("Active le kit de bienvenue.").define("actif", true);
        MONEY = b.comment("Écus versés sur le compte en banque du joueur une fois recensé (0 = aucune).")
                .defineInRange("po", 500L, 0L, 1_000_000_000L);
        SOURCE = b.comment("D'où vient l'argent : CREATION = argent neuf créé par le royaume,",
                        "TRESORERIE = prélevé dans la trésorerie royale (si elle est vide, le kit attend).")
                .defineEnum("sourceArgent", MoneySource.CREATION);
        ITEMS = b.comment("Objets donnés, au format \"mod:objet=quantité\".")
                .defineListAllowEmpty("objets", List.of("hiboupostal:blank_letter=5", "hiboupostal:blank_beuglante=5"),
                        () -> "hiboupostal:blank_letter=5", o -> o instanceof String s && s.contains(":"));
        ALREADY_CENSUSED = b.comment("true = les joueurs déjà recensés avant l'installation du mod reçoivent aussi le kit.",
                        "false = seuls les recensements validés après l'installation donnent le kit.")
                .define("recompenserDejaRecenses", true);
        b.pop();
        SPEC = b.build();
    }

    private StarterConfig() { }
}
