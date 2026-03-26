package com.inf1nlty.carpet.util;

public final class ClientTickRateState {

    private static volatile float timerSpeed = 1.0F;

    private ClientTickRateState() {
    }

    public static float getTimerSpeed() {
        return timerSpeed;
    }

    public static void setTimerSpeed(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed)) {
            timerSpeed = 1.0F;
            return;
        }
        timerSpeed = Math.max(0.1F, Math.min(20.0F, speed));
    }

    public static void reset() {
        timerSpeed = 1.0F;
    }
}
