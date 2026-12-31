package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaWaystones.GIELINOR;
import static io.github.ike2117.wildycraft.qa.QaWaystones.NETHER;
import static io.github.ike2117.wildycraft.qa.QaWaystones.OVERWORLD;
import static io.github.ike2117.wildycraft.qa.QaWaystones.PLATE;
import static io.github.ike2117.wildycraft.qa.QaWaystones.PORTSTONE;
import static io.github.ike2117.wildycraft.qa.QaWaystones.SHARESTONE;
import static io.github.ike2117.wildycraft.qa.QaWaystones.WAYSTONE;

import io.github.ike2117.wildycraft.compat.WaystonesRule;
import io.github.ike2117.wildycraft.qa.QaWaystones.Place;
import io.github.ike2117.wildycraft.world.GielinorWorld;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportData;
import io.github.ike2117.wildycraft.world.teleport.HomeTeleportService;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Travel with the Waystones mod: anywhere within Gielinor and anywhere outside of it, but never across the border, and then at no cost.
 * A normal run has no such mod, so there each of these only checks that nothing depends on it. qa/README.md says how to run them with it.
 */
final class WaystonesTests {
    private static final String MODS = System.getProperty("wildycraft.qa.other_woods", "none");
    private static final String MESSAGE = "message.wildycraft.waystones.";
    /** Longer than it takes to use a scroll or a warp stone, and shorter than using it twice. */
    private static final int USE_TICKS = 40;
    /** Longer than any warp takes to begin, also that of a warp plate. */
    private static final int PATIENCE = 60;
    private static final int LOADING = 1200;
    private static final int LEVELS = 60;
    private static final String TAG = "qa_warp";

    /** One way to travel: from a room to one of the stones. */
    @FunctionalInterface
    private interface Way {
        void go(Place from, Object target);
    }

    /** Gives the player what it takes. */
    @FunctionalInterface
    private interface Ready {
        void to(Object target);
    }

    private final QaContext q;
    private final QaWaystones mod;

    private WaystonesTests(QaContext q) {
        this.q = q;
        this.mod = new QaWaystones(q);
    }

    /** The test's stage, or null if that mod is not there and should not be. */
    private static WaystonesTests start(QaContext q) {
        QaContext.equal(QaWaystones.present(), MODS.equals(QaWaystones.MODE), "whether Waystones is there");
        if (!QaWaystones.present()) {
            q.note("without Waystones");
            return null;
        }
        WaystonesTests test = new WaystonesTests(q);
        q.unseen(test.mod::build);
        q.server(() -> QaWaystones.costs());
        q.gameMode(GameType.SURVIVAL);
        return test;
    }

    // ---- Where the player is and what they have ----

