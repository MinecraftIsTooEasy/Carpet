package carpet.command;

import carpet.util.TickController;
import carpet.util.CarpetProfiler;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ICommand;
import net.minecraft.ICommandSender;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

public class CommandTickHealth implements ICommand {

    @Override
    public String getCommandName() {
        return "tickhealth";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.tickhealth.usage";
    }

    @Override
    public List<String> getCommandAliases() {
        return Collections.singletonList("th");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        int ticks = 100;
        if (args.length >= 1) {
            Integer parsed = parseInt(args[0], 1);
            if (parsed == null || parsed <= 0) {
                sendKey(sender, getCommandUsage(sender));
                return;
            }
            ticks = parsed;
        }

        if (!TickController.startHealthReport(sender, ticks)) {
            if (CarpetProfiler.isRunning()) {
                sendKey(sender, "commands.carpet.profile.busy");
                return;
            }
            sendKey(sender, "commands.carpet.tickhealth.already_running", TickController.getHealthRemainingTicks());
            return;
        }

        sendKey(sender, "commands.carpet.tickhealth.started", ticks);
    }

    private static Integer parseInt(String input, int min) {
        try {
            int value = Integer.parseInt(input);
            return value < min ? null : value;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static void sendKey(ICommandSender sender, String translationKey, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(translationKey, args));
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return false;
        }
        if (sender.canCommandSenderUseCommand(2, this.getCommandName())) {
            return true;
        }

        String owner = server.getServerOwner();
        return owner != null && !owner.isEmpty()
                && owner.equalsIgnoreCase(sender.getCommandSenderName());
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return List.of("100", "200", "1200").stream().filter(value -> value.startsWith(args[0])).toList();
        }
        return Collections.emptyList();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    @Override
    public int compareTo(@NotNull Object object) {
        return this.getCommandName().compareTo(((ICommand) object).getCommandName());
    }
}
