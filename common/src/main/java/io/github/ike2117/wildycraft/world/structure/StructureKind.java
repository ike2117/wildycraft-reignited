package io.github.ike2117.wildycraft.world.structure;

/**
 * The ten structures of 1.7.10 WorldGenHandler, in its generation order, with the horizontal extent each writes
 * relative to its placement position (inclusive block offsets, foundations included).
 */
public enum StructureKind {
    WILDERNESS_RUINS(0, 7, 0, 6),
    BLACK_KNIGHTS_FORTRESS(0, 44, 0, 29),
    FREMENNIK_VILLAGE(0, 41, -1, 41),
    DARK_WIZARDS_CIRCLE(0, 20, 0, 19),
    DARK_WIZARDS_TOWER(0, 11, 0, 12),
    LIGHTHOUSE(-3, 63, -14, 40),
    DESERT_PYRAMID(0, 59, 0, 59),
    SLAYER_TOWER(-14, 61, -14, 59),
    VOLCANO(-20, 19, -20, 19),
    LUNAR_ISLE(0, 105, 0, 96);

    public final int minDx, maxDx, minDz, maxDz;

    StructureKind(int minDx, int maxDx, int minDz, int maxDz) {
        this.minDx = minDx;
        this.maxDx = maxDx;
        this.minDz = minDz;
        this.maxDz = maxDz;
    }
}