    private void stand(Place place, double x, double z, float yaw) {
        BlockPos corner = place.corner();
        double toX = corner.getX() + x;
        double toY = corner.getY() + 1;
        double toZ = corner.getZ() + z;
        q.input.closeScreen();
        q.cmd(String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f %.1f 0", dimension(place), toX, toY, toZ, yaw));
        q.unseen(() -> q.waitClient(place.name() + " on the client", LOADING, () -> q.mc.screen == null && q.mc.level != null
                && q.mc.player != null && q.mc.level.dimension() == place.dimension()
                && q.mc.player.position().distanceToSqr(toX, toY, toZ) < 0.5
                && q.mc.level.getChunkSource().hasChunk(corner.getX() >> 4, corner.getZ() >> 4)));
        q.input.settle();
    }

    private static String dimension(Place place) {
        return place.dimension() == GielinorWorld.GIELINOR ? "wildycraft:gielinor" : "minecraft:" + place.name();
    }

    /** Full of levels and with nothing to wait for. */
    private void refill() {
        q.cmd("xp set @s " + LEVELS + " levels", "xp set @s 0 points");
        q.server(() -> QaWaystones.endCooldowns(q.player()));
    }

    /** All that a warp can cost. */
    private String wealth() throws ReflectiveOperationException {
        ServerPlayer player = q.player();
        return player.experienceLevel + " levels and " + player.experienceProgress + ", " + q.inventory() + ", cooldowns "
                + QaWaystones.cooldowns(player);
    }

    /** That, and where the player is. */
    private String state() throws ReflectiveOperationException {
        ServerPlayer player = q.player();
        return player.level().dimension() + " " + player.blockPosition().toShortString() + ", riding "
                + (player.getVehicle() == null ? "nothing" : player.getVehicle().getId()) + ", " + wealth();
    }

    private String overlay() throws ReflectiveOperationException {
        Object message = QaReflect.get(q.mc.gui, "overlayMessageString");
        return message == null ? "" : ((Component) message).getString();
    }

    // ---- The two outcomes ----

    /** Nothing happens but a message, and nothing is lost. */
    private void blocked(String what, Runnable go) {
        q.client(() -> QaReflect.set(q.mc.gui, "overlayMessageString", Component.empty()));
        String before = q.server(this::state);
        go.run();
        String expected = Component.translatable(MESSAGE + "border").getString();
        QaContext.check(!expected.startsWith(MESSAGE), "the message has no text");
        q.waitClient("the message about " + what, PATIENCE, () -> {
            try {
                return overlay().equals(expected);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        q.ticks(20);
        QaContext.equal(q.server(this::state), before, "after " + what);
    }

    /** The player arrives next to the stone on both sides. Returns whether it cost anything. */
    private boolean allowed(String what, Place to, BlockPos stone, Runnable go) {
        String before = q.server(this::wealth);
        go.run();
        q.unseen(() -> {
            q.waitServer("arriving after " + what, LOADING, () -> q.player().level().dimension() == to.dimension()
                    && q.player().position().distanceToSqr(stone.getX() + 0.5, stone.getY() + 0.5, stone.getZ() + 0.5) < 5);
            q.waitClient("the client after " + what, LOADING, () -> q.mc.screen == null && q.mc.level != null && q.mc.player != null
                    && q.mc.level.dimension() == to.dimension()
                    && q.mc.player.position().distanceToSqr(stone.getX() + 0.5, stone.getY() + 0.5, stone.getZ() + 0.5) < 5);
        });
        q.input.settle();
        return !q.server(this::wealth).equals(before);
    }

    /** Into Gielinor, out of it, within it, and between two other dimensions. */
    private void everywhere(String name, String kind, boolean costs, Ready ready, Way way) {
        refill();
        ready.to(mod.stone(GIELINOR, kind, 1));
        blocked(name + " into Gielinor", () -> way.go(OVERWORLD, mod.stone(GIELINOR, kind, 1)));
        ready.to(mod.stone(NETHER, kind, 1));
        boolean cost = allowed(name + " to the Nether", NETHER, QaWaystones.position(NETHER, kind, 1),
                () -> way.go(OVERWORLD, mod.stone(NETHER, kind, 1)));
        QaContext.equal(cost, costs, "whether " + name + " to the Nether costs anything");
        refill();
        stand(GIELINOR, 5.5, 5.5, 180);
        ready.to(mod.stone(OVERWORLD, kind, 1));
        blocked(name + " out of Gielinor", () -> way.go(GIELINOR, mod.stone(OVERWORLD, kind, 1)));
        ready.to(mod.stone(GIELINOR, kind, 2));
        allowed(name + " within Gielinor", GIELINOR, QaWaystones.position(GIELINOR, kind, 2),
                () -> way.go(GIELINOR, mod.stone(GIELINOR, kind, 2)));
        q.note(name + " in all four directions");
    }

    // ---- Ways to travel ----

    /** Uses one of the stones in the room, as a player does. */
    private Way through(String kind) {
        return (from, target) -> {
            BlockPos pos = QaWaystones.position(from, kind, 1);
            q.input.aimInside(pos.getX(), pos.getY(), pos.getZ(), 0.5);
            q.input.use();
            mod.waitForMenu();
            mod.choose(target);
        };
    }

    private void besideStone(Place place, String kind) {
        BlockPos in = QaWaystones.position(place, kind, 1).subtract(place.corner());
        stand(place, in.getX() + 0.5, in.getZ() + (in.getZ() < 5 ? 2.5 : -1.5), 0);
    }

    /** From beside the stone each time, so that a blocked warp has to leave the player there. */
    private void stones(String kind, String targets, boolean costs) {
        Way way = through(kind);
        refill();
        besideStone(OVERWORLD, kind);
        blocked(kind + " into Gielinor", () -> way.go(OVERWORLD, mod.stone(GIELINOR, targets, 1)));
        boolean cost = allowed(kind + " to the Nether", NETHER, QaWaystones.position(NETHER, targets, 1),
                () -> way.go(OVERWORLD, mod.stone(NETHER, targets, 1)));
        QaContext.equal(cost, costs, "whether a " + kind + " to the Nether costs anything");
        refill();
        besideStone(GIELINOR, kind);
        blocked(kind + " out of Gielinor", () -> way.go(GIELINOR, mod.stone(OVERWORLD, targets, 1)));
        blocked(kind + " from Gielinor to the Nether", () -> way.go(GIELINOR, mod.stone(NETHER, targets, 1)));
        allowed(kind + " within Gielinor", GIELINOR, QaWaystones.position(GIELINOR, targets, 2),
                () -> way.go(GIELINOR, mod.stone(GIELINOR, targets, 2)));
        q.note(kind + " in all directions");
    }

    /** Holds the use key for once through the use of what the player holds. */
    private void useThrough() {
        q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true));
        try {
            q.ticks(USE_TICKS);
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
        q.input.settle();
    }

    /** Opens the list with what the player holds. The key goes up by itself when the list opens. */
    private void openWithItem() {
        q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), true));
        try {
            mod.waitForMenu();
        } finally {
            q.client(() -> KeyMapping.set(q.mc.options.keyUse.getDefaultKey(), false));
        }
    }

