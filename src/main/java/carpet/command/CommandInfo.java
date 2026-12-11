package carpet.command;

import carpet.util.BlockInfo;
import net.minecraft.ChatMessageComponent;
import net.minecraft.CommandBase;
import net.minecraft.ICommandSender;
import net.minecraft.MathHelper;
import net.minecraft.Vec3;
import net.minecraft.World;

import java.util.List;
import java.util.Arrays;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import static carpet.command.CommandCoordinates.complete;
import static carpet.util.CommandMessages.separator;

public class CommandInfo extends CommandBase {

    @Override
    public String getCommandName() {
        return "info";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.info.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if ((args.length != 4 && !(args.length >= 6 && "grep".equalsIgnoreCase(args[4]))) || !"block".equalsIgnoreCase(args[0])) {
            sendKey(sender, getCommandUsage(sender));
            return;
        }
        Vec3 position = CommandCoordinates.parsePosition(sender, args, 1);
        if (position == null || position.xCoord < -30000000 || position.xCoord >= 30000000
                || position.zCoord < -30000000 || position.zCoord >= 30000000 || position.yCoord < 0 || position.yCoord >= 256) {
            sendKey(sender, "commands.carpet.coordinate.invalid");
            return;
        }
        int x = MathHelper.floor_double(position.xCoord);
        int y = MathHelper.floor_double(position.yCoord);
        int z = MathHelper.floor_double(position.zCoord);
        World world = sender.getEntityWorld();
        if (world == null || !world.blockExists(x, y, z)) {
            sendKey(sender, "commands.carpet.info.unloaded");
            return;
        }
        Pattern filter;
        try {
            filter = args.length > 4 ? Pattern.compile(String.join(" ", Arrays.copyOfRange(args, 5, args.length))) : null;
        } catch (PatternSyntaxException error) {
            sendKey(sender, "commands.carpet.info.invalid_regex", error.getDescription());
            return;
        }
        List<ChatMessageComponent> lines = BlockInfo.describe(world, x, y, z);
        separator(sender);
        for (int index = 0; index < lines.size(); index++) {
            ChatMessageComponent line = lines.get(index);
            String text = line.toString();
            if (index > 0 && filter != null && (text.isEmpty() || !filter.matcher(text).find())) {
                continue;
            }
            sender.sendChatToPlayer(index == 0 || text.isEmpty() ? line : ChatMessageComponent.createFromText(" - ").appendComponent(line));
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "block");
        }
        if (args.length >= 2 && args.length <= 4 && "block".equalsIgnoreCase(args[0])) {
            return complete(args[args.length - 1], "~");
        }
        if (args.length == 5) return complete(args[4], "grep");
        return List.of();
    }

    private static void sendKey(ICommandSender sender, String key, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(key, args));
    }
}
