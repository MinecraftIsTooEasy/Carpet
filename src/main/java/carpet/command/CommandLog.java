package carpet.command;

import carpet.logging.LogChannel;
import carpet.logging.LoggerRegistry;
import carpet.util.FakePlayerController;
import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvent;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;
import net.minecraft.ServerPlayer;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class CommandLog extends CommandBase {

    @Override
    public String getCommandName() {
        return "log";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.log.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            separator(sender);
            send(sender, "commands.carpet.log.header");
            Map<LogChannel, String> subscriptions = LoggerRegistry.subscriptions(sender.getCommandSenderName());
            for (LogChannel channel : Arrays.stream(LogChannel.values()).sorted(Comparator.comparing(Enum::name)).toList()) {
                String status = subscriptions.get(channel);
                TextComponent options = TextComponent.literal("");
                if (channel.options.isEmpty()) {
                    options.append(status == null ? subscribeOption(channel, "default", false)
                            : TextComponent.translatable("carpet.state.enabled").withStyle(style -> style.withColor(TextColor.parse("green"))));
                } else {
                    if (status != null && !channel.options.contains(status)) {
                        options.append(subscribeOption(channel, status, true));
                    }
                    for (String option : channel.options) {
                        if (!options.getSiblings().isEmpty()) options.append(TextComponent.literal(" "));
                        options.append(subscribeOption(channel, option, option.equals(status)));
                    }
                }
                if (status != null) {
                    String command = "/log " + channel.name() + " clear";
                    options.append(TextComponent.literal(" ")).append(TextComponent.translatable("commands.carpet.log.unsubscribe")
                            .withStyle(style -> style.withColor(TextColor.parse("red"))
                                    .withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, command))
                                    .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                            TextComponentSerializer.toJsonElement(TextComponent.literal(command))))));
                }
                sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.log.entry",
                        TextComponent.translatable("carpet.log.channel." + channel.name()), channel.name(), options)));
            }
            return;
        }
        boolean clear = "clear".equalsIgnoreCase(args[0]);
        LogChannel channel = null;
        if (!clear) {
            try {
                channel = LogChannel.valueOf(args[0]);
            } catch (IllegalArgumentException ignored) {
                send(sender, getCommandUsage(sender));
                return;
            }
        }
        boolean unsubscribe = clear || args.length > 1 && "clear".equalsIgnoreCase(args[1]);
        int targetIndex = clear ? 1 : 2;
        if (args.length > targetIndex + 1) {
            send(sender, getCommandUsage(sender));
            return;
        }
        String target = args.length > targetIndex ? args[targetIndex] : sender.getCommandSenderName();
        if (!target.equalsIgnoreCase(sender.getCommandSenderName()) && !FakePlayerController.isAdministrator(sender)) {
            send(sender, "commands.carpet.log.admin");
            return;
        }
        if (args.length <= targetIndex && !(sender instanceof ServerPlayer)) {
            send(sender, "commands.carpet.log.player");
            return;
        }
        if (unsubscribe) {
            LoggerRegistry.unsubscribe(target, channel);
            send(sender, "commands.carpet.log.cleared", target, createFromTranslationKey(clear ? "carpet.all" : "carpet.log.channel." + channel.name()));
            return;
        }
        String option = args.length > 1 ? args[1] : channel.defaultOption;
        if (!channel.accepts(option)) {
            send(sender, getCommandUsage(sender));
            return;
        }
        boolean enabled;
        if (args.length == 1) {
            enabled = LoggerRegistry.toggle(target, channel);
        } else {
            LoggerRegistry.subscribe(target, channel, option);
            enabled = true;
        }
        send(sender, enabled ? "commands.carpet.log.on" : "commands.carpet.log.off", target, createFromTranslationKey("carpet.log.channel." + channel.name()));
    }

    private static TextComponent subscribeOption(LogChannel channel, String option, boolean selected) {
        TextComponent label = channel.options.isEmpty() ? TextComponent.translatable("commands.carpet.log.subscribe")
                : TextComponent.translatable("commands.carpet.log.option", channel.displayOption(option));
        label.withStyle(style -> style.withColor(TextColor.parse(selected ? "green" : "gray")));
        if (!selected) {
            String command = "/log " + channel.name() + " " + option;
            label.withStyle(style -> style.withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, command))
                    .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                            TextComponentSerializer.toJsonElement(TextComponent.literal(command)))));
        }
        return label;
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            List<String> names = new ArrayList<>(Arrays.stream(LogChannel.values()).map(Enum::name).toList());
            names.add("clear");
            return complete(args[0], names.toArray(new String[0]));
        }
        if ("clear".equalsIgnoreCase(args[0]) && args.length == 2) {
            return targets(sender, args[1]);
        }
        try {
            LogChannel channel = LogChannel.valueOf(args[0]);
            if (args.length == 2) {
                List<String> options = new ArrayList<>(channel.options);
                if (options.isEmpty()) {
                    options.add("default");
                }
                options.add("clear");
                return complete(args[1], options.toArray(new String[0]));
            }
            return args.length == 3 ? targets(sender, args[2]) : List.of();
        } catch (IllegalArgumentException ignored) {
            return List.of();
        }
    }

    private static List<String> targets(ICommandSender sender, String token) {
        return complete(token, FakePlayerController.isAdministrator(sender) ? MinecraftServer.getServer().getAllUsernames()
                : new String[] {sender.getCommandSenderName()});
    }
}
