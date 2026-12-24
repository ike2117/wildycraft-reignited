package io.github.ike2117.wildycraft.qa;

import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** The raised wings on the Neitiznot helms and Primordial boots, which babies and small armor stands go without. */
final class WingedArmorTests {
    private static final List<String> HELM = List.of("helm_of_neitiznot", "", "", "primordial_boots");
    private static final List<String> FACEGUARD = List.of("neitiznot_faceguard", "", "", "primordial_boots");

    private WingedArmorTests() {
    }

    static void wings(QaContext q) {
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        int fov = q.client(() -> q.mc.options.fov().get());
        try {
            q.cmd("item replace entity @s weapon.mainhand with air");
            q.client(() -> {
                q.mc.options.fov().set(WeaponModelPackTests.TORVA_FOV);
                q.mc.player.setXRot(4);
                q.mc.player.setYRot(0);
            });
            around(q, "helm", HELM);
            around(q, "faceguard", FACEGUARD);
            q.view(CameraType.THIRD_PERSON_FRONT, true);
            enchant(q, EquipmentSlot.HEAD);
            q.ticks(5);
            // Wings with and without the glint in one suit share their buffers.
            WeaponModelPackTests.portrait(q, "wings-mixed", 45);
            enchant(q, EquipmentSlot.FEET);
            q.ticks(5);
            WeaponModelPackTests.portrait(q, "wings-enchanted", 45);
            q.resetView();
            q.client(() -> q.mc.options.fov().set(fov));
            WeaponModelPackTests.small(q, "wings", HELM);
        } finally {
            q.client(() -> q.mc.options.fov().set(fov));
            ProgressionArmorTests.wear(q, List.of("", "", "", ""));
            q.discardMobs();
            q.resetView();
            EquipmentTests.difficulty(q, original);
        }
    }

    private static void around(QaContext q, String name, List<String> pieces) {
        ProgressionArmorTests.wear(q, pieces);
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.ticks(15);
        WeaponModelPackTests.portrait(q, "wings-" + name + "-front", 0);
        WeaponModelPackTests.portrait(q, "wings-" + name + "-angle", 45);
        q.view(CameraType.THIRD_PERSON_BACK, true);
        q.ticks(5);
        WeaponModelPackTests.portrait(q, "wings-" + name + "-back", 0);
    }

    private static void enchant(QaContext q, EquipmentSlot slot) {
        q.server(() -> {
            ItemStack piece = q.player().getItemBySlot(slot);
            QaItems.enchant(q, piece, Enchantments.UNBREAKING, 3);
        });
    }
}
