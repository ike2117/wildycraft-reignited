package io.github.ike2117.wildycraft.item;

import java.util.function.IntFunction;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
//? if >=1.21.2 {
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;
//?}

/**
 * The Knife. Recipes that use it return it one point more damaged, or nothing once that would break it
 * ({@code ItemRSSword.getContainerItem}). Forge and NeoForge call the stack-aware remainder methods below through their
 * item extensions; on Fabric, {@code CraftingRemainderMixin} applies {@link #craftingRemainder} to crafting recipes.
 */
public class KnifeItem extends WildySwordItem {
    public KnifeItem(Properties properties) {
        super(WildyToolMaterial.DEFAULT, properties);
    }

    /** The knife left in the crafting grid after a recipe used {@code knife}. */
    public static ItemStack craftingRemainder(ItemStack knife) {
        ItemStack remainder = knife.copy();
        remainder.setCount(1);
        int damage = remainder.getDamageValue() + 1;
        if (damage >= remainder.getMaxDamage()) {
            return ItemStack.EMPTY;
        }
        remainder.setDamageValue(damage);
        return remainder;
    }

    /** Replaces the remainder of every knife slot, given each slot's used stack; Fabric's crafting mixin calls this. */
    public static void replaceCraftingRemainders(NonNullList<ItemStack> remainders, IntFunction<ItemStack> usedStack) {
        for (int i = 0; i < remainders.size(); i++) {
            ItemStack used = usedStack.apply(i);
            if (used.getItem() instanceof KnifeItem) {
                remainders.set(i, craftingRemainder(used));
            }
        }
    }

    //? if >=1.21.2 {
    // NeoForge IItemExtension; unused on Fabric.
    public ItemStackTemplate getCraftingRemainder(ItemInstance instance) {
        if (instance instanceof ItemStackTemplate template) {
            instance = template.create();
        }
        if (instance instanceof ItemStack stack) {
            ItemStack remainder = craftingRemainder(stack);
            return remainder.isEmpty() ? null : ItemStackTemplate.fromNonEmptyStack(remainder);
        }
        return null;
    }
    //?} else {
    /*// Forge IForgeItem and NeoForge IItemExtension; unused on Fabric.
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return craftingRemainder(stack);
    }
    *///?}
}
