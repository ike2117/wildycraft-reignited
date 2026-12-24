package io.github.ike2117.wildycraft.equipment.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import io.github.ike2117.wildycraft.equipment.ScytheCrit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
//? if <1.21 {
/*import net.minecraft.world.item.ItemStack;
*///?}
import org.jetbrains.annotations.Nullable;

/**
 * What the loaders do differently in combat. Mobs made of several hitboxes: vanilla only has the Ender Dragon, which
 * common code handles; Forge and NeoForge let any mob have parts, each with its own class. Reach: before 1.21 the
 * attribute for it is Forge's own, and other mods keep data on items in its capabilities. Crits: each loader has
 * its own event for them. Percentages: vanilla shows an attribute that is a fraction as a plain number.
 */
public final class EquipmentPlatform {
    private EquipmentPlatform() {
    }

    /** What a loader's multipart hitbox belongs to; null if the entity is not such a part. */
    @ExpectPlatform
    @Nullable
    public static Entity partParent(Entity entity) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** How far a player can attack, in blocks from the eyes. */
    @ExpectPlatform
    public static double entityReach(Player player) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    //? if <1.21 {
    /*/^* The attribute behind {@link #entityReach}, which vanilla only has from 1.21 on. Not registered before the items. ^/
    @ExpectPlatform
    public static Attribute entityReachAttribute() {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /^* Gives an item what other mods have saved in the capabilities of another one, which its tag does not hold. ^/
    @ExpectPlatform
    public static void copyCapabilities(ItemStack from, ItemStack to) {
        throw new AssertionError("Replaced by the platform implementation");
    }
    *///?}

    /** Asks the loader's crit event about a jump crit of the player on this target, as vanilla's attack does. */
    @ExpectPlatform
    public static ScytheCrit jumpCrit(Player player, Entity target) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** A synced attribute that holds a fraction and is shown as a percentage. */
    @ExpectPlatform
    public static Attribute createPercentageAttribute(String descriptionId, double defaultValue, double min, double max) {
        throw new AssertionError("Replaced by the platform implementation");
    }

    /** The loader's multipart hitboxes of a mob, some of which may be null; null if it has none. Do not modify. */
    @ExpectPlatform
    @Nullable
    public static Entity[] parts(LivingEntity entity) {
        throw new AssertionError("Replaced by the platform implementation");
    }
}
