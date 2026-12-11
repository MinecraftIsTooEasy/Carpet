package carpet.command;

import net.minecraft.ChunkCoordinates;
import net.minecraft.EntityPlayer;
import net.minecraft.ICommandSender;
import net.minecraft.Vec3;
import net.minecraft.WorldServer;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class CommandCoordinates {

    static WorldServer dimension(String input) {
        String name = input.toLowerCase(Locale.ROOT).replace("minecraft:", "");
        Integer id = switch (name) {
            case "overworld" -> 0;
            case "nether" -> -1;
            case "end", "the_end" -> 1;
            case "underworld" -> -2;
            default -> {
                try {
                    yield Integer.parseInt(name);
                } catch (NumberFormatException error) {
                    yield null;
                }
            }
        };
        if (id == null) return null;
        for (WorldServer world : MinecraftServer.getServer().worldServers) {
            if (world != null && world.provider.dimensionId == id) return world;
        }
        return null;
    }

    static List<String> complete(String token, String... options) {
        String lower = token.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(option);
            }
        }
        return matches;
    }

    static Double parseCoordinate(String token, Double base) {
        if (token.isEmpty()) {
            return null;
        }
        try {
            if (token.startsWith("~")) {
                if (base == null) {
                    return null;
                }
                double value = base + (token.length() == 1 ? 0 : Double.parseDouble(token.substring(1)));
                return Double.isFinite(value) ? value : null;
            }
            double value = Double.parseDouble(token);
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    static Vec3 currentPosition(ICommandSender sender) {
        if (sender instanceof EntityPlayer player) {
            return Vec3.createVectorHelper(player.posX, player.posY, player.posZ);
        }
        ChunkCoordinates coordinates = sender.getPlayerCoordinates();
        return coordinates == null ? null : Vec3.createVectorHelper(coordinates.posX, coordinates.posY, coordinates.posZ);
    }

    static Vec3 parsePosition(ICommandSender sender, String[] args, int start) {
        Vec3 origin = currentPosition(sender);
        Double x = parseCoordinate(args[start], origin == null ? null : origin.xCoord);
        Double y = parseCoordinate(args[start + 1], origin == null ? null : origin.yCoord);
        Double z = parseCoordinate(args[start + 2], origin == null ? null : origin.zCoord);
        return x == null || y == null || z == null ? null : Vec3.createVectorHelper(x, y, z);
    }
}
