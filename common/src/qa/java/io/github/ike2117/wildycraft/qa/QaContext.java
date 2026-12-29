package io.github.ike2117.wildycraft.qa;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

/**
 * What a client test can do: run code on the client or server thread, run commands, wait for conditions, check results
 * and take screenshots. Player input lives in {@link QaInput}. Every wait is bounded by the test's time limit.
 */
final class QaContext extends QaServerContext {
    /** Loading takes real time, in which many ticks pass. The test's deadline is the real limit. */
    private static final int LOADING_TICKS = 6_000;

    final QaClientRuntime runtime;
    final Minecraft mc;
    final QaInput input;

    QaContext(QaClientRuntime runtime) {
        super(runtime);
        this.runtime = runtime;
        this.mc = runtime.mc;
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

    /** While only the server matters, for longer: hardly any frame is drawn. Every tick still takes place, on the client as well. */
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

    // ---- Commands ----

    @Override
    CommandSourceStack commandSource() {
        return player().createCommandSourceStack();
    }

    /** Switches game mode and waits until the client has switched too. */
    void gameMode(GameType mode) {
        cmd("gamemode " + mode.getName());
        waitClient("game mode " + mode.getName(), 40, () -> mc.gameMode.getPlayerMode() == mode);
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

    // ---- Player inventory ----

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

    // ---- Screenshots ----

    /**
     * Saves the current view as {@code <screenshot_dir>/<name>}. Waits a few rendered frames so the latest game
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
        File shotDir = spec.screenshotDir();
        boolean direct = "screenshots".equals(shotDir.getName()) && shotDir.getParentFile() != null;
        File grabBase = direct ? shotDir.getParentFile() : spec.outputDir();
        CompletableFuture<String> written = new CompletableFuture<>();
        long asked = System.nanoTime();
        runtime.afterFrames(frames, () -> {
            QaCompat.screenshot(mc, grabBase, name, message -> written.complete(message.getString()));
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
        File file = new File(shotDir, name);
        if (!direct) {
            moveScreenshot(new File(new File(grabBase, "screenshots"), name), file, name, message);
        }
        verifyPng(file, name, message);
        screenshots.add(name);
    }

    private static void moveScreenshot(File source, File target, String name, String message) {
        try {
            Files.move(source.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new QaFailure("screenshot " + name + " could not be moved to " + target + ": " + message);
        }
    }

    private static void verifyPng(File file, String name, String message) {
        try (InputStream in = Files.newInputStream(file.toPath())) {
            byte[] header = in.readNBytes(8);
            check(Arrays.equals(header, new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}),
                    "screenshot " + name + " is not a PNG: " + message);
        } catch (IOException e) {
            throw new QaFailure("screenshot " + name + " was not written: " + message);
        }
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
