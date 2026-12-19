package io.github.ike2117.wildycraft.entity;

import io.github.ike2117.wildycraft.item.BaitedFishingRodItem;
import io.github.ike2117.wildycraft.item.MagicStaffItem;
import io.github.ike2117.wildycraft.registry.ModEntities;
import io.github.ike2117.wildycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 1.7.10 {@code EntityBaitedFishHook}: the Baited Fishing Rod's bobber. It keeps the 1.7.10 bobber physics and bite
 * window instead of vanilla loot-table fishing: a bite comes at random (1 in 500 per tick, 1 in 300 in rain), and
 * reeling in during the bite catches a Raw Herring, Raw Pike, or (deep underground) Raw Cavefish for one Fishing Bait.
 */
public class BaitedFishHookEntity extends FishingHook {
    private static final double MAX_OWNER_DISTANCE_SQR = 1024.0D;
    private static final int WATER_SLICES = 5;

    private boolean inGround;
    private int ticksInAir;
    private int ticksCatchable;
    private Entity hookedEntity;

    public BaitedFishHookEntity(EntityType<? extends BaitedFishHookEntity> type, Level level) {
        super(type, level);
    }

    public BaitedFishHookEntity(Level level, Player player) {
        this(ModEntities.BAITED_FISH_HOOK.get(), level);
        this.setOwner(player);
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        float yawRad = yaw / 180.0F * (float) Math.PI;
        float pitchRad = pitch / 180.0F * (float) Math.PI;
        this.setPos(
                player.getX() - (double) (Mth.cos(yawRad) * 0.16F),
                player.getEyeY() - 0.10000000149011612D,
                player.getZ() - (double) (Mth.sin(yawRad) * 0.16F)
        );
        this.setYRot(yaw);
        this.setXRot(pitch);
        float f = 0.4F;
        double mx = (double) (-Mth.sin(yawRad) * Mth.cos(pitchRad) * f);
        double mz = (double) (Mth.cos(yawRad) * Mth.cos(pitchRad) * f);
        double my = (double) (-Mth.sin(pitchRad) * f);
        calculateVelocity(mx, my, mz, 1.5F, 1.0F);
    }

