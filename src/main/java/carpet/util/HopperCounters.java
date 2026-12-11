package carpet.util;

import carpet.logging.LogChannel;
import carpet.logging.LoggerRegistry;
import moddedmite.rustedironcore.api.chat.ChatClickAction;
import moddedmite.rustedironcore.api.chat.ChatClickEvent;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ICommandSender;
import net.minecraft.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static carpet.util.CommandMessages.decimal;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class HopperCounters {

    private static final Map<String, Counter> counters = new HashMap<>();

    public static void add(int color, ItemStack stack) {
        String name = LogChannel.counter.options.get(color & 15);
        Counter counter = counters.computeIfAbsent(name, ignored -> new Counter());
        String item = stack.getUnlocalizedName() + ".name";
        counter.items.merge(item, (long) stack.stackSize, Long::sum);
    }

    public static long total(String color) {
        Counter counter = counters.get(color);
        return counter == null ? 0 : counter.items.values().stream().mapToLong(Long::longValue).sum();
    }

    public static double rate(String color, boolean realtime) {
        Counter counter = counters.get(color);
        if (counter == null) {
            return 0;
        }
        return total(color) * 72000.0 / elapsedTicks(counter, realtime);
    }

    public static void report(ICommandSender sender, String color, boolean realtime) {
        separator(sender);
        Counter counter = counters.get(color);
        if (counter == null) {
            send(sender, "commands.carpet.counter.not_started", createFromTranslationKey("carpet.color." + color));
            return;
        }
        double ticks = elapsedTicks(counter, realtime);
        TextComponent clock = realtime ? TextComponent.translatable("commands.carpet.counter.realtime") : TextComponent.literal("");
        TextComponent header = total(color) == 0
                ? TextComponent.translatable("commands.carpet.counter.empty", TextComponent.translatable("carpet.color." + color), decimal(ticks / 1200), clock)
                : TextComponent.translatable("commands.carpet.counter.total", TextComponent.translatable("carpet.color." + color),
                        total(color), decimal(total(color) * 72000.0 / ticks), decimal(ticks / 1200), clock);
        if (FakePlayerController.isAdministrator(sender)) {
            String command = "/counter " + color + " reset";
            header.append(TextComponent.literal(" ")).append(TextComponent.translatable("commands.carpet.counter.reset_action")
                    .withStyle(style -> style.withColor(TextColor.parse("red"))
                            .withClickEvent(new ChatClickEvent(ChatClickAction.RUN_COMMAND, command))
                            .withHoverEvent(new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT,
                                    TextComponentSerializer.toJsonElement(TextComponent.literal(command))))));
        }
        sender.sendChatToPlayer(ChatComponents.create(header));
        counter.items.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> send(sender, "commands.carpet.counter.item", ChatMessageComponent.createFromTranslationKey(entry.getKey()),
                        entry.getValue(), decimal(entry.getValue() * 72000.0 / ticks)));
    }

    private static double elapsedTicks(Counter counter, boolean realtime) {
        return Math.max(1, realtime ? (System.nanoTime() - counter.startedNanos) / 50000000.0 : LoggerRegistry.ticks() - counter.startedTick);
    }

    public static void reset(String color) {
        if (color == null) {
            counters.clear();
        } else {
            counters.put(color, new Counter());
        }
    }

    private static class Counter {

        private final long startedTick = LoggerRegistry.ticks();
        private final long startedNanos = System.nanoTime();
        private final Map<String, Long> items = new LinkedHashMap<>();
    }
}
