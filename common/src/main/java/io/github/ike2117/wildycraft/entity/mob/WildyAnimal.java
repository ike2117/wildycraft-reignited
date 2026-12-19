package io.github.ike2117.wildycraft.entity.mob;

import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
//? if >=1.21.2 {
import net.minecraft.world.entity.EntitySpawnReason;
//?} else {
/*import net.minecraft.world.entity.MobSpawnType;
*///?}
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import io.github.ike2117.wildycraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.crafting.Ingredient;

public abstract class WildyAnimal extends Animal {
    protected WildyAnimal(EntityType<? extends WildyAnimal> type, Level level) {
        super(type, level);
    }

    /** Mob attributes plus, from 1.21.2, the tempt range that {@code TemptGoal} reads. */
    protected static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder animalAttributes() {
        //? if >=1.21.2 {
        return createAnimalAttributes();
        //?} else {
        /*return createMobAttributes();
        *///?}
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.25));
        if (this instanceof ChinchompaEntity) {
            goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Player.class, 8, 1.5, 1.5));
        } else {
            goalSelector.addGoal(2, new BreedGoal(this, 1));
            goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        }
        if (this instanceof TurtleEntity) {
            //? if >=1.21 {
            goalSelector.addGoal(3, new TemptGoal(this, 1, stack -> stack.is(Items.CARROT_ON_A_STICK), false));
            //?} else {
            /*goalSelector.addGoal(3, new TemptGoal(this, 1, Ingredient.of(Items.CARROT_ON_A_STICK), false));
            *///?}
        }
        if (this instanceof CamelEntity)
            goalSelector.addGoal(2, new AvoidEntityGoal<>(this, DesertWolfEntity.class, 8, 1, 1.5));
        //? if >=1.21 {
        goalSelector.addGoal(3, new TemptGoal(this, 1, stack -> stack.is(food().asItem()), false));
        //?} else {
        /*goalSelector.addGoal(3, new TemptGoal(this, 1, Ingredient.of(food()), false));
        *///?}
        goalSelector.addGoal(6, new RandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    private ItemLike food() {
        if (this instanceof TurtleEntity) return Items.CARROT;
        if (this instanceof ChinchompaEntity) return ModItems.UGTHANKI_KEBAB.get();
        return Items.WHEAT;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return !(this instanceof ChinchompaEntity) && stack.is(food().asItem());
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return spawnOffspring(level);
    }

    protected AgeableMob spawnOffspring(ServerLevel level) {
        //? if >=1.21.2 {
        return (AgeableMob) getType().create(level, EntitySpawnReason.BREEDING);
        //?} else {
        /*return (AgeableMob) getType().create(level);
        *///?}
    }

    public static boolean checkWildyAnimalSpawnRules(EntityType<? extends Mob> type,
            ServerLevelAccessor level,
            //? if >=1.21.2 {
            EntitySpawnReason reason,
            //?} else {
            /*MobSpawnType reason,
            *///?}
            BlockPos pos, RandomSource random) {
        var ground = level.getBlockState(pos.below());
        return (ground.is(ModBlocks.GIELINOR_SOIL.get()) || ground.is(ModBlocks.GIELINOR_SAND.get())
                || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.SAND))
                && (type == io.github.ike2117.wildycraft.registry.ModEntities.TURTLE.get()
                || level.getRawBrightness(pos, 0) > 8);
    }

    @Override
    //? if >=1.21 {
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
    //?} else {
    /*protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        ServerLevel level = (ServerLevel) level();
    *///?}
        dropWildyLoot(level, source, recentlyHit);
    }

    protected abstract void dropWildyLoot(ServerLevel level, DamageSource source, boolean recentlyHit);

    protected void dropItem(ServerLevel level, ItemLike item, int count) {
        dropStack(level, new ItemStack(item, count));
    }

    protected void dropStack(ServerLevel level, ItemStack stack) {
        //? if >=1.21.2 {
        spawnAtLocation(level, stack);
        //?} else {
        /*spawnAtLocation(stack);
        *///?}
    }
}
