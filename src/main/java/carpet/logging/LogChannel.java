package carpet.logging;

import moddedmite.rustedironcore.api.chat.TextComponent;

import java.util.List;

public enum LogChannel {

    tps(true, "", List.of()),
    mobcaps(true, "dynamic", List.of("dynamic", "overworld", "nether", "end", "underworld")),
    packets(true, "", List.of()),
    counter(true, "white", List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black")),
    tnt(false, "brief", List.of("brief", "full")),
    projectiles(false, "brief", List.of("brief", "full")),
    fallingBlocks(false, "brief", List.of("brief", "full")),
    explosions(false, "brief", List.of("brief", "full")),
    pathfinding(false, "20", List.of("2", "5", "10", "20"));

    public final boolean hud;
    public final String defaultOption;
    public final List<String> options;

    LogChannel(boolean hud, String defaultOption, List<String> options) {
        this.hud = hud;
        this.defaultOption = defaultOption;
        this.options = options;
    }

    public TextComponent displayOption(String option) {
        if (this == pathfinding) return TextComponent.translatable("carpet.log.option.threshold", option);
        if (this == counter) {
            TextComponent colors = TextComponent.literal("");
            for (String color : option.split(",")) {
                if (!colors.getSiblings().isEmpty()) colors.append(TextComponent.literal(", "));
                colors.append(TextComponent.translatable("carpet.color." + color));
            }
            return colors;
        }
        return this.options.isEmpty() ? TextComponent.translatable("carpet.state.enabled") : TextComponent.translatable("carpet.log.option." + option);
    }

    public boolean accepts(String option) {
        if (this == pathfinding) {
            try {
                return Integer.parseInt(option) >= 0;
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        if (this == counter) {
            return List.of(option.split(",", -1)).stream().allMatch(this.options::contains);
        }
        return this.options.isEmpty() || this.options.contains(option);
    }
}
