package io.github.ike2117.wildycraft.platform;

//? if >=1.20.5 {
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
//?} else {
/*import net.minecraft.world.entity.SpawnPlacements;
*///?}

/** Where natural spawning may place a mob, version-neutral: vanilla's spawn placement types. */
public enum SpawnPlacementKind {
    ON_GROUND,
    IN_WATER,
    IN_LAVA,
    NO_RESTRICTIONS;

    //? if >=1.20.5 {
    public SpawnPlacementType vanilla() {
        return switch (this) {
            case ON_GROUND -> SpawnPlacementTypes.ON_GROUND;
            case IN_WATER -> SpawnPlacementTypes.IN_WATER;
            case IN_LAVA -> SpawnPlacementTypes.IN_LAVA;
            case NO_RESTRICTIONS -> SpawnPlacementTypes.NO_RESTRICTIONS;
        };
    }
    //?} else {
    /*public SpawnPlacements.Type vanilla() {
        return switch (this) {
            case ON_GROUND -> SpawnPlacements.Type.ON_GROUND;
            case IN_WATER -> SpawnPlacements.Type.IN_WATER;
            case IN_LAVA -> SpawnPlacements.Type.IN_LAVA;
            case NO_RESTRICTIONS -> SpawnPlacements.Type.NO_RESTRICTIONS;
        };
    }
    *///?}
}
