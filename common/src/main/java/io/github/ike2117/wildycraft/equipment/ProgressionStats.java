package io.github.ike2117.wildycraft.equipment;

import net.minecraft.world.entity.EquipmentSlot;

/**
 * Every number of the ores, tools and melee armor from Mithril to Torva, for all Minecraft versions. No armor piece is
 * better at defending than Netherite: higher tiers add melee damage and melee crit chance instead, shared out over the
 * pieces, so that sets can be mixed.
 */
public final class ProgressionStats {
    private ProgressionStats() {
    }

    /** What a block is, which decides its sound, map color and Creative tab. */
    public enum BlockKind {
        ORE, RAW, METAL
    }

    /** The blocks. The pickaxes they need are set by block tags. */
    public enum MetalBlock {
        MITHRIL_ORE("mithril_ore", BlockKind.ORE, 3.5F, 3.5F),
        ADAMANTITE_ORE("adamantite_ore", BlockKind.ORE, 4.5F, 4.5F),
        RUNITE_ORE("runite_ore", BlockKind.ORE, 6.0F, 6.0F),
        RAW_MITHRIL("raw_mithril_block", BlockKind.RAW, 5.0F, 6.0F),
        RAW_ADAMANTITE("raw_adamantite_block", BlockKind.RAW, 5.0F, 6.0F),
        RAW_RUNITE("raw_runite_block", BlockKind.RAW, 6.0F, 6.0F),
        MITHRIL("mithril_block", BlockKind.METAL, 5.0F, 6.0F),
        ADAMANT("adamant_block", BlockKind.METAL, 6.0F, 7.0F),
        RUNE("rune_block", BlockKind.METAL, 8.0F, 9.0F);

        private final String id;
        private final BlockKind kind;
        private final float hardness;
        private final float resistance;

        MetalBlock(String id, BlockKind kind, float hardness, float resistance) {
            this.id = id;
            this.kind = kind;
            this.hardness = hardness;
            this.resistance = resistance;
        }

        public String id() {
            return id;
        }

        public BlockKind kind() {
            return kind;
        }

        public float hardness() {
            return hardness;
        }

        /** Blast resistance. */
        public float resistance() {
            return resistance;
        }
    }

    /** What repairs an item, each through the item tag {@code #wildycraft:repairs_<id>}. */
    public enum Repair {
        MITHRIL, ADAMANT, RUNE, OBSIDIAN, NETHERITE
    }

    /**
     * Tool materials. Attack damage is what the tooltip says, the player's own 1 included; attack speed is per second.
     */
    public enum ToolTier {
        MITHRIL("mithril", 500, 7.0F, 2.0F, 12, 5.5F, 9.0F, 0.95F, 3.5F, false, Repair.MITHRIL),
        ADAMANT("adamant", 1750, 8.5F, 3.0F, 13, 6.25F, 9.5F, 1.0F, 4.0F, false, Repair.ADAMANT),
        RUNE("rune", 2250, 9.5F, 4.0F, 14, 7.0F, 10.5F, 1.0F, 4.0F, false, Repair.RUNE),
        DRAGON("dragon", 2600, 11.0F, 5.0F, 15, 7.75F, 11.0F, 1.0F, 4.0F, true, Repair.NETHERITE);

        /** Swings per second of every scimitar: just slow enough that no full swing meets vanilla's hit immunity. */
        public static final float SCIMITAR_SPEED = 1.8F;

        private final String id;
        private final int uses;
        private final float miningSpeed;
        private final float damageBonus;
        private final int enchantability;
        private final float scimitarDamage;
        private final float hatchetDamage;
        private final float hatchetSpeed;
        private final float hoeSpeed;
        private final boolean fireproof;
        private final Repair repair;

        ToolTier(String id, int uses, float miningSpeed, float damageBonus, int enchantability, float scimitarDamage,
                float hatchetDamage, float hatchetSpeed, float hoeSpeed, boolean fireproof, Repair repair) {
            this.id = id;
            this.uses = uses;
            this.miningSpeed = miningSpeed;
            this.damageBonus = damageBonus;
            this.enchantability = enchantability;
            this.scimitarDamage = scimitarDamage;
            this.hatchetDamage = hatchetDamage;
            this.hatchetSpeed = hatchetSpeed;
            this.hoeSpeed = hoeSpeed;
            this.fireproof = fireproof;
            this.repair = repair;
        }

        public String id() {
            return id;
        }

        public int uses() {
            return uses;
        }

        public float miningSpeed() {
            return miningSpeed;
        }

        /** Vanilla's attack damage bonus of the material, which every tool adds its own to. */
        public float damageBonus() {
            return damageBonus;
        }

        public int enchantability() {
            return enchantability;
        }

        public float scimitarDamage() {
            return scimitarDamage;
        }

        public float hatchetDamage() {
            return hatchetDamage;
        }

        public float hatchetSpeed() {
            return hatchetSpeed;
        }

        public float hoeSpeed() {
            return hoeSpeed;
        }

