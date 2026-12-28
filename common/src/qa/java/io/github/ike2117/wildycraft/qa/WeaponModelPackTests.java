package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.client.equipment.WeaponModelPack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
//? if >=26.1 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
//?}
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

/** The built-in resource pack that shows weapons in 3D. */
final class WeaponModelPackTests {
    /** Just fits the whole player, so that plates and trims are large enough to judge. */
    static final int TORVA_FOV = 52;

    private static final List<String> TORVA = List.of("torva_full_helm", "torva_platebody", "torva_platelegs", "avernic_boots");

    private WeaponModelPackTests() {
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
            QaContext.equal(pack.getTitle().getString(), "Wildycraft: 3D Models", "name of the 3D pack");
            QaContext.equal(pack.getDescription().getString(), "3D scimitars, abyssal weapons, Scythe of Vitur and Torva armor",
                    "description of the 3D pack");
            q.mc.setScreen(new PackSelectionScreen(packs, repository -> { }, q.mc.getResourcePackDirectory(), WeaponModelPack.title()));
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
        q.waitForResources(() -> q.mc.getOverlay() == null && hasModel(q) == on);
        checkModels(q, on);
        q.ticks(5);
    }

    private static boolean hasModel(QaContext q) {
        return q.mc.getResourceManager().getResource(WildycraftMod.id("models/item/scythe_of_vitur_in_hand.json")).isPresent();
    }

    private static void checkModels(QaContext q, boolean on) {
        q.client(() -> {
            QaContext.equal(WeaponModelPack.enabled(), on, "articulated equipment enabled");
            QaContext.equal(hasModel(q), on, "3D model file present");
            for (String weapon : WEAPONS) {
                checkModel(q, weapon, on);
            }
            checkModel(q, "scythe_of_vitur", on);
        });
    }

    private static final List<String> WEAPONS = List.of("mithril_scimitar", "adamant_scimitar", "rune_scimitar",
            "dragon_scimitar", "abyssal_whip", "abyssal_tentacle");

    private static void checkModel(QaContext q, String weapon, boolean on) {
        //? if >=26.1 {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(WildycraftMod.id(weapon)));
        for (ItemDisplayContext view : List.of(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND, ItemDisplayContext.FIRST_PERSON_LEFT_HAND,
                ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, ItemDisplayContext.GUI)) {
            ItemStackRenderState state = new ItemStackRenderState();
            q.mc.getItemModelResolver().updateForLiving(state, stack, view, q.mc.player);
            var material = state.pickParticleMaterial(RandomSource.create(0L));
            String icon = weapon.equals("scythe_of_vitur") ? "_icon" : "";
            String suffix = on ? (view == ItemDisplayContext.GUI ? icon : "_model") : "";
            QaContext.check(material != null && material.sprite().contents().name().equals(WildycraftMod.id("item/" + weapon + suffix)),
                    "wrong model for " + weapon + " in " + view + ": " + material);
        }
        //?} else {
        /*ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(WildycraftMod.id(weapon)));
        boolean modelled = q.mc.getItemRenderer().getItemModelShaper().getItemModel(stack)
                .getQuads(null, null, RandomSource.create(0L)).stream()
                .anyMatch(quad -> quad.getSprite().contents().name().equals(WildycraftMod.id("item/" + weapon + "_model")));
        QaContext.equal(modelled, on, weapon + " 3D model in hand");
        *///?}
    }