    private void withItem(String item) {
        stand(OVERWORLD, 5.5, 5.5, 180);
        everywhere(item, WAYSTONE, true, target -> q.input.hold("waystones:" + item), (from, target) -> {
            openWithItem();
            mod.choose(target);
        });
    }

    /** Puts a stack in the player's hand and waits until the client has it. */
    private void hand(ItemStack stack) {
        q.server(() -> q.player().setItemInHand(InteractionHand.MAIN_HAND, stack));
        q.waitClient("the client to hold " + stack, 40, () -> QaContext.id(q.mc.player.getMainHandItem()).equals(QaContext.id(stack)));
    }

    // ---- Tests ----

    static void optional(QaContext q) {
        QaContext.equal(QaWaystones.present(), MODS.equals(QaWaystones.MODE), "whether Waystones is there");
        Set<String> items = BuiltInRegistries.ITEM.stream().map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
                .filter(id -> id.startsWith("waystones:")).collect(Collectors.toSet());
        QaContext.equal(!items.isEmpty(), QaWaystones.present(), "whether there are items of Waystones");
        List.of(Level.OVERWORLD, Level.NETHER, Level.END).forEach(other -> {
            QaContext.check(WaystonesRule.crossesBorder(other, GielinorWorld.GIELINOR), "into Gielinor from " + other);
            QaContext.check(WaystonesRule.crossesBorder(GielinorWorld.GIELINOR, other), "out of Gielinor to " + other);
            Stream.of(Level.OVERWORLD, Level.NETHER, Level.END).forEach(third ->
                    QaContext.check(!WaystonesRule.crossesBorder(other, third), "from " + other + " to " + third));
        });
        QaContext.check(!WaystonesRule.crossesBorder(GielinorWorld.GIELINOR, GielinorWorld.GIELINOR), "within Gielinor");
        q.note(QaWaystones.present() ? "with Waystones, " + items.size() + " items" : "without Waystones");
    }

    static void blocks(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        //? if >=26.1 {
        boolean costs = false;
        //?} else {
        /*boolean costs = true;
        *///?}
        test.stones(WAYSTONE, WAYSTONE, true);
        test.stones(SHARESTONE, SHARESTONE, costs);
        test.stones(PORTSTONE, WAYSTONE, costs);
    }

    static void items(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        test.withItem("warp_stone");
        test.withItem("warp_scroll");
        test.stand(OVERWORLD, 5.5, 5.5, 180);
        test.everywhere("bound_scroll", WAYSTONE, true, target -> test.hand(q.server(() -> QaWaystones.bound("bound_scroll", target))),
                (from, target) -> test.useThrough());
    }

    /** With the setting for it on, a warp stone wears down, but not from a blocked warp. On 1.20.1 there is no such setting. */
    static void durability(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        boolean before = setDurability(q, true);
        try {
            for (Place from : List.of(OVERWORLD, GIELINOR)) {
                test.wearsFrom(from);
            }
        } finally {
            setDurability(q, before);
        }
    }

