package carpet.util;

import carpet.network.S2C.S2CTickStatePacket;
import moddedmite.rustedironcore.network.Network;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ICommandSender;
import net.minecraft.server.MinecraftServer;

import java.util.LinkedHashMap;
import java.util.Map;

import static carpet.util.CommandMessages.separator;

public final class TickController {

    public static final String SECTION_SERVER_TICK_TOTAL = "server_tick_total";
    public static final String SECTION_UPDATE_TIME_ENTITIES = "update_time_entities";
    public static final String SECTION_WORLD_TICK = "world_tick";
    public static final String SECTION_WORLD_ENTITIES = "world_entities";
    public static final String SECTION_ENTITY_TRACKER = "entity_tracker";
    public static final String SECTION_NETWORK = "network";
    public static final String SECTION_PLAYERS = "players";
    public static final String SECTION_SAVE = "save";

    private static final double DEFAULT_TPS = 20.0D;
    private static final double MIN_TPS = 0.1D;
    private static final double MAX_TPS = 10000.0D;
    private static final double WARP_TIME_SCALE = 1000.0D;
    private static final float MIN_CLIENT_TIMER_SPEED = 0.1F;
    private static final float MAX_CLIENT_TIMER_SPEED = 20.0F;

    private static final String[] REPORT_ORDER = new String[] {
            SECTION_SERVER_TICK_TOTAL,
            SECTION_UPDATE_TIME_ENTITIES,
            SECTION_WORLD_TICK,
            SECTION_WORLD_ENTITIES,
            SECTION_ENTITY_TRACKER,
            SECTION_NETWORK,
            SECTION_PLAYERS,
            SECTION_SAVE
    };

    private static boolean frozen = false;
    private static int pendingStepTicks = 0;
    private static boolean allowWorldTickThisServerTick = true;
    private static double targetTps = DEFAULT_TPS;
    private static float clientTimerSpeed = 1.0F;
    private static boolean clientRateAutoSync = false;

    private static int warpRemainingTicks = 0;
    private static ICommandSender warpRequester = null;
    private static String warpCallbackCommand = null;
    private static boolean warpCompletionPending = false;

    private static long clockLastRealMillis = Long.MIN_VALUE;
    private static double clockVirtualMillis = 0.0D;

    private static boolean healthRunning = false;
    private static int healthRequestedTicks = 0;
    private static int healthRemainingTicks = 0;
    private static ICommandSender healthRequester = null;
    private static long healthTickStartNanos = 0L;
    private static final Map<String, Long> healthSectionNanos = new LinkedHashMap<>();

    private TickController() {}

    public static synchronized boolean isFrozen() {
        return frozen;
    }

    public static synchronized boolean shouldTickEntitiesThisServerTick() {
        return allowWorldTickThisServerTick;
    }

    public static synchronized void setFrozen(boolean value) {
        frozen = value;
        if (!frozen) {
            pendingStepTicks = 0;
            allowWorldTickThisServerTick = true;
        }
    }

    public static synchronized int getPendingStepTicks() {
        return pendingStepTicks;
    }

    public static synchronized void queueSteps(int ticks) {
        if (ticks <= 0) {
            return;
        }

        long total = (long) pendingStepTicks + (long) ticks;
        pendingStepTicks = (int) Math.min(Integer.MAX_VALUE, total);
    }

    public static synchronized double getTargetTps() {
        return targetTps;
    }

    public static synchronized double setTargetTps(double tps) {
        if (Double.isNaN(tps) || Double.isInfinite(tps)) {
            targetTps = DEFAULT_TPS;
            return targetTps;
        }
        targetTps = Math.max(MIN_TPS, Math.min(MAX_TPS, tps));
        return targetTps;
    }

    public static synchronized boolean isClientRateAutoSync() {
        return clientRateAutoSync;
    }

    public static synchronized void setClientRateAutoSync(boolean enabled) {
        clientRateAutoSync = enabled;
    }

