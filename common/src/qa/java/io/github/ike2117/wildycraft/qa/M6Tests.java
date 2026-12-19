package io.github.ike2117.wildycraft.qa;

import static io.github.ike2117.wildycraft.qa.QaContext.*;
import static io.github.ike2117.wildycraft.registry.ModItems.*;

import com.mojang.authlib.GameProfile;
import io.github.ike2117.wildycraft.client.RsInventoryScreen;
import io.github.ike2117.wildycraft.network.RsInventorySyncPayload;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import io.github.ike2117.wildycraft.client.WildyKeyMappings;
import io.github.ike2117.wildycraft.combat.AccessoryCombatHandler;
import io.github.ike2117.wildycraft.combat.RareDropTable;
import io.github.ike2117.wildycraft.config.WildycraftConfig;
import io.github.ike2117.wildycraft.item.WildyAccessoryItem;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.player.WildyPlayerState;
import java.nio.file.Files;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
//? if >=26.1 {
import net.minecraft.world.entity.animal.cow.Cow;
//?} else {
/*import net.minecraft.world.entity.animal.Cow;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

final class M6Tests {
    static void creative(QaContext q) {
        q.gameMode(GameType.CREATIVE);
        q.input.openInventory();
        var ingredients = q.input.creativeTabItems("ingredients");
        var combat = q.input.creativeTabItems("combat");
        equal(jewelryIngredients().size(), 11, "ingredients");
        equal(accessories().size(), 61, "accessories");
        for (var item : jewelryIngredients()) {
            check(ingredients.contains(id(new ItemStack(item.get()))), "missing " + item.get());
        }
        for (var item : accessories()) {
            check(combat.contains(id(new ItemStack(item.get()))), "missing " + item.get());
            for (var line : ((WildyAccessoryItem) item.get()).tooltip()) {
                check(!line.component().getString().contains(line.key()), "untranslated " + line.key());
            }
        }
        q.input.creativeSearch("amulet");
        q.screenshot("m6-creative.png");
        q.input.closeScreen();
    }

    static void crafting(QaContext q) throws Exception {
        q.gameMode(GameType.SURVIVAL);
        q.setblock(0, QaSuite.FLOOR + 1, 2, "minecraft:crafting_table");
        q.input.aim(0, QaSuite.FLOOR + 1, 2, Direction.NORTH);
        q.input.openContainer(CraftingScreen.class);
        M5Tests.craft(q, "m6-craft-jewelry.png", "wildycraft:sapphire_amulet_unstrung", 1,
                new String[]{"minecraft:gold_ingot 8", "wildycraft:sapphire 1"}, new int[][]{{1,2,3,4,6,7,8,9},{5}});
        for (String gem : List.of("sapphire_amulet_unstrung", "salve_crystal")) {
            M5Tests.craft(q, null, "wildycraft:" + (gem.startsWith("salve") ? "salve_amulet" : "sapphire_amulet"), 1,
                    new String[]{"minecraft:string 5", "wildycraft:" + gem + " 1"}, new int[][]{{1,2,3,4,6},{8}});
        }
        M5Tests.craft(q, null, "wildycraft:amulet_of_magic", 1,
                new String[]{"wildycraft:water_rune 7", "wildycraft:cosmic_rune 1", "wildycraft:sapphire_amulet 1"},
                new int[][]{{1,2,3,4,6,7,9},{5},{8}});
        M5Tests.craft(q, null, "wildycraft:diamond_necklace", 1,
                new String[]{"minecraft:gold_ingot 7", "minecraft:diamond 1"}, new int[][]{{1,2,3,4,6,7,9},{8}});
        M5Tests.craft(q, null, "wildycraft:ruby_bracelet", 1,
                new String[]{"minecraft:gold_ingot 6", "wildycraft:ruby 1"}, new int[][]{{1,3,4,6,7,9},{5}});
        M5Tests.craft(q, null, "wildycraft:rune_gloves", 1,
                new String[]{"wildycraft:rune_bar 2", "minecraft:leather 7"}, new int[][]{{1,4},{2,3,5,6,7,8,9}});
        M5Tests.craft(q, null, "wildycraft:rune_shield", 1,
                new String[]{"wildycraft:rune_bar 3", "minecraft:birch_planks 3"}, new int[][]{{1,2,3},{4,5,6}});
        var cfg = PlatformServices.INSTANCE.configDir().resolve("wildycraft.properties");
        String original = Files.readString(cfg);
        try {
            check(!WildycraftConfig.useLapisRecipe(), "lapis enabled by default");
            Files.writeString(cfg, "useLapisRecipe=true\n");
            WildycraftConfig.load();
            M5Tests.craft(q, null, "wildycraft:sapphire_ring", 1,
                    new String[]{"minecraft:lapis_lazuli 1", "minecraft:gold_ingot 1"}, new int[][]{{1},{4}});
        } finally {
            Files.writeString(cfg, original);
            WildycraftConfig.load();
            q.input.closeScreen();
        }
    }

    private static List<ItemStack> gear() {
        return List.of(new ItemStack(AMULET_OF_FURY.get()), new ItemStack(ANTI_DRAGON_SHIELD.get()),
                new ItemStack(RUNE_GLOVES.get()), new ItemStack(WARRIOR_RING.get()));
    }

    private static boolean matches(Player player, List<ItemStack> expected) {
        var state = WildyPlayerState.of(player);
        for (int i = 0; i < 4; i++) {
            if (!ItemStack.matches(state.item(i), expected.get(i))) return false;
        }
        return true;
    }

    private static void open(QaContext q) {
        q.client(() -> KeyMapping.click(WildyKeyMappings.RS_INVENTORY.getDefaultKey()));
        q.waitClient("RS inventory", 100, () -> q.mc.screen instanceof RsInventoryScreen);
    }

    static void inventory(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.server(() -> {
            var p = q.player();
            var inv = WildyPlayerState.of(p).inventory();
            inv.clearContent();
            inv.setItem(0, new ItemStack(Items.STONE));
            check(inv.isEmpty(), "accepted stone amulet");
            var stacks = gear();
            for (int i = 0; i < 4; i++) p.getInventory().setItem(i, stacks.get(i));
            p.getInventory().setItem(4, new ItemStack(Items.STONE, 23));
            p.getInventory().setItem(5, new ItemStack(Items.IRON_SWORD));
        });
        open(q);
        q.input.waitMenuItem(39, "minecraft:stone", 23);
        q.input.click(39, 0);
        q.input.click(1, 0);
        q.input.waitMenuItem(1, "minecraft:stone", 23);
        q.input.quickMove(1);
        q.input.waitMenuItem(1, "", 0);
        q.input.quickMove(40);
        q.input.waitMenuItem(1, "minecraft:iron_sword", 1);
        q.input.quickMove(1);
        for (int i = 0; i < 4; i++) q.input.quickMove(35 + i);
        q.waitServer("worn items", 80, () -> matches(q.player(), gear()));
        q.waitClient("worn items", 80, () -> matches(q.mc.player, gear()));
        equal(q.count("minecraft:stone"), 23, "returned stone");
        q.screenshot("m6-rs-inventory.png");
        for (int key : new int[]{org.lwjgl.glfw.GLFW.GLFW_KEY_I, org.lwjgl.glfw.GLFW.GLFW_KEY_E,
                org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE}) {
            if (key != org.lwjgl.glfw.GLFW.GLFW_KEY_I) open(q);
            q.client(() -> {
                //? if >=26.1 {
                q.mc.screen.keyPressed(new net.minecraft.client.input.KeyEvent(key, 0, 0));
                //?} else {
                /*q.mc.screen.keyPressed(key, 0, 0);
                *///?}
            });
            q.waitClient("close inventory", 60, () -> q.mc.screen == null);
        }
        q.view(CameraType.THIRD_PERSON_FRONT, true);
        q.screenshot("m6-3p-accessories.png");
        q.server(() -> WildyPlayerState.of(q.player()).inventory().setItem(2, new ItemStack(COMBAT_BRACELET.get())));
        q.waitClient("bracelet", 80, () -> WildyPlayerState.of(q.mc.player).item(2).is(COMBAT_BRACELET.get()));
        q.screenshot("m6-3p-bracelet.png");
        q.resetView();
    }

    static void combatEffects(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.gameRule("naturalRegeneration", false);
        q.cmd("summon minecraft:cow ~2 ~ ~");
        var cow = q.entities(Cow.class, 8, c -> true).get(0);
        q.server(() -> {
            var p = q.player();
            var s = WildyPlayerState.of(p);
            var inv = s.inventory();
            inv.clearContent();
            inv.setItem(0, new ItemStack(AMULET_OF_STRENGTH.get()));
            inv.setItem(3, new ItemStack(WARRIOR_RING.get()));
            near(AccessoryCombatHandler.attackBoost(p, cow, false, false), .30, .001, "melee");
            inv.setItem(0, new ItemStack(AMULET_OF_MAGIC.get()));
            inv.setItem(2, new ItemStack(LUNAR_GLOVES.get()));
            inv.setItem(3, new ItemStack(SEERS_RING.get()));
            near(AccessoryCombatHandler.attackBoost(p, cow, false, true), .34, .001, "magic");
            inv.setItem(2, new ItemStack(RED_DHIDE_VAMBRACES.get()));
            inv.setItem(3, new ItemStack(ARCHERS_RING.get()));
            near(AccessoryCombatHandler.attackBoost(p, cow, true, false), .18, .001, "ranged");
            inv.setItem(1, new ItemStack(Items.IRON_SWORD));
            near(AccessoryCombatHandler.offHandSwordDamage(p, 3), 1, .001, "dual wield");
            equal(s.item(1).getDamageValue(), 1, "sword wear");
            inv.clearContent();
            var dmg = p.damageSources();
            inv.setItem(1, new ItemStack(ANTI_DRAGON_SHIELD.get()));
            near(AccessoryCombatHandler.defend(p, dmg.onFire(), 10), .95, .001, "fire");
            inv.setItem(1, new ItemStack(IRON_SHIELD.get()));
            near(AccessoryCombatHandler.defend(p, dmg.generic(), 30), 27, .001, "shield");
            equal(s.item(1).getDamageValue(), 3, "wear");
            s.item(1).setDamageValue(399);
            AccessoryCombatHandler.defend(p, dmg.generic(), 30);
            check(s.item(1).isEmpty(), "broken shield");
            inv.setItem(2, new ItemStack(BRACELET_OF_INOCULATION.get()));
            p.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
            near(AccessoryCombatHandler.defend(p, dmg.wither(), 4), 0, .001, "wither");
            check(!p.hasEffect(MobEffects.WITHER) && s.item(2).getDamageValue() == 20, "cleanse");
            inv.clearContent();
            inv.setItem(3, new ItemStack(RING_OF_RECOIL.get()));
            s.item(3).setDamageValue(399);
            float hp = cow.getHealth();
            AccessoryCombatHandler.defend(p, dmg.mobAttack(cow), 5);
            near(cow.getHealth(), hp - 1, .001, "recoil");
            check(s.item(3).isEmpty(), "broken recoil");
            p.setHealth(2);
            inv.setItem(0, new ItemStack(PHOENIX_NECKLACE.get()));
            near(AccessoryCombatHandler.defend(p, dmg.generic(), 5), 0, .001, "necklace");
            check(s.item(0).isEmpty() && p.getHealth() == p.getMaxHealth(), "heal");
            p.setHealth(1);
            inv.setItem(3, new ItemStack(RING_OF_LIFE.get()));
            near(AccessoryCombatHandler.defend(p, dmg.generic(), 5), 5, .001, "no spawn");
        });
        q.cmd("spawnpoint @s 5 -60 5");
        q.server(() -> {
            var p = q.player();
            var s = WildyPlayerState.of(p);
            p.setHealth(1);
            near(AccessoryCombatHandler.defend(p, p.damageSources().generic(), 5), 0, .001, "life");
            check(s.item(3).isEmpty() && p.getX() == 5.5, "teleport");
            s.inventory().setItem(3, new ItemStack(RING_OF_WEALTH.get()));
            var source = p.damageSources().playerAttack(p);
            boolean dropped = false;
            for (int i = 0; i < 500 && !dropped; i++) dropped = !RareDropTable.roll(p, source).isEmpty();
            check(dropped && s.item(3).getDamageValue() > 0, "wealth");
            s.inventory().clearContent();
            s.inventory().setItem(2, new ItemStack(REGEN_BRACELET.get()));
            p.setHealth(10);
        });
        q.waitServer("regen", 100, () -> q.player().getHealth() >= 11);
        q.gameRule("naturalRegeneration", true);
    }

    static void persistence(QaContext q) {
        q.gameMode(GameType.SURVIVAL);
        q.server(() -> {
            var inventory = WildyPlayerState.of(q.player()).inventory();
            var stacks = gear();
            for (int i = 0; i < stacks.size(); i++) inventory.setItem(i, stacks.get(i));
        });
        q.client(() -> QaCompat.leaveWorld(q.mc));
        q.waitClient("title", 1200, () -> q.mc.level == null && q.mc.getSingleplayerServer() == null
                && q.mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen);
        q.client(() -> QaCompat.openWorld(q.mc, QaSuite.WORLD));
        q.waitClient("reconnected", 1200, () -> q.mc.player != null && q.mc.level != null && q.mc.screen == null);
        q.waitServer("restored gear", 100, () -> matches(q.player(), gear()));
        q.waitClient("synced gear", 100, () -> matches(q.mc.player, gear()));
        open(q);
        q.screenshot("m6-restored.png");
        q.input.closeScreen();
        var observer = q.client(() -> {
            var remote = new RemotePlayer(q.mc.level, new GameProfile(java.util.UUID.randomUUID(), "Observer"));
            //? if >=1.20.5 {
            q.mc.level.addEntity(remote);
            //?} else {
            /*q.mc.level.putNonPlayerEntity(remote.getId(), remote);
            *///?}
            return remote;
        });
        try {
            q.server(() -> PlatformServices.INSTANCE.sendToPlayer(q.player(), new RsInventorySyncPayload(observer.getId(), gear())));
            q.waitClient("remote gear", 100, () -> matches(observer, gear()));
            q.server(() -> PlatformServices.INSTANCE.sendToPlayer(q.player(), new RsInventorySyncPayload(observer.getId(),
                    java.util.Collections.nCopies(4, ItemStack.EMPTY))));
            q.waitClient("remote gear removed", 100, () -> WildyPlayerState.of(observer).inventory().isEmpty());
            q.client(() -> check(matches(q.mc.player, gear()), "remote packet changed local gear"));
        } finally {
            q.client(() -> q.mc.level.removeEntity(observer.getId(), Entity.RemovalReason.DISCARDED));
        }
        q.gameMode(GameType.CREATIVE);
        for (String dimension : List.of("the_nether", "overworld")) {
            q.cmd("execute in minecraft:" + dimension + " run tp @s 0.5 " + (dimension.equals("overworld") ? -60 : 140) + " 0.5");
            q.waitClient("gear in " + dimension, 500, () -> q.mc.player != null && q.mc.level != null
                    && q.mc.level.dimension().equals(dimension.equals("overworld")
                    ? net.minecraft.world.level.Level.OVERWORLD : net.minecraft.world.level.Level.NETHER)
                    && matches(q.mc.player, gear()) && q.mc.screen == null);
        }
        q.gameMode(GameType.SURVIVAL);
        q.cmd("spawnpoint @s 10 -60 10");
        for (boolean keep : List.of(true, false)) {
            q.gameRule("keepInventory", keep);
            q.ticks(65); // Let spawn protection expire before the next lethal hit.
            var before = q.client(() -> q.mc.player);
            q.cmd("kill @s");
            q.waitClient("death keep=" + keep, 100, () -> q.mc.player.isDeadOrDying());
            q.client(() -> q.mc.player.respawn());
            q.waitClient("respawn", 300, () -> q.mc.player != null && q.mc.player != before && q.mc.player.isAlive() && q.mc.screen == null);
            var expected = keep ? gear() : java.util.Collections.nCopies(4, ItemStack.EMPTY);
            q.waitServer("server respawn keep=" + keep, 100, () -> matches(q.player(), expected));
            q.waitClient("client respawn keep=" + keep, 100, () -> matches(q.mc.player, expected));
            if (keep) {
                q.server(() -> near(AccessoryCombatHandler.attackBoost(q.player(), q.player(), false, false),
                        .28, .001, "respawned melee bonus"));
            } else {
                var drops = q.droppedItems(10, -60, 10, 8);
                for (var stack : gear()) equal(java.util.Collections.frequency(drops, describe(stack)), 1, "drop " + stack);
            }
        }
    }
}
