package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.world.GielinorWorld;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The Waystones mod as the tests use it: a room full of its stones in three dimensions, and what its screens send. That mod is only
 * there if gradle/qa.gradle was asked for it, so everything of it goes by name.
 */
final class QaWaystones {
    /** What gradle/qa.gradle calls a run with this mod. */
    static final String MODE = "waystones";
    static final String WAYSTONE = "waystone";
    static final String SHARESTONE = "sharestone";
    static final String PORTSTONE = "portstone";
    static final String PLATE = "warp_plate";
    static final Place OVERWORLD = new Place(Level.OVERWORLD, new BlockPos(66, QaServerContext.FLOOR, 66));
    static final Place NETHER = new Place(Level.NETHER, new BlockPos(66, 100, 66));
    static final Place GIELINOR = new Place(GielinorWorld.GIELINOR, new BlockPos(66, 200, 66));

    private static final String ROOT = "net.blay09.mods.waystones.";
    private static final String MANAGER = ROOT + "core.PlayerWaystoneManager";
    private static final int SIZE = 10;
    private static final int HEIGHT = 6;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    //? if >=26.1 {
    private static final String BALM = "net.blay09.mods.balm.Balm";
    private static final String NETWORKING = "networking";
    private static final String SELECT = "ServerboundSelectWaystonePacket";
    private static final List<String> EVENTS = List.of(ROOT + "api.event.WaystoneTeleportEvent$Before",
            ROOT + "api.event.WaystoneTeleportEntityEvent$Pre");
    private static final String BLOCK_OF_WAYSTONE = "waystones:andesite_waystone";
    private static final String BLOCK_OF_SHARESTONE = "waystones:amethyst_sharestone";
    private static final String BLOCK_OF_PORTSTONE = "waystones:portstone";
    //?} elif >=1.21 {
    /*private static final String BALM = "net.blay09.mods.balm.api.Balm";
    private static final String NETWORKING = "getNetworking";
    private static final String SELECT = "SelectWaystoneMessage";
    private static final String BLOCK_OF_WAYSTONE = "waystones:waystone";
    private static final List<String> EVENTS = List.of(ROOT + "api.event.WaystoneTeleportEvent$Pre",
            ROOT + "api.event.WaystoneTeleportEntityEvent$Pre");
    private static final String BLOCK_OF_SHARESTONE = "waystones:red_sharestone";
    private static final String BLOCK_OF_PORTSTONE = "waystones:white_portstone";
    *///?} else {
    /*private static final String BALM = "net.blay09.mods.balm.api.Balm";
    private static final String NETWORKING = "getNetworking";
    private static final String SELECT = "SelectWaystoneMessage";
    private static final String BLOCK_OF_WAYSTONE = "waystones:waystone";
    private static final List<String> EVENTS = List.of(ROOT + "api.WaystoneTeleportEvent$Pre");
    private static final String BLOCK_OF_SHARESTONE = "waystones:sharestone";
    private static final String BLOCK_OF_PORTSTONE = "waystones:portstone";
    *///?}

    /** A closed room of stone with a glowing floor, of which this is the lowest corner inside. */
    record Place(ResourceKey<Level> dimension, BlockPos corner) {
        BlockPos at(int x, int z) {
            return corner.offset(x, 1, z);
        }

        String name() {
            return QaServerCompat.path(dimension);
        }
    }

    /** Where a stone is in each room. There are two of all but the portstone, which nobody can travel to. */
    private enum Spot {
        WAYSTONE_1(WAYSTONE, 2, 2), WAYSTONE_2(WAYSTONE, 8, 2), SHARESTONE_1(SHARESTONE, 2, 8), SHARESTONE_2(SHARESTONE, 8, 8),
        PORTSTONE_1(PORTSTONE, 5, 8), PLATE_1(PLATE, 5, 2), PLATE_2(PLATE, 8, 5);

        final String kind;
        final int x;
        final int z;

        Spot(String kind, int x, int z) {
            this.kind = kind;
            this.x = x;
            this.z = z;
        }
    }

    private final QaContext q;
    private final Map<String, Object> stones = new HashMap<>();

    QaWaystones(QaContext q) {
        this.q = q;
    }

