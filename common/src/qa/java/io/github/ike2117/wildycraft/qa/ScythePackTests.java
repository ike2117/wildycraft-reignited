package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.equipment.ScythePack;
//? if <26.1 {
/*import io.github.ike2117.wildycraft.equipment.EquipmentContent;
*///?}
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
//? if <26.1 {
/*import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
*///?}

/** The built-in resource pack that shows the scythe in 3D. */
final class ScythePackTests {
    /** A resource reload on a busy machine, with the loading overlay fading out after it. */
    private static final int RELOAD_TICKS = 600;

    private ScythePackTests() {
    }

    /** The pack is there to choose, fits this Minecraft version and does nothing yet. */
    static void offByDefault(QaContext q) {
        q.client(() -> {
            PackRepository packs = q.mc.getResourcePackRepository();
            Pack pack = pack(q);
            QaContext.check(!packs.getSelectedIds().contains(pack.getId()), "the 3D pack should be off by default");
            QaContext.check(!pack.isRequired(), "the player should be able to turn the 3D pack on and off");
            QaContext.check(pack.getCompatibility().isCompatible(), "the 3D pack should fit this version, is "
                    + pack.getCompatibility());
            QaContext.equal(pack.getTitle().getString(), "Wildycraft: 3D Scythe", "name of the 3D pack");
            QaContext.equal(pack.getDescription().getString(), "3D model and icon for the Scythe of Vitur",
                    "description of the 3D pack");
            q.mc.setScreen(new PackSelectionScreen(packs, repository -> { }, q.mc.getResourcePackDirectory(), ScythePack.title()));
        });
        checkModels(q, false);
        q.screenshot("scythe-pack-screen.png");
        q.input.closeScreen();
    }

    /** Turns the pack on or off as the Resource Packs screen does, and waits for the reload. */
    static void toggle(QaContext q, boolean on) {
        boolean changed = q.client(() -> {
            PackRepository packs = q.mc.getResourcePackRepository();
            packs.reload();
            String id = pack(q).getId();
            boolean change = on ? packs.addPack(id) : packs.removePack(id);
            q.mc.options.updateResourcePacks(packs);
            // A restart reads the selection back from the options.
            q.mc.options.loadSelectedResourcePacks(packs);
            QaContext.equal(packs.getSelectedIds().contains(id), on, "3D pack selected after saving the options");
            return change;
        });
        if (!changed) {
            return;
        }
        q.waitClient("resources to reload", RELOAD_TICKS, () -> q.mc.getOverlay() == null && hasModel(q) == on);
        checkModels(q, on);
        q.ticks(5);
    }

    private static boolean hasModel(QaContext q) {
        return q.mc.getResourceManager().getResource(WildycraftMod.id("models/item/scythe_of_vitur_in_hand.json")).isPresent();
    }

    private static void checkModels(QaContext q, boolean on) {
        q.client(() -> {
            QaContext.equal(hasModel(q), on, "3D model file present");
            //? if <26.1 {
            /*QaContext.equal(isModelled(q), on, "scythe drawn with the 3D model");
            *///?}
        });
    }

    //? if <26.1 {
    /*/^* Whether the item's model, which the loader picks from by where the scythe is shown, is the 3D one in hand. ^/
    private static boolean isModelled(QaContext q) {
        return q.mc.getItemRenderer().getItemModelShaper().getItemModel(new ItemStack(EquipmentContent.SCYTHE_OF_VITUR.get()))
                .getQuads(null, null, RandomSource.create(0L)).stream()
                .anyMatch(quad -> quad.getSprite().contents().name().equals(WildycraftMod.id("item/scythe_of_vitur_model")));
    }
    *///?}

    private static Pack pack(QaContext q) {
        return q.mc.getResourcePackRepository().getAvailablePacks().stream()
                .filter(pack -> pack.getId().contains(WildycraftMod.MOD_ID) && pack.getId().endsWith(ScythePack.NAME)).findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("no built-in 3D pack among "
                        + q.mc.getResourcePackRepository().getAvailableIds()));
    }
}
