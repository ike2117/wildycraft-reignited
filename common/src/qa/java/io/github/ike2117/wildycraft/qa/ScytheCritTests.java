package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerCombat;
import io.github.ike2117.wildycraft.prayer.PrayerSlot;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

/**
 * Crits of the scythe's three hits, in exact damage. A jump crit takes the multiplier that Apothic Attributes and other
 * mods settle on in the loader's crit event for the first hit; Apothic's crit chance is rolled for each hit by itself. A
 * part of a multipart mob takes no jump crit, but living targets beside it do.
 */
final class ScytheCritTests {
    private static final double DEFAULT_CRIT_DAMAGE = 1.5;
    /** How deep another mod's attacks go into one another here. */
    private static final int MAX_NESTED = 3;
    /** A full 40 damage at the 5x that the other mod forces on its own attacks, whatever the swing gets. */
    private static final double NESTED_DAMAGE = 200.0;
    private static final String DRAGON_SIZE = "wildycraft scythe set minecraft:ender_dragon ";

    /** What another mod does in the loader's crit event, whose class differs between Forge and NeoForge. */
    private enum CritEvent {
        //? if >=1.21 {
        FORCE("setCriticalHit", true), REFUSE("setCriticalHit", false);
        private static final String BUS_HOLDER = "net.neoforged.neoforge.common.NeoForge";
        private static final String BUS_API = "net.neoforged.bus.api.";
        private static final String EVENT = "net.neoforged.neoforge.event.entity.player.CriticalHitEvent";
        private static final String SET_MULTIPLIER = "setDamageMultiplier";
        //?} else {
        /*FORCE("setResult", "ALLOW"), REFUSE("setResult", "DENY");
        private static final String BUS_HOLDER = "net.minecraftforge.common.MinecraftForge";
        private static final String BUS_API = "net.minecraftforge.eventbus.api.";
        private static final String EVENT = "net.minecraftforge.event.entity.player.CriticalHitEvent";
        private static final String SET_MULTIPLIER = "setDamageModifier";
        *///?}

        private final String setter;
        private final Object value;

        CritEvent(String setter, Object value) {
            this.setter = setter;
            this.value = value;
        }

        void answer(Object event, float multiplier) throws ReflectiveOperationException {
            QaReflect.call(event, setter, value instanceof String name ? constant("Event$Result", name) : value);
            QaReflect.call(event, SET_MULTIPLIER, multiplier);
        }

        private static Object constant(String type, String name) throws ReflectiveOperationException {
            return Class.forName(BUS_API + type).getField(name).get(null);
        }
    }

    interface Listener {
        void hear(Object event) throws ReflectiveOperationException;
    }

    private ScytheCritTests() {
    }

    static void crits(QaContext q) {
        PrayerTests.setup(q, 99, 99);
        q.gameMode(GameType.SURVIVAL);
        Difficulty originalDifficulty = q.server(() -> q.level().getDifficulty());
        EquipmentTests.difficulty(q, Difficulty.NORMAL);
        double originalChance = EquipmentTests.apothicCritBase(q, 0.0);
        try {
            q.input.hold(EquipmentTests.SCYTHE);
            critDamage(q);
            cleaving(q);
            critChance(q);
            otherMods(q);
            strayEvent(q);
            nestedAttacks(q);
            brokenAttacks(q);
            multipart(q);
            piety(q);
        } finally {
            q.server(() -> critDamage(q, DEFAULT_CRIT_DAMAGE));
            EquipmentTests.apothicCritBase(q, originalChance);
            q.discardMobs();
            EquipmentTests.difficulty(q, originalDifficulty);
        }
    }

    // ---- Helpers. Call inside server(...). ----

    private static void critDamage(QaContext q, double value) {
        PrayerTests.apothicInstance(q, "crit_damage").setBaseValue(value);
    }

    private static void swing(QaContext q, LivingEntity target, boolean jumping) {
        airborne(q, jumping);
        EquipmentTests.hit(q, target);
        airborne(q, false);
    }

