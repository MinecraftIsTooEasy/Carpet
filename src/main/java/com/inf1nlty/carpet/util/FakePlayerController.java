package com.inf1nlty.carpet.util;

import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkCoordinates;
import net.minecraft.DemoWorldManager;
import net.minecraft.INetworkManager;
import net.minecraft.ICommandSender;
import net.minecraft.ItemInWorldManager;
import net.minecraft.NetHandler;
import net.minecraft.NetServerHandler;
import net.minecraft.Packet;
import net.minecraft.ServerConfigurationManager;
import net.minecraft.ServerPlayer;
import net.minecraft.World;
import net.minecraft.WorldServer;
import net.minecraft.server.MinecraftServer;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class FakePlayerController {

    private static final Set<String> FAKE_PLAYER_NAMES = new LinkedHashSet<>();
    private static final Set<String> INVINCIBLE_FAKE_NAMES = new LinkedHashSet<>();

    private FakePlayerController() {
    }

    public static synchronized boolean spawnFake(String name, ICommandSender sender) {
        String normalized = normalizeName(name);
        if (normalized == null) {
            sendKey(sender, "commands.carpet.player.spawn.invalid_name", name);
            return false;
        }

        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            sendKey(sender, "commands.carpet.player.error.server_unavailable");
            return false;
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        if (config.getPlayerForUsername(normalized) != null) {
            sendKey(sender, "commands.carpet.player.spawn.name_in_use", normalized);
            return false;
        }

        WorldServer targetWorld = getSenderWorldOrOverworld(server, sender);
        ItemInWorldManager worldManager = server.isDemo()
                ? new DemoWorldManager(targetWorld)
                : new ItemInWorldManager(targetWorld);

        ServerPlayer fake = new ServerPlayer(server, targetWorld, normalized, worldManager);
        NetServerHandler netHandler = new NetServerHandler(server, new DummyNetworkManager(), fake);

        placeAtSenderOrSpawn(fake, targetWorld, sender);
        worldManager.initializeGameType(targetWorld.getWorldInfo().getGameType());

        config.playerLoggedIn(fake);
        server.getNetworkThread().addPlayer(netHandler);

        FAKE_PLAYER_NAMES.add(normalized.toLowerCase(Locale.ROOT));
        sendKey(sender, "commands.carpet.player.spawn.ok", normalized);
        return true;
    }

    public static synchronized int removeFake(String name, ICommandSender sender) {
        if ("*".equals(name) || "all".equalsIgnoreCase(name)) {
            List<String> names = new ArrayList<>(getOnlineFakeNames());
            if (names.isEmpty()) {
                sendKey(sender, "commands.carpet.player.kill.none");
                return 0;
            }

            int removed = 0;
            for (String fakeName : names) {
                if (removeFakeInternal(fakeName)) {
                    removed++;
                }
            }
            sendKey(sender, "commands.carpet.player.kill.all_ok", removed);
            return removed;
        }

        String normalized = normalizeName(name);
        if (normalized == null) {
            sendKey(sender, "commands.carpet.player.spawn.invalid_name", name);
            return 0;
        }

        if (!isFakeNameOnline(normalized)) {
            sendKey(sender, "commands.carpet.player.kill.not_fake", normalized);
            return 0;
        }

        if (removeFakeInternal(normalized)) {
            sendKey(sender, "commands.carpet.player.kill.ok", normalized);
            return 1;
        }

        sendKey(sender, "commands.carpet.player.kill.not_found", normalized);
        return 0;
    }

    public static synchronized List<String> getOnlineFakeNames() {
        cleanupStaleNames();

        if (FAKE_PLAYER_NAMES.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> result = new ArrayList<>();
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return result;
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        for (String lowerName : FAKE_PLAYER_NAMES) {
            ServerPlayer player = config.getPlayerForUsername(lowerName);
            if (player != null) {
                result.add(player.getCommandSenderName());
            }
        }
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    public static synchronized boolean isKnownFakeName(String name) {
        if (name == null) {
            return false;
        }
        return FAKE_PLAYER_NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    private static boolean removeFakeInternal(String name) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return false;
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        ServerPlayer fake = config.getPlayerForUsername(name);
        if (fake == null) {
            FAKE_PLAYER_NAMES.remove(name.toLowerCase(Locale.ROOT));
            return false;
        }

        if (!isKnownFakeName(fake.getCommandSenderName())) {
            return false;
        }

        config.playerLoggedOut(fake);
        String lower = fake.getCommandSenderName().toLowerCase(Locale.ROOT);
        FAKE_PLAYER_NAMES.remove(lower);
        INVINCIBLE_FAKE_NAMES.remove(lower);
        return true;
    }

    public static synchronized boolean isInvincible(String name) {
        if (name == null) return false;
        return INVINCIBLE_FAKE_NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    public static synchronized boolean setInvincible(String name, boolean value) {
        if (!isKnownFakeName(name)) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (value) INVINCIBLE_FAKE_NAMES.add(lower);
        else INVINCIBLE_FAKE_NAMES.remove(lower);
        return true;
    }

    public static synchronized List<String> getInvincibleFakeNames() {
        if (INVINCIBLE_FAKE_NAMES.isEmpty()) return Collections.emptyList();
        List<String> online = getOnlineFakeNames();
        List<String> result = new ArrayList<>();
        for (String name : online) {
            if (INVINCIBLE_FAKE_NAMES.contains(name.toLowerCase(Locale.ROOT))) {
                result.add(name);
            }
        }
        return result;
    }

    public static void tickFakePlayers() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return;

        List<String> names;
        synchronized (FakePlayerController.class) {
            if (FAKE_PLAYER_NAMES.isEmpty()) return;
            names = new ArrayList<>(FAKE_PLAYER_NAMES);
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        for (String lower : names) {
            ServerPlayer fake = config.getPlayerForUsername(lower);
            if (fake == null || fake.isDead) continue;
            try {
                fake.onUpdateEntity();
                config.serverUpdateMountedMovingPlayer(fake);
            } catch (Throwable t) {
                System.err.println("[Carpet] Failed to tick fake player " + lower + ": " + t);
            }
        }
    }

    private static boolean isFakeNameOnline(String name) {
        if (!isKnownFakeName(name)) {
            return false;
        }

        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return false;
        }
        return server.getConfigurationManager().getPlayerForUsername(name) != null;
    }

    private static void cleanupStaleNames() {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            FAKE_PLAYER_NAMES.clear();
            return;
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        FAKE_PLAYER_NAMES.removeIf(name -> config.getPlayerForUsername(name) == null);
    }

    private static String normalizeName(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (!trimmed.matches("^[A-Za-z0-9_]{1,16}$")) {
            return null;
        }
        return trimmed;
    }

    private static WorldServer getSenderWorldOrOverworld(MinecraftServer server, ICommandSender sender) {
        World world = sender.getEntityWorld();
        if (world instanceof WorldServer worldServer) {
            return worldServer;
        }
        return server.worldServerForDimension(0);
    }

    private static void placeAtSenderOrSpawn(ServerPlayer fake, WorldServer world, ICommandSender sender) {
        ChunkCoordinates senderPos = sender.getPlayerCoordinates();
        if (senderPos != null) {
            fake.setLocationAndAngles(senderPos.posX + 0.5D, senderPos.posY, senderPos.posZ + 0.5D, 0.0F, 0.0F);
            return;
        }

        ChunkCoordinates spawn = world.getSpawnPoint();
        fake.setLocationAndAngles(spawn.posX + 0.5D, spawn.posY, spawn.posZ + 0.5D, 0.0F, 0.0F);
    }

    private static void sendKey(ICommandSender sender, String key, Object... args) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromTranslationWithSubstitutions(key, args));
    }

    private static final class DummyNetworkManager implements INetworkManager {
        private static final SocketAddress SOCKET_ADDRESS = new InetSocketAddress("127.0.0.1", 0);
        private NetHandler netHandler;

        @Override
        public void setNetHandler(NetHandler handler) {
            this.netHandler = handler;
        }

        @Override
        public void addToSendQueue(Packet packet) {
        }

        @Override
        public void wakeThreads() {
        }

        @Override
        public void processReadPackets() {
        }

        @Override
        public int clearReceivedPackets() {
            return 0;
        }

        @Override
        public SocketAddress getSocketAddress() {
            return SOCKET_ADDRESS;
        }

        @Override
        public void serverShutdown() {
        }

        @Override
        public int packetSize() {
            return 0;
        }

        @Override
        public void networkShutdown(String reason, Object... args) {
        }

        @Override
        public void closeConnections() {
            this.netHandler = null;
        }
    }
}
