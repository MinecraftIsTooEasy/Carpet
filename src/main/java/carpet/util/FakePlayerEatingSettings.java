package carpet.util;

import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;
import net.minecraft.NBTTagList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class FakePlayerEatingSettings {

    public static final int FILTER_LIMIT = 18;

    private boolean enabled;
    private boolean whitelist = true;
    private int revision;
    private final List<FoodFilterEntry> filters = new ArrayList<>();

    public boolean isEnabled() {
        return this.enabled;
    }

    public void toggleEnabled() {
        this.enabled = !this.enabled;
        this.revision++;
    }

    public boolean isWhitelist() {
        return this.whitelist;
    }

    public void toggleWhitelist() {
        this.whitelist = !this.whitelist;
        this.revision++;
    }

    public List<FoodFilterEntry> getFilters() {
        return Collections.unmodifiableList(this.filters);
    }

    public int getRevision() {
        return this.revision;
    }

    public boolean toggleFood(ItemStack stack) {
        FoodFilterEntry entry = FoodFilterEntry.of(stack);
        if (this.filters.remove(entry)) {
            this.revision++;
            return true;
        }
        if (this.filters.size() >= FILTER_LIMIT) {
            return false;
        }
        this.filters.add(entry);
        this.revision++;
        return true;
    }

    public void removeFilter(int index) {
        this.filters.remove(index);
        this.revision++;
    }

    public void clearFilters() {
        if (this.filters.isEmpty()) {
            return;
        }
        this.filters.clear();
        this.revision++;
    }

    boolean allows(ItemStack stack) {
        return this.whitelist == this.filters.contains(FoodFilterEntry.of(stack));
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("Enabled", this.enabled);
        tag.setBoolean("Whitelist", this.whitelist);
        NBTTagList entries = new NBTTagList();
        for (FoodFilterEntry entry : this.filters) {
            entries.appendTag(entry.write());
        }
        tag.setTag("Filters", entries);
        return tag;
    }

    static FakePlayerEatingSettings read(NBTTagCompound tag) {
        FakePlayerEatingSettings settings = new FakePlayerEatingSettings();
        settings.enabled = tag.getBoolean("Enabled");
        if (tag.hasKey("Whitelist")) {
            settings.whitelist = tag.getBoolean("Whitelist");
        }
        NBTTagList entries = tag.getTagList("Filters");
        for (int index = 0; index < entries.tagCount() && settings.filters.size() < FILTER_LIMIT; index++) {
            FoodFilterEntry entry = FoodFilterEntry.read((NBTTagCompound) entries.tagAt(index));
            if (entry != null && !settings.filters.contains(entry)) {
                settings.filters.add(entry);
            }
        }
        return settings;
    }
}