    private static void airborne(QaContext q, boolean jumping) {
        q.player().setOnGround(!jumping);
        q.player().fallDistance = jumping ? 1 : 0;
    }

    /** All three hits on one ravager. */
    private static void onRavager(QaContext q, boolean jumping, double expected, String what) {
        LivingEntity ravager = EquipmentTests.spawn(q, EntityType.RAVAGER, 0.5, 2.5);
        swing(q, ravager, jumping);
        EquipmentTests.lost(ravager, expected, what);
        EquipmentTests.discard(ravager);
    }

    /** One hit each on three husks, so that every hit shows. */
    private static void onHusks(QaContext q, boolean jumping, double first, double second, double third, String what) {
        LivingEntity target = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
        LivingEntity near = EquipmentTests.spawn(q, EntityType.HUSK, 1.3, 2.5);
        LivingEntity next = EquipmentTests.spawn(q, EntityType.HUSK, -0.5, 2.5);
        swing(q, target, jumping);
        EquipmentTests.lost(target, first, "first hit, " + what);
        EquipmentTests.lost(near, second, "second hit, " + what);
        EquipmentTests.lost(next, third, "third hit, " + what);
        EquipmentTests.discard(target, near, next);
    }

    // ---- Scenarios ----

    /** Three hits on one target: 1.5x by default, Apothic's crit damage above that, and never less than vanilla's 1.5x. */
    private static void critDamage(QaContext q) {
        EquipmentTests.charged(q, () -> {
            AttributeInstance damage = PrayerTests.apothicInstance(q, "crit_damage");
            QaContext.near(damage.getValue(), DEFAULT_CRIT_DAMAGE, 0.001, "crit damage of a new player");
            onRavager(q, true, 60.0 + 30.0 + 15.0, "jump crit with the default crit damage");
        });
        EquipmentTests.charged(q, () -> {
            critDamage(q, 2.0);
            onRavager(q, true, 80.0 + 40.0 + 20.0, "jump crit with 200% crit damage");
        });
        EquipmentTests.charged(q, () -> onRavager(q, false, 40.0 + 20.0 + 10.0, "no crit with 200% crit damage"));
        EquipmentTests.charged(q, () -> {
            critDamage(q, 1.2);
            onRavager(q, true, 60.0 + 30.0 + 15.0, "jump crit with 120% crit damage");
        });
        q.note("ravager: 105 by default, 140 with 200% crit damage, 70 on the ground, 105 with 120%");
    }

    /** The same for hits that go on to other targets. */
    private static void cleaving(QaContext q) {
        EquipmentTests.charged(q, () -> {
            critDamage(q, DEFAULT_CRIT_DAMAGE);
            onHusks(q, true, 60.0, 30.0, 15.0, "jump crit with the default crit damage");
        });
        EquipmentTests.charged(q, () -> {
            critDamage(q, 2.0);
            onHusks(q, true, 80.0, 40.0, 20.0, "jump crit with 200% crit damage");
        });
        q.note("husks: 60, 30, 15 by default, 80, 40, 20 with 200% crit damage");
    }

    /** Apothic's own crits: once on every hit, and on top of a jump crit. */
    private static void critChance(QaContext q) {
        EquipmentTests.apothicCritBase(q, 1.0);
        EquipmentTests.charged(q, () -> onHusks(q, false, 80.0, 40.0, 20.0, "certain crit with 200% crit damage"));
        EquipmentTests.charged(q, () -> onHusks(q, true, 160.0, 80.0, 40.0, "jump crit and certain crit with 200% crit damage"));
        EquipmentTests.apothicCritBase(q, 0.0);
        q.note("with 100% crit chance: 80, 40, 20 on the ground and 160, 80, 40 in a jump");
    }

