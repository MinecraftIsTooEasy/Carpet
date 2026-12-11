package carpet.util;

import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvent;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EnumChatFormatting;
import net.minecraft.ICommandSender;

import java.util.Locale;

public class CommandMessages {

    public static void send(ICommandSender sender, String key, Object... arguments) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(key, arguments));
    }

    public static void separator(ICommandSender sender) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromText("=====================================").setColor(EnumChatFormatting.GRAY));
    }

    public static TextComponent coordinates(double x, double y, double z) {
        String value = x + " " + y + " " + z;
        return TextComponent.literal(String.format(Locale.ROOT, "[%.3f, %.3f, %.3f]", x, y, z))
                .withStyle(style -> style.withColor(TextColor.parse("aqua")).withInsertion(value)
                        .withClickEvent(new ChatClickEvent(ChatClickAction.COPY_TO_CLIPBOARD, value))
                        .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                TextComponentSerializer.toJsonElement(TextComponent.translatable("commands.carpet.coordinate.copy")))));
    }

    public static String decimal(double value) {
        return String.format(Locale.ROOT, "%.3f", value);
    }
}
