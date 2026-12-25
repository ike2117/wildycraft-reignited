package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.WhipPoison;
import io.github.ike2117.wildycraft.equipment.WildyWhipItem;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
import io.github.ike2117.wildycraft.prayer.PrayerBonus;
import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerService;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.util.ArrayList;
import java.util.List;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

/** The Abyssal Whip, the Abyssal Tentacle and the recipe from one to the other. */
final class WhipTests {
    private static final String WHIP = "abyssal_whip";
    private static final String TENTACLE = "abyssal_tentacle";
    private static final String KRAKEN = "kraken_tentacle";
    private static final int POISON_ROLLS = 400;

    private WhipTests() {
    }

    static void whips(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        Difficulty original = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        q.input.openInventory();
        ProgressionTests.listed(q, "combat", List.of(WHIP, TENTACLE));
        ProgressionTests.listed(q, "ingredients", List.of(KRAKEN));
        q.input.closeScreen();
        q.gameMode(GameType.SURVIVAL);
        double originalCrit = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.server(() -> {
                ProgressionTests.weapon(WHIP, 3000, 16, 9.0, 1.8);
                ProgressionTests.weapon(TENTACLE, 3400, 17, 9.75, 1.8);
                rare();
                for (String whip : List.of(WHIP, TENTACLE)) {
                    enchantments(q, QaItems.stack(whip));
                    repairs(q, whip);
                }
                QaContext.check(!WildyWhipItem.isPoisonous(null) && !WildyWhipItem.isPoisonous(ItemStack.EMPTY)
                        && !WildyWhipItem.isPoisonous(QaItems.stack(WHIP)) && WildyWhipItem.isPoisonous(QaItems.stack(TENTACLE)),
                        "only the tentacle should be poisonous");
                upgrade(q);
                //? if <1.21 {
                /*capabilities(q);
                *///?}
            });
            tooltips(q);
            PrayerTests.equipBook(q);
            PrayerTests.setPreset(q, 0, PrayerSlot.PIETY.bit());
            held(q, WHIP, 9.0, "progression-whip.png");
            held(q, TENTACLE, 9.75, "progression-tentacle.png");
            poison(q);
            shield(q);
        } finally {
            ProgressionArmorTests.wear(q, List.of("", "", "", ""));
            EquipmentTests.apothicCritBase(q, originalCrit);
            q.discardMobs();
            EquipmentTests.difficulty(q, original);
        }
        q.note("whips strike one target, upgrade keeps the enchantments");
    }

    private static void rare() {
        for (String item : List.of(WHIP, TENTACLE, KRAKEN)) {
            ItemStack stack = QaItems.stack(item);
            QaContext.equal(stack.getRarity(), Rarity.RARE, item + " rarity");
            //? if >=26.1 {
            QaContext.check(stack.has(DataComponents.DAMAGE_RESISTANT), item + " should be fireproof");
            //?} elif >=1.21 {
            /*QaContext.check(stack.has(DataComponents.FIRE_RESISTANT), item + " should be fireproof");
            *///?} else {
            /*QaContext.check(stack.getItem().isFireResistant(), item + " should be fireproof");
            *///?}
            QaContext.equal(stack.getMaxStackSize(), item.equals(KRAKEN) ? 64 : 1, item + " stack size");
        }
    }

    private static void enchantments(QaContext q, ItemStack stack) {
        //? if >=1.21 {
        for (var key : List.of(Enchantments.SHARPNESS, Enchantments.LOOTING, Enchantments.FIRE_ASPECT, Enchantments.KNOCKBACK,
                Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.VANISHING_CURSE, PrayerBonus.DEVOTION)) {
            EquipmentTests.enchantable(q, stack, PrayerItemTests.enchantment(q, key), true);
        }
        EquipmentTests.enchantable(q, stack, PrayerItemTests.enchantment(q, Enchantments.SWEEPING_EDGE), false);
        //?} else {
        /*for (var enchantment : List.of(Enchantments.SHARPNESS, Enchantments.MOB_LOOTING, Enchantments.FIRE_ASPECT,
                Enchantments.KNOCKBACK, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.VANISHING_CURSE,
                PrayerBonus.DEVOTION.get())) {
            EquipmentTests.enchantable(q, stack, enchantment, true);
        }
        EquipmentTests.enchantable(q, stack, Enchantments.SWEEPING_EDGE, false);
        *///?}
    }

    /** No material repairs a whip, but a second one does. */
    private static void repairs(QaContext q, String whip) {
        ItemStack damaged = QaItems.stack(whip);
        damaged.setDamageValue(2000);
        for (ItemStack material : List.of(new ItemStack(Items.NETHERITE_INGOT), QaItems.stack(KRAKEN), QaItems.stack("rune_bar"))) {
            QaContext.check(QaItems.anvil(q, damaged, material).isEmpty(), material + " should not repair " + whip);
        }
        ItemStack combined = QaItems.anvil(q, damaged, damaged);
        QaContext.check(!combined.isEmpty() && combined.getDamageValue() < 2000, "two whips should combine into a better one");
    }

    /** Both orders in the 2x2 grid keep the whip's data and start its durability over. Call inside server(...). */
    private static void upgrade(QaContext q) {
        List<String> recipes = QaItems.recipes(q);
        QaContext.check(recipes.contains(TENTACLE) && !recipes.contains(WHIP) && !recipes.contains(KRAKEN),
                "only the Abyssal Tentacle should have a recipe, got " + recipes);
        boolean special = q.level().getServer().getRecipeManager().byKey(PrayerTests.recipeKey(TENTACLE)).orElseThrow()
                //? if >=1.21 {
                .value().isSpecial();
                //?} else {
                /*.isSpecial();
                *///?}
        QaContext.check(!special, "the recipe book should list the Abyssal Tentacle");
        ItemStack whip = QaItems.enchant(q, QaItems.stack(WHIP), Enchantments.SHARPNESS, 5);
        //? if >=1.21 {
        QaItems.enchant(q, whip, PrayerBonus.DEVOTION, 2);
        whip.set(DataComponents.CUSTOM_NAME, Component.literal("My Whip"));
        //?} else {
        /*QaItems.enchant(q, whip, PrayerBonus.DEVOTION.get(), 2);
        whip.setHoverName(Component.literal("My Whip"));
        *///?}
        whip.setDamageValue(1234);
        ItemStack kraken = QaItems.stack(KRAKEN);
        for (List<ItemStack> grid : List.of(List.of(whip, kraken, ItemStack.EMPTY, ItemStack.EMPTY),
                List.of(kraken, ItemStack.EMPTY, ItemStack.EMPTY, whip))) {
            ItemStack made = QaItems.craft(q, 2, 2, grid);
            QaContext.equal(QaItems.label(made), "1 wildycraft:" + TENTACLE, "the upgraded whip");
            QaContext.equal(QaItems.level(q, made, Enchantments.SHARPNESS), 5, "Sharpness after the upgrade");
            //? if >=1.21 {
            QaContext.equal(QaItems.level(q, made, PrayerBonus.DEVOTION), 2, "Devotion after the upgrade");
            //?} else {
            /*QaContext.equal(QaItems.level(q, made, PrayerBonus.DEVOTION.get()), 2, "Devotion after the upgrade");
            *///?}
            QaContext.equal(made.getHoverName().getString(), "My Whip", "name after the upgrade");
            QaContext.equal(made.getDamageValue(), 0, "damage after the upgrade");
            QaContext.equal(made.getMaxDamage(), 3400, "durability after the upgrade");
        }
        ItemStack plain = QaItems.craft(q, 2, 1, List.of(QaItems.stack(WHIP), kraken));
        QaContext.check(ItemStack.matches(plain, QaItems.stack(TENTACLE)), "an unused whip should make a plain tentacle, got " + plain);
        QaContext.equal(whip.getDamageValue(), 1234, "damage of the whip in the grid");
    }
    //? if <1.21 {

    /*/^* Forge lets other mods keep data on items outside their tag, which the upgrade has to keep as well. Call inside server(...). ^/
    private static void capabilities(QaContext q) throws Exception {
        QaCapability.attached(() -> {
            ItemStack whip = QaItems.stack(WHIP);
            QaCapability.write(whip, 42);
            QaContext.equal(QaCapability.read(whip), 42, "data of another mod on the whip");
            ItemStack kraken = QaItems.stack(KRAKEN);
            ItemStack made = QaItems.craft(q, 2, 1, List.of(whip, kraken));
            QaContext.equal(QaItems.label(made), "1 wildycraft:" + TENTACLE, "the upgraded whip");
            QaContext.equal(QaCapability.read(made), 42, "data of another mod after the upgrade");
            QaCapability.write(made, 7);
            QaContext.equal(QaCapability.read(whip), 42, "data on the whip in the grid after the tentacle's changed");
            QaContext.equal(QaCapability.read(ItemStack.of(made.save(new CompoundTag()))), 7, "data of the saved tentacle");
        });
    }
    *///?}

    private static void tooltips(QaContext q) {
        String poison = "25% chance to poison for 4 seconds";
        List<String> tentacle = PrayerItemTests.tooltipLines(q, q.server(() -> QaItems.stack(TENTACLE)));
        QaContext.check(tentacle.contains(poison), "the tentacle's tooltip should tell of the poison, got " + tentacle);
        List<String> whip = PrayerItemTests.tooltipLines(q, q.server(() -> QaItems.stack(WHIP)));
        QaContext.check(!whip.contains(poison), "the whip has no poison, got " + whip);
    }

    /** Reach and damage in the hand: bare, with Torva, and with Torva and Piety. The mob next to the target is spared. */
    private static void held(QaContext q, String whip, double damage, String screenshot) {
        ProgressionArmorTests.wear(q, List.of("", "", "", ""));
        q.input.hold("minecraft:stick");
        q.ticks(3);
        double reach = q.server(() -> EquipmentPlatform.entityReach(q.player()));
        q.input.hold("wildycraft:" + whip);
        strikes(q, whip, damage);
        QaContext.near(q.server(() -> EquipmentPlatform.entityReach(q.player())), reach + 0.5, 0.001, whip + " reach");
        ProgressionArmorTests.wearTorva(q);
        strikes(q, whip + " with Torva", damage * 1.20);
        ProgressionArmorTests.portrait(q, screenshot);
        q.resetView();
        q.server(() -> PrayerService.data(q.player()).setPoints(99));
        PrayerTests.toggle(q, true);
        q.ticks(3);
        double prayed = q.server(() -> q.player().getAttributeValue(Attributes.ATTACK_DAMAGE));
        QaContext.near(prayed, damage * 1.20 * 1.15, 0.001, whip + " with Torva and Piety");
        PrayerTests.toggle(q, false);
        q.server(() -> {
            QaContext.check(PrayerCombat.isMeleeWeapon(q.player(), q.player().getMainHandItem()), whip + " should be a melee weapon");
            LivingEntity target = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
            List<String> report = new ArrayList<>();
            double speed = ProgressionArmorTests.attackSpeed(q.player(), ProgressionArmorTests.ALWAYS_CHARGED);
            try {
                ProgressionArmorTests.crits(q, target, report, whip, 0.40, damage * 1.20, () -> q.player().attack(target));
            } finally {
                ProgressionArmorTests.attackSpeed(q.player(), speed);
                EquipmentTests.discard(target);
            }
        });
    }

    /** One charged swing. The armor's crit chance is real, so half as much damage again is a hit too. */
    private static void strikes(QaContext q, String what, double damage) {
        ProgressionTests.swing(q, (target, bystander) -> {
            boolean critical = PrayerTests.apothicCritInstance(q).getValue() > 0.0
                    && target.getHealth() < EquipmentTests.HEALTH - damage * 1.25;
            EquipmentTests.lost(target, critical ? damage * 1.5 : damage, "target of the " + what);
            EquipmentTests.lost(bystander, 0.0, "bystander next to the target of the " + what);
        });
    }

    /** Only the tentacle poisons, only by hitting for damage itself, about a quarter of the time. */
    private static void poison(QaContext q) {
        q.input.hold("wildycraft:" + TENTACLE);
        q.ticks(3);
        q.server(() -> {
            LivingEntity target = EquipmentTests.spawn(q, EntityType.PIG, 0.5, 2.5);
            ServerPlayer player = q.player();
            var sources = q.level().damageSources();
            int hits = poisoned(target, () -> player.attack(target));
            // 100 on average with a deviation of 8.7: outside 6 deviations is a 1 in 500 million chance.
            QaContext.check(hits > 48 && hits < 152, "a quarter of " + POISON_ROLLS + " hits should poison, got " + hits);
            var arrow = PrayerTests.create(q, EntityType.ARROW);
            none(target, "thorns", () -> ServerCompat.hurt(target, q.level(), sources.thorns(player), 5.0F));
            none(target, "an arrow", () -> ServerCompat.hurt(target, q.level(), sources.arrow(arrow, player), 5.0F));
            none(target, "a spell", () -> ServerCompat.hurt(target, q.level(), sources.indirectMagic(player, player), 5.0F));
            none(target, "a hit that is too soon", () -> {
                ServerCompat.hurt(target, q.level(), sources.generic(), 50.0F);
                player.attack(target);
            });
            none(target, "a hit that golden hearts absorb", () -> absorbed(target, player));
            ScytheCritTests.listening(PrayerTests.DAMAGE_EVENT, "LOWEST", WhipTests::nullify,
                    () -> none(target, "a hit that another mod undoes last", () -> player.attack(target)));
            target.setInvulnerable(true);
            none(target, "a hit on an invulnerable mob", () -> player.attack(target));
            target.setInvulnerable(false);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, QaItems.stack(WHIP));
            none(target, "the plain whip", () -> player.attack(target));
            EquipmentTests.discard(target);
            q.note(hits + " of " + POISON_ROLLS + " tentacle hits poisoned");
        });
    }

    /** Takes all damage away, after this mod's own listeners, as it was added later. */
    private static void nullify(Object damageEvent) throws ReflectiveOperationException {
        //? if >=1.21 {
        QaReflect.call(damageEvent, "setNewDamage", 0.0F);
        //?} else {
        /*QaReflect.call(damageEvent, "setAmount", 0.0F);
        *///?}
    }

    private static void absorbed(LivingEntity target, ServerPlayer player) {
        //? if >=1.21 {
        var most = target.getAttribute(Attributes.MAX_ABSORPTION);
        QaContext.check(most != null, "no absorption attribute");
        most.setBaseValue(100.0);
        //?}
        target.setAbsorptionAmount(100.0F);
        player.attack(target);
        target.setAbsorptionAmount(0.0F);
    }

    private static void none(LivingEntity target, String what, Runnable hit) {
        QaContext.equal(poisoned(target, hit), 0, "times " + what + " poisoned");
    }

    private static int poisoned(LivingEntity target, Runnable hit) {
        int poisoned = 0;
        for (int i = 0; i < POISON_ROLLS; i++) {
            target.setHealth(EquipmentTests.HEALTH);
            target.invulnerableTime = 0;
            target.removeAllEffects();
            hit.run();
            MobEffectInstance effect = target.getEffect(MobEffects.POISON);
            if (effect != null) {
                QaContext.equal(effect.getDuration(), WhipPoison.DURATION_TICKS, "poison duration");
                QaContext.equal(effect.getAmplifier(), 0, "poison level");
                poisoned++;
            }
        }
        return poisoned;
    }

    /** One-handed: a shield still blocks next to it. */
    private static void shield(QaContext q) {
        q.input.hold("wildycraft:" + WHIP);
        EquipmentTests.offHand(q, "minecraft:shield");
        var use = q.mc.options.keyUse.getDefaultKey();
        q.client(() -> net.minecraft.client.KeyMapping.set(use, true));
        try {
            q.waitServer("the shield to block next to a whip", 40, () -> q.player().isBlocking());
        } finally {
            q.client(() -> net.minecraft.client.KeyMapping.set(use, false));
            q.input.settle();
        }
    }
}
