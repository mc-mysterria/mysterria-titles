package net.mysterria.titles.command.exception;

import dev.rollczi.litecommands.handler.result.ResultHandlerChain;
import dev.rollczi.litecommands.invocation.Invocation;
import dev.rollczi.litecommands.permission.MissingPermissions;
import dev.rollczi.litecommands.permission.MissingPermissionsHandler;
import net.mysterria.titles.util.ChatLine;
import org.bukkit.command.CommandSender;

public class PermissionsHandler implements MissingPermissionsHandler<CommandSender> {

    @Override
    public void handle(
            Invocation<CommandSender> invocation,
            MissingPermissions missingPermissions,
            ResultHandlerChain<CommandSender> chain
    ) {
        ChatLine.WARNING.send(invocation.sender(), "You cannot use this command. Missing permission: " + missingPermissions.asJoinedText());
    }
}
