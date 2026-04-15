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
            case "invincible" -> handleInvincible(sender, args);
            default -> sendKey(sender, getCommandUsage(sender));
        }
    }

    private void handleInvincible(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            sendKey(sender, "commands.carpet.player.invincible.usage");
            return;
        }

        String target = args[1];
        Boolean explicit = args.length >= 3 ? parseOnOff(args[2]) : null;

        if ("*".equals(target) || "all".equalsIgnoreCase(target)) {
            List<String> online = FakePlayerController.getOnlineFakeNames();
            if (online.isEmpty()) {
                sendKey(sender, "commands.carpet.player.list.empty");
                return;
            }
            int changed = 0;
            for (String name : online) {
                boolean newValue = explicit != null ? explicit : !FakePlayerController.isInvincible(name);
                if (FakePlayerController.setInvincible(name, newValue)) changed++;
            }
            sendKey(sender, "commands.carpet.player.invincible.bulk", changed);
            return;
        }

        if (!FakePlayerController.isKnownFakeName(target)) {
            sendKey(sender, "commands.carpet.player.kill.not_fake", target);
            return;
        }

        boolean newValue = explicit != null ? explicit : !FakePlayerController.isInvincible(target);
        FakePlayerController.setInvincible(target, newValue);
        sendKey(sender, newValue
                ? "commands.carpet.player.invincible.on"
                : "commands.carpet.player.invincible.off", target);
    }

    private static Boolean parseOnOff(String value) {
        if (value == null) return null;
        String lower = value.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "on", "true", "1" -> Boolean.TRUE;
            case "off", "false", "0" -> Boolean.FALSE;
            default -> null;
        };
    }

    private void handleList(ICommandSender sender) {
        List<String> names = FakePlayerController.getOnlineFakeNames();
        if (names.isEmpty()) {
            sendKey(sender, "commands.carpet.player.list.empty");
            return;
        }

        sendKey(sender, "commands.carpet.player.list.header", names.size());
        for (String name : names) {
            String key = FakePlayerController.isInvincible(name)
                    ? "commands.carpet.player.list.entry.invincible"
                    : "commands.carpet.player.list.entry";
            sendKey(sender, key, name);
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
            return complete(args[0], "spawn", "kill", "remove", "list", "invincible");
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        if (args.length == 2 && ("kill".equals(sub) || "remove".equals(sub) || "invincible".equals(sub))) {
            List<String> onlineFakes = new ArrayList<>(FakePlayerController.getOnlineFakeNames());
            onlineFakes.add("all");
            return complete(args[1], onlineFakes.toArray(new String[0]));
        }

        if (args.length == 3 && "invincible".equals(sub)) {
            return complete(args[2], "on", "off");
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
