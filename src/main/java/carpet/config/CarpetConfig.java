package carpet.config;

import fi.dy.masa.malilib.config.ConfigTab;
import fi.dy.masa.malilib.config.SimpleConfigs;
import fi.dy.masa.malilib.config.ConfigManager;
import carpet.util.CarpetRules;
import fi.dy.masa.malilib.config.options.ConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.config.options.ConfigInteger;

import java.util.ArrayList;
import java.util.List;

public class CarpetConfig extends SimpleConfigs {

    public static final ConfigBoolean showTickHud = new ConfigBoolean("carpet.showTickHud", false, "config.comment.carpet.showTickHud");
    public static final ConfigBoolean hopperCounters = new ConfigBoolean("carpet.hopperCounters", false, "config.comment.carpet.hopperCounters");
    public static final ConfigBoolean fillUpdates = new ConfigBoolean("carpet.fillUpdates", true, "config.comment.carpet.fillUpdates");

    public static final ConfigDouble tpsAdjustStep = new ConfigDouble(
            "carpet.tpsAdjustStep",
            10.0D, 0.1D, 10000.0D, false,
            "config.comment.carpet.tpsAdjustStep"
    );

    public static final ConfigDouble tpsAdjustLowerLimit = new ConfigDouble(
            "carpet.tpsAdjustLowerLimit",
            10.0D, 0.1D, 10000.0D, false,
            "config.comment.carpet.tpsAdjustLowerLimit"
    );

    public static final ConfigDouble tpsAdjustUpperLimit = new ConfigDouble(
            "carpet.tpsAdjustUpperLimit",
            200.0D, 0.1D, 10000.0D, false,
            "config.comment.carpet.tpsAdjustUpperLimit"
    );

    public static final ConfigBoolean allowFakePlayerSpawn = new ConfigBoolean("carpet.allowFakePlayerSpawn", true, "config.comment.carpet.allowFakePlayerSpawn");

    public static final ConfigInteger maxFakePlayersPerPlayer = new ConfigInteger(
            "carpet.maxFakePlayersPerPlayer",
            0, 0, Integer.MAX_VALUE, false,
            "config.comment.carpet.maxFakePlayersPerPlayer"
    );

    public static final ConfigDouble fakeAutoRespawnSeconds = new ConfigDouble(
            "carpet.fakeAutoRespawnSeconds",
            5.0D, 1.0D, 3600.0D, false,
            "config.comment.carpet.fakeAutoRespawnSeconds"
    );

    public static final ConfigHotkey tpsIncreaseKey = new ConfigHotkey("carpet.tpsIncreaseKey", "", "config.comment.carpet.tpsIncreaseKey");

    public static final ConfigHotkey tpsDecreaseKey = new ConfigHotkey("carpet.tpsDecreaseKey", "", "config.comment.carpet.tpsDecreaseKey");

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

    public static void initialize() {
        Instance.load();
        ConfigManager.getInstance().registerConfig(Instance);
    }

    @Override
    public void save() {
        synchronized (CarpetRules.class) {
            new SavedConfigs(this).save();
        }
    }

    private static class SavedConfigs extends SimpleConfigs {

        private SavedConfigs(CarpetConfig config) {
            super(config.name, config.hotkeys, CarpetRules.valuesToSave(config.values));
            this.optionsFile = config.optionsFile;
        }
    }

    static {
        Total = new ArrayList<>();
        tabs = new ArrayList<>();

        Hud = List.of(showTickHud);
        Tick = List.of(tpsAdjustStep, tpsAdjustLowerLimit, tpsAdjustUpperLimit, hopperCounters);
        List<ConfigBase<?>> fakePlayers = List.of(allowFakePlayerSpawn, maxFakePlayersPerPlayer, fakeAutoRespawnSeconds);
        Hotkeys = List.of(tpsIncreaseKey, tpsDecreaseKey);

        Total.addAll(Hud);
        Total.addAll(Tick);
        Total.addAll(fakePlayers);
        List<ConfigBase<?>> creative = List.of(fillUpdates);
        Total.addAll(creative);

        tabs.add(new ConfigTab("hud", Hud));
        tabs.add(new ConfigTab("tick", Tick));
        tabs.add(new ConfigTab("fakePlayer", fakePlayers));
        tabs.add(new ConfigTab("creative", creative));

        List<ConfigBase<?>> hotkeyTab = new ArrayList<>(Hotkeys);
        tabs.add(new ConfigTab("hotkey", hotkeyTab));

        Instance = new CarpetConfig("Carpet", Hotkeys, Total);
    }
}
