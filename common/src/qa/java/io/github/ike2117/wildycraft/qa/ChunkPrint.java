package io.github.ike2117.wildycraft.qa;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.GZIPOutputStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.ticks.LevelChunkTicks;
import net.minecraft.world.ticks.TickContainerAccess;

/**
 * Hashes of everything that generation leaves in a chunk, in a form that does not depend on numbers which the game gives out when
 * it starts. All blocks and biomes also go to a file, so that qa/chunkgen.py can tell which of them differ.
 */
final class ChunkPrint implements AutoCloseable {
    /** The names of the parts of {@link #of}, in its order. qa/chunkgen.py has the same list. */
    static final List<String> PARTS = List.of("blocks", "biomes", "heightmaps", "block entities", "ticks", "structures", "light");
    private static final int SECTION = 16;
    private static final int QUARTS = 4;
    private static final long PRIME = 0x9E3779B97F4A7C15L;

    private final ServerLevel level;
    private final DataOutputStream dump;
    private final Map<Object, Long> known = new IdentityHashMap<>();

    ChunkPrint(ServerLevel level, Path file) throws IOException {
        this.level = level;
        Files.createDirectories(file.toAbsolutePath().getParent());
        this.dump = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(file))));
    }

    @Override
    public void close() throws IOException {
        dump.close();
    }

    List<String> of(LevelChunk chunk) throws IOException {
        dump.writeInt(chunk.getPos().getMinBlockX() >> 4);
        dump.writeInt(chunk.getPos().getMinBlockZ() >> 4);
        dump.writeInt(chunk.getSections().length);
        List<String> parts = new ArrayList<>();
        for (long part : new long[] {blocks(chunk), biomes(chunk), heightmaps(chunk), blockEntities(chunk), ticks(chunk),
                structures(chunk), light(chunk)}) {
            // Half as many digits are enough for all but the blocks, and keep the baseline small.
            parts.add(String.format("%016x", part).substring(parts.isEmpty() ? 0 : 8));
        }
        return parts;
    }

    private static long mix(long hash, long value) {
        long mixed = (hash ^ value) * PRIME;
        return mixed ^ mixed >>> 32;
    }

    private static long mix(long hash, String text) {
        long mixed = hash;
        for (byte character : text.getBytes(StandardCharsets.UTF_8)) {
            mixed = mix(mixed, character);
        }
        return mix(mixed, text.length());
    }

    private long blocks(LevelChunk chunk) throws IOException {
        List<String> values = new ArrayList<>();
        long hash = 0;
        for (LevelChunkSection section : chunk.getSections()) {
            for (int i = 0; i < SECTION * SECTION * SECTION; i++) {
                BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                hash = mix(hash, known.computeIfAbsent(state, any -> mix(1, state.toString())));
                values.add(state.toString());
            }
        }
        write(values);
        return hash;
    }

    private long biomes(LevelChunk chunk) throws IOException {
        List<String> values = new ArrayList<>();
        long hash = 0;
        for (LevelChunkSection section : chunk.getSections()) {
            for (int i = 0; i < QUARTS * QUARTS * QUARTS; i++) {
                Holder<?> biome = section.getNoiseBiome(i & 3, i >> 4, i >> 2 & 3);
                String name = biome.unwrapKey().map(Object::toString).orElseThrow();
                hash = mix(hash, known.computeIfAbsent(biome.value(), any -> mix(1, name)));
                values.add(name);
            }
        }
        write(values);
        return hash;
    }

    /** All different values, and then the place of each among them. */
    private void write(List<String> values) throws IOException {
        Map<String, Integer> palette = new HashMap<>();
        List<String> names = new ArrayList<>();
        int[] places = new int[values.size()];
        for (int i = 0; i < places.length; i++) {
            Integer place = palette.putIfAbsent(values.get(i), names.size());
            if (place == null) {
                place = names.size();
                names.add(values.get(i));
            }
            places[i] = place;
        }
        dump.writeInt(names.size());
        for (String name : names) {
            dump.writeUTF(name);
        }
        for (int place : places) {
            dump.writeShort(place);
        }
    }

    private static long heightmaps(LevelChunk chunk) {
        Map<String, Long> sorted = new TreeMap<>();
        chunk.getHeightmaps().forEach(entry -> {
            long hash = 0;
            for (long word : entry.getValue().getRawData()) {
                hash = mix(hash, word);
            }
            sorted.put(entry.getKey().name(), hash);
        });
        return mix(0, sorted.toString());
    }

    private long blockEntities(LevelChunk chunk) {
        Map<Long, String> sorted = new TreeMap<>();
        for (BlockPos pos : chunk.getBlockEntitiesPos()) {
            //? if >=1.21 {
            sorted.put(pos.asLong(), String.valueOf(chunk.getBlockEntityNbtForSaving(pos, level.registryAccess())));
            //?} else {
            /*sorted.put(pos.asLong(), String.valueOf(chunk.getBlockEntityNbtForSaving(pos)));
            *///?}
        }
        return mix(sorted.size(), sorted.toString());
    }

    /** Springs that are still to flow, and blocks that are still to be fitted to their neighbours. In no order that matters. */
    private static long ticks(LevelChunk chunk) {
        List<String> all = new ArrayList<>();
        scheduled(chunk.getBlockTicks(), all);
        scheduled(chunk.getFluidTicks(), all);
        for (int i = 0; i < chunk.getPostProcessing().length; i++) {
            if (chunk.getPostProcessing()[i] != null) {
                for (short packed : chunk.getPostProcessing()[i]) {
                    all.add(i + "/" + packed);
                }
            }
        }
        all.sort(null);
        return mix(all.size(), all.toString());
    }

    private static <T> void scheduled(TickContainerAccess<T> container, List<String> all) {
        LevelChunkTicks<T> ticks = (LevelChunkTicks<T>) container;
        ticks.unpack(0);
        ticks.getAll().forEach(tick -> all.add(typeName(tick.type()) + "@" + tick.pos().asLong() + "+"
                + tick.triggerTick() + tick.priority()));
    }

    private static String typeName(Object type) {
        return type instanceof Fluid fluid ? String.valueOf(BuiltInRegistries.FLUID.getKey(fluid)) : type.toString();
    }

    private long structures(LevelChunk chunk) {
        List<String> all = new ArrayList<>();
        chunk.getAllStarts().forEach((structure, start) -> {
            if (start.isValid()) {
                all.add("start " + name(structure) + start.getBoundingBox());
            }
        });
        chunk.getAllReferences().forEach((structure, chunks) -> {
            if (!chunks.isEmpty()) {
                all.add("reference " + name(structure)
                        + chunks.longStream().sorted().boxed().toList());
            }
        });
        all.sort(null);
        return mix(all.size(), all.toString());
    }

    private String name(Structure structure) {
        //? if >=26.1 {
        return String.valueOf(level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure));
        //?} else {
        /*return String.valueOf(level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure));
        *///?}
    }

    private long light(LevelChunk chunk) {
        long hash = 0;
        int x = chunk.getPos().getMinBlockX();
        int z = chunk.getPos().getMinBlockZ();
        for (LightLayer layer : LightLayer.values()) {
            for (int i = 0; i < chunk.getSections().length; i++) {
                SectionPos section = SectionPos.of(new BlockPos(x, SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i)), z));
                hash = mix(hash, light(level.getLightEngine().getLayerListener(layer).getDataLayerData(section)));
            }
        }
        return hash;
    }

    private static long light(DataLayer data) {
        if (data == null) {
            return -1;
        }
        long hash = 0;
        for (int i = 0; i < SECTION * SECTION * SECTION; i++) {
            hash = mix(hash, data.get(i & 15, i >> 8, i >> 4 & 15));
        }
        return hash;
    }
}