    private void wearsFrom(Place from) {
        Place shut = from == OVERWORLD ? GIELINOR : OVERWORLD;
        Place open = from == OVERWORLD ? NETHER : GIELINOR;
        refill();
        stand(from, 5.5, 5.5, 180);
        q.input.hold("waystones:warp_stone");
        blocked("a warp stone in " + from.name(), () -> {
            openWithItem();
            mod.choose(mod.stone(shut, WAYSTONE, 1));
        });
        QaContext.equal(wear(), 0, "the wear of a warp stone after a blocked warp in " + from.name());
        allowed("a warp stone from " + from.name(), open, QaWaystones.position(open, WAYSTONE, 2), () -> {
            openWithItem();
            mod.choose(mod.stone(open, WAYSTONE, 2));
        });
        //? if >=1.21 {
        QaContext.check(wear() > 0, "a warp from " + from.name() + " did not wear down the warp stone");
        //?} else {
        /*QaContext.equal(wear(), 0, "the wear of a warp stone, which has none in this version");
        *///?}
        q.note("wear after a warp from " + from.name() + ": " + wear());
    }

    /** Returns how that was set before. */
    private static boolean setDurability(QaContext q, boolean isOn) {
        //? if >=26.1 {
        return (boolean) q.server(() -> QaWaystones.config("rules.enableDurability", isOn));
        //?} elif >=1.21 {
        /*return (boolean) q.server(() -> QaWaystones.config("teleports.enableDurability", isOn));
        *///?} else {
        /*return isOn;
        *///?}
    }

    private int wear() {
        return q.server(() -> {
            ItemStack stone = q.player().getMainHandItem();
            QaContext.equal(QaContext.id(stone), "waystones:warp_stone", "what the player holds");
            return stone.getDamageValue();
        });
    }

    /** Another mod can neither take back that a warp is stopped nor force one across the border. */
    static void otherMods(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        q.server(() -> QaWaystones.undo(true));
        try {
            test.withItem("warp_scroll");
            //? if >=1.21 {
            if (QaWaystones.hasEntityEvent()) {
                test.forced(false);
                test.forced(true);
            } else {
                q.note("this version of Waystones has no event for forced warps");
            }
            //?}
        } finally {
            q.server(() -> QaWaystones.undo(false));
        }
    }

    //? if >=1.21 {
    private void forced(boolean async) {
        String name = async ? "a forced warp in the background" : "a forced warp";
        stand(OVERWORLD, 5.5, 5.5, 180);
        everywhere(name, WAYSTONE, false, target -> q.input.hold("waystones:warp_scroll"),
                (from, target) -> q.server(() -> QaWaystones.force(q.player(), target, async)));
        for (Place from : List.of(OVERWORLD, GIELINOR)) {
            Place to = from == OVERWORLD ? GIELINOR : OVERWORLD;
            stand(from, 5.5, 5.5, 180);
            summon("cow", from, 3.5, 5.5);
            String before = q.server(() -> company(from));
            q.server(() -> QaWaystones.force(found(from, "cow").get(0), mod.stone(to, WAYSTONE, 1), async));
            q.ticks(PATIENCE);
            QaContext.equal(q.server(() -> company(from)), before, "a cow after " + name + " from " + from.name());
            discard(from);
        }
    }
    //?}

    /** The scroll that needs no list, to the nearest waystone, and the button in the inventory. */
    static void button(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        try {
            test.stand(OVERWORLD, 5.5, 5.5, 180);
            test.everywhere("inventory button", WAYSTONE, true, target -> q.server(() -> {
                Object name = QaReflect.call(target, "getName");
                QaWaystones.config("inventoryButton.inventoryButton", name instanceof Component text ? text.getString() : name);
            }), (from, target) -> test.mod.inventoryButton());
        } finally {
            q.server(() -> QaWaystones.config("inventoryButton.inventoryButton", ""));
        }
        // Not with a stone in reach, which would open instead.
        test.stand(GIELINOR, 2.5, 5.5, 90);
        q.input.hold("waystones:return_scroll");
        test.allowed("a return scroll within Gielinor", GIELINOR, QaWaystones.position(GIELINOR, WAYSTONE, 1), test::useThrough);
        QaContext.equal(q.count("waystones:return_scroll"), 0, "return scrolls left");
        q.note("return scroll within Gielinor");
    }