    static boolean present() {
        try {
            Class.forName(ROOT + "api.WaystonesAPI", false, QaWaystones.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    // ---- The rooms ----

    void build() {
        for (Place place : List.of(OVERWORLD, NETHER, GIELINOR)) {
            q.server(() -> build(place));
        }
        q.server(() -> {
            for (Place place : List.of(OVERWORLD, NETHER, GIELINOR)) {
                activate(stone(place, WAYSTONE, 1));
                activate(stone(place, WAYSTONE, 2));
            }
            invoke(ROOT + "core.WaystoneSyncManager", "sendActivatedWaystones", q.player());
        });
    }

    ServerLevel level(Place place) {
        return q.minecraftServer().getLevel(place.dimension());
    }

    private void build(Place place) throws ReflectiveOperationException {
        ServerLevel level = level(place);
        // So that whoever arrives without the player is there to be found.
        level.setChunkForced(place.corner().getX() >> 4, place.corner().getZ() >> 4, true);
        boolean built = blockId(level, place.at(Spot.WAYSTONE_1.x, Spot.WAYSTONE_1.z)).equals(BLOCK_OF_WAYSTONE);
        if (!built) {
            clear(level, place.corner());
        }
        for (Spot spot : Spot.values()) {
            BlockPos pos = place.at(spot.x, spot.z);
            if (!built) {
                put(level, pos, block(spot.kind));
            }
            if (!spot.kind.equals(PORTSTONE)) {
                Object stone = QaReflect.call(level.getBlockEntity(pos), "getWaystone");
                String key = key(place, spot.kind, spot.name().endsWith("1") ? 1 : 2);
                //? if >=1.21 {
                QaReflect.call(stone, "setName", Component.literal(key));
                //?} else {
                /*QaReflect.call(stone, "setName", key);
                *///?}
                stones.put(key, stone);
            }
        }
    }

    private static void clear(ServerLevel level, BlockPos corner) {
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-1, 0, -1), corner.offset(SIZE + 1, HEIGHT, SIZE + 1))) {
            BlockPos in = pos.subtract(corner);
            boolean wall = in.getX() < 0 || in.getX() > SIZE || in.getZ() < 0 || in.getZ() > SIZE || in.getY() == HEIGHT;
            level.setBlock(pos, (wall ? Blocks.STONE : in.getY() == 0 ? Blocks.GLOWSTONE : Blocks.AIR).defaultBlockState(), QUIETLY);
        }
    }

    private static Block block(String kind) {
        String id = switch (kind) {
            case WAYSTONE -> BLOCK_OF_WAYSTONE;
            case SHARESTONE -> BLOCK_OF_SHARESTONE;
            case PORTSTONE -> BLOCK_OF_PORTSTONE;
            default -> "waystones:" + kind;
        };
        return BuiltInRegistries.BLOCK.stream().filter(block -> BuiltInRegistries.BLOCK.getKey(block).toString().equals(id)).findFirst()
                .orElseThrow(() -> new QaServerContext.QaFailure("no block " + id));
    }

