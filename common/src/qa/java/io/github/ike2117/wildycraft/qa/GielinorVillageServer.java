package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerProgression;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
//? if >=26.1 {
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerDataHolder;
//?} else {
/*import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerDataHolder;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/** A village as the game builds it: its houses, its people, its chests and its church, sanctuary, shrine or chapel. */
final class GielinorVillageServer {
    /** This world has villages with a church and with a sanctuary, with the mod Waystones and without it, which draws other houses. The closest of those to the middle is taken. */
    static final long WORLD = 3;
    /** This one has an abandoned village with a sanctuary some 2,200 blocks from the middle. They are rare: 8 of the worlds 0 to 299 have one within 3,600. */
    static final long LOST_WORLD = 105;
    /** The same for an abandoned village with a shrine. */
    static final long LOST_NORTHERN_WORLD = 135;
    /** From the middle to its farthest house. */
    private static final int REACH = 100;
    private static final double LIT = 3.5;
    /** What villagers that appear in a village of Morytania carry: see tools/gielinor/morytania_village.py. */
    static final String BORN_THERE = "wildycraft:morytania_villager";

    private GielinorVillageServer() {
    }

    static void misthalin(QaServerContext q) {
        stands(q, VillageKind.MISTHALIN);
    }

    static void kharidian(QaServerContext q) {
        stands(q, VillageKind.KHARIDIAN);
    }

    static void fremennik(QaServerContext q) {
        stands(q, VillageKind.FREMENNIK);
    }

    static void morytania(QaServerContext q) {
        stands(q, VillageKind.MORYTANIA);
    }

    static void kharidianAbandoned(QaServerContext q) {
        abandoned(q, VillageKind.KHARIDIAN);
    }

    static void fremennikAbandoned(QaServerContext q) {
        abandoned(q, VillageKind.FREMENNIK);
    }