    public static synchronized float getClientTimerSpeed() {
        return clientTimerSpeed;
    }

    public static synchronized float setClientTimerSpeed(float speed) {
        clientTimerSpeed = clampClientTimerSpeed(speed);
        return clientTimerSpeed;
    }

    public static synchronized float getSuggestedClientTimerSpeed() {
        return clampClientTimerSpeed((float) getCurrentTimeScaleUnlocked());
    }

    public static synchronized void pushClientTimerSpeed() {
        Network.sendToAllPlayers(new S2CTickStatePacket((float) targetTps, clientTimerSpeed, clientRateAutoSync));
    }

    public static synchronized void syncClientRateToServer() {
        clientTimerSpeed = getSuggestedClientTimerSpeed();
        Network.sendToAllPlayers(new S2CTickStatePacket((float) targetTps, clientTimerSpeed, clientRateAutoSync));
    }

    public static synchronized boolean isWarpActive() {
        return warpRemainingTicks > 0;
    }

    public static synchronized int getWarpRemainingTicks() {
        return warpRemainingTicks;
    }

    public static synchronized void startWarp(int ticks, ICommandSender requester, String callbackCommand) {
        if (ticks <= 0) {
            stopWarp();
            return;
        }

        warpRemainingTicks = ticks;
        warpRequester = requester;
        warpCallbackCommand = callbackCommand != null ? callbackCommand.trim() : null;
        if (warpCallbackCommand != null && warpCallbackCommand.isEmpty()) {
            warpCallbackCommand = null;
        }
        warpCompletionPending = false;
    }

    public static synchronized void stopWarp() {
        warpRemainingTicks = 0;
        warpRequester = null;
        warpCallbackCommand = null;
        warpCompletionPending = false;
    }

    public static synchronized void resetAdjustedClock() {
        clockLastRealMillis = Long.MIN_VALUE;
        clockVirtualMillis = 0.0D;
    }

    public static synchronized long getAdjustedTimeMillis() {
        long now = System.currentTimeMillis();

        if (clockLastRealMillis == Long.MIN_VALUE || now < clockLastRealMillis) {
            clockLastRealMillis = now;
            clockVirtualMillis = now;
            return now;
        }

        long delta = now - clockLastRealMillis;
        clockVirtualMillis += delta * getCurrentTimeScaleUnlocked();
        clockLastRealMillis = now;
        return (long) clockVirtualMillis;
    }

    public static synchronized void onServerTickStart(MinecraftServer server) {
        if (healthRunning) {
            healthTickStartNanos = System.nanoTime();
        }

        if (warpRemainingTicks > 0) {
            allowWorldTickThisServerTick = true;
            warpRemainingTicks--;
            if (warpRemainingTicks == 0) {
                warpCompletionPending = true;
            }
            return;
        }

        if (!frozen) {
            allowWorldTickThisServerTick = true;
            return;
        }

        if (pendingStepTicks > 0) {
            pendingStepTicks--;
            allowWorldTickThisServerTick = true;
        } else {
            allowWorldTickThisServerTick = false;
        }
    }

    public static synchronized void onServerTickEnd(MinecraftServer server) {
        if (healthRunning && healthTickStartNanos != 0L) {
            addSectionNanosUnlocked(SECTION_SERVER_TICK_TOTAL, System.nanoTime() - healthTickStartNanos);
            healthTickStartNanos = 0L;
            healthRemainingTicks--;
            if (healthRemainingTicks <= 0) {
                finishHealthReportUnlocked();
            }
        }

        if (warpCompletionPending) {
            warpCompletionPending = false;

            ICommandSender requester = warpRequester;
            String callback = warpCallbackCommand;
            warpRequester = null;
            warpCallbackCommand = null;

            if (requester != null) {
                sendKey(requester, "commands.carpet.tick.warp.finished");
            }

            if (callback != null && server != null) {
                try {
                    server.getCommandManager().executeCommand(requester != null ? requester : server, callback, false);
                } catch (Throwable throwable) {
                    if (requester != null) {
                        sendKey(requester, "commands.carpet.tick.warp.callback_failed", throwable.getClass().getSimpleName());
                    }
                    server.logWarning("[Tick] " + throwable);
                }
            }

            if (clientRateAutoSync) {
                syncClientRateToServer();
            }
        }
    }

