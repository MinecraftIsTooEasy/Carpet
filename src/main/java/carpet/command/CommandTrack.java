package carpet.command;

import carpet.util.FakePlayerController;
import carpet.util.MobAI;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;

import java.util.List;
import java.util.Locale;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class CommandTrack extends CommandBase {

    @Override
    public String getCommandName() {
        return "track";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.track.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length != 2 || !List.of("villager", "minecraft:villager").contains(args[0].toLowerCase(Locale.ROOT))) {
            send(sender, getCommandUsage(sender));
            return;
        }
        if (args[1].equalsIgnoreCase("clear")) {
            MobAI.clear();
            send(sender, "commands.carpet.track.cleared");
            return;
        }
        try {
            MobAI.start(MobAI.Aspect.valueOf(args[1].toUpperCase(Locale.ROOT)));
            send(sender, "commands.carpet.track.started", createFromTranslationKey("commands.carpet.track.aspect." + args[1].toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException error) {
            send(sender, getCommandUsage(sender));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) return complete(args[0], "villager");
        return args.length == 2 ? complete(args[1], "iron_golem_spawning", "breeding", "clear") : List.of();
    }
}
