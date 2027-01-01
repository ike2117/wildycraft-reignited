package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.MonkVillager;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
//? if >=26.1 {
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerDataHolder;
//?} else {
/*import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerDataHolder;
*///?}
import net.minecraft.world.phys.AABB;

/** Whether a village with a church gets its Monk by itself, with everybody else in it looking for work at the same time. Server-safe. */
final class ChurchMonkServer {
    static final String MONK = "wildycraft:monk";
    static final BlockPos ALTAR = new BlockPos(0, 2, -10);
    /** From the middle of a village to its farthest house. */
    private static final int REACH = 100;
    /** So much more land is there than that in which mobs move. */
    private static final int AROUND = 48;
    /** The Z of its door in the church's plan. */
    private static final int DOOR = 7;
    /** When villagers work, and how long the Monk may take to begin. A day has 24000 ticks. */
    private static final int WORKING_HOURS = 2000;
    private static final int PATIENCE = 1200;
    /** Saved villagers load in real time, during which a server runs many ticks. The test's deadline is the real limit. */
    private static final int LOADING = 120_000;
    /** A villager's first steps are random. Some hop onto the altar, about one in ten, and then forget it for a while. So one of so many villages has to do. */
    private static final int VILLAGES = 3;

    private ChurchMonkServer() {
    }

    /** The id of the trade of a villager or a zombie villager. */
    static String profession(VillagerDataHolder villager) {
        //? if >=26.1 {
        return BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().profession().value()).toString();
        //?} else {
        /*return BuiltInRegistries.VILLAGER_PROFESSION.getKey(villager.getVillagerData().getProfession()).toString();
        *///?}
    }

    /** Whether a place is a Monk's job site, and has its Monk. */
    static boolean isTaken(ServerLevel level, BlockPos altar) {
        PoiManager places = level.getPoiManager();
        return places.existsAtPosition(MonkVillager.JOB_SITE, altar)
                && places.getCountInRange(site -> site.is(MonkVillager.JOB_SITE), altar, 0, PoiManager.Occupancy.HAS_SPACE) == 0;
    }

    static void works(QaServerContext q) {
        ServerLevel level = q.server(() -> GielinorMap.level(q));
        List<MisthalinVillage> villages = q.server(() -> MisthalinVillage.closest(level, VILLAGES, village -> village.church().isPresent()));
        q.cmd("time set " + WORKING_HOURS);
        try {
            boolean found = false;
            for (int i = 0; i < VILLAGES && !found; i++) {
                found = hasMonk(q, level, villages.get(i));
            }
            QaServerContext.check(found, "none of " + VILLAGES + " churches got its Monk within " + PATIENCE + " ticks");
        } finally {
            q.cmd("time set 1000");
        }
    }

    private static boolean hasMonk(QaServerContext q, ServerLevel level, MisthalinVillage village) {
        MisthalinVillage.House church = village.church().orElseThrow();
        BlockPos altar = church.at(ALTAR.getX(), ALTAR.getY(), ALTAR.getZ());
        q.note("the village is at " + village.spot() + " and its altar at " + altar.toShortString());
        // The whole village is there before anybody moves, as it is when a player comes to one.
        try (GielinorChunks land = GielinorChunks.finished(q, village.spot(), REACH + AROUND);
                GielinorChunks life = GielinorChunks.living(q, village.spot(), REACH)) {
            q.waitServer("the people of the village", LOADING, () -> villagers(level, village).size() >= MisthalinVillageServer.planned(village));
            long begin = q.host.ticks();
            boolean found = false;
            while (!found && q.host.ticks() - begin < PATIENCE) {
                q.ticks(1);
                found = q.server(() -> {
                    // Without a player in the land, the game lets its mobs stand still after a while.
                    level.resetEmptyTime();
                    return !monks(level, village, altar).isEmpty();
                });
            }
            q.note((found ? "a Monk" : "NO MONK") + " after " + (q.host.ticks() - begin) + " ticks, there are " + q.server(() -> trades(level, village)));
            if (!found) {
                return false;
            }
            q.server(() -> {
                QaServerContext.equal(monks(level, village, altar).size(), 1, "Monks at the altar");
                QaServerContext.check(isTaken(level, altar), "the altar would take another Monk");
            });
            goesOut(q, level, church, q.server(() -> monks(level, village, altar).get(0)));
            return true;
        }
    }

    /** The Monk can leave through the church's door, which is not much higher than a villager. */
    private static void goesOut(QaServerContext q, ServerLevel level, MisthalinVillage.House church, Villager monk) {
        WalkTarget outside = new WalkTarget(church.at(0, 1, church.front()), 0.5F, 1);
        q.waitServer("the Monk to walk out of the church", PATIENCE, () -> {
            level.resetEmptyTime();
            monk.getBrain().setMemory(MemoryModuleType.WALK_TARGET, outside);
            return church.local(monk.blockPosition()).getZ() > DOOR;
        });
    }

    private static List<Villager> villagers(ServerLevel level, MisthalinVillage village) {
        GielinorMap.Spot middle = village.spot();
        return level.getEntitiesOfClass(Villager.class, new AABB(middle.x() - REACH, 0, middle.z() - REACH, middle.x() + REACH, 256, middle.z() + REACH));
    }

    private static List<Villager> monks(ServerLevel level, MisthalinVillage village, BlockPos altar) {
        return villagers(level, village).stream().filter(villager -> profession(villager).equals(MONK))
                .filter(villager -> villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(GlobalPos::pos).filter(altar::equals).isPresent()).toList();
    }

    private static Map<String, Integer> trades(ServerLevel level, MisthalinVillage village) {
        Map<String, Integer> found = new TreeMap<>();
        villagers(level, village).forEach(villager -> found.merge(villager.isBaby() ? "baby" : profession(villager), 1, Integer::sum));
        return found;
    }
}
