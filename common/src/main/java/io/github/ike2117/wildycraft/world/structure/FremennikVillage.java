package io.github.ike2117.wildycraft.world.structure;

import io.github.ike2117.wildycraft.registry.ModBlocks;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** 1.7.10 FremVillage and its buildings: FremGate, FremLongHouse, FremHut, FremFarmHut, FremSeerHouse, FremMarket, FremCraftBuilding, FremPen. */
final class FremennikVillage {
    private FremennikVillage() {
    }

    static void generate(StructureWriter w, Random rand, int x, int y, int z, long seed) {
        BlockState oak = b("Blocks.planks", 0);
        for (int i = 0; i <= 41; i++) for (int j = 0; j < 4; j++) w.set(x + i, y + j, z, oak);
        for (int i = 0; i <= 41; i++) for (int j = 0; j < 4; j++) w.set(x, y + j, z + i, oak);
        for (int i = 0; i <= 41; i++) for (int j = 0; j < 4; j++) w.set(x + 41, y + j, z + i, oak);
        for (int i = 0; i <= 41; i++) for (int j = 0; j < 4; j++) w.set(x + i, y + j, z + 41, oak);
        for (int i = 0; i <= 41; i++) {
            for (int k = 0; k <= 41; k++) {
                w.set(x + i, y, z + k, Blocks.GRAVEL);
                int j = 1;
                while (w.isAir(x + i, y - j, z + k)) w.set(x + i, y - j++, z + k, Blocks.STONE);
            }
        }
        for (int i = 1; i <= 40; i++) {
            for (int k = 1; k <= 40; k++) {
                if (!w.inside(x + i, z + k)) continue;
                for (int j = 1; y + j <= 255 && !w.isAir(x + i, y + j, z + k); j++) w.set(x + i, y + j, z + k, Blocks.AIR);
            }
        }
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 5; j++) {
                if (i == 2 && j == 1) {
                    longHouse(w, x + i * 8, y, z + j * 8);
                    j += 1;
                } else if (i < 1 && j > 0) {
                    int loc = rand.nextInt(2);
                    int loc2 = rand.nextInt(3) + j / 2;
                    hut(w, x + i * 8 + 1 + loc2, y, z + j * 8 + loc + 1);
                } else if (i == 0 && j == 0) {
                    farmHut(w, x + i * 8, y, z + j * 8 + 1);
                } else if (i == 3 && j == 0) {
                    seerHouse(w, x + i * 8 + 3, y, z + j * 8 + 2, seed);
                } else if (i == 3 && j == 2) {
                    market(w, x + i * 8 + 4, y, z + j * 8);
                } else if (i == 3 && j == 4) {
                    craftBuilding(w, rand, x + i * 8 + 3, y, z + j * 8);
                } else if (i == 2 && j == 3) {
                    pen(w, rand, x + i * 8, y, z + j * 8 + 3);
                } else if (i == 2 && j == 0) {
                    gate(w, x + i * 8, y, z + j * 8);
                }
            }
        }
        for (int i = 0; i <= 30; i++) {
            int xLoc = rand.nextInt(35) + 2;
            int zLoc = rand.nextInt(35) + 2;
            if (w.isAir(x + xLoc, y + 1, z + zLoc) && w.isAir(x + xLoc, y + 2, z + zLoc)) {
                // FremennikVillagerEntity already holds a Rune Longsword, as upstream's setCurrentItemOrArmor.
                w.spawn(ModEntities.FREMENNIK_VILLAGER.get(), x + xLoc + 0.5, y + 0.5, z + zLoc + 0.5, 0, false, e -> {});
            }
        }
    }

    private static BlockState b(String name, int meta) {
        return LegacyBlockPalette.resolve(name, meta);
    }

    /** Upper door half: hinge and power bits, with the lower half's facing and open bits in bits 4-6. */
    private static BlockState upperDoor(String name, int lowerMeta) {
        return b(name, 8 | (lowerMeta & 7) << 4);
    }

    private static void gate(StructureWriter w, int x, int y, int z) {
        BlockState oak = b("Blocks.planks", 0), log = b("Blocks.log", 1);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    BlockState state;
                    if (i == 1 && j == 1 && k < 2) state = b("Blocks.sticky_piston", 13);
                    else if (i == 2 && j == 1 && k < 2) state = b("Blocks.piston_extension", 13);
                    else if ((i == 2 && j == 0) || (i == 2 && j == 2)) state = log;
                    else state = oak;
                    w.set(x + i, y + k + 1, z + j, state);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                for (int k = 0; k < 3; k++) {
                    BlockState state;
                    if (i == 1 && j == 1 && k < 2) state = b("Blocks.sticky_piston", 12);
                    else if (i == 0 && j == 1 && k < 2) state = b("Blocks.piston_extension", 12);
                    else if ((i == 0 && j == 0) || (i == 0 && j == 2)) state = log;
                    else state = oak;
                    w.set(x + i + 5, y + k + 1, z + j, state);
                }
            }
        }
        BlockState spruce = b("Blocks.planks", 1), sideLog = b("Blocks.log", 5);
        w.set(x + 3, y + 1, z + 1, spruce);
        w.set(x + 3, y + 2, z + 1, spruce);
        w.set(x + 3, y + 3, z + 1, sideLog);
        w.set(x + 4, y + 1, z + 1, spruce);
        w.set(x + 4, y + 2, z + 1, spruce);
        w.set(x + 4, y + 3, z + 1, sideLog);
        w.set(x + 1, y + 2, z - 1, b("Blocks.lever", 12));
        w.set(x + 6, y + 2, z - 1, b("Blocks.lever", 12));
        w.set(x + 1, y + 2, z + 3, b("Blocks.lever", 3));
        w.set(x + 6, y + 2, z + 3, b("Blocks.lever", 3));
        for (int k = 1; k <= 3; k++) {
            w.set(x + 3, y + k, z, Blocks.AIR);
            w.set(x + 4, y + k, z, Blocks.AIR);
        }
    }

    private static void longHouse(StructureWriter w, int x, int y, int z) {
        BlockState spruce = b("Blocks.planks", 1);
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 16; j++) {
                w.set(x + i + 1, y, z + j + 1, spruce);
                if (i < 4) w.set(x + i + 1, y + 3 + i, z + j + 1, b("Blocks.spruce_stairs", 0));
                if (i >= 4) w.set(x + i + 1, y + 10 - i, z + j + 1, b("Blocks.spruce_stairs", 1));
            }
        }
        for (int i = 0; i < 8; i++) {
            for (int j = 1; j < 5; j++) {
                if ((i == 2 || i == 5) && j != 3) w.set(x + i + 1, y + j, z + 1, Blocks.OAK_FENCE);
            }
            if (i != 0 && i != 7) {
                w.set(x + i + 1, y + 3, z + 1, i == 2 || i == 5 ? spruce : b("Blocks.wooden_slab", 9));
            }
        }
        for (int i = 0; i < 16; i++) for (int j = 1; j < 3; j++) w.set(x + 1, y + j, z + 1 + i, spruce);
        for (int i = 0; i < 8; i++) {
            if (i < 4) for (int j = 1; j < 3 + i; j++) w.set(x + i + 1, y + j, z + 16, spruce);
            if (i >= 4) for (int j = 1; j < 10 - i; j++) w.set(x + i + 1, y + j, z + 16, spruce);
        }
        for (int i = 0; i < 16; i++) for (int j = 1; j < 3; j++) w.set(x + 8, y + j, z + 1 + i, spruce);
        for (int i = 0; i < 10; i++) {
            BlockState table = i == 1 ? b("Blocks.oak_stairs", 6) : i == 8 ? b("Blocks.oak_stairs", 7) : b("Blocks.wooden_slab", 8);
            w.set(x + 3, y + 1, z + i + 3, table);
            w.set(x + 6, y + 1, z + i + 3, table);
        }
        // Metadata 0 torches: BlockTorch.onBlockAdded attaches them to the solid west and east walls.
        for (int i = 0; i < 16; i += 2) {
            w.set(x + 2, y + 2, z + i + 1, b("Blocks.torch", 1));
            w.set(x + 7, y + 2, z + i + 1, b("Blocks.torch", 2));
        }
    }

    /** FremHut's walls and FremFarmHut.generateHouse share this; they differ in the gaps of their walls. */
    private static void hutShell(StructureWriter w, int x, int y, int z, boolean farm) {
        BlockState spruce = b("Blocks.planks", 1), hay = Blocks.HAY_BLOCK.defaultBlockState();
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 5; j++) {
                if (!((i != 0 || j != 0) && (i != 5 || j != 4) && (i != 0 || j != 4) && (i != 5 || j != 0))) continue;
                w.set(x + i + 1, y, z + j + 1, spruce);
                if (i == 0 || j == 0 || i == 5 || j == 4) {
                    for (int k = 0; k < 2; k++) {
                        boolean gap = farm ? (i == 2 && j == 4) || (i == 0 && j == 2) : i == 5 && j == 2;
                        if (!gap) w.set(x + i + 1, y + k + 1, z + j + 1, spruce);
                    }
                    w.set(x + i + 1, y + 3, z + j + 1, hay);
                }
                if (!((i != 1 || j != 1) && (i != 4 || j != 3) && (i != 1 || j != 3) && (i != 4 || j != 1))) {
                    w.set(x + i + 1, y + 3, z + j + 1, spruce);
                }
                if (i > 0 && i < 5 && j > 0 && j < 4) w.set(x + i + 1, y + 4, z + j + 1, hay);
            }
        }
    }

    private static void hut(StructureWriter w, int x, int y, int z) {
        hutShell(w, x, y, z, false);
        w.set(x + 7, y + 2, z + 2, b("Blocks.torch", 1));
        w.set(x + 7, y + 2, z + 4, b("Blocks.torch", 1));
        w.set(x + 2, y + 2, z + 3, b("Blocks.torch", 1));
        w.set(x + 6, y + 1, z + 3, b("Blocks.wooden_door", 2));
        w.set(x + 6, y + 2, z + 3, upperDoor("Blocks.wooden_door", 2));
    }

    private static void farmHut(StructureWriter w, int x, int y, int z) {
        int hx = x + 9, hz = z + 1;
        hutShell(w, hx, y, hz, true);
        w.set(hx + 3, y + 1, hz + 5, b("Blocks.wooden_door", 3));
        w.set(hx + 3, y + 2, hz + 5, upperDoor("Blocks.wooden_door", 3));
        w.set(hx + 1, y + 1, hz + 3, b("Blocks.wooden_door", 0));
        w.set(hx + 1, y + 2, hz + 3, upperDoor("Blocks.wooden_door", 0));
        w.set(hx + 4, y + 2, hz + 6, b("Blocks.torch", 3));
        w.set(hx + 2, y + 2, hz + 6, b("Blocks.torch", 3));
        w.set(hx, y + 2, hz + 2, b("Blocks.torch", 2));
        w.set(hx, y + 2, hz + 4, b("Blocks.torch", 2));
        w.set(hx + 5, y + 2, hz + 3, b("Blocks.torch", 2));
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 5; j++) {
                w.set(x + i + 2, y, z + j + 2, Blocks.FARMLAND);
                if ((i == 0 || j == 0 || i == 7 || j == 4) && !(i == 7 && j == 2)) {
                    w.set(x + i + 2, y + 1, z + j + 2, Blocks.OAK_FENCE);
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            w.set(x + i + 3, y + 1, z + 3, Blocks.POTATOES);
            w.set(x + i + 3, y, z + 4, Blocks.WATER);
            w.set(x + i + 3, y + 1, z + 5, Blocks.CARROTS);
        }
    }

    private static void seerHouse(StructureWriter w, int x, int y, int z, long seed) {
        BlockState spruce = b("Blocks.planks", 1), pane = Blocks.GLASS_PANE.defaultBlockState();
        for (int i = 0; i < 12; i++) {
            for (int j = 0; j < 9; j++) {
                w.set(x + i, y, z + j, spruce);
                w.set(x + i, y + 1, z + j, b("Blocks.carpet", 12));
                if (j == 0) w.set(x + i, y + 4, z + j, b("Blocks.spruce_stairs", 2));
                else if (j == 8) w.set(x + i, y + 4, z + j, b("Blocks.spruce_stairs", 3));
                else w.set(x + i, y + 4, z + j, spruce);
                if (j > 0 && j < 4) w.set(x + i, y + 5 + j, z + j, b("Blocks.spruce_stairs", 2));
                if (j > 4 && j < 8) w.set(x + i, y + 13 - j, z + j, b("Blocks.spruce_stairs", 3));
            }
            if (i != 0 && i != 11) {
                w.set(x + i, y + 8, z + 4, spruce);
                w.set(x + i, y + 5, z + 1, spruce);
                w.set(x + i, y + 5, z + 7, spruce);
            }
        }
        // generateWalls
        for (int i = 0; i < 9; i++) {
            for (int j = 1; j < 4; j++) {
                BlockState side = i == 4 && j == 2 ? pane : spruce;
                w.set(x, y + j, z + i, side);
                w.set(x + 11, y + j, z + i, side);
                w.set(x + 6, y + j, z + i, spruce);
            }
            if (i > 0 && i < 5) {
                for (int j = 5; j < 5 + i; j++) {
                    BlockState side = i == 4 && j == 6 ? pane : spruce;
                    w.set(x, y + j, z + i, side);
                    w.set(x + 11, y + j, z + i, side);
                }
            }
            if (i > 4 && i < 8) {
                for (int j = 5; j < 13 - i; j++) {
                    w.set(x, y + j, z + i, spruce);
                    w.set(x + 11, y + j, z + i, spruce);
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            for (int j = 1; j < 4; j++) {
                if (!((i == 3 || i == 9) && (j == 2 || j == 1))) w.set(x + i, y + j, z + 8, spruce);
                w.set(x + i, y + j, z, spruce);
            }
        }
        // generateDeco
        for (int j = 2; j < 6; j++) {
            w.set(x + 1, y + j, z + 2, b("Blocks.ladder", 5));
            w.set(x + 10, y + j, z + 2, b("Blocks.ladder", 4));
        }
        w.set(x + 3, y + 1, z + 8, b("Blocks.iron_door", 3));
        w.set(x + 9, y + 1, z + 8, b("Blocks.iron_door", 3));
        w.set(x + 3, y + 2, z + 8, upperDoor("Blocks.iron_door", 3));
        w.set(x + 9, y + 2, z + 8, upperDoor("Blocks.iron_door", 3));
        w.set(x + 1, y + 1, z + 7, ModBlocks.RUNITE_ORE.get());
        w.set(x + 2, y + 1, z + 7, Blocks.NETHER_BRICKS);
        w.set(x + 1, y + 2, z + 7, Blocks.SOUL_SAND);
        w.set(x + 1, y + 1, z + 6, Blocks.NETHERRACK);
        w.set(x + 1, y + 1, z + 5, Blocks.GLOWSTONE);
        w.set(x + 1, y + 1, z + 4, b("Blocks.pumpkin", 0));
        w.set(x + 1, y + 1, z + 3, Blocks.MELON);
        w.set(x + 4, y + 1, z + 7, Blocks.NETHER_QUARTZ_ORE);
        w.set(x + 5, y + 1, z + 7, Blocks.COAL_ORE);
        w.set(x + 5, y + 2, z + 7, Blocks.DIAMOND_ORE);
        w.set(x + 5, y + 1, z + 6, Blocks.IRON_ORE);
        w.set(x + 5, y + 2, z + 6, ModBlocks.ADAMANTITE_ORE.get());
        w.set(x + 5, y + 1, z + 5, Blocks.GOLD_ORE);
        w.set(x + 5, y + 2, z + 5, Blocks.LAPIS_ORE);
        w.set(x + 5, y + 1, z + 4, Blocks.REDSTONE_ORE);
        w.set(x + 5, y + 2, z + 4, Blocks.EMERALD_ORE);
        w.set(x + 5, y + 1, z + 3, b("Blocks.log", 5));
        w.set(x + 5, y + 2, z + 3, b("Blocks.log", 3));
        w.set(x + 5, y + 1, z + 2, b("Blocks.log", 0));
        w.set(x + 5, y + 2, z + 2, b("Blocks.log", 6));
        w.set(x + 5, y + 1, z + 1, Blocks.IRON_BLOCK);
        w.set(x + 5, y + 2, z + 1, Blocks.SANDSTONE);
        w.set(x + 4, y + 1, z + 1, Blocks.BRICKS);
        w.set(x + 4, y + 1, z + 2, b("Blocks.chest", 3));
        w.set(x + 2, y + 1, z + 1, b("Blocks.chest", 3));
        w.set(x + 2, y + 2, z + 7, b("Blocks.torch", 4));
        w.set(x + 4, y + 2, z + 7, b("Blocks.torch", 4));
        w.set(x + 4, y + 2, z + 1, b("Blocks.torch", 3));
        w.set(x + 2, y + 2, z + 1, b("Blocks.torch", 3));
        w.set(x + 1, y + 5, z + 4, b("Blocks.chest", 1));
        w.set(x + 1, y + 5, z + 5, Blocks.JUKEBOX);
        w.set(x + 1, y + 6, z + 6, Blocks.SNOW_BLOCK);
        w.set(x + 2, y + 5, z + 6, Blocks.SNOW_BLOCK);
        w.set(x + 2, y + 6, z + 6, Blocks.SNOW_BLOCK);
        GielinorStructures.chest(w, x + 1, y + 5, z + 6, b("Blocks.chest", 1), StructureLoot.SEER_UPSTAIRS, seed);
        w.set(x + 3, y + 5, z + 6, Blocks.BOOKSHELF);
        w.set(x + 3, y + 6, z + 6, Blocks.BOOKSHELF);
        w.set(x + 4, y + 5, z + 6, Blocks.BOOKSHELF);
        w.set(x + 4, y + 6, z + 6, Blocks.BOOKSHELF);
        w.set(x + 5, y + 6, z + 6, b("Blocks.torch", 4));
        w.set(x + 6, y + 5, z + 6, GielinorStructures.chestState(Blocks.CHEST, Direction.NORTH, ChestType.LEFT));
        w.set(x + 7, y + 5, z + 6, GielinorStructures.chestState(Blocks.CHEST, Direction.NORTH, ChestType.RIGHT));
        w.set(x + 3, y + 6, z + 2, b(LegacyBlockPalette.WITHER_SKULL, 3));
        w.set(x + 5, y + 5, z + 2, Blocks.CRAFTING_TABLE);
        w.set(x + 5, y + 6, z + 2, b("Blocks.torch", 3));
        w.set(x + 6, y + 5, z + 2, b("Blocks.bed", 3));
        w.set(x + 7, y + 5, z + 2, b("Blocks.bed", 11));
        w.set(x + 10, y + 5, z + 4, b("Blocks.furnace", 0));
        w.set(x + 10, y + 5, z + 5, Blocks.CAULDRON);
        w.set(x + 10, y + 5, z + 6, Blocks.ANVIL);
        w.set(x + 1, y + 6, z + 3, b("Blocks.torch", 1));
        w.set(x + 1, y + 6, z + 5, b("Blocks.torch", 1));
        w.set(x + 10, y + 6, z + 3, b("Blocks.torch", 2));
        w.set(x + 10, y + 6, z + 5, b("Blocks.torch", 2));
        GielinorStructures.chest(w, x + 7, y + 1, z + 1, b("Blocks.trapped_chest", 3), StructureLoot.SEER_TRAPPED, seed);
        w.set(x + 7, y, z + 2, b("Blocks.dispenser", 1));
        w.set(x + 8, y, z + 1, b("Blocks.dispenser", 1));
        for (int[] at : new int[][] {{x + 7, z + 2}, {x + 8, z + 1}}) {
            if (w.blockEntity(at[0], y, at[1]) instanceof Container dispenser) {
                dispenser.setItem(0, new ItemStack(ModItems.DAGANNOTH_SPAWN_EGG.get()));
            }
        }
        w.set(x + 9, y + 2, z + 1, b("Blocks.torch", 3));
        w.set(x + 10, y + 2, z + 6, b("Blocks.torch", 2));
        w.set(x + 7, y + 2, z + 6, b("Blocks.torch", 1));
        for (int k = 4; k <= 7; k++) w.set(x + 10, y + 1, z + k, Blocks.TNT);
        w.set(x + 10, y + 2, z + 7, b("Blocks.stone_button", 4));
        w.set(x + 2, y + 2, z + 9, b("Blocks.stone_button", 3));
        w.set(x + 2, y + 1, z + 9, b("Blocks.ender_chest", 3));
        for (int k = 4; k <= 7; k++) w.set(x + 7, y + 1, z + k, Blocks.TNT);
    }

    private static void market(StructureWriter w, int x, int y, int z) {
        for (int i = 0; i < 3; i++) {
            stall(w, x + 7, y, z + i * 5, true);
            stall(w, x, y, z + i * 5, false);
        }
    }

    private static void stall(StructureWriter w, int x, int y, int z, boolean east) {
        BlockState slab = b("Blocks.wooden_slab", 0), oak = b("Blocks.planks", 0);
        Block fence = Blocks.OAK_FENCE;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) w.set(x + i, y + 3, z + j, slab);
        int back = east ? 0 : 2, front = east ? 2 : 0;
        w.set(x + back, y + 1, z, oak);
        w.set(x + 1, y + 1, z, oak);
        w.set(x + back, y + 1, z + 1, oak);
        w.set(x + back, y + 1, z + 2, oak);
        w.set(x + 1, y + 1, z + 2, oak);
        w.set(x + front, y + 1, z, fence);
        w.set(x + front, y + 1, z + 2, fence);
        w.set(x, y + 2, z, fence);
        w.set(x, y + 2, z + 2, fence);
        w.set(x + 2, y + 2, z, fence);
        w.set(x + 2, y + 2, z + 2, fence);
    }

    private static void craftBuilding(StructureWriter w, Random rand, int x, int y, int z) {
        BlockState spruce = b("Blocks.planks", 1), pane = Blocks.GLASS_PANE.defaultBlockState();
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < 12; j++) {
                w.set(x + j, y, z + i, spruce);
                if (i < 3) w.set(x + j, y + 4 + i, z + i, b("Blocks.spruce_stairs", 2));
                if (i > 3) w.set(x + j, y + 10 - i, z + i, b("Blocks.spruce_stairs", 3));
                if (i == 3) w.set(x + j, y + 6, z + 3, spruce);
            }
        }
        for (int i = 0; i < 7; i++) {
            for (int j = 1; j < 4; j++) {
                BlockState side = i == 3 && j == 2 ? pane : spruce;
                w.set(x, y + j, z + i, side);
                w.set(x + 11, y + j, z + i, side);
            }
            if (i > 0 && i < 4) {
                for (int j = 4; j < 4 + i; j++) {
                    w.set(x, y + j, z + i, spruce);
                    w.set(x + 11, y + j, z + i, spruce);
                }
            }
            if (i > 3 && i < 6) {
                for (int j = 4; j < 10 - i; j++) {
                    w.set(x, y + j, z + i, spruce);
                    w.set(x + 11, y + j, z + i, spruce);
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            for (int j = 1; j < 4; j++) {
                if (!(i == 3 && (j == 1 || j == 2))) w.set(x + i, y + j, z, spruce);
                w.set(x + i, y + j, z + 6, spruce);
            }
        }
        w.set(x + 1, y + 1, z + 4, b("Blocks.furnace", 5));
        w.set(x + 1, y + 1, z + 5, b("Blocks.furnace", 5));
        w.set(x + 4, y + 1, z + 2, Blocks.ANVIL);
        w.set(x + 4, y + 1, z + 5, GielinorStructures.chestState(Blocks.CHEST, Direction.NORTH, ChestType.LEFT));
        w.set(x + 5, y + 1, z + 5, GielinorStructures.chestState(Blocks.CHEST, Direction.NORTH, ChestType.RIGHT));
        w.set(x + 6, y + 1, z + 5, Blocks.CRAFTING_TABLE);
        w.set(x + 7, y + 1, z + 5, Blocks.CAULDRON);
        w.set(x + 1, y + 2, z + 2, b("Blocks.torch", 1));
        w.set(x + 1, y + 2, z + 4, b("Blocks.torch", 1));
        w.set(x + 10, y + 2, z + 2, b("Blocks.torch", 2));
        w.set(x + 10, y + 2, z + 4, b("Blocks.torch", 2));
        w.set(x + 3, y + 1, z, b("Blocks.wooden_door", 1));
        w.set(x + 3, y + 2, z, upperDoor("Blocks.wooden_door", 1));
        for (int i = 1; i < 6; i++) w.set(x + 10, y + 1, z + i, b("Blocks.wool", rand.nextInt(16)));
    }

    private static void pen(StructureWriter w, Random rand, int x, int y, int z) {
        Block fence = Blocks.OAK_FENCE;
        for (int i = 3; i < 9; i++) {
            w.set(x, y + 1, z + i, fence);
            w.set(x + 7, y + 1, z + i, fence);
        }
        for (int i = 0; i < 3; i++) {
            w.set(x + 1, y + 1, z + i + 1, fence);
            w.set(x + 6, y + 1, z + i + 1, fence);
            w.set(x + 1, y + 1, z + i + 8, fence);
            w.set(x + 6, y + 1, z + i + 8, fence);
        }
        for (int i = 0; i < 4; i++) {
            w.set(x + i + 2, y + 1, z, fence);
            w.set(x + i + 2, y + 1, z + 11, fence);
        }
        w.set(x + 2, y + 1, z + 10, fence);
        w.set(x + 2, y + 1, z + 1, fence);
        w.set(x + 5, y + 1, z + 10, fence);
        w.set(x + 5, y + 1, z + 1, fence);
        // Metadata 0 torches on the fence posts stand on top of them.
        BlockState torch = b("Blocks.torch", 5);
        w.set(x + 2, y + 2, z + 10, torch);
        w.set(x + 2, y + 2, z + 1, torch);
        w.set(x + 5, y + 2, z + 10, torch);
        w.set(x + 5, y + 2, z + 1, torch);
        for (int i = 0; i < 10; i++) {
            int xLoc = rand.nextInt(4) + 2;
            int zLoc = rand.nextInt(8) + 2;
            w.spawn(ModEntities.YAK.get(), x + xLoc, y + 1, z + zLoc, 0, false, e -> {});
        }
    }
}
