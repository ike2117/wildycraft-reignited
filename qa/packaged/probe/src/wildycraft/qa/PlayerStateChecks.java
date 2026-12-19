package wildycraft.qa;

import io.github.ike2117.wildycraft.combat.RareDropTable;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

final class PlayerStateChecks {
    static void run(Checks checks, HolderLookup.Provider lookup) {
        var state = new WildyPlayerState();
        var inv = state.inventory();
        var gear = new ItemStack[]{new ItemStack(ModItems.AMULET_OF_GLORY.get()), new ItemStack(Items.STONE, 17),
                new ItemStack(ModItems.RUNE_GLOVES.get()), new ItemStack(ModItems.RING_OF_RECOIL.get())};
        gear[3].setDamageValue(15);
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 4; k++) {
                checks.check("slot " + i + " accepts " + k, inv.canPlaceItem(i, gear[k]) == (i == 1 || i == k), gear[k]);
            }
            inv.setItem(i, gear[i]);
        }
        inv.setItem(0, new ItemStack(Items.STONE));
        checks.check("invalid write preserves equipped amulet", inv.getItem(0).is(ModItems.AMULET_OF_GLORY.get()), inv.getItem(0));
        state.setVengeance(true);
        state.setDisruptionCooldown(73);
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, lookup);
        state.save(output);
        var restored = new WildyPlayerState();
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, lookup, output.buildResult()));
        for (int i = 0; i < 4; i++) {
            checks.check("restored slot " + i, ItemStack.matches(gear[i], restored.item(i)), restored.item(i));
        }
        checks.check("saved spell timers", restored.vengeance() && restored.disruptionCooldown() == 73,
                restored.disruptionCooldown());
        var random = RandomSource.create(1234);
        int rolls = 0;
        int keyHalves = 0;
        for (int i = 0; i < 1000; i++) {
            var drops = RareDropTable.rollTable(random);
            if (!drops.isEmpty() && drops.stream().noneMatch(ItemStack::isEmpty)) rolls++;
            if (drops.stream().anyMatch(s -> s.is(ModItems.TOOTH_HALF.get()) || s.is(ModItems.LOOP_HALF.get()))) keyHalves++;
        }
        checks.check("rare drops including crystal key halves", rolls == 1000 && keyHalves > 0,
                "rolls=" + rolls + " keyHalves=" + keyHalves);
    }
}