        /** Whether dropped items survive fire and lava. */
        public boolean fireproof() {
            return fireproof;
        }

        public Repair repair() {
            return repair;
        }
    }

    /**
     * The whips: fast like a scimitar and longer, but they hit one target. Attack damage includes the player's own 1.
     * Nothing repairs them but Mending and a second whip of the same kind.
     */
    public enum Whip {
        ABYSSAL_WHIP("abyssal_whip", 9.0, 3000, 16, false),
        ABYSSAL_TENTACLE("abyssal_tentacle", 9.75, 3400, 17, true);

        /** Added to the player's base attack speed of 4, for 1.8 swings per second. */
        public static final float ATTACK_SPEED_BONUS = -2.2F;
        /** Blocks added to how far a player can attack. */
        public static final double REACH_BONUS = 0.5;

        private final String id;
        private final double attackDamage;
        private final int durability;
        private final int enchantability;
        private final boolean poisonous;

        Whip(String id, double attackDamage, int durability, int enchantability, boolean poisonous) {
            this.id = id;
            this.attackDamage = attackDamage;
            this.durability = durability;
            this.enchantability = enchantability;
            this.poisonous = poisonous;
        }

        public String id() {
            return id;
        }

        public double attackDamage() {
            return attackDamage;
        }

        public int durability() {
            return durability;
        }

        public int enchantability() {
            return enchantability;
        }

        /** Whether its hits can poison; see {@link WhipPoison}. */
        public boolean poisonous() {
            return poisonous;
        }
    }

    /**
     * Armor materials, one per worn texture ({@code textures/models/armor/<id>_layer_<n>.png}). Toughness and knockback
     * resistance are per piece.
     */
    public enum ArmorLook {
        MITHRIL("mithril", 12, 0.0F, 0.0F, false, Repair.MITHRIL),
        ADAMANT("adamant", 13, 1.0F, 0.0F, false, Repair.ADAMANT),
        RUNE("rune", 14, 2.0F, 0.0F, false, Repair.RUNE),
        DRAGON("dragon", 15, 2.0F, 0.0F, true, Repair.NETHERITE),
        NEITIZNOT("neitiznot", 15, 2.0F, 0.0F, true, Repair.RUNE),
        FIGHTER("fighter", 12, 1.0F, 0.0F, true, Repair.RUNE),
        OBSIDIAN("obsidian", 12, 1.0F, 0.0F, true, Repair.OBSIDIAN),
        FACEGUARD("faceguard", 16, 2.0F, 0.0F, true, Repair.NETHERITE),
        BANDOS("bandos", 15, 3.0F, 0.1F, true, Repair.NETHERITE),
        PRIMORDIAL("primordial", 16, 2.0F, 0.0F, true, Repair.NETHERITE),
        TORVA("torva", 18, 3.0F, 0.1F, true, Repair.NETHERITE),
        AVERNIC("avernic", 18, 3.0F, 0.1F, true, Repair.NETHERITE);

        private final String id;
        private final int enchantability;
        private final float toughness;
        private final float knockbackResistance;
        private final boolean fireproof;
        private final Repair repair;

        ArmorLook(String id, int enchantability, float toughness, float knockbackResistance, boolean fireproof, Repair repair) {
            this.id = id;
            this.enchantability = enchantability;
            this.toughness = toughness;
            this.knockbackResistance = knockbackResistance;
            this.fireproof = fireproof;
            this.repair = repair;
        }

        public String id() {
            return id;
        }

        public int enchantability() {
            return enchantability;
        }

        public float toughness() {
            return toughness;
        }

        public float knockbackResistance() {
            return knockbackResistance;
        }

        /** Whether dropped items survive fire and lava. */
        public boolean fireproof() {
            return fireproof;
        }

        public Repair repair() {
            return repair;
        }
    }

