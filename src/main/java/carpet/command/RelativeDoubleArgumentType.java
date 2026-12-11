package carpet.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import java.util.Collection;
import java.util.List;

/** Validates the absolute numbers and ~ offsets accepted by Carpet's legacy commands. */
final class RelativeDoubleArgumentType implements ArgumentType<String> {

    private final double maxMagnitude;

    RelativeDoubleArgumentType(double maxMagnitude) {
        this.maxMagnitude = maxMagnitude;
    }

    @Override
    public String parse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        while (reader.canRead() && reader.peek() != ' ') {
            reader.skip();
        }
        String token = reader.getString().substring(start, reader.getCursor());
        String number = token.startsWith("~") ? token.substring(1) : token;
        if (token.equals("~")) {
            return token;
        }
        try {
            double value = Double.parseDouble(number);
            if (Double.isFinite(value) && Math.abs(value) <= this.maxMagnitude) {
                return token;
            }
        } catch (NumberFormatException ignored) {
            // Report invalid offsets using Brigadier's standard number error.
        }
        reader.setCursor(start);
        throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.readerInvalidDouble().createWithContext(reader, token);
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("0", "~", "~1");
    }
}
