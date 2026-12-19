package io.github.ike2117.wildycraft.item;

import io.github.ike2117.wildycraft.advancement.WildyAdvancements;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
//? if >=1.21.2 {
import net.minecraft.world.InteractionResult;
//?} else {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.2 {
import net.minecraft.world.item.ItemUseAnimation;
//?} else {
/*import net.minecraft.world.item.UseAnim;
*///?}
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Bow-drawn Wildycraft combat staff matching 1.7.10 casting, charge, enchantment, and rune consumption behavior.
 * Runes are always consumed in Survival even if the staff is enchanted with Infinity.
 */
public class MagicStaffItem extends BowItem {
    public static final int ENCHANTABILITY = 50;
    public static final int MAX_USE_DURATION = 72000;
    private static final int MAIN_INVENTORY_SIZE = 36;

    /** Fixed reagent list plus an optional alternative pair (first preferred), used by the Polypore Staff. */
    public record StaffSpec(
            SpellElement element,
            double bonusDamage,
            int shots,
            float minCharge,
            SoundEvent sound,
            List<Supplier<? extends Item>> requiredItems,
            Supplier<? extends Item> preferredAlt,
            Supplier<? extends Item> fallbackAlt
    ) {
        public static StaffSpec of(SpellElement element, double bonusDamage, int shots, float minCharge,
                                   SoundEvent sound, List<Supplier<? extends Item>> requiredItems) {
            return new StaffSpec(element, bonusDamage, shots, minCharge, sound, requiredItems, null, null);
        }

        public static StaffSpec withAlt(SpellElement element, double bonusDamage, int shots, float minCharge,
                                        SoundEvent sound, List<Supplier<? extends Item>> requiredItems,
                                        Supplier<? extends Item> preferredAlt, Supplier<? extends Item> fallbackAlt) {
            return new StaffSpec(element, bonusDamage, shots, minCharge, sound, requiredItems, preferredAlt, fallbackAlt);
        }
    }

    private final StaffSpec spec;

    public MagicStaffItem(StaffSpec spec, int maxDamage, Properties properties) {
        super(applyStaffProperties(properties, maxDamage));
        this.spec = spec;
    }

    public StaffSpec spec() {
        return spec;
    }

    static Properties applyStaffProperties(Properties properties, int maxDamage) {
        properties.durability(maxDamage);
        //? if >=1.21.2 {
        properties.enchantable(ENCHANTABILITY);
        //?}
        return properties;
    }

    //? if <1.21.2 {
    /*@Override
    public int getEnchantmentValue() {
        return ENCHANTABILITY;
    }
    *///?}

