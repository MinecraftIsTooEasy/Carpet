package carpet.logging;

import net.minecraft.World;

import java.util.HashMap;
import java.util.Map;

public class EventCounter {

    private static final Map<Key, Count> counts = new HashMap<>();

    public static int next(World world, LogChannel channel) {
        Key key = new Key(world.provider.dimensionId, channel);
        long tick = world.getTotalWorldTime();
        Count previous = counts.get(key);
        int count = previous == null || previous.tick != tick ? 1 : previous.count + 1;
        counts.put(key, new Count(tick, count));
        return count;
    }

    public static void reset() {
        counts.clear();
    }

    private record Key(int dimension, LogChannel channel) {

    }

    private record Count(long tick, int count) {

    }
}