    // ---- Warp plates ----

    static void plates(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        test.refill();
        test.plate(OVERWORLD, GIELINOR, 1, true);
        test.plate(OVERWORLD, NETHER, 1, false);
        test.plate(GIELINOR, OVERWORLD, 1, true);
        test.plate(GIELINOR, GIELINOR, 2, false);
        q.note("warp plates with a player and with a cow in all four directions");
    }

    /** A cow and then the player on a plate with a shard that crumbles after one warp. */
    private void plate(Place from, Place to, int plate, boolean border) {
        String what = "a plate from " + from.name() + " to " + to.name();
        BlockPos target = QaWaystones.position(to, PLATE, plate);
        stand(from, 5.5, 6.5, 180);
        q.server(() -> mod.shard(from, 1, QaWaystones.bound("crumbling_attuned_shard", mod.stone(to, PLATE, plate))));
        String shard = q.server(() -> mod.shard(from, 1));
        summon("cow", from, 5.5, 2.5);
        if (border) {
            q.ticks(PATIENCE);
            QaContext.equal(q.server(() -> found(from, "cow").get(0).blockPosition()), QaWaystones.position(from, PLATE, 1), "the cow on " + what);
        } else {
            q.waitServer("a cow after " + what, LOADING, () -> found(to, "cow").stream().anyMatch(cow -> cow.blockPosition().distSqr(target) <= 2));
            q.waitServer("the cow to be gone after " + what, 40, () -> from == to || found(from, "cow").isEmpty());
            QaContext.equal(q.server(() -> mod.shard(from, 1)), "empty", "the shard that a cow used");
            q.server(() -> mod.shard(from, 1, QaWaystones.bound("crumbling_attuned_shard", mod.stone(to, PLATE, plate))));
        }
        discard(from);
        discard(to);
        q.ticks(25);
        QaContext.equal(q.server(() -> mod.shard(from, 1)), shard, "the shard in " + what);
        if (border) {
            stand(from, 5.5, 2.5, 180);
            blocked("standing on " + what, () -> {
            });
            QaContext.equal(q.server(() -> mod.shard(from, 1)), shard, "the shard in " + what + " after the player");
        } else {
            allowed("standing on " + what, to, target, () -> q.cmd(String.format(Locale.ROOT, "tp @s %d.5 %d %d.5",
                    from.at(5, 2).getX(), from.at(5, 2).getY(), from.at(5, 2).getZ())));
            q.waitServer("the shard to crumble in " + what, 40, () -> {
                try {
                    return mod.shard(from, 1).equals("empty");
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
        }
        q.server(() -> mod.shard(from, 1, ItemStack.EMPTY));
    }

    // ---- Company ----

    /** A mob with no will of its own. */
    private void summon(String type, Place place, double x, double z) {
        BlockPos corner = place.corner();
        q.cmd(String.format(Locale.ROOT, "execute in %s run summon %s %.2f %d %.2f {Tags:[\"%s\"],PersistenceRequired:1b}", dimension(place), type,
                corner.getX() + x, corner.getY() + 1, corner.getZ() + z, TAG));
        q.server(() -> {
            for (Entity mob : found(place, type)) {
                ((GoalSelector) QaReflect.get(mob, "goalSelector")).removeAllGoals(goal -> true);
            }
        });
    }

    private List<Mob> found(Place place, String type) {
        return mod.level(place).getEntitiesOfClass(Mob.class, new AABB(place.corner()).inflate(24),
                mob -> QaServerCompat.entityTags(mob).contains(TAG)
                        && BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath().equals(type));
    }

    private void discard(Place place) {
        q.server(() -> List.of("cow", "pig", "wolf").forEach(type -> found(place, type).forEach(Entity::discard)));
    }

    /** Where everybody is, who rides whom and who is on the lead. */
    private String company(Place place) {
        StringBuilder text = new StringBuilder();
        for (String type : List.of("cow", "pig", "wolf")) {
            for (Mob mob : found(place, type)) {
                text.append(type).append(' ').append(mob.getId()).append(" at ").append(mob.blockPosition().toShortString())
                        .append(mob.getLeashHolder() == q.player() ? " on the lead" : "")
                        .append(mob.hasPassenger(q.player()) ? " with the player on it" : "").append("; ");
            }
        }
        return text.toString();
    }

    static void company(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        Object before = setPets(q, "ENABLED");
        try {
            test.companyStays();
        } finally {
            setPets(q, before);
        }
    }

    /** What the setting for pets was before. 1.20.1 has none, and there they never come along. */
    private static Object setPets(QaContext q, Object setting) {
        //? if >=26.1 {
        return q.server(() -> QaWaystones.config("rules.transportPets", setting));
        //?} elif >=1.21 {
        /*return q.server(() -> QaWaystones.config("teleports.transportPets", setting));
        *///?} else {
        /*return setting;
        *///?}
    }

    private void companyStays() {
        //? if >=1.21 {
        boolean pets = true;
        //?} else {
        /*boolean pets = false;
        *///?}
        for (Place from : List.of(OVERWORLD, GIELINOR)) {
            Place to = from == OVERWORLD ? GIELINOR : OVERWORLD;
            together(from);
            String before = q.server(() -> company(from));
            QaContext.check(before.contains("on the lead") && before.contains("with the player on it"), "the company is " + before);
            blocked("riding a pig with a cow and a wolf from " + from.name(), () -> {
                openWithItem();
                mod.choose(mod.stone(to, WAYSTONE, 1));
            });
            QaContext.equal(q.server(() -> company(from)), before, "the company in " + from.name());
            ridingOnto(from, to);
        }
        // Between other dimensions they still come along.
        together(OVERWORLD);
        allowed("a warp with company", NETHER, QaWaystones.position(NETHER, WAYSTONE, 1), () -> {
            openWithItem();
            mod.choose(mod.stone(NETHER, WAYSTONE, 1));
        });
        q.waitServer("the cow in the Nether", 100, () -> !found(NETHER, "cow").isEmpty());
        QaContext.equal(q.server(() -> found(NETHER, "wolf").size()), pets ? 1 : 0, "wolves in the Nether");
        q.note("in the Nether: " + q.server(() -> company(NETHER)));
        discard(NETHER);
        discard(OVERWORLD);
        q.server(() -> q.player().stopRiding());
    }

    /** The player on a pig, with a cow on the lead and a wolf of their own. */
    private void together(Place place) {
        discard(place);
        refill();
        stand(place, 5.5, 5.5, 180);
        q.input.hold("waystones:warp_scroll");
        summon("pig", place, 5.5, 5.5);
        summon("cow", place, 3.5, 5.5);
        summon("wolf", place, 6.5, 6.5);
        q.server(() -> {
            found(place, "cow").get(0).setLeashedTo(q.player(), true);
            ((TamableAnimal) found(place, "wolf").get(0)).tame(q.player());
            QaContext.check(ride(found(place, "pig").get(0)), "the player cannot ride the pig");
        });
        q.waitClient("the player on the pig", 40, () -> q.mc.player.getVehicle() != null);
        q.input.settle();
    }

    private boolean ride(Entity mount) {
        //? if >=26.1 {
        return q.player().startRiding(mount, true, true);
        //?} else {
        /*return q.player().startRiding(mount, true);
        *///?}
    }

    /** A plate under the pig that the player rides. */
    private void ridingOnto(Place from, Place to) {
        q.server(() -> {
            q.player().stopRiding();
            mod.shard(from, 1, QaWaystones.bound("crumbling_attuned_shard", mod.stone(to, PLATE, 1)));
        });
        discard(from);
        stand(from, 5.5, 4.5, 180);
        q.server(() -> q.player().getInventory().clearContent());
        summon("pig", from, 5.5, 2.5);
        q.server(() -> QaContext.check(ride(found(from, "pig").get(0)), "the player cannot ride the pig on the plate"));
        q.waitClient("the player on the pig on the plate", 40, () -> q.mc.player.getVehicle() != null);
        String before = q.server(() -> company(from));
        blocked("riding a pig onto a plate in " + from.name(), () -> {
        });
        QaContext.equal(q.server(() -> company(from)), before, "the pig on the plate in " + from.name());
        q.server(() -> {
            QaContext.equal(mod.shard(from, 1), "1x waystones:crumbling_attuned_shard", "the shard under the pig");
            mod.shard(from, 1, ItemStack.EMPTY);
            q.player().stopRiding();
        });
        discard(from);
    }

    // ---- Portals ----

    static void portals(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        //? if >=1.21 {
        if (!QaWaystones.hasMenuEvent()) {
            // Old versions: a scroll has no list to shorten, or there is no scroll. The portal tests need both.
            q.note("this version of Waystones cannot shorten a portal scroll's list");
            return;
        }
        test.portalScroll();
        test.openAcross();
        test.oldPortal();
        test.returnPortal();
        //?} else {
        /*QaContext.check(BuiltInRegistries.ITEM.stream().noneMatch(item -> BuiltInRegistries.ITEM.getKey(item).toString()
                .equals(WaystonesRule.PORTAL_SCROLL)), "this version of Waystones has portals now");
        q.note("no portals in this version of Waystones");
        *///?}
    }

    //? if >=1.21 {
    private void portalScroll() {
        for (Place place : List.of(OVERWORLD, GIELINOR)) {
            Place shut = place == OVERWORLD ? GIELINOR : OVERWORLD;
            Place open = place == OVERWORLD ? NETHER : GIELINOR;
            refill();
            stand(place, 5.5, 5.5, 90);
            q.input.hold(WaystonesRule.PORTAL_SCROLL);
            q.client(() -> q.mc.gui.getChat().clearMessages(true));
            openWithItem();
            List<UUID> offered = mod.offered();
            UUID beyond = q.server(() -> QaWaystones.uid(mod.stone(shut, WAYSTONE, 1)));
            UUID near = q.server(() -> QaWaystones.uid(mod.stone(open, WAYSTONE, 2)));
            QaContext.check(!offered.contains(beyond) && offered.contains(near), "a portal scroll in " + place.name() + " offers " + offered);
            QaContext.check(q.client(() -> QaReflect.get(q.mc.gui.getChat(), "allMessages").toString()).contains(MESSAGE + "portal"),
                    "nothing says why the list is shorter");
            // Not even a client that asks for it gets one.
            mod.choose(mod.stone(shut, WAYSTONE, 1));
            q.ticks(10);
            QaContext.equal(q.server(() -> portal(place)), null, "a portal across the border");
            QaContext.equal(q.count(WaystonesRule.PORTAL_SCROLL), 1, "portal scrolls after asking for one across the border");
            q.input.closeScreen();
            openWithItem();
            mod.choose(mod.stone(open, WAYSTONE, 2));
            q.waitServer("a portal in " + place.name(), 40, () -> portal(place) != null);
            QaContext.equal(q.count(WaystonesRule.PORTAL_SCROLL), 0, "portal scrolls after opening one");
            allowed("a portal from " + place.name(), open, QaWaystones.position(open, WAYSTONE, 2), () -> enter(place));
            q.note("portal scroll in " + place.name());
            shutPortal(place);
        }
    }

    /** A list that is open while its reader crosses the border offers the wrong side, but the server closes it at once. */
    private void openAcross() {
        for (Place from : List.of(OVERWORLD, GIELINOR)) {
            Place to = from == OVERWORLD ? GIELINOR : OVERWORLD;
            refill();
            stand(from, 5.5, 5.5, 90);
            q.input.hold(WaystonesRule.PORTAL_SCROLL);
            openWithItem();
            BlockPos corner = to.corner();
            boolean open = q.server(() -> {
                q.cmd(String.format(Locale.ROOT, "execute in %s run tp @s %d.5 %d %d.5", dimension(to), corner.getX() + 5, corner.getY() + 1,
                        corner.getZ() + 5));
                QaContext.equal(q.player().level().dimension(), to.dimension(), "where the reader is");
                return QaWaystones.isMenu(q.player().containerMenu);
            });
            QaContext.check(!open, "the list from " + from.name() + " is still open in " + to.name());
            stand(to, 5.5, 5.5, 90);
            QaContext.equal(q.count(WaystonesRule.PORTAL_SCROLL), 1, "portal scrolls after crossing the border with the list open");
        }
        q.note("a list open across the border");
    }

    private BlockPos portal(Place place) {
        for (BlockPos pos : BlockPos.betweenClosed(place.at(0, 0), place.at(10, 10))) {
            if (QaWaystones.blockId(mod.level(place), pos).equals("waystones:warp_portal")) {
                return pos.immutable();
            }
        }
        return null;
    }

    private void enter(Place place) {
        BlockPos pos = q.server(() -> portal(place));
        QaContext.check(pos != null, "no portal in " + place.name());
        q.cmd(String.format(Locale.ROOT, "tp @s %d.5 %d %d.5", pos.getX(), pos.getY(), pos.getZ()));
    }

    private void shutPortal(Place place) {
        q.server(() -> {
            BlockPos pos = portal(place);
            if (pos != null) {
                mod.level(place).setBlockAndUpdate(pos.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                mod.level(place).setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
        });
    }

    /** One that leads across the border all the same, such as from before this rule. */
    private void oldPortal() {
        for (Place place : List.of(OVERWORLD, GIELINOR)) {
            Place shut = place == OVERWORLD ? GIELINOR : OVERWORLD;
            stand(place, 5.5, 5.5, 90);
            q.server(() -> QaContext.check((boolean) QaWaystones.invoke("net.blay09.mods.waystones.core.WarpPortalManager", "spawnPortal",
                    q.player(), mod.stone(shut, WAYSTONE, 1)), "no space for a portal"));
            q.ticks(5);
            enter(place);
            q.input.settle();
            blocked("an old portal in " + place.name(), () -> {
            });
            stand(place, 5.5, 5.5, 90);
            shutPortal(place);
        }
        q.note("portals that already lead across the border");
    }

    /** After a portal, a return scroll leads back to that one for a while, wherever the player has gone since. */
    private void returnPortal() {
        refill();
        stand(OVERWORLD, 5.5, 5.5, 90);
        q.input.hold(WaystonesRule.PORTAL_SCROLL);
        openWithItem();
        mod.choose(mod.stone(NETHER, WAYSTONE, 2));
        q.waitServer("a portal to return to", 40, () -> portal(OVERWORLD) != null);
        BlockPos portal = q.server(() -> portal(OVERWORLD));
        allowed("a portal to return to", NETHER, QaWaystones.position(NETHER, WAYSTONE, 2), () -> enter(OVERWORLD));
        stand(GIELINOR, 5.5, 5.5, 180);
        q.input.hold("waystones:return_scroll");
        blocked("a return scroll out of Gielinor", this::useThrough);
        stand(NETHER, 5.5, 5.5, 180);
        refill();
        allowed("a return scroll from the Nether", OVERWORLD, portal, this::useThrough);
        QaContext.equal(q.count("waystones:return_scroll"), 0, "return scrolls left");
        shutPortal(OVERWORLD);
        q.note("return scroll to a portal, across the border and not");
    }
    //?}

    // ---- The Chronicle ----

    static void chronicle(QaContext q) {
        WaystonesTests test = start(q);
        if (test == null) {
            return;
        }
        HomeTeleportData.SavedReturn way = new HomeTeleportData.SavedReturn("minecraft:overworld", 0.5, -60, 0.5, 0, 0);
        test.refill();
        test.besideStone(GIELINOR, WAYSTONE);
        q.server(() -> HomeTeleportService.data(q.player()).setReturnPoint(way));
        try {
            Way stone = test.through(WAYSTONE);
            test.blocked("a waystone out of Gielinor", () -> stone.go(GIELINOR, test.mod.stone(OVERWORLD, WAYSTONE, 1)));
            QaContext.equal(q.server(() -> HomeTeleportService.data(q.player()).returnPoint()), way, "the way back after a blocked warp");
            test.allowed("a waystone within Gielinor", GIELINOR, QaWaystones.position(GIELINOR, WAYSTONE, 2),
                    () -> stone.go(GIELINOR, test.mod.stone(GIELINOR, WAYSTONE, 2)));
            QaContext.equal(q.server(() -> HomeTeleportService.data(q.player()).returnPoint()), way, "the way back after a warp within Gielinor");
            q.note("the Chronicle's way back is kept");
        } finally {
            q.server(() -> HomeTeleportService.data(q.player()).setReturnPoint(null));
        }
    }
}
