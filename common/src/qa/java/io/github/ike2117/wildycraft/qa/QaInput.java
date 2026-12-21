package io.github.ike2117.wildycraft.qa;

import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Player input through the real client paths: key bindings for use, attack, pick block and inventory, the client's
 * game mode for held-down mining, and container clicks as the client sends them for mouse clicks.
 */
final class QaInput {
    private final QaContext q;
    private final Minecraft mc;

    QaInput(QaContext q) {
        this.q = q;
        this.mc = q.mc;
    }

    /** Teleports the player and waits until the client is there. */
    void moveTo(double x, double y, double z) {
        q.cmd(String.format(Locale.ROOT, "tp @s %.4f %.4f %.4f", x, y, z));
        q.waitClient("teleport to " + x + " " + y + " " + z, 60,
                () -> mc.player != null && mc.player.position().distanceToSqr(x, y, z) < 1.0E-4);
    }

    /** Turns toward the centre of a block face and waits until the crosshair targets that face. */
    void aim(int x, int y, int z, Direction face) {
        BlockPos pos = new BlockPos(x, y, z);
        Vec3 point = Vec3.atCenterOf(pos).add(face.getStepX() * 0.499, face.getStepY() * 0.499, face.getStepZ() * 0.499);
        aimAt(point, "face " + face + " of " + x + " " + y + " " + z,
                hit -> hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                        && block.getBlockPos().equals(pos) && block.getDirection() == face);
    }

    /** Turns toward a point inside a block (for small shapes such as saplings) and waits until it is targeted. */
    void aimInside(int x, int y, int z, double dy) {
        BlockPos pos = new BlockPos(x, y, z);
        aimAt(new Vec3(x + 0.5, y + dy, z + 0.5), "block " + x + " " + y + " " + z,
                hit -> hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                        && block.getBlockPos().equals(pos));
    }

    /** Turns toward an entity's centre and waits until the crosshair targets it. */
    void aim(Entity serverEntity) {
        int id = serverEntity.getId();
        q.waitClient("entity " + id + " on the client", 40, () -> mc.level.getEntity(id) != null);
        Vec3 point = q.server(() -> serverEntity.getBoundingBox().getCenter());
        aimAt(point, "entity " + id, hit -> hit instanceof EntityHitResult entity && entity.getEntity().getId() == id);
    }

    private void aimAt(Vec3 point, String what, Predicate<HitResult> targeted) {
        try {
            turnTo(point, what, targeted);
        } catch (QaContext.QaFailure e) {
            String hit = q.client(() -> mc.hitResult == null ? "nothing" : mc.hitResult.getType() + " "
                    + (mc.hitResult instanceof BlockHitResult block ? block.getBlockPos() + " " + block.getDirection()
                    : mc.hitResult instanceof EntityHitResult entity ? entity.getEntity().toString() : "")
                    + " from " + mc.player.getEyePosition() + "; client entities " + mc.level.getEntitiesOfClass(Entity.class,
                    mc.player.getBoundingBox().inflate(8)).stream().map(other -> other.getId() + "@" + other.position()).toList());
            throw new QaContext.QaFailure(e.getMessage() + " (crosshair on " + hit + ", aiming at " + point + ")");
        }
    }

    private void turnTo(Vec3 point, String what, Predicate<HitResult> targeted) {
        q.waitClient("crosshair on " + what, 40, () -> {
            Vec3 eye = mc.player.getEyePosition();
            double dx = point.x - eye.x, dy = point.y - eye.y, dz = point.z - eye.z;
            float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
            mc.player.yRotO = yaw;
            mc.player.xRotO = pitch;
            return mc.hitResult != null && targeted.test(mc.hitResult);
        });
    }

    /** One right click (the use key), then a few ticks for the server to handle it. */
    void use() {
        press(mc.options.keyUse);
    }

    /** One left click (the attack key), then a few ticks for the server to handle it. */
    void attack() {
        press(mc.options.keyAttack);
    }

    /** The pick block key (middle click). */
    void pickBlock() {
        press(mc.options.keyPickItem);
    }

    /**
     * Holds the use key (right mouse button) until a server-side condition holds, as holding right-click to drink or
     * eat does, then releases it.
     */
    void holdUseUntil(String what, int maxTicks, java.util.function.BooleanSupplier serverCheck) {
        q.client(() -> KeyMapping.set(mc.options.keyUse.getDefaultKey(), true));
        try {
            q.waitServer(what, maxTicks, serverCheck);
        } finally {
            q.client(() -> KeyMapping.set(mc.options.keyUse.getDefaultKey(), false));
        }
        settle();
    }

    private void press(KeyMapping key) {
        q.client(() -> KeyMapping.click(key.getDefaultKey()));
        settle();
    }

    /** Lets clicks and packets sent so far reach the server and their results come back. */
    void settle() {
        q.ticks(3);
        q.server(() -> {
        });
        q.ticks(1);
    }

