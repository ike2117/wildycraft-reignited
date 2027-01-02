package io.github.ike2117.wildycraft.prayer;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.prayer.net.PrayerNetwork;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
import org.jspecify.annotations.Nullable;
//?} else {
/*import org.jetbrains.annotations.Nullable;
*///?}

/**
 * Prayer XP from bones (buried in the field) and offerings (made at an altar), point restoration at the altar, and the
 * bone drops from player-killed mobs.
 */
public final class PrayerProgression {
    /** XP for an item in {@code #wildycraft:prayer_offerings} that has no entry in {@link #OFFERING_XP}. */
    public static final double DEFAULT_OFFERING_XP = 25.0;
    public static final int BURY_COOLDOWN_TICKS = 10;
    /** Prayer XP multiplier per lit candle next to a Gilded altar. */
    public static final double CANDLE_BONUS = 0.5;
    /** Lit candles that count towards the Gilded altar bonus. */
    public static final int MAX_CANDLES = 2;
    /** Base XP (buried, before any altar multiplier) per offering by item id. */
    private static final Map<String, Double> OFFERING_XP = Map.of(
            "minecraft:bone", 25.0,
            "minecraft:bone_block", 75.0,
            "minecraft:blaze_rod", 200.0,
            "minecraft:blaze_powder", 100.0,
            "wildycraft:big_bones", 100.0,
            "wildycraft:charred_bones", 250.0,
            "wildycraft:ender_bones", 250.0,
            "wildycraft:dragon_bones", 600.0,
            "wildycraft:superior_bones", 1200.0,
            "wildycraft:boss_remains", 15000.0);

    private PrayerProgression() {
    }

    /** Base Prayer XP for one of this item: what burying it gives, before any altar multiplier. */
    public static double offeringXp(ItemStack stack) {
        Double xp = OFFERING_XP.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return xp == null ? DEFAULT_OFFERING_XP : xp;
    }

