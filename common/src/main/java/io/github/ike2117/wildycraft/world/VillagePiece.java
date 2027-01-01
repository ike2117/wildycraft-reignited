package io.github.ike2117.wildycraft.world;

import com.mojang.datafixers.util.Either;
//? if >=1.21 {
import com.mojang.serialization.MapCodec;
//?} else {
/*import com.mojang.serialization.Codec;
*///?}
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.ike2117.wildycraft.mixin.SinglePoolElementAccessor;
import java.util.List;
//? if >=1.21 {
import java.util.Optional;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
//? if >=26.1 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElementType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
//? if >=1.21 {
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
//?}
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The square, a house or a lane of a village of Gielinor: the game's own kind of piece, which also asks {@link VillagePlan} whether it suits the place where
 * the game is about to put it. If not, the game tries the next one. Invariant (all versions): when the game joins pieces, it asks each for its box at the
 * very place where it would stand, and for its box at the origin otherwise. It leaves out a piece whose box is beyond the village's reach. And it
 * asks a piece that stands for its jigsaw blocks there right before it joins others to it.
 */
final class VillagePiece extends SinglePoolElement {
    //? if >=1.21 {
    private static final MapCodec<VillagePiece> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(templateCodec(), processorsCodec(), projectionCodec(), overrideLiquidSettingsCodec()).apply(instance, VillagePiece::new));
    //?} else {
    /*private static final Codec<VillagePiece> CODEC = RecordCodecBuilder.create(instance -> instance
            .group(templateCodec(), processorsCodec(), projectionCodec()).apply(instance, VillagePiece::new));
    *///?}
    static final StructurePoolElementType<VillagePiece> TYPE = () -> CODEC;
    private static final String STREET = "minecraft:street";

    static {
        // The game fills the table of how jigsaw blocks turn when it is first needed. Before 26.1, that fails if two threads do it together. This is done once, when the mod adds this kind of piece.
        for (Rotation rotation : Rotation.values()) {
            Blocks.JIGSAW.defaultBlockState().rotate(rotation);
        }
    }

    /** A jigsaw block: where it is, which way it looks, and whether a lane goes on there. All others are for houses. */
    record Joint(BlockPos pos, Direction way, boolean isStreet) {
        /** Where the jigsaw block of a piece is that is joined to this one. */
        BlockPos next() {
            return pos.relative(way);
        }

        Joint moved(BlockPos by) {
            return new Joint(pos.offset(by), way, isStreet);
        }
    }

    //? if >=26.1 {
    private VillagePiece(Either<Identifier, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection,
            Optional<LiquidSettings> liquids) {
        super(template, processors, projection, liquids);
    }
    //?} elif >=1.21 {
    /*private VillagePiece(Either<ResourceLocation, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection,
            Optional<LiquidSettings> liquids) {
        super(template, processors, projection, liquids);
    }
    *///?} else {
    /*private VillagePiece(Either<ResourceLocation, StructureTemplate> template, Holder<StructureProcessorList> processors, StructureTemplatePool.Projection projection) {
        super(template, processors, projection);
    }
    *///?}

    @Override
    public BoundingBox getBoundingBox(StructureTemplateManager templates, BlockPos pos, Rotation rotation) {
        BoundingBox box = super.getBoundingBox(templates, pos, rotation);
        VillagePlan plan = VillagePlan.current();
        return plan == null || pos.equals(BlockPos.ZERO) || plan.takes(this, templates, box, pos, rotation) ? box : VillagePlan.beyond(box);
    }

    //? if >=26.1 {
    @Override
    public List<StructureTemplate.JigsawBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos pos, Rotation rotation, RandomSource random) {
        tellPlan(templates, pos, rotation);
        synchronized (template(this, templates)) {
            return super.getShuffledJigsawBlocks(templates, pos, rotation, random);
        }
    }
    //?} else {
    /*@Override
    public List<StructureTemplate.StructureBlockInfo> getShuffledJigsawBlocks(StructureTemplateManager templates, BlockPos pos, Rotation rotation, RandomSource random) {
        tellPlan(templates, pos, rotation);
        synchronized (template(this, templates)) {
            return super.getShuffledJigsawBlocks(templates, pos, rotation, random);
        }
    }
    *///?}

    /** The game asks for these whenever it builds a part of a piece. */
    @Override
    public List<StructureTemplate.StructureBlockInfo> getDataMarkers(StructureTemplateManager templates, BlockPos pos, Rotation rotation, boolean isAbsolute) {
        synchronized (template(this, templates)) {
            return super.getDataMarkers(templates, pos, rotation, isAbsolute);
        }
    }

    /**
     * What a piece is built from. To be locked while its blocks of one kind are asked for: a template keeps what it was asked for, before 1.21 in a plain map. One
     * thread may plan a village while another builds one.
     */
    static StructureTemplate template(SinglePoolElement piece, StructureTemplateManager templates) {
        return ((SinglePoolElementAccessor) piece).wildycraft$getTemplate().map(templates::getOrCreate, own -> own);
    }

    private void tellPlan(StructureTemplateManager templates, BlockPos pos, Rotation rotation) {
        VillagePlan plan = VillagePlan.current();
        if (plan != null && !pos.equals(BlockPos.ZERO)) {
            plan.joinsTo(this, super.getBoundingBox(templates, pos, rotation), pos, rotation);
        }
    }

    boolean isLane() {
        return getProjection() == StructureTemplatePool.Projection.TERRAIN_MATCHING;
    }

    /** All jigsaw blocks that other pieces are joined by, if the piece lay at the origin. */
    List<Joint> joints(StructureTemplateManager templates, Rotation rotation) {
        // No plan is told of a piece at the origin.
        //? if >=26.1 {
        return getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, RandomSource.create(0)).stream()
                .map(jigsaw -> new Joint(jigsaw.info().pos(), JigsawBlock.getFrontFacing(jigsaw.info().state()), STREET.equals(jigsaw.name().toString())))
                .filter(joint -> joint.way().getAxis().isHorizontal()).toList();
        //?} else {
        /*return getShuffledJigsawBlocks(templates, BlockPos.ZERO, rotation, RandomSource.create(0)).stream()
                .filter(jigsaw -> jigsaw.nbt() != null)
                .map(jigsaw -> new Joint(jigsaw.pos(), JigsawBlock.getFrontFacing(jigsaw.state()), STREET.equals(jigsaw.nbt().getString("name"))))
                .filter(joint -> joint.way().getAxis().isHorizontal()).toList();
        *///?}
    }

    @Override
    public StructurePoolElementType<?> getType() {
        return TYPE;
    }
}