    /**
     * What another mod makes of the first hit's crit holds for the other two, however late it answers: nothing in the mod
     * may depend on being the last listener, as one of the same priority can always come after it.
     */
    private static void otherMods(QaContext q) {
        for (String priority : new String[] {"LOW", "LOWEST"}) {
            EquipmentTests.charged(q, () -> answering(CritEvent.FORCE, 3.0F, priority, 1,
                    () -> onHusks(q, true, 120.0, 60.0, 30.0, "jump crit that a mod triples at " + priority)));
            EquipmentTests.charged(q, () -> answering(CritEvent.FORCE, 1.25F, priority, 1,
                    () -> onHusks(q, false, 50.0, 25.0, 12.5, "crit that a mod forces at " + priority)));
            EquipmentTests.charged(q, () -> answering(CritEvent.REFUSE, 3.0F, priority, 1,
                    () -> onHusks(q, true, 40.0, 20.0, 10.0, "jump crit that a mod refuses at " + priority)));
        }
        EquipmentTests.charged(q, () -> onHusks(q, true, 80.0, 40.0, 20.0, "jump crit once the mod is gone"));
        q.note("another mod can change, force and refuse the crit of all three hits, at the lowest priority too");
    }

    /** A mod posts a crit event of its own for the same player and target just before the attack's is settled. */
    private static void strayEvent(QaContext q) {
        EquipmentTests.charged(q, () -> {
            Object[] stray = new Object[1];
            int[] strays = new int[1];
            listening("HIGHEST", event -> {
                if (stray[0] == null) {
                    Object target = QaReflect.call(event, "getTarget");
                    stray[0] = Class.forName(CritEvent.EVENT).getConstructor(Player.class, Entity.class, float.class, boolean.class)
                            .newInstance(q.player(), target, 1.5F, true);
                    Object bus = Class.forName(CritEvent.BUS_HOLDER).getField("EVENT_BUS").get(null);
                    Class.forName(CritEvent.BUS_API + "IEventBus").getMethod("post", Class.forName(CritEvent.BUS_API + "Event"))
                            .invoke(bus, stray[0]);
                }
            }, () -> listening("LOWEST", event -> {
                strays[0] += event == stray[0] ? 1 : 0;
                CritEvent.FORCE.answer(event, event == stray[0] ? 5.0F : 3.0F);
            }, () -> onHusks(q, true, 120.0, 60.0, 30.0, "jump crit after another mod's own event")));
            QaContext.equal(strays[0], 1, "events of the other mod");
        });
        q.note("another mod's own crit event for the same target changes nothing");
    }

    /**
     * A mod attacks other targets before it answers the crit event of the swing's hit, and attacks again from the event
     * of its own attack. The answer still decides all three hits, and the crits of the other attacks do not.
     */
    private static void nestedAttacks(QaContext q) {
        for (int depth = 1; depth <= MAX_NESTED; depth++) {
            int attacks = depth;
            String after = " after " + depth + " nested attacks";
            EquipmentTests.charged(q, () -> attackingFirst(q, CritEvent.FORCE, attacks,
                    () -> onHusks(q, false, 120.0, 60.0, 30.0, "crit that a mod forces" + after)));
            EquipmentTests.charged(q, () -> attackingFirst(q, CritEvent.REFUSE, attacks,
                    () -> onHusks(q, true, 40.0, 20.0, 10.0, "jump crit that a mod refuses" + after)));
            EquipmentTests.charged(q, () -> attackingFirst(q, CritEvent.FORCE, attacks,
                    () -> onHusks(q, true, 120.0, 60.0, 30.0, "jump crit that a mod triples" + after)));
        }
        q.note("attacks from within the crit event leave the swing's own crit alone");
    }

