package io.github.ike2117.wildycraft.world;

import io.github.ike2117.wildycraft.WildycraftMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
//? if >=26.1 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?} else {
/*import net.minecraft.world.entity.vehicle.Boat;
*///?}
//? if >=1.21 {
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.storage.loot.LootTable;
//?}

/**
 * What the bridge or the dock beside Lumbridge Castle has besides plain blocks: the castle's cloth, the rods in the barrel, fish and boats. All of these are
 * the game's own, so that a player can take them. Each is placed with the one chunk that it is in, and so never twice.
 */
final class LumbridgeFurnishing {
    //? if >=1.21 {
    private static final ResourceKey<LootTable> RODS = ResourceKey.create(Registries.LOOT_TABLE, WildycraftMod.id("chests/lumbridge_fishing"));
    //?}
    /** Half as wide as a boat. */
    private static final double BOAT = 0.6875;

    private final WorldGenLevel level;
    private final LumbridgeBridgePlan plan;
    private final LumbridgeBridgeLayout layout;
    private final BoundingBox piece;
    private final BoundingBox chunk;

    LumbridgeFurnishing(WorldGenLevel level, LumbridgeBridgePlan plan, LumbridgeBridgeLayout layout, BoundingBox piece, BoundingBox chunk) {
        this.level = level;
        this.plan = plan;
        this.layout = layout;
        this.piece = piece;
        this.chunk = chunk;
    }

