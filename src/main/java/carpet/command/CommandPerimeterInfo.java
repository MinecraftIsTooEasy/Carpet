package carpet.command;

import carpet.util.FakePlayerController;
import carpet.util.PerimeterDiagnostics;
import carpet.util.SpawnDiagnostics;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextComponent;
import net.minecraft.ChatMessageComponent;
import net.minecraft.Entity;
import net.minecraft.EntityList;
import net.minecraft.EntityLiving;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;
import net.minecraft.MathHelper;
import net.minecraft.Vec3;
import net.minecraft.WorldServer;

import java.util.List;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.coordinates;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;

public class CommandPerimeterInfo extends CommandBase {

    @Override
    public String getCommandName() {
        return "perimeterinfo";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.perimeter.usage";
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return FakePlayerController.isAdministrator(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (!(sender.getEntityWorld() instanceof WorldServer world) || args.length != 0 && args.length != 3 && args.length != 4) {
            send(sender, getCommandUsage(sender));
            return;
        }
        Vec3 position = args.length == 0 ? CommandCoordinates.currentPosition(sender) : CommandCoordinates.parsePosition(sender, args, 0);
        if (position == null || Math.abs(position.xCoord) >= 29999872 || Math.abs(position.zCoord) >= 29999872 || position.yCoord < 0 || position.yCoord >= 256) {
            send(sender, "commands.carpet.coordinate.invalid");
            return;
        }
        EntityLiving mob = null;
        if (args.length == 4) {
            Entity entity = EntityList.getEntityInstanceByNameCaseInsensitive(args[3], world);
            if (!(entity instanceof EntityLiving living)) {
                send(sender, "commands.carpet.perimeter.invalid_mob", args[3]);
                return;
            }
            mob = living;
        }
        int x = MathHelper.floor_double(position.xCoord);
        int y = MathHelper.floor_double(position.yCoord);
        int z = MathHelper.floor_double(position.zCoord);
        send(sender, "commands.carpet.perimeter.started", x, y, z);
        PerimeterDiagnostics.Result result = PerimeterDiagnostics.count(world, x, y, z, mob);
        separator(sender);
        send(sender, "commands.carpet.perimeter.result", result.ground(), result.liquid());
        if (mob != null) {
            String name = EntityList.getEntityString(mob);
            ChatMessageComponent displayName = ChatComponents.create(TextComponent.translatable("entity." + name + ".name", name, List.of()));
            send(sender, "commands.carpet.perimeter.specific", displayName, result.specific());
            for (PerimeterDiagnostics.Position sample : result.samples()) {
                sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.spawn.recent",
                        TextComponent.translatable("entity." + name + ".name", name, List.of()), coordinates(sample.x(), sample.y(), sample.z()))));
            }
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length <= 3) return complete(args[args.length - 1], "~");
        return args.length == 4 ? complete(args[3], SpawnDiagnostics.mobNames().toArray(String[]::new)) : List.of();
    }
}
