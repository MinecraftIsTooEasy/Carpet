package carpet.util;

import net.minecraft.EnumCreatureType;

import java.util.EnumMap;
import java.util.Map;

public class SpawnControl {

    private static final Map<EnumCreatureType, Integer> rounds = new EnumMap<>(EnumCreatureType.class);
    private static double capMultiplier = 1;
    private static boolean mocking;

    public static int rounds(EnumCreatureType type) {
        return rounds.getOrDefault(type, 1);
    }

    public static void setRounds(EnumCreatureType type, int count) {
        rounds.put(type, count);
    }

    public static void resetRates() {
        rounds.clear();
    }

    public static void setHostileCap(int cap) {
        capMultiplier = (double) cap / EnumCreatureType.monster.getMaxNumberOfCreature();
    }

    public static int scaleCap(int nativeCap) {
        return (int) Math.min(Integer.MAX_VALUE, nativeCap * capMultiplier);
    }

    public static boolean isMocking() {
        return mocking;
    }

    public static void setMocking(boolean value) {
        mocking = value;
    }

    public static void reset() {
        resetRates();
        capMultiplier = 1;
        mocking = false;
    }
}
