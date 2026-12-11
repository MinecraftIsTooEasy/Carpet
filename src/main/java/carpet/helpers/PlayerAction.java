package carpet.helpers;

public final class PlayerAction {

    private final int interval;
    private final boolean continuous;
    private final boolean once;
    private int remaining;

    public PlayerAction(int interval, boolean continuous, boolean once) {
        if (interval < 1) {
            throw new IllegalArgumentException("Action interval must be positive");
        }
        this.interval = interval;
        this.continuous = continuous;
        this.once = once;
        this.remaining = interval;
    }

    boolean tick() {
        if (--this.remaining > 0) {
            return false;
        }
        this.remaining = this.interval;
        return true;
    }

    boolean isContinuous() {
        return this.continuous;
    }

    boolean isOnce() {
        return this.once;
    }
}
