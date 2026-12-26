package io.github.ike2117.wildycraft.qa;

import io.github.ike2117.wildycraft.prayer.PrayerAltarBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Signs, boats and altars of all woods as a player uses them, and pictures of every set. */
final class WoodUseTests {
    private static final int GROUND = QaSuite.FLOOR;
    private static final BlockPos BENCH = new BlockPos(0, GROUND + 1, 4);
    private static final List<String> VANILLA = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry",
            "bamboo", "crimson", "warped");
    private static final int CHEST = 27;

    private WoodUseTests() {
    }

    private static void set(QaContext q, BlockPos pos, Block block) {
        q.level().setBlockAndUpdate(pos, block.defaultBlockState());
    }

    // ---- Signs ----

    /** Every sign goes on the ground, below a block and on a wall, opens for writing, and keeps its text when it is saved. */
    static void signs(QaContext q) {
        q.server(() -> {
            BlockPos.betweenClosed(-1, GROUND + 3, 4, 1, GROUND + 3, 4).forEach(pos -> set(q, pos, Blocks.STONE));
            BlockPos.betweenClosed(-1, GROUND + 1, 6, 1, GROUND + 3, 6).forEach(pos -> set(q, pos, Blocks.STONE));
        });
        for (String wood : WoodSetTests.WOODS) {
            place(q, wood, "sign", "sign", BENCH.below(), Direction.UP);
            place(q, wood, "sign", "wall_sign", BENCH.south(2), Direction.NORTH);
            place(q, wood, "hanging_sign", "hanging_sign", BENCH.above(2), Direction.DOWN);
            place(q, wood, "hanging_sign", "wall_hanging_sign", BENCH.south(2), Direction.NORTH);
        }
    }

    private static void place(QaContext q, String wood, String item, String block, BlockPos against, Direction side) {
        String name = wood + "_" + block;
        BlockPos pos = against.relative(side);
        q.server(() -> {
            q.player().setItemInHand(InteractionHand.MAIN_HAND, QaItems.stack(wood + "_" + item));
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(against).relative(side, 0.5), side, against, false);
            q.player().gameMode.useItemOn(q.player(), q.level(), q.player().getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            QaContext.equal(QaContext.id(q.level().getBlockState(pos)), "wildycraft:" + name, "the sign");
        });
        q.waitClient("the screen to write on " + name, 40, () -> q.mc.screen instanceof AbstractSignEditScreen);
        if (wood.equals("yew") && item.equals(block)) {
            q.ticks(3);
            q.screenshot("woods-writing_" + item + ".png");
        }
        q.input.closeScreen();
        q.server(() -> {
            BlockEntity sign = q.level().getBlockEntity(pos);
            QaContext.check(sign instanceof SignBlockEntity && sign.getType().isValid(sign.getBlockState()), name + " holds no text");
            ((SignBlockEntity) sign).setText(new SignText().setMessage(1, Component.literal(name)), true);
            //? if >=1.21 {
            BlockEntity loaded = BlockEntity.loadStatic(pos, sign.getBlockState(), sign.saveWithFullMetadata(q.level().registryAccess()),
                    q.level().registryAccess());
            //?} else {
            /*BlockEntity loaded = BlockEntity.loadStatic(pos, sign.getBlockState(), sign.saveWithFullMetadata());
            *///?}
            QaContext.check(loaded instanceof SignBlockEntity read && read.getFrontText().getMessage(1, false).getString().equals(name),
                    "the text of " + name + " is gone when it is loaded");
            q.level().removeBlock(pos, false);
        });
    }

    // ---- Boats ----

    /** Boats go onto water from the hand and from a dispenser, carry somebody or a chest, and drop themselves when they break. */
    static void boats(QaContext q) {
        try {
            q.server(() -> BlockPos.betweenClosed(-3, GROUND, 1, 3, GROUND, 9).forEach(pos -> set(q, pos, Blocks.WATER)));
            q.input.moveTo(0.5, GROUND + 1, -0.5);
            for (String wood : WoodSetTests.WOODS) {
                for (String kind : List.of("_boat", "_chest_boat")) {
                    fromHand(q, wood + kind);
                    q.server(() -> fromDispenser(q, wood + kind));
                    q.discardMobs();
                }
                falls(q, wood);
            }
        } finally {
            q.server(() -> q.player().stopRiding());
            q.discardMobs();
            q.clearDrops();
        }
    }

    private static List<Entity> boatsNear(QaContext q) {
        return q.entities(Entity.class, 20, entity -> BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath().endsWith("boat"));
    }

    private static Entity onlyBoat(QaContext q, String name) {
        List<Entity> boats = boatsNear(q);
        QaContext.equal(boats.stream().map(boat -> BuiltInRegistries.ENTITY_TYPE.getKey(boat.getType()).toString()).toList(),
                List.of("wildycraft:" + name), "boats on the water");
        return boats.get(0);
    }

    private static void fromHand(QaContext q, String name) {
        q.input.hold("wildycraft:" + name);
        q.cmd("tp @s 0.5 " + (GROUND + 1) + " -0.5 0 25");
        q.ticks(2);
        q.input.use();
        q.waitServer(name + " on the water", 40, () -> !boatsNear(q).isEmpty());
        int id = q.server(() -> {
            Entity boat = onlyBoat(q, name);
            QaContext.equal(QaItems.label(boat.getPickResult()), "1 wildycraft:" + name, "what the middle button picks");
            QaContext.check(q.player().startRiding(boat), "nobody can sit in " + name);
            if (name.endsWith("chest_boat")) {
                QaContext.equal(((Container) boat).getContainerSize(), CHEST, "slots of " + name);
                ((Container) boat).setItem(0, new ItemStack(Items.APPLE));
            }
            return boat.getId();
        });
        q.waitClient("the player in " + name, 40, () -> q.mc.player.getVehicle() == q.mc.level.getEntity(id) && q.mc.player.isPassenger());
        q.server(() -> {
            q.player().stopRiding();
            Entity boat = onlyBoat(q, name);
            //? if >=26.1 {
            boat.hurtServer(q.level(), q.level().damageSources().generic(), 100);
            //?} else {
            /*boat.hurt(q.level().damageSources().generic(), 100);
            *///?}
            QaContext.check(boat.isRemoved(), name + " does not break");
            List<String> drops = drops(q);
            List<String> wanted = name.endsWith("chest_boat") ? List.of("1 minecraft:apple", "1 wildycraft:" + name) : List.of("1 wildycraft:" + name);
            QaContext.equal(drops, wanted, "drops of " + name);
        });
        q.clearDrops();
    }

    private static List<String> drops(QaContext q) {
        return q.entities(ItemEntity.class, 24, item -> true).stream().map(item -> QaItems.label(item.getItem())).sorted().toList();
    }

    private static void fromDispenser(QaContext q, String name) {
        BlockPos pos = new BlockPos(0, GROUND + 1, 0);
        q.level().setBlockAndUpdate(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.SOUTH));
        DispenserBlockEntity dispenser = (DispenserBlockEntity) q.level().getBlockEntity(pos);
        dispenser.setItem(0, QaItems.stack(name));
        q.level().getBlockState(pos).tick(q.level(), pos, q.level().getRandom());
        QaContext.check(dispenser.getItem(0).isEmpty(), "the dispenser has kept " + name);
        QaContext.check(onlyBoat(q, name).getZ() > 1, name + " is not in front of the dispenser");
        set(q, pos, Blocks.AIR);
    }

    /** What is left of a boat that falls onto land, which is the planks of its wood before 26.1 and the whole boat since. */
    private static void falls(QaContext q, String wood) {
        List<List<String>> left = new ArrayList<>();
        for (String name : List.of("wildycraft:" + wood, "spruce")) {
            //? if >=26.1 {
            String boat = name + "_boat";
            //?} else {
            /*String boat = name.equals("spruce") ? "boat" : name + "_boat";
            *///?}
            q.cmd("summon " + boat + " 6.5 " + (GROUND + 9) + " -6.5" + (boat.equals("boat") ? " {Type:\"spruce\"}" : ""));
            q.ticks(40);
            left.add(q.server(() -> Stream.concat(drops(q).stream(), boatsNear(q).stream().map(whole -> "a boat"))
                    .map(drop -> drop.replace("minecraft:spruce", "wildycraft:" + wood)).toList()));
            q.discardMobs();
            q.clearDrops();
        }
        QaContext.equal(left.get(0), left.get(1), "what is left of a " + wood + " boat that fell");
        q.note(wood + ": " + left.get(0));
    }

    // ---- Altars ----

    private static List<String> vanillaWoods() {
        //? if >=26.1 {
        return Stream.concat(VANILLA.stream(), Stream.of("pale_oak")).toList();
        //?} else {
        /*return VANILLA;
        *///?}
    }

    /** Planks of each wood make one altar, which is of that wood, and mixed ones the oak one. All of them work as that does. */
    static void altars(QaContext q) {
        List<String> altar = List.of("GwG", "PyP", "PPP");
        List<String> woods = Stream.concat(vanillaWoods().stream(), WoodSetTests.WOODS.stream()).toList();
        q.server(() -> {
            Block oak = QaItems.block("oak_prayer_altar");
            for (String wood : woods) {
                String name = wood + "_prayer_altar";
                QaContext.equal(WoodSetTests.made(q, altar, List.of(wood)), "1 wildycraft:" + name, "the altar of " + wood);
                Block block = QaItems.block(name);
                BlockState state = block.defaultBlockState();
                QaContext.check(block instanceof PrayerAltarBlock of && of.tier() == PrayerAltarBlock.Tier.OAK, name + " is another altar");
                QaContext.equal(block.builtInRegistryHolder().tags().collect(Collectors.toSet()),
                        oak.builtInRegistryHolder().tags().collect(Collectors.toSet()), "tags of " + name);
                QaContext.check(state.requiresCorrectToolForDrops() && new ItemStack(Items.WOODEN_AXE).isCorrectToolForDrops(state)
                        && !ItemStack.EMPTY.isCorrectToolForDrops(state), name + " does not need an axe");
                QaContext.equal(state.getDestroySpeed(q.level(), BENCH), oak.defaultBlockState().getDestroySpeed(q.level(), BENCH), "strength");
                QaContext.equal(state.getLightEmission(), oak.defaultBlockState().getLightEmission(), "light of " + name);
                QaContext.equal(Block.getDrops(state, q.level(), BENCH, null).stream().map(QaItems::label).toList(), List.of("1 wildycraft:" + name),
                        "drops of " + name);
                for (String other : woods) {
                    if (!other.equals(wood)) {
                        QaContext.equal(WoodSetTests.made(q, altar, List.of(wood, other)), "1 wildycraft:oak_prayer_altar",
                                "the altar of " + wood + " and " + other);
                    }
                }
            }
            long all = BuiltInRegistries.BLOCK.stream().filter(PrayerAltarBlock.class::isInstance)
                    .filter(block -> ((PrayerAltarBlock) block).tier() == PrayerAltarBlock.Tier.OAK)
                    .filter(block -> QaContext.id(block.defaultBlockState()).startsWith("wildycraft:") && !QaContext.id(block.defaultBlockState()).contains("/"))
                    .count();
            QaContext.equal(all, (long) woods.size(), "altars of wood");
            List<String> wrong = List.of("GwG", "PyP", "PP ");
            QaContext.equal(WoodSetTests.made(q, wrong, List.of("willow", "oak")), "0 minecraft:air", "an altar without all of its planks");
        });
        q.note(woods.size() + " altars");
    }

    // ---- Looks ----

    /** A front with everything of one wood on it, and its boats on a pool before that. */
    private static void show(QaContext q, String wood) {
        String own = "wildycraft:" + wood + "_";
        String bare = "wildycraft:stripped_" + wood + "_";
        fill(q, -6, 1, 7, 6, 3, 7, own + "planks");
        fill(q, -6, 4, 7, 6, 4, 7, bare + "log[axis=x]");
        fill(q, -6, 4, 6, 6, 4, 6, own + "slab[type=bottom]");
        fill(q, -7, 1, 6, -7, 4, 7, own + "log");
        fill(q, 7, 1, 6, 7, 4, 7, own + "log");
        for (int i = 0; i < 2; i++) {
            String half = i == 0 ? "lower" : "upper";
            put(q, 0, 1 + i, 7, own + "door[facing=south,hinge=left,half=" + half + "]");
            put(q, 1, 1 + i, 7, own + "door[facing=south,hinge=right,half=" + half + "]");
        }
        put(q, 3, 2, 7, own + "trapdoor[facing=north,open=true]");
        put(q, -2, 2, 7, own + "trapdoor[facing=north,open=true]");
        put(q, -2, 1, 6, own + "trapdoor[facing=north,half=bottom]");
        put(q, 5, 2, 6, own + "wall_sign[facing=north]");
        //? if >=26.1
        put(q, -4, 2, 6, own + "shelf[facing=north]");
        put(q, 2, 3, 6, own + "hanging_sign[rotation=8]");
        put(q, -5, 3, 6, own + "wall_hanging_sign[facing=north]");
        put(q, 4, 1, 4, own + "sign[rotation=8]");
        fill(q, 5, 1, 4, 8, 1, 4, own + "fence");
        put(q, 6, 1, 4, own + "fence_gate[facing=north]");
        fill(q, -5, 1, 4, -4, 1, 4, own + "stairs[facing=south]");
        put(q, -6, 1, 4, own + "slab");
        put(q, -7, 1, 4, bare + "log");
        put(q, -8, 1, 4, bare + "wood");
        put(q, -8, 2, 4, own + "wood");
        put(q, -2, 1, 4, own + "prayer_altar[facing=north]");
        q.cmd("fill -4 " + GROUND + " 0 5 " + GROUND + " 2 minecraft:water",
                "summon " + own + "boat 3.2 " + (GROUND + 1) + " 1.5 {Rotation:[60f,0f]}",
                "summon " + own + "chest_boat -1.8 " + (GROUND + 1) + " 1.5 {Rotation:[120f,0f]}");
        q.server(() -> {
            write(q, 5, 2, 6, wood);
            write(q, 4, 1, 4, wood);
            write(q, 2, 3, 6, wood);
            write(q, -5, 3, 6, wood);
        });
        //? if >=26.1
        q.cmd("item replace block -4 " + (GROUND + 2) + " 6 container.1 with wildycraft:" + wood + "_log");
    }

    private static void write(QaContext q, int x, int y, int z, String text) {
        SignBlockEntity sign = (SignBlockEntity) q.level().getBlockEntity(new BlockPos(x, GROUND + y, z));
        sign.setText(new SignText().setMessage(1, Component.literal(text)), true);
    }

    private static void put(QaContext q, int x, int y, int z, String block) {
        q.setblock(x, GROUND + y, z, block);
    }

    private static void fill(QaContext q, int x, int y, int z, int toX, int toY, int toZ, String block) {
        q.cmd("fill " + x + " " + (GROUND + y) + " " + z + " " + toX + " " + (GROUND + toY) + " " + toZ + " " + block);
    }

    private static void clear(QaContext q) {
        q.discardMobs();
        q.server(() -> {
            BlockPos.betweenClosed(-14, GROUND + 1, -2, 14, GROUND + 6, 14)
                    .forEach(pos -> q.level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS));
            BlockState ground = q.state(12, GROUND, 12);
            BlockPos.betweenClosed(-4, GROUND, 0, 5, GROUND, 2).forEach(pos -> q.level().setBlock(pos, ground, Block.UPDATE_CLIENTS));
        });
        q.clearDrops();
    }

    private static void picture(QaContext q, double z, double up, int pitch, String name) {
        q.cmd("tp @s 0.5 " + (GROUND + up) + " " + z + " 0 " + pitch);
        q.ticks(10);
        q.waitClient("the blocks to be drawn", 200, () -> QaCompat.allSectionsRendered(q.mc));
        q.screenshot(name);
    }

    /** Every set as a whole. */
    static void sets(QaContext q) {
        q.gameMode(net.minecraft.world.level.GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            for (String wood : WoodSetTests.WOODS) {
                show(q, wood);
                picture(q, -1.6, 2.6, 14, "woods-" + wood + ".png");
                clear(q);
            }
        } finally {
            clear(q);
            q.resetView();
            q.gameMode(net.minecraft.world.level.GameType.CREATIVE);
        }
    }

    /** All altars, all doors and trapdoors, a sign that is written on, and items. */
    static void look(QaContext q) {
        List<String> woods = Stream.concat(vanillaWoods().stream(), WoodSetTests.WOODS.stream()).toList();
        q.gameMode(net.minecraft.world.level.GameType.SPECTATOR);
        q.view(CameraType.FIRST_PERSON, true);
        try {
            for (int i = 0; i < woods.size(); i++) {
                boolean ours = i >= woods.size() - WoodSetTests.WOODS.size();
                int across = ours ? i - (woods.size() - WoodSetTests.WOODS.size()) : i % 6;
                int row = ours ? 0 : 1 + i / 6;
                put(q, (ours ? 6 : 5) - 2 * across, 1 + row, 3 + 2 * row, "wildycraft:" + woods.get(i) + "_prayer_altar[facing=north]");
            }
            picture(q, -0.5, 3.4, 27, "woods-altars.png");
            clear(q);
            for (int i = 0; i < WoodSetTests.WOODS.size(); i++) {
                String own = "wildycraft:" + WoodSetTests.WOODS.get(i) + "_";
                int x = 6 - 2 * i;
                fill(q, x - 1, 1, 4, x, 4, 4, own + "planks");
                put(q, x, 1, 4, own + "door[facing=south,half=lower]");
                put(q, x, 2, 4, own + "door[facing=south,half=upper]");
                put(q, x, 4, 3, own + "trapdoor[facing=north,open=true]");
            }
            picture(q, -0.6, 1.4, 0, "woods-doors.png");
        } finally {
            clear(q);
            q.resetView();
            q.gameMode(net.minecraft.world.level.GameType.CREATIVE);
        }
        q.input.openInventory();
        q.input.creativeSearch("maple");
        q.ticks(5);
        q.screenshot("woods-items.png");
        q.input.closeScreen();
    }
}
