package io.github.ike2117.wildycraft.equipment;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.compat.ServerCompat;
import java.util.Locale;
import java.util.Map;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /wildycraft scythe}: everyone may ask how many hits a mob takes and why; operators change it, which is saved to
 * the settings file. The commands that name a size return its number of hits.
 */
public final class ScytheCommands {
    private static final int MAX_LIST = 256;
    private static final String KEY = "command.wildycraft.scythe.";
    private static final String TYPE = "type";
    private static final String ENTITY = "entity";

    private ScytheCommands() {
    }

    public static void register() {
        CommandRegistrationEvent.EVENT.register((dispatcher, context, selection) -> dispatcher.register(
                Commands.literal(WildycraftMod.MOD_ID).then(Commands.literal("scythe")
                        .then(inspect(context))
                        .then(set(context))
                        .then(operator("clear").then(type(context).executes(ScytheCommands::clear)))
                        .then(operator("list").executes(ScytheCommands::list))
                        .then(operator("reload").executes(ScytheCommands::reload)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> inspect(CommandBuildContext context) {
        return Commands.literal("inspect")
                .then(Commands.literal("type").then(type(context).executes(ScytheCommands::inspectType)))
                .then(Commands.argument(ENTITY, EntityArgument.entity()).executes(ScytheCommands::inspectEntity));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> set(CommandBuildContext context) {
        RequiredArgumentBuilder<CommandSourceStack, Holder.Reference<EntityType<?>>> type = type(context);
        for (ScytheSize size : ScytheSize.values()) {
            type.then(Commands.literal(size.serializedName()).executes(command -> set(command, size)));
        }
        return operator("set").then(type);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> operator(String name) {
        return Commands.literal(name).requires(ServerCompat::isGamemaster);
    }

    private static RequiredArgumentBuilder<CommandSourceStack, Holder.Reference<EntityType<?>>> type(CommandBuildContext context) {
        return Commands.argument(TYPE, ResourceArgument.resource(context, Registries.ENTITY_TYPE));
    }

    // ---- Commands ----

    private static int inspectEntity(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity entity = EntityArgument.getEntity(context, ENTITY);
        LivingEntity body = ScytheCombat.body(entity);
        if (body == null) {
            context.getSource().sendFailure(text("not_living", entity.getDisplayName()));
            return 0;
        }
        return report(context.getSource(), body.getDisplayName(), ScytheSizing.inspect(body));
    }

    private static int inspectType(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        EntityType<?> type = livingType(context);
        if (type == null) {
            return 0;
        }
        ScytheTargetRules rules = ScytheTargetOverrides.of(source.getServer()).rules();
        int hits = report(source, type.getDescription(), ScytheSizing.inspectType(type, rules));
        source.sendSuccess(() -> text("inspect.type_note"), false);
        return hits;
    }

    private static int report(CommandSourceStack source, Component name, ScytheSizing.Classification found) {
        ScytheSizing.Shape shape = found.shape();
        String reason = found.reason().name().toLowerCase(Locale.ROOT);
        source.sendSuccess(() -> text("inspect.size", name, text("size." + found.size().serializedName()),
                found.size().hits(), text("reason." + reason)), false);
        source.sendSuccess(() -> text("inspect.hitbox", number(shape.width()), number(shape.height()),
                number(shape.width() * shape.width() * shape.height())), false);
        if (shape.parts() > 0) {
            source.sendSuccess(() -> text("inspect.parts", shape.parts(), number(shape.volume()),
                    number(shape.effectiveWidth())), false);
        }
        return found.size().hits();
    }

    private static int set(CommandContext<CommandSourceStack> context, ScytheSize size) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        EntityType<?> type = livingType(context);
        if (type == null) {
            return 0;
        }
        if (ScytheTargetOverrides.of(source.getServer()).set(type, size) != ScytheTargetOverrides.Change.SAVED) {
            source.sendFailure(text("not_saved"));
            return 0;
        }
        source.sendSuccess(() -> text("set", type.getDescription(), text("size." + size.serializedName()), size.hits()), true);
        return size.hits();
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        EntityType<?> type = ResourceArgument.getEntityType(context, TYPE).value();
        ScytheTargetOverrides overrides = ScytheTargetOverrides.of(source.getServer());
        ScytheTargetOverrides.Change change = overrides.clear(type);
        if (change != ScytheTargetOverrides.Change.SAVED) {
            source.sendFailure(change == ScytheTargetOverrides.Change.NOT_SET
                    ? text("clear.not_set", type.getDescription()) : text("not_saved"));
            return 0;
        }
        ScytheSize size = ScytheSizing.inspectType(type, overrides.rules()).size();
        source.sendSuccess(() -> text("clear", type.getDescription(), text("size." + size.serializedName()), size.hits()), true);
        return size.hits();
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ScytheTargetRules rules = ScytheTargetOverrides.of(source.getServer()).rules();
        ScytheTargetRules.Thresholds limits = rules.thresholds();
        source.sendSuccess(() -> text("list.limits", number(limits.mediumVolume()), number(limits.mediumMinWidth()),
                number(limits.largeVolume()), number(limits.largeMinWidth())), false);
        source.sendSuccess(() -> text(rules.bossesLarge() ? "list.bosses_on" : "list.bosses_off"), false);
        source.sendSuccess(() -> text("list.overrides", rules.listed().size()), false);
        int shown = 0;
        for (Map.Entry<String, ScytheSize> entry : rules.listed().entrySet()) {
            if (shown++ >= MAX_LIST) {
                source.sendSuccess(() -> text("list.more", rules.listed().size() - MAX_LIST), false);
                break;
            }
            source.sendSuccess(() -> text("list.entry", entry.getKey(), text("size." + entry.getValue().serializedName())), false);
        }
        return rules.listed().size();
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ScytheTargetOverrides overrides = ScytheTargetOverrides.of(source.getServer());
        if (!overrides.reload()) {
            source.sendFailure(text("reload.failed"));
            return 0;
        }
        source.sendSuccess(() -> text("reload", overrides.rules().listed().size()), true);
        return 1;
    }

    // ---- Helpers ----

    /** The type argument, or null after telling the player that it is nothing a scythe swing can multi-hit. */
    @Nullable
    private static EntityType<?> livingType(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        EntityType<?> type = ResourceArgument.getEntityType(context, TYPE).value();
        if (DefaultAttributes.hasSupplier(type)) {
            return type;
        }
        context.getSource().sendFailure(text("not_living", type.getDescription()));
        return null;
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable(KEY + key, arguments);
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
