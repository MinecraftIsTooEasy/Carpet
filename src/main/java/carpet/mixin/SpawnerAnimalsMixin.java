package carpet.mixin;

import carpet.util.SpawnReporter;
import carpet.util.SpawnControl;
import carpet.util.SpawnerAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.Entity;
import net.minecraft.EntityLiving;
import net.minecraft.EntityLivingData;
import net.minecraft.EnumCreatureType;
import net.minecraft.SpawnerAnimals;
import net.minecraft.WorldServer;
import net.minecraft.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnerAnimals.class)
public abstract class SpawnerAnimalsMixin implements SpawnerAccess {

    @Override
    @Invoker("getSubstituteClassToSpawn")
    public abstract Class<?> carpet$getSubstituteClassToSpawn(World world, int y, Class<?> type);

    @Unique private EnumCreatureType carpet$spawnType;
    @Unique private boolean carpet$deep;
    @Unique private int carpet$population;

    @Inject(method = "trySpawningHostileMobs", at = @At("HEAD"))
    private void startHostileRound(WorldServer world, boolean deep, CallbackInfoReturnable<Integer> cir) {
        this.carpet$spawnType = EnumCreatureType.monster;
        this.carpet$deep = deep;
        this.carpet$population = -1;
    }

    @Inject(method = "trySpawningPeacefulMobs", at = @At("HEAD"))
    private void startPeacefulRound(WorldServer world, EnumCreatureType type, CallbackInfoReturnable<Integer> cir) {
        this.carpet$spawnType = type;
        this.carpet$deep = false;
        this.carpet$population = -1;
    }

    @WrapOperation(method = "trySpawningHostileMobs", at = @At(value = "INVOKE", target = "Lnet/minecraft/WorldServer;countMobs(ZZ)I"))
    private int captureMonsterCount(WorldServer world, boolean below, boolean surface, Operation<Integer> original, @Local(name = "creature_limit") int limit) {
        int count = original.call(world, below, surface);
        SpawnReporter.recordCap(world, EnumCreatureType.monster, this.carpet$deep, limit);
        if (this.carpet$population < 0) {
            this.carpet$population = count;
        }
        return SpawnControl.isMocking() ? -1 : count;
    }

    @WrapOperation(method = "trySpawningPeacefulMobs", at = @At(value = "INVOKE", target = "Lnet/minecraft/WorldServer;countEntities(Ljava/lang/Class;)I"))
    private int capturePeacefulCount(WorldServer world, Class<?> type, Operation<Integer> original, @Local(name = "creature_limit") int limit) {
        int count = original.call(world, type);
        this.carpet$population = count;
        SpawnReporter.recordCap(world, this.carpet$spawnType, false, limit);
        return SpawnControl.isMocking() ? -1 : count;
    }

    @Inject(method = "trySpawningHostileMobs", at = @At("RETURN"))
    private void finishHostileRound(WorldServer world, boolean deep, CallbackInfoReturnable<Integer> cir) {
        SpawnReporter.round(world, EnumCreatureType.monster, deep, this.carpet$population, cir.getReturnValueI());
    }

    @Inject(method = "trySpawningPeacefulMobs", at = @At("RETURN"))
    private void finishPeacefulRound(WorldServer world, EnumCreatureType type, CallbackInfoReturnable<Integer> cir) {
        SpawnReporter.round(world, type, false, this.carpet$population, cir.getReturnValueI());
    }

    @WrapOperation(method = {"trySpawningHostileMobs", "trySpawningPeacefulMobs"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/WorldServer;spawnEntityInWorld(Lnet/minecraft/Entity;)Z"))
    private boolean recordNaturalSpawn(WorldServer world, Entity entity, Operation<Boolean> original) {
        boolean spawned = SpawnControl.isMocking() || original.call(world, entity);
        if (spawned) {
            SpawnReporter.spawned(world, this.carpet$spawnType, this.carpet$deep, entity);
        }
        return spawned;
    }

    @WrapOperation(method = {"trySpawningHostileMobs", "trySpawningPeacefulMobs"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/EnumCreatureType;getMaxNumberOfCreature()I"))
    private int scaleMobCap(EnumCreatureType type, Operation<Integer> original) {
        return SpawnControl.scaleCap(original.call(type));
    }

    @WrapOperation(method = {"trySpawningHostileMobs", "trySpawningPeacefulMobs"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/EntityLiving;onSpawnWithEgg(Lnet/minecraft/EntityLivingData;)Lnet/minecraft/EntityLivingData;"))
    private EntityLivingData initializeNaturalSpawn(EntityLiving entity, EntityLivingData data, Operation<EntityLivingData> original) {
        return SpawnControl.isMocking() ? data : original.call(entity, data);
    }

    @WrapOperation(method = "performRandomLivingEntitySpawning", at = @At(value = "INVOKE", target = "Lnet/minecraft/SpawnerAnimals;trySpawningHostileMobs(Lnet/minecraft/WorldServer;Z)I"))
    private int repeatHostileRounds(SpawnerAnimals spawner, WorldServer world, boolean deep, Operation<Integer> original) {
        int total = 0;
        for (int round = 0; round < SpawnControl.rounds(EnumCreatureType.monster); round++) {
            total += original.call(spawner, world, deep);
        }
        return total;
    }

    @WrapOperation(method = "performRandomLivingEntitySpawning", at = @At(value = "INVOKE", target = "Lnet/minecraft/SpawnerAnimals;trySpawningPeacefulMobs(Lnet/minecraft/WorldServer;Lnet/minecraft/EnumCreatureType;)I"))
    private int repeatPeacefulRounds(SpawnerAnimals spawner, WorldServer world, EnumCreatureType type, Operation<Integer> original) {
        int total = 0;
        for (int round = 0; round < SpawnControl.rounds(type); round++) {
            total += original.call(spawner, world, type);
        }
        return total;
    }
}
