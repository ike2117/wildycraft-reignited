package io.github.ike2117.wildycraft.player;

import io.github.ike2117.wildycraft.network.WildyNetworking;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} elif >=1.20.5 {
/*import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.GameRules;
*///?} else {
/*import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.GameRules;
*///?}

/**
 * 1.7.10 {@code ExtendedPlayerRS} ({@code ExtendedRSPlayer}): the Runescape inventory of a player and the Lunar spell
 * timers, which the Lunar spells of stage 9 use. Each loader keeps one per player entity, on the client too, saves it
 * with the player and copies it to the new player entity after respawning or changing dimension.
 *
 * <p>The server sends the inventory to the player and to every player tracking them whenever it changed, checked once
 * per player tick, which also covers a new player entity after login, respawn or a dimension change.
 */
public final class WildyPlayerState {
    private boolean inRsPortal;
    private boolean rsPortalLocked;
    private int rsPortalTicks;
    private int outsideTicks;

    public void markInRsPortal() {
        inRsPortal = true;
    }

    public void lockRsPortal() {
        rsPortalLocked = true;
        outsideTicks = 0;
        rsPortalTicks = 0;
    }

    private void tickPortal(ServerPlayer player) {
        if (!inRsPortal) {
            rsPortalTicks = 0;
            if (rsPortalLocked && ++outsideTicks >= 10) rsPortalLocked = false;
            return;
        }
        inRsPortal = false;
        outsideTicks = 0;
        if (!rsPortalLocked && ++rsPortalTicks >= 80) {
            rsPortalTicks = 0;
            io.github.ike2117.wildycraft.world.GielinorTeleporter.transferPlayer(player);
        }
    }

    /** The key of the 1.7.10 extended properties, used for the saved compound. */
    public static final String SAVE_KEY = "ExtendedRSPlayer";
    static final String INVENTORY_KEY = "RunescapeInvTag";

    /** 1.7.10 started the Regen Bracelet timer at 25 and healed one point each time it fell below zero, then reset it to 50. */
    static final int REGEN_START = 25;
    static final int REGEN_INTERVAL = 50;

    private final WildyExtendedInventory inventory = new WildyExtendedInventory(this::markDirty);
    // Starts dirty so a new player entity is sent on its first tick.
    private boolean dirty = true;
    private Level lastLevel;
    private int regenTimer = REGEN_START;

    private int disruptionCooldown;
    private int disruptionTime;
    private boolean disruptionShield;
    private int vengeanceCooldown;
    private boolean vengeance;

    /** The state of {@code player}, on either side. */
    public static WildyPlayerState of(Player player) {
        return PlatformServices.INSTANCE.playerState(player);
    }

    public WildyExtendedInventory inventory() {
        return inventory;
    }

    public ItemStack item(int slot) {
        return inventory.getItem(slot);
    }

    /** Marks the inventory as changed, so the server sends it on the player's next tick. */
    public void markDirty() {
        dirty = true;
    }

    /** Whether the inventory changed since the last call. */
    public boolean consumeDirty() {
        boolean wasDirty = dirty;
        dirty = false;
        return wasDirty;
    }

    public int regenTimer() {
        return regenTimer;
    }

    public int disruptionCooldown() {
        return disruptionCooldown;
    }

    public void setDisruptionCooldown(int ticks) {
        disruptionCooldown = ticks;
    }

    public int disruptionTime() {
        return disruptionTime;
    }

    public void setDisruptionTime(int ticks) {
        disruptionTime = ticks;
    }

    public boolean disruptionShield() {
        return disruptionShield;
    }

    public void setDisruptionShield(boolean active) {
        disruptionShield = active;
    }

    public int vengeanceCooldown() {
        return vengeanceCooldown;
    }

    public void setVengeanceCooldown(int ticks) {
        vengeanceCooldown = ticks;
    }

    public boolean vengeance() {
        return vengeance;
    }

    public void setVengeance(boolean active) {
        vengeance = active;
    }

    /**
     * Called once per server tick of the player, like 1.7.10 {@code RSLivingEvent.onLivingUpdate}. The Regen Bracelet
     * timer is per player here; 1.7.10 shared one timer between every player wearing the bracelet.
     */
    public void tickServer(ServerPlayer player) {
        tickPortal(player);
        if (inventory.getItem(WildyExtendedInventory.SLOT_GLOVES).is(ModItems.REGEN_BRACELET.get())) {
            regenTimer--;
            if (regenTimer < 0) {
                player.heal(1.0F);
                regenTimer = REGEN_INTERVAL;
            }
        }
        if (disruptionCooldown > 0) {
            disruptionCooldown--;
        }
        if (disruptionTime > 0) {
            disruptionTime--;
        }
        if (vengeanceCooldown > 0) {
            vengeanceCooldown--;
        }
        // A dimension change gives the client a new player entity with an empty state.
        if (lastLevel != player.level()) {
            lastLevel = player.level();
            dirty = true;
        }
        if (consumeDirty()) {
            WildyNetworking.sendToTrackingAndSelf(player);
        }
    }

    /**
     * 1.7.10 {@code RSDropEvent.onLivingDeath}: unless {@code keepInventory} is on, the four slots are dropped around
     * the dying player like the rest of their inventory, and emptied.
     */
    public void dropOnDeath(ServerPlayer player) {
        if (keepInventory(player)) {
            return;
        }
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            ItemStack stack = inventory.removeItemNoUpdate(slot);
            if (!stack.isEmpty()) {
                player.drop(stack, true, false);
            }
        }
        markDirty();
    }

    /**
     * Fills the state of a new player entity from the old one. Whatever the old inventory still holds moves over, so
     * nothing is lost; after a death without {@code keepInventory} it is already empty. The Lunar timers survive a
     * dimension change or a death with {@code keepInventory}, as the 1.7.10 data stored on death did.
     *
     * @param restoreAll a dimension change (End exit included) or a death with {@code keepInventory}
     */
    public void copyFrom(WildyPlayerState old, boolean restoreAll) {
        rsPortalLocked = old.rsPortalLocked;
        outsideTicks = old.outsideTicks;
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            inventory.setItem(slot, old.inventory.getItem(slot).copy());
        }
        if (restoreAll) {
            regenTimer = old.regenTimer;
            disruptionCooldown = old.disruptionCooldown;
            disruptionTime = old.disruptionTime;
            disruptionShield = old.disruptionShield;
            vengeanceCooldown = old.vengeanceCooldown;
            vengeance = old.vengeance;
        }
        markDirty();
    }

    /** {@link #copyFrom} for a new player entity after {@code ServerPlayer.restoreFrom(old, alive)}. */
    public static void restore(ServerPlayer newPlayer, ServerPlayer oldPlayer, boolean alive) {
        of(newPlayer).copyFrom(of(oldPlayer), alive || keepInventory(newPlayer));
    }

    /** The client copy after a sync packet: every slot is replaced, empty ones included, so nothing stale remains. */
    public void applySync(java.util.List<ItemStack> stacks) {
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            inventory.setItem(slot, slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
        }
        dirty = false;
    }

    public static boolean keepInventory(ServerPlayer player) {
        //? if >=26.1 {
        return player.level().getGameRules().get(GameRules.KEEP_INVENTORY);
        //?} else {
        /*return player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        *///?}
    }

    //? if >=26.1 {
    public void save(ValueOutput output) {
        ValueOutput.TypedOutputList<ItemStackWithSlot> items = output.list(INVENTORY_KEY, ItemStackWithSlot.CODEC);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                items.add(new ItemStackWithSlot(slot, stack));
            }
        }
        output.putInt("disruptionCooldown", disruptionCooldown);
        output.putInt("disruptionTime", disruptionTime);
        output.putBoolean("disruptionShield", disruptionShield);
        output.putInt("vengeanceCooldown", vengeanceCooldown);
        output.putBoolean("vengeance", vengeance);
    }

    public void load(ValueInput input) {
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        input.listOrEmpty(INVENTORY_KEY, ItemStackWithSlot.CODEC).stream()
                .filter(item -> item.isValidInContainer(WildyExtendedInventory.SIZE))
                .forEach(item -> inventory.setItem(item.slot(), item.stack()));
        disruptionCooldown = input.getIntOr("disruptionCooldown", 0);
        disruptionTime = input.getIntOr("disruptionTime", 0);
        disruptionShield = input.getBooleanOr("disruptionShield", false);
        vengeanceCooldown = input.getIntOr("vengeanceCooldown", 0);
        vengeance = input.getBooleanOr("vengeance", false);
        markDirty();
    }
    //?} elif >=1.20.5 {
    /*public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag item = new CompoundTag();
                item.putByte("Slot", (byte) slot);
                items.add(stack.save(registries, item));
            }
        }
        tag.put(INVENTORY_KEY, items);
        saveTimers(tag);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag items = tag.getList(INVENTORY_KEY, Tag.TAG_COMPOUND);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < WildyExtendedInventory.SIZE) {
                inventory.setItem(slot, ItemStack.parseOptional(registries, item));
            }
        }
        loadTimers(tag);
    }
    *///?} else {
    /*public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag items = new ListTag();
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                CompoundTag item = new CompoundTag();
                item.putByte("Slot", (byte) slot);
                items.add(stack.save(item));
            }
        }
        tag.put(INVENTORY_KEY, items);
        saveTimers(tag);
        return tag;
    }

    public void load(CompoundTag tag) {
        ListTag items = tag.getList(INVENTORY_KEY, Tag.TAG_COMPOUND);
        for (int slot = 0; slot < WildyExtendedInventory.SIZE; slot++) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            int slot = item.getByte("Slot") & 255;
            if (slot < WildyExtendedInventory.SIZE) {
                inventory.setItem(slot, ItemStack.of(item));
            }
        }
        loadTimers(tag);
    }
    *///?}

    //? if <26.1 {
    /*private void saveTimers(CompoundTag tag) {
        tag.putInt("disruptionCooldown", disruptionCooldown);
        tag.putInt("disruptionTime", disruptionTime);
        tag.putBoolean("disruptionShield", disruptionShield);
        tag.putInt("vengeanceCooldown", vengeanceCooldown);
        tag.putBoolean("vengeance", vengeance);
    }

    private void loadTimers(CompoundTag tag) {
        disruptionCooldown = tag.getInt("disruptionCooldown");
        disruptionTime = tag.getInt("disruptionTime");
        disruptionShield = tag.getBoolean("disruptionShield");
        vengeanceCooldown = tag.getInt("vengeanceCooldown");
        vengeance = tag.getBoolean("vengeance");
        markDirty();
    }
    *///?}
}
