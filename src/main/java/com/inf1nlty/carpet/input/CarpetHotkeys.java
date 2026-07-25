package com.inf1nlty.carpet.input;

import com.inf1nlty.carpet.config.CarpetConfig;
import com.inf1nlty.carpet.util.ClientTickRateState;
import fi.dy.masa.malilib.hotkeys.IHotkeyCallback;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.KeyAction;
import net.minecraft.EntityClientPlayerMP;
import net.minecraft.Minecraft;

public final class CarpetHotkeys {

    private CarpetHotkeys() {}

    public static void register() {
        CarpetConfig.tpsIncreaseKey.getKeybind().setCallback(new AdjustTpsCallback(+1));
        CarpetConfig.tpsDecreaseKey.getKeybind().setCallback(new AdjustTpsCallback(-1));
    }

    private static final class AdjustTpsCallback implements IHotkeyCallback {
        private final int sign;

        AdjustTpsCallback(int sign) {
            this.sign = sign;
        }

        @Override
        public boolean onKeyAction(KeyAction action, IKeybind key) {
            EntityClientPlayerMP player = Minecraft.getMinecraft().thePlayer;
            if (player == null) {
                return false;
            }

            double step = CarpetConfig.tpsAdjustStep.getDoubleValue();
            double configuredLowerLimit = CarpetConfig.tpsAdjustLowerLimit.getDoubleValue();
            double configuredUpperLimit = CarpetConfig.tpsAdjustUpperLimit.getDoubleValue();
            double lowerLimit = Math.min(configuredLowerLimit, configuredUpperLimit);
            double upperLimit = Math.max(configuredLowerLimit, configuredUpperLimit);
            float current = ClientTickRateState.getServerTps();
            float target = (float) Math.max(lowerLimit, Math.min(upperLimit, current + sign * step));

            player.sendChatMessage(String.format("/tick rate %s", formatTps(target)));
            return true;
        }

        private static String formatTps(float tps) {
            if (Math.abs(tps - Math.round(tps)) < 1.0e-4F) {
                return Integer.toString(Math.round(tps));
            }
            return String.format(java.util.Locale.ROOT, "%.3f", tps);
        }
    }
}
