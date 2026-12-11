package carpet.logging;

import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextComponent;
import moddedmite.rustedironcore.api.chat.TextComponentSerializer;
import moddedmite.rustedironcore.api.chat.TextHoverEvent;
import net.minecraft.Entity;
import net.minecraft.EntityFallingSand;
import net.minecraft.EntityList;
import net.minecraft.IProjectile;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public class TrajectoryLog {

    private static final Map<Entity, Trace> traces = new IdentityHashMap<>();
    private static final Set<Entity> finished = Collections.newSetFromMap(new WeakHashMap<>());

    public static void beforeTick(Entity entity) {
        if (entity.worldObj.isRemote || entity.isDead || finished.contains(entity)) {
            return;
        }
        LogChannel channel = entity instanceof EntityFallingSand ? LogChannel.fallingBlocks : entity instanceof IProjectile ? LogChannel.projectiles : null;
        if (channel == null) {
            return;
        }
        if (!LoggerRegistry.hasSubscribers(channel)) {
            traces.remove(entity);
            return;
        }
        Trace trace = traces.computeIfAbsent(entity, ignored -> new Trace(channel));
        trace.points.add(new Point(entity.posX, entity.posY, entity.posZ, entity.motionX, entity.motionY, entity.motionZ));
    }

    public static void afterTick(Entity entity) {
        if (entity.isDead || entity instanceof EntityFallingSand && entity.onGround) {
            finish(entity);
        }
    }

    public static void finish(Entity entity) {
        Trace trace = traces.remove(entity);
        if (trace == null || trace.points.isEmpty()) {
            return;
        }
        finished.add(entity);
        String type = EntityList.getEntityString(entity);
        LoggerRegistry.forEach(trace.channel, (player, option) -> {
            player.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("carpet.log.trajectory", type == null ? entity.getClass().getSimpleName() : type, trace.points.size())));
            if (option.equals("full")) {
                for (int tick = 0; tick < trace.points.size(); tick++) {
                    player.sendChatToPlayer(ChatComponents.create(trace.points.get(tick).text(tick, false)));
                }
            } else {
                TextComponent line = TextComponent.literal("");
                for (int tick = 0; tick < trace.points.size(); tick++) {
                    TextComponent detail = trace.points.get(tick).text(tick, true);
                    line.append(TextComponent.literal(" x").withStyle(style -> style.withHoverEvent(
                            new TextHoverEvent(TextHoverEvent.Action.SHOW_TEXT, TextComponentSerializer.toJsonElement(detail)))));
                    if ((tick + 1) % 20 == 0 || tick == trace.points.size() - 1) {
                        player.sendChatToPlayer(ChatComponents.create(line));
                        line = TextComponent.literal("");
                    }
                }
            }
        });
    }

    public static void reset() {
        traces.clear();
        finished.clear();
    }

    public static void removed(Entity entity) {
        traces.remove(entity);
    }

    private record Point(double x, double y, double z, double mx, double my, double mz) {

        private TextComponent text(int tick, boolean hover) {
            String format = hover ? "%.6f" : "%.3f";
            return TextComponent.translatable("carpet.log.trajectory.point", tick,
                    String.format(Locale.ROOT, format, x), String.format(Locale.ROOT, format, y), String.format(Locale.ROOT, format, z),
                    String.format(Locale.ROOT, format, mx), String.format(Locale.ROOT, format, my), String.format(Locale.ROOT, format, mz));
        }
    }

    private static class Trace {

        private final LogChannel channel;
        private final List<Point> points = new ArrayList<>();

        private Trace(LogChannel channel) {
            this.channel = channel;
        }
    }
}