    /** As a player puts it, but by nobody, so that its settings do not open. */
    private static void put(ServerLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        }
        level.setBlock(pos, state, Block.UPDATE_ALL);
        block.setPlacedBy(level, pos, state, null, ItemStack.EMPTY);
    }

    static String blockId(ServerLevel level, BlockPos pos) {
        return QaServerContext.id(level.getBlockState(pos));
    }

    private static String key(Place place, String kind, int number) {
        return place.name() + " " + kind + " " + number;
    }

    Object stone(Place place, String kind, int number) {
        Object stone = stones.get(key(place, kind, number));
        QaServerContext.check(stone != null, "no " + key(place, kind, number));
        return stone;
    }

    static BlockPos position(Place place, String kind, int number) {
        for (Spot spot : Spot.values()) {
            if (spot.kind.equals(kind) && spot.name().endsWith(String.valueOf(number))) {
                return place.at(spot.x, spot.z);
            }
        }
        throw new QaServerContext.QaFailure("no spot for " + kind + " " + number);
    }

    // ---- Reflection. Call the rest inside server(...), except for what says otherwise. ----

    /** Calls a static method by its name and what it is given. */
    static Object invoke(String type, String name, Object... args) throws ReflectiveOperationException {
        for (Method method : Class.forName(type).getDeclaredMethods()) {
            if (method.getName().equals(name) && fits(method.getParameterTypes(), args)) {
                method.setAccessible(true);
                return method.invoke(null, args);
            }
        }
        throw new NoSuchMethodException(type + "." + name);
    }

    private static boolean fits(Class<?>[] types, Object[] args) {
        if (types.length != args.length) {
            return false;
        }
        for (int i = 0; i < args.length; i++) {
            if (!types[i].isPrimitive() && !types[i].isInstance(args[i])) {
                return false;
            }
        }
        return true;
    }

    static UUID uid(Object stone) throws ReflectiveOperationException {
        return (UUID) QaReflect.call(stone, "getWaystoneUid");
    }

    private void activate(Object stone) throws ReflectiveOperationException {
        if (!(boolean) invoke(MANAGER, "isWaystoneActivated", q.player(), stone)) {
            invoke(MANAGER, "activateWaystone", q.player(), stone);
        }
    }

    /** One of the settings of that mod, as "group.name". An enum's value goes by its name. Returns what it was before. */
    static Object config(String path, Object value) throws ReflectiveOperationException {
        String[] parts = path.split("\\.");
        Object group = QaReflect.get(invoke(ROOT + "config.WaystonesConfig", "getActive"), parts[0]);
        Object old = QaReflect.get(group, parts[1]);
        Object wanted = value;
        if (old instanceof Enum<?> constant) {
            for (Object other : constant.getDeclaringClass().getEnumConstants()) {
                wanted = other.toString().equals(value) ? other : wanted;
            }
        }
        QaReflect.set(group, parts[1], wanted);
        return old;
    }

    /** Whether villages get waystones: "DISABLED", "REGULAR" or "FREQUENT". 1.20.1 has two settings for that. */
    static void villages(String setting) throws ReflectiveOperationException {
        //? if >=1.21 {
        config("worldGen.spawnInVillages", setting);
        //?} else {
        /*config("worldGen.spawnInVillages", !setting.equals("DISABLED"));
        config("worldGen.forceSpawnInVillages", setting.equals("FREQUENT"));
        *///?}
    }

    /** What that mod does to vanilla's villages when a server starts. */
    static void setUpVillages(ServerLevel level) throws ReflectiveOperationException {
        invoke(ROOT + "worldgen.ModWorldGen", "setupDynamicRegistries", level.registryAccess());
    }

    /** With the usual settings, 1.20.1 has no cost for most warps. */
    static void costs() throws ReflectiveOperationException {
        //? if <1.21 {
        /*for (String kind : List.of("warpStone", "waystone", "sharestone", "portstone", "inventoryButton")) {
            config("xpCost." + kind + "XpCostMultiplier", 1.0);
        }
        *///?}
    }

    /** All that a player waits for before the next warp. */
    static String cooldowns(ServerPlayer player) throws ReflectiveOperationException {
        //? if >=26.1 {
        Object cooldowns = invoke("net.blay09.mods.shogi.common.effect.server.cooldown.ShogiCooldowns", "get", player);
        return QaReflect.call(cooldowns, "getCooldownIds").toString();
        //?} elif >=1.21 {
        /*return invoke(MANAGER, "getCooldowns", player).toString();
        *///?} else {
        /*return invoke(MANAGER, "getWarpStoneCooldownUntil", player) + ", " + invoke(MANAGER, "getInventoryButtonCooldownUntil", player);
        *///?}
    }

    static void endCooldowns(ServerPlayer player) throws ReflectiveOperationException {
        //? if >=26.1 {
        QaReflect.call(invoke("net.blay09.mods.shogi.common.effect.server.cooldown.ShogiCooldowns", "get", player), "resetAllCooldowns");
        //?} elif >=1.21 {
        /*invoke(MANAGER, "resetCooldowns", player);
        *///?} else {
        /*invoke(MANAGER, "setWarpStoneCooldownUntil", player, 0L);
        invoke(MANAGER, "setInventoryButtonCooldownUntil", player, 0L);
        *///?}
    }

    /** A new item of that mod that leads to a stone. */
    static ItemStack bound(String item, Object stone) throws ReflectiveOperationException {
        ItemStack stack = BuiltInRegistries.ITEM.stream().filter(other -> BuiltInRegistries.ITEM.getKey(other).toString().equals("waystones:" + item))
                .findFirst().map(ItemStack::new).orElseThrow(() -> new QaServerContext.QaFailure("no item " + item));
        invoke(ROOT + "api.WaystonesAPI", "setBoundWaystone", stack, stone);
        return stack;
    }

    /** Puts a shard into a warp plate, and nothing else. */
    void shard(Place place, int plate, ItemStack stack) throws ReflectiveOperationException {
        BlockEntity entity = level(place).getBlockEntity(position(place, PLATE, plate));
        if (entity instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                container.setItem(slot, slot == 0 ? stack : ItemStack.EMPTY);
            }
        } else {
            QaReflect.call(entity, "setShardItem", stack);
        }
    }

    String shard(Place place, int plate) throws ReflectiveOperationException {
        BlockEntity entity = level(place).getBlockEntity(position(place, PLATE, plate));
        return QaServerContext.describe(entity instanceof Container container ? container.getItem(0)
                : (ItemStack) QaReflect.call(entity, "getShardItem"));
    }

    // ---- What other mods do ----

    /** Set while a listener that comes before ours lets every warp go again. */
    private static final AtomicBoolean UNDOING = new AtomicBoolean();
    private static final AtomicBoolean LISTENING = new AtomicBoolean();

    /** Lets another mod take back that a warp is stopped, at all of Balm's priorities but the last. The listener stays for good, but idle. */
    static void undo(boolean undoing) throws ReflectiveOperationException {
        UNDOING.set(undoing);
        if (!undoing || !LISTENING.compareAndSet(false, true)) {
            return;
        }
        for (String event : EVENTS) {
            Class<?> type;
            try {
                type = Class.forName(event);
            } catch (ClassNotFoundException e) {
                continue; // Older versions lack one.
            }
            Consumer<Object> undo = warp -> {
                if (UNDOING.get()) {
                    letGo(warp);
                }
            };
            //? if >=26.1 {
            for (String phase : List.of("DEFAULT", "LOW", "HIGHEST")) {
                Object id = Class.forName("net.blay09.mods.balm.platform.event.EventPhases").getField(phase).get(null);
                QaReflect.call(type.getField("EVENT").get(null), "register", id, undo);
            }
            //?} else {
            /*for (String name : List.of("Lowest", "Normal", "Highest")) {
                Object priority = Class.forName("net.blay09.mods.balm.api.event.EventPriority").getField(name).get(null);
                QaReflect.call(invoke(BALM, "getEvents"), "onEvent", type, undo, priority);
            }
            *///?}
        }
    }

    private static void letGo(Object warp) {
        try {
            warp.getClass().getMethod("setCanceled", boolean.class).invoke(warp, false);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    //? if >=1.21 {
    /** Whether this version tells about each traveller, which is all that a forced warp comes by. */
    static boolean hasEntityEvent() {
        try {
            Class.forName(ROOT + "api.event.WaystoneTeleportEntityEvent", false, QaWaystones.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** Whether this version lets the list of a portal scroll be shortened. */
    static boolean hasMenuEvent() {
        try {
            Class.forName(ROOT + "api.event.BuildWaystoneSelectionMenuEvent", false, QaWaystones.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** A warp that asks nobody and costs nothing, which only other mods can start. */
    static void force(Entity traveller, Object stone, boolean async) throws ReflectiveOperationException {
        Object warp = invoke(ROOT + "api.WaystonesAPI", "createUnboundTeleportContext", traveller, stone);
        invoke(ROOT + "api.WaystonesAPI", async ? "forceTeleportAsync" : "forceTeleport", warp);
    }
    //?}

    // ---- What the screens of that mod do. Call these from the test's own thread. ----

    /** Waits until the list of waystones is open on both sides. */
    void waitForMenu() {
        q.waitClient("the list of waystones", 100, () -> q.mc.screen != null && isMenu(q.mc.player.containerMenu));
        QaServerContext.check(q.server(() -> isMenu(q.player().containerMenu)), "the server has no list of waystones open");
    }

    static boolean isMenu(Object menu) {
        return menu.getClass().getName().equals(ROOT + "menu.WaystoneSelectionMenu");
    }

    /** What the server offers in the open list. */
    List<UUID> offered() {
        return q.server(() -> {
            List<UUID> found = new ArrayList<>();
            for (Object stone : (Collection<?>) QaReflect.call(q.player().containerMenu, "getWaystones")) {
                found.add(uid(stone));
            }
            return found;
        });
    }

    /** What a click on a waystone in the list sends. */
    void choose(Object stone) {
        q.client(() -> send(Class.forName(ROOT + "network.message." + SELECT).getConstructor(UUID.class).newInstance(uid(stone))));
        q.input.settle();
    }

    /** What the button in the inventory sends. */
    void inventoryButton() {
        q.client(() -> {
            //? if >=26.1 {
            send(Class.forName(ROOT + "network.message.ServerboundInventoryButtonPacket").getField("INSTANCE").get(null));
            //?} else {
            /*send(Class.forName(ROOT + "network.message.InventoryButtonMessage").getConstructor().newInstance());
            *///?}
        });
        q.input.settle();
    }

    private static void send(Object message) throws ReflectiveOperationException {
        QaReflect.call(invoke(BALM, NETWORKING), "sendToServer", message);
    }
}
