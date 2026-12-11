package carpet.util;

import net.minecraft.World;

public interface SpawnerAccess {

    Class<?> carpet$getSubstituteClassToSpawn(World world, int y, Class<?> type);
}
