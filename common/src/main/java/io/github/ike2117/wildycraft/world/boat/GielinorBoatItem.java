package io.github.ike2117.wildycraft.world.boat;

//? if <26.1 {
/*import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/^* Puts a boat of its own type where the player looks. Vanilla's item only knows boats of vanilla's woods before 26.1. ^/
final class GielinorBoatItem extends Item {
    private static final double REACH = 5;
    /^* Forge makes the items before the entities. ^/
    private final Supplier<? extends EntityType<? extends Boat>> boat;

    GielinorBoatItem(Supplier<? extends EntityType<? extends Boat>> boat, Item.Properties properties) {
        super(properties);
        this.boat = boat;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult target = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (target.getType() != HitResult.Type.BLOCK || standsInSomething(level, player)) {
            return InteractionResultHolder.pass(stack);
        }
        Boat placed = create(boat.get(), level, target.getLocation(), player.getYRot(), stack, player);
        if (!level.noCollision(placed, placed.getBoundingBox())) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            if (!level.addFreshEntity(placed)) {
                // Another mod has forbidden it, for example in a protected place.
                return InteractionResultHolder.fail(stack);
            }
            level.gameEvent(player, GameEvent.ENTITY_PLACE, target.getLocation());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /^* Whether the player's eyes are inside of an entity, such as another boat, which takes the click then. ^/
    private static boolean standsInSomething(Level level, Player player) {
        Vec3 eyes = player.getEyePosition();
        List<Entity> near = level.getEntities(player,
                player.getBoundingBox().expandTowards(player.getViewVector(1).scale(REACH)).inflate(1),
                EntitySelector.NO_SPECTATORS.and(Entity::isPickable));
        return near.stream().anyMatch(entity -> entity.getBoundingBox().inflate(entity.getPickRadius()).contains(eyes));
    }

    static Boat create(EntityType<? extends Boat> type, Level level, Vec3 place, float direction, ItemStack stack, @Nullable Player player) {
        Boat made = Objects.requireNonNull(type.create(level), "boats are part of every world");
        move(made, place);
        //? if >=1.21 {
        if (level instanceof ServerLevel server) {
            EntityType.<Boat>createDefaultStackConfig(server, stack, player).accept(made);
        }
        //?}
        made.setYRot(direction);
        return made;
    }

    static void move(Boat boat, Vec3 place) {
        boat.setPos(place);
        boat.xo = place.x;
        boat.yo = place.y;
        boat.zo = place.z;
    }
}
*///?}
