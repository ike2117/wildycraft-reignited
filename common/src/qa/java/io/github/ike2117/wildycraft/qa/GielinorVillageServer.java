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
import net.minecraft.world.entity.Entity;
//? if >=26.1 {
import net.minecraft.world.entity.npc.villager.Villager;
//?} else {
/*import net.minecraft.world.entity.npc.Villager;
*///?}
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/** A village as the game builds it: its houses, its people, its chests and its church or sanctuary. */
final class GielinorVillageServer {
    /** This world has villages with a church and with a sanctuary, with the mod Waystones and without it, which draws other houses. The closest of those to the middle is taken. */
    static final long WORLD = 7;
    /** From the middle to its farthest house. */
    private static final int REACH = 100;
    private static final double LIT = 3.5;

    private GielinorVillageServer() {
    }

    static void misthalin(QaServerContext q) {
        stands(q, VillageKind.MISTHALIN);
    }

    static void kharidian(QaServerContext q) {
        stands(q, VillageKind.KHARIDIAN);
    }

    private static void stands(QaServerContext q, VillageKind kind) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        GielinorVillage village = q.server(() -> GielinorVillage.closest(level, kind, found -> found.shrine().isPresent()));
        q.note("the village is at " + village.spot());
        q.server(() -> isFound(level, village));
        try (GielinorChunks chunks = GielinorChunks.ticking(q, village.spot(), REACH)) {
            q.waitServer("the people of the village", 400, () -> entities(level, village).getOrDefault("villager", 0) >= planned(village));
            q.server(() -> {
                houses(level, village);
                people(q, level, village);
                chests(q, level, village);
                shrine(level, kind, village.shrine().orElseThrow());
                hasNoPockets(q, level, village);
            });
        }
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
        GielinorMap.Spot middle = village.spot();
        Map<String, Integer> found = new TreeMap<>();
        level.getEntitiesOfClass(Entity.class, new AABB(middle.x() - REACH, 0, middle.z() - REACH, middle.x() + REACH, 256, middle.z() + REACH))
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
        QaServerContext.check(found.containsKey("iron_golem"), "no golem");
        QaServerContext.check(village.kind() != VillageKind.KHARIDIAN || found.containsKey("camel"), "no camel");
        areFrom(level, village);
        for (String kind : List.of("zombie_villager", "item_frame", "block_display", "item_display", "armor_stand", "painting")) {
            QaServerContext.check(!found.containsKey(kind), "there is a " + kind);
        }
    }

    /** All villagers wear what those of their land do. */
    private static void areFrom(ServerLevel level, GielinorVillage village) {
        GielinorMap.Spot middle = village.spot();
        level.getEntitiesOfClass(Villager.class, new AABB(middle.x() - REACH, 0, middle.z() - REACH, middle.x() + REACH, 256, middle.z() + REACH))
                .forEach(villager -> QaServerContext.equal(type(villager), village.kind().villagers, "the clothes of a villager at " + villager.blockPosition()));
    }

    private static String type(Villager villager) {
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
    }

    private static void hasNoPockets(QaServerContext q, ServerLevel level, GielinorVillage village) {
        GielinorVillage.House house = village.shrine().orElseThrow();
        LumbridgePockets.check(q, level, List.of(house.box()), house.at(0, 1, house.front() - 1), house.box().minY() - 2, house::local);
    }
}
