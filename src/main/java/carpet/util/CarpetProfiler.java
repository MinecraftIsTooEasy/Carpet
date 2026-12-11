package carpet.util;

import net.minecraft.Entity;
import net.minecraft.EntityList;
import net.minecraft.ICommandSender;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import static carpet.util.CommandMessages.decimal;
import static carpet.util.CommandMessages.send;
import static carpet.util.CommandMessages.separator;

public class CarpetProfiler {

    private static final Map<Section, Sample> samples = new HashMap<>();
    private static ICommandSender requester;
    private static int requestedTicks;
    private static int remainingTicks;
    private static long tickStart;
    private static long totalNanos;

    public static boolean start(ICommandSender sender, int ticks) {
        if (requester != null || TickController.isHealthRunning()) {
            return false;
        }
        samples.clear();
        requester = sender;
        requestedTicks = remainingTicks = ticks;
        totalNanos = tickStart = 0;
        return true;
    }

    public static boolean isRunning() {
        return requester != null;
    }

    public static void beginTick() {
        if (requester != null) {
            tickStart = System.nanoTime();
        }
    }

    public static long startSection(World world) {
        return requester != null && tickStart != 0 && !world.isRemote ? System.nanoTime() : 0;
    }

    public static void finish(Entity entity, long start) {
        if (start != 0 && requester != null) {
            String name = EntityList.getEntityString(entity);
            record(entity.worldObj, name == null ? entity.getClass().getSimpleName() : name, false, start);
        }
    }

    public static void finish(TileEntity entity, long start) {
        if (start != 0 && requester != null) {
            record(entity.getWorldObj(), entity.getClass().getSimpleName(), true, start);
        }
    }

    private static void record(World world, String name, boolean blockEntity, long start) {
        Sample sample = samples.computeIfAbsent(new Section(world.provider.dimensionId, name, blockEntity), ignored -> new Sample());
        sample.nanos += System.nanoTime() - start;
        sample.count++;
    }

    public static void endTick() {
        if (requester == null || tickStart == 0) {
            return;
        }
        totalNanos += System.nanoTime() - tickStart;
        tickStart = 0;
        if (--remainingTicks > 0) {
            return;
        }
        separator(requester);
        send(requester, "commands.carpet.profile.result", requestedTicks, decimal(totalNanos / 1000000.0 / requestedTicks));
        send(requester, "commands.carpet.profile.counts");
        report(Comparator.comparingLong(entry -> -entry.getValue().count), false);
        separator(requester);
        send(requester, "commands.carpet.profile.times");
        report(Comparator.comparingLong(entry -> -entry.getValue().nanos), true);
        reset();
    }

    private static void report(Comparator<Map.Entry<Section, Sample>> order, boolean time) {
        samples.entrySet().stream().sorted(order.thenComparing(entry -> entry.getKey().name)).limit(10).forEach(entry -> {
            Section section = entry.getKey();
            Sample value = entry.getValue();
            send(requester, time ? "commands.carpet.profile.time" : "commands.carpet.profile.count",
                    section.dimension, section.blockEntity ? "block_entity:" + section.name : section.name,
                    decimal((time ? value.nanos / 1000000.0 : value.count) / requestedTicks));
        });
    }

    public static void reset() {
        samples.clear();
        requester = null;
        requestedTicks = remainingTicks = 0;
        tickStart = totalNanos = 0;
    }

    private record Section(int dimension, String name, boolean blockEntity) {

    }

    private static class Sample {

        private long count;
        private long nanos;
    }
}
