package carpet.command;

import carpet.config.CarpetConfig;
import carpet.util.FakePlayerController;
import carpet.util.DrawContext;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;
import net.minecraft.IInventory;
import net.minecraft.MathHelper;
import net.minecraft.TileEntity;
import net.minecraft.Vec3;
import net.minecraft.WorldServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.send;

public class CommandDraw extends CommandBase {

    public static final List<String> SHAPES = List.of("sphere", "ball", "diamond", "pyramid", "cone", "cylinder", "cuboid");

    @Override
    public String getCommandName() {
        return "draw";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.draw.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender.getEntityWorld() instanceof WorldServer world) || args.length < 6 || !SHAPES.contains(args[0].toLowerCase(Locale.ROOT))) {
            send(sender, getCommandUsage(sender));
            return;
        }
        try {
            String shape = args[0].toLowerCase(Locale.ROOT);
            Vec3 center = CommandCoordinates.parsePosition(sender, args, 1);
            if (center == null) throw new IllegalArgumentException("Invalid coordinates");
            int x = MathHelper.floor_double(center.xCoord);
            int y = MathHelper.floor_double(center.yCoord);
            int z = MathHelper.floor_double(center.zCoord);
            int radius = Integer.parseInt(args[4]);
            int height = 1;
            boolean pyramid = shape.equals("pyramid") || shape.equals("cone");
            boolean prism = shape.equals("cylinder") || shape.equals("cuboid");
            int blockIndex = pyramid ? 8 : prism ? 7 : 5;
            if (args.length <= blockIndex || radius < 1) throw new IllegalArgumentException("Invalid shape arguments");
            if (pyramid || prism) height = Integer.parseInt(args[5]);
            String pointing = pyramid ? args[6].toLowerCase(Locale.ROOT) : "up";
            String axis = pyramid ? args[7].toLowerCase(Locale.ROOT) : prism ? args[6].toLowerCase(Locale.ROOT) : "y";
            if (height < 1 || !List.of("x", "y", "z").contains(axis) || !List.of("up", "down").contains(pointing)) throw new IllegalArgumentException("Invalid shape arguments");
            List<String> specs = CommandBlockSpec.tokens(String.join(" ", Arrays.copyOfRange(args, blockIndex, args.length)));
            if (specs.size() != 1 && !(specs.size() == 3 && specs.get(1).equals("replace"))) throw new IllegalArgumentException("Invalid block arguments");
            CommandBlockSpec block = CommandBlockSpec.parse(specs.get(0), false);
            CommandBlockSpec filter = specs.size() == 3 ? CommandBlockSpec.parse(specs.get(2), true) : null;
            long reach = Math.max((long) radius + 1, height);
            if (Math.abs((long) x) + reach >= 30000000 || Math.abs((long) z) + reach >= 30000000 || y < 0 || y >= 256) throw new IllegalArgumentException("Outside world bounds");
            List<Position> changed = new ArrayList<>();
            if (pyramid || prism) {
                for (int offset = 0; offset < height; offset++) {
                    double r = radius + 0.5;
                    if (pyramid) r = pointing.equals("up") ? r - r * offset / height - 1 : r * offset / height;
                    int extent = (int) Math.floor(r);
                    for (int a = -extent; a <= extent; a++) {
                        for (int b = -extent; b <= extent; b++) {
                            if ((shape.equals("pyramid") || shape.equals("cuboid")) || (double) a * a + (double) b * b <= r * r) {
                                int dx = axis.equals("x") ? offset : axis.equals("y") ? a : b;
                                int dy = axis.equals("x") ? a : axis.equals("y") ? offset : a;
                                int dz = axis.equals("x") ? b : axis.equals("y") ? b : offset;
                                place(world, x + dx, y + dy, z + dz, block, filter, changed);
                            }
                        }
                    }
                }
            } else {
                double squared = (radius + 0.5) * (radius + 0.5);
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dy = -radius; dy <= radius; dy++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            if (shape.equals("diamond")) {
                                if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != radius - 1) continue;
                            } else {
                                double distance = (double) dx * dx + (double) dy * dy + (double) dz * dz;
                                if (distance > squared) continue;
                                if (shape.equals("sphere") && distance + 2 * Math.abs(dx) + 1 <= squared
                                        && distance + 2 * Math.abs(dy) + 1 <= squared && distance + 2 * Math.abs(dz) + 1 <= squared) continue;
                            }
                            place(world, x + dx, y + dy, z + dz, block, filter, changed);
                        }
                    }
                }
            }
            if (CarpetConfig.fillUpdates.getBooleanValue()) {
                for (Position position : changed) world.notifyBlocksOfNeighborChange(position.x, position.y, position.z, block.id());
            }
            send(sender, "commands.carpet.draw.done", changed.size());
        } catch (IllegalArgumentException error) {
            send(sender, "commands.carpet.draw.invalid", error.getMessage());
        }
    }

    private static void place(WorldServer world, int x, int y, int z, CommandBlockSpec block, CommandBlockSpec filter, List<Position> changed) {
        if (y < 0 || y >= 256 || filter != null && !filter.matches(world, x, y, z)) return;
        boolean previous = DrawContext.skipUpdates();
        DrawContext.setSkipUpdates(!CarpetConfig.fillUpdates.getBooleanValue());
        try {
            if (world.getBlockId(x, y, z) == block.id() && world.getBlockMetadata(x, y, z) == block.metadata()) {
                if (block.applyTag(world.getBlockTileEntity(x, y, z), x, y, z)) {
                    world.markBlockForUpdate(x, y, z);
                    changed.add(new Position(x, y, z));
                }
                return;
            }
            TileEntity old = world.getBlockTileEntity(x, y, z);
            if (old instanceof IInventory inventory) {
                for (int slot = 0; slot < inventory.getSizeInventory(); slot++) inventory.setInventorySlotContents(slot, null);
            }
            boolean placed = world.setBlock(x, y, z, block.id(), block.metadata(), 2);
            boolean tagged = block.applyTag(world.getBlockTileEntity(x, y, z), x, y, z);
            if (placed || tagged) {
                world.markBlockForUpdate(x, y, z);
                changed.add(new Position(x, y, z));
            }
        } finally {
            DrawContext.setSkipUpdates(previous);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        String input = String.join(" ", args);
        List<String> tokens;
        try {
            tokens = CommandBlockSpec.tokens(input);
        } catch (IllegalArgumentException error) {
            return List.of();
        }
        if (input.endsWith(" ") || input.isEmpty()) tokens.add("");
        args = tokens.toArray(String[]::new);
        if (args.length == 1) return complete(args[0], SHAPES.toArray(String[]::new));
        if (args.length >= 2 && args.length <= 4) return complete(args[args.length - 1], "~");
        boolean pyramid = List.of("pyramid", "cone").contains(args[0].toLowerCase(Locale.ROOT));
        boolean prism = List.of("cylinder", "cuboid").contains(args[0].toLowerCase(Locale.ROOT));
        if (args.length == 5 || (pyramid || prism) && args.length == 6) return complete(args[args.length - 1], "1", "5", "10");
        if (pyramid && args.length == 7) return complete(args[6], "up", "down");
        if (pyramid && args.length == 8 || prism && args.length == 7) return complete(args[args.length - 1], "x", "y", "z");
        int blockIndex = pyramid ? 8 : prism ? 7 : 5;
        if (args.length == blockIndex + 1 || args.length == blockIndex + 3 && args[blockIndex + 1].equals("replace")) {
            return complete(args[args.length - 1], CommandBlockSpec.names().toArray(String[]::new));
        }
        return args.length == blockIndex + 2 ? complete(args[args.length - 1], "replace") : List.of();
    }

    private record Position(int x, int y, int z) {

    }
}
