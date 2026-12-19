package io.github.ike2117.wildycraft.block;

import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Single Mob Spawner ({@code TileEntitySingleMobSpawner} with {@code SingleMobSpawnerBaseLogic}): once a player
 * comes within range, it spawns its creature on itself and turns into air. Nothing spawns on Peaceful. The four presets
 * of the block's {@code preset} property are its 1.7.10 metadata values; an {@code EntityId} in the block entity data
 * overrides them.
 */
public class SingleMobSpawnerBlockEntity extends EncounterBlockEntity {
    /** The 1.7.10 metadata presets: Dagannoth Mother, Tormented Demon, Maxed Player and General Graardor. */
    public static final List<String> PRESETS = List.of("wildycraft:dagannoth_mother", "wildycraft:tormented_demon",
            "wildycraft:maxed_player", "wildycraft:general_graardor");

    private String entityId;
    private int spawnDelay;
    private int minSpawnDelay = 1;
    private int maxSpawnDelay = 1;
    private int spawnCount = 1;
    private int maxNearbyEntities = 10;
    private int requiredPlayerRange = 16;
    private int spawnRange = 8;

    public SingleMobSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SINGLE_MOB_SPAWNER.get(), pos, state);
        int preset = state.hasProperty(SingleMobSpawnerBlock.PRESET) ? state.getValue(SingleMobSpawnerBlock.PRESET) : 0;
        this.entityId = PRESETS.get(Math.min(preset, PRESETS.size() - 1));
    }

    public String entityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
        sync();
    }

    private boolean isActivated(Level level, BlockPos pos) {
        return level.hasNearbyAlivePlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, requiredPlayerRange);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SingleMobSpawnerBlockEntity spawner) {
        if (!spawner.isActivated(level, pos)) {
            return;
        }
        double x = pos.getX() + level.getRandom().nextFloat();
        double y = pos.getY() + level.getRandom().nextFloat();
        double z = pos.getZ() + level.getRandom().nextFloat();
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
        if (spawner.spawnDelay > 0) {
            spawner.spawnDelay--;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SingleMobSpawnerBlockEntity spawner) {
        if (!(level instanceof ServerLevel server) || !spawner.isActivated(level, pos)) {
            return;
        }
        if (spawner.spawnDelay == -1) {
            spawner.resetTimer(level);
        }
        if (spawner.spawnDelay > 0) {
            spawner.spawnDelay--;
            return;
        }
        EntityType<?> type = EncounterData.type(spawner.entityId).orElse(null);
        if (type == null) {
            return;
        }
        boolean spawned = false;
        for (int i = 0; i < spawner.spawnCount; ++i) {
            Entity entity = EncounterData.create(type, level);
            if (entity == null) {
                return;
            }
            AABB area = new AABB(pos).inflate(spawner.spawnRange * 2, 4.0, spawner.spawnRange * 2);
            int nearby = level.getEntitiesOfClass(entity.getClass(), area).size();
            if (nearby >= spawner.maxNearbyEntities) {
                spawner.resetTimer(level);
                return;
            }
            // 1.7.10 placed the creature on the spawner's corner, not its center.
            entity.setPos(pos.getX(), pos.getY(), pos.getZ());
            entity.setYRot(level.getRandom().nextFloat() * 360.0F);
            if (level.getDifficulty() != Difficulty.PEACEFUL) {
                if (entity instanceof Mob mob) {
                    EncounterData.finalizeSpawnerSpawn(server, mob);
                }
                server.addFreshEntity(entity);
                level.levelEvent(2004, pos, 0);
                if (entity instanceof Mob mob) {
                    mob.spawnAnim();
                }
                spawned = true;
            }
        }
        if (spawned) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private void resetTimer(Level level) {
        spawnDelay = maxSpawnDelay <= minSpawnDelay ? minSpawnDelay
                : minSpawnDelay + level.getRandom().nextInt(maxSpawnDelay - minSpawnDelay);
        setChanged();
    }

    @Override
    protected void read(Data data) {
        String id = data.getString("EntityId");
        if (!id.isEmpty()) {
            entityId = id;
        }
        spawnDelay = data.getInt("Delay", 0);
        minSpawnDelay = data.getInt("MinSpawnDelay", minSpawnDelay);
        maxSpawnDelay = data.getInt("MaxSpawnDelay", maxSpawnDelay);
        spawnCount = data.getInt("SpawnCount", spawnCount);
        maxNearbyEntities = data.getInt("MaxNearbyEntities", maxNearbyEntities);
        requiredPlayerRange = data.getInt("RequiredPlayerRange", requiredPlayerRange);
        spawnRange = data.getInt("SpawnRange", spawnRange);
    }

    @Override
    protected void write(Data data) {
        data.putString("EntityId", entityId);
        data.putInt("Delay", spawnDelay);
        data.putInt("MinSpawnDelay", minSpawnDelay);
        data.putInt("MaxSpawnDelay", maxSpawnDelay);
        data.putInt("SpawnCount", spawnCount);
        data.putInt("MaxNearbyEntities", maxNearbyEntities);
        data.putInt("RequiredPlayerRange", requiredPlayerRange);
        data.putInt("SpawnRange", spawnRange);
    }
}