    private static void stands(QaServerContext q, VillageKind kind) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        GielinorVillage village = q.server(() -> GielinorVillage.closest(level, kind, found -> found.shrine().isPresent() && !found.isAbandoned()));
        q.note("the village is at " + village.spot());
        q.server(() -> isFound(level, village));
        try (GielinorChunks chunks = GielinorChunks.ticking(q, village.spot(), REACH)) {
            q.waitServer("the people of the village", 400, () -> entities(level, village).getOrDefault("villager", 0) >= planned(village));
            q.server(() -> {
                houses(level, village);
                people(q, level, village);
                if (kind == VillageKind.MORYTANIA) {
                    isHaunted(level, village);
                }
                chests(q, level, village);
                shrine(level, kind, village.shrine().orElseThrow());
                hasNoPockets(q, level, village);
            });
        }
    }

    static boolean isLost(GielinorVillage village) {
        return village.isAbandoned() && village.shrine().isPresent();
    }

    /** One that only zombies live in. They burn by day, and there are none in a peaceful world. */
    private static void abandoned(QaServerContext q, VillageKind kind) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        GielinorVillage village = q.server(() -> GielinorVillage.closest(level, kind, GielinorVillageServer::isLost));
        q.note("the abandoned village is at " + village.spot());
        Difficulty original = q.server(level::getDifficulty);
        q.server(() -> level.getServer().setDifficulty(Difficulty.NORMAL, true));
        q.cmd("time set 18000");
        try (GielinorChunks chunks = GielinorChunks.ticking(q, village.spot(), REACH)) {
            q.waitServer("the zombies of the village", 400, () -> entities(level, village).getOrDefault("zombie_villager", 0) >= planned(village));
            q.server(() -> {
                houses(level, village);
                zombies(q, level, village);
                chests(q, level, village);
                shrine(level, village.kind(), village.shrine().orElseThrow());
                isRuined(q, level, village);
            });
        } finally {
            q.cmd("time set 1000");
            q.server(() -> level.getServer().setDifficulty(original, true));
        }
    }

    /** They wear what those of their land do, and one of them was the Monk and stays until it is cured. */
    private static void zombies(QaServerContext q, ServerLevel level, GielinorVillage village) {
        Map<String, Integer> found = entities(level, village);
        q.note(village.houses().size() + " houses, and " + found);
        for (String kind : List.of("villager", "iron_golem", "camel", "item_frame", "block_display", "item_display", "armor_stand", "painting")) {
            QaServerContext.check(!found.containsKey(kind), "there is a " + kind);
        }
        List<ZombieVillager> zombies = level.getEntitiesOfClass(ZombieVillager.class, ground(village));
        for (ZombieVillager zombie : zombies) {
            QaServerContext.check(zombie.isPersistenceRequired(), "a zombie at " + zombie.blockPosition() + " would vanish");
            QaServerContext.check(type(zombie).equals(village.kind().villagers) || !village.kind().isInLand(level.getBiome(zombie.blockPosition())),
                    "a zombie at " + zombie.blockPosition() + " wears the clothes of " + type(zombie));
        }
        long monks = zombies.stream().filter(zombie -> ChurchMonkServer.profession(zombie).equals(ChurchMonkServer.MONK)).count();
        QaServerContext.equal(monks, 1L, "zombies that were a Monk");
    }

    /** No doors and no lights, neither in the houses nor along the lanes, whose lamps still have their posts, and cobwebs in every house. */
    private static void isRuined(QaServerContext q, ServerLevel level, GielinorVillage village) {
        VillageKind.Lamp lamp = village.kind().lamp;
        int posts = 0;
        int webs = 0;
        for (PoolElementStructurePiece piece : village.pieces()) {
            BoundingBox box = piece.getBoundingBox();
            int inHouse = 0;
            for (BlockPos pos : BlockPos.betweenClosed(box.minX() - 1, box.minY() - 8, box.minZ() - 1, box.maxX() + 1, box.maxY() + 8, box.maxZ() + 1)) {
                BlockState state = level.getBlockState(pos);
                QaServerContext.check(!state.is(BlockTags.DOORS) && !state.is(Blocks.LANTERN) && !CampfireBlock.isLitCampfire(state), "there is still a " + state + " at " + pos);
                inHouse += state.is(Blocks.COBWEB) ? 1 : 0;
                posts += state.is(lamp.post()) && level.getBlockState(pos.below()).is(lamp.foot()) ? 1 : 0;
            }
            QaServerContext.check(inHouse > 0 || !GielinorVillage.name(piece).startsWith("houses/"), "no cobweb in " + GielinorVillage.name(piece));
            webs += inHouse;
        }
        q.note(webs + " cobwebs, and " + posts + " posts of lamps");
        QaServerContext.check(posts > 0, "no lamp has a post");
    }

    private static AABB ground(GielinorVillage village) {
        GielinorMap.Spot middle = village.spot();
        return new AABB(middle.x() - REACH, 0, middle.z() - REACH, middle.x() + REACH, 256, middle.z() + REACH);
    }

    private static void isFound(ServerLevel level, GielinorVillage village) {
        Holder<Structure> kind = LumbridgeCastle.structure(level, village.kind().id);
        BlockPos from = village.square().at(0, 0, 0);
        BlockPos found = Objects.requireNonNull(level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(kind), from, 2, false),
                "/locate finds no village").getFirst();
        QaServerContext.check(Math.hypot(found.getX() - from.getX(), found.getZ() - from.getZ()) < 32, "/locate says " + found + " and not " + from);
    }

    /** How many there are of each kind of entity, such as "iron_golem". */
    private static Map<String, Integer> entities(ServerLevel level, GielinorVillage village) {
        Map<String, Integer> found = new TreeMap<>();
        level.getEntitiesOfClass(Entity.class, ground(village))
                .forEach(entity -> found.merge(entity.getType().toShortString(), 1, Integer::sum));
        return found;
    }

    /** How many villagers there should be. As in vanilla's villages, nobody appears in a house that was joined as the very last piece that a lane can have. */
    static long planned(GielinorVillage village) {
        return village.pieces().stream().filter(piece -> GielinorVillage.name(piece).startsWith("villagers/")).filter(GielinorVillageServer::appears).count()
                // The one at the altar is stored with the house itself.
                + (village.shrine().isPresent() ? 1 : 0);
    }

    /** The baby in vanilla's template stands one block beside the piece. The game leaves it out, in its own villages too, if another chunk begins there. */
    private static boolean appears(PoolElementStructurePiece piece) {
        if (!GielinorVillage.name(piece).equals("villagers/baby")) {
            return true;
        }
        BlockPos from = piece.getPosition();
        BlockPos baby = StructureTemplate.transform(new BlockPos(0, 0, 1), Mirror.NONE, piece.getRotation(), BlockPos.ZERO).offset(from);
        return baby.getX() >> 4 == from.getX() >> 4 && baby.getZ() >> 4 == from.getZ() >> 4;
    }

    private static void people(QaServerContext q, ServerLevel level, GielinorVillage village) {
        Map<String, Integer> found = entities(level, village);
        q.note(village.houses().size() + " houses, and " + found);
        long planned = planned(village);
        q.note(planned + " villagers are planned");
        QaServerContext.check(planned >= village.houses().size() * 3L / 4, "only " + planned + " villagers are planned");
        QaServerContext.check(found.getOrDefault("villager", 0) >= planned, "too few villagers");
        // Whether a cat comes is up to chance, as in vanilla's villages.
        QaServerContext.equal(found.containsKey("iron_golem"), village.kind() != VillageKind.MORYTANIA, "whether there is a golem");
        QaServerContext.check(village.kind() != VillageKind.KHARIDIAN || found.containsKey("camel"), "no camel");
        areFrom(level, village);
        for (String kind : List.of("zombie_villager", "item_frame", "block_display", "item_display", "armor_stand", "painting")) {
            QaServerContext.check(!found.containsKey(kind), "there is a " + kind);
        }
    }

    /** Who was born in Morytania can be told from the Monk, and no monster appears in the dark below the houses, as some would in the forest around them. */
    private static void isHaunted(ServerLevel level, GielinorVillage village) {
        BlockPos altar = village.kind().shrine.altar();
        BlockPos place = village.shrine().orElseThrow().at(altar.getX(), altar.getY(), altar.getZ());
        List<Villager> others = level.getEntitiesOfClass(Villager.class, ground(village)).stream().filter(villager -> !QaServerCompat.entityTags(villager).contains(BORN_THERE)).toList();
        QaServerContext.equal(others.size(), 1, "villagers that are not from Morytania");
        QaServerContext.check(others.get(0).blockPosition().closerThan(place, village.shrine().orElseThrow().box().getZSpan()), "the one without the tag is not at the altar");
        for (GielinorVillage.House house : village.houses()) {
            QaServerContext.check(!canSpawn(level, house.at(0, 1, -1)), "monsters appear below " + house.name());
        }
        BlockPos outside = new BlockPos(village.spot().x(), village.square().box().minY() + 60, village.spot().z());
        QaServerContext.check(canSpawn(level, outside), "no monster appears in the forest");
    }

    private static boolean canSpawn(ServerLevel level, BlockPos pos) {
        return !level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MobCategory.MONSTER, pos).isEmpty();
    }

    /** All villagers wear what those of their land do. */
    private static void areFrom(ServerLevel level, GielinorVillage village) {
        level.getEntitiesOfClass(Villager.class, ground(village))
                .forEach(villager -> QaServerContext.equal(type(villager), village.kind().villagers, "the clothes of a villager at " + villager.blockPosition()));
    }

    private static String type(VillagerDataHolder villager) {
        //? if >=26.1 {
        return BuiltInRegistries.VILLAGER_TYPE.getKey(villager.getVillagerData().type().value()).toString();
        //?} else {
        /*return BuiltInRegistries.VILLAGER_TYPE.getKey(villager.getVillagerData().getType()).toString();
        *///?}
    }

    /** No house hangs in the air, and nothing of the jigsaw is left. */
    private static void houses(ServerLevel level, GielinorVillage village) {
        for (GielinorVillage.House house : village.houses()) {
            BoundingBox box = house.box();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                QaServerContext.check(!level.getBlockState(pos).is(Blocks.JIGSAW), "a jigsaw block at " + pos);
                BlockState floor = level.getBlockState(pos);
                boolean isFloor = pos.getY() == box.minY() && floor.isFaceSturdy(level, pos, Direction.UP);
                QaServerContext.check(!isFloor || !level.getBlockState(pos.below()).isAir(), house.name() + " hangs over " + pos.below());
            }
        }
        for (PoolElementStructurePiece lane : village.lanes()) {
            BoundingBox box = lane.getBoundingBox();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY() - 8, box.minZ(), box.maxX(), box.maxY() + 8, box.maxZ())) {
                QaServerContext.check(!level.getBlockState(pos).is(Blocks.JIGSAW), "a jigsaw block at " + pos);
            }
        }
    }

    private static void chests(QaServerContext q, ServerLevel level, GielinorVillage village) throws ReflectiveOperationException {
        int chests = 0;
        for (GielinorVillage.House house : village.houses()) {
            BoundingBox box = house.box();
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) {
                    continue;
                }
                chests++;
                String loot = QaServerCompat.lootTable(chest);
                QaServerContext.check(loot.startsWith("wildycraft:chests/" + village.kind().id + "_"), "the loot of " + house.name() + " is " + loot);
                holds(chest, house.name());
            }
        }
        q.note(chests + " chests");
        QaServerContext.check(chests >= village.houses().size() / 2, "only " + chests + " chests");
    }

    private static void holds(ChestBlockEntity chest, String house) {
        chest.unpackLootTable(null);
        NonNullList<ItemStack> all = NonNullList.create();
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty()) {
                all.add(stack);
                QaServerContext.check(!stack.isDamaged(), stack + " in the chest of " + house + " is damaged");
            }
        }
        QaServerContext.check(!all.isEmpty(), "nothing in the chest of " + house);
    }

    /** The candles beside the altar are for the player to light, and raise what it gives. */
    private static void shrine(ServerLevel level, VillageKind kind, GielinorVillage.House house) {
        BlockPos altar = house.at(kind.shrine.altar().getX(), kind.shrine.altar().getY(), kind.shrine.altar().getZ());
        QaServerContext.check(level.getBlockState(altar).getBlock() instanceof PrayerAltarBlock block && block.tier() == PrayerAltarBlock.Tier.GILDED,
                "no Gilded altar at " + altar + " but " + level.getBlockState(altar));
        QaServerContext.equal(PrayerProgression.litCandles(level, altar), 0, "candles that burn");
        int candles = 0;
        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-4, 0, -4), altar.offset(4, 0, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CandleBlock) {
                candles++;
                level.setBlock(pos, state.setValue(CandleBlock.LIT, true), Block.UPDATE_ALL);
            }
        }
        QaServerContext.equal(candles, 2, "candles beside the altar");
        QaServerContext.equal(PrayerProgression.litCandles(level, altar), 2, "candles that burn once they are lit");
        QaServerContext.equal(PrayerProgression.altarMultiplier(level, PrayerAltarBlock.Tier.GILDED, altar), LIT, "what the altar gives with them");
        // Put them out again: an abandoned village's pictures are taken after this.
        for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-4, 0, -4), altar.offset(4, 0, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CandleBlock) {
                level.setBlock(pos, state.setValue(CandleBlock.LIT, false), Block.UPDATE_ALL);
            }
        }
    }

    private static void hasNoPockets(QaServerContext q, ServerLevel level, GielinorVillage village) {
        GielinorVillage.House house = village.shrine().orElseThrow();
        LumbridgePockets.check(q, level, List.of(house.box()), house.at(0, 1, house.front() - 1), house.box().minY() - 2, house::local);
    }
}
