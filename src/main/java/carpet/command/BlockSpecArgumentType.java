package carpet.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;

public class BlockSpecArgumentType implements ArgumentType<String> {

    @Override
    public String parse(StringReader reader) {
        int start = reader.getCursor();
        try {
            reader.setCursor(CommandBlockSpec.tokenEnd(reader.getString(), start));
        } catch (IllegalArgumentException ignored) {
            reader.setCursor(reader.getTotalLength());
        }
        return reader.getString().substring(start, reader.getCursor());
    }
}
