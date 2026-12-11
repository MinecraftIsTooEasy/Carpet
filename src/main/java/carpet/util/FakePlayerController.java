package carpet.util;

import carpet.config.CarpetConfig;
import carpet.helpers.EntityPlayerActionPack;
import net.minecraft.ChatMessageComponent;
import net.minecraft.ChunkCoordinates;
import net.minecraft.DemoWorldManager;
import net.minecraft.EnumGameType;
import net.minecraft.INetworkManager;
import net.minecraft.ICommandSender;
import net.minecraft.ItemInWorldManager;
import net.minecraft.NetHandler;
import net.minecraft.NetServerHandler;
import net.minecraft.NBTTagCompound;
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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class FakePlayerController {

    private static final Set<String> FAKE_PLAYER_NAMES = new LinkedHashSet<>();
    private static final Set<String> INVINCIBLE_FAKE_NAMES = new LinkedHashSet<>();
    private static final Map<String, Integer> FAKE_RESPAWN_COUNTDOWNS = new HashMap<>();
    private static final Map<String, FakeSpawnPoint> FAKE_SPAWN_POINTS = new HashMap<>();
    private static final Map<String, FakePlayerEatingController> FAKE_EATING_CONTROLLERS = new HashMap<>();
    private static final Map<String, EntityPlayerActionPack> FAKE_ACTIONS = new HashMap<>();
    private static boolean restored;

    public static synchronized void reset() {
        stopEating();
        for (EntityPlayerActionPack actions : FAKE_ACTIONS.values()) {
            actions.stopAll();
        }
        FAKE_ACTIONS.clear();
        FAKE_EATING_CONTROLLERS.clear();
        FAKE_PLAYER_NAMES.clear();
        INVINCIBLE_FAKE_NAMES.clear();
        FAKE_RESPAWN_COUNTDOWNS.clear();
        FAKE_SPAWN_POINTS.clear();
        restored = false;
    }

    public static synchronized void restoreFakePlayers(MinecraftServer server) {
        if (restored) return;
        restored = true;
        for (NBTTagCompound saved : FakePlayerSavedData.get(server.worldServerForDimension(0)).getPlayers()) {
            if (!saved.getBoolean("Active")) continue;
            try {
                spawnFake(saved.getString("Name"), server, null, null, null, true);
            } catch (RuntimeException error) {
                server.getLogAgent().logSevereException("Failed to restore fake player " + saved.getString("Name"), error);
            }
        }
    }

    public static FakePlayerEatingSettings getEatingSettings(ServerPlayer fake) {
        return FakePlayerSavedData.get(fake.mcServer.worldServerForDimension(0)).getEatingSettings(fake.getCommandSenderName());
    }

    public static void saveEatingSettings(ServerPlayer fake) {
        FakePlayerSavedData.get(fake.mcServer.worldServerForDimension(0)).saveEatingSettings(fake.getCommandSenderName());
        if (!getEatingSettings(fake).isEnabled()) {
            removeEatingController(fake.getCommandSenderName());
        } else {
            FakePlayerEatingController controller = FAKE_EATING_CONTROLLERS.get(fake.getCommandSenderName().toLowerCase(Locale.ROOT));
            if (controller != null) {
                controller.onSettingsChanged();
            }
        }
    }

    public static void stopEating() {
        for (FakePlayerEatingController controller : FAKE_EATING_CONTROLLERS.values()) {
            controller.stop();
        }
    }

    public static void stopEating(ServerPlayer fake) {
        FakePlayerEatingController controller = FAKE_EATING_CONTROLLERS.get(fake.getCommandSenderName().toLowerCase(Locale.ROOT));
        if (controller != null) {
            controller.stop();
        }
    }

    /**
     * Starts or continues managed eating for a fake player.
     *
     * @return {@code true} if eating is already active or was started; automation should yield
     */
    public static boolean tryEat(ServerPlayer fake) {
        if (!isFakePlayer(fake) || !getEatingSettings(fake).isEnabled()) {
            return false;
        }
        return FAKE_EATING_CONTROLLERS.computeIfAbsent(fake.getCommandSenderName().toLowerCase(Locale.ROOT),
                ignored -> new FakePlayerEatingController(fake, getEatingSettings(fake))).tryEat();
    }

    public static EntityPlayerActionPack getActionPack(ServerPlayer fake) {
        return FAKE_ACTIONS.computeIfAbsent(fake.getCommandSenderName().toLowerCase(Locale.ROOT),
                ignored -> new EntityPlayerActionPack(fake));
    }

    /** Explicit player commands take priority over optional automatic fishing. */
    public static boolean isPerformingActions(ServerPlayer fake) {
        EntityPlayerActionPack actions = FAKE_ACTIONS.get(fake.getCommandSenderName().toLowerCase(Locale.ROOT));
        return actions != null && actions.isActive();
    }

    public static boolean isExecutingAction(ServerPlayer player) {
        EntityPlayerActionPack actions = FAKE_ACTIONS.get(player.getCommandSenderName().toLowerCase(Locale.ROOT));
        return actions != null && actions.isExecutingAction() && isFakePlayer(player);
    }

    public static void pauseActions(ServerPlayer fake) {
        EntityPlayerActionPack actions = FAKE_ACTIONS.get(fake.getCommandSenderName().toLowerCase(Locale.ROOT));
        if (actions != null) {
            actions.pause();
        }
    }

    private static void removeActions(String name) {
        EntityPlayerActionPack actions = FAKE_ACTIONS.remove(name.toLowerCase(Locale.ROOT));
        if (actions != null) {
            actions.stopAll();
        }
    }

    public static ServerPlayer getManageableFake(String name, ICommandSender sender) {
        String normalized = normalizeName(name);
        ServerPlayer fake = normalized == null ? null : getOnlinePlayer(normalized);
        if (fake == null || !isKnownFakeName(normalized) || !isFakePlayer(fake)) {
            sendKey(sender, "commands.carpet.player.kill.not_fake", name);
            return null;
        }
        if (!canManageFake(sender, normalized)) {
            sendKey(sender, "commands.carpet.player.not_owner", normalized);
            return null;
        }
        return fake;
    }

    private static void removeEatingController(String name) {
        FakePlayerEatingController controller = FAKE_EATING_CONTROLLERS.remove(name.toLowerCase(Locale.ROOT));
        if (controller != null) {
            controller.stop();
        }
    }

    public static synchronized boolean spawnFake(String name, ICommandSender sender) {
        return spawnFake(name, sender, null, null, null);
    }

    public static synchronized boolean spawnFake(String name, ICommandSender sender, Double x, Double y, Double z) {
        return spawnFake(name, sender, x, y, z, false);
    }

    private static boolean spawnFake(String name, ICommandSender sender, Double x, Double y, Double z, boolean restoring) {
        return spawnFake(name, sender, x, y, z, restoring, null);
    }

    public static synchronized boolean spawnFake(String name, ICommandSender sender, Double x, Double y, Double z, WorldServer world, EnumGameType mode) {
        return spawnFake(name, sender, x, y, z, false, new SpawnOptions(world, mode, null));
    }

    private static boolean spawnFake(String name, ICommandSender sender, Double x, Double y, Double z, boolean restoring, SpawnOptions options) {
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

        FakePlayerSavedData data = FakePlayerSavedData.get(server.worldServerForDimension(0));
        NBTTagCompound saved = data.getPlayer(normalized);
        boolean shadowing = options != null && options.shadowData != null;
        if (!restoring && !shadowing && !isAdministrator(sender)) {
            if (!CarpetConfig.allowFakePlayerSpawn.getBooleanValue()) {
                sendKey(sender, "commands.carpet.player.spawn.disabled");
                return false;
            }
            if (saved != null && !canManageFake(sender, normalized)) {
                sendKey(sender, "commands.carpet.player.not_owner", normalized);
                return false;
            }
            int limit = CarpetConfig.maxFakePlayersPerPlayer.getIntegerValue();
            if (limit > 0 && getManageableFakeNames(sender).size() >= limit) {
                sendKey(sender, "commands.carpet.player.spawn.limit_reached", limit);
                return false;
            }
            if (saved == null) {
                for (String playerName : config.getAvailablePlayerDat()) {
                    if (playerName.equalsIgnoreCase(normalized)) {
                        sendKey(sender, "commands.carpet.player.spawn.name_in_use", normalized);
                        return false;
                    }
                }
            }
        }
        if (saved != null) normalized = saved.getString("Name");
        WorldServer targetWorld = options != null && options.world != null ? options.world : getSenderWorldOrOverworld(server, sender);
        ItemInWorldManager worldManager = server.isDemo()
                ? new DemoWorldManager(targetWorld)
                : new ItemInWorldManager(targetWorld);

        ServerPlayer fake = new ServerPlayer(server, targetWorld, normalized, worldManager);
        NetServerHandler netHandler = new NetServerHandler(server, new DummyNetworkManager(), fake);
        NBTTagCompound playerData;
        if (shadowing) {
            playerData = options.shadowData;
            fake.readFromNBT(playerData);
        } else {
            playerData = config.readPlayerDataFromFile(fake);
        }
        FakeSpawnPoint spawnPoint = saved == null ? null : FakeSpawnPoint.read(saved.getCompoundTag("Respawn"));

        if (shadowing) {
            targetWorld = options.world;
        } else if (restoring && playerData != null) {
            targetWorld = server.worldServerForDimension(fake.dimension);
        } else if (restoring && spawnPoint != null) {
            targetWorld = server.worldServerForDimension(spawnPoint.dimension);
            fake.setLocationAndAngles(spawnPoint.x, spawnPoint.y, spawnPoint.z, spawnPoint.yaw, spawnPoint.pitch);
        } else {
            if (x != null && y != null && z != null) {
                fake.setLocationAndAngles(x, y, z, 0.0F, 0.0F);
            } else {
                placeAtSenderOrSpawn(fake, targetWorld, sender);
            }
            if (sender instanceof ServerPlayer player) {
                setFakeRotation(fake, player.rotationYaw, player.rotationPitch);
            }
        }
        fake.dimension = targetWorld.provider.dimensionId;
        fake.setWorld(targetWorld);
        worldManager.setWorld(targetWorld);
        setFakeRotation(fake, fake.rotationYaw, fake.rotationPitch);
        worldManager.initializeGameType(targetWorld.getWorldInfo().getGameType());

        config.playerLoggedIn(fake);
        if (options != null && options.gameType != null) fake.setGameType(options.gameType);
        server.getNetworkThread().addPlayer(netHandler);

        String lowerName = normalized.toLowerCase(Locale.ROOT);
        FAKE_PLAYER_NAMES.add(lowerName);
        FAKE_SPAWN_POINTS.put(lowerName, restoring && spawnPoint != null ? spawnPoint
                : new FakeSpawnPoint(fake.dimension, fake.posX, fake.posY, fake.posZ, fake.rotationYaw, fake.rotationPitch));
        if (!shadowing && saved != null && saved.getBoolean("Invincible")) INVINCIBLE_FAKE_NAMES.add(lowerName);
        if (saved == null || shadowing) {
            NBTTagCompound registration = new NBTTagCompound();
            registration.setString("Name", normalized);
            registration.setString("Owner", shadowing ? normalized : sender instanceof ServerPlayer ? sender.getCommandSenderName() : "");
            data.putPlayer(registration);
        }
        saveFakeState(fake, true);
        sendKey(sender, "commands.carpet.player.spawn.ok", normalized);
        return true;
    }

    public static synchronized void shadow(String name, ICommandSender sender) {
        ServerPlayer player = getOnlinePlayer(name);
        if (player == null || isFakePlayer(player) || player.isDead || player.getHealth() <= 0) {
            sendKey(sender, "commands.carpet.player.shadow.invalid");
            return;
        }
        if (player != sender && !isAdministrator(sender)) {
            sendKey(sender, "commands.carpet.player.not_owner", name);
            return;
        }
        if (MinecraftServer.isPlayerHostingGame(player)) {
            sendKey(sender, "commands.carpet.player.shadow.host");
            return;
        }
        if (!isAdministrator(sender)) {
            if (!CarpetConfig.allowFakePlayerSpawn.getBooleanValue()) {
                sendKey(sender, "commands.carpet.player.spawn.disabled");
                return;
            }
            int limit = CarpetConfig.maxFakePlayersPerPlayer.getIntegerValue();
            if (limit > 0 && getManageableFakeNames(sender).size() >= limit) {
                sendKey(sender, "commands.carpet.player.spawn.limit_reached", limit);
                return;
            }
        }
        player.closeScreen();
        player.mountEntityAndWakeUp();
        NBTTagCompound state = new NBTTagCompound();
        player.writeToNBT(state);
        WorldServer world = player.getServerForPlayer();
        EnumGameType mode = player.theItemInWorldManager.getGameType();
        player.playerNetServerHandler.kickPlayerFromServer("Replaced by a Carpet shadow player");
        world.removePlayerEntityDangerously(player);
        spawnFake(player.getCommandSenderName(), sender, null, null, null, false, new SpawnOptions(world, mode, state));
    }

    public static synchronized void preparePlayerLogin(String name) {
        ServerPlayer online = getOnlinePlayer(name);
        if (online != null && isFakePlayer(online)) removeFakeInternal(name);
    }

    private record SpawnOptions(WorldServer world, EnumGameType gameType, NBTTagCompound shadowData) {

    }

    public static synchronized int removeFake(String name, ICommandSender sender) {
        if ("*".equals(name) || "all".equalsIgnoreCase(name)) {
            List<String> names = getManageableFakeNames(sender);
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

        if (!canManageFake(sender, normalized)) {
            sendKey(sender, "commands.carpet.player.not_owner", normalized);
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

    public static synchronized int reportFakePosition(String name, ICommandSender sender) {
        if ("*".equals(name) || "all".equalsIgnoreCase(name)) {
            List<String> names = getOnlineFakeNames();
            if (names.isEmpty()) {
                sendKey(sender, "commands.carpet.player.pos.none");
                return 0;
            }

            int reported = 0;
            for (String fakeName : names) {
                ServerPlayer fake = getOnlinePlayer(fakeName);
                if (fake == null) {
                    continue;
                }
                sendPositionMessage(sender, fake);
                reported++;
            }
            return reported;
        }

        String normalized = normalizeName(name);
        if (normalized == null) {
            sendKey(sender, "commands.carpet.player.spawn.invalid_name", name);
            return 0;
        }

        ServerPlayer fake = getOnlinePlayer(normalized);
        if (fake == null || !isKnownFakeName(fake.getCommandSenderName())) {
            sendKey(sender, "commands.carpet.player.kill.not_fake", normalized);
            return 0;
        }

        sendPositionMessage(sender, fake);
        return 1;
    }

    public static synchronized boolean isKnownFakeName(String name) {
        if (name == null) {
            return false;
        }
        return FAKE_PLAYER_NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    public static boolean isFakePlayer(ServerPlayer player) {
        return player.playerNetServerHandler != null
                && player.playerNetServerHandler.netManager instanceof DummyNetworkManager;
    }

    public static boolean isAdministrator(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return false;
        if (sender instanceof ServerPlayer) {
            String owner = server.getServerOwner();
            return server.getConfigurationManager().isPlayerOpped(sender.getCommandSenderName())
                    || owner != null && owner.equalsIgnoreCase(sender.getCommandSenderName());
        }
        return sender.canCommandSenderUseCommand(2, "player");
    }

    public static boolean canManageFake(ICommandSender sender, String name) {
        if (isAdministrator(sender)) return true;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || !(sender instanceof ServerPlayer)) return false;
        NBTTagCompound saved = FakePlayerSavedData.get(server.worldServerForDimension(0)).getPlayer(name);
        return saved != null && sender.getCommandSenderName().equalsIgnoreCase(saved.getString("Owner"));
    }

    public static List<String> getManageableFakeNames(ICommandSender sender) {
        List<String> names = new ArrayList<>(getOnlineFakeNames());
        names.removeIf(name -> !canManageFake(sender, name));
        return names;
    }

    public static List<String> getSpawnableFakeNames(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return Collections.emptyList();
        }
        ServerConfigurationManager config = server.getConfigurationManager();
        FakePlayerSavedData data = FakePlayerSavedData.get(server.worldServerForDimension(0));
        List<String> names = new ArrayList<>();
        for (NBTTagCompound saved : data.getPlayers()) {
            String name = saved.getString("Name");
            if (config.getPlayerForUsername(name) == null && canManageFake(sender, name)) {
                names.add(name);
            }
        }
        String[] playerDataNames = config.getAvailablePlayerDat();
        for (String name : List.of("Steve", "Alex")) {
            if (config.getPlayerForUsername(name) != null || data.getPlayer(name) != null) {
                continue;
            }
            boolean existingPlayer = false;
            for (String playerName : playerDataNames) {
                if (playerName.equalsIgnoreCase(name)) {
                    existingPlayer = true;
                    break;
                }
            }
            if (!existingPlayer) {
                names.add(name);
            }
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static synchronized void copyFakeRotation(String name, ICommandSender sender) {
        if (!(sender instanceof ServerPlayer player)) {
            sendKey(sender, "commands.carpet.player.look.only_player");
            return;
        }
        String normalized = normalizeName(name);
        ServerPlayer fake = normalized == null ? null : getOnlinePlayer(normalized);
        if (fake == null || !isKnownFakeName(normalized) || !isFakePlayer(fake)) {
            sendKey(sender, "commands.carpet.player.kill.not_fake", name);
            return;
        }
        if (!canManageFake(sender, normalized)) {
            sendKey(sender, "commands.carpet.player.not_owner", normalized);
            return;
        }
        setFakeRotation(fake, player.rotationYaw, player.rotationPitch);
        saveFakeRotation(fake);
        sendKey(sender, "commands.carpet.player.look.ok", fake.getCommandSenderName());
    }

    public static void look(ServerPlayer fake, float yaw, float pitch) {
        setFakeRotation(fake, yaw % 360.0F, Math.max(-90.0F, Math.min(90.0F, pitch)));
        saveFakeRotation(fake);
    }

    private static void saveFakeRotation(ServerPlayer fake) {
        String normalized = fake.getCommandSenderName();
        String lower = normalized.toLowerCase(Locale.ROOT);
        FakeSpawnPoint spawnPoint = FAKE_SPAWN_POINTS.get(lower);
        FAKE_SPAWN_POINTS.put(lower, new FakeSpawnPoint(spawnPoint.dimension,
                spawnPoint.x, spawnPoint.y, spawnPoint.z, fake.rotationYaw, fake.rotationPitch));
        saveFakeState(fake, true);
    }

    private static void setFakeRotation(ServerPlayer fake, float yaw, float pitch) {
        fake.prevRotationYaw = fake.rotationYaw = yaw;
        fake.prevRotationPitch = fake.rotationPitch = pitch;
        fake.prevRotationYawHead = fake.rotationYawHead = yaw;
        fake.prevRenderYawOffset = fake.renderYawOffset = yaw;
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

        if (!isKnownFakeName(fake.getCommandSenderName()) || !isFakePlayer(fake)) {
            return false;
        }

        removeEatingController(name);
        removeActions(name);
        config.playerLoggedOut(fake);
        // MITE otherwise keeps the dead instance in its chunk until the next world tick.
        fake.worldObj.removePlayerEntityDangerously(fake);
        fake.playerNetServerHandler.connectionClosed = true;
        saveFakeState(fake, false);
        String lower = fake.getCommandSenderName().toLowerCase(Locale.ROOT);
        FAKE_PLAYER_NAMES.remove(lower);
        INVINCIBLE_FAKE_NAMES.remove(lower);
        FAKE_RESPAWN_COUNTDOWNS.remove(lower);
        FAKE_SPAWN_POINTS.remove(lower);
        return true;
    }

    public static synchronized boolean isInvincible(String name) {
        if (name == null) return false;
        return INVINCIBLE_FAKE_NAMES.contains(name.toLowerCase(Locale.ROOT));
    }

    public static synchronized boolean setInvincible(String name, boolean value) {
        if (!isKnownFakeName(name)) return false;
        ServerPlayer fake = getOnlinePlayer(name);
        if (fake == null || !isFakePlayer(fake)) return false;
        String lower = name.toLowerCase(Locale.ROOT);
        if (value) INVINCIBLE_FAKE_NAMES.add(lower);
        else INVINCIBLE_FAKE_NAMES.remove(lower);
        saveFakeState(fake, true);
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
            if (fake == null || !isFakePlayer(fake)) continue;

            if (fake.isDead || fake.getHealth() <= 0.0F) {
                removeEatingController(lower);
                removeActions(lower);
                tickFakeRespawnCountdown(config, lower, fake);
                continue;
            }

            synchronized (FakePlayerController.class) {
                FAKE_RESPAWN_COUNTDOWNS.remove(lower);
            }

            long profileStart = CarpetProfiler.startSection(fake.worldObj);
            try {
                EntityPlayerActionPack actions = FAKE_ACTIONS.get(lower);
                if (actions != null) {
                    actions.tick();
                }
                fake.onUpdateEntity();
                FAKE_EATING_CONTROLLERS.computeIfAbsent(lower,
                        ignored -> new FakePlayerEatingController(fake, getEatingSettings(fake))).tick();
                config.serverUpdateMountedMovingPlayer(fake);
            } catch (Throwable t) {
                System.err.println("[Carpet] Failed to tick fake player " + lower + ": " + t);
            } finally {
                CarpetProfiler.finish(fake, profileStart);
            }
        }
    }

    private static void tickFakeRespawnCountdown(ServerConfigurationManager config, String lowerName, ServerPlayer deadFake) {
        int countdown;
        synchronized (FakePlayerController.class) {
            Integer current = FAKE_RESPAWN_COUNTDOWNS.get(lowerName);
            countdown = (current != null ? current : getAutoRespawnSeconds() * 20) - 1;

            if (countdown <= 0) {
                FAKE_RESPAWN_COUNTDOWNS.remove(lowerName);
            } else {
                FAKE_RESPAWN_COUNTDOWNS.put(lowerName, countdown);
            }
        }

        if (countdown <= 0) {
            respawnFake(config, deadFake);
        }
    }

    private static int getAutoRespawnSeconds() {
        double configured = CarpetConfig.fakeAutoRespawnSeconds.getDoubleValue();
        if (Double.isNaN(configured) || Double.isInfinite(configured)) {
            return 5;
        }
        int rounded = (int) Math.round(configured);
        return Math.max(1, Math.min(3600, rounded));
    }

    private static void respawnFake(ServerConfigurationManager config, ServerPlayer deadFake) {
        try {
            String lowerName = deadFake.getCommandSenderName().toLowerCase(Locale.ROOT);
            FakeSpawnPoint spawnPoint;
            synchronized (FakePlayerController.class) {
                spawnPoint = FAKE_SPAWN_POINTS.get(lowerName);
            }

            int targetDimension = spawnPoint != null ? spawnPoint.dimension : deadFake.dimension;
            if (spawnPoint != null) {
                deadFake.setSpawnChunk(new ChunkCoordinates((int) Math.floor(spawnPoint.x),
                        (int) Math.floor(spawnPoint.y), (int) Math.floor(spawnPoint.z)), true);
            }
            ServerPlayer respawned = config.respawnPlayer(deadFake, targetDimension, false);

            if (respawned != null && spawnPoint != null) {
                respawned.playerNetServerHandler.playerEntity = respawned;
                respawned.setLocationAndAngles(spawnPoint.x, spawnPoint.y, spawnPoint.z, spawnPoint.yaw, spawnPoint.pitch);
                // The exact saved position may now be obstructed; keep native respawn collision clearance.
                while (!respawned.worldObj.getCollidingBoundingBoxes(respawned, respawned.boundingBox).isEmpty()) {
                    respawned.setPosition(respawned.posX, respawned.posY + 1.0D, respawned.posZ);
                }
                setFakeRotation(respawned, spawnPoint.yaw, spawnPoint.pitch);
                respawned.setPositionAndUpdate(respawned.posX, respawned.posY, respawned.posZ);
            }
        } catch (Throwable t) {
            System.err.println("[Carpet] Failed to respawn fake player " + deadFake.getCommandSenderName() + ": " + t);
        }
    }

    private static ServerPlayer getOnlinePlayer(String name) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return null;
        }
        return server.getConfigurationManager().getPlayerForUsername(name);
    }

    private static void saveFakeState(ServerPlayer fake, boolean active) {
        String lower = fake.getCommandSenderName().toLowerCase(Locale.ROOT);
        FakePlayerSavedData data = FakePlayerSavedData.get(fake.mcServer.worldServerForDimension(0));
        NBTTagCompound saved = data.getPlayer(lower);
        NBTTagCompound tag = saved == null ? new NBTTagCompound() : (NBTTagCompound) saved.copy();
        tag.setString("Name", fake.getCommandSenderName());
        tag.setBoolean("Active", active);
        tag.setBoolean("Invincible", INVINCIBLE_FAKE_NAMES.contains(lower));
        tag.setCompoundTag("Respawn", FAKE_SPAWN_POINTS.get(lower).write());
        data.putPlayer(tag);
    }

    private static void sendPositionMessage(ICommandSender sender, ServerPlayer fake) {
        sendKey(sender, "commands.carpet.player.pos.entry",
                fake.getCommandSenderName(), fake.dimension,
                formatCoordinate(fake.posX), formatCoordinate(fake.posY), formatCoordinate(fake.posZ));
    }

    private static String formatCoordinate(double value) {
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        if (formatted.endsWith("00")) {
            return formatted.substring(0, formatted.length() - 1);
        }
        if (formatted.endsWith("0")) {
            return formatted.substring(0, formatted.length() - 1);
        }
        return formatted;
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
            reset();
            return;
        }

        ServerConfigurationManager config = server.getConfigurationManager();
        FAKE_PLAYER_NAMES.removeIf(name -> {
            ServerPlayer player = config.getPlayerForUsername(name);
            return player == null || !isFakePlayer(player);
        });
        INVINCIBLE_FAKE_NAMES.removeIf(name -> !FAKE_PLAYER_NAMES.contains(name));
        FAKE_RESPAWN_COUNTDOWNS.keySet().removeIf(name -> !FAKE_PLAYER_NAMES.contains(name));
        FAKE_SPAWN_POINTS.keySet().removeIf(name -> !FAKE_PLAYER_NAMES.contains(name));
        for (String name : new ArrayList<>(FAKE_EATING_CONTROLLERS.keySet())) {
            if (!FAKE_PLAYER_NAMES.contains(name)) {
                removeEatingController(name);
            }
        }
        for (String name : new ArrayList<>(FAKE_ACTIONS.keySet())) {
            if (!FAKE_PLAYER_NAMES.contains(name)) {
                removeActions(name);
            }
        }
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

    private static final class FakeSpawnPoint {
        private final int dimension;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;
        private final float pitch;

        private FakeSpawnPoint(int dimension, double x, double y, double z, float yaw, float pitch) {
            this.dimension = dimension;
            this.x = x;
            this.y = y;
            this.z = z;
            this.yaw = yaw;
            this.pitch = pitch;
        }

        private NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Dimension", this.dimension);
            tag.setDouble("X", this.x);
            tag.setDouble("Y", this.y);
            tag.setDouble("Z", this.z);
            tag.setFloat("Yaw", this.yaw);
            tag.setFloat("Pitch", this.pitch);
            return tag;
        }

        private static FakeSpawnPoint read(NBTTagCompound tag) {
            double x = tag.getDouble("X");
            double y = tag.getDouble("Y");
            double z = tag.getDouble("Z");
            float yaw = tag.getFloat("Yaw");
            float pitch = tag.getFloat("Pitch");
            if (!tag.hasKey("Dimension") || !Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return null;
            return new FakeSpawnPoint(tag.getInteger("Dimension"), x, y, z, yaw, pitch);
        }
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
