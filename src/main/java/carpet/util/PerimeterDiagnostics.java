package carpet.util;

import net.minecraft.Block;
import net.minecraft.EntityLiving;
import net.minecraft.EnumCreatureType;
import net.minecraft.SpawnerAnimals;
import net.minecraft.WorldServer;

import java.util.ArrayList;
import java.util.List;

public class PerimeterDiagnostics {

    public static Result count(WorldServer world, int centerX, int centerY, int centerZ, EntityLiving mob) {
        int liquid = 0;
        int ground = 0;
        int specific = 0;
        List<Position> samples = new ArrayList<>();
        EnumCreatureType type = mob == null ? null : SpawnDiagnostics.type(mob.getClass());
        double[] height = new double[1];
        for (int dx = -128; dx <= 128; dx++) {
            for (int dz = -128; dz <= 128; dz++) {
                int horizontal = dx * dx + dz * dz;
                if (horizontal > 128 * 128) continue;
                int x = centerX + dx;
                int z = centerZ + dz;
                for (int y = Math.max(1, centerY - 128); y < Math.min(256, centerY + 129); y++) {
                    int dy = y - centerY;
                    int distance = horizontal + dy * dy;
                    if (distance < 24 * 24 || distance > 128 * 128) continue;
                    boolean water = SpawnerAnimals.canCreatureTypeSpawnAtLocation(EnumCreatureType.aquatic, world, x, y, z, false, height)
                            && !world.isBlockNormalCube(x, y + 1, z);
                    boolean land = !water && SpawnerAnimals.canCreatureTypeSpawnAtLocation(EnumCreatureType.monster, world, x, y, z, false, height)
                            && !world.isBlockNormalCube(x, y + 1, z) && world.getBlock(x, y - 1, z) != Block.bedrock;
                    if (water) liquid++;
                    if (land) ground++;
                    if (type != null && (type == EnumCreatureType.aquatic ? water : type == EnumCreatureType.ambient || land)
                            && SpawnDiagnostics.canSpawn(world, type, mob, x, y, z)) {
                        specific++;
                        if (samples.size() < 10) samples.add(new Position(x, y, z));
                    }
                }
            }
        }
        return new Result(liquid, ground, specific, samples);
    }

    public record Position(int x, int y, int z) {

    }

    public record Result(int liquid, int ground, int specific, List<Position> samples) {

    }
}
