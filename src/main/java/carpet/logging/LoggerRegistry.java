package carpet.logging;

import carpet.util.HopperCounters;
import carpet.util.SpawnReporter;
import carpet.util.TickController;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextColor;
import moddedmite.rustedironcore.api.hud.HudChannel;
import net.minecraft.ResourceLocation;
import net.minecraft.ServerPlayer;
import net.minecraft.WorldServer;
import net.minecraft.server.MinecraftServer;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

import static carpet.util.CommandMessages.decimal;

public class LoggerRegistry {

    private static final Map<String, Map<LogChannel, String>> subscriptions = new HashMap<>();
    private static final Set<String> displayed = new HashSet<>();
    private static final long[] tickTimes = new long[100];
    private static final AtomicLong incoming = new AtomicLong();
    private static final AtomicLong outgoing = new AtomicLong();
    private static HudChannel hud;
    private static long tickStart;
    private static long ticks;
    private static int samples;
    private static long lastIncoming;
    private static long lastOutgoing;

    public static void initialize() {
        hud = HudChannel.register(new ResourceLocation("carpet", "log_hud"));
    }

    public static Map<LogChannel, String> subscriptions(String name) {
        return Map.copyOf(subscriptions.getOrDefault(name.toLowerCase(Locale.ROOT), Map.of()));
    }

    public static boolean toggle(String name, LogChannel channel) {
        if (subscriptions(name).containsKey(channel)) {
            unsubscribe(name, channel);
            return false;
        }
        subscribe(name, channel, channel.defaultOption);
        return true;
    }

    public static void subscribe(String name, LogChannel channel, String option) {
        subscriptions.computeIfAbsent(name.toLowerCase(Locale.ROOT), ignored -> new EnumMap<>(LogChannel.class)).put(channel, option);
        refresh(MinecraftServer.getServer(), name);
    }

    public static void unsubscribe(String name, LogChannel channel) {
        Map<LogChannel, String> values = subscriptions.get(name.toLowerCase(Locale.ROOT));
        if (values != null) {
            if (channel == null) {
                values.clear();
            } else {
                values.remove(channel);
            }
            if (values.isEmpty()) {
                subscriptions.remove(name.toLowerCase(Locale.ROOT));
            }
        }
        refresh(MinecraftServer.getServer(), name);
    }

    public static boolean hasSubscribers(LogChannel channel) {
        MinecraftServer server = MinecraftServer.getServer();
        return server != null && subscriptions.entrySet().stream().anyMatch(entry -> entry.getValue().containsKey(channel)
                && server.getConfigurationManager().getPlayerForUsername(entry.getKey()) != null);
    }

    public static void forEach(LogChannel channel, BiConsumer<ServerPlayer, String> consumer) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        for (Map.Entry<String, Map<LogChannel, String>> entry : subscriptions.entrySet()) {
            String option = entry.getValue().get(channel);
            ServerPlayer player = server.getConfigurationManager().getPlayerForUsername(entry.getKey());
            if (option != null && player != null) {
                consumer.accept(player, option);
            }
        }
    }

    public static void incomingPacket() {
        incoming.incrementAndGet();
    }

    public static void outgoingPacket() {
        outgoing.incrementAndGet();
    }

    public static void beginTick() {
        tickStart = System.nanoTime();
    }

    public static void endTick(MinecraftServer server) {
        tickTimes[(int) (ticks++ % tickTimes.length)] = System.nanoTime() - tickStart;
        samples = Math.min(samples + 1, tickTimes.length);
        if (ticks % 20 == 0) {
            lastIncoming = incoming.getAndSet(0);
            lastOutgoing = outgoing.getAndSet(0);
            for (Object object : server.getConfigurationManager().playerEntityList) {
                if (object instanceof ServerPlayer player) {
                    refresh(server, player.getCommandSenderName());
                }
            }
        }
    }

    public static double millisecondsPerTick() {
        return samples == 0 ? 0 : Arrays.stream(tickTimes).sum() / 1000000.0 / samples;
    }

    private static void refresh(MinecraftServer server, String name) {
        if (server == null || hud == null) {
            return;
        }
        ServerPlayer player = server.getConfigurationManager().getPlayerForUsername(name);
        if (player == null) {
            return;
        }
        TextComponent footer = TextComponent.literal("");
        boolean any = false;
        Map<LogChannel, String> channels = subscriptions(name);
        for (LogChannel channel : LogChannel.values()) {
            if (!channel.hud || !channels.containsKey(channel)) {
                continue;
            }
            if (any) {
                footer.append(TextComponent.literal("\n"));
            }
            footer.append(hudLine(player, channel, channels.get(channel)));
            any = true;
        }
        String key = name.toLowerCase(Locale.ROOT);
        if (any || displayed.remove(key)) {
            hud.setTabFooter(player, footer);
        }
        if (any) {
            displayed.add(key);
        }
    }

    private static TextComponent hudLine(ServerPlayer player, LogChannel channel, String option) {
        if (channel == LogChannel.tps) {
            double mspt = millisecondsPerTick();
            double tps = TickController.isFrozen() && !TickController.isWarpActive() ? 0
                    : 1000.0 / Math.max(TickController.isWarpActive() ? 0.000001 : 1000.0 / TickController.getTargetTps(), mspt);
            return TextComponent.translatable("carpet.log.tps", decimal(tps), decimal(mspt))
                    .withStyle(style -> style.withColor(TextColor.parse(mspt > 50 ? "red" : "green")));
        }
        if (channel == LogChannel.packets) {
            return TextComponent.translatable("carpet.log.packets", lastIncoming, lastOutgoing);
        }
        if (channel == LogChannel.counter) {
            TextComponent text = TextComponent.literal("");
            for (String color : option.split(",")) {
                if (!text.getSiblings().isEmpty()) {
                    text.append(TextComponent.literal(" | "));
                }
                text.append(TextComponent.translatable("carpet.log.counter", TextComponent.translatable("carpet.color." + color),
                        HopperCounters.total(color), decimal(HopperCounters.rate(color, false))));
            }
            return text;
        }
        int dimension = switch (option) {
            case "overworld" -> 0;
            case "nether" -> -1;
            case "end" -> 1;
            case "underworld" -> -2;
            default -> player.dimension;
        };
        WorldServer world = MinecraftServer.getServer().worldServerForDimension(dimension);
        TextComponent text = TextComponent.translatable("carpet.log.mobcaps", dimension).append(TextComponent.literal(" "));
        if (world != null) {
            for (SpawnReporter.Cap cap : SpawnReporter.mobcaps(world)) {
                text.append(TextComponent.translatable("carpet.log.mobcap", TextComponent.translatable("carpet.spawn_group." + cap.name()),
                        cap.count(), cap.limit() < 0 ? "?" : Integer.toString(cap.limit())));
                text.append(TextComponent.literal(" "));
            }
        }
        return text;
    }

    public static long ticks() {
        return ticks;
    }

    public static void reset() {
        subscriptions.clear();
        displayed.clear();
        Arrays.fill(tickTimes, 0);
        ticks = tickStart = lastIncoming = lastOutgoing = 0;
        samples = 0;
        incoming.set(0);
        outgoing.set(0);
        TrajectoryLog.reset();
        EventCounter.reset();
    }
}
