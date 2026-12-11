package carpet.command;

import carpet.util.FakePlayerController;
import carpet.logging.LogChannel;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import moddedmite.rustedironcore.api.event.events.CommandRegisterEvent;
import net.minecraft.ICommand;
import net.minecraft.ICommandSender;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public class CarpetCommandSuggestions {

    public static void register(CommandRegisterEvent event, CommandPlayer player, CommandTick tick, CommandTickHealth health,
                                CommandDistance distance, CommandInfo info) {
        register(event, player, name -> playerTree(name, player));
        register(event, tick, name -> tickTree(name, tick));
        register(event, health, name -> literal(name).executes(context -> 1)
                .then(argument("ticks", IntegerArgumentType.integer(1)).suggests(legacy(health)).executes(context -> 1)));
        register(event, distance, name -> literal(name)
                .then(literal("from").executes(context -> 1).then(coordinates(distance,
                        literal("to").executes(context -> 1).then(coordinates(distance)))))
                .then(literal("to").executes(context -> 1).then(coordinates(distance))));
        register(event, info, name -> literal(name).then(literal("block").then(coordinates(info,
                literal("grep").then(argument("regexp", StringArgumentType.greedyString()).executes(context -> 1))))));
    }

    public static void registerDiagnostics(CommandRegisterEvent event, CommandProfile profile, CommandSpawn spawn,
                                           CommandLog log, CommandCounter counter) {
        LiteralArgumentBuilder<ICommandSender> profiler = literal("profile").executes(context -> 1);
        for (String mode : List.of("health", "entities")) {
            profiler.then(literal(mode).executes(context -> 1).then(argument("ticks", IntegerArgumentType.integer(20, 24000))
                    .suggests(legacy(profile)).executes(context -> 1)));
        }
        event.registerSuggestionTree(profiler.requires(profile::canCommandSenderUseCommand));
        LiteralArgumentBuilder<ICommandSender> tracking = literal("tracking").executes(context -> 1)
                .then(literal("start").executes(context -> 1).then(region(spawn)))
                .then(literal("stop").executes(context -> 1));
        LiteralArgumentBuilder<ICommandSender> entities = literal("entities").executes(context -> 1);
        LiteralArgumentBuilder<ICommandSender> rates = literal("rates").executes(context -> 1).then(literal("reset").executes(context -> 1));
        for (String type : List.of("monster", "animal", "ambient", "aquatic")) {
            tracking.then(literal(type).executes(context -> 1));
            entities.then(literal(type).executes(context -> 1).then(literal("all").executes(context -> 1)));
            rates.then(literal(type).then(argument("rounds", IntegerArgumentType.integer(0)).suggests(legacy(spawn)).executes(context -> 1)));
        }
        event.registerSuggestionTree(literal("spawn").requires(spawn::canCommandSenderUseCommand).executes(context -> 1)
                .then(literal("mobcaps").executes(context -> 1).then(argument("dimension", new CommandTokenArgumentType())
                        .suggests(legacy(spawn)).executes(context -> 1))
                        .then(literal("set").then(argument("cap", IntegerArgumentType.integer(1, 1400)).suggests(legacy(spawn)).executes(context -> 1))))
                .then(literal("list").then(coordinates(spawn)))
                .then(rates)
                .then(literal("mocking").then(literal("true").executes(context -> 1)).then(literal("false").executes(context -> 1)))
                .then(tracking).then(entities)
                .then(literal("test").executes(context -> 1).then(argument("ticks", IntegerArgumentType.integer(10))
                        .suggests(legacy(spawn)).executes(context -> 1)
                        .then(argument("counter", new CommandTokenArgumentType()).suggests(legacy(spawn)).executes(context -> 1)))));

        LiteralArgumentBuilder<ICommandSender> logger = literal("log").executes(context -> 1)
                .then(literal("clear").executes(context -> 1).then(logTarget(log)));
        for (LogChannel channel : LogChannel.values()) {
            logger.then(literal(channel.name()).executes(context -> 1)
                    .then(literal("clear").executes(context -> 1).then(logTarget(log)))
                    .then(argument("option", new CommandTokenArgumentType()).suggests(legacy(log)).executes(context -> 1)
                            .then(logTarget(log))));
        }
        event.registerSuggestionTree(logger.requires(log::canCommandSenderUseCommand));
        LiteralArgumentBuilder<ICommandSender> counters = literal("counter").executes(context -> 1)
                .then(literal("reset").requires(FakePlayerController::isAdministrator).executes(context -> 1));
        for (String color : LogChannel.counter.options) {
            counters.then(literal(color).executes(context -> 1)
                    .then(literal("realtime").executes(context -> 1))
                    .then(literal("reset").requires(FakePlayerController::isAdministrator).executes(context -> 1)));
        }
        event.registerSuggestionTree(counters.requires(counter::canCommandSenderUseCommand));
    }

    public static void registerRemaining(CommandRegisterEvent event, CommandCarpet rules, CommandDraw draw,
                                         CommandPerimeterInfo perimeter, CommandTrack track) {
        event.registerSuggestionTree(literal("carpet").requires(rules::canCommandSenderUseCommand).executes(context -> 1)
                .then(literal("list").executes(context -> 1).then(argument("filter", new CommandTokenArgumentType()).suggests(legacy(rules)).executes(context -> 1)))
                .then(literal("setDefault").then(argument("rule", new CommandTokenArgumentType()).suggests(legacy(rules))
                        .then(argument("value", StringArgumentType.greedyString()).suggests(legacy(rules)).executes(context -> 1))))
                .then(literal("removeDefault").then(argument("rule", new CommandTokenArgumentType()).suggests(legacy(rules)).executes(context -> 1)))
                .then(argument("rule", new CommandTokenArgumentType()).suggests(legacy(rules)).executes(context -> 1)
                        .then(argument("value", StringArgumentType.greedyString()).suggests(legacy(rules)).executes(context -> 1))));
        event.registerSuggestionTree(literal("track").requires(track::canCommandSenderUseCommand)
                .then(literal("villager").then(literal("iron_golem_spawning").executes(context -> 1))
                        .then(literal("breeding").executes(context -> 1)).then(literal("clear").executes(context -> 1))));
        event.registerSuggestionTree(literal("perimeterinfo").requires(perimeter::canCommandSenderUseCommand).executes(context -> 1)
                .then(relative("x", Double.MAX_VALUE, perimeter).then(relative("y", Double.MAX_VALUE, perimeter)
                        .then(relative("z", Double.MAX_VALUE, perimeter).executes(context -> 1)
                                .then(argument("mob", new CommandTokenArgumentType()).suggests(legacy(perimeter)).executes(context -> 1))))));
        LiteralArgumentBuilder<ICommandSender> drawing = literal("draw").requires(draw::canCommandSenderUseCommand);
        for (String shape : CommandDraw.SHAPES) {
            RequiredArgumentBuilder<ICommandSender, Integer> radius = argument("radius", IntegerArgumentType.integer(1));
            radius.suggests(legacy(draw));
            if (List.of("pyramid", "cone", "cylinder", "cuboid").contains(shape)) {
                RequiredArgumentBuilder<ICommandSender, Integer> height = argument("height", IntegerArgumentType.integer(1));
                height.suggests(legacy(draw));
                if (List.of("pyramid", "cone").contains(shape)) {
                    height.then(literal("up").then(drawAxis(draw))).then(literal("down").then(drawAxis(draw)));
                } else {
                    height.then(drawAxis(draw));
                }
                radius.then(height);
            } else {
                radius.then(drawBlock(draw));
            }
            drawing.then(literal(shape).then(relative("x", Double.MAX_VALUE, draw).then(relative("y", Double.MAX_VALUE, draw)
                    .then(relative("z", Double.MAX_VALUE, draw).then(radius)))));
        }
        event.registerSuggestionTree(drawing);
    }

    private static RequiredArgumentBuilder<ICommandSender, String> drawAxis(CommandDraw command) {
        return argument("axis", new CommandTokenArgumentType()).suggests(legacy(command)).then(drawBlock(command));
    }

    private static RequiredArgumentBuilder<ICommandSender, String> drawBlock(CommandDraw command) {
        return argument("block", new BlockSpecArgumentType()).suggests(legacy(command)).executes(context -> 1)
                .then(literal("replace").then(argument("filter", new BlockSpecArgumentType()).suggests(legacy(command)).executes(context -> 1)));
    }

    private static RequiredArgumentBuilder<ICommandSender, String> logTarget(CommandLog command) {
        return argument("player", new CommandTokenArgumentType()).requires(FakePlayerController::isAdministrator)
                .suggests(legacy(command)).executes(context -> 1);
    }

    private static RequiredArgumentBuilder<ICommandSender, String> region(ICommand command) {
        return relative("x1", Double.MAX_VALUE, command).then(relative("y1", Double.MAX_VALUE, command)
                .then(relative("z1", Double.MAX_VALUE, command).then(relative("x2", Double.MAX_VALUE, command)
                        .then(relative("y2", Double.MAX_VALUE, command).then(relative("z2", Double.MAX_VALUE, command).executes(context -> 1))))));
    }

    private static void register(CommandRegisterEvent event, ICommand command,
                                 Function<String, LiteralArgumentBuilder<ICommandSender>> tree) {
        event.registerSuggestionTree(tree.apply(command.getCommandName()).requires(command::canCommandSenderUseCommand));
        List<?> aliases = command.getCommandAliases();
        if (aliases == null) {
            return;
        }
        for (Object alias : aliases) {
            event.registerSuggestionTree(tree.apply(alias.toString()).requires(command::canCommandSenderUseCommand));
        }
    }

    private static LiteralArgumentBuilder<ICommandSender> playerTree(String name, CommandPlayer command) {
        LiteralArgumentBuilder<ICommandSender> root = literal(name);
        RequiredArgumentBuilder<ICommandSender, String> target = argument("name", new FakePlayerNameArgumentType()).suggests(legacy(command));
        addBulkActions(target);
        target.then(literal("spawn").executes(context -> 1).then(spawnPosition(command))
                .then(literal("at").then(spawnPosition(command))).then(spawnIn(command)));
        target.then(literal("shadow").executes(context -> 1));
        LiteralArgumentBuilder<ICommandSender> wildcard = literal("*");
        addBulkActions(wildcard);
        root.then(wildcard);
        for (String action : List.of("stop", "sneak", "unsneak", "sprint", "unsprint", "dismount")) {
            target.then(literal(action).executes(context -> 1));
        }
        for (String action : List.of("attack", "use", "jump", "drop", "dropStack")) {
            LiteralArgumentBuilder<ICommandSender> branch = literal(action).executes(context -> 1)
                    .then(literal("once").executes(context -> 1))
                    .then(literal("continuous").executes(context -> 1))
                    .then(literal("interval").then(argument("ticks", IntegerArgumentType.integer(1))
                            .suggests(legacy(command)).executes(context -> 1)));
            if (action.equals("drop") || action.equals("dropStack")) {
                branch.then(literal("all").executes(context -> 1)).then(literal("mainhand").executes(context -> 1))
                        .then(argument("slot", IntegerArgumentType.integer(0, 39)).suggests(legacy(command)).executes(context -> 1));
            }
            target.then(branch);
        }
        target.then(literal("hotbar")
                .then(argument("slot", IntegerArgumentType.integer(1, 9)).suggests(legacy(command)).executes(context -> 1)));
        LiteralArgumentBuilder<ICommandSender> move = literal("move").executes(context -> 1);
        for (String direction : List.of("forward", "backward", "left", "right", "stop")) {
            move.then(literal(direction).executes(context -> 1));
        }
        target.then(move);
        target.then(literal("mount").executes(context -> 1).then(literal("anything").executes(context -> 1)));

        LiteralArgumentBuilder<ICommandSender> look = literal("look").executes(context -> 1);
        for (String direction : List.of("north", "south", "east", "west", "up", "down")) {
            look.then(literal(direction).executes(context -> 1));
        }
        look.then(literal("at").then(coordinates(command))).then(rotation(command));
        target.then(look);
        LiteralArgumentBuilder<ICommandSender> turn = literal("turn");
        for (String direction : List.of("left", "right", "back")) {
            turn.then(literal(direction).executes(context -> 1));
        }
        target.then(turn.then(rotation(command)));
        root.then(target);

        // Keep the global list command while allowing an existing fake named "list" to be managed.
        LiteralArgumentBuilder<ICommandSender> list = literal("list").executes(context -> 1);
        target.getArguments().forEach(list::then);
        return root.then(list);
    }

    private static RequiredArgumentBuilder<ICommandSender, String> spawnPosition(CommandPlayer command) {
        return relative("x", Double.MAX_VALUE, command).then(relative("y", Double.MAX_VALUE, command)
                .then(relative("z", Double.MAX_VALUE, command).executes(context -> 1).then(spawnIn(command))
                        .then(literal("facing").then(relative("yaw", Float.MAX_VALUE / 2, command)
                                .then(relative("pitch", Float.MAX_VALUE / 2, command).executes(context -> 1).then(spawnIn(command)))))));
    }

    private static LiteralArgumentBuilder<ICommandSender> spawnIn(CommandPlayer command) {
        LiteralArgumentBuilder<ICommandSender> in = literal("in");
        for (String mode : List.of("survival", "creative", "adventure")) {
            in.then(literal(mode).requires(FakePlayerController::isAdministrator).executes(context -> 1));
        }
        in.then(argument("dimension", new CommandTokenArgumentType()).suggests(legacy(command)).executes(context -> 1)
                .then(literal("in").requires(FakePlayerController::isAdministrator)
                        .then(literal("survival").executes(context -> 1)).then(literal("creative").executes(context -> 1))
                        .then(literal("adventure").executes(context -> 1))));
        return in;
    }

    private static void addBulkActions(ArgumentBuilder<ICommandSender, ?> target) {
        for (String action : List.of("kill", "remove", "pos", "position")) {
            target.then(literal(action).executes(context -> 1));
        }
        LiteralArgumentBuilder<ICommandSender> invincible = literal("invincible")
                .requires(FakePlayerController::isAdministrator).executes(context -> 1);
        for (String mode : List.of("on", "off", "true", "false", "1", "0")) {
            invincible.then(literal(mode).executes(context -> 1));
        }
        target.then(invincible);
    }

    private static RequiredArgumentBuilder<ICommandSender, String> coordinates(ICommand command) {
        return coordinates(command, null);
    }

    private static RequiredArgumentBuilder<ICommandSender, String> coordinates(ICommand command, LiteralArgumentBuilder<ICommandSender> next) {
        RequiredArgumentBuilder<ICommandSender, String> z = relative("z", Double.MAX_VALUE, command).executes(context -> 1);
        if (next != null) {
            z.then(next);
        }
        return relative("x", Double.MAX_VALUE, command).then(relative("y", Double.MAX_VALUE, command).then(z));
    }

    private static RequiredArgumentBuilder<ICommandSender, String> rotation(ICommand command) {
        return relative("yaw", Float.MAX_VALUE / 2, command)
                .then(relative("pitch", Float.MAX_VALUE / 2, command).executes(context -> 1));
    }

    private static RequiredArgumentBuilder<ICommandSender, String> relative(String name, double maxMagnitude, ICommand command) {
        return argument(name, new RelativeDoubleArgumentType(maxMagnitude)).suggests(legacy(command));
    }

    private static LiteralArgumentBuilder<ICommandSender> tickTree(String name, CommandTick command) {
        LiteralArgumentBuilder<ICommandSender> root = literal(name).executes(context -> 1);
        LiteralArgumentBuilder<ICommandSender> freeze = literal("freeze").executes(context -> 1);
        LiteralArgumentBuilder<ICommandSender> sync = literal("sync").executes(context -> 1);
        for (String mode : List.of("on", "off", "status")) {
            freeze.then(literal(mode).executes(context -> 1));
            sync.then(literal(mode).executes(context -> 1));
        }
        root.then(freeze);
        root.then(literal("step").executes(context -> 1).then(argument("ticks", IntegerArgumentType.integer(1))
                .suggests(legacy(command)).executes(context -> 1)));
        root.then(literal("health").executes(context -> 1).then(argument("ticks", IntegerArgumentType.integer(1))
                .suggests(legacy(command)).executes(context -> 1)));
        root.then(literal("rate").executes(context -> 1).then(argument("rate", DoubleArgumentType.doubleArg(Double.MIN_VALUE))
                .suggests(legacy(command)).executes(context -> 1)));
        root.then(literal("clientrate").executes(context -> 1)
                .then(literal("status").executes(context -> 1)).then(sync)
                .then(argument("speed", DoubleArgumentType.doubleArg(Double.MIN_VALUE)).suggests(legacy(command)).executes(context -> 1)));
        root.then(literal("warp").executes(context -> 1).then(argument("ticks", IntegerArgumentType.integer(0))
                .suggests(legacy(command)).executes(context -> 1)
                .then(argument("command", StringArgumentType.greedyString()).executes(context -> 1))));
        return root;
    }

    private static SuggestionProvider<ICommandSender> legacy(ICommand command) {
        return (context, builder) -> {
            if (!command.canCommandSenderUseCommand(context.getSource())) {
                return builder.buildFuture();
            }
            String[] input = context.getInput().split(" ", -1);
            List<?> options = command.addTabCompletionOptions(context.getSource(), Arrays.copyOfRange(input, 1, input.length));
            if (options != null) {
                for (Object option : options) {
                    builder.suggest(option.toString());
                }
            }
            return builder.buildFuture();
        };
    }

    private static LiteralArgumentBuilder<ICommandSender> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private static <T> RequiredArgumentBuilder<ICommandSender, T> argument(String name, ArgumentType<T> type) {
        return RequiredArgumentBuilder.argument(name, type);
    }
}
