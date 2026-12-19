package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.*;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.combat.CreatureWeaponBonuses;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DagannothMotherEntity extends WildyBoss implements WildyDagannoth {
    public DagannothMotherEntity(EntityType<? extends DagannothMotherEntity> type, Level level) {
        super(type, level, 1000, true);
        setVariant(1);
        addRangedGoal(0.3, 30, 10);
    }

    public static AttributeSupplier.Builder attributes() {
        return stats(1000, 0.9, 50.0);
    }

    private int hits = 2;
    private int remaining = 5;
    // WildyMonster synchronizes and saves the defense (ones) and attack style (tens).
    private int style() { return variant() / 10; }
    private int defense() { return variant() % 10; }

    public String texture() {
        return "textures/entity/mob/dagannoth_mother_" + switch (defense()) {
            case 2 -> "water";
            case 3 -> "earth";
            case 4 -> "fire";
            case 5 -> "ranged";
            case 6 -> "melee";
            default -> "air";
        } + ".png";
    }

    private void countHit() {
        if (--hits < 0) {
            hits = 5;
            setVariant(10 * random.nextInt(3) + defense());
        }
    }

    @Override
    protected boolean useRanged() { return style() != 0; }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (style() == 1) spell(target, SpellElement.ICE, 42, 2);
        else arrow(target, 42, 2);
        countHit();
    }

    @Override
    protected boolean onWildyAttack(ServerLevel level, Entity target) {
        countHit();
        return super.onWildyAttack(level, target);
    }

    @Override
    protected float incoming(DamageSource source, float amount) {
        SpellElement element = source.getDirectEntity() instanceof SpellBlastEntity blast ? blast.element() : null;
        boolean weakness = switch (defense()) {
            case 2 -> element == SpellElement.ICE;
            case 3 -> element == SpellElement.EARTH || source.is(DamageTypeTags.IS_EXPLOSION);
            case 4 -> element == SpellElement.FIRE || source.is(DamageTypeTags.IS_FIRE);
            case 5 -> source.is(DamageTypeTags.IS_PROJECTILE);
            case 6 -> source.getDirectEntity() instanceof LivingEntity;
            default -> element == SpellElement.AIR;
        };
        if (!weakness) return CreatureWeaponBonuses.isBalmungHit(source)
                ? CreatureWeaponBonuses.balmungDamage(amount, random) : 1;
        if (!source.is(DamageTypeTags.IS_EXPLOSION) && !source.is(DamageTypeTags.IS_FIRE)) {
            countHit();
            if (--remaining < 0) {
                remaining = 3;
                setVariant(10 * style() + 1 + random.nextInt(6));
            }
        }
        return amount;
    }

    @Override
    protected void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        if (source.getEntity() instanceof Player){
            double k = random.nextInt(1000);
            if (k > 750) {
                dropItem(level, ModItems.BLUE_CHARM.get(), 5);
            } else if (k > 500) {
                dropItem(level, ModItems.CRIMSON_CHARM.get(), 5);
            } else if (k > 250) {
                dropItem(level, ModItems.GREEN_CHARM.get(), 5);
            } else {
                dropItem(level, ModItems.GOLD_CHARM.get(), 5);
            }
        }
        int rolls = 3;
        for (int roll = 0; roll < rolls; ++roll) {
            double j = random.nextDouble() * 100;
            if (roll == 0){
                if (j > 94) {
                    dropItem(level, ModItems.BERSERKER_RING.get(), 1);
                } else if (j > 88) {
                    dropItem(level, ModItems.WARRIOR_RING.get(), 1);
                } else if (j > 75) {
                    dropItem(level, ModItems.BALMUNG.get(), 1);
                } else if (j > 65){
                    dropItem(level, ModItems.DRAGON_HATCHET.get(), 1);
                } else if (j > 56){
                    dropItem(level, Items.COAL, 50);
                    dropItem(level, Items.COAL, 50);
                } else if (j > 48){
                    dropItem(level, Items.IRON_INGOT, 60);
                } else if (j > 36){
                    dropItem(level, ModItems.ADAMANT_BAR.get(), 12);
                } else if (j > 29){
                    dropItem(level, ModItems.ADAMANT_PLATEBODY.get(), 1);
                } else if (j > 25){
                    dropItem(level, Items.IRON_HELMET, 1);
                    dropItem(level, Items.IRON_CHESTPLATE, 1);
                    dropItem(level, Items.IRON_LEGGINGS, 1);
                    dropItem(level, Items.IRON_BOOTS, 1);
                } else if (j > 15){
                    dropItem(level, Items.DIAMOND, 21);
                } else if (j > 9){
                    dropItem(level, ModItems.RUNE_LONGSWORD.get(), 1);
                } else if (j > 4){
                    dropItem(level, ModItems.FREMENNIK_BLADE.get(), 3);
                } else {
                    dropItem(level, Items.GOLDEN_APPLE, 4);
                }
            } else if (roll == 1){
                if (j > 90) {
                    dropItem(level, ModItems.SEERS_RING.get(), 1);
                } if (j > 84) {
                    dropItem(level, ModItems.AIR_BATTLESTAFF.get(), 1);
                } else if (j > 79) {
                    dropItem(level, ModItems.EARTH_BATTLESTAFF.get(), 1);
                } else if (j > 74) {
                    dropItem(level, ModItems.ICE_BATTLESTAFF.get(), 1);
                } else if (j > 65) {
                    dropItem(level, ModItems.DRAGON_HATCHET.get(), 1);
                } else if (j > 55) {
                    dropItem(level, ModItems.AIR_RUNE.get(), 50);
                    dropItem(level, ModItems.AIR_RUNE.get(), 50);
                } else if (j > 50) {
                    dropItem(level, ModItems.DEATH_RUNE.get(), 25);
                } else if (j > 40) {
                    dropItem(level, Items.BLAZE_ROD, 5);
                } else if (j > 30) {
                    dropItem(level, Items.MAGMA_CREAM, 15);
                }else if (j > 20) {
                    dropItem(level, Items.NETHER_WART, 15);
                }else if (j > 10) {
                    dropItem(level, Items.GLISTERING_MELON_SLICE, 15);
                } else {
                    dropItem(level, ModItems.FREEZE_STAFF.get(), 3);
                }
            } else {
                if (j > 90) {
                    dropItem(level, ModItems.ARCHERS_RING.get(), 1);
                } if (j > 75) {
                    dropItem(level, ModItems.MAGIC_SHORT_BOW.get(), 1);
                    dropItem(level, ModItems.RUNE_ARROW.get(), 55);
                } else if (j > 65) {
                    dropItem(level, Items.BOW, 1);
                    dropItem(level, Items.ARROW, 50);
                } else if (j > 55) {
                    dropItem(level, ModItems.RUNE_ARROWHEAD.get(), 25);
                } else if (j > 30) {
                    dropItem(level, Items.GOLD_INGOT, 30);
                } else if (j > 15) {
                    dropItem(level, Items.FEATHER, 40);
                }  else {
                    dropItem(level, ModItems.UGTHANKI_KEBAB.get(), 20);
                }
            }
        }
        if (recentlyHit && random.nextInt(200) - WildyLoot.looting(level, source) < 5) dropItem(level, ModItems.RUNE_BAR.get(), 15);
    }
}
