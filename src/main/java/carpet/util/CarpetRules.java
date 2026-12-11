package carpet.util;

import carpet.config.CarpetConfig;
import fi.dy.masa.malilib.config.options.ConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import fi.dy.masa.malilib.config.options.ConfigDouble;
import fi.dy.masa.malilib.config.options.ConfigInteger;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Command access to the registered ManyLib values; persistence remains in Carpet.json. */
public class CarpetRules {

    private static final Map<ConfigBase<?>, String> temporaryDefaults = new LinkedHashMap<>();

    public static List<ConfigBase<?>> all() {
        return List.of(CarpetConfig.hopperCounters, CarpetConfig.allowFakePlayerSpawn, CarpetConfig.maxFakePlayersPerPlayer,
                CarpetConfig.fakeAutoRespawnSeconds, CarpetConfig.fillUpdates);
    }

    public static String name(ConfigBase<?> rule) {
        return rule.getName().substring("carpet.".length());
    }

    public static ConfigBase<?> find(String name) {
        return all().stream().filter(rule -> name(rule).equalsIgnoreCase(name) || rule.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public static String category(ConfigBase<?> rule) {
        if (CarpetConfig.Tick.contains(rule)) return "tick";
        if (rule == CarpetConfig.fillUpdates) return "creative";
        return "fakePlayer";
    }

    public static String value(ConfigBase<?> rule) {
        if (rule instanceof ConfigBoolean value) return value.getStringValue();
        if (rule instanceof ConfigInteger value) return value.getStringValue();
        return ((ConfigDouble) rule).getStringValue();
    }

    public static synchronized String startupValue(ConfigBase<?> rule) {
        return temporaryDefaults.getOrDefault(rule, value(rule));
    }

    public static String factoryValue(ConfigBase<?> rule) {
        if (rule instanceof ConfigBoolean value) return value.getDefaultStringValue();
        if (rule instanceof ConfigInteger value) return value.getDefaultStringValue();
        return ((ConfigDouble) rule).getDefaultStringValue();
    }

    public static synchronized boolean set(ConfigBase<?> rule, String input, boolean persist) {
        String parsed;
        try {
            if (rule instanceof ConfigBoolean) {
                if (!input.equalsIgnoreCase("true") && !input.equalsIgnoreCase("false")) return false;
                parsed = Boolean.toString(Boolean.parseBoolean(input));
            } else if (rule instanceof ConfigInteger value) {
                int integer = Integer.parseInt(input);
                if (integer < value.getMinIntegerValue() || integer > value.getMaxIntegerValue()) return false;
                parsed = Integer.toString(integer);
            } else if (rule instanceof ConfigDouble value) {
                double number = Double.parseDouble(input);
                if (!Double.isFinite(number) || number < value.getMinDoubleValue() || number > value.getMaxDoubleValue()) return false;
                parsed = Double.toString(number);
            } else {
                return false;
            }
        } catch (NumberFormatException error) {
            return false;
        }
        temporaryDefaults.putIfAbsent(rule, value(rule));
        apply(rule, parsed);
        if (persist) {
            temporaryDefaults.remove(rule);
            CarpetConfig.getInstance().save();
        }
        return true;
    }

    public static List<String> suggestions(ConfigBase<?> rule) {
        if (rule instanceof ConfigBoolean) return List.of("true", "false");
        return List.of(value(rule), factoryValue(rule)).stream().distinct().toList();
    }

    public static boolean matches(ConfigBase<?> rule, String filter) {
        String lower = filter.toLowerCase(Locale.ROOT);
        return name(rule).toLowerCase(Locale.ROOT).contains(lower) || category(rule).toLowerCase(Locale.ROOT).contains(lower);
    }

    public static synchronized List<ConfigBase<?>> valuesToSave(List<ConfigBase<?>> values) {
        List<ConfigBase<?>> snapshot = new ArrayList<>(values.size());
        for (ConfigBase<?> rule : values) {
            String saved = temporaryDefaults.get(rule);
            if (saved == null) {
                snapshot.add(rule);
            } else if (rule instanceof ConfigBoolean) {
                snapshot.add(new ConfigBoolean(rule.getName(), Boolean.parseBoolean(saved), rule.getComment()));
            } else if (rule instanceof ConfigInteger) {
                snapshot.add(new ConfigInteger(rule.getName(), Integer.parseInt(saved), rule.getComment()));
            } else {
                snapshot.add(new ConfigDouble(rule.getName(), Double.parseDouble(saved), rule.getComment()));
            }
        }
        return snapshot;
    }

    public static synchronized void resetTemporary() {
        temporaryDefaults.forEach(CarpetRules::apply);
        temporaryDefaults.clear();
    }

    private static void apply(ConfigBase<?> rule, String value) {
        if (rule instanceof ConfigBoolean config) config.setBooleanValue(Boolean.parseBoolean(value));
        else if (rule instanceof ConfigInteger config) config.setIntegerValue(Integer.parseInt(value));
        else ((ConfigDouble) rule).setDoubleValue(Double.parseDouble(value));
    }
}
