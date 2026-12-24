package io.github.ike2117.wildycraft.equipment;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
//? if >=26.1 {
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
//?} elif >=1.21 {
/*import net.minecraft.core.BlockPos;
*///?}
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.network.chat.Component;
//? if >=1.21 {
import net.minecraft.tags.BlockTags;
//?}
//? if >=26.1 {
import net.minecraft.util.Unit;
//?}
//? if >=1.21 {
import net.minecraft.world.entity.EquipmentSlotGroup;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.entity.LivingEntity;
*///?}
//? if >=1.21 {
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.entity.player.Player;
*///?}
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
//? if <1.21 {
/*import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
*///?}
import net.minecraft.world.item.TooltipFlag;
//? if >=1.21 {
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.item.component.Unbreakable;
*///?}
//? if >=26.1 {
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
//?}
//? if <1.21 {
/*import net.minecraft.world.item.crafting.Ingredient;
*///?}
//? if <26.1 {
/*import net.minecraft.world.level.Level;
*///?}
//? if >=26.1 {
import net.minecraft.world.level.block.Block;
//?}
//? if >=1.21 {
import net.minecraft.world.level.block.Blocks;
//?}
//? if >=1.21 && <26.1 {
/*import net.minecraft.world.level.block.state.BlockState;
*///?}
//? if <1.21 {
/*import org.jetbrains.annotations.Nullable;
*///?}

/**
 * The Scythe of Vitur: a slow two-handed weapon whose charged swing lands up to three hits (see {@link ScytheCombat}).
 *
 * <p>It is not a vanilla sword from 1.21 on, so vanilla's sweep attack never runs next to the scythe's own. On 1.20.1
 * only sword items accept weapon enchantments, so it extends {@code SwordItem} there and {@code PlayerMixin} turns the
 * vanilla sweep off.
 *
 * <p>It never wears out, whatever damage a stack was saved with. It keeps a durability all the same, because that is what
 * makes vanilla and Devotion take an item for enchantable.
 */
//? if >=1.21 {
public final class ScytheOfViturItem extends Item {
//?} else {
/*public final class ScytheOfViturItem extends SwordItem {
*///?}
    /** Added to the player's base attack speed of 4, for 0.5: one full swing every two seconds. */
    public static final float ATTACK_SPEED_BONUS = -3.5F;
    /** Never used up; see above. */
    public static final int DURABILITY = 2031;
    public static final int ENCHANTABILITY = 15;

    public ScytheOfViturItem(Item.Properties properties) {
        //? if >=1.21 {
        super(weaponProperties(properties));
        //?} else {
        /*super(ScytheTier.INSTANCE, attackDamageBonus(), ATTACK_SPEED_BONUS, properties.rarity(Rarity.EPIC).fireResistant());
        *///?}
    }

    /** Added to the player's base attack damage of 1 to make up the damage set in {@link ScytheSettings}. */
    private static int attackDamageBonus() {
        return ScytheSettings.attackDamage() - 1;
    }

    /** Whether a stack is a Scythe of Vitur; null and empty stacks are not. */
    public static boolean isScythe(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ScytheOfViturItem;
    }

    //? if >=1.21 {
    private static Item.Properties weaponProperties(Item.Properties properties) {
        Item.Properties weapon = properties.durability(DURABILITY).rarity(Rarity.EPIC).fireResistant()
                .attributes(attributes()).component(DataComponents.TOOL, bladeTool());
        //? if >=26.1 {
        return weapon.component(DataComponents.UNBREAKABLE, Unit.INSTANCE).enchantable(ENCHANTABILITY)
                .component(DataComponents.WEAPON, new Weapon(0));
        //?} else {
        /*return weapon.component(DataComponents.UNBREAKABLE, new Unbreakable(true));
        *///?}
    }

    private static ItemAttributeModifiers attributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, attackDamageBonus(),
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, ATTACK_SPEED_BONUS,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** Cuts what a vanilla sword cuts, for the same 2 durability per block (none if the item cannot wear out). */
    static Tool bladeTool() {
        //? if >=26.1 {
        HolderGetter<Block> blocks = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        return new Tool(List.of(
                Tool.Rule.minesAndDrops(HolderSet.direct(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COBWEB)), 15.0F),
                Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
                Tool.Rule.overrideSpeed(blocks.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)), 1.0F, 2, false);
        //?} else {
        /*return new Tool(List.of(Tool.Rule.minesAndDrops(List.of(Blocks.COBWEB), 15.0F),
                Tool.Rule.overrideSpeed(BlockTags.SWORD_EFFICIENT, 1.5F)), 1.0F, 2);
        *///?}
    }
    //?}

    //? if >=1.21 && <26.1 {
    /*@Override
    public int getEnchantmentValue() {
        return ENCHANTABILITY;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    /^* Counts as using the weapon, for the statistics. ^/
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }
    *///?}

    //? if >=26.1 {
    @Override
    @SuppressWarnings("deprecation") // The vanilla tooltip hook; Item#appendHoverText is the only per-item entry point.
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> builder, TooltipFlag flag) {
        tooltip(builder);
    }
    //?} elif >=1.21 {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
    }
    *///?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        tooltip(lines::add);
        // Vanilla already writes the line for a stack tagged Unbreakable.
        if (stack.getTag() == null || !stack.getTag().getBoolean("Unbreakable")) {
            lines.add(Component.translatable("item.unbreakable").withStyle(ChatFormatting.BLUE));
        }
    }

    /^*
     * Forge's say in whether a stack can take damage, which it asks before damaging, breaking or repairing it or drawing
     * its bar. Forge adds the method to Item, and common code is not compiled against that, so there is no @Override.
     ^/
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    /^* Vanilla only enchants items that can take damage. ^/
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getCount() == 1;
    }
    *///?}

    private static void tooltip(Consumer<Component> builder) {
        builder.accept(Component.translatable("item.wildycraft.scythe_of_vitur.tooltip.hits").withStyle(ChatFormatting.GOLD));
        builder.accept(Component.translatable("item.wildycraft.scythe_of_vitur.tooltip.two_handed").withStyle(ChatFormatting.GRAY));
    }

    //? if <1.21 {
    /*/^* Netherite-level stats, except that the item itself carries all of the attack damage and nothing repairs it. ^/
    private enum ScytheTier implements Tier {
        INSTANCE;

        @Override
        public int getUses() {
            return DURABILITY;
        }

        @Override
        public float getSpeed() {
            return 9.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 0.0F;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return ENCHANTABILITY;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }
    }
    *///?}
}
