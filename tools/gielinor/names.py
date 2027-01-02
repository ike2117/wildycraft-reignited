"""The blocks that are the mod's own, by name, so that buildings can be drawn without saying whose each block is."""
import blocks
import obelisk_blocks
import stones
import woods

# What each of the mod's woods is made into, as far as anything is built with it.
PARTS = ("%s_log", "%s_wood", "stripped_%s_log", "stripped_%s_wood", "%s_planks", "%s_slab", "%s_stairs", "%s_fence", "%s_fence_gate", "%s_door", "%s_trapdoor",
         "%s_button", "%s_sign", "%s_wall_sign", "%s_hanging_sign", "%s_wall_hanging_sign",
         "%s_pressure_plate", "%s_leaves", "%s_sapling", "potted_%s_sapling", "%s_timbered_plaster", "%s_star_window")
OURS = {*blocks.BLOCKS, *stones.BLOCKS, *obelisk_blocks.BLOCKS, "prayer_altar", "dark_prayer_altar", "oak_prayer_altar", "star_window", "sandstone_star_window",
        *(part % wood for wood in woods.WOODS for part in PARTS)}