    /** The armor pieces. Melee damage and crit chance are fractions: 0.05 is +5%. */
    public enum ArmorPiece {
        MITHRIL_MED_HELM("mithril_med_helm", ArmorLook.MITHRIL, EquipmentSlot.HEAD, 2, 242, 0.005, 0.01, 0),
        MITHRIL_PLATEBODY("mithril_platebody", ArmorLook.MITHRIL, EquipmentSlot.CHEST, 6, 352, 0.005, 0.01, 0),
        MITHRIL_PLATELEGS("mithril_platelegs", ArmorLook.MITHRIL, EquipmentSlot.LEGS, 5, 330, 0.005, 0.01, 0),
        MITHRIL_BOOTS("mithril_boots", ArmorLook.MITHRIL, EquipmentSlot.FEET, 2, 286, 0.005, 0.01, 0),
        ADAMANT_MED_HELM("adamant_med_helm", ArmorLook.ADAMANT, EquipmentSlot.HEAD, 2, 385, 0.01, 0.02, 0),
        ADAMANT_PLATEBODY("adamant_platebody", ArmorLook.ADAMANT, EquipmentSlot.CHEST, 7, 560, 0.01, 0.02, 0),
        ADAMANT_PLATELEGS("adamant_platelegs", ArmorLook.ADAMANT, EquipmentSlot.LEGS, 6, 525, 0.01, 0.02, 0),
        ADAMANT_BOOTS("adamant_boots", ArmorLook.ADAMANT, EquipmentSlot.FEET, 2, 455, 0.01, 0.02, 0),
        RUNE_MED_HELM("rune_med_helm", ArmorLook.RUNE, EquipmentSlot.HEAD, 3, 440, 0.01, 0.02, 0),
        RUNE_PLATEBODY("rune_platebody", ArmorLook.RUNE, EquipmentSlot.CHEST, 8, 640, 0.02, 0.04, 0),
        RUNE_PLATELEGS("rune_platelegs", ArmorLook.RUNE, EquipmentSlot.LEGS, 6, 600, 0.02, 0.04, 0),
        RUNE_BOOTS("rune_boots", ArmorLook.RUNE, EquipmentSlot.FEET, 3, 520, 0.01, 0.02, 0),
        DRAGON_MED_HELM("dragon_med_helm", ArmorLook.DRAGON, EquipmentSlot.HEAD, 3, 495, 0.02, 0.04, 0),
        DRAGON_PLATEBODY("dragon_platebody", ArmorLook.DRAGON, EquipmentSlot.CHEST, 8, 720, 0.02, 0.04, 0),
        DRAGON_PLATELEGS("dragon_platelegs", ArmorLook.DRAGON, EquipmentSlot.LEGS, 6, 675, 0.02, 0.04, 0),
        DRAGON_BOOTS("dragon_boots", ArmorLook.DRAGON, EquipmentSlot.FEET, 3, 585, 0.02, 0.04, 0),
        HELM_OF_NEITIZNOT("helm_of_neitiznot", ArmorLook.NEITIZNOT, EquipmentSlot.HEAD, 3, 550, 0.03, 0.06, 3),
        FIGHTER_TORSO("fighter_torso", ArmorLook.FIGHTER, EquipmentSlot.CHEST, 6, 640, 0.05, 0.10, 0),
        OBSIDIAN_PLATELEGS("obsidian_platelegs", ArmorLook.OBSIDIAN, EquipmentSlot.LEGS, 6, 675, 0.02, 0.04, 0),
        NEITIZNOT_FACEGUARD("neitiznot_faceguard", ArmorLook.FACEGUARD, EquipmentSlot.HEAD, 3, 605, 0.04, 0.08, 3),
        BANDOS_CHESTPLATE("bandos_chestplate", ArmorLook.BANDOS, EquipmentSlot.CHEST, 8, 880, 0.05, 0.10, 1),
        BANDOS_TASSETS("bandos_tassets", ArmorLook.BANDOS, EquipmentSlot.LEGS, 6, 825, 0.03, 0.06, 1),
        PRIMORDIAL_BOOTS("primordial_boots", ArmorLook.PRIMORDIAL, EquipmentSlot.FEET, 3, 715, 0.03, 0.06, 0),
        TORVA_FULL_HELM("torva_full_helm", ArmorLook.TORVA, EquipmentSlot.HEAD, 3, 715, 0.05, 0.10, 1),
        TORVA_PLATEBODY("torva_platebody", ArmorLook.TORVA, EquipmentSlot.CHEST, 8, 1040, 0.06, 0.12, 1),
        TORVA_PLATELEGS("torva_platelegs", ArmorLook.TORVA, EquipmentSlot.LEGS, 6, 975, 0.05, 0.10, 1),
        AVERNIC_BOOTS("avernic_boots", ArmorLook.AVERNIC, EquipmentSlot.FEET, 3, 845, 0.04, 0.08, 1);

        /** Scaled damage is rounded to this many steps, so that 0.03 at half scale reads as 1.5%. */
        private static final double DAMAGE_STEPS = 10000.0;

        private final String id;
        private final ArmorLook look;
        private final EquipmentSlot slot;
        private final int armor;
        private final int durability;
        private final double meleeDamage;
        private final double meleeCrit;
        private final int prayerBonus;

        ArmorPiece(String id, ArmorLook look, EquipmentSlot slot, int armor, int durability, double meleeDamage,
                double meleeCrit, int prayerBonus) {
            this.id = id;
            this.look = look;
            this.slot = slot;
            this.armor = armor;
            this.durability = durability;
            this.meleeDamage = meleeDamage;
            this.meleeCrit = meleeCrit;
            this.prayerBonus = prayerBonus;
        }

        public String id() {
            return id;
        }

        public ArmorLook look() {
            return look;
        }

        public EquipmentSlot slot() {
            return slot;
        }

        public int armor() {
            return armor;
        }

        public int durability() {
            return durability;
        }

        /** The melee damage bonus at the scale set in {@link EquipmentSettings}. */
        public double meleeDamage(double scale) {
            return Math.rint(meleeDamage * scale * DAMAGE_STEPS) / DAMAGE_STEPS;
        }

        public double meleeCrit() {
            return meleeCrit;
        }

        public int prayerBonus() {
            return prayerBonus;
        }
    }
}
