package io.github.ike2117.wildycraft.fabric;

//? if <1.21.2 {
/*import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

// Furnace slot logic for wildycraft:smelting recipes on Fabric before 1.21.2, where vanilla adds one item per smelt
// (used by AbstractFurnaceBlockEntityMixin). The same rules Forge and NeoForge furnaces apply to every recipe:
// the whole result must fit in the output slot, otherwise nothing smelts and the input stays. Gielinor Sand with 61
// glass in the output therefore waits.
public final class CountedSmelting {
    private static final int INPUT = 0, FUEL = 1, OUTPUT = 2;

    private CountedSmelting() {
    }

    public static boolean canBurn(ItemStack result, NonNullList<ItemStack> items, int maxStackSize) {
        if (items.get(INPUT).isEmpty() || result.isEmpty()) {
            return false;
        }
        ItemStack output = items.get(OUTPUT);
        if (output.isEmpty()) {
            return true;
        }
        if (!sameItem(output, result)) {
            return false;
        }
        int total = output.getCount() + result.getCount();
        if (total <= maxStackSize && total <= output.getMaxStackSize()) {
            return true;
        }
        return total <= result.getMaxStackSize();
    }

    public static boolean burn(ItemStack result, NonNullList<ItemStack> items, int maxStackSize) {
        if (!canBurn(result, items, maxStackSize)) {
            return false;
        }
        ItemStack input = items.get(INPUT);
        ItemStack output = items.get(OUTPUT);
        if (output.isEmpty()) {
            items.set(OUTPUT, result.copy());
        } else {
            output.grow(result.getCount());
        }
        if (input.is(Blocks.WET_SPONGE.asItem()) && !items.get(FUEL).isEmpty() && items.get(FUEL).is(Items.BUCKET)) {
            items.set(FUEL, new ItemStack(Items.WATER_BUCKET));
        }
        input.shrink(1);
        return true;
    }

    private static boolean sameItem(ItemStack a, ItemStack b) {
*///?}
//? if >=1.20.5 && <1.21.2 {
/*        return ItemStack.isSameItemSameComponents(a, b);
*///?}
//? if <1.20.5 {
/*        return ItemStack.isSameItemSameTags(a, b);
*///?}
//? if <1.21.2 {
/*    }
}
*///?}