    /**
     * Holds the attack button on a block until it breaks, as {@code Minecraft.continueAttack} does each tick, and
     * returns the ticks it took.
     */
    int mine(int x, int y, int z, Direction face, int maxTicks) {
        aim(x, y, z, face);
        BlockPos pos = new BlockPos(x, y, z);
        long start = q.runtime.ticks();
        q.client(() -> {
            mc.gameMode.startDestroyBlock(pos, face);
            mc.player.swing(InteractionHand.MAIN_HAND);
        });
        q.waitClient("block " + x + " " + y + " " + z + " to break", maxTicks, () -> {
            if (mc.level.getBlockState(pos).isAir()) {
                return true;
            }
            mc.gameMode.continueDestroyBlock(pos, face);
            mc.player.swing(InteractionHand.MAIN_HAND);
            return false;
        });
        int took = (int) (q.runtime.ticks() - start);
        q.waitServer("server to break " + x + " " + y + " " + z, 40,
                () -> q.level().getBlockState(pos).isAir());
        settle();
        return took;
    }

    /** Opens the player's inventory with the inventory key. */
    void openInventory() {
        q.client(() -> KeyMapping.click(mc.options.keyInventory.getDefaultKey()));
        q.waitClient("inventory screen", 40, () -> mc.screen instanceof AbstractContainerScreen<?>);
    }

    /** Right-clicks the targeted block and waits for a container screen of the given type. */
    void openContainer(Class<?> screen) {
        use();
        q.waitClient(screen.getSimpleName(), 40, () -> screen.isInstance(mc.screen));
    }

    /** A left (button 0) or right (button 1) click on a slot of the open container. */
    void click(int slot, int button) {
        q.client(() -> QaCompat.click(mc, mc.player.containerMenu.containerId, slot, button, false));
    }

    /** A shift-click on a slot of the open container. */
    void quickMove(int slot) {
        q.client(() -> QaCompat.click(mc, mc.player.containerMenu.containerId, slot, 0, true));
    }

    /** Picks up the stack in {@code source}, right-clicks one item into each target slot and puts the rest back. */
    void distribute(int source, int... targets) {
        click(source, 0);
        for (int target : targets) {
            click(target, 1);
        }
        click(source, 0);
    }

    /** The client's copy of a slot of the open container. */
    ItemStack menuItem(int slot) {
        return q.client(() -> mc.player.containerMenu.getSlot(slot).getItem().copy());
    }

    /** Waits until a slot of the open container shows the given item and count (0 for empty). */
    void waitMenuItem(int slot, String itemId, int count) {
        q.waitClient("slot " + slot + " to hold " + count + "x " + itemId, 60, () -> {
            AbstractContainerMenu menu = mc.player.containerMenu;
            ItemStack stack = menu.getSlot(slot).getItem();
            return count == 0 ? stack.isEmpty() : QaContext.id(stack).equals(itemId) && stack.getCount() == count;
        });
    }

    /** Closes any open screen, returning carried and crafting-grid items as the game does. */
    void closeScreen() {
        q.client(() -> {
            if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu
                    || mc.screen instanceof AbstractContainerScreen<?>) {
                mc.player.closeContainer();
            }
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        settle();
    }

    /** Replaces the main-hand item, given as {@code <id> [count]}, and waits until the client holds it. */
    void hold(String item) {
        q.cmd("item replace entity @s weapon.mainhand with " + item);
        String id = QaContext.itemId(item);
        q.waitClient("client to hold " + item, 40, () -> QaContext.id(mc.player.getMainHandItem()).equals(id));
    }

    /**
     * Searches the open creative inventory like typing into its search box and returns the ids of the results.
     * The search tab, its text box and refresh method are private, so they are reached by reflection.
     */
    java.util.List<String> creativeSearch(String text) {
        return q.client(() -> {
            CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) mc.screen;
            QaReflect.call(screen, "selectTab", CreativeModeTabs.searchTab());
            EditBox box = (EditBox) QaReflect.get(screen, "searchBox");
            box.setValue(text);
            QaReflect.call(screen, "refreshSearchResults");
            return screen.getMenu().items.stream().filter(stack -> !stack.isEmpty()).map(QaContext::id).toList();
        });
    }

    /** Selects a vanilla creative inventory tab by id, as clicking it does, and returns the ids it lists. */
    java.util.List<String> creativeTabItems(String vanillaTab) {
        return q.client(() -> {
            CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.stream()
                    .filter(t -> BuiltInRegistries.CREATIVE_MODE_TAB.getKey(t).toString().equals("minecraft:" + vanillaTab))
                    .findFirst().orElseThrow(() -> new QaContext.QaFailure("no creative tab " + vanillaTab));
            CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) mc.screen;
            QaReflect.call(screen, "selectTab", tab);
            return screen.getMenu().items.stream().filter(stack -> !stack.isEmpty()).map(QaContext::id).toList();
        });
    }
}