    //? if >=1.20.5 {
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MAX_USE_DURATION;
    }
    //?} else {
    /*@Override
    public int getUseDuration(ItemStack stack) {
        return MAX_USE_DURATION;
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }
    //?} else {
    /*@Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }
    *///?}

    @Override
    public Predicate<ItemStack> getAllSupportedProjectiles() {
        return stack -> false;
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isCreative() && !hasRequiredRunes(player)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isCreative() && !hasRequiredRunes(player)) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }
    *///?}

    //? if >=1.21.2 {
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return false;
        }
        return castOnRelease(stack, level, player, timeLeft);
    }
    //?} else {
    /*@Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player) {
            castOnRelease(stack, level, player, timeLeft);
        }
    }
    *///?}

    private boolean castOnRelease(ItemStack stack, Level level, Player player, int timeLeft) {
        int useTicks = MAX_USE_DURATION - timeLeft;
        float charge = computeCharge(useTicks);
        if (charge < spec.minCharge()) {
            return false;
        }
        if (charge > 1.0F) {
            charge = 1.0F;
        }

        // NO Infinity support in 1.7.10: only Creative skips rune consumption.
        boolean creative = player.isCreative();
        if (!creative && !hasRequiredRunes(player)) {
            return false;
        }

        if (!level.isClientSide()) {
            //? if >=1.20.5 {
            int power = enchantmentLevel(level, stack, powerKey());
            int punch = enchantmentLevel(level, stack, punchKey());
            int flame = enchantmentLevel(level, stack, flameKey());
            //?} else {
            /*int power = powerLevel(level, stack);
            int punch = punchLevel(level, stack);
            int flame = flameLevel(level, stack);
            *///?}
            InteractionHand hand = handHolding(player, stack);
            RandomSource random = player.getRandom();
            boolean burst = spec.shots() > 1;
            boolean firedAny = false;
            // The staff can break on the last blast; the advancement still belongs to the staff that cast.
            Item staff = stack.getItem();

            for (int i = 0; i < spec.shots(); i++) {
                if (!creative && (!burst || i % 3 == 0)) {
                    if (!hasRequiredRunes(player)) {
                        break;
                    }
                    consumeRunes(player);
                }
                SpellBlastEntity blast = new SpellBlastEntity(level, player, spec.element());
                blast.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, charge * 1.5F, 1.0F);
                if (burst) {
                    Vec3 motion = blast.getDeltaMovement();
                    blast.setDeltaMovement(
                            motion.x + random.nextGaussian() * 0.2D,
                            motion.y * (random.nextDouble() * 0.2D + 0.9D),
                            motion.z + random.nextGaussian() * 0.2D
                    );
                }
                if (charge == 1.0F) {
                    blast.setCritArrow(true);
                }
                double baseDamage = 2.0D + spec.bonusDamage();
                if (power > 0) {
                    baseDamage += (double) power * 0.5D + 0.5D;
                }
                blast.setBaseDamage(baseDamage);
                if (spec.element() == SpellElement.AIR) {
                    blast.setSpellKnockback(3);
                } else if (punch > 0) {
                    blast.setSpellKnockback(punch);
                }
                if (spec.element() == SpellElement.FIRE || flame > 0) {
                    blast.igniteSpell(100);
                }
                level.addFreshEntity(blast);
                damageStaff(stack, player, hand);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), spec.sound(),
                        SoundSource.PLAYERS, 1.0F, 1.0F / (random.nextFloat() * 0.4F + 1.2F) + charge * 0.5F);
                firedAny = true;
                if (stack.isEmpty()) {
                    break;
                }
            }
            if (firedAny && !creative) {
                syncInventory(player);
            }
            if (firedAny) {
                WildyAdvancements.onSpellCast(player, staff);
            }
            return firedAny;
        }
        return true;
    }

    public boolean hasRequiredRunes(Player player) {
        for (Supplier<? extends Item> req : spec.requiredItems()) {
            if (!hasItem(player, req.get())) {
                return false;
            }
        }
        if (spec.preferredAlt() != null && spec.fallbackAlt() != null) {
            return hasItem(player, spec.preferredAlt().get()) || hasItem(player, spec.fallbackAlt().get());
        }
        return true;
    }

    private void consumeRunes(Player player) {
        for (Supplier<? extends Item> req : spec.requiredItems()) {
            consumeItem(player, req.get());
        }
        if (spec.preferredAlt() != null && spec.fallbackAlt() != null) {
            if (hasItem(player, spec.preferredAlt().get())) {
                consumeItem(player, spec.preferredAlt().get());
            } else {
                consumeItem(player, spec.fallbackAlt().get());
            }
        }
    }

    public static float computeCharge(int useTicks) {
        float t = (float) useTicks / 20.0F;
        return (t * t + t * 2.0F) / 3.0F;
    }

    /** Whether the main inventory (hotbar included, armor and offhand excluded) holds {@code item}, as 1.7.10 {@code hasItem}. */
    public static boolean hasItem(Player player, Item item) {
        Inventory inv = player.getInventory();
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack s = inv.getItem(slot);
            if (!s.isEmpty() && s.is(item)) {
                return true;
            }
        }
        return false;
    }

    /** Removes one {@code item} from the first main inventory slot holding it, as 1.7.10 {@code consumeInventoryItem}. */
    public static boolean consumeItem(Player player, Item item) {
        Inventory inv = player.getInventory();
        for (int slot = 0; slot < MAIN_INVENTORY_SIZE; slot++) {
            ItemStack s = inv.getItem(slot);
            if (!s.isEmpty() && s.is(item)) {
                s.shrink(1);
                if (s.isEmpty()) {
                    inv.setItem(slot, ItemStack.EMPTY);
                }
                return true;
            }
        }
        return false;
    }

    public static void syncInventory(Player player) {
        player.inventoryMenu.broadcastChanges();
        if (player.containerMenu != player.inventoryMenu) {
            player.containerMenu.broadcastChanges();
        }
    }

    static InteractionHand handHolding(Player player, ItemStack stack) {
        return player.getOffhandItem() == stack ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    static void damageStaff(ItemStack stack, Player player, InteractionHand hand) {
        damageItem(stack, 1, player, hand);
    }

    /** Wears {@code stack}, held in {@code hand}, by {@code amount}; Creative players take no wear. */
    public static void damageItem(ItemStack stack, int amount, Player player, InteractionHand hand) {
        //? if >=1.21.2 {
        stack.hurtAndBreak(amount, player, hand);
        //?} elif >=1.20.5 {
        /*stack.hurtAndBreak(amount, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        *///?} else {
        /*stack.hurtAndBreak(amount, player, p -> p.broadcastBreakEvent(hand));
        *///?}
    }

    //? if >=1.20.5 {
    static int enchantmentLevel(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        //? if >=1.21.2 {
        var holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key);
        //?} else {
        /*var holder = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(key);
        *///?}
        return holder.map(h -> EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
    }

    static ResourceKey<Enchantment> powerKey() {
        return Enchantments.POWER;
    }

    static ResourceKey<Enchantment> punchKey() {
        return Enchantments.PUNCH;
    }

    static ResourceKey<Enchantment> flameKey() {
        return Enchantments.FLAME;
    }

    static ResourceKey<Enchantment> infinityKey() {
        return Enchantments.INFINITY;
    }
    //?} else {
    /*static int powerLevel(Level level, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, stack);
    }

    static int punchLevel(Level level, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PUNCH_ARROWS, stack);
    }

    static int flameLevel(Level level, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FLAMING_ARROWS, stack);
    }

    static int infinityLevel(Level level, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.INFINITY_ARROWS, stack);
    }
    *///?}
}