    /** Right-clicking with a prayer bone buries it. Runs on both sides; only the server changes state. */
    public static InteractionResult onRightClickItem(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(PrayerContent.PRAYER_BONES)) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        PrayerData data = PrayerService.data(serverPlayer);
        if (data.buryCooldownTicks() > 0) {
            return InteractionResult.CONSUME;
        }
        data.setBuryCooldownTicks(BURY_COOLDOWN_TICKS);
        double xp = offeringXp(stack);
        ServerCompat.consume(stack, 1, serverPlayer);
        ServerLevel level = ServerCompat.level(serverPlayer);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                serverPlayer.getX(), serverPlayer.getY() + 0.1, serverPlayer.getZ(), 12, 0.3, 0.05, 0.3, 0.05);
        PrayerService.playSound(serverPlayer, SoundEvents.ROOTED_DIRT_PLACE, 0.9F);
        ServerCompat.overlay(serverPlayer, Component.translatable("message.wildycraft.prayer.bury", formatXp(xp)));
        addXp(serverPlayer, xp);
        //? if >=26.1 {
        return InteractionResult.SUCCESS_SERVER;
        //?} else {
        /*return InteractionResult.SUCCESS;
        *///?}
    }

    /**
     * Offers every stack of the held item the player carries (hotbar, main inventory and offhand; never armor) at an
     * altar of the given tier. On a Dark altar each item may be saved, staying in its slot but still giving XP.
     */
    public static void offerAtAltar(ServerPlayer player, PrayerAltarBlock.Tier tier, ItemStack held, BlockPos altar) {
        Objects.requireNonNull(tier, "tier");
        if (held.isEmpty()) {
            return;
        }
        Item target = held.getItem();
        Component itemName = held.getHoverName();
        double baseXp = offeringXp(held);
        double multiplier = altarMultiplier(ServerCompat.level(player), tier, altar);
        Inventory inventory = player.getInventory();
        RandomSource random = player.getRandom();
        int offered = 0;
        int saved = 0;
        for (int i = 0; i <= Inventory.INVENTORY_SIZE; i++) {
            int slot = i < Inventory.INVENTORY_SIZE ? i : Inventory.SLOT_OFFHAND;
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !stack.is(target)) {
                continue;
            }
            int count = stack.getCount();
            int kept = rollSaves(random, count, tier.saveChance());
            ServerCompat.consume(stack, count - kept, player);
            offered += count;
            saved += kept;
        }
        if (offered == 0) {
            return;
        }
        inventory.setChanged();
        double xp = offered * baseXp * multiplier;
        PrayerNetwork.animate(player, altar, target, saved > 0);
        PrayerService.playSound(player, SoundEvents.SOUL_ESCAPE, saved > 0 ? 1.15F : 1.0F);
        ServerCompat.overlay(player, offeringMessage(itemName, offered, saved, xp));
        addXp(player, xp);
    }

    /** The XP multiplier of an altar: its tier's, plus {@link #CANDLE_BONUS} per adjacent lit candle on a Gilded altar. */
    public static double altarMultiplier(Level level, PrayerAltarBlock.Tier tier, BlockPos altar) {
        return altarMultiplier(tier, tier.candleBonus() ? litCandles(level, altar) : 0);
    }

    /** The same for candles that are already counted; other altars than the Gilded one ignore them. */
    public static double altarMultiplier(PrayerAltarBlock.Tier tier, int litCandles) {
        return tier.candleBonus() ? tier.multiplier() + CANDLE_BONUS * litCandles : tier.multiplier();
    }

    /** Counts lit candle blocks in the 8 horizontal and diagonal neighbors, stopping at {@link #MAX_CANDLES}. */
    public static int litCandles(Level level, BlockPos altar) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int lit = 0;
        for (int dx = -1; dx <= 1 && lit < MAX_CANDLES; dx++) {
            for (int dz = -1; dz <= 1 && lit < MAX_CANDLES; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockState state = level.getBlockState(cursor.set(altar.getX() + dx, altar.getY(), altar.getZ() + dz));
                if (state.is(BlockTags.CANDLES) && state.hasProperty(CandleBlock.LIT) && state.getValue(CandleBlock.LIT)) {
                    lit++;
                }
            }
        }
        return lit;
    }

    /** How many of {@code count} items are saved, each independently with the given chance. */
    private static int rollSaves(RandomSource random, int count, double chance) {
        if (chance <= 0.0) {
            return 0;
        }
        int saved = 0;
        for (int i = 0; i < count; i++) {
            if (random.nextDouble() < chance) {
                saved++;
            }
        }
        return saved;
    }

    private static Component offeringMessage(Component itemName, int offered, int saved, double xp) {
        if (saved > 0) {
            return Component.translatable("message.wildycraft.prayer.offer_saved", offered, itemName, saved, formatXp(xp))
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
        }
        if (offered == 1) {
            return Component.translatable("message.wildycraft.prayer.offer_single", itemName, formatXp(xp));
        }
        return Component.translatable("message.wildycraft.prayer.offer", offered, itemName, formatXp(xp));
    }

    /**
     * A non-player mob killed by a player drops one offering if its type is in a {@code #wildycraft:drops_*} tag; the
     * highest tier wins when a data pack puts a mob in several.
     */
    public static void onMobDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof Player || entity.isRemoved() || entity.deathTime != 0) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel level) || !ServerCompat.mobDrops(level)) {
            return;
        }
        boolean playerKill = source.getEntity() instanceof ServerPlayer || entity.getKillCredit() instanceof ServerPlayer;
        if (!playerKill) {
            return;
        }
        Item drop = mobDrop(entity);
        if (drop != null) {
            ServerCompat.spawnDrop(entity, level, drop);
        }
    }

    /** The offering a mob type drops, highest tier first, or null. */
    private static @Nullable Item mobDrop(LivingEntity entity) {
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_BOSS_REMAINS)) {
            return PrayerContent.BOSS_REMAINS.get();
        }
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_SUPERIOR_BONES)) {
            return PrayerContent.SUPERIOR_BONES.get();
        }
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_DRAGON_BONES)) {
            return PrayerContent.DRAGON_BONES.get();
        }
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_CHARRED_BONES)) {
            return PrayerContent.CHARRED_BONES.get();
        }
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_ENDER_BONES)) {
            return PrayerContent.ENDER_BONES.get();
        }
        if (ServerCompat.typeIs(entity, PrayerContent.DROPS_BIG_BONES)) {
            return PrayerContent.BIG_BONES.get();
        }
        return null;
    }

    /** Praying at an altar refills Prayer points and clears the fractional drain. */
    public static void restoreAtAltar(ServerPlayer player, BlockPos altar) {
        PrayerData data = PrayerService.data(player);
        if (data.points() >= data.level() && data.drainAccumulator() == 0.0) {
            ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.already_full")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        data.setPoints(data.level());
        data.setDrainAccumulator(0.0);
        PrayerNetwork.animate(player, altar, Items.AIR, false);
        PrayerService.playSound(player, SoundEvents.BEACON_ACTIVATE, 1.2F);
        ServerCompat.overlay(player, Component.translatable("message.wildycraft.prayer.restored", data.points())
                .withStyle(ChatFormatting.AQUA));
        PrayerNetwork.sync(player);
    }

    /** Adds Prayer XP; each level gained also grants a point, up to the new maximum. */
    public static void addXp(ServerPlayer player, double amount) {
        PrayerData data = PrayerService.data(player);
        int oldLevel = data.level();
        data.setXp(data.xp() + Math.max(0.0, amount));
        int gained = data.level() - oldLevel;
        if (gained > 0) {
            data.setPoints(data.points() + gained);
            PrayerService.playSound(player, SoundEvents.PLAYER_LEVELUP, 1.1F);
            player.sendSystemMessage(Component.translatable("message.wildycraft.prayer.level_up", data.level())
                    .withStyle(ChatFormatting.GOLD));
            PrayerService.refreshEffects(player, data);
        }
        PrayerNetwork.sync(player);
    }

    /** Formats Prayer XP or a multiplier cleanly: whole numbers without decimals, otherwise one decimal place. */
    public static String formatXp(double xp) {
        return xp == Math.rint(xp) ? Long.toString((long) xp) : String.format(Locale.ROOT, "%.1f", xp);
    }
}