    void place(RandomSource random) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Math.max(piece.minX(), chunk.minX()); x <= Math.min(piece.maxX(), chunk.maxX()); x++) {
            for (int z = Math.max(piece.minZ(), chunk.minZ()); z <= Math.min(piece.maxZ(), chunk.maxZ()); z++) {
                for (int y = piece.minY(); y <= piece.maxY(); y++) {
                    cloth(pos.set(x, y, z));
                }
            }
        }
        BlockPos barrel = layout.catchBarrel() == null ? null : plan.at(layout.catchBarrel().getX(), layout.catchBarrel().getY(), layout.catchBarrel().getZ());
        if (barrel != null && isHere(barrel) && level.getBlockEntity(barrel) instanceof BarrelBlockEntity rods) {
            fill(rods, random.nextLong());
        }
        for (LumbridgeBridgeLayout.Fish fish : layout.fish()) {
            lay(fish);
        }
        for (LumbridgeBridgeLayout.Boat boat : layout.boats()) {
            moor(boat);
        }
    }

    private boolean isHere(BlockPos pos) {
        return piece.isInside(pos) && chunk.isInside(pos);
    }

    // ---- What blocks hold ----

    private static void fill(BarrelBlockEntity barrel, long seed) {
        //? if >=1.21 {
        barrel.setLootTable(RODS, seed);
        //?} else {
        /*barrel.setLootTable(WildycraftMod.id("chests/lumbridge_fishing"), seed);
        *///?}
    }

    /** A lozenge with a border, as at the castle: white and gold on blue, and blue on white. */
    private void cloth(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean isBlue = state.is(Blocks.BLUE_BANNER) || state.is(Blocks.BLUE_WALL_BANNER);
        if ((isBlue || state.is(Blocks.WHITE_BANNER)) && level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
            paint(banner, isBlue ? DyeColor.WHITE : DyeColor.BLUE, isBlue ? DyeColor.YELLOW : DyeColor.BLUE);
        }
    }

    private void paint(BannerBlockEntity banner, DyeColor lozenge, DyeColor border) {
        //? if >=1.21 {
        HolderGetter<BannerPattern> patterns = level.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        BannerPatternLayers layers = new BannerPatternLayers.Builder().add(patterns.getOrThrow(BannerPatterns.RHOMBUS_MIDDLE), lozenge)
                .add(patterns.getOrThrow(BannerPatterns.BORDER), border).build();
        banner.applyComponents(DataComponentMap.builder().set(DataComponents.BANNER_PATTERNS, layers).build(), DataComponentPatch.EMPTY);
        //?} else {
        /*CompoundTag tag = new CompoundTag();
        tag.put("Patterns", new net.minecraft.world.level.block.entity.BannerPattern.Builder().addPattern(BannerPatterns.RHOMBUS_MIDDLE, lozenge)
                .addPattern(BannerPatterns.BORDER, border).toListTag());
        banner.load(tag);
        *///?}
    }

    // ---- Entities ----

    private void lay(LumbridgeBridgeLayout.Fish fish) {
        BlockPos pos = plan.at(fish.at().getX(), fish.at().getY(), fish.at().getZ());
        if (!isHere(pos)) {
            return;
        }
        ItemFrame frame = new ItemFrame(level.getLevel(), pos, Direction.UP);
        // Without a sound, as this is not the thread of the world. Loading it sets the item again, so it stays silent until after that.
        frame.setSilent(true);
        frame.setItem(new ItemStack(fish.item()), false);
        // It turns with the castle, a quarter being two eighths.
        turn(frame, Math.floorMod(fish.turn() + 2 * plan.rotation().ordinal(), 8));
        frame.setSilent(false);
        level.addFreshEntity(frame);
    }

    /**
     * Turns what is in a frame as if it were loaded. {@code setRotation} tells the blocks around at once and so waits for their chunks, which wait for the
     * one that is generated here.
     */
    private void turn(ItemFrame frame, int eighths) {
        //? if >=26.1 {
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        frame.saveWithoutId(saved);
        CompoundTag tag = saved.buildResult();
        tag.putByte("ItemRotation", (byte) eighths);
        frame.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        //?} else {
        /*CompoundTag tag = frame.saveWithoutId(new CompoundTag());
        tag.putByte("ItemRotation", (byte) eighths);
        frame.load(tag);
        *///?}
    }

    private void moor(LumbridgeBridgeLayout.Boat wanted) {
        Vec3 at = plan.point(wanted.x(), LumbridgeBridgeLayout.AFLOAT, wanted.z());
        if (!isHere(BlockPos.containing(at)) || !floats(at)) {
            return;
        }
        Boat boat = boat(wanted.wood());
        if (boat == null) {
            WildycraftMod.LOGGER.error("The game makes no boat of {}", wanted.wood());
            return;
        }
        float yaw = Mth.wrapDegrees(wanted.yaw() + 90f * plan.rotation().ordinal());
        boat.setPos(at.x, at.y, at.z);
        boat.setYRot(yaw);
        boat.yRotO = yaw;
        level.addFreshEntity(boat);
    }

    /** Whether there is nothing but water below all of a boat. The river may have a shallow there. */
    private boolean floats(Vec3 at) {
        for (int corner = 0; corner < 4; corner++) {
            BlockPos pos = BlockPos.containing(at.x + ((corner & 1) == 0 ? -BOAT : BOAT), at.y, at.z + ((corner & 2) == 0 ? -BOAT : BOAT));
            if (!level.getFluidState(pos).is(Fluids.WATER) || !level.isEmptyBlock(pos.above())) {
                return false;
            }
        }
        return true;
    }

    //? if >=26.1 {
    private Boat boat(LumbridgeBridgeLayout.Wood wood) {
        EntityType<Boat> type = switch (wood) {
            case OAK -> EntityType.OAK_BOAT;
            case SPRUCE -> EntityType.SPRUCE_BOAT;
            case DARK_OAK -> EntityType.DARK_OAK_BOAT;
        };
        return type.create(level.getLevel(), EntitySpawnReason.STRUCTURE);
    }
    //?} else {
    /*private Boat boat(LumbridgeBridgeLayout.Wood wood) {
        Boat boat = new Boat(level.getLevel(), 0, 0, 0);
        boat.setVariant(switch (wood) {
            case OAK -> Boat.Type.OAK;
            case SPRUCE -> Boat.Type.SPRUCE;
            case DARK_OAK -> Boat.Type.DARK_OAK;
        });
        return boat;
    }
    *///?}
}