    static void weapons(QaContext q) {
        boolean all = q.spec.pictures();
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        try {
            q.client(() -> {
                q.mc.options.resourcePacks.add("mod/wildycraft:resourcepacks/scythe_3d");
                PackRepository packs = q.mc.getResourcePackRepository();
                q.mc.options.loadSelectedResourcePacks(packs);
                QaContext.check(packs.getSelectedIds().contains(pack(q).getId()), "lost old pack selection");
                q.mc.options.resourcePacks.remove(pack(q).getId());
                q.mc.options.loadSelectedResourcePacks(packs);
            });
            checkModels(q, false);
            if (all) {
                flat(q);
            }
            q.cmd("item replace entity @s weapon.mainhand with air");
            q.cmd("item replace entity @s armor.head with wildycraft:torva_full_helm",
                    "item replace entity @s armor.chest with wildycraft:torva_platebody",
                    "item replace entity @s armor.legs with wildycraft:torva_platelegs",
                    "item replace entity @s armor.feet with wildycraft:avernic_boots");
            armor(q, "default");
            toggle(q, true);
            armor(q, "ornate");
            offHandPose(q);
            for (String weapon : all ? WEAPONS : List.of("dragon_scimitar")) {
                inHand(q, weapon);
            }
            q.cmd("item replace entity @s weapon.offhand with air");
            if (all) {
                q.input.hold("wildycraft:dragon_scimitar");
                q.client(() -> q.mc.player.setYRot(45));
                q.ticks(10);
                q.screenshot("dragon-scimitar-solo.png");
            }
            for (String weapon : all ? List.of("abyssal_whip", "abyssal_tentacle") : List.of("abyssal_whip")) {
                lashes(q, weapon);
            }
            q.cmd("item replace entity @s weapon.offhand with air", "item replace entity @s weapon.mainhand with air",
                    "tp @s ~ ~ ~ 0 15", "summon husk ~ ~ ~2.5 {IsBaby:1b,NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
            String equip = "item replace entity @e[type=husk,limit=1,sort=nearest] armor.";
            q.cmd(equip + "head with wildycraft:dragon_med_helm", equip + "chest with wildycraft:dragon_platebody",
                    equip + "legs with wildycraft:dragon_platelegs", equip + "feet with wildycraft:dragon_boots");
            q.ticks(15);
            q.screenshot("baby-armor.png");
            q.discardMobs();
            ScytheSwitchTests.withModel(q);
        } finally {
            q.discardMobs();
            q.resetView();
            toggle(q, false);
            EquipmentTests.difficulty(q, original);
        }
    }

    /** The weapons without the pack. */
    private static void flat(QaContext q) {
        for (String weapon : WEAPONS) {
            q.input.hold("wildycraft:" + weapon);
            q.ticks(12);
            q.screenshot(weapon + "-flat.png");
            if (weapon.endsWith("_scimitar")) {
                q.cmd("item replace entity @s weapon.offhand with wildycraft:" + weapon);
                q.ticks(10);
                profiles(q, weapon + "-flat");
                q.cmd("item replace entity @s weapon.offhand with air");
            }
        }
    }

    /** The Torva armor in one of its two looks. */
    private static void armor(QaContext q, String style) {
        torva(q, style);
        if (q.spec.pictures()) {
            enchanted(q, style);
            small(q, style, TORVA);
        }
    }

    /** One of a weapon in each hand. */
    private static void inHand(QaContext q, String weapon) {
        q.resetView();
        q.input.hold("wildycraft:" + weapon);
        q.cmd("item replace entity @s weapon.offhand with wildycraft:" + weapon);
        q.ticks(15);
        q.screenshot(weapon + "-first.png");
        if (!q.spec.pictures()) {
            return;
        }
        ProgressionArmorTests.portrait(q, weapon + "-third.png");
        if (weapon.endsWith("_scimitar")) {
            profiles(q, weapon + "-pack");
        }
    }

    private static void lashes(QaContext q, String weapon) {
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.input.hold("wildycraft:" + weapon);
        q.client(() -> q.mc.player.setYRot(-65));
        if (q.spec.pictures()) {
            lash(q, weapon, "third");
        }
        q.resetView();
        lash(q, weapon, "first");
    }

    /** A baby and a small armor stand, whose proportions the plates are not made for, both with a whip and these pieces on, head to feet. */
    static void small(QaContext q, String style, List<String> pieces) {
        q.cmd("tp @s ~ ~ ~ 0 15", "summon husk ~0.7 ~ ~2.2 {IsBaby:1b,NoAI:1b,Silent:1b,Rotation:[180f,0f]}",
                "summon armor_stand ~-0.7 ~ ~2.2 {Small:1b,ShowArms:1b,Rotation:[180f,0f]}");
        for (String mob : List.of("husk", "armor_stand")) {
            String equip = "item replace entity @e[type=" + mob + ",limit=1,sort=nearest] ";
            for (int i = 0; i < pieces.size(); i++) {
                if (!pieces.get(i).isEmpty()) {
                    q.cmd(equip + "armor." + ProgressionArmorTests.SLOTS.get(i).getName() + " with wildycraft:" + pieces.get(i));
                }
            }
            q.cmd(equip + "weapon.mainhand with wildycraft:abyssal_whip");
        }
        q.ticks(15);
        q.screenshot("small-" + style + ".png");
        q.cmd("kill @e[type=armor_stand]");
        q.discardMobs();
    }

    /** A 3D whip in the off hand of a player with a scythe is hidden, and must not move the arm off the shaft either. */
    private static void offHandPose(QaContext q) {
        //? if <26.1 {
        /*q.input.hold(EquipmentTests.SCYTHE);
        q.ticks(20);
        q.client(() -> {
            var player = q.mc.player;
            var renderer = (net.minecraft.client.renderer.entity.player.PlayerRenderer) q.mc.getEntityRenderDispatcher().getRenderer(player);
            var model = renderer.getModel();
            var offArm = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT ? model.leftArm : model.rightArm;
            ItemStack before = player.getOffhandItem();
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            model.setupAnim(player, 0, 0, player.tickCount + 0.5F, 0, 0);
            float bare = offArm.xRot;
            player.setItemInHand(InteractionHand.OFF_HAND, QaItems.stack("abyssal_whip"));
            model.setupAnim(player, 0, 0, player.tickCount + 0.5F, 0, 0);
            float whip = offArm.xRot;
            player.setItemInHand(InteractionHand.OFF_HAND, before);
            QaContext.near(whip, bare, 0.001, "off arm on the scythe with a whip in the off hand");
        });
        q.cmd("item replace entity @s weapon.mainhand with air");
        *///?}
    }

    private static void profiles(QaContext q, String name) {
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.client(() -> q.mc.player.setYRot(0));
        q.ticks(6);
        portrait(q, name + "-right", 65);
        portrait(q, name + "-left", -65);
        q.resetView();
    }

    private static void torva(QaContext q, String style) {
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.client(() -> {
            q.mc.player.setXRot(4);
            q.mc.player.setYRot(0);
        });
        int fov = q.client(() -> {
            int original = q.mc.options.fov().get();
            q.mc.options.fov().set(TORVA_FOV);
            return original;
        });
        q.ticks(25);
        portrait(q, "torva-" + style + "-front", 0);
        portrait(q, "torva-" + style + "-angle", 45);
        portrait(q, "torva-" + style + "-side", 90);
        q.view(CameraType.THIRD_PERSON_BACK, true);
        q.ticks(5);
        portrait(q, "torva-" + style + "-back", 0);
        portrait(q, "torva-" + style + "-back-angle", 45);
        q.client(() -> q.mc.options.fov().set(fov));
    }

    /** Enchanted gear shimmers, plates and lash included. Leaves the same armor on without the enchantments. */
    private static void enchanted(QaContext q, String style) {
        List<ItemStack> plain = q.server(() -> {
            List<ItemStack> worn = new ArrayList<>();
            for (EquipmentSlot slot : ProgressionArmorTests.SLOTS) {
                ItemStack piece = q.player().getItemBySlot(slot);
                worn.add(piece.copy());
                QaItems.enchant(q, piece, Enchantments.UNBREAKING, 3);
            }
            q.player().setItemInHand(InteractionHand.MAIN_HAND,
                    QaItems.enchant(q, QaItems.stack("abyssal_whip"), Enchantments.SHARPNESS, 5));
            return worn;
        });
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.ticks(15);
        portrait(q, "enchanted-" + style + "-third", 45);
        // Plates with and without the glint in one suit share their buffers.
        q.server(() -> {
            q.player().setItemSlot(EquipmentSlot.HEAD, plain.get(0).copy());
            q.player().setItemSlot(EquipmentSlot.LEGS, plain.get(2).copy());
        });
        q.ticks(5);
        portrait(q, "enchanted-" + style + "-mixed", 45);
        q.resetView();
        q.ticks(15);
        q.client(() -> q.mc.player.swing(InteractionHand.MAIN_HAND));
        // The 3D lash is out of view at rest and stretched out by now.
        q.ticks(3);
        q.captureFrame("enchanted-" + style + "-first.png", 1);
        q.server(() -> {
            for (int i = 0; i < plain.size(); i++) {
                q.player().setItemSlot(ProgressionArmorTests.SLOTS.get(i), plain.get(i));
            }
            q.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
    }

    static void portrait(QaContext q, String name, float yaw) {
        q.client(() -> {
            q.mc.player.yBodyRotO = yaw;
            q.mc.player.setYBodyRot(yaw);
            q.mc.player.yHeadRotO = yaw;
            q.mc.player.setYHeadRot(yaw);
        });
        q.captureFrame(name + ".png", 1);
    }

    private static void lash(QaContext q, String weapon, String view) {
        q.ticks(15);
        q.client(() -> {
            q.mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            if ("third".equals(view)) {
                q.mc.player.yBodyRotO = 0;
                q.mc.player.setYBodyRot(0);
            }
        });
        for (int i = 0; i < 8; i++) {
            q.ticks(1);
            q.captureFrame(weapon + "-lash-" + view + "-" + i + ".png", 1);
        }
    }

    private static Pack pack(QaContext q) {
        return q.mc.getResourcePackRepository().getAvailablePacks().stream()
                .filter(pack -> pack.getId().contains(WildycraftMod.MOD_ID) && pack.getId().endsWith(WeaponModelPack.NAME)).findFirst()
                .orElseThrow(() -> new QaContext.QaFailure("no built-in 3D pack among "
                        + q.mc.getResourcePackRepository().getAvailableIds()));
    }
}