    /** Runs the action while another mod attacks bystanders, each from the crit event of the one before, then answers. */
    private static void attackingFirst(QaContext q, CritEvent answer, int attacks, QaContext.Action action) throws Exception {
        LivingEntity[] bystanders = new LivingEntity[attacks];
        for (int i = 0; i < attacks; i++) {
            bystanders[i] = EquipmentTests.spawn(q, EntityType.HUSK, 0.5 + i, -2.5);
        }
        int[] heard = new int[1];
        listening("LOWEST", event -> {
            int attack = heard[0]++;
            if (attack < attacks) {
                q.player().attack(bystanders[attack]);
            }
            CritEvent decision = attack == 0 ? answer : CritEvent.FORCE;
            decision.answer(event, attack == 0 ? 3.0F : 5.0F);
        }, action);
        QaContext.equal(heard[0], attacks + 1, "crit events of one swing and the attacks within");
        for (LivingEntity bystander : bystanders) {
            EquipmentTests.lost(bystander, NESTED_DAMAGE, "nested attack, forced to 5x");
        }
        EquipmentTests.discard(bystanders);
    }

    /** The same if the mod's own attack is refused by its target, or if it never returns. */
    private static void brokenAttacks(QaContext q) {
        for (boolean broken : new boolean[] {false, true}) {
            String after = broken ? " after an attack that threw" : " after an attack that was refused";
            EquipmentTests.charged(q, () -> attackingInVain(q, CritEvent.FORCE, broken,
                    () -> onHusks(q, false, 120.0, 60.0, 30.0, "crit that a mod forces" + after)));
            EquipmentTests.charged(q, () -> attackingInVain(q, CritEvent.REFUSE, broken,
                    () -> onHusks(q, true, 40.0, 20.0, 10.0, "jump crit that a mod refuses" + after)));
        }
        q.note("nor do attacks that are refused or throw");
    }

    private static void attackingInVain(QaContext q, CritEvent answer, boolean broken, QaContext.Action action) throws Exception {
        Untouchable target = new Untouchable(q, broken);
        listening("LOWEST", event -> {
            try {
                q.player().attack(target);
            } catch (IllegalStateException e) {
                QaContext.check(broken && Untouchable.PROBLEM.equals(e.getMessage()), "unexpected " + e);
            }
            answer.answer(event, 3.0F);
        }, action);
        QaContext.equal(target.asked, 1, "attacks in vain");
    }

    /** A target that vanilla's attack asks and that refuses it, or that breaks it. Never added to the world. */
    private static final class Untouchable extends ArmorStand {
        private static final String PROBLEM = "a broken target of another mod";
        private final boolean broken;
        private int asked;

        Untouchable(QaContext q, boolean broken) {
            super(q.level(), 0.5, EquipmentTests.Y, -2.5);
            this.broken = broken;
        }

        @Override
        public boolean isAttackable() {
            asked++;
            if (broken) {
                throw new IllegalStateException(PROBLEM);
            }
            return false;
        }
    }

    /** A swing at a part of a multipart mob goes on to living targets, whose jump crit nothing has judged before. */
    private static void multipart(QaContext q) {
        EnderDragon dragon = q.server(() -> EquipmentTests.createDragon(q));
        q.server(() -> dragon.head.setPos(0.5, EquipmentTests.Y, 3.0));
        try {
            q.cmd(DRAGON_SIZE + "small");
            onDragon(q, dragon, true, 40.0, 40.0, 20.0, "jump crit with 200% crit damage");
            onDragon(q, dragon, false, 40.0, 20.0, 10.0, "no crit");
            EquipmentTests.charged(q, () -> critDamage(q, DEFAULT_CRIT_DAMAGE));
            onDragon(q, dragon, true, 40.0, 30.0, 15.0, "jump crit with the default crit damage");
            EquipmentTests.charged(q, () -> answering(CritEvent.REFUSE, 3.0F, "LOWEST", 3,
                    () -> hitDragon(q, dragon, true, 40.0, 20.0, 10.0, "jump crits that a mod refuses")));
            EquipmentTests.charged(q, () -> answering(CritEvent.FORCE, 3.0F, "LOWEST", 1,
                    () -> hitDragon(q, dragon, false, 120.0, 60.0, 30.0, "crit that a mod forces")));
            q.cmd(DRAGON_SIZE + "medium");
            onDragon(q, dragon, true, 60.0, 15.0, 0.0, "jump crit past a medium mob");
        } finally {
            q.cmd("wildycraft scythe clear minecraft:ender_dragon");
        }
        q.note("past a dragon's head that takes 40, a jump crit deals 30 and 15 by default, 40 and 20 with 200% crit damage");
    }

