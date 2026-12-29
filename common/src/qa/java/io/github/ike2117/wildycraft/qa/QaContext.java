package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * What a test can do: run code on the client or server thread, run commands, wait for conditions, check results and
 * take screenshots. Player input lives in {@link QaInput}. Every wait is bounded by the test's time limit.
 */
final class QaContext {
    /** A failed check or wait; its message becomes the test's result detail. */
    static final class QaFailure extends RuntimeException {
        QaFailure(String message) {
            super(message);
        }
    }

    @FunctionalInterface
    interface Action {
        void run() throws Exception;
    }

    /** Loading takes real time, in which many ticks pass. The test's deadline is the real limit. */
    private static final int LOADING_TICKS = 6_000;

    final QaClientRuntime runtime;
    final Minecraft mc;
    final QaSpec spec;
    final QaInput input;
    private final List<String> notes = new ArrayList<>();
    private final List<String> screenshots = new ArrayList<>();

    QaContext(QaClientRuntime runtime) {
        this.runtime = runtime;
        this.mc = runtime.mc;
        this.spec = runtime.spec;
        this.input = new QaInput(this);
    }

    // ---- Threads and waiting ----

    <T> T client(Callable<T> action) {
        return runtime.onClient(action);
    }

    void client(Action action) {
        runtime.onClient(() -> {
            action.run();
            return null;
        });
    }

