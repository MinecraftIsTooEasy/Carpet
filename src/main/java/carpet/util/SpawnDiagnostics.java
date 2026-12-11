package carpet.util;

import carpet.mixin.WeightedRandomItemMixin;
import moddedmite.rustedironcore.api.chat.ChatComponents;
import moddedmite.rustedironcore.api.chat.TextComponent;
import net.minecraft.EntityList;
import net.minecraft.EntityListEntry;
import net.minecraft.EntityLiving;
import net.minecraft.EnumCreatureType;
import net.minecraft.ICommandSender;
import net.minecraft.SpawnListEntry;
import net.minecraft.SpawnerAnimals;
import net.minecraft.World;
import net.minecraft.WorldServer;

import java.util.ArrayList;
import java.util.List;

import static carpet.util.CommandMessages.decimal;
import static carpet.util.CommandMessages.send;
import static net.minecraft.ChatMessageComponent.createFromTranslationKey;

public class SpawnDiagnostics {

    private static final ThreadLocal<SpawnListEntry> candidate = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> probing = ThreadLocal.withInitial(() -> false);

    public static SpawnListEntry candidate() {
        return candidate.get();
    }

    public static boolean isProbing() {
        return probing.get();
    }

    public static void withoutSpawns(Runnable operation) {
        boolean previous = probing.get();
        probing.set(true);
        try {
            operation.run();
        } finally {
            probing.set(previous);
        }
    }

    public static List<SpawnListEntry> entries(WorldServer world, EnumCreatureType type, int x, int y, int z) {
        List<?> nativeEntries = world.getChunkProvider().getPossibleCreatures(type, x, y, z);
        if (nativeEntries == null) return List.of();
        return nativeEntries.stream().map(entry -> (SpawnListEntry) entry).toList();
    }

    public static Class<?> select(WorldServer world, EnumCreatureType type, SpawnListEntry entry, int x, int y, int z) {
        SpawnListEntry previous = candidate.get();
        candidate.set(entry);
        try {
            Class<?> selected = world.getSuitableCreature(type, x, y, z);
            return selected == null ? null : ((SpawnerAccess) (Object) world.getAnimalSpawner()).carpet$getSubstituteClassToSpawn(world, y, selected);
        } finally {
            if (previous == null) candidate.remove();
            else candidate.set(previous);
        }
    }

    public static EntityLiving create(Class<?> type, World world) {
        try {
            return (EntityLiving) type.getConstructor(World.class).newInstance(world);
        } catch (ReflectiveOperationException error) {
            throw new IllegalArgumentException("Cannot create diagnostic mob " + type.getName(), error);
        }
    }

    public static EnumCreatureType type(Class<?> entityClass) {
        for (EnumCreatureType type : EnumCreatureType.values()) {
            Class<?> creatureClass = type.getCreatureClass();
            if (creatureClass.isAssignableFrom(entityClass)) return type;
        }
        return null;
    }

    public static List<String> mobNames() {
        List<String> names = new ArrayList<>();
        for (Object object : EntityList.entries) {
            EntityListEntry entry = (EntityListEntry) object;
            if (EntityLiving.class.isAssignableFrom(entry._class)) names.add(entry.name);
        }
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static boolean canSpawn(WorldServer world, EnumCreatureType type, EntityLiving mob, int x, int y, int z) {
        double[] height = new double[1];
        if (!SpawnerAnimals.canCreatureTypeSpawnAtLocation(type, world, x, y, z, false, height)) return false;
        boolean available = false;
        for (SpawnListEntry entry : entries(world, type, x, y, z)) {
            if (select(world, type, entry, x, y, z) == mob.getClass()) {
                available = true;
                break;
            }
        }
        if (!available) return false;
        mob.setLocationAndAngles(x + 0.5, height[0], z + 0.5, 0, 0);
        return mob.getCanSpawnHere(true);
    }

    public static void report(ICommandSender sender, WorldServer world, int x, int y, int z) {
        world.getChunkFromBlockCoords(x, z);
        CommandMessages.separator(sender);
        send(sender, "commands.carpet.spawn.list_header", x, y, z, world.getChunkFromBlockCoords(x, z).getTopFilledSegment() + 16);
        boolean previous = probing.get();
        probing.set(true);
        try {
            for (EnumCreatureType type : EnumCreatureType.values()) {
                for (SpawnListEntry entry : entries(world, type, x, y, z)) {
                    EntityLiving mob = create(entry.entityClass, world);
                    double[] height = new double[1];
                    boolean location = SpawnerAnimals.canCreatureTypeSpawnAtLocation(type, world, x, y, z, false, height);
                    int successes = 0;
                    boolean fits = location;
                    if (location) {
                        for (int attempt = 0; attempt < 50; attempt++) {
                            mob.setLocationAndAngles(x + 0.5, height[0], z + 0.5, world.rand.nextFloat() * 360, 0);
                            fits &= world.getCollidingBoundingBoxes(mob, mob.boundingBox).isEmpty() && world.checkNoEntityCollision(mob.boundingBox);
                            for (int sample = 0; sample < 20; sample++) {
                                Class<?> selected = select(world, type, entry, x, y, z);
                                if (selected == null) continue;
                                EntityLiving checked = selected == mob.getClass() ? mob : create(selected, world);
                                checked.setLocationAndAngles(x + 0.5, height[0], z + 0.5, mob.rotationYaw, 0);
                                if (checked.getCanSpawnHere(true)) successes++;
                            }
                            mob.onSpawnWithEgg(null);
                            fits &= world.getCollidingBoundingBoxes(mob, mob.boundingBox).isEmpty() && world.checkNoEntityCollision(mob.boundingBox);
                            mob = create(entry.entityClass, world);
                        }
                    }
                    String name = EntityList.getEntityString(mob);
                    send(sender, "commands.carpet.spawn.list_entry", createFromTranslationKey("carpet.spawn_group." + type.name()),
                            ChatComponents.create(TextComponent.translatable("entity." + name + ".name", name, List.of())), ((WeightedRandomItemMixin) entry).carpet$getWeight(),
                            entry.minGroupCount, entry.maxGroupCount, createFromTranslationKey(location ? "carpet.value.true" : "carpet.value.false"),
                            createFromTranslationKey(fits ? "carpet.value.true" : "carpet.value.false"), decimal(successes / 10.0), mob.getMaxSpawnedInChunk());
                }
            }
        } finally {
            probing.set(previous);
        }
    }
}
