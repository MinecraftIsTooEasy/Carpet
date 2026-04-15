package com.inf1nlty.carpet.util;

public final class ClientTickRateState {

    public static final float DEFAULT_TIMER_SPEED = 1.0F;
    public static final float DEFAULT_SERVER_TPS = 20.0F;

    private static volatile float timerSpeed = DEFAULT_TIMER_SPEED;
    private static volatile float serverTps = DEFAULT_SERVER_TPS;
    private static volatile boolean autoSync = false;

    private ClientTickRateState() {
    }

    public static float getTimerSpeed() {
        return timerSpeed;
    }

    public static void setTimerSpeed(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed)) {
            timerSpeed = DEFAULT_TIMER_SPEED;
            return;
        }
        timerSpeed = Math.max(0.1F, Math.min(20.0F, speed));
    }

    public static float getServerTps() {
        return serverTps;
    }

    public static void setServerTps(float tps) {
        if (Float.isNaN(tps) || Float.isInfinite(tps)) {
            serverTps = DEFAULT_SERVER_TPS;
            return;
        }
        serverTps = Math.max(0.1F, Math.min(10000.0F, tps));
    }

    public static boolean isAutoSync() {
        return autoSync;
    }

    public static void setAutoSync(boolean value) {
        autoSync = value;
    }

    public static boolean isTimerSpeedDefault() {
        return Math.abs(timerSpeed - DEFAULT_TIMER_SPEED) < 1.0e-4F;
    }

    public static boolean isServerTpsDefault() {
        return Math.abs(serverTps - DEFAULT_SERVER_TPS) < 1.0e-4F;
    }

    public static void reset() {
        timerSpeed = DEFAULT_TIMER_SPEED;
        serverTps = DEFAULT_SERVER_TPS;
        autoSync = false;
    }
}
