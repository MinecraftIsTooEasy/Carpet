package carpet.command;

import carpet.util.CarpetRules;
import carpet.util.FakePlayerController;
import fi.dy.masa.malilib.config.options.ConfigBase;
import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvent;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;

import java.util.List;
import java.util.Comparator;
import java.util.stream.Stream;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class CommandCarpet extends CommandBase {

    @Override
    public String getCommandName() {
        return "carpet";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.rules.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equals("list") && args.length <= 2) {
            String filter = args.length == 2 ? args[1] : "";
            separator(sender);
            send(sender, filter.equals("defaults") ? "commands.carpet.rules.header.saved" : args.length == 0
                    ? "commands.carpet.rules.header.modified" : "commands.carpet.rules.header");
            List<ConfigBase<?>> rules = CarpetRules.all().stream().filter(rule -> args.length == 0 ? rule.isModified()
                    : filter.equals("defaults") ? !CarpetRules.startupValue(rule).equals(CarpetRules.factoryValue(rule))
                    : CarpetRules.matches(rule, filter)).sorted(Comparator.comparing(CarpetRules::name)).toList();
            for (ConfigBase<?> rule : rules) {
                display(sender, rule, filter.equals("defaults") ? CarpetRules.startupValue(rule) : CarpetRules.value(rule), !filter.equals("defaults"));
            }
            if (rules.isEmpty()) send(sender, "commands.carpet.rules.empty");
            if (args.length == 0 || filter.isEmpty()) {
                TextComponent categories = TextComponent.literal("");
                for (String category : List.of("tick", "fakePlayer", "creative")) {
                    if (!categories.getSiblings().isEmpty()) categories.append(TextComponent.literal(" "));
                    categories.append(TextComponent.translatable("commands.carpet.rules.option",
                                    TextComponent.translatable("commands.carpet.rules.category." + category))
                            .withStyle(style -> style.withColor(TextColor.parse("aqua"))
                                    .withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, "/carpet list " + category))));
                }
                sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.rules.categories", categories)));
            }
            return;
        }
        boolean persist = args[0].equals("setDefault");
        boolean remove = args[0].equals("removeDefault");
        int offset = persist || remove ? 1 : 0;
        if (args.length <= offset || args.length > offset + 2 || persist && args.length != 3 || remove && args.length != 2) {
            send(sender, getCommandUsage(sender));
            return;
        }
        ConfigBase<?> rule = CarpetRules.find(args[offset]);
        if (rule == null) {
            send(sender, "commands.carpet.rules.unknown", args[offset]);
            return;
        }
        if (!remove && args.length == offset + 1) {
            separator(sender);
            display(sender, rule, CarpetRules.value(rule), false);
            send(sender, rule.getComment());
            TextComponent category = TextComponent.translatable("commands.carpet.rules.category." + CarpetRules.category(rule))
                    .withStyle(style -> style.withColor(TextColor.parse("aqua"))
                            .withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, "/carpet list " + CarpetRules.category(rule))));
            sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.rules.defaults",
                    displayValue(CarpetRules.factoryValue(rule)), displayValue(CarpetRules.startupValue(rule)), category)));
            sender.sendChatToPlayer(ChatComponents.create(optionButtons(rule)));
            return;
        }
        String value = remove ? CarpetRules.factoryValue(rule) : args[offset + 1];
        if (!CarpetRules.set(rule, value, persist || remove)) {
            send(sender, "commands.carpet.rules.invalid", createFromTranslationKey("config.name." + rule.getName()), value);
            return;
        }
        TextComponent result = TextComponent.translatable(remove ? "commands.carpet.rules.removed" : persist ? "commands.carpet.rules.saved" : "commands.carpet.rules.changed",
                TextComponent.translatable("config.name." + rule.getName()), displayValue(CarpetRules.value(rule)));
        if (!persist && !remove) {
            String command = "/carpet setDefault " + CarpetRules.name(rule) + " " + CarpetRules.value(rule);
            result.append(TextComponent.literal(" ")).append(TextComponent.translatable("commands.carpet.rules.save")
                    .withStyle(style -> style.withColor(TextColor.parse("aqua"))
                            .withClickEvent(new ChatClickEvent(ChatClickAction.SUGGEST_COMMAND, command))
                            .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                    TextComponentSerializer.toJsonElement(TextComponent.literal(command))))));
        }
        sender.sendChatToPlayer(ChatComponents.create(result));
    }

    private static void display(ICommandSender sender, ConfigBase<?> rule, String value, boolean options) {
        TextComponent name = TextComponent.translatable("config.name." + rule.getName())
                .withStyle(style -> style.withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, "/carpet " + CarpetRules.name(rule)))
                        .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                TextComponentSerializer.toJsonElement(TextComponent.translatable(rule.getComment())))));
        TextComponent line = TextComponent.translatable("commands.carpet.rules.entry", name, CarpetRules.name(rule),
                options ? optionButtons(rule) : displayValue(value));
        sender.sendChatToPlayer(ChatComponents.create(line));
    }

    private static TextComponent optionButtons(ConfigBase<?> rule) {
        TextComponent options = TextComponent.literal("");
        String current = CarpetRules.value(rule);
        String factory = CarpetRules.factoryValue(rule);
        for (String value : CarpetRules.suggestions(rule)) {
            if (!options.getSiblings().isEmpty()) options.append(TextComponent.literal(" "));
            boolean selected = current.equals(value);
            String color = !rule.isModified() ? "gray" : factory.equals(value) ? "dark_green" : "yellow";
            TextComponent option = TextComponent.translatable("commands.carpet.rules.option", displayValue(value))
                    .withStyle(style -> style.withColor(TextColor.parse(color)).withUnderlined(selected).withBold(selected && factory.equals(value)));
            if (!selected) {
                String command = "/carpet " + CarpetRules.name(rule) + " " + value;
                option.withStyle(style -> style.withClickEvent(new ChatClickEvent(ChatClickAction.SUGGEST_COMMAND, command))
                        .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                TextComponentSerializer.toJsonElement(TextComponent.literal(command)))));
            }
            options.append(option);
        }
        return options;
    }

    private static TextComponent displayValue(String value) {
        return value.equals("true") || value.equals("false")
                ? TextComponent.translatable(Boolean.parseBoolean(value) ? "carpet.state.enabled" : "carpet.state.disabled")
                        .withStyle(style -> style.withColor(TextColor.parse(Boolean.parseBoolean(value) ? "green" : "red")))
                : TextComponent.literal(value);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1 || args.length == 2 && List.of("setDefault", "removeDefault").contains(args[0])) {
            List<String> names = CarpetRules.all().stream().map(CarpetRules::name).toList();
            if (args.length == 1) {
                return complete(args[0], Stream.concat(names.stream(), List.of("list", "setDefault", "removeDefault").stream()).toArray(String[]::new));
            }
            return complete(args[1], names.toArray(String[]::new));
        }
        if (args.length == 2 && args[0].equals("list")) return complete(args[1], "defaults", "tick", "fakePlayer", "creative");
        int offset = args[0].equals("setDefault") ? 1 : 0;
        ConfigBase<?> rule = args.length > offset ? CarpetRules.find(args[offset]) : null;
        return rule != null && args.length == offset + 2 ? complete(args[offset + 1], CarpetRules.suggestions(rule).toArray(String[]::new)) : List.of();
    }
}
