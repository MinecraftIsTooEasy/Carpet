package carpet.command;

import carpet.inventory.FakePlayerInventory;
import carpet.helpers.EntityPlayerActionPack;
import carpet.helpers.PlayerAction;
import carpet.helpers.PlayerActionType;
import carpet.util.FakePlayerController;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkCoordinates;
import net.minecraft.Entity;
import net.minecraft.EntityBoat;
import net.minecraft.EntityHorse;
import net.minecraft.EntityMinecart;
import net.minecraft.EnumGameType;
import net.minecraft.WorldServer;
import net.minecraft.ICommand;
import net.minecraft.ICommandSender;
import net.minecraft.ServerPlayer;
import net.minecraft.Packet16BlockItemSwitch;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import static carpet.command.CommandCoordinates.complete;
import static carpet.command.CommandCoordinates.parseCoordinate;
import static carpet.util.CommandMessages.separator;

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
    public List<String> getCommandAliases() {
        return Collections.singletonList("bot");
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 1 && "list".equalsIgnoreCase(args[0])) {
            handleList(sender);
            return;
        }
        if (args.length < 2) {
            sendKey(sender, getCommandUsage(sender));
            return;
        }

        String sub = args[1].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "shadow" -> {
                if (args.length == 2) FakePlayerController.shadow(args[0], sender);
                else sendKey(sender, getCommandUsage(sender));
            }
            case "spawn" -> handleSpawn(sender, args);
            case "kill", "remove" -> {
                if (args.length != 2) {
                    sendKey(sender, "commands.carpet.player.kill.usage");
                    return;
                }
                FakePlayerController.removeFake(args[0], sender);
            }
            case "invincible" -> handleInvincible(sender, args);
            case "pos", "position" -> handlePosition(sender, args);
            case "look" -> handleLook(sender, args);
            case "turn" -> handleTurn(sender, args);
            case "attack", "use", "jump" -> handleAction(sender, args, sub);
            case "drop", "dropstack" -> handleDrop(sender, args, sub);
            case "stop", "hotbar", "move", "sneak", "unsneak", "sprint", "unsprint", "mount", "dismount" -> handleControl(sender, args, sub);
            default -> sendKey(sender, getCommandUsage(sender));
        }
    }

    private void handleSpawn(ICommandSender sender, String[] args) {
        if (args.length == 2) {
            FakePlayerController.spawnFake(args[0], sender);
            return;
        }

        int cursor = 2;
        SpawnCoordinates coordinates = null;
        Double yaw = null;
        Double pitch = null;
        WorldServer world = null;
        EnumGameType mode = null;
        try {
            if (!"in".equalsIgnoreCase(args[cursor])) {
                if ("at".equalsIgnoreCase(args[cursor])) cursor++;
                if (args.length < cursor + 3) throw new IllegalArgumentException();
                coordinates = parseSpawnCoordinates(sender, args[cursor], args[cursor + 1], args[cursor + 2]);
                if (coordinates == null) throw new IllegalArgumentException();
                cursor += 3;
            }
            if (cursor < args.length && "facing".equalsIgnoreCase(args[cursor])) {
                if (args.length < cursor + 3) throw new IllegalArgumentException();
                yaw = parseCoordinate(args[cursor + 1], sender instanceof ServerPlayer player ? (double) player.rotationYaw : 0.0D);
                pitch = parseCoordinate(args[cursor + 2], sender instanceof ServerPlayer player ? (double) player.rotationPitch : 0.0D);
                if (!validAngle(yaw) || !validAngle(pitch)) throw new IllegalArgumentException();
                cursor += 3;
            }
            if (cursor < args.length && "in".equalsIgnoreCase(args[cursor]) && cursor + 1 < args.length) {
                String value = args[cursor + 1].toLowerCase(Locale.ROOT);
                if (List.of("survival", "creative", "adventure").contains(value)) {
                    mode = EnumGameType.getByName(value);
                } else {
                    world = CommandCoordinates.dimension(value);
                    if (world == null) throw new IllegalArgumentException();
                }
                cursor += 2;
            }
            if (cursor < args.length && "in".equalsIgnoreCase(args[cursor]) && cursor + 1 < args.length && mode == null) {
                String value = args[cursor + 1].toLowerCase(Locale.ROOT);
                if (!List.of("survival", "creative", "adventure").contains(value)) throw new IllegalArgumentException();
                mode = EnumGameType.getByName(value);
                cursor += 2;
            }
            if (cursor != args.length) throw new IllegalArgumentException();
        } catch (IllegalArgumentException error) {
            sendKey(sender, "commands.carpet.player.spawn.usage");
            return;
        }
        if (mode != null && !FakePlayerController.isAdministrator(sender)) {
            sendKey(sender, "commands.carpet.player.spawn.gamemode_admin");
            return;
        }
        if (FakePlayerController.spawnFake(args[0], sender, coordinates == null ? null : coordinates.x,
                coordinates == null ? null : coordinates.y, coordinates == null ? null : coordinates.z, world, mode) && yaw != null) {
            ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
            FakePlayerController.look(fake, yaw.floatValue(), pitch.floatValue());
        }
    }

    private void handlePosition(ICommandSender sender, String[] args) {
        if (args.length != 2) {
            sendKey(sender, "commands.carpet.player.pos.usage");
            return;
        }

        FakePlayerController.reportFakePosition(args[0], sender);
    }

    private void handleLook(ICommandSender sender, String[] args) {
        if (args.length == 2) {
            FakePlayerController.copyFakeRotation(args[0], sender);
            return;
        }
        if (args.length != 3 && args.length != 4 && args.length != 6) {
            sendKey(sender, "commands.carpet.player.look.usage");
            return;
        }
        ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
        if (fake == null) {
            return;
        }
        float yaw = fake.rotationYaw;
        float pitch = fake.rotationPitch;
        if (args.length == 3) {
            switch (args[2].toLowerCase(Locale.ROOT)) {
                case "north" -> {
                    yaw = 180;
                    pitch = 0;
                }
                case "south" -> {
                    yaw = 0;
                    pitch = 0;
                }
                case "east" -> {
                    yaw = -90;
                    pitch = 0;
                }
                case "west" -> {
                    yaw = 90;
                    pitch = 0;
                }
                case "up" -> pitch = -90;
                case "down" -> pitch = 90;
                default -> {
                    sendKey(sender, "commands.carpet.player.look.usage");
                    return;
                }
            }
        } else if (args.length == 4) {
            Double parsedYaw = parseCoordinate(args[2], (double) yaw);
            Double parsedPitch = parseCoordinate(args[3], (double) pitch);
            if (!validAngle(parsedYaw) || !validAngle(parsedPitch)) {
                sendKey(sender, "commands.carpet.player.look.usage");
                return;
            }
            yaw = parsedYaw.floatValue();
            pitch = parsedPitch.floatValue();
        } else {
            Double x = parseCoordinate(args[3], fake.posX);
            Double y = parseCoordinate(args[4], fake.posY);
            Double z = parseCoordinate(args[5], fake.posZ);
            if (!"at".equalsIgnoreCase(args[2]) || x == null || y == null || z == null) {
                sendKey(sender, "commands.carpet.player.look.usage");
                return;
            }
            double dx = x - fake.posX;
            double dy = y - fake.getEyePosY();
            double dz = z - fake.posZ;
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        }
        FakePlayerController.look(fake, yaw, pitch);
        sendKey(sender, "commands.carpet.player.look.set", fake.getCommandSenderName());
    }

    private void handleTurn(ICommandSender sender, String[] args) {
        if (args.length != 3 && args.length != 4) {
            sendKey(sender, "commands.carpet.player.turn.usage");
            return;
        }
        Double yaw = args.length == 4 ? parseCoordinate(args[2], 0.0D) : switch (args[2].toLowerCase(Locale.ROOT)) {
            case "left" -> -90.0D;
            case "right" -> 90.0D;
            case "back" -> 180.0D;
            default -> null;
        };
        Double pitch = args.length == 4 ? parseCoordinate(args[3], 0.0D) : 0.0D;
        if (!validAngle(yaw) || !validAngle(pitch)) {
            sendKey(sender, "commands.carpet.player.turn.usage");
            return;
        }
        ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
        if (fake != null) {
            FakePlayerController.look(fake, fake.rotationYaw + yaw.floatValue(), fake.rotationPitch + pitch.floatValue());
            sendKey(sender, "commands.carpet.player.look.set", fake.getCommandSenderName());
        }
    }

    private static boolean validAngle(Double angle) {
        return angle != null && Math.abs(angle) <= Float.MAX_VALUE / 2;
    }

    private void handleAction(ICommandSender sender, String[] args, String sub) {
        int interval = 1;
        boolean continuous = false;
        boolean once = true;
        if (args.length == 3 && "continuous".equalsIgnoreCase(args[2])) {
            continuous = true;
            once = false;
        } else if (args.length == 4 && "interval".equalsIgnoreCase(args[2])) {
            try {
                interval = Integer.parseInt(args[3]);
            } catch (NumberFormatException ignored) {
                interval = 0;
            }
            once = false;
        } else if (args.length != 2 && !(args.length == 3 && "once".equalsIgnoreCase(args[2]))) {
            sendKey(sender, "commands.carpet.player.action.usage", sub);
            return;
        }
        if (interval < 1) {
            sendKey(sender, "commands.carpet.player.action.usage", sub);
            return;
        }
        ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
        if (fake == null) {
            return;
        }
        PlayerActionType type = switch (sub) {
            case "attack" -> PlayerActionType.ATTACK;
            case "use" -> PlayerActionType.USE;
            case "jump" -> PlayerActionType.JUMP;
            case "drop" -> PlayerActionType.DROP_ITEM;
            case "dropstack" -> PlayerActionType.DROP_STACK;
            default -> throw new IllegalArgumentException(sub);
        };
        FakePlayerController.stopEating(fake);
        FakePlayerController.getActionPack(fake).start(type, new PlayerAction(interval, continuous, once));
        sendKey(sender, "commands.carpet.player.action.set", fake.getCommandSenderName(), sub);
    }

    private void handleDrop(ICommandSender sender, String[] args, String sub) {
        if (args.length != 3 || List.of("once", "continuous", "interval").contains(args[2].toLowerCase(Locale.ROOT))) {
            handleAction(sender, args, sub);
            return;
        }
        int slot;
        try {
            slot = switch (args[2].toLowerCase(Locale.ROOT)) {
                case "all" -> -2;
                case "mainhand" -> -1;
                default -> Integer.parseInt(args[2]);
            };
        } catch (NumberFormatException ignored) {
            sendKey(sender, "commands.carpet.player.drop.usage", sub);
            return;
        }
        if (slot < 0 && !"all".equalsIgnoreCase(args[2]) && !"mainhand".equalsIgnoreCase(args[2])) {
            sendKey(sender, "commands.carpet.player.drop.usage", sub);
            return;
        }
        ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
        if (fake == null) {
            return;
        }
        if (slot >= fake.inventory.getSizeInventory()) {
            sendKey(sender, "commands.carpet.player.drop.usage", sub);
            return;
        }
        if (FakePlayerInventory.isOpen(fake) || fake.openContainer != fake.inventoryContainer || fake.inventory.getItemStack() != null) {
            sendKey(sender, "commands.carpet.player.inventory_busy");
            return;
        }
        FakePlayerController.stopEating(fake);
        EntityPlayerActionPack actions = FakePlayerController.getActionPack(fake);
        actions.pause();
        actions.drop(slot, "dropstack".equals(sub));
        sendKey(sender, "commands.carpet.player.action.set", fake.getCommandSenderName(), sub);
    }

    private void handleControl(ICommandSender sender, String[] args, String sub) {
        boolean argument = "hotbar".equals(sub) || "move".equals(sub);
        if (args.length != (argument ? 3 : 2) && !("move".equals(sub) && args.length == 2)
                && !("mount".equals(sub) && args.length == 3 && "anything".equalsIgnoreCase(args[2]))) {
            sendKey(sender, "commands.carpet.player.control.usage", sub, argument ? " <value>" : "");
            return;
        }
        int slot = -1;
        if ("hotbar".equals(sub)) {
            try {
                slot = Integer.parseInt(args[2]);
            } catch (NumberFormatException ignored) {
                // Report the same usage for nonnumeric and out-of-range slots.
            }
            if (slot < 1 || slot > 9) {
                sendKey(sender, "commands.carpet.player.hotbar.usage");
                return;
            }
        }
        String direction = "move".equals(sub) ? args.length == 2 ? "stop" : args[2].toLowerCase(Locale.ROOT) : "";
        if ("move".equals(sub) && !List.of("forward", "backward", "left", "right", "stop").contains(direction)) {
            sendKey(sender, "commands.carpet.player.move.usage");
            return;
        }
        ServerPlayer fake = FakePlayerController.getManageableFake(args[0], sender);
        if (fake == null) {
            return;
        }
        FakePlayerController.stopEating(fake);
        EntityPlayerActionPack actions = FakePlayerController.getActionPack(fake);
        switch (sub) {
            case "stop" -> actions.stopAll();
            case "hotbar" -> {
                actions.pause();
                fake.inventory.currentItem = slot - 1;
                fake.sendPacket(new Packet16BlockItemSwitch(slot - 1));
            }
            case "move" -> {
                if ("stop".equals(direction)) {
                    actions.stopMovement();
                } else {
                    actions.move("forward".equals(direction) ? 1 : "backward".equals(direction) ? -1 : 0,
                            "left".equals(direction) ? 1 : "right".equals(direction) ? -1 : 0);
                }
            }
            case "sneak", "unsneak" -> actions.setSneaking("sneak".equals(sub));
            case "sprint", "unsprint" -> actions.setSprinting("sprint".equals(sub));
            case "mount" -> mount(fake, args.length == 3);
            case "dismount" -> fake.mountEntity(null);
        }
        sendKey(sender, "commands.carpet.player.action.set", fake.getCommandSenderName(), sub);
    }

    private static void mount(ServerPlayer fake, boolean anything) {
        Entity nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (Object object : fake.worldObj.getEntitiesWithinAABBExcludingEntity(fake, fake.boundingBox.expand(3, 1, 3))) {
            if (!(object instanceof Entity entity) || entity.isDead || entity == fake.ridingEntity || entity.ridingEntity == fake
                    || !anything && !(entity instanceof EntityBoat || entity instanceof EntityMinecart || entity instanceof EntityHorse)) {
                continue;
            }
            double candidateDistance = fake.getDistanceSqToEntity(entity);
            if (candidateDistance < distance) {
                nearest = entity;
                distance = candidateDistance;
            }
        }
        if (nearest != null) {
            if (nearest instanceof EntityHorse) {
                nearest.onEntityRightClicked(fake, fake.getHeldItemStack());
            } else {
                fake.mountEntity(nearest);
            }
        }
    }

    private static SpawnCoordinates parseSpawnCoordinates(ICommandSender sender, String x, String y, String z) {
        ChunkCoordinates origin = sender.getPlayerCoordinates();
        Double baseX = origin == null ? null : (double) origin.posX;
        Double baseY = origin == null ? null : (double) origin.posY;
        Double baseZ = origin == null ? null : (double) origin.posZ;

        Double parsedX = parseCoordinate(x, baseX);
        Double parsedY = parseCoordinate(y, baseY);
        Double parsedZ = parseCoordinate(z, baseZ);
        if (parsedX == null || parsedY == null || parsedZ == null) {
            return null;
        }

        return new SpawnCoordinates(parsedX, parsedY, parsedZ);
    }

    private void handleInvincible(ICommandSender sender, String[] args) {
        if (!FakePlayerController.isAdministrator(sender)) {
            sendKey(sender, "commands.carpet.player.admin_only");
            return;
        }
        if (args.length != 2 && args.length != 3) {
            sendKey(sender, "commands.carpet.player.invincible.usage");
            return;
        }

        String target = args[0];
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

        boolean newValue = explicit != null ? explicit : !FakePlayerController.isInvincible(target);
        if (FakePlayerController.setInvincible(target, newValue)) {
            sendKey(sender, newValue
                    ? "commands.carpet.player.invincible.on"
                    : "commands.carpet.player.invincible.off", target);
        } else {
            sendKey(sender, "commands.carpet.player.kill.not_fake", target);
        }
    }

    private static Boolean parseOnOff(String value) {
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

        separator(sender);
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
        return MinecraftServer.getServer() != null
                && (sender instanceof ServerPlayer || FakePlayerController.isAdministrator(sender));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            names.addAll(FakePlayerController.getOnlineFakeNames());
            names.addAll(FakePlayerController.getSpawnableFakeNames(sender));
            for (Object object : MinecraftServer.getServer().getConfigurationManager().playerEntityList) {
                ServerPlayer player = (ServerPlayer) object;
                if (player == sender || FakePlayerController.isAdministrator(sender)) names.add(player.getCommandSenderName());
            }
            names.addAll(List.of("list", "all", "*"));
            return complete(args[0], names.toArray(new String[0]));
        }
        if (args.length == 2) {
            if ("*".equals(args[0])) {
                return FakePlayerController.isAdministrator(sender)
                        ? complete(args[1], "kill", "remove", "invincible", "pos", "position")
                        : complete(args[1], "kill", "remove", "pos", "position");
            }
            return FakePlayerController.isAdministrator(sender)
                    ? complete(args[1], "spawn", "shadow", "kill", "remove", "invincible", "pos", "position", "look", "turn", "attack", "use", "stop", "hotbar", "jump", "drop", "dropStack", "move", "sneak", "unsneak", "sprint", "unsprint", "mount", "dismount")
                    : complete(args[1], "spawn", "shadow", "kill", "remove", "pos", "position", "look", "turn", "attack", "use", "stop", "hotbar", "jump", "drop", "dropStack", "move", "sneak", "unsneak", "sprint", "unsprint", "mount", "dismount");
        }

        String sub = args[1].toLowerCase(Locale.ROOT);

        if ("invincible".equals(sub) && !FakePlayerController.isAdministrator(sender)) {
            return Collections.emptyList();
        }

        if (args.length == 3 && "invincible".equals(sub)) {
            return complete(args[2], "on", "off", "true", "false", "1", "0");
        }
        if ("spawn".equals(sub)) {
            if (args.length >= 4 && "in".equalsIgnoreCase(args[args.length - 2])) {
                return FakePlayerController.isAdministrator(sender)
                        ? complete(args[args.length - 1], "overworld", "nether", "end", "underworld", "0", "-1", "1", "-2", "survival", "creative", "adventure")
                        : complete(args[args.length - 1], "overworld", "nether", "end", "underworld", "0", "-1", "1", "-2");
            }
            if (args.length == 3) {
                return complete(args[2], "at", "in", "~");
            }
            if ("at".equalsIgnoreCase(args[2])) {
                return switch (args.length) {
                    case 4, 5, 6 -> complete(args[args.length - 1], "~");
                    case 7 -> complete(args[6], "facing", "in");
                    case 8 -> complete(args[7], "~", "0", "90", "-90", "180");
                    case 9 -> complete(args[8], "~", "0", "90", "-90");
                    case 10, 12 -> complete(args[args.length - 1], "in");
                    default -> Collections.emptyList();
                };
            }
            return args.length <= 5 ? complete(args[args.length - 1], "~") : Collections.emptyList();
        }
        if ("look".equals(sub) && args.length >= 4 && args.length <= 6 && "at".equalsIgnoreCase(args[2])) {
            return complete(args[args.length - 1], "~");
        }
        if (("look".equals(sub) || "turn".equals(sub)) && args.length == 4
                && parseCoordinate(args[2], 0.0D) != null) {
            return complete(args[3], "~", "0", "90", "-90");
        }
        if (args.length == 4 && "interval".equalsIgnoreCase(args[2])
                && List.of("attack", "use", "jump", "drop", "dropstack").contains(sub)) {
            return complete(args[3], "1", "20", "100");
        }
        if (args.length == 3) {
            return switch (sub) {
                case "attack", "use", "jump" -> complete(args[2], "once", "continuous", "interval");
                case "drop", "dropstack" -> {
                    List<String> options = new ArrayList<>(List.of("once", "continuous", "interval", "all", "mainhand"));
                    for (int slot = 0; slot < 40; slot++) {
                        options.add(Integer.toString(slot));
                    }
                    yield complete(args[2], options.toArray(new String[0]));
                }
                case "look" -> complete(args[2], "north", "south", "east", "west", "up", "down", "at", "~", "0", "90", "-90", "180");
                case "turn" -> complete(args[2], "left", "right", "back", "~", "0", "90", "-90", "180");
                case "hotbar" -> complete(args[2], "1", "2", "3", "4", "5", "6", "7", "8", "9");
                case "move" -> complete(args[2], "forward", "backward", "left", "right", "stop");
                case "mount" -> complete(args[2], "anything");
                default -> Collections.emptyList();
            };
        }

        return Collections.emptyList();
    }

    private static final class SpawnCoordinates {
        private final double x;
        private final double y;
        private final double z;

        private SpawnCoordinates(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static void sendKey(ICommandSender sender, String translationKey, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(translationKey, args));
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    @Override
    public int compareTo(Object object) {
        return this.getCommandName().compareTo(((ICommand) object).getCommandName());
    }
}
