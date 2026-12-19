package io.github.ike2117.wildycraft.world.structure;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * One of the Mithion schematic dumps of 1.7.10 Wildycraft (DarkWizardsTower, bkf3, Pyramid, ...), converted to the
 * compact {@code /wildycraft/structures/<name>.wstruct} resource: the final block of every {@code setBlock} position
 * (air included, so interiors are carved), the spawners with their NBT and the chests with their loot.
 */
public final class WildySchematic {
    private static final int MAGIC = 0x57535452;
    private static final Map<String, WildySchematic> CACHE = new ConcurrentHashMap<>();

    /** A mob spawner. A value of -1 keeps the vanilla default, as upstream's plain {@code setEntityName}. */
    public record Spawner(int dx, int dy, int dz, String entityId, int delay, int minDelay, int maxDelay, int spawnCount,
                          int maxNearby, int playerRange) {
    }

    /** A chest filled by {@link StructureLoot#fill} with one of the upstream loot kinds. */
    public record Chest(int dx, int dy, int dz, int loot) {
    }

    public final String name;
    public final int minX, maxX, minY, maxY, minZ, maxZ;
    private final String[] paletteNames;
    private final int[] paletteMeta;
    private final short[] blocks;
    public final List<Spawner> spawners;
    public final List<Chest> chests;
    private volatile BlockState[] states;

    private WildySchematic(String name, DataInputStream in) throws IOException {
        this.name = name;
        if (in.readInt() != MAGIC || in.readShort() != 1) throw new IOException("not a version 1 wstruct: " + name);
        minX = in.readShort();
        maxX = in.readShort();
        minY = in.readShort();
        maxY = in.readShort();
        minZ = in.readShort();
        maxZ = in.readShort();
        int palette = in.readShort();
        paletteNames = new String[palette];
        paletteMeta = new int[palette];
        for (int i = 0; i < palette; i++) {
            paletteNames[i] = in.readUTF();
            paletteMeta[i] = in.readShort();
        }
        int count = in.readInt();
        blocks = new short[count * 4];
        for (int i = 0; i < blocks.length; i++) blocks[i] = in.readShort();
        Spawner[] spawnerList = new Spawner[in.readShort()];
        for (int i = 0; i < spawnerList.length; i++) {
            spawnerList[i] = new Spawner(in.readShort(), in.readShort(), in.readShort(), in.readUTF(), in.readShort(),
                    in.readShort(), in.readShort(), in.readShort(), in.readShort(), in.readShort());
        }
        Chest[] chestList = new Chest[in.readShort()];
        for (int i = 0; i < chestList.length; i++) {
            chestList[i] = new Chest(in.readShort(), in.readShort(), in.readShort(), in.readByte());
        }
        spawners = List.of(spawnerList);
        chests = List.of(chestList);
    }

    /** Loads (once) {@code /wildycraft/structures/<name>.wstruct} from the mod jar. */
    public static WildySchematic get(String name) {
        return CACHE.computeIfAbsent(name, WildySchematic::load);
    }

    private static WildySchematic load(String name) {
        String path = "/wildycraft/structures/" + name + ".wstruct";
        try (InputStream raw = WildySchematic.class.getResourceAsStream(path)) {
            if (raw == null) throw new IOException("missing resource " + path);
            try (var in = new DataInputStream(new GZIPInputStream(raw))) {
                return new WildySchematic(name, in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public int blockCount() {
        return blocks.length / 4;
    }

    public int paletteSize() {
        return paletteNames.length;
    }

    public int dx(int i) {
        return blocks[i * 4];
    }

    public int dy(int i) {
        return blocks[i * 4 + 1];
    }

    public int dz(int i) {
        return blocks[i * 4 + 2];
    }

    /** The resolved state of block {@code i}, with neighboring chests joined into double chests as in 1.7.10. */
    public BlockState state(int i) {
        BlockState[] resolved = states;
        if (resolved == null) {
            synchronized (this) {
                if (states == null) states = resolve();
                resolved = states;
            }
        }
        return resolved[i];
    }

    private BlockState[] resolve() {
        BlockState[] palette = new BlockState[paletteNames.length];
        for (int i = 0; i < palette.length; i++) palette[i] = LegacyBlockPalette.resolve(paletteNames[i], paletteMeta[i]);
        int count = blockCount();
        BlockState[] resolved = new BlockState[count];
        Map<Long, Integer> chests = new HashMap<>();
        for (int i = 0; i < count; i++) {
            resolved[i] = palette[blocks[i * 4 + 3]];
            if (resolved[i].getBlock() instanceof ChestBlock) chests.put(new BlockPos(dx(i), dy(i), dz(i)).asLong(), i);
        }
        for (var entry : chests.entrySet()) {
            int i = entry.getValue();
            if (resolved[i].getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) continue;
            Direction facing = resolved[i].getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos pos = BlockPos.of(entry.getKey());
            Integer other = chests.get(pos.relative(facing.getClockWise()).asLong());
            if (other != null && resolved[other].getBlock() == resolved[i].getBlock()
                    && resolved[other].getValue(BlockStateProperties.HORIZONTAL_FACING) == facing
                    && resolved[other].getValue(BlockStateProperties.CHEST_TYPE) == ChestType.SINGLE) {
                resolved[i] = resolved[i].setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT);
                resolved[other] = resolved[other].setValue(BlockStateProperties.CHEST_TYPE, ChestType.RIGHT);
            }
        }
        return resolved;
    }
}
