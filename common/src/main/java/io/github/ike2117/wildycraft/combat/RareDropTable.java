package io.github.ike2117.wildycraft.combat;

import io.github.ike2117.wildycraft.entity.mob.DreamMonster;
import io.github.ike2117.wildycraft.entity.mob.WildyFamiliar;
import io.github.ike2117.wildycraft.player.WildyExtendedInventory;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/**
 * 1.7.10 {@code RSDropEvent}: a player wearing a Ring of Wealth gets a roll on the Rare Drop Table one kill in ten,
 * for mobs with at least 15 base max health. Each roll wears the ring by one point. Loaders call {@link #roll} with
 * the other mob death drops. Clue scrolls and key halves roll independently of the ring.
 */
public final class RareDropTable {
    /** The lowest base max health of a mob that rolls, as 1.7.10 gave weaker mobs no chance. */
    public static final double MIN_HEALTH = 15.0;
    public static final double CHANCE = 0.1;

    private RareDropTable() {
    }

    /**
     * Rolls clue, key and Ring of Wealth drops for {@code entity}, which died on the server from {@code source}.
     *
     * @return the drops to add at the entity, not yet added to the level; empty for no roll
     */
    public static List<ItemEntity> roll(LivingEntity entity, DamageSource source) {
        // Familiars and Dream World monsters never roll (RSDropEvent).
        if (entity.level().isClientSide() || entity instanceof WildyFamiliar || entity instanceof DreamMonster) {
            return List.of();
        }
        AttributeInstance maxHealth = entity.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return List.of();
        double health = maxHealth.getBaseValue();
        List<ItemEntity> drops = new ArrayList<>();
        RandomSource random = entity.getRandom();
        if (health >= MIN_HEALTH && random.nextInt(100) == 0) {
            addDrop(entity, drops, keyHalf(random));
        }
        if (random.nextDouble() < Math.pow(health, 1.15) / 40000.0) {
            addDrop(entity, drops, new ItemStack(ModItems.CLUE_SCROLL.get()));
        }
        if (!(source.getEntity() instanceof ServerPlayer killer)) return drops;

        WildyPlayerState state = WildyPlayerState.of(killer);
        ItemStack ring = state.item(WildyExtendedInventory.SLOT_RING);
        if (!ring.is(ModItems.RING_OF_WEALTH.get()) || health < MIN_HEALTH
                || killer.getRandom().nextDouble() >= CHANCE) {
            return drops;
        }
        for (ItemStack stack : rollTable(entity.getRandom())) {
            addDrop(entity, drops, stack);
        }
        killer.sendSystemMessage(Component.literal("\u00A7eYour Ring of Wealth shines brightly!"));
        if (ring.getDamageValue() + 1 >= ring.getMaxDamage()) {
            state.inventory().setItem(WildyExtendedInventory.SLOT_RING, ItemStack.EMPTY);
            killer.sendSystemMessage(Component.literal("Your Ring of Wealth has disintegrated."));
        } else {
            ring.setDamageValue(ring.getDamageValue() + 1);
            state.markDirty();
        }
        return drops;
    }

    /** One roll of {@code RSDropEvent.dropRareDrop}: the stacks it drops. */
    public static List<ItemStack> rollTable(RandomSource random) {
        int drop = random.nextInt(100);
        int sub = random.nextInt(100);
        if (drop < 40) {
            // Jewels.
            if (sub < 30) {
                return of(ModItems.SAPPHIRE.get(), 1);
            } else if (sub < 75) {
                return of(Items.EMERALD, 1);
            } else if (sub < 85) {
                return of(ModItems.RUBY.get(), 1);
            } else if (sub < 99) {
                return of(Items.DIAMOND, 1);
            }
            return of(ModItems.DRAGONSTONE.get(), 1);
        } else if (drop < 70) {
            // Ores and bars.
            if (sub < 30) {
                return of(Items.COAL, 5);
            } else if (sub < 60) {
                return of(Items.IRON_INGOT, 5);
            } else if (sub < 70) {
                return of(Items.GOLD_INGOT, 5);
            } else if (sub < 85) {
                return of(Items.REDSTONE, 15);
            } else if (sub < 95) {
                return of(ModItems.ADAMANT_BAR.get(), 5);
            }
            return of(ModItems.RUNE_BAR.get(), 5);
        } else if (drop < 80) {
            // Runes.
            if (sub < 20) {
                return of(ModItems.BLOOD_RUNE.get(), 5);
            } else if (sub < 40) {
                return of(ModItems.DEATH_RUNE.get(), 5);
            } else if (sub < 60) {
                return of(ModItems.SOUL_RUNE.get(), 5);
            }
            return of(ModItems.BODY_RUNE.get(), 5);
        } else if (drop < 90) {
            // Food.
            if (sub < 30) {
                return of(ModItems.SPINACH_ROLL.get(), 1);
            } else if (sub < 50) {
                return of(Items.MELON_SEEDS, 3);
            } else if (sub < 60) {
                return of(ModItems.RAW_SWORDFISH.get(), 3);
            } else if (sub < 80) {
                return of(Items.COOKIE, 5);
            }
            return of(Items.GOLDEN_APPLE, 1);
        } else if (drop < 99) {
            // Equipment.
            if (sub < 50) {
                return of(Items.IRON_SWORD, 1);
            } else if (sub < 70) {
                return of(Items.DIAMOND_SWORD, 1);
            } else if (sub < 80) {
                return of(ModItems.ADAMANT_LONGSWORD.get(), 1);
            } else if (sub < 90) {
                return of(ModItems.EARTH_BATTLESTAFF.get(), 1);
            } else if (sub < 95) {
                return of(ModItems.DRAGON_MED_HELM.get(), 1);
            }
            return of(ModItems.RUNE_ARROW.get(), 20);
        }
        return List.of(keyHalf(random));
    }

    private static ItemStack keyHalf(RandomSource random) {
        return new ItemStack(random.nextBoolean() ? ModItems.TOOTH_HALF.get() : ModItems.LOOP_HALF.get());
    }

    private static void addDrop(LivingEntity entity, List<ItemEntity> drops, ItemStack stack) {
        ItemEntity drop = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), stack);
        drop.setDefaultPickUpDelay();
        drops.add(drop);
    }

    /** {@code dropItem(item, count)}: one stack of {@code count}. */
    private static List<ItemStack> of(ItemLike item, int count) {
        return List.of(new ItemStack(item, count));
    }
}
