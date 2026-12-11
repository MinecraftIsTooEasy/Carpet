package carpet.util;

import net.minecraft.Block;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EntityAIWander;
import net.minecraft.EntityPigZombie;
import net.minecraft.EnumSkyBlock;
import net.minecraft.Material;
import net.minecraft.RandomPositionGenerator;
import net.minecraft.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BlockInfo {

    public static List<ChatMessageComponent> describe(World world, int x, int y, int z) {
        List<ChatMessageComponent> lines = new ArrayList<>();
        int id = world.getBlockId(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        Block block = Block.blocksList[id];
        ChatMessageComponent name = ChatMessageComponent.createFromTranslationKey(block == null ? "commands.carpet.info.air" : block.getUnlocalizedName() + ".name");
        add(lines, "commands.carpet.info.header", name, x, y, z, id, metadata);
        Material material = world.getBlockMaterial(x, y, z);
        add(lines, "commands.carpet.info.material", String.format(Locale.ROOT, "#%06X", material.map_color.colorValue),
                flag(world.isBlockStandardFormOpaqueCube(x, y, z)), flag(material.canBurnAsFuelSource()));
        if (block != null) {
            add(lines, "commands.carpet.info.sound_resistance", block.stepSound.stepSoundName, number(block.getExplosionResistance(null)));
            add(lines, "commands.carpet.info.properties", number(block.getBlockHardness(metadata)), number(block.slipperiness));
            add(lines, "commands.carpet.info.shape", flag(block.isStandardFormCube(metadata)), flag(block.isSolid(metadata)), flag(block.isLiquid()));
            add(lines, "commands.carpet.info.obstruction", flag(block.isSolidOpaqueStandardFormCube(world, x, y, z)), flag(material.isSolid()));
        }
        lines.add(ChatMessageComponent.createFromText(""));
        add(lines, "commands.carpet.info.light", world.getSkyBlockTypeBrightness(EnumSkyBlock.Sky, x, y, z),
                world.getSkyBlockTypeBrightness(EnumSkyBlock.Block, x, y, z), Block.lightValue[id], Block.lightOpacity[id]);
        add(lines, "commands.carpet.info.light_above", world.getSkyBlockTypeBrightness(EnumSkyBlock.Sky, x, y + 1, z),
                world.getSkyBlockTypeBrightness(EnumSkyBlock.Block, x, y + 1, z), number(world.getLightBrightness(x, y, z)), number(world.getLightBrightness(x, y + 1, z)));
        lines.add(ChatMessageComponent.createFromText(""));
        if (block != null) {
            add(lines, "commands.carpet.info.behavior", flag(block.getTickRandomly()), flag(block.canProvidePower()));
        }
        add(lines, "commands.carpet.info.power", world.getBlockPowerInput(x, y, z), world.getStrongestIndirectPower(x, y, z));
        lines.add(ChatMessageComponent.createFromText(""));
        EntityPigZombie creature = new EntityPigZombie(world);
        creature.setLocationAndAngles(x + 0.5, y + 1, z + 0.5, 0, 0);
        SpawnDiagnostics.withoutSpawns(() -> creature.onSpawnWithEgg(null));
        EntityAIWander wander = new EntityAIWander(creature, 0.8D);
        int successes = 0;
        for (int attempt = 0; attempt < 1000; attempt++) {
            if (RandomPositionGenerator.findRandomTarget(creature, 10, 7) != null) successes++;
        }
        long ticks = 0;
        for (int attempt = 0; attempt < 1000; attempt++) {
            int tries;
            for (tries = 1; tries < 36000; tries++) {
                if (wander.shouldExecute()) break;
            }
            ticks += 3L * tries;
        }
        long seconds = ticks / 1000 / 20;
        add(lines, "commands.carpet.info.wander", number(successes / 10.0), seconds > 5000 ? "\u221e" : Long.toString(seconds));
        return lines;
    }

    private static String number(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static ChatMessageComponent flag(boolean value) {
        return ChatMessageComponent.createFromTranslationKey(value ? "commands.carpet.info.yes" : "commands.carpet.info.no");
    }

    private static void add(List<ChatMessageComponent> lines, String key, Object... args) {
        lines.add(ChatMessageComponent.createFromTranslationWithSubstitutions(key, args));
    }
}
