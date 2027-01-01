package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.MonkVillager;
import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerContent;
import io.github.ike2117.wildycraft.prayer.WoodenAltars;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
//? if >=26.1 {
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
//?} else {
/*import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.Villager;
*///?}
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;

/** The Monk: where it works, what it trades, and that it stays one as a zombie. {@link ChurchMonkServer} has the one of a village. */
final class MonkTests {
    private static final String MONK = ChurchMonkServer.MONK;
    private static final String NONE = "minecraft:none";
    private static final int GROUND = QaSuite.FLOOR + 1;
    private static final int LEVELS = 5;
    private static final int RESULT_SLOT = 2;
    /** Long enough for a villager to look for work many times over. */
    private static final int IDLE = 200;
    private static final int PATIENCE = 1200;
    private static final String POTION = "1 wildycraft:prayer_potion_4";
    private static final String EMERALD = "1 minecraft:emerald";
    /** What each level adds: the costs, the result, how often until it restocks, the villager's experience and how much the price moves. */
    private static final List<List<String>> TRADES = List.of(
            List.of("16 minecraft:charcoal -> " + EMERALD + ", 16 uses, 2 xp, 0.05", "2 minecraft:emerald -> " + POTION + ", 12 uses, 1 xp, 0.05"),
            List.of("8 minecraft:honeycomb -> " + EMERALD + ", 12 uses, 10 xp, 0.05", "3 minecraft:emerald -> 1 wildycraft:big_bones, 12 uses, 5 xp, 0.05"),
            List.of("8 minecraft:amethyst_shard -> " + EMERALD + ", 12 uses, 20 xp, 0.05", "2 minecraft:emerald -> " + POTION + ", 12 uses, 10 xp, 0.05"),
            List.of("4 minecraft:glow_ink_sac -> " + EMERALD + ", 12 uses, 30 xp, 0.05", "8 minecraft:emerald -> 1 wildycraft:ender_bones, 8 uses, 15 xp, 0.05"),
            List.of("28 minecraft:emerald + 1 minecraft:book -> 1 minecraft:enchanted_book, 12 uses, 30 xp, 0.2",
                    "6 minecraft:emerald -> 1 wildycraft:prayer_regeneration_potion_4, 6 uses, 30 xp, 0.05"));

    private MonkTests() {
    }

    // ---- Where it works ----

    /** Every altar but the Dark one is a job site, and a villager without a trade finds one, becomes a Monk and restocks there. */
    static void workplace(QaContext q) {
        q.server(MonkTests::jobSites);
        q.cmd("time set 2000");
        try {
            q.setblock(3, GROUND, 9, "wildycraft:dark_prayer_altar");
            Villager villager = q.server(() -> summon(q, 3, 5));
            q.ticks(IDLE);
            QaContext.equal(q.server(() -> ChurchMonkServer.profession(villager)), NONE, "trade of a villager with a Dark altar only");
            q.server(() -> blocked(q));
            q.setblock(-4, GROUND, 9, "wildycraft:spruce_prayer_altar[facing=east]");
            q.waitServer("the villager to become a Monk", PATIENCE, () -> ChurchMonkServer.profession(villager).equals(MONK));
            q.server(() -> QaContext.check(ChurchMonkServer.isTaken(q.level(), new BlockPos(-4, GROUND, 9)), "the altar would take another Monk"));
            q.waitClient("its name", 40, () -> {
                Entity seen = q.mc.level.getEntity(villager.getId());
                return seen != null && seen.getDisplayName().getString().equals("Monk");
            });
            q.server(() -> QaContext.check(!villager.getOffers().isEmpty(), "a Monk without trades"));
            q.server(() -> villager.getOffers().forEach(MerchantOffer::increaseUses));
            q.waitServer("the Monk to restock at its altar", 2 * PATIENCE, () -> villager.getOffers().stream().noneMatch(offer -> offer.getUses() > 0));
        } finally {
            q.setblock(3, GROUND, 9, "minecraft:air");
            q.setblock(-4, GROUND, 9, "minecraft:air");
        }
    }

