package io.github.ike2117.wildycraft.entity.mob;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

public abstract class WildyFamiliarEntity extends TamableAnimal implements WildyFamiliar {
    private final Supplier<Item> scroll;
    private final int healing;
    protected final SimpleContainer cargo;
    private int cooldown;

    protected WildyFamiliarEntity(EntityType<? extends WildyFamiliarEntity> type, Level level,
                                  Supplier<Item> scroll, int healing, int slots) {
        super(type, level);
        this.scroll = scroll;
        this.healing = healing;
        cargo = new SimpleContainer(slots) {
            @Override
            public boolean stillValid(Player player) {
                return isAlive() && isOwnedBy(player) && distanceToSqr(player) <= 64;
            }
        };
        setPersistenceRequired();
    }

    protected static AttributeSupplier.Builder stats(int health, int attack) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, attack);
    }

    @Override
    public UUID getFamiliarOwnerUuid() {
        //? if >=26.1 {
        var owner = getOwnerReference();
        return owner == null ? null : owner.getUUID();
        //?} else {
        /*return getOwnerUUID();
        *///?}
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        boolean combat = this instanceof SpiritWolfEntity || this instanceof DreadFowlEntity || this instanceof PyrelordEntity;
        if (combat) {
            if (!(this instanceof PyrelordEntity)) goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
            if (this instanceof DreadFowlEntity fowl) goalSelector.addGoal(3, new RangedAttackGoal(fowl, 0.25, 30, 10));
            goalSelector.addGoal(4, new MeleeAttackGoal(this, 1, true));
        }
        //? if >=1.21 {
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1, 10, 2));
        //?} else {
        /*goalSelector.addGoal(5, new FollowOwnerGoal(this, 1, 10, 2, false));
        *///?}
        goalSelector.addGoal(7, new RandomStrollGoal(this, 1));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        if (!combat) return;
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isOwnedBy(target) && !(target instanceof WildyFamiliar other && sameOwner(other)) && super.canAttack(target);
    }

    @Override
    //? if >=1.21.2 {
    public boolean hurtServer(ServerLevel server, DamageSource source, float amount) {
    //?} else {
    /*public boolean hurt(DamageSource source, float amount) {
    *///?}
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (source.getEntity() instanceof WildyFamiliar other && sameOwner(other)) return false;
            if (source.getEntity() != null && !(source.getEntity() instanceof Player)
                    && !source.is(DamageTypeTags.IS_PROJECTILE)) amount = (amount + 1) / 2;
            amount *= healthScale();
            setOrderedToSit(false);
        }
        //? if >=1.21.2 {
        return super.hurtServer(server, source, amount);
        //?} else {
        /*return super.hurt(source, amount);
        *///?}
    }

    private float healthScale() {
        return this instanceof PackYakEntity ? Math.min(1F, getMaxHealth() / 3000) : 1;
    }

    @Override
    //? if >=1.21.2 {
    public boolean doHurtTarget(ServerLevel server, Entity target) {
    //?} else {
    /*public boolean doHurtTarget(Entity target) {
    *///?}
        if (!(target instanceof LivingEntity victim) || !canAttack(victim)) return false;
        if (this instanceof PyrelordEntity) {
            //? if >=1.21 {
            victim.igniteForSeconds(20);
            //?} else {
            /*victim.setSecondsOnFire(20);
            *///?}
        }
        float amount = (float)getAttributeValue(Attributes.ATTACK_DAMAGE) + random.nextInt(5);
        //? if >=1.21.2 {
        return victim.hurtServer(server, damageSources().mobAttack(this), amount);
        //?} else {
        /*return victim.hurt(damageSources().mobAttack(this), amount);
        *///?}
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel server, AgeableMob mate) { return null; }

    @Override
    public boolean isFood(ItemStack stack) { return false; }

    protected boolean feed(ItemStack stack) { return stack.is(Items.WHEAT); }

    protected abstract boolean cast(ServerLevel level, Player owner);

    @Override
    public void tick() {
        super.tick();
        if (cooldown > 0) --cooldown;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isOwnedBy(player)) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        boolean basic = this instanceof SpiritWolfEntity || this instanceof DreadFowlEntity;
        if (feed(stack) && getHealth() < getMaxHealth()) {
            heal(healing * healthScale());
        } else if (stack.is(scroll.get()) && (basic || player.isShiftKeyDown())) {
            if (cooldown > 0) {
                player.sendSystemMessage(Component.literal("Scrolls are on cooldown. " + cooldown / 20 + " seconds remaining."));
                return InteractionResult.FAIL;
            }
            if (!cast(server, player)) return InteractionResult.FAIL;
            if (basic) cooldown = 60;
        } else {
            if (basic || player.isShiftKeyDown()) {
                setOrderedToSit(!isOrderedToSit());
                getNavigation().stop();
                setTarget(null);
            } else openInventory(player);
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }

    protected void openInventory(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) ->
                new ChestMenu(cargo.getContainerSize() == 18 ? net.minecraft.world.inventory.MenuType.GENERIC_9x2
                        : net.minecraft.world.inventory.MenuType.GENERIC_9x3, id, inventory, cargo, cargo.getContainerSize() / 9),
                getDisplayName()));
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && level() instanceof ServerLevel server && !cargo.isEmpty()) {
            Containers.dropContents(server, blockPosition(), cargo);
            cargo.clearContent();
        }
    }

    // TamableAnimal handles Owner and Sitting. Keep slot numbers, including gaps, in the vanilla Items list.
    //? if >=26.1 {
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        ContainerHelper.saveAllItems(output, cargo.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        ContainerHelper.loadAllItems(input, cargo.getItems());
    }
    //?} else if >=1.21 {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ContainerHelper.saveAllItems(tag, cargo.getItems(), registryAccess());
    }
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        ContainerHelper.loadAllItems(tag, cargo.getItems(), registryAccess());
    }
    *///?} else {
    /*@Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var items = net.minecraft.core.NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < items.size(); ++i) items.set(i, cargo.getItem(i));
        ContainerHelper.saveAllItems(tag, items);
    }
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        var items = net.minecraft.core.NonNullList.withSize(cargo.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        for (int i = 0; i < items.size(); ++i) cargo.setItem(i, items.get(i));
    }
    *///?}
}
