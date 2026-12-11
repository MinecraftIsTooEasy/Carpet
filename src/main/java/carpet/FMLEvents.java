package carpet;

import carpet.command.CarpetCommandSuggestions;
import carpet.command.CommandCounter;
import carpet.command.CommandCarpet;
import carpet.command.CommandDraw;
import carpet.command.CommandPerimeterInfo;
import carpet.command.CommandTrack;
import carpet.command.CommandDistance;
import carpet.command.CommandInfo;
import carpet.command.CommandLog;
import carpet.command.CommandPlayer;
import carpet.command.CommandProfile;
import carpet.command.CommandSpawn;
import carpet.command.CommandTick;
import carpet.command.CommandTickHealth;
import moddedmite.rustedironcore.api.event.events.CommandRegisterEvent;

public class FMLEvents {

    public static void register(CommandRegisterEvent event) {
        CommandPlayer player = new CommandPlayer();
        CommandTick tick = new CommandTick();
        CommandTickHealth health = new CommandTickHealth();
        CommandDistance distance = new CommandDistance();
        CommandInfo info = new CommandInfo();
        CommandProfile profile = new CommandProfile();
        CommandSpawn spawn = new CommandSpawn();
        CommandLog log = new CommandLog();
        CommandCounter counter = new CommandCounter();
        CommandCarpet rules = new CommandCarpet();
        CommandDraw draw = new CommandDraw();
        CommandPerimeterInfo perimeter = new CommandPerimeterInfo();
        CommandTrack track = new CommandTrack();
        event.register(player);
        event.register(tick);
        event.register(health);
        event.register(distance);
        event.register(info);
        event.register(profile);
        event.register(spawn);
        event.register(log);
        event.register(counter);
        event.register(rules);
        event.register(draw);
        event.register(perimeter);
        event.register(track);
        CarpetCommandSuggestions.register(event, player, tick, health, distance, info);
        CarpetCommandSuggestions.registerDiagnostics(event, profile, spawn, log, counter);
        CarpetCommandSuggestions.registerRemaining(event, rules, draw, perimeter, track);
    }
}
