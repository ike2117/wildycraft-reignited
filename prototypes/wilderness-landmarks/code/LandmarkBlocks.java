package io.github.ike2117.wildycraft.neoforge.prototype;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Prototype only: the blocks that sculpt.py lists in landmark_blocks.txt, and the one that moves. All can be broken like stone. */
public final class LandmarkBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.BLOCK_ENTITY_TYPE);
    private static final Map<String, RegistrySupplier<Block>> ALL = new LinkedHashMap<>();
    private static final RegistrySupplier<Block> HEART = BLOCKS.register("landmark_heart", () -> new Heart(properties("landmark_heart", 13)));
    public static final RegistrySupplier<BlockEntityType<HeartEntity>> HEART_ENTITY = ENTITIES.register("landmark_heart",
            () -> new BlockEntityType<>(HeartEntity::new, Set.of(HEART.get())));

    private LandmarkBlocks() {
    }

    public static void register() {
        for (String line : lines()) {
            String[] part = line.split(" ");
            int parts = Integer.parseInt(part[1]);
            int light = Integer.parseInt(part[2]);
            ALL.put(part[0], BLOCKS.register(part[0], () -> part[3].equals("cube") ? new Block(properties(part[0], light))
                    : Sculpted.of(part[3].equals("full") ? properties(part[0], light) : properties(part[0], light).noOcclusion(), parts, part[3])));
        }
        BLOCKS.register();
        ENTITIES.register();
    }

    /** The block of a name with one of its parts. */
    public static BlockState state(String name, int part) {
        BlockState state = ALL.get(name).get().defaultBlockState();
        return state.setValue(((Sculpted) state.getBlock()).part, part);
    }

    private static String[] lines() {
        try {
            return Files.readString(Path.of(System.getenv("WILDERNESS_LANDMARKS_DIR"), "assets", "landmark_blocks.txt")).strip().split("\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static BlockBehaviour.Properties properties(String id, int light) {
        return BlockBehaviour.Properties.of().strength(3, 9).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_TILES)
                .lightLevel(state -> light).setId(ResourceKey.create(Registries.BLOCK, WildycraftMod.id(id)));
    }

    /** One cell of a sculpture. */
    private static final class Sculpted extends Block {
        private static final VoxelShape WHOLE = Block.box(0.5, 0, 0.5, 15.5, 15.5, 15.5);
        private static final VoxelShape SMALL = Block.box(4, 4, 4, 12, 12, 12);
        /** Handed over to the constructor of Block, which asks for the properties before this class has its own. */
        private static IntegerProperty next;
        private final IntegerProperty part;
        private final String kind;

        private Sculpted(BlockBehaviour.Properties properties, String kind) {
            super(properties);
            this.part = next;
            this.kind = kind;
        }

        private static Sculpted of(BlockBehaviour.Properties properties, int parts, String kind) {
            next = IntegerProperty.create("part", 0, Math.max(1, parts - 1));
            return new Sculpted(properties, kind);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(next);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return kind.equals("full") ? Shapes.block() : kind.equals("shard") ? SMALL : WHOLE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return kind.equals("sky") ? Shapes.empty() : getShape(state, level, pos, context);
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return kind.equals("full") ? super.getShadeBrightness(state, level, pos) : 1;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state) {
            return !kind.equals("full");
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getLightEmission(level, pos) == 0) {
                return;
            }
            if (kind.equals("ember") || kind.equals("orchid") || kind.equals("full") || kind.equals("cut")) {
                spark(level, pos, random);
                return;
            }
            motes(level, pos, random, kind.equals("crystal") ? 6 : 1, kind.equals("crystal") ? 1.6 : 0.8);
        }

        /** What rises from the four pillars of the third round, now and then. */
        private void spark(Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(6) == 0) {
                level.addParticle(kind.equals("ember") ? ParticleTypes.SMALL_FLAME : ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(),
                        pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.015, 0);
            }
        }
    }

    private static void motes(Level level, BlockPos pos, RandomSource random, int count, double spread) {
        for (int i = 0; i < count; i++) {
            ParticleOptions kind = random.nextInt(5) == 0 ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL;
            level.addParticle(kind, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 2 * spread, pos.getY() + 0.5 + random.nextDouble() - 0.5,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 2 * spread, 0, 0.02 + 0.03 * random.nextDouble(), 0);
        }
    }

    /** The heart of the orrery. Its crystal and its orbits are drawn by LandmarkHeartRenderer. */
    private static final class Heart extends Block implements EntityBlock {
        private static final IntegerProperty DESIGN = IntegerProperty.create("design", 0, 1);

        private Heart(BlockBehaviour.Properties properties) {
            super(properties.noOcclusion());
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(DESIGN);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new HeartEntity(pos, state);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            motes(level, pos, random, 8, 2.4);
        }
    }

    public static final class HeartEntity extends BlockEntity {
        private HeartEntity(BlockPos pos, BlockState state) {
            super(HEART_ENTITY.get(), pos, state);
        }
    }
}
