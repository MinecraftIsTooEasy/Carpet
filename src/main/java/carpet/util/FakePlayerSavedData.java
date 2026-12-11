package carpet.util;

import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;
import net.minecraft.World;
import net.minecraft.WorldSavedData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Per-save fake-player roster. Inventories remain in the native player files. */
public final class FakePlayerSavedData extends WorldSavedData {

    private static final String DATA_NAME = "carpet_fake_players";
    private final Map<String, NBTTagCompound> players = new LinkedHashMap<>();
    private final Map<String, FakePlayerEatingSettings> eatingSettings = new LinkedHashMap<>();
    private int version = 1;

    public FakePlayerSavedData(String name) {
        super(name);
    }

    static FakePlayerSavedData get(World overworld) {
        FakePlayerSavedData data = (FakePlayerSavedData) overworld.loadItemData(FakePlayerSavedData.class, DATA_NAME);
        if (data == null) {
            data = new FakePlayerSavedData(DATA_NAME);
            overworld.setItemData(DATA_NAME, data);
        }
        if (data.version != 1) {
            throw new IllegalStateException("Unsupported Carpet fake-player data version: " + data.version);
        }
        return data;
    }

    NBTTagCompound getPlayer(String name) {
        return this.players.get(name.toLowerCase(Locale.ROOT));
    }

    List<NBTTagCompound> getPlayers() {
        return new ArrayList<>(this.players.values());
    }

    void putPlayer(NBTTagCompound player) {
        this.players.put(player.getString("Name").toLowerCase(Locale.ROOT), player);
        markDirty();
    }

    FakePlayerEatingSettings getEatingSettings(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        return this.eatingSettings.computeIfAbsent(key, ignored -> {
            NBTTagCompound player = this.players.get(key);
            return FakePlayerEatingSettings.read(player == null ? new NBTTagCompound() : player.getCompoundTag("AutoEat"));
        });
    }

    void saveEatingSettings(String name) {
        NBTTagCompound player = this.players.get(name.toLowerCase(Locale.ROOT));
        if (player != null) {
            player.setCompoundTag("AutoEat", getEatingSettings(name).write());
            markDirty();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.version = tag.getInteger("Version");
        this.players.clear();
        this.eatingSettings.clear();
        NBTTagList list = tag.getTagList("Players");
        for (int index = 0; index < list.tagCount(); index++) {
            NBTTagCompound player = (NBTTagCompound) list.tagAt(index);
            this.players.put(player.getString("Name").toLowerCase(Locale.ROOT), player);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setInteger("Version", this.version);
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound player : this.players.values()) {
            list.appendTag(player.copy());
        }
        tag.setTag("Players", list);
    }
}
