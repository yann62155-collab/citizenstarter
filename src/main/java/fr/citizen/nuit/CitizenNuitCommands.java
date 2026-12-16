package fr.citizen.nuit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

final class CitizenNuitCommands {
    private CitizenNuitCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("citizennuit")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stade")
                        .then(Commands.argument("niveau", IntegerArgumentType.integer(1, 5))
                                .executes(context -> {
                                    int stage = IntegerArgumentType.getInteger(context, "niveau");
                                    Component result = CitizenNuitService.setStage(context.getSource().getServer(), stage);
                                    context.getSource().sendSuccess(() -> result, true);
                                    return 1;
                                })))
                .then(Commands.literal("stop").executes(context -> {
                    Component result = CitizenNuitService.stop(context.getSource().getServer());
                    context.getSource().sendSuccess(() -> result, true);
                    return 1;
                }))
                .then(Commands.literal("status").executes(context -> {
                    CitizenNuitData data = CitizenNuitData.get(context.getSource().getServer());
                    String status = data.active ? "ACTIF — stade " + data.stage + "/5" : "INACTIF";
                    context.getSource().sendSuccess(
                            () -> Component.literal("☾ CitizenNuit : " + status).withStyle(data.active ? ChatFormatting.AQUA : ChatFormatting.GRAY),
                            false
                    );
                    return 1;
                })));
    }
}
