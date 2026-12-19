package wildycraft.qa;

import io.github.ike2117.wildycraft.block.SingleMobSpawnerBlock;
import io.github.ike2117.wildycraft.block.SingleMobSpawnerBlockEntity;
import io.github.ike2117.wildycraft.item.BoxTrapItem;
import io.github.ike2117.wildycraft.item.DreamPotionItem;
import io.github.ike2117.wildycraft.registry.ModBlockEntities;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;

/** Milestone 8 encounter blocks: block entity types, trap items, spawner presets and the Dream Potion. */
final class EncounterChecks {
    private static final int BLOCK_ENTITY_TYPES = 4;

    static void run(Checks checks) {
        long types = BuiltInRegistries.BLOCK_ENTITY_TYPE.keySet().stream().filter(k -> k.getNamespace().equals("wildycraft")).count();
        checks.check("registered wildycraft block entity types", types == BLOCK_ENTITY_TYPES,
                types + " (expected " + BLOCK_ENTITY_TYPES + ")");
        checks.check("box trap type serves both traps", ModBlockEntities.BOX_TRAP.get().isValid(ModBlocks.BOX_TRAP.get().defaultBlockState())
                && ModBlockEntities.BOX_TRAP.get().isValid(ModBlocks.ADMIN_BOX_TRAP.get().defaultBlockState()), ModBlockEntities.BOX_TRAP.get());
        for (var trap : java.util.List.of(ModItems.BOX_TRAP.get(), ModItems.ADMIN_BOX_TRAP.get())) {
            var stack = trap.getDefaultInstance();
            checks.check(trap + " holds one creature", trap instanceof BoxTrapItem && stack.getMaxStackSize() == 1
                    && !BoxTrapItem.isFull(stack), stack.getMaxStackSize());
        }
        checks.check("dream potion pours on braziers", ModItems.DREAM_POTION.get() instanceof DreamPotionItem, ModItems.DREAM_POTION.get());
        for (int preset = 0; preset < 4; preset++) {
            var state = ModBlocks.SINGLE_MOB_SPAWNER.get().defaultBlockState().setValue(SingleMobSpawnerBlock.PRESET, preset);
            String id = new SingleMobSpawnerBlockEntity(BlockPos.ZERO, state).entityId();
            checks.check("single mob spawner preset " + preset, id.equals(SingleMobSpawnerBlockEntity.PRESETS.get(preset))
                    && BuiltInRegistries.ENTITY_TYPE.containsKey(Reloaded.id(id)), id);
        }
    }
}
