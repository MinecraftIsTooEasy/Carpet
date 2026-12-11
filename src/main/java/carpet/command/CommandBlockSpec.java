package carpet.command;

import moddedmite.rustedironcore.internal.chat.NbtPathEvaluator;
import net.minecraft.Block;
import net.minecraft.NBTBase;
import net.minecraft.NBTTagCompound;
import net.minecraft.TileEntity;
import net.minecraft.World;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

public record CommandBlockSpec(int id, int metadata, NBTTagCompound tag, Predicate<NBTBase> nbtFilter) {

    private static final Map<String, Integer> names = new LinkedHashMap<>();

    public static CommandBlockSpec parse(String input, boolean filter) {
        int compound = input.indexOf('{');
        String state = compound < 0 ? input : input.substring(0, compound);
        String snbt = compound < 0 ? null : input.substring(compound);
        int metadata = filter ? -1 : 0;
        if (state.startsWith("minecraft:")) state = state.substring(10);
        int colon = state.lastIndexOf(':');
        if (colon >= 0) {
            String data = state.substring(colon + 1);
            metadata = filter && data.equals("*") ? -1 : Integer.parseInt(data);
            state = state.substring(0, colon);
            if (metadata < (filter ? -1 : 0) || metadata > 15) throw new IllegalArgumentException("Metadata must be 0-15");
        }
        initializeNames();
        Integer id = names.get(state.toLowerCase(Locale.ROOT));
        if (id == null) {
            try {
                id = Integer.parseInt(state);
            } catch (NumberFormatException error) {
                throw new IllegalArgumentException("Unknown block " + state);
            }
        }
        if (id < 0 || id >= Block.blocksList.length || id != 0 && Block.blocksList[id] == null) throw new IllegalArgumentException("Unknown block " + state);
        if (!filter && snbt != null && (id == 0 || !Block.blocksList[id].hasTileEntity())) throw new IllegalArgumentException("Block has no block entity");
        return new CommandBlockSpec(id, metadata, snbt == null ? null : NbtPathEvaluator.parseCompound(snbt),
                filter && snbt != null ? NbtPathEvaluator.predicate(snbt) : null);
    }

    private static void initializeNames() {
        if (!names.isEmpty()) return;
        names.put("air", 0);
        for (Field field : Block.class.getFields()) {
            if (!Modifier.isStatic(field.getModifiers()) || !Block.class.isAssignableFrom(field.getType())) continue;
            try {
                Block block = (Block) field.get(null);
                if (block != null) names.put(field.getName().toLowerCase(Locale.ROOT), block.blockID);
            } catch (IllegalAccessException error) {
                throw new IllegalStateException(error);
            }
        }
        for (Block block : Block.blocksList) {
            if (block == null) continue;
            names.putIfAbsent(block.getUnlocalizedName().replaceFirst("^tile\\.", "").toLowerCase(Locale.ROOT), block.blockID);
        }
    }

    public static List<String> names() {
        initializeNames();
        return names.keySet().stream().sorted().toList();
    }

    public boolean matches(World world, int x, int y, int z) {
        if (world.getBlockId(x, y, z) != this.id || this.metadata >= 0 && world.getBlockMetadata(x, y, z) != this.metadata) return false;
        if (this.nbtFilter == null) return true;
        TileEntity tile = world.getBlockTileEntity(x, y, z);
        if (tile == null) return false;
        NBTTagCompound current = new NBTTagCompound();
        tile.writeToNBT(current);
        return this.nbtFilter.test(current);
    }

    public boolean applyTag(TileEntity tile, int x, int y, int z) {
        if (this.tag == null || tile == null) return false;
        NBTTagCompound merged = new NBTTagCompound();
        tile.writeToNBT(merged);
        NBTTagCompound original = (NBTTagCompound) merged.copy();
        for (Object object : this.tag.getTags()) {
            NBTBase child = (NBTBase) object;
            if (!child.getName().equals("id")) merged.setTag(child.getName(), child.copy());
        }
        merged.setInteger("x", x);
        merged.setInteger("y", y);
        merged.setInteger("z", z);
        if (merged.equals(original)) return false;
        tile.readFromNBT(merged);
        tile.onInventoryChanged();
        return true;
    }

    public static List<String> tokens(String input) {
        List<String> tokens = new ArrayList<>();
        int start = 0;
        while (start < input.length()) {
            while (start < input.length() && Character.isWhitespace(input.charAt(start))) start++;
            if (start == input.length()) break;
            int end = tokenEnd(input, start);
            tokens.add(input.substring(start, end));
            start = end;
        }
        return tokens;
    }

    public static int tokenEnd(String input, int start) {
        int depth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int index = start; index < input.length(); index++) {
            char value = input.charAt(index);
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (value == '\\') escaped = true;
                else if (value == quote) quote = 0;
            } else if (value == '"' || value == '\'') quote = value;
            else if (value == '{' || value == '[') depth++;
            else if (value == '}' || value == ']') depth--;
            else if (Character.isWhitespace(value) && depth == 0) return index;
            if (depth < 0) throw new IllegalArgumentException("Unbalanced block data");
        }
        if (depth != 0 || quote != 0) throw new IllegalArgumentException("Unclosed block data");
        return input.length();
    }
}