    private static void onDragon(QaContext q, EnderDragon dragon, boolean jumping, double head, double near, double next, String what) {
        EquipmentTests.charged(q, () -> hitDragon(q, dragon, jumping, head, near, next, what));
    }

    /** One swing at the dragon's head, with two husks beside it. */
    private static void hitDragon(QaContext q, EnderDragon dragon, boolean jumping, double head, double second, double third, String what) {
        dragon.setHealth(EquipmentTests.HEALTH);
        dragon.invulnerableTime = 0;
        LivingEntity near = EquipmentTests.spawn(q, EntityType.HUSK, 0.5, 2.5);
        LivingEntity next = EquipmentTests.spawn(q, EntityType.HUSK, 1.5, 2.5);
        airborne(q, jumping);
        EquipmentTests.hit(q, dragon.head);
        airborne(q, false);
        EquipmentTests.lost(dragon, head, "dragon's head, " + what);
        EquipmentTests.lost(near, second, "husk nearest to the head, " + what);
        EquipmentTests.lost(next, third, "other husk by the head, " + what);
        EquipmentTests.discard(near, next);
    }

    /** Runs the action while another mod gives this answer in the loader's crit event, and counts the events. */
    private static void answering(CritEvent answer, float multiplier, String priority, int events, Runnable action)
            throws Exception {
        int[] heard = new int[1];
        listening(priority, event -> {
            heard[0]++;
            answer.answer(event, multiplier);
        }, action::run);
        QaContext.equal(heard[0], events, "crit events of one swing");
    }

    /** Runs the action with another listener for the loader's crit event, registered after all others. */
    private static void listening(String priority, Listener listener, QaContext.Action action) throws Exception {
        listening(CritEvent.EVENT, priority, listener, action);
    }

    /** The same for another event of the loader, by the name of its class. */
    static void listening(String event, String priority, Listener listener, QaContext.Action action) throws Exception {
        Throwable[] problem = new Throwable[1];
        Consumer<Object> consumer = heard -> {
            try {
                listener.hear(heard);
            } catch (ReflectiveOperationException e) {
                problem[0] = e;
            }
        };
        Object bus = Class.forName(CritEvent.BUS_HOLDER).getField("EVENT_BUS").get(null);
        Class<?> api = Class.forName(CritEvent.BUS_API + "IEventBus");
        Class<?> priorities = Class.forName(CritEvent.BUS_API + "EventPriority");
        Method add = api.getMethod("addListener", priorities, boolean.class, Class.class, Consumer.class);
        add.invoke(bus, CritEvent.constant("EventPriority", priority), false, Class.forName(event), consumer);
        try {
            action.run();
        } finally {
            api.getMethod("unregister", Object.class).invoke(bus, consumer);
        }
        QaContext.check(problem[0] == null, "could not answer the event: " + problem[0]);
    }

    /** The prayer's crit chance still helps every hit, with the player's crit damage. */
    private static void piety(QaContext q) {
        PrayerTests.equipBook(q);
        PrayerTests.setPreset(q, 0, PrayerSlot.PIETY.bit());
        PrayerTests.toggle(q, true);
        EquipmentTests.apothicCritBase(q, 0.75);
        EquipmentTests.charged(q, () -> {
            AttributeInstance chance = PrayerTests.apothicCritInstance(q);
            QaContext.check(chance.getModifier(PrayerCombat.APOTHIC_CRIT_MODIFIER) != null, "Piety should add crit chance");
            QaContext.near(chance.getValue(), 1.0, 0.001, "crit chance of 75% and Piety");
            critDamage(q, 2.0);
            double base = q.player().getAttributeValue(Attributes.ATTACK_DAMAGE) / 40.0;
            onHusks(q, false, 80.0 * base, 40.0 * base, 20.0 * base, "Piety with 200% crit damage");
        });
        PrayerTests.toggle(q, false);
    }
}
