package wildycraft.qa;

import io.github.ike2117.wildycraft.item.KnifeItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;

/**
 * The knife comes back from a crafting grid one point more damaged, or not at all once that would break it
 * (ItemRSSword.getContainerItem). Checks Fabric's real path, vanilla's crafting remainder with CraftingRemainderMixin, and
 * KnifeItem's stack-aware remainder for both an ItemStack and an ItemStackTemplate, at damage 0, max-2 and max-1.
 */
final class KnifeChecks {
    private static final int MAX_DAMAGE = 20;

    private KnifeChecks() {
    }

    static void run(Checks checks) {
        KnifeItem knife = (KnifeItem) Reloaded.item("wildycraft:knife");
        int max = new ItemStack(knife).getMaxDamage();
        checks.check("knife durability", max == MAX_DAMAGE, "maxDamage=" + max + " (expected " + MAX_DAMAGE + ")");
        for (int damage : new int[] {0, max - 2, max - 1}) {
            int expected = damage + 1 < max ? damage + 1 : -1;
            String want = expected < 0 ? "EMPTY" : "1xwildycraft:knife@" + expected;

            ItemStack used = knifeAt(knife, damage);
            NonNullList<ItemStack> remainders = CraftingRecipe.defaultCraftingReminder(gridWith(used));
            checks.check("knife damage " + damage + ": crafting grid remainder", describe(remainders.get(0)).equals(want),
                    "remainder=" + describe(remainders.get(0)) + " expected=" + want);
            checks.check("knife damage " + damage + ": used stack unchanged", used.getDamageValue() == damage && used.getCount() == 1,
                    "used=" + describe(used));

            ItemStack stack = knifeAt(knife, damage);
            ItemStackTemplate template = ItemStackTemplate.fromNonEmptyStack(knifeAt(knife, damage));
            checks.check("knife damage " + damage + ": remainder of ItemStack", describe(knife.getCraftingRemainder(stack)).equals(want),
                    "remainder=" + describe(knife.getCraftingRemainder(stack)));
            checks.check("knife damage " + damage + ": remainder of ItemStackTemplate",
                    describe(knife.getCraftingRemainder(template)).equals(want), "remainder=" + describe(knife.getCraftingRemainder(template)));
            checks.check("knife damage " + damage + ": stack and template inputs unchanged",
                    stack.getDamageValue() == damage && stack.getCount() == 1 && template.create().getDamageValue() == damage,
                    "stack=" + describe(stack) + " template=" + describe(template.create()));

            NonNullList<ItemStack> astralRemainders = CraftingRecipe.defaultCraftingReminder(
                    gridWith(Reloaded.stack("minecraft:nether_star"), knifeAt(knife, damage)));
            checks.check("astral shards knife damage " + damage + ": nether star slot empty",
                    astralRemainders.get(0).isEmpty(), describe(astralRemainders.get(0)));
            checks.check("astral shards knife damage " + damage + ": knife remainder",
                    describe(astralRemainders.get(1)).equals(want),
                    "remainder=" + describe(astralRemainders.get(1)) + " expected=" + want);
        }
    }

    private static ItemStack knifeAt(KnifeItem knife, int damage) {
        ItemStack stack = new ItemStack(knife);
        stack.setDamageValue(damage);
        return stack;
    }

    private static CraftingInput gridWith(ItemStack... items) {
        List<ItemStack> slots = new ArrayList<>();
        for (ItemStack item : items) {
            slots.add(item);
        }
        while (slots.size() < 9) {
            slots.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, slots);
    }

    private static String describe(ItemStackTemplate template) {
        return template == null ? "EMPTY" : describe(template.create());
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "EMPTY" : Reloaded.describe(stack) + "@" + stack.getDamageValue();
    }
}
