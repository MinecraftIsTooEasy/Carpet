package com.inf1nlty.carpet.config;

import fi.dy.masa.malilib.config.ConfigTab;
import fi.dy.masa.malilib.config.SimpleConfigs;
import fi.dy.masa.malilib.config.options.ConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigHotkey;

import java.util.ArrayList;
import java.util.List;

public class CarpetConfig extends SimpleConfigs {

    public static final ConfigBoolean showTickHud = new ConfigBoolean(
            "carpet.showTickHud", false,
            "carpet.showTickHud"
    );

    public static final ConfigDouble tpsAdjustStep = new ConfigDouble(
            "carpet.tpsAdjustStep", 10.0D, 0.1D, 10000.0D, false,
            "carpet.tpsAdjustStep"
    );

    public static final ConfigDouble tpsAdjustLowerLimit = new ConfigDouble(
            "carpet.tpsAdjustLowerLimit", 10.0D, 0.1D, 10000.0D, false,
            "carpet.tpsAdjustLowerLimit"
    );

    public static final ConfigDouble tpsAdjustUpperLimit = new ConfigDouble(
            "carpet.tpsAdjustUpperLimit", 200.0D, 0.1D, 10000.0D, false,
            "carpet.tpsAdjustUpperLimit"
    );

    public static final ConfigDouble fakeAutoRespawnSeconds = new ConfigDouble(
            "carpet.fakeAutoRespawnSeconds", 5.0D, 1.0D, 3600.0D, false,
            "carpet.fakeAutoRespawnSeconds"
    );

    public static final ConfigHotkey tpsIncreaseKey = new ConfigHotkey(
            "carpet.tpsIncreaseKey", "", "carpet.tpsIncreaseKey"
    );

    public static final ConfigHotkey tpsDecreaseKey = new ConfigHotkey(
            "carpet.tpsDecreaseKey", "", "carpet.tpsDecreaseKey"
    );

    private static final CarpetConfig Instance;

    public static final List<ConfigBase<?>> Hud;
    public static final List<ConfigBase<?>> Tick;
    public static final List<ConfigBase<?>> Total;
    public static final List<ConfigHotkey> Hotkeys;
    public static final List<ConfigTab> tabs;

    public CarpetConfig(String name, List<ConfigHotkey> hotkeys, List<ConfigBase<?>> values) {
        super(name, hotkeys, values);
    }

    public List<ConfigTab> getConfigTabs() {
        return tabs;
    }

    public static CarpetConfig getInstance() {
        return Instance;
    }

    static {
        Total = new ArrayList<>();
        tabs = new ArrayList<>();

        Hud = List.of(showTickHud);
        Tick = List.of(tpsAdjustStep, tpsAdjustLowerLimit, tpsAdjustUpperLimit, fakeAutoRespawnSeconds);
        Hotkeys = List.of(tpsIncreaseKey, tpsDecreaseKey);

        Total.addAll(Hud);
        Total.addAll(Tick);

        tabs.add(new ConfigTab("hud", Hud));
        tabs.add(new ConfigTab("tick", Tick));

        List<ConfigBase<?>> hotkeyTab = new ArrayList<>(Hotkeys);
        tabs.add(new ConfigTab("hotkey", hotkeyTab));

        Instance = new CarpetConfig("Carpet", Hotkeys, Total);
    }
}
