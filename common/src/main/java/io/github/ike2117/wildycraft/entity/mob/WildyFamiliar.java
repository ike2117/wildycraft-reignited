package io.github.ike2117.wildycraft.entity.mob;

import java.util.Objects;
import java.util.UUID;

/**
 * A summoned familiar (1.7.10 {@code RSFamiliar}): it belongs to the player who summoned it, drops nothing from the Rare
 * Drop Table, and leaves familiars of the same owner alone.
 */
public interface WildyFamiliar {
    /** The summoning player's id, or null when the familiar has no owner. */
    UUID getFamiliarOwnerUuid();

    /** Whether both familiars were summoned by the same player. */
    default boolean sameOwner(WildyFamiliar other) {
        UUID owner = getFamiliarOwnerUuid();
        return owner != null && other != null && Objects.equals(owner, other.getFamiliarOwnerUuid());
    }
}
