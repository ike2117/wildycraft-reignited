package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Server-safe base context for gameplay tests: runs code on the server thread, executes commands, waits for conditions,
 * checks assertions and writes generated images. Must never import or reference client classes.
 */
class QaServerContext {
    /** Y coordinate of the flat world floor in the test arena. */
    static final int FLOOR = -61;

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

    final QaServerHost host;
    final QaSpec spec;
    private final List<String> notes = new ArrayList<>();
    final List<String> screenshots = new ArrayList<>();

    QaServerContext(QaServerHost host) {
        this.host = host;
        this.spec = host.spec();
    }

    // ---- Threads and waiting ----

    MinecraftServer minecraftServer() {
        MinecraftServer server = host.server();
        check(server != null, "no server");
        return server;
    }

    <T> T server(Callable<T> action) {
        MinecraftServer server = minecraftServer();
        if (server.isSameThread()) {
            return invoke(action);
        }
        AtomicBoolean begun = new AtomicBoolean();
        CompletableFuture<T> future = server.submit(() -> {
            begun.set(true);
            return invoke(action);
        });
        return host.awaitServer(future, begun::get);
    }

    private static <T> T invoke(Callable<T> action) {
        try {
            return action.call();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    void server(Action action) {
        server(() -> {
            action.run();
            return null;
        });
    }

    void ticks(int count) {
        host.waitTicks(count);
    }

    /** Waits, checking once per tick on the server thread, until {@code check} holds. */
    void waitServer(String what, int maxTicks, BooleanSupplier check) {
        long until = host.ticks() + maxTicks;
        while (!server(check::getAsBoolean)) {
            if (host.ticks() > until) {
                throw new QaFailure("Timed out after " + maxTicks + " ticks waiting for " + what);
            }
            ticks(1);
        }
    }

    /** Runs steps during which nobody looks at the screen (no-op on headless server). */
    void unseen(Runnable steps) {
        host.unseen(steps);
    }

    /** Hint that fewer unseen frames need drawing (no-op on headless server). */
    void rare(boolean rare) {
        host.rare(rare);
    }

    /** Whether pictures are enabled for the currently running test. */
    boolean pictures() {
        return host.pictures();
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

    /** The command source used by {@link #cmd}; client tests override this to run as the player. */
    CommandSourceStack commandSource() {
        return minecraftServer().createCommandSourceStack();
    }

    /** Runs each command with operator rights; any command that reports a failure fails the test. */
    void cmd(String... commands) {
        server(() -> {
            for (String command : commands) {
                CommandSourceStack base = commandSource();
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
                minecraftServer().getCommands().performPrefixedCommand(base.withSource(capture), command);
                if (!failures.isEmpty()) {
                    throw new QaFailure("/" + command + " failed: " + String.join("; ", failures));
                }
            }
        });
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

    /** Sets a game rule by its short name, such as doDaylightCycle. */
    void gameRule(String name, Object value) {
        cmd("gamerule " + QaServerCompat.gameRule(name) + " " + value);
    }

    // ---- Server state (call inside server(...)) ----

    ServerPlayer player() {
        List<ServerPlayer> players = minecraftServer().getPlayerList().getPlayers();
        check(players.size() == 1, "expected one player, found " + players.size());
        return players.get(0);
    }

    ServerLevel level() {
        return minecraftServer().overworld();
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

    /** Saves a picture the test has made itself, next to the screenshots. */
    void writeImage(String name, BufferedImage image) throws IOException {
        check(ImageIO.write(image, "png", new File(spec.screenshotDir(), name)), "no PNG writer for " + name);
        screenshots.add(name);
    }
}
