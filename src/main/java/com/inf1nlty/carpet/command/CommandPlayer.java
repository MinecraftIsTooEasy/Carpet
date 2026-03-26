package com.inf1nlty.carpet.command;

import com.inf1nlty.carpet.util.FakePlayerController;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ICommand;
import net.minecraft.ICommandSender;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

@SuppressWarnings({"rawtypes", "unchecked"})
public class CommandPlayer implements ICommand {

    @Override
    public String getCommandName() {
        return "player";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.player.usage";
    }

    @Override
    public List getCommandAliases() {
        return Collections.singletonList("bot");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            sendKey(sender, getCommandUsage(sender));
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "spawn" -> {
                if (args.length < 2) {
                    sendKey(sender, "commands.carpet.player.spawn.usage");
                    return;
                }
                FakePlayerController.spawnFake(args[1], sender);
            }
            case "kill", "remove" -> {
                if (args.length < 2) {
                    sendKey(sender, "commands.carpet.player.kill.usage");
                    return;
                }
                FakePlayerController.removeFake(args[1], sender);
            }
            case "list" -> handleList(sender);
            default -> sendKey(sender, getCommandUsage(sender));
        }
    }

    private void handleList(ICommandSender sender) {
        List<String> names = FakePlayerController.getOnlineFakeNames();
        if (names.isEmpty()) {
            sendKey(sender, "commands.carpet.player.list.empty");
            return;
        }

        sendKey(sender, "commands.carpet.player.list.header", names.size());
        for (String name : names) {
            sendKey(sender, "commands.carpet.player.list.entry", name);
        }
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
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "spawn", "kill", "remove", "list");
        }

        if (args.length == 2 && ("kill".equalsIgnoreCase(args[0]) || "remove".equalsIgnoreCase(args[0]))) {
            List<String> onlineFakes = new ArrayList<>(FakePlayerController.getOnlineFakeNames());
            onlineFakes.add("all");
            return complete(args[1], onlineFakes.toArray(new String[0]));
        }

        return Collections.emptyList();
    }

    private static List complete(String token, String... options) {
        if (token == null) {
            return Arrays.asList(options);
        }

        String lower = token.toLowerCase(Locale.ROOT);
        List matches = new ArrayList();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(option);
            }
        }
        return matches;
    }

    private static void sendKey(ICommandSender sender, String translationKey, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(translationKey, args));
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
