package net.mysterria.titles.command.exception;

import dev.rollczi.litecommands.handler.result.ResultHandlerChain;
import dev.rollczi.litecommands.invalidusage.InvalidUsage;
import dev.rollczi.litecommands.invocation.Invocation;
import dev.rollczi.litecommands.schematic.Schematic;
import net.kyori.adventure.text.Component;
import net.mysterria.titles.util.ChatLine;
import org.bukkit.command.CommandSender;

public class InvalidUsageHandler implements dev.rollczi.litecommands.invalidusage.InvalidUsageHandler<CommandSender> {

    @Override
    public void handle(
            Invocation<CommandSender> invocation,
            InvalidUsage<CommandSender> result,
            ResultHandlerChain<CommandSender> chain
    ) {
        CommandSender sender = invocation.sender();
        Schematic schematic = result.getSchematic();

        if (schematic.isOnlyFirst()) {
            ChatLine.WARNING.send(sender, Component.text("Usage: ").append(ChatLine.command(schematic.first())));
            return;
        }

        ChatLine.WARNING.send(sender, "No such command. You can use:");

        for (String scheme : schematic.all()) {
            ChatLine.INFO.send(sender, ChatLine.command(scheme));
        }
    }
}
