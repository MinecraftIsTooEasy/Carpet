package carpet.command;

import carpet.util.TickController;
import carpet.util.CarpetProfiler;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ICommand;
import net.minecraft.ICommandSender;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class CommandTick implements ICommand {

    @Override
    public String getCommandName() {
        return "tick";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.carpet.tick.usage";
    }

    @Override
    public List<String> getCommandAliases() {
        return Collections.emptyList();
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            sendStatus(sender);
            return;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "freeze" -> handleFreeze(sender, args);
            case "step" -> handleStep(sender, args);
            case "rate" -> handleRate(sender, args);
            case "clientrate" -> handleClientRate(sender, args);
            case "warp" -> handleWarp(sender, args);
            case "health" -> handleHealth(sender, args);
            default -> sendKey(sender, getCommandUsage(sender));
        }
    }

    private void handleFreeze(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            TickController.setFrozen(!TickController.isFrozen());
            sendKey(sender, TickController.isFrozen()
                    ? "commands.carpet.tick.freeze.enabled"
                    : "commands.carpet.tick.freeze.disabled");
            return;
        }

        String mode = args[1].toLowerCase(Locale.ROOT);
        switch (mode) {
            case "on" -> {
                TickController.setFrozen(true);
                sendKey(sender, "commands.carpet.tick.freeze.enabled");
            }
            case "off" -> {
                TickController.setFrozen(false);
                sendKey(sender, "commands.carpet.tick.freeze.disabled");
            }
            case "status" -> sendStatus(sender);
            default -> sendKey(sender, "commands.carpet.tick.freeze.usage");
        }
    }

    private void handleStep(ICommandSender sender, String[] args) {
        if (!TickController.isFrozen()) {
            sendKey(sender, "commands.carpet.tick.step.only_frozen");
            return;
        }

        int ticks = 1;
        if (args.length >= 2) {
            Integer parsed = parseInt(args[1], 1);
            if (parsed == null || parsed <= 0) {
                sendKey(sender, "commands.carpet.tick.step.usage");
                return;
            }
            ticks = parsed;
        }

        TickController.queueSteps(ticks);
        sendKey(sender, "commands.carpet.tick.step.queued", ticks, TickController.getPendingStepTicks());
    }

    private void handleRate(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            sendKey(sender, "commands.carpet.tick.rate.current", TickController.getTargetTps());
            return;
        }

        Double parsed = parseDouble(args[1]);
        if (parsed == null || parsed <= 0.0D) {
            sendKey(sender, "commands.carpet.tick.rate.usage");
            return;
        }

        double applied = TickController.setTargetTps(parsed);
        sendKey(sender, "commands.carpet.tick.rate.set", applied);

        if (TickController.isClientRateAutoSync()) {
            TickController.syncClientRateToServer();
        } else {
            TickController.pushClientTimerSpeed();
        }
    }

    private void handleClientRate(ICommandSender sender, String[] args) {
        if (args.length == 1 || "status".equalsIgnoreCase(args[1])) {
            sendClientRateStatus(sender);
            return;
        }

        String mode = args[1].toLowerCase(Locale.ROOT);
        if ("sync".equals(mode)) {
            if (args.length == 2) {
                boolean enable = !TickController.isClientRateAutoSync();
                TickController.setClientRateAutoSync(enable);
                if (enable) {
                    TickController.syncClientRateToServer();
                    sendKey(sender, "commands.carpet.tick.clientrate.sync.enabled",
                            TickController.getClientTimerSpeed());
                } else {
                    TickController.pushClientTimerSpeed();
                    sendKey(sender, "commands.carpet.tick.clientrate.sync.disabled");
                }
                return;
            }

            String syncMode = args[2].toLowerCase(Locale.ROOT);
            switch (syncMode) {
                case "on" -> {
                    TickController.setClientRateAutoSync(true);
                    TickController.syncClientRateToServer();
                    sendKey(sender, "commands.carpet.tick.clientrate.sync.enabled",
                            TickController.getClientTimerSpeed());
                }
                case "off" -> {
                    TickController.setClientRateAutoSync(false);
                    TickController.pushClientTimerSpeed();
                    sendKey(sender, "commands.carpet.tick.clientrate.sync.disabled");
                }
                case "status" -> sendClientRateStatus(sender);
                default -> sendKey(sender, "commands.carpet.tick.clientrate.usage");
            }
            return;
        }

        Double parsed = parseDouble(args[1]);
        if (parsed == null || parsed <= 0.0D) {
            sendKey(sender, "commands.carpet.tick.clientrate.usage");
            return;
        }

        TickController.setClientRateAutoSync(false);
        float applied = TickController.setClientTimerSpeed(parsed.floatValue());
        TickController.pushClientTimerSpeed();
        sendKey(sender, "commands.carpet.tick.clientrate.set", applied);
    }

    private void sendClientRateStatus(ICommandSender sender) {
        sendKey(sender, "commands.carpet.tick.clientrate.status",
                TickController.getClientTimerSpeed(),
                TickController.isClientRateAutoSync() ? "on" : "off");
    }

    private void handleWarp(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            sendKey(sender, "commands.carpet.tick.warp.remaining", TickController.getWarpRemainingTicks());
            return;
        }

        Integer parsed = parseInt(args[1], 0);
        if (parsed == null || parsed < 0) {
            sendKey(sender, "commands.carpet.tick.warp.usage");
            return;
        }

        int ticks = parsed;
        if (ticks == 0) {
            boolean wasActive = TickController.isWarpActive();
            TickController.stopWarp();
            sendKey(sender, wasActive
                    ? "commands.carpet.tick.warp.stopped"
                    : "commands.carpet.tick.warp.not_active");

            if (wasActive && TickController.isClientRateAutoSync()) {
                TickController.syncClientRateToServer();
            }
            return;
        }

        String callback = args.length > 2 ? join(args, 2) : null;
        TickController.startWarp(ticks, sender, callback);
        if (callback == null || callback.isEmpty()) {
            sendKey(sender, "commands.carpet.tick.warp.started", ticks);
        } else {
            sendKey(sender, "commands.carpet.tick.warp.started_callback", ticks, callback);
        }

        if (TickController.isClientRateAutoSync()) {
            TickController.syncClientRateToServer();
        }
    }

    private void handleHealth(ICommandSender sender, String[] args) {
        int ticks = 100;
        if (args.length >= 2) {
            Integer parsed = parseInt(args[1], 1);
            if (parsed == null || parsed <= 0) {
                sendKey(sender, "commands.carpet.tick.health.usage");
                return;
            }
            ticks = parsed;
        }

        if (!TickController.startHealthReport(sender, ticks)) {
            if (CarpetProfiler.isRunning()) {
                sendKey(sender, "commands.carpet.profile.busy");
                return;
            }
            sendKey(sender, "commands.carpet.tickhealth.already_running", TickController.getHealthRemainingTicks());
            return;
        }
        sendKey(sender, "commands.carpet.tickhealth.started", ticks);
    }

    private void sendStatus(ICommandSender sender) {
        sendKey(sender, "commands.carpet.tick.status",
                TickController.isFrozen() ? "on" : "off",
                TickController.getPendingStepTicks(),
                TickController.getTargetTps(),
                TickController.getWarpRemainingTicks());
    }

    private static Integer parseInt(String input, int min) {
        try {
            int value = Integer.parseInt(input);
            return value < min ? null : value;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Double parseDouble(String input) {
        try {
            return Double.parseDouble(input);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static String join(String[] args, int startInclusive) {
        StringBuilder builder = new StringBuilder();
        for (int i = startInclusive; i < args.length; i++) {
            if (i > startInclusive) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }

    private static void sendKey(ICommandSender sender, String translationKey, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(translationKey, args));
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return false;
        }
        if (sender.canCommandSenderUseCommand(2, this.getCommandName())) {
            return true;
        }

        String owner = server.getServerOwner();
        return owner != null && !owner.isEmpty()
                && owner.equalsIgnoreCase(sender.getCommandSenderName());
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return complete(args[0], "freeze", "step", "rate", "clientrate", "warp", "health");
        }
        if (args.length == 2 && "freeze".equalsIgnoreCase(args[0])) {
            return complete(args[1], "on", "off", "status");
        }
        if (args.length == 2 && "clientrate".equalsIgnoreCase(args[0])) {
            return complete(args[1], "status", "sync", "0.5", "1", "2");
        }
        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "step" -> complete(args[1], "1", "20", "100");
                case "health" -> complete(args[1], "100", "200", "1200");
                case "rate" -> complete(args[1], "10", "20", "40");
                case "warp" -> complete(args[1], "0", "1200", "24000");
                default -> Collections.emptyList();
            };
        }
        if (args.length == 3
                && "clientrate".equalsIgnoreCase(args[0])
                && "sync".equalsIgnoreCase(args[1])) {
            return complete(args[2], "on", "off", "status");
        }
        return Collections.emptyList();
    }

    private static List<String> complete(String token, String... options) {
        if (token == null) {
            return Arrays.asList(options);
        }
        String lower = token.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.startsWith(lower)) {
                matches.add(option);
            }
        }
        return matches;
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return false;
    }

    @Override
    public int compareTo(@NotNull Object object) {
        return this.getCommandName().compareTo(((ICommand) object).getCommandName());
    }
}
