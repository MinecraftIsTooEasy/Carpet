package carpet.util;

import net.minecraft.Item;
import net.minecraft.ItemStack;
import net.minecraft.NBTTagCompound;

/** Item type and subtype only; never a real stack or a client-supplied NBT predicate. */
public record FoodFilterEntry(int itemId, int metadata) {

    static FoodFilterEntry of(ItemStack stack) {
        return new FoodFilterEntry(stack.itemID, stack.getItemSubtype());
    }

    public ItemStack icon() {
        return this.itemId > 0 && this.itemId < Item.itemsList.length && Item.itemsList[this.itemId] != null
                ? new ItemStack(this.itemId, 1, this.metadata) : new ItemStack(Item.paper);
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("Item", this.itemId);
        tag.setInteger("Meta", this.metadata);
        return tag;
    }

    static FoodFilterEntry read(NBTTagCompound tag) {
        int item = tag.getInteger("Item");
        int metadata = tag.getInteger("Meta");
        return item > 0 && item < Item.itemsList.length && metadata >= 0 && metadata <= 32767
                ? new FoodFilterEntry(item, metadata) : null;
    }
}
