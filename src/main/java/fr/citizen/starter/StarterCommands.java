package fr.citizen.starter;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * /citizenstarter (OP niveau 2) :
 *   info <joueur>   -> a-t-il recu son kit ?
 *   reset <joueur>  -> il pourra recevoir un nouveau kit (argent compris) a son prochain passage
 *   donner <joueur> -> donne le kit tout de suite, meme sans recensement
 */
final class StarterCommands {
    private StarterCommands() { }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("citizenstarter")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("info").then(Commands.argument("joueur", EntityArgument.player()).executes(StarterCommands::info)))
                .then(Commands.literal("reset").then(Commands.argument("joueur", EntityArgument.player()).executes(StarterCommands::reset)))
                .then(Commands.literal("donner").then(Commands.argument("joueur", EntityArgument.player()).executes(StarterCommands::give))));
    }

    private static int info(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(ctx, "joueur");
        StarterData.Entry e = StarterData.get(ctx.getSource().getServer()).entry(p.getUUID());
        String name = p.getGameProfile().getName();
        Component msg;
        if (e == null) msg = Component.literal(name + " n'a pas encore reçu son kit.").withStyle(ChatFormatting.YELLOW);
        else if (e.skipped()) msg = Component.literal(name + " était déjà recensé avant l'installation : pas de kit.").withStyle(ChatFormatting.GRAY);
        else msg = Component.literal(name + " a reçu son kit le " + new SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date(e.givenAt())) + ".").withStyle(ChatFormatting.GREEN);
        ctx.getSource().sendSuccess(() -> msg, false);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(ctx, "joueur");
        StarterData.get(ctx.getSource().getServer()).reset(p.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal("Kit de " + p.getGameProfile().getName()
                + " réinitialisé : il le recevra de nouveau s'il est recensé.").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(ctx, "joueur");
        StarterService s = CitizenStarter.service();
        if (s == null) {
            ctx.getSource().sendFailure(Component.literal("Citizen Starter n'est pas démarré."));
            return 0;
        }
        StarterData data = StarterData.get(ctx.getSource().getServer());
        if (data.done(p.getUUID())) data.reset(p.getUUID());
        CommandSourceStack src = ctx.getSource();
        s.grant(p, true, msg -> src.sendSuccess(() -> msg, true));
        return 1;
    }
}
