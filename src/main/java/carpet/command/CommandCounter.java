package carpet.command;

import carpet.config.CarpetConfig;
import carpet.logging.LogChannel;
import carpet.util.FakePlayerController;
import carpet.util.HopperCounters;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;

import java.util.ArrayList;
import java.util.List;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class CommandCounter extends CommandBase {

    @Override
    public String getCommandName() {
        return "counter";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.counter.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length > 2) {
            send(sender, getCommandUsage(sender));
            return;
        }
        if (args.length > 0 && "reset".equalsIgnoreCase(args[0]) && args.length == 1) {
            if (FakePlayerController.isAdministrator(sender)) {
                HopperCounters.reset(null);
                send(sender, "commands.carpet.counter.reset", createFromTranslationKey("carpet.all"));
            } else {
                send(sender, "commands.carpet.log.admin");
            }
            return;
        }
        if (args.length == 0) {
            boolean any = false;
            for (String color : LogChannel.counter.options) {
                if (HopperCounters.total(color) > 0) {
                    HopperCounters.report(sender, color, false);
                    any = true;
                }
            }
            if (!any) send(sender, "commands.carpet.counter.none");
            if (!CarpetConfig.hopperCounters.getBooleanValue()) send(sender, "commands.carpet.counter.disabled");
            return;
        }
        String color = args[0];
        if (!LogChannel.counter.options.contains(color) || args.length == 2 && !List.of("reset", "realtime").contains(args[1])) {
            send(sender, getCommandUsage(sender));
            return;
        }
        if (args.length == 2 && args[1].equals("reset")) {
            if (!FakePlayerController.isAdministrator(sender)) {
                send(sender, "commands.carpet.log.admin");
                return;
            }
            HopperCounters.reset(color);
            send(sender, "commands.carpet.counter.reset", createFromTranslationKey("carpet.color." + color));
        } else {
            HopperCounters.report(sender, color, args.length == 2);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(LogChannel.counter.options);
            if (FakePlayerController.isAdministrator(sender)) {
                options.add("reset");
            }
            return complete(args[0], options.toArray(new String[0]));
        }
        return args.length == 2 ? FakePlayerController.isAdministrator(sender) ? complete(args[1], "reset", "realtime")
                : complete(args[1], "realtime") : List.of();
    }
}
