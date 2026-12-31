package io.github.ike2117.wildycraft.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//? if >=1.21 {
import net.minecraft.resources.ResourceKey;
//?}
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
//? if >=1.21 {
import net.minecraft.world.level.storage.loot.LootTable;
//?}

/**
 * Vanilla's monster room with loot of Gielinor's own, and with a spawner for the mobs of the land it is in. Where no region has any, the
 * mob is the one that vanilla picked.
 */
public final class MonsterRoomFeature extends Feature<MonsterRoomFeature.Config> {
    private static final int MOST_REGIONS = 32;
    private static final int MOST_MOBS = 16;
    /** How far the largest room reaches from its spawner with its walls and without them, and how far up its ceiling is. */
    private static final int WALLS = 4;
    private static final int INSIDE = 3;
    private static final int CEILING = 4;
    //? if >=1.21 {
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, WildycraftMod.id("chests/monster_room"));
    //?}

    /** A mob, and how often it is the one, compared to the others of its region. */
    record Mob(EntityType<?> entity, int weight) {
        private static final Codec<Mob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(Mob::entity),
                Codec.intRange(1, 1000).fieldOf("weight").forGetter(Mob::weight)).apply(instance, Mob::new));
    }

    record Region(HolderSet<Biome> biomes, List<Mob> mobs) {
        private static final Codec<Region> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                RegistryCodecs.homogeneousList(Registries.BIOME).fieldOf("biomes").forGetter(Region::biomes),
                GroveFeature.atMost(MOST_MOBS, Mob.CODEC).fieldOf("mobs").forGetter(Region::mobs)).apply(instance, Region::new));
    }

    record Config(List<Region> regions) implements FeatureConfiguration {
        private static final Codec<Config> CODEC =
                GroveFeature.atMost(MOST_REGIONS, Region.CODEC).fieldOf("regions").xmap(Config::new, Config::regions).codec();
    }

    public MonsterRoomFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
        if (isBelowSand(level, origin)
                || !Feature.MONSTER_ROOM.place(NoneFeatureConfiguration.INSTANCE, level, context.chunkGenerator(), random, origin)) {
            return false;
        }
        if (level.getBlockEntity(origin) instanceof SpawnerBlockEntity spawner) {
            settle(spawner, context.config(), level.getBiome(origin), random);
        }
        fillChests(level, origin, random);
        return true;
    }

    /** Whether the room would have sand for a ceiling, which would hang in the air until something touches it. */
    private static boolean isBelowSand(WorldGenLevel level, BlockPos origin) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -WALLS; dx <= WALLS; dx++) {
            for (int dz = -WALLS; dz <= WALLS; dz++) {
                if (level.getBlockState(pos.setWithOffset(origin, dx, CEILING, dz)).is(BlockTags.SAND)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Gives a spawner one of the mobs of the first region that has the biome. */
    private static void settle(SpawnerBlockEntity spawner, Config config, Holder<Biome> biome, RandomSource random) {
        for (Region region : config.regions()) {
            if (region.biomes().contains(biome)) {
                choose(spawner, region.mobs(), random);
                return;
            }
        }
    }

    private static void choose(SpawnerBlockEntity spawner, List<Mob> mobs, RandomSource random) {
        int sum = 0;
        for (Mob mob : mobs) {
            sum += mob.weight();
        }
        int left = sum == 0 ? 0 : random.nextInt(sum);
        for (Mob mob : mobs) {
            left -= mob.weight();
            if (left < 0) {
                spawner.setEntityId(mob.entity(), random);
                return;
            }
        }
    }

    /** All chests in the room are its own or another such room's, as it keeps away from structures. */
    private static void fillChests(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -INSIDE; dx <= INSIDE; dx++) {
            for (int dz = -INSIDE; dz <= INSIDE; dz++) {
                if (level.getBlockEntity(pos.setWithOffset(origin, dx, 0, dz)) instanceof RandomizableContainerBlockEntity chest) {
                    //? if >=1.21 {
                    chest.setLootTable(LOOT, random.nextLong());
                    //?} else {
                    /*chest.setLootTable(WildycraftMod.id("chests/monster_room"), random.nextLong());
                    *///?}
                }
            }
        }
    }
}
