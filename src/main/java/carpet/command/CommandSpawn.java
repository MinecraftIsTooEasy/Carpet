package carpet.command;

import carpet.util.FakePlayerController;
import carpet.util.SpawnReporter;
import carpet.util.SpawnControl;
import carpet.util.SpawnDiagnostics;
import carpet.util.HopperCounters;
import carpet.util.TickController;
import carpet.logging.LogChannel;
import net.minecraft.CommandBase;
import net.minecraft.EnumCreatureType;
import net.minecraft.ICommandSender;
import net.minecraft.MathHelper;
import net.minecraft.Vec3;
import net.minecraft.WorldServer;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.Locale;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class CommandSpawn extends CommandBase {

    @Override
    public String getCommandName() {
        return "spawn";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.spawn.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        WorldServer world = sender.getEntityWorld() instanceof WorldServer serverWorld ? serverWorld : MinecraftServer.getServer().worldServerForDimension(0);
        if ("list".equalsIgnoreCase(args.length == 0 ? "" : args[0]) && args.length == 4) {
            Vec3 position = CommandCoordinates.parsePosition(sender, args, 1);
            if (!valid(position)) {
                send(sender, "commands.carpet.coordinate.invalid");
            } else {
                SpawnDiagnostics.report(sender, world, MathHelper.floor_double(position.xCoord), MathHelper.floor_double(position.yCoord), MathHelper.floor_double(position.zCoord));
            }
            return;
        }
        if (args.length == 2 && "mocking".equalsIgnoreCase(args[0]) && List.of("true", "false").contains(args[1].toLowerCase(Locale.ROOT))) {
            SpawnControl.setMocking(Boolean.parseBoolean(args[1]));
            send(sender, "commands.carpet.spawn.mocking", createFromTranslationKey(SpawnControl.isMocking() ? "carpet.state.enabled" : "carpet.state.disabled"));
            return;
        }
        if (args.length > 0 && "rates".equalsIgnoreCase(args[0])) {
            if (args.length == 1 || args.length == 2 && "reset".equalsIgnoreCase(args[1])) {
                if (args.length == 2) SpawnControl.resetRates();
                for (EnumCreatureType type : EnumCreatureType.values()) {
                    send(sender, "commands.carpet.spawn.round_rate", createFromTranslationKey("carpet.spawn_group." + type.name()), SpawnControl.rounds(type));
                }
                return;
            }
            if (args.length == 3 && type(args[1]) != null) {
                try {
                    int rounds = Integer.parseInt(args[2]);
                    if (rounds >= 0) {
                        SpawnControl.setRounds(type(args[1]), rounds);
                        send(sender, "commands.carpet.spawn.round_rate", createFromTranslationKey("carpet.spawn_group." + type(args[1]).name()), rounds);
                        return;
                    }
                } catch (NumberFormatException ignored) {
                    // Use the command usage below.
                }
            }
        }
        if (args.length == 3 && "mobcaps".equalsIgnoreCase(args[0]) && "set".equalsIgnoreCase(args[1])) {
            try {
                int cap = Integer.parseInt(args[2]);
                if (cap >= 1 && cap <= 1400) {
                    SpawnControl.setHostileCap(cap);
                    send(sender, "commands.carpet.spawn.cap_set", cap);
                    return;
                }
            } catch (NumberFormatException ignored) {
                // Use the command usage below.
            }
        }
        if (args.length == 0 || List.of("mobcaps", "entities").contains(args[0].toLowerCase(Locale.ROOT)) && args.length == 1) {
            SpawnReporter.reportCaps(sender, world);
            return;
        }
        if ("test".equalsIgnoreCase(args[0]) && args.length <= 3) {
            int ticks = 72000;
            try {
                if (args.length > 1) {
                    ticks = Integer.parseInt(args[1]);
                }
            } catch (NumberFormatException ignored) {
                ticks = 0;
            }
            if (ticks < 10 || args.length == 3 && !LogChannel.counter.options.contains(args[2])) {
                send(sender, getCommandUsage(sender));
                return;
            }
            SpawnReporter.stop();
            SpawnReporter.start(null);
            HopperCounters.reset(args.length == 3 ? args[2] : null);
            TickController.startWarp(ticks, sender, null);
            send(sender, "commands.carpet.spawn.test", ticks);
            return;
        }
        if ("mobcaps".equalsIgnoreCase(args[0]) && args.length == 2) {
            WorldServer target = CommandCoordinates.dimension(args[1]);
            if (target != null) {
                SpawnReporter.reportCaps(sender, target);
                return;
            }
        }
        if ("tracking".equalsIgnoreCase(args[0])) {
            if (args.length == 1) {
                SpawnReporter.report(sender);
                return;
            }
            if ("start".equalsIgnoreCase(args[1]) && (args.length == 2 || args.length == 8)) {
                SpawnReporter.Region region = null;
                if (args.length == 8) {
                    Vec3 from = CommandCoordinates.parsePosition(sender, args, 2);
                    Vec3 to = CommandCoordinates.parsePosition(sender, args, 5);
                    if (!valid(from) || !valid(to)) {
                        send(sender, "commands.carpet.coordinate.invalid");
                        return;
                    }
                    region = new SpawnReporter.Region(world.provider.dimensionId,
                            MathHelper.floor_double(Math.min(from.xCoord, to.xCoord)), MathHelper.floor_double(Math.min(from.yCoord, to.yCoord)), MathHelper.floor_double(Math.min(from.zCoord, to.zCoord)),
                            MathHelper.floor_double(Math.max(from.xCoord, to.xCoord)), MathHelper.floor_double(Math.max(from.yCoord, to.yCoord)), MathHelper.floor_double(Math.max(from.zCoord, to.zCoord)));
                }
                send(sender, SpawnReporter.start(region) ? "commands.carpet.spawn.started" : "commands.carpet.spawn.busy");
                return;
            }
            if (args.length == 2 && "stop".equalsIgnoreCase(args[1])) {
                SpawnReporter.report(sender);
                SpawnReporter.stop();
                send(sender, "commands.carpet.spawn.stopped");
                return;
            }
            if (args.length == 2) {
                EnumCreatureType type = type(args[1]);
                if (type != null) {
                    SpawnReporter.recent(sender, world, type);
                    return;
                }
            }
        }
        if ("entities".equalsIgnoreCase(args[0]) && (args.length == 2 || args.length == 3 && "all".equalsIgnoreCase(args[2]))) {
            EnumCreatureType type = type(args[1]);
            if (type != null) {
                SpawnReporter.entities(sender, world, type, args.length == 3);
                return;
            }
        }
        send(sender, getCommandUsage(sender));
    }

    private static boolean valid(Vec3 position) {
        return position != null && Math.abs(position.xCoord) < 30000000 && Math.abs(position.zCoord) < 30000000
                && position.yCoord >= 0 && position.yCoord < 256;
    }

    private static EnumCreatureType type(String name) {
        try {
            return EnumCreatureType.valueOf(name.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "mobcaps", "tracking", "entities", "test", "list", "mocking", "rates");
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "tracking" -> complete(args[1], "start", "stop", "monster", "animal", "ambient", "aquatic");
                case "entities" -> complete(args[1], "monster", "animal", "ambient", "aquatic");
                case "mobcaps" -> complete(args[1], "0", "-1", "1", "-2", "overworld", "nether", "end", "underworld", "set");
                case "rates" -> complete(args[1], "reset", "monster", "animal", "ambient", "aquatic");
                case "mocking" -> complete(args[1], "true", "false");
                case "test" -> complete(args[1], "1200", "24000", "72000");
                default -> List.of();
            };
        }
        if (args.length == 3 && "test".equalsIgnoreCase(args[0])) {
            return complete(args[2], LogChannel.counter.options.toArray(new String[0]));
        }
        if (args.length == 3 && "rates".equalsIgnoreCase(args[0])) return complete(args[2], "0", "1", "2", "10");
        if (args.length == 3 && "mobcaps".equalsIgnoreCase(args[0]) && "set".equalsIgnoreCase(args[1])) return complete(args[2], "70", "140");
        if (args.length >= 2 && args.length <= 4 && "list".equalsIgnoreCase(args[0])) return complete(args[args.length - 1], "~");
        if (args.length >= 3 && args.length <= 8 && "tracking".equalsIgnoreCase(args[0]) && "start".equalsIgnoreCase(args[1])) {
            return complete(args[args.length - 1], "~");
        }
        return args.length == 3 && "entities".equalsIgnoreCase(args[0]) ? complete(args[2], "all") : List.of();
    }
}
