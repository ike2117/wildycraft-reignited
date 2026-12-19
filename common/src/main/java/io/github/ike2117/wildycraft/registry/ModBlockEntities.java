package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.block.BoxTrapBlockEntity;
import io.github.ike2117.wildycraft.block.BrazierBlockEntity;
import io.github.ike2117.wildycraft.block.SingleMobSpawnerBlockEntity;
import io.github.ike2117.wildycraft.block.TrophyBlockEntity;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import java.util.function.Supplier;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Block entity types ported from 1.7.10 Wildycraft's tile entities. */
public final class ModBlockEntities {
    // TileEntityBoxTrap, shared by the Box Trap and the Admin Box Trap.
    public static final Supplier<BlockEntityType<BoxTrapBlockEntity>> BOX_TRAP = PlatformServices.INSTANCE
            .registerBlockEntityType("box_trap", BoxTrapBlockEntity::new, ModBlocks.BOX_TRAP, ModBlocks.ADMIN_BOX_TRAP);
    public static final Supplier<BlockEntityType<SingleMobSpawnerBlockEntity>> SINGLE_MOB_SPAWNER = PlatformServices.INSTANCE
            .registerBlockEntityType("single_mob_spawner", SingleMobSpawnerBlockEntity::new, ModBlocks.SINGLE_MOB_SPAWNER);
    public static final Supplier<BlockEntityType<BrazierBlockEntity>> BRAZIER = PlatformServices.INSTANCE
            .registerBlockEntityType("brazier", BrazierBlockEntity::new, ModBlocks.BRAZIER);
    public static final Supplier<BlockEntityType<TrophyBlockEntity>> TROPHY = PlatformServices.INSTANCE
            .registerBlockEntityType("trophy", TrophyBlockEntity::new, ModBlocks.TROPHY);

    private ModBlockEntities() {
    }

    /** Loads this class, which registers its block entity types. */
    public static void register() {
    }
}