    public static synchronized boolean shouldProcessWorldTickThisServerTick() {
        if (!frozen) {
            return true;
        }
        if (warpRemainingTicks > 0) {
            return true;
        }
        return allowWorldTickThisServerTick;
    }

    public static synchronized boolean startHealthReport(ICommandSender requester, int ticks) {
        if (healthRunning || CarpetProfiler.isRunning()) {
            return false;
        }

        healthRunning = true;
        healthRequestedTicks = Math.max(1, ticks);
        healthRemainingTicks = healthRequestedTicks;
        healthRequester = requester;
        healthTickStartNanos = 0L;
        healthSectionNanos.clear();
        return true;
    }

    public static synchronized boolean isHealthRunning() {
        return healthRunning;
    }

    public static synchronized int getHealthRemainingTicks() {
        return healthRemainingTicks;
    }

    public static synchronized void resetHealthReport() {
        healthRunning = false;
        healthRequestedTicks = healthRemainingTicks = 0;
        healthRequester = null;
        healthTickStartNanos = 0;
        healthSectionNanos.clear();
    }

    public static synchronized void recordSectionNanos(String section, long nanos) {
        if (!healthRunning || nanos <= 0L || section == null) {
            return;
        }
        addSectionNanosUnlocked(section, nanos);
    }

    private static void addSectionNanosUnlocked(String section, long nanos) {
        Long current = healthSectionNanos.get(section);
        healthSectionNanos.put(section, (current == null ? 0L : current) + nanos);
    }

    private static void finishHealthReportUnlocked() {
        ICommandSender requester = healthRequester;
        Map<String, Long> sections = new LinkedHashMap<>(healthSectionNanos);
        int ticks = healthRequestedTicks;

        resetHealthReport();

        if (requester == null) {
            return;
        }

        long total = sections.getOrDefault(SECTION_SERVER_TICK_TOTAL, 0L);
        long known = 0L;
        for (String key : REPORT_ORDER) {
            if (SECTION_SERVER_TICK_TOTAL.equals(key)) {
                continue;
            }
            known += sections.getOrDefault(key, 0L);
        }
        long other = Math.max(0L, total - known);

        separator(requester);
        sendKey(requester, "commands.carpet.tickhealth.report.header", ticks);
        for (String key : REPORT_ORDER) {
            long nanos = sections.getOrDefault(key, 0L);
            sendSectionLine(requester, key, nanos, ticks);
        }
        sendSectionLine(requester, "other", other, ticks);
    }

    private static void sendSectionLine(ICommandSender sender, String sectionName, long nanos, int ticks) {
        double ms = nanos / (double) ticks / 1_000_000.0D;
        sendKey(sender,
                "commands.carpet.tickhealth.report.line",
                ChatMessageComponent.createFromTranslationWithSubstitutions("commands.carpet.tickhealth.section." + sectionName),
                ms);
    }

    private static void sendKey(ICommandSender sender, String translationKey, Object... args) {
        try {
            sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(translationKey, args));
        } catch (Throwable ignored) {
        }
    }

    private static double getCurrentTimeScaleUnlocked() {
        if (warpRemainingTicks > 0) {
            return WARP_TIME_SCALE;
        }
        return targetTps / DEFAULT_TPS;
    }

    private static float clampClientTimerSpeed(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed)) {
            return 1.0F;
        }
        return Math.max(MIN_CLIENT_TIMER_SPEED, Math.min(MAX_CLIENT_TIMER_SPEED, speed));
    }
}
