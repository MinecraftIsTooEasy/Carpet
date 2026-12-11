package carpet.command;

import carpet.util.CarpetProfiler;
import carpet.util.FakePlayerController;
import carpet.util.TickController;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;

import java.util.List;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;

public class CommandProfile extends CommandBase {

    @Override
    public String getCommandName() {
        return "profile";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.profile.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        boolean entities = args.length > 0 && "entities".equalsIgnoreCase(args[0]);
        if (args.length > 2 || args.length > 0 && !entities && !"health".equalsIgnoreCase(args[0])) {
            send(sender, getCommandUsage(sender));
            return;
        }
        int ticks = 100;
        if (args.length == 2) {
            try {
                ticks = Integer.parseInt(args[1]);
            } catch (NumberFormatException ignored) {
                ticks = 0;
            }
        }
        if (ticks < 20 || ticks > 24000) {
            send(sender, getCommandUsage(sender));
            return;
        }
        if (CarpetProfiler.isRunning() || TickController.isHealthRunning()) {
            send(sender, "commands.carpet.profile.busy");
            return;
        }
        if (entities) {
            CarpetProfiler.start(sender, ticks);
        } else {
            TickController.startHealthReport(sender, ticks);
        }
        send(sender, "commands.carpet.profile.started", ticks);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "health", "entities");
        }
        return args.length == 2 ? complete(args[1], "100", "200", "1200") : List.of();
    }
}
