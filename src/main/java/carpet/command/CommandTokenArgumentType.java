package carpet.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;

import java.util.Collection;
import java.util.List;

/** Legacy ICommand splits at spaces, including comma-separated logger options. */
final class CommandTokenArgumentType implements ArgumentType<String> {

    @Override
    public String parse(StringReader reader) {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        return reader.getString().substring(start, reader.getCursor());
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("brief", "white,red");
    }
}
