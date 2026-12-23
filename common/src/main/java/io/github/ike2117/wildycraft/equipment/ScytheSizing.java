package io.github.ike2117.wildycraft.equipment;

import io.github.ike2117.wildycraft.compat.ServerCompat;
import io.github.ike2117.wildycraft.equipment.platform.EquipmentPlatform;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.jetbrains.annotations.Nullable;

/**
 * Decides how big a target counts for the scythe. The first of these that says something wins: the server's settings
 * file, Wildycraft's entity type tags, the loaders' shared boss tags, the volume of the standing hitbox.
 *
 * <p>The volume keeps flat mobs small, a minimum width does the same for thin ones, and measuring them standing means
 * that crouching, sitting or sleeping changes nothing, while babies, slimes and the scale attribute count as they are.
 */
public final class ScytheSizing {
    public static final int MAX_PARTS = 64;

    /** What decided a size. */
    public enum Reason {
        CONFIG_OVERRIDE, TAG_SINGLE, TAG_MEDIUM, TAG_LARGE, BOSS_TAG, GEOMETRY
    }

    /**
     * A standing hitbox. For a mob with several, {@code volume} and {@code effectiveWidth} are those of all of them
     * together if that is more than its own; {@code parts} is 0 for any other mob.
     */
    public record Shape(float width, float height, float volume, float effectiveWidth, int parts) {
        static Shape single(float width, float height) {
            return new Shape(width, height, width * width * height, width, 0);
        }
    }

    public record Classification(ScytheSize size, Reason reason, Shape shape) {
    }

    private ScytheSizing() {
    }

    public static ScytheSize classify(LivingEntity target) {
        ScytheTargetRules rules = ScytheTargetRules.of(target);
        EntityType<?> type = target.getType();
        Reason reason = fixedReason(type, rules);
        return reason == Reason.GEOMETRY ? classifyGeometry(measure(target), rules.thresholds()) : fixedSize(type, reason, rules);
    }

    /** The size of a target with everything that led to it. */
    public static Classification inspect(LivingEntity target) {
        return explain(target.getType(), measure(target), ScytheTargetRules.of(target));
    }

    /** The size of a normal adult of this type; a real one can differ. */
    static Classification inspectType(EntityType<?> type, ScytheTargetRules rules) {
        EntityDimensions box = type.getDimensions();
        return explain(type, Shape.single(ServerCompat.width(box), ServerCompat.height(box)), rules);
    }

    private static Classification explain(EntityType<?> type, Shape shape, ScytheTargetRules rules) {
        Reason reason = fixedReason(type, rules);
        ScytheSize size = reason == Reason.GEOMETRY ? classifyGeometry(shape, rules.thresholds()) : fixedSize(type, reason, rules);
        return new Classification(size, reason, shape);
    }

    /** What sets the size of every mob of this type, or {@link Reason#GEOMETRY} if nothing does. */
    private static Reason fixedReason(EntityType<?> type, ScytheTargetRules rules) {
        if (rules.sizeOf(type) != null) {
            return Reason.CONFIG_OVERRIDE;
        }
        if (ServerCompat.typeIs(type, EquipmentContent.SCYTHE_SINGLE_HIT_TARGETS)) {
            return Reason.TAG_SINGLE;
        }
        if (ServerCompat.typeIs(type, EquipmentContent.SCYTHE_MEDIUM_TARGETS)) {
            return Reason.TAG_MEDIUM;
        }
        if (ServerCompat.typeIs(type, EquipmentContent.SCYTHE_LARGE_TARGETS)) {
            return Reason.TAG_LARGE;
        }
        boolean boss = rules.bossesLarge() && (ServerCompat.typeIs(type, EquipmentContent.COMMON_BOSSES)
                || ServerCompat.typeIs(type, EquipmentContent.FORGE_BOSSES));
        return boss ? Reason.BOSS_TAG : Reason.GEOMETRY;
    }

    private static ScytheSize fixedSize(EntityType<?> type, Reason reason, ScytheTargetRules rules) {
        return switch (reason) {
            case CONFIG_OVERRIDE -> {
                ScytheSize size = rules.sizeOf(type);
                yield size == null ? ScytheSize.SMALL : size;
            }
            case TAG_SINGLE -> ScytheSize.SMALL;
            case TAG_MEDIUM -> ScytheSize.MEDIUM;
            case TAG_LARGE, BOSS_TAG -> ScytheSize.LARGE;
            case GEOMETRY -> throw new IllegalArgumentException("The hitbox decides the size of " + type);
        };
    }

    public static ScytheSize classifyGeometry(Shape shape, ScytheTargetRules.Thresholds limits) {
        if (shape.volume() >= limits.largeVolume() && shape.effectiveWidth() >= limits.largeMinWidth()) {
            return ScytheSize.LARGE;
        }
        return shape.volume() >= limits.mediumVolume() && shape.effectiveWidth() >= limits.mediumMinWidth()
                ? ScytheSize.MEDIUM : ScytheSize.SMALL;
    }

    private static Shape measure(LivingEntity target) {
        Shape body = standing(target);
        Entity[] parts = target instanceof EnderDragon dragon ? dragon.getSubEntities() : EquipmentPlatform.parts(target);
        return parts == null || parts.length == 0 ? body : withParts(body, parts);
    }

    /** A standing mob's current box also has what other mods did to it; any other pose has to be asked for. */
    private static Shape standing(LivingEntity target) {
        if (target.getPose() == Pose.STANDING) {
            return Shape.single(target.getBbWidth(), target.getBbHeight());
        }
        EntityDimensions box = target.getDimensions(Pose.STANDING);
        return Shape.single(ServerCompat.width(box), ServerCompat.height(box));
    }

    /**
     * Counts what the parts fill, not the box around them, which is mostly air for a coiled snake. A boss whose own
     * hitbox is a small dummy gets the size of its parts.
     */
    public static Shape withParts(Shape body, @Nullable Entity[] parts) {
        float volume = 0.0F;
        float footprint = 0.0F;
        int count = 0;
        for (int i = 0; i < parts.length && i < MAX_PARTS; i++) {
            Entity part = parts[i];
            if (part == null) {
                continue;
            }
            float area = part.getBbWidth() * part.getBbWidth();
            footprint += area;
            volume += area * part.getBbHeight();
            count++;
        }
        return new Shape(body.width(), body.height(), Math.max(body.volume(), volume),
                Math.max(body.width(), (float) Math.sqrt(footprint)), count);
    }
}