    private static void jobSites() {
        List<Block> altars = BuiltInRegistries.BLOCK.stream().filter(PrayerAltarBlock.class::isInstance).toList();
        QaContext.check(altars.size() >= WoodenAltars.all().size() + 3, "only " + altars.size() + " altars");
        List<Item> known = List.of(PrayerContent.gildedAltar(), PrayerContent.oakAltar());
        QaContext.check(known.stream().allMatch(item -> MonkVillager.isWorkplace(Block.byItem(item))), "no job at the Gilded or the Oak altar");
        QaContext.check(!MonkVillager.isWorkplace(Block.byItem(PrayerContent.darkAltar())), "a job at the Dark altar");
        altars.forEach(MonkTests::isJobSite);
        QaContext.check(MonkVillager.unclaimedAltars().isEmpty(), "altars without a job: " + MonkVillager.unclaimedAltars());
    }

    static void isJobSite(Block altar) {
        for (BlockState state : altar.getStateDefinition().getPossibleStates()) {
            Optional<Holder<PoiType>> site = PoiTypes.forState(state);
            QaContext.equal(site.isPresent(), MonkVillager.isWorkplace(altar), "whether " + state + " is a job site");
            QaContext.check(site.isEmpty() || site.get().is(MonkVillager.JOB_SITE) && site.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), state + " is " + site);
        }
    }

    /** Nobody plans a way through an altar, although it does not fill its block. */
    private static void blocked(QaContext q) {
        BlockPos altar = new BlockPos(3, GROUND, 9);
        BlockState state = q.level().getBlockState(altar);
        //? if >=1.21 {
        boolean open = state.isPathfindable(PathComputationType.LAND);
        //?} else {
        /*boolean open = state.isPathfindable(q.level(), altar, PathComputationType.LAND);
        *///?}
        QaContext.check(!open, "villagers think that they can walk through an altar");
    }

    private static Villager summon(QaContext q, int x, int z) {
        ServerLevel level = q.level();
        Villager villager = Objects.requireNonNull(PrayerTests.create(q, EntityType.VILLAGER), "no villager");
        villager.setPos(x + 0.5, GROUND, z + 0.5);
        level.addFreshEntity(villager);
        return villager;
    }

    // ---- What it trades ----

    /** A Monk who has risen to the highest level by itself. */
    static void trades(QaContext q) {
        q.setblock(0, GROUND, 7, "wildycraft:prayer_altar");
        q.cmd("time set 2000");
        try {
            Villager monk = q.server(() -> summon(q, 0, 4));
            q.waitServer("a Monk", PATIENCE, () -> ChurchMonkServer.profession(monk).equals(MONK));
            q.server(() -> learns(q, monk));
            q.server(() -> prices(q, monk));
            buy(q, monk, 0, "minecraft:charcoal", 16, null, "minecraft:emerald");
            buy(q, monk, 1, "minecraft:emerald", 2, null, "wildycraft:prayer_potion_4");
            buy(q, monk, 8, "minecraft:emerald", 28, "minecraft:book", "minecraft:enchanted_book");
        } finally {
            q.input.closeScreen();
            q.setblock(0, GROUND, 7, "minecraft:air");
        }
    }

    private static void learns(QaContext q, Villager monk) throws ReflectiveOperationException {
        for (int level = 1; level <= LEVELS; level++) {
            if (level > 1) {
                //? if >=26.1 {
                QaReflect.call(monk, "increaseMerchantCareer", q.level());
                //?} else {
                /*QaReflect.call(monk, "increaseMerchantCareer");
                *///?}
            }
            List<String> all = monk.getOffers().stream().map(MonkTests::label).toList();
            QaContext.equal(all.size(), 2 * level, "trades up to level " + level + ", which are " + all);
            QaContext.equal(all.subList(2 * level - 2, 2 * level).stream().sorted().toList(), TRADES.get(level - 1).stream().sorted().toList(), "trades of level " + level);
        }
        // Both trades of a level come in either order, so sort them for what follows.
        monk.getOffers().sort(Comparator.comparingInt(offer -> order(label(offer))));
        MerchantOffer book = monk.getOffers().get(8);
        //? if >=1.21 {
        net.minecraft.world.item.enchantment.ItemEnchantments held =
                net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(book.getResult());
        QaContext.equal(held.size(), 1, "enchantments of the book");
        QaContext.equal(held.getLevel(PrayerItemTests.enchantment(q, PrayerBonus.DEVOTION)), PrayerBonus.DEVOTION_MAX_LEVEL, "Devotion of the book");
        //?} else {
        /*QaContext.equal(net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantments(book.getResult()),
                java.util.Map.of(PrayerBonus.DEVOTION.get(), PrayerBonus.DEVOTION_MAX_LEVEL), "enchantments of the book");
        *///?}
    }

    private static int order(String label) {
        return IntStream.range(0, 2 * LEVELS).filter(i -> TRADES.get(i / 2).get(i % 2).equals(label)).findFirst().orElseThrow();
    }

    private static String label(MerchantOffer offer) {
        String second = offer.getCostB().isEmpty() ? "" : " + " + QaItems.label(offer.getCostB());
        return QaItems.label(offer.getBaseCostA()) + second + " -> " + QaItems.label(offer.getResult()) + ", " + offer.getMaxUses() + " uses, "
                + offer.getXp() + " xp, " + offer.getPriceMultiplier();
    }

    /** A good name lowers the emeralds of the book and never the book it takes. */
    private static void prices(QaContext q, Villager monk) throws ReflectiveOperationException {
        MerchantOffer book = monk.getOffers().get(8);
        monk.getGossips().add(q.player().getUUID(), GossipType.MAJOR_POSITIVE, 20);
        QaReflect.call(monk, "updateSpecialPrices", q.player());
        QaContext.equal(QaItems.label(book.getCostA()), "8 minecraft:emerald", "emeralds for the book with a good name");
        QaContext.equal(QaItems.label(book.getCostB()), "1 minecraft:book", "books for the book");
        monk.getGossips().remove(GossipType.MAJOR_POSITIVE);
        monk.getOffers().forEach(MerchantOffer::resetSpecialPriceDiff);
        QaContext.equal(QaItems.label(book.getCostA()), "28 minecraft:emerald", "emeralds for the book");
    }

    /** Trades as a player does, and takes the result with a shift-click. */
    private static void buy(QaContext q, Villager monk, int trade, String cost, int count, String second, String result) {
        q.clearInventory();
        q.cmd("give @s " + cost + " " + count);
        if (second != null) {
            q.cmd("give @s " + second);
        }
        int uses = q.server(() -> monk.getOffers().get(trade).getUses());
        q.server(() -> monk.mobInteract(q.player(), InteractionHand.MAIN_HAND));
        q.waitClient("the trades", 40, () -> q.mc.player.containerMenu instanceof MerchantMenu menu && menu.getOffers().size() > trade);
        q.client(() -> q.mc.player.connection.send(new ServerboundSelectTradePacket(trade)));
        q.waitClient("the result", 40, () -> q.mc.player.containerMenu.getSlot(RESULT_SLOT).hasItem());
        q.client(() -> QaCompat.click(q.mc, q.mc.player.containerMenu.containerId, RESULT_SLOT, 0, true));
        q.waitServer(result, 40, () -> monk.getOffers().get(trade).getUses() == uses + 1);
        q.input.closeScreen();
        q.waitServer("the end of the trade", 40, () -> monk.getTradingPlayer() == null);
        QaContext.equal(q.inventory().stream().map(item -> item.replaceFirst("^\\d+: ", "")).toList(), List.of("1x " + result), "what is left after buying " + result);
    }

    // ---- As a zombie, and how it looks ----

    /** A zombie turns a Monk into a zombie Monk, and a cure turns it back, with its trades. */
    static void zombie(QaContext q) {
        q.cmd("time set 18000");
        Difficulty original = q.server(() -> q.level().getDifficulty());
        // On Hard a zombie always turns the villagers it kills.
        EquipmentTests.difficulty(q, Difficulty.HARD);
        q.setblock(0, GROUND, 7, "wildycraft:oak_prayer_altar");
        try {
            q.cmd("summon minecraft:villager 0 " + GROUND + " 5 {NoAI:1b,Xp:5,Rotation:[180f,0f],VillagerData:{profession:\"" + MONK + "\",level:1,type:\"minecraft:plains\"}}");
            List<String> before = q.server(() -> {
                Villager monk = only(q, Villager.class);
                List<String> trades = monk.getOffers().stream().map(MonkTests::label).toList();
                QaContext.equal(trades.stream().sorted().toList(), TRADES.get(0).stream().sorted().toList(), "trades of a summoned Monk");
                Zombie zombie = Objects.requireNonNull(PrayerTests.create(q, EntityType.ZOMBIE), "no zombie");
                zombie.setPos(monk.position());
                //? if >=26.1 {
                QaReflect.call(zombie, "killedEntity", q.level(), monk, q.level().damageSources().mobAttack(zombie));
                //?} else {
                /*QaReflect.call(zombie, "killedEntity", q.level(), monk);
                *///?}
                return trades;
            });
            q.server(() -> {
                ZombieVillager zombie = only(q, ZombieVillager.class);
                QaContext.equal(ChurchMonkServer.profession(zombie), MONK, "trade of the zombie");
                QaReflect.call(zombie, "finishConversion", q.level());
            });
            q.server(() -> {
                Villager cured = only(q, Villager.class);
                QaContext.equal(ChurchMonkServer.profession(cured), MONK, "trade of the cured villager");
                QaContext.equal(cured.getOffers().stream().map(MonkTests::label).toList(), before, "trades of the cured villager");
            });
        } finally {
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
            q.setblock(0, GROUND, 7, "minecraft:air");
        }
    }

    private static <E extends Entity> E only(QaContext q, Class<E> type) {
        List<E> found = q.level().getEntitiesOfClass(type, new AABB(new BlockPos(0, GROUND, 5)).inflate(8), Entity::isAlive);
        QaContext.equal(found.size(), 1, "how many there are of " + type.getSimpleName());
        return found.get(0);
    }

    /** A Monk and a zombie Monk beside the Gilded altar. */
    static void look(QaContext q) {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        q.setblock(0, GROUND, 5, "wildycraft:prayer_altar");
        // Shade, so that the zombie does not burn.
        q.cmd("fill -4 " + (GROUND + 6) + " 1 4 " + (GROUND + 6) + " 7 minecraft:stone");
        try {
            String data = " {NoAI:1b,Silent:1b,PersistenceRequired:1b,VillagerData:{profession:\"" + MONK + "\",level:5,type:\"minecraft:%s\"},Rotation:[%df,0f]}";
            place(q, "villager", 1.8, String.format(data, "plains", 180));
            place(q, "zombie_villager", -1.2, String.format(data, "plains", 180));
            place(q, "villager", 3.2, String.format(data, "desert", 0));
            q.view(CameraType.FIRST_PERSON, true);
            q.ticks(5);
            q.screenshot("prayer-monk.png");
        } finally {
            q.resetView();
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
            q.cmd("fill -4 " + (GROUND + 6) + " 1 4 " + (GROUND + 6) + " 7 minecraft:air");
            q.setblock(0, GROUND, 5, "minecraft:air");
        }
    }

    private static void place(QaContext q, String kind, double x, String data) {
        q.cmd("summon minecraft:" + kind + " " + x + " " + GROUND + " 4.2" + data);
    }
}
