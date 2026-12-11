package carpet.util;

public class DrawContext {

    private static final ThreadLocal<Boolean> skipUpdates = ThreadLocal.withInitial(() -> false);

    public static boolean skipUpdates() {
        return skipUpdates.get();
    }

    public static void setSkipUpdates(boolean value) {
        if (value) skipUpdates.set(true);
        else skipUpdates.remove();
    }
}
