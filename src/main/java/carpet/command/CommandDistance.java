package carpet.command;

import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextComponent;
import net.minecraft.ChatMessageComponent;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;
import net.minecraft.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.coordinates;
import static carpet.util.CommandMessages.separator;

public class CommandDistance extends CommandBase {

    private final Map<String, StartingPoint> startingPoints = new HashMap<>();

    @Override
    public String getCommandName() {
        return "distance";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.distance.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0 || sender.getEntityWorld() == null) {
            sendKey(sender, getCommandUsage(sender));
            return;
        }
        String mode = args[0].toLowerCase(Locale.ROOT);
        boolean direct = "from".equals(mode) && (args.length == 5 || args.length == 8) && "to".equalsIgnoreCase(args[4]);
        if ((!"from".equals(mode) && !"to".equals(mode)) || args.length != 1 && args.length != 4 && !direct) {
            sendKey(sender, getCommandUsage(sender));
            return;
        }
        Vec3 position = args.length == 1 ? CommandCoordinates.currentPosition(sender) : CommandCoordinates.parsePosition(sender, args, 1);
        Vec3 end = direct ? args.length == 5 ? CommandCoordinates.currentPosition(sender) : CommandCoordinates.parsePosition(sender, args, 5) : null;
        if (position == null || direct && end == null) {
            sendKey(sender, "commands.carpet.coordinate.invalid");
            return;
        }
        if (direct) {
            report(sender, position, end);
            return;
        }
        String key = sender.getCommandSenderName().toLowerCase(Locale.ROOT);
        int dimension = sender.getEntityWorld().provider.dimensionId;
        StartingPoint start = this.startingPoints.get(key);
        if ("from".equals(mode) || start == null) {
            this.startingPoints.put(key, new StartingPoint(position, dimension));
            if (start == null && "to".equals(mode)) sendKey(sender, "commands.carpet.distance.no_start");
            sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.distance.start",
                    coordinates(position.xCoord, position.yCoord, position.zCoord))));
        } else if (start.dimension() != dimension) {
            sendKey(sender, "commands.carpet.distance.dimension");
        } else {
            report(sender, start.position(), position);
        }
    }

    private static void report(ICommandSender sender, Vec3 start, Vec3 end) {
        double dx = Math.abs(start.xCoord - end.xCoord);
        double dy = Math.abs(start.yCoord - end.yCoord);
        double dz = Math.abs(start.zCoord - end.zCoord);
        double horizontal = Math.hypot(dx, dz);
        double straight = Math.hypot(horizontal, dy);
        double manhattan = dx + dy + dz;
        if (!Double.isFinite(straight) || !Double.isFinite(manhattan)) {
            sendKey(sender, "commands.carpet.coordinate.invalid");
            return;
        }
        separator(sender);
        sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.distance.header",
                coordinates(start.xCoord, start.yCoord, start.zCoord), coordinates(end.xCoord, end.yCoord, end.zCoord))));
        sendKey(sender, "commands.carpet.distance.straight", format(straight));
        sendKey(sender, "commands.carpet.distance.horizontal", format(horizontal));
        sendKey(sender, "commands.carpet.distance.manhattan", format(manhattan));
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "from", "to");
        }
        if (args.length >= 2 && args.length <= 4 && ("from".equalsIgnoreCase(args[0]) || "to".equalsIgnoreCase(args[0]))) {
            return complete(args[args.length - 1], "~");
        }
        if (args.length == 5 && "from".equalsIgnoreCase(args[0])) {
            return complete(args[4], "to");
        }
        if (args.length >= 6 && args.length <= 8 && "from".equalsIgnoreCase(args[0]) && "to".equalsIgnoreCase(args[4])) {
            return complete(args[args.length - 1], "~");
        }
        return List.of();
    }

    private static void sendKey(ICommandSender sender, String key, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(key, args));
    }

    private record StartingPoint(Vec3 position, int dimension) {

    }
}