    <T> T server(Callable<T> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        check(server != null, "no integrated server");
        if (server.isSameThread()) {
            try {
                return action.call();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        AtomicBoolean begun = new AtomicBoolean();
        CompletableFuture<T> future = server.submit(() -> {
            begun.set(true);
            try {
                return action.call();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        return runtime.awaitServer(future, begun::get);
    }

    void server(Action action) {
        server(() -> {
            action.run();
            return null;
        });
    }

    void ticks(int count) {
        runtime.waitTicks(count);
    }

    /** Waits, checking once per client tick on the client thread, until {@code check} holds. */
    void waitClient(String what, int maxTicks, BooleanSupplier check) {
        long until = runtime.ticks() + maxTicks;
        while (!client(check::getAsBoolean)) {
            if (runtime.ticks() > until) {
                throw new QaFailure("Timed out after " + maxTicks + " ticks waiting for " + what + " (screen: "
                        + client(() -> mc.screen == null ? "none" : mc.screen.getClass().getSimpleName() + " \""
                        + mc.screen.getTitle().getString() + "\"") + ")");
            }
        }
    }

    /**
     * Runs steps of a test during which nobody looks at the screen. One frame per tick is due then, and one in four of
     * those is drawn, as while {@link #ticks} pass. Frames that come after this are all drawn again.
     */
    void unseen(Runnable steps) {
        runtime.clock.unseen(true);
        try {
            steps.run();
        } finally {
            runtime.clock.unseen(false);
        }
    }

    /** The same while only the server matters, for longer: hardly any frame is drawn. Every tick still takes place, on the client as well. */
    void unattended(Runnable steps) {
        runtime.clock.rare(true);
        try {
            unseen(steps);
        } finally {
            runtime.clock.rare(false);
        }
    }

    /**
     * Waits for the game to load its resources again. Behind its loading screen it draws the whole world, which nobody looks at and
     * which only takes the processors from the loading, so hardly any frame is drawn. All that come after are.
     */
    void waitForResources(BooleanSupplier check) {
        unattended(() -> waitClient("the resources", LOADING_TICKS, check));
    }

    /** Waits, checking once per client tick on the server thread, until {@code check} holds. */
    void waitServer(String what, int maxTicks, BooleanSupplier check) {
        long until = runtime.ticks() + maxTicks;
        while (!server(check::getAsBoolean)) {
            if (runtime.ticks() > until) {
                throw new QaFailure("Timed out after " + maxTicks + " ticks waiting for " + what);
            }
            ticks(1);
        }
    }

    /**
     * Runs an action that makes the mod log a problem on purpose. Call inside server(...). qa/runner/logscan.py allows
     * the messages it lists under this name on the server thread between the two markers, and nothing else.
     */
    static void expectLog(String name, Action action) throws Exception {
        String token = UUID.randomUUID().toString();
        WildycraftMod.LOGGER.info("QA expect begin {} {}", name, token);
        try {
            action.run();
        } finally {
            WildycraftMod.LOGGER.info("QA expect end {} {}", name, token);
        }
    }

    // ---- Commands ----

    /** Runs each command as the player with operator rights; any command that reports a failure fails the test. */
    void cmd(String... commands) {
        server(() -> {
            ServerPlayer player = player();
            for (String command : commands) {
                List<String> failures = new ArrayList<>();
                CommandSource capture = new CommandSource() {
                    @Override
                    public void sendSystemMessage(Component message) {
                        failures.add(message.getString());
                    }

                    @Override
                    public boolean acceptsSuccess() {
                        return false;
                    }

                    @Override
                    public boolean acceptsFailure() {
                        return true;
                    }

                    @Override
                    public boolean shouldInformAdmins() {
                        return false;
                    }
                };
                mc.getSingleplayerServer().getCommands().performPrefixedCommand(player.createCommandSourceStack().withSource(capture),
                        command);
                if (!failures.isEmpty()) {
                    throw new QaFailure("/" + command + " failed: " + String.join("; ", failures));
                }
            }
        });
    }

    /** Switches game mode and waits until the client has switched too. */
    void gameMode(GameType mode) {
        cmd("gamemode " + mode.getName());
        waitClient("game mode " + mode.getName(), 40, () -> mc.gameMode.getPlayerMode() == mode);
    }

    /** Sets a block like /setblock; setting the block that is already there is not a failure. */
    void setblock(int x, int y, int z, String block) {
        try {
            cmd("setblock " + x + " " + y + " " + z + " " + block);
        } catch (QaFailure e) {
            if (!e.getMessage().contains("Could not set the block")) {
                throw e;
            }
        }
    }

    /** Removes item entities near the arena, on the server. */
    void clearDrops() {
        server(() -> level().getEntitiesOfClass(ItemEntity.class, new AABB(-40, -70, -40, 40, -20, 40))
                .forEach(Entity::discard));
    }

    /**
     * Removes every non-player entity near the arena on the server and waits until the client has removed them too,
     * so that an old mob cannot block the crosshair.
     */
    void discardMobs() {
        AABB box = new AABB(-40, -70, -40, 40, -20, 40);
        List<Integer> ids = server(() -> {
            List<Entity> found = level().getEntities((Entity) null, box, entity -> !(entity instanceof Player));
            found.forEach(Entity::discard);
            return found.stream().map(Entity::getId).toList();
        });
        waitClient("entities " + ids + " removed on the client", 40,
                () -> ids.stream().allMatch(id -> mc.level.getEntity(id) == null));
    }

    /** Empties the player's inventory, on the server. */
    void clearInventory() {
        server(() -> player().getInventory().clearContent());
    }

    /** Sets a game rule by its short name, such as doDaylightCycle. */
    void gameRule(String name, Object value) {
        cmd("gamerule " + QaCompat.gameRule(name) + " " + value);
    }

    // ---- Server state (call inside server(...)) ----

    ServerPlayer player() {
        List<ServerPlayer> players = mc.getSingleplayerServer().getPlayerList().getPlayers();
        check(players.size() == 1, "expected one player, found " + players.size());
        return players.get(0);
    }

    ServerLevel level() {
        return mc.getSingleplayerServer().overworld();
    }

    static String id(ItemStack stack) {
        return stack.isEmpty() ? "minecraft:air" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static String id(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
    }

    /** The item id of a command item argument such as {@code wildycraft:rune_bar 9} or {@code stick}. */
    static String itemId(String item) {
        String id = item.split("[ \\[{]")[0];
        return id.contains(":") ? id : "minecraft:" + id;
    }

    static String describe(ItemStack stack) {
        return stack.isEmpty() ? "empty" : stack.getCount() + "x " + id(stack)
                + (stack.isDamageableItem() ? " (damage " + stack.getDamageValue() + ")" : "");
    }

    /** The block id at a position, read on the server. */
    String block(int x, int y, int z) {
        return server(() -> id(level().getBlockState(new BlockPos(x, y, z))));
    }

    BlockState state(int x, int y, int z) {
        return server(() -> level().getBlockState(new BlockPos(x, y, z)));
    }

    /** How many of an item the server-side player carries, in all inventory slots including armor and offhand. */
    int count(String itemId) {
        return server(() -> {
            int total = 0;
            for (int i = 0; i < player().getInventory().getContainerSize(); i++) {
                ItemStack stack = player().getInventory().getItem(i);
                if (id(stack).equals(itemId)) {
                    total += stack.getCount();
                }
            }
            return total;
        });
    }

    /** The server-side player's non-empty inventory slots, for failure details. */
    List<String> inventory() {
        return server(() -> {
            List<String> slots = new ArrayList<>();
            for (int i = 0; i < player().getInventory().getContainerSize(); i++) {
                ItemStack stack = player().getInventory().getItem(i);
                if (!stack.isEmpty()) {
                    slots.add(i + ": " + describe(stack));
                }
            }
            return slots;
        });
    }

    /** Copy of the server-side player's inventory slot (0-8 hotbar, 9-35 main, 40 offhand). */
    ItemStack slot(int index) {
        return server(() -> player().getInventory().getItem(index).copy());
    }

    ItemStack mainHand() {
        return server(() -> player().getMainHandItem().copy());
    }

    ItemStack offhand() {
        return server(() -> player().getOffhandItem().copy());
    }

    /** Item entities, as "count id" strings, within a box around a block position. */
    List<String> droppedItems(int x, int y, int z, double radius) {
        return server(() -> level().getEntitiesOfClass(ItemEntity.class, new AABB(new BlockPos(x, y, z)).inflate(radius))
                .stream().map(item -> describe(item.getItem())).toList());
    }

    <E extends Entity> List<E> entities(Class<E> type, double radius, Predicate<E> filter) {
        return server(() -> level().getEntitiesOfClass(type, player().getBoundingBox().inflate(radius), filter));
    }

    // ---- Checks and results ----

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new QaFailure(message);
        }
    }

    static <T> void equal(T actual, T expected, String what) {
        if (!Objects.equals(actual, expected)) {
            throw new QaFailure(what + ": expected " + expected + ", got " + actual);
        }
    }

    static void near(double actual, double expected, double tolerance, String what) {
        if (Math.abs(actual - expected) > tolerance) {
            throw new QaFailure(what + ": expected " + expected + " (+/- " + tolerance + "), got " + actual);
        }
    }

    /** Records an observation for the test's result detail. */
    void note(String message) {
        notes.add(message);
    }

    String detail() {
        return String.join("; ", notes);
    }

    List<String> screenshots() {
        return screenshots;
    }

    // ---- Screenshots ----

    /**
     * Saves the current view as {@code <output>/screenshots/<name>}. Waits a few rendered frames so the latest game
     * state is on screen, then waits for the file to be written. Pictures that the manifest only lists for --pictures are not
     * taken in other runs, here and in {@link #captureFrame}.
     */
    void screenshot(String name) {
        if (spec.leftOut().contains(name)) {
            return;
        }
        client(() -> QaCompat.clearToasts(mc));
        captureFrame(name, 3);
    }

    /** Short animations need a capture on the next frame, without the usual UI settling delay. */
    void captureFrame(String name, int frames) {
        if (spec.leftOut().contains(name)) {
            return;
        }
        CompletableFuture<String> written = new CompletableFuture<>();
        long asked = System.nanoTime();
        runtime.afterFrames(frames, () -> {
            QaCompat.screenshot(mc, spec.outputDir(), name, message -> written.complete(message.getString()));
            return null;
        });
        long taken = System.nanoTime();
        String message;
        runtime.clock.hold();
        try {
            message = runtime.await(written, "screenshot " + name);
        } finally {
            runtime.clock.release();
        }
        runtime.times.picture(taken - asked, System.nanoTime() - taken);
        File file = new File(spec.screenshotDir(), name);
        try (InputStream in = Files.newInputStream(file.toPath())) {
            byte[] header = in.readNBytes(8);
            check(Arrays.equals(header, new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}),
                    "screenshot " + name + " is not a PNG: " + message);
        } catch (IOException e) {
            throw new QaFailure("screenshot " + name + " was not written: " + message);
        }
        screenshots.add(name);
    }

    /** Saves a picture the test has made itself, next to the screenshots. */
    void writeImage(String name, BufferedImage image) throws IOException {
        check(ImageIO.write(image, "png", new File(spec.screenshotDir(), name)), "no PNG writer for " + name);
        screenshots.add(name);
    }

    /** Camera and HUD for the next screenshots; {@link #resetView} restores them. */
    void view(CameraType camera, boolean hideGui) {
        client(() -> {
            mc.options.setCameraType(camera);
            mc.options.hideGui = hideGui;
        });
    }

    void resetView() {
        view(CameraType.FIRST_PERSON, false);
    }
}
