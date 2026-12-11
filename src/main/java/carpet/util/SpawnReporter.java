package carpet.util;

import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextComponent;
import net.minecraft.Entity;
import net.minecraft.EntityList;
import net.minecraft.EntityLiving;
import net.minecraft.EnumCreatureType;
import net.minecraft.ICommandSender;
import net.minecraft.WorldServer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static carpet.util.CommandMessages.decimal;
import static carpet.util.CommandMessages.coordinates;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class SpawnReporter {

    private static final Map<Group, Integer> caps = new HashMap<>();
    private static final Map<Group, Statistics> statistics = new LinkedHashMap<>();
    private static boolean tracking;
    private static long elapsedTicks;
    private static long stoppedTicks;
    private static Region region;

    public static boolean start(Region filter) {
        if (tracking) {
            return false;
        }
        tracking = true;
        elapsedTicks = stoppedTicks = 0;
        region = filter;
        statistics.clear();
        return true;
    }

    public static boolean isTracking() {
        return tracking;
    }

    public static void stop() {
        tracking = false;
        stoppedTicks = elapsedTicks;
    }

    public static void tick() {
        if (tracking && TickController.shouldTickEntitiesThisServerTick()) {
            elapsedTicks++;
        }
    }

    public static void recordCap(WorldServer world, EnumCreatureType type, boolean deep, int cap) {
        caps.put(group(world, type, deep), cap);
    }

    public static void round(WorldServer world, EnumCreatureType type, boolean deep, int count, int spawned) {
        if (!tracking) {
            return;
        }
        Group group = group(world, type, deep);
        Statistics stats = statistics.computeIfAbsent(group, ignored -> new Statistics());
        stats.rounds++;
        stats.population += count;
        if (!SpawnControl.isMocking() && count >= caps.getOrDefault(group, 0)) {
            stats.full++;
        } else if (spawned == 0) {
            stats.failed++;
        } else {
            stats.succeeded++;
        }
    }

    public static void spawned(WorldServer world, EnumCreatureType type, boolean deep, Entity entity) {
        if (!tracking || region != null && !region.contains(entity)) {
            return;
        }
        Statistics stats = statistics.computeIfAbsent(group(world, type, deep), ignored -> new Statistics());
        String name = EntityList.getEntityString(entity);
        if (name == null) {
            name = entity.getClass().getSimpleName();
        }
        stats.entities.merge(name, 1L, Long::sum);
        stats.recent.addLast(new Recent(name, entity.posX, entity.posY, entity.posZ));
        if (stats.recent.size() > 10) {
            stats.recent.removeFirst();
        }
    }

    public static List<Cap> mobcaps(WorldServer world) {
        List<Cap> result = new ArrayList<>();
        for (EnumCreatureType type : EnumCreatureType.values()) {
            if (type == EnumCreatureType.monster) {
                result.add(new Cap("monster_below_60", world.countMobs(true, false), world.last_mob_spawn_limit_under_60));
                result.add(new Cap("monster_surface", world.countMobs(false, true), world.last_mob_spawn_limit_at_60_or_higher));
            } else {
                result.add(new Cap(type.name(), world.countEntities(type.getCreatureClass()), caps.getOrDefault(group(world, type, false), -1)));
            }
        }
        return result;
    }

    public static void reportCaps(ICommandSender sender, WorldServer world) {
        separator(sender);
        send(sender, "commands.carpet.spawn.caps", world.provider.dimensionId);
        for (Cap cap : mobcaps(world)) {
            send(sender, "commands.carpet.spawn.cap", createFromTranslationKey("carpet.spawn_group." + cap.name()), cap.count(), cap.limit() < 0 ? "?" : Integer.toString(cap.limit()));
        }
    }

    public static void report(ICommandSender sender) {
        if (!tracking && stoppedTicks == 0 && statistics.isEmpty()) {
            send(sender, "commands.carpet.spawn.not_tracking");
            return;
        }
        long duration = tracking ? elapsedTicks : stoppedTicks;
        separator(sender);
        send(sender, "commands.carpet.spawn.report", duration);
        if (statistics.isEmpty()) {
            send(sender, "commands.carpet.spawn.empty");
        }
        statistics.forEach((group, stats) -> {
            send(sender, "commands.carpet.spawn.rounds", group.dimension, createFromTranslationKey("carpet.spawn_group." + group.name()), stats.rounds,
                    decimal(stats.rounds == 0 ? 0 : (double) stats.population / stats.rounds), stats.full, stats.failed, stats.succeeded);
            stats.entities.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).forEach(entry ->
                    send(sender, "commands.carpet.spawn.rate", ChatComponents.create(TextComponent.translatable("entity." + entry.getKey() + ".name", entry.getKey(), List.of())),
                            entry.getValue(), decimal(entry.getValue() * 72000.0 / Math.max(1, duration))));
        });
    }

    public static void recent(ICommandSender sender, WorldServer world, EnumCreatureType type) {
        if (!tracking) {
            send(sender, "commands.carpet.spawn.not_tracking");
            return;
        }
        separator(sender);
        send(sender, "commands.carpet.spawn.recent_header", world.provider.dimensionId, createFromTranslationKey("carpet.spawn_group." + type.name()));
        boolean any = false;
        for (Map.Entry<Group, Statistics> entry : statistics.entrySet()) {
            if (entry.getKey().dimension == world.provider.dimensionId && entry.getKey().type == type) {
                for (Recent recent : entry.getValue().recent) {
                    sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.spawn.recent",
                            TextComponent.translatable("entity." + recent.name + ".name", recent.name, List.of()),
                            coordinates(recent.x, recent.y, recent.z))));
                    any = true;
                }
            }
        }
        if (!any) send(sender, "commands.carpet.spawn.recent_empty");
    }

    public static void entities(ICommandSender sender, WorldServer world, EnumCreatureType type, boolean all) {
        separator(sender);
        send(sender, "commands.carpet.spawn.entities_header", world.provider.dimensionId, createFromTranslationKey("carpet.spawn_group." + type.name()));
        int count = 0;
        for (Object object : world.loadedEntityList) {
            if (object instanceof Entity entity && !entity.isDead && type.getCreatureClass().isInstance(entity)
                    && (all || !(entity instanceof EntityLiving living) || !living.isNoDespawnRequired())) {
                String name = EntityList.getEntityString(entity);
                if (name == null) name = entity.getClass().getSimpleName();
                sender.sendChatToPlayer(ChatComponents.create(TextComponent.translatable("commands.carpet.spawn.recent",
                        TextComponent.translatable("entity." + name + ".name", name, List.of()), coordinates(entity.posX, entity.posY, entity.posZ))));
                count++;
            }
        }
        if (count == 0) send(sender, "commands.carpet.spawn.entities_empty");
        send(sender, "commands.carpet.spawn.entity_count", count);
    }

    private static Group group(WorldServer world, EnumCreatureType type, boolean deep) {
        return new Group(world.provider.dimensionId, type, type == EnumCreatureType.monster && deep);
    }

    public static void reset() {
        SpawnControl.reset();
        caps.clear();
        statistics.clear();
        tracking = false;
        region = null;
        elapsedTicks = stoppedTicks = 0;
    }

    public record Region(int dimension, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

        private boolean contains(Entity entity) {
            return entity.dimension == this.dimension && entity.posX >= this.minX && entity.posX < (double) this.maxX + 1
                    && entity.posY >= this.minY && entity.posY < (double) this.maxY + 1
                    && entity.posZ >= this.minZ && entity.posZ < (double) this.maxZ + 1;
        }
    }

    public record Cap(String name, int count, int limit) {

    }

    private record Group(int dimension, EnumCreatureType type, boolean deep) {

        private String name() {
            return this.type == EnumCreatureType.monster ? this.deep ? "monster_below_60" : "monster_surface" : this.type.name();
        }
    }

    private record Recent(String name, double x, double y, double z) {

    }

    private static class Statistics {

        private long rounds;
        private long population;
        private long full;
        private long failed;
        private long succeeded;
        private final Map<String, Long> entities = new HashMap<>();
        private final ArrayDeque<Recent> recent = new ArrayDeque<>();
    }
}