    /** 1.7.10 {@code calculateVelocity}: normalizes the heading, adds a small random spread, and scales it. */
    private void calculateVelocity(double x, double y, double z, float speed, float spread) {
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        x /= length;
        y /= length;
        z /= length;
        x += this.random.nextGaussian() * 0.007499999832361937D * (double) spread;
        y += this.random.nextGaussian() * 0.007499999832361937D * (double) spread;
        z += this.random.nextGaussian() * 0.007499999832361937D * (double) spread;
        x *= speed;
        y *= speed;
        z *= speed;
        this.setDeltaMovement(x, y, z);
        float horizontal = (float) Math.sqrt(x * x + z * z);
        this.setYRot((float) (Math.atan2(x, z) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(y, (double) horizontal) * 180.0D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    // Vanilla bobbers ignore server position updates on the client; 1.7.10 interpolated toward them.
    //? if <1.20.5 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.setPos(x, y, z);
        this.setRot(yRot, xRot);
    }
    *///?} elif <26.1 {
    /*@Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.setPos(x, y, z);
        this.setRot(yRot, xRot);
    }
    *///?}

    @Override
    public void tick() {
        //? if >=26.1 {
        this.getInterpolation().interpolate();
        //?}
        this.baseTick();
        Level level = this.level();
        Player owner = this.getPlayerOwner();

        if (!level.isClientSide()) {
            if (owner == null || shouldStopFishing(owner)) {
                this.discard();
                return;
            }
            if (this.hookedEntity != null) {
                if (!this.hookedEntity.isRemoved()) {
                    this.setPos(this.hookedEntity.getX(),
                            this.hookedEntity.getBoundingBox().minY + (double) this.hookedEntity.getBbHeight() * 0.8D,
                            this.hookedEntity.getZ());
                    return;
                }
                this.hookedEntity = null;
            }
        }

        if (this.inGround) {
            // 1.7.10 never recorded the block it hit, so the "still in that block" check always failed one tick later.
            this.inGround = false;
            Vec3 m = this.getDeltaMovement();
            this.setDeltaMovement(m.x * (double) (this.random.nextFloat() * 0.2F),
                    m.y * (double) (this.random.nextFloat() * 0.2F),
                    m.z * (double) (this.random.nextFloat() * 0.2F));
            this.ticksInAir = 0;
        } else {
            ++this.ticksInAir;
        }

        Vec3 motion = this.getDeltaMovement();
        Vec3 from = this.position();
        Vec3 to = from.add(motion);
        HitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            to = hit.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, this, from, to,
                this.getBoundingBox().expandTowards(motion).inflate(1.0D),
                e -> !e.isSpectator() && e.isPickable() && (e != owner || this.ticksInAir >= 5), 0.3F);
        if (entityHit != null) {
            hit = entityHit;
        }

        if (hit.getType() == HitResult.Type.ENTITY) {
            if (!level.isClientSide()) {
                Entity target = ((EntityHitResult) hit).getEntity();
                boolean hurt;
                //? if >=26.1 {
                hurt = target.hurtServer((ServerLevel) level, this.damageSources().thrown(this, owner), 0.0F);
                //?} else {
                /*hurt = target.hurt(this.damageSources().thrown(this, owner), 0.0F);
                *///?}
                if (hurt) {
                    this.hookedEntity = target;
                }
            }
        } else if (hit.getType() == HitResult.Type.BLOCK) {
            this.inGround = true;
        }

        if (!this.inGround) {
            moveAndFloat(level);
        }
    }

    private void moveAndFloat(Level level) {
        this.move(MoverType.SELF, this.getDeltaMovement());
        Vec3 motion = this.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        float yaw = (float) (Math.atan2(motion.x, motion.z) * 180.0D / Math.PI);
        float pitch = (float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI);
        while (pitch - this.xRotO < -180.0F) {
            this.xRotO -= 360.0F;
        }
        while (pitch - this.xRotO >= 180.0F) {
            this.xRotO += 360.0F;
        }
        while (yaw - this.yRotO < -180.0F) {
            this.yRotO -= 360.0F;
        }
        while (yaw - this.yRotO >= 180.0F) {
            this.yRotO += 360.0F;
        }
        this.setXRot(this.xRotO + (pitch - this.xRotO) * 0.2F);
        this.setYRot(this.yRotO + (yaw - this.yRotO) * 0.2F);

        float drag = 0.92F;
        if (this.onGround() || this.horizontalCollision) {
            drag = 0.5F;
        }

        double waterFraction = waterFraction(level);
        double mx = motion.x;
        double my = motion.y;
        double mz = motion.z;

        if (waterFraction > 0.0D) {
            if (this.ticksCatchable > 0) {
                --this.ticksCatchable;
            } else if (!level.isClientSide()) {
                BlockPos above = BlockPos.containing(this.getX(), this.getY(), this.getZ()).above();
                int chance = level.isRainingAt(above) ? 300 : 500;
                if (this.random.nextInt(chance) == 0) {
                    this.ticksCatchable = this.random.nextInt(30) + 10;
                    my -= 0.20000000298023224D;
                    this.playSound(SoundEvents.GENERIC_SPLASH, 0.25F,
                            1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.4F);
                    biteParticles((ServerLevel) level, mx, my, mz);
                }
            }
        }

        if (this.ticksCatchable > 0) {
            my -= (double) (this.random.nextFloat() * this.random.nextFloat() * this.random.nextFloat()) * 0.2D;
        }

        my += 0.03999999910593033D * (waterFraction * 2.0D - 1.0D);
        if (waterFraction > 0.0D) {
            drag = (float) ((double) drag * 0.9D);
            my *= 0.8D;
        }
        this.setDeltaMovement(mx * (double) drag, my * (double) drag, mz * (double) drag);
    }

    /** Fraction (in fifths) of the hitbox's height that is under water, as 1.7.10 measured it. */
    private double waterFraction(Level level) {
        AABB box = this.getBoundingBox();
        double fraction = 0.0D;
        for (int k = 0; k < WATER_SLICES; ++k) {
            double minY = box.minY + (box.maxY - box.minY) * (double) k / (double) WATER_SLICES;
            double maxY = box.minY + (box.maxY - box.minY) * (double) (k + 1) / (double) WATER_SLICES;
            if (isInWater(level, new AABB(box.minX, minY, box.minZ, box.maxX, maxY, box.maxZ))) {
                fraction += 1.0D / (double) WATER_SLICES;
            }
        }
        return fraction;
    }

    private static boolean isInWater(Level level, AABB box) {
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX + 1.0D);
        int minY = Mth.floor(box.minY);
        int maxY = Mth.floor(box.maxY + 1.0D);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ + 1.0D);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x < maxX; ++x) {
            for (int y = minY; y < maxY; ++y) {
                for (int z = minZ; z < maxZ; ++z) {
                    pos.set(x, y, z);
                    FluidState fluid = level.getFluidState(pos);
                    if (fluid.is(FluidTags.WATER) && box.minY < (double) y + (double) fluid.getHeight(level, pos)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void biteParticles(ServerLevel level, double mx, double my, double mz) {
        float width = this.getBbWidth();
        double y = (double) ((float) Mth.floor(this.getBoundingBox().minY) + 1.0F);
        for (int i = 0; (float) i < 1.0F + width * 20.0F; ++i) {
            float dx = (this.random.nextFloat() * 2.0F - 1.0F) * width;
            float dz = (this.random.nextFloat() * 2.0F - 1.0F) * width;
            level.sendParticles(ParticleTypes.BUBBLE, this.getX() + (double) dx, y, this.getZ() + (double) dz, 0,
                    mx, my - (double) (this.random.nextFloat() * 0.2F), mz, 1.0D);
        }
        for (int i = 0; (float) i < 1.0F + width * 20.0F; ++i) {
            float dx = (this.random.nextFloat() * 2.0F - 1.0F) * width;
            float dz = (this.random.nextFloat() * 2.0F - 1.0F) * width;
            level.sendParticles(ParticleTypes.SPLASH, this.getX() + (double) dx, y, this.getZ() + (double) dz, 0,
                    mx, my, mz, 1.0D);
        }
    }

    private boolean shouldStopFishing(Player owner) {
        boolean holdingRod = owner.getMainHandItem().getItem() instanceof BaitedFishingRodItem
                || owner.getOffhandItem().getItem() instanceof BaitedFishingRodItem;
        return owner.isRemoved() || !owner.isAlive() || !holdingRod
                || this.distanceToSqr(owner) > MAX_OWNER_DISTANCE_SQR;
    }

    public boolean isBiting() {
        return this.ticksCatchable > 0;
    }

    /**
     * 1.7.10 {@code catchFish}: reels the hook in.
     *
     * @return rod wear: 3 after pulling a hooked entity, 1 after a catch, 2 if the hook was in a block, otherwise 0
     */
    @Override
    public int retrieve(ItemStack rod) {
        Level level = this.level();
        Player owner = this.getPlayerOwner();
        if (level.isClientSide() || owner == null) {
            return 0;
        }
        int wear = 0;
        if (this.hookedEntity != null) {
            double dx = owner.getX() - this.getX();
            double dy = owner.getY() - this.getY();
            double dz = owner.getZ() - this.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            this.hookedEntity.setDeltaMovement(this.hookedEntity.getDeltaMovement()
                    .add(dx * 0.1D, dy * 0.1D + Math.sqrt(dist) * 0.08D, dz * 0.1D));
            this.hookedEntity.hurtMarked = true;
            wear = 3;
        } else if (this.ticksCatchable > 0) {
            Item bait = ModItems.FISHING_BAIT.get();
            boolean creative = owner.getAbilities().instabuild;
            if (creative || MagicStaffItem.hasItem(owner, bait)) {
                ItemEntity fish = new ItemEntity(level, this.getX(), this.getY(), this.getZ(), new ItemStack(rollFish(owner)));
                double dx = owner.getX() - this.getX();
                double dy = owner.getY() - this.getY();
                double dz = owner.getZ() - this.getZ();
                double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                fish.setDeltaMovement(dx * 0.1D, dy * 0.1D + Math.sqrt(dist) * 0.08D, dz * 0.1D);
                level.addFreshEntity(fish);
                if (!creative) {
                    MagicStaffItem.consumeItem(owner, bait);
                    MagicStaffItem.syncInventory(owner);
                }
                owner.awardStat(Stats.FISH_CAUGHT, 1);
                level.addFreshEntity(new ExperienceOrb(level, owner.getX(), owner.getY() + 0.5D, owner.getZ() + 0.5D,
                        this.random.nextInt(6) + 1));
                wear = 1;
            }
        }
        if (this.inGround) {
            wear = 2;
        }
        this.discard();
        return wear;
    }

    private Item rollFish(Player owner) {
        int k = this.random.nextInt(100);
        if (k > 50) {
            return ModItems.RAW_HERRING.get();
        }
        if (k < 10 && owner.getY() < 20.0D) {
            return ModItems.RAW_CAVEFISH.get();
        }
        return ModItems.RAW_PIKE.get();
    }
}
