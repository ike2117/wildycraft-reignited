package wildycraft.qa;

import io.github.ike2117.wildycraft.item.FreezeStaffItem;
import io.github.ike2117.wildycraft.item.LunarStaffItem;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;

/** Verifies M4 dispenser registration and staff item properties on the packaged dedicated server. */
final class MagicChecks {
    private MagicChecks() {
    }

    static void run(Checks checks) {
        for (String rune : new String[]{"air_rune", "water_rune", "earth_rune", "fire_rune"}) {
            Item item = Reloaded.item("wildycraft:" + rune);
            checks.check("dispenser behavior registered for " + rune,
                    DispenserBlock.DISPENSER_REGISTRY.containsKey(item), "present=" + DispenserBlock.DISPENSER_REGISTRY.containsKey(item));
        }
        Item body = Reloaded.item("wildycraft:body_rune");
        checks.check("no dispenser behavior for body_rune", !DispenserBlock.DISPENSER_REGISTRY.containsKey(body), "");

        ItemStack fireStaff = Reloaded.stack("wildycraft:fire_staff");
        checks.check("fire_staff is MagicStaffItem", fireStaff.getItem() instanceof MagicStaffItem, fireStaff.getItem().getClass());
        checks.check("fire_staff maxDamage 300", fireStaff.getMaxDamage() == 300, fireStaff.getMaxDamage());
        checks.check("fire_staff maxStackSize 1", fireStaff.getMaxStackSize() == 1, fireStaff.getMaxStackSize());
        checks.check("fire_staff enchantable 50", fireStaff.get(DataComponents.ENCHANTABLE) != null
                && fireStaff.get(DataComponents.ENCHANTABLE).value() == 50, fireStaff.get(DataComponents.ENCHANTABLE));
        checks.check("fire_staff rejects arrows", !((MagicStaffItem) fireStaff.getItem()).getAllSupportedProjectiles().test(new ItemStack(Items.ARROW)), "");

        ItemStack mysticEarth = Reloaded.stack("wildycraft:mystic_earth_staff");
        checks.check("mystic_earth_staff maxDamage 6000", mysticEarth.getMaxDamage() == 6000, mysticEarth.getMaxDamage());
        checks.check("mystic_earth_staff bonus +35", ((MagicStaffItem) mysticEarth.getItem()).spec().bonusDamage() == 35.0D, "");

        ItemStack lunar = Reloaded.stack("wildycraft:lunar_staff");
        checks.check("lunar_staff is LunarStaffItem", lunar.getItem() instanceof LunarStaffItem, lunar.getItem().getClass());
        checks.check("lunar_staff maxDamage 400", lunar.getMaxDamage() == 400, lunar.getMaxDamage());
        checks.check("lunar_staff enchantable 50", lunar.get(DataComponents.ENCHANTABLE) != null
                && lunar.get(DataComponents.ENCHANTABLE).value() == 50, lunar.get(DataComponents.ENCHANTABLE));

        ItemStack freeze = Reloaded.stack("wildycraft:freeze_staff");
        checks.check("freeze_staff is FreezeStaffItem", freeze.getItem() instanceof FreezeStaffItem, freeze.getItem().getClass());
        checks.check("freeze_staff maxDamage 64", freeze.getMaxDamage() == 64, freeze.getMaxDamage());
    }
}
