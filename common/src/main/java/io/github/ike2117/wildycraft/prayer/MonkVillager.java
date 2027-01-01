package io.github.ike2117.wildycraft.prayer;

import com.google.common.collect.ImmutableSet;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import io.github.ike2117.wildycraft.WildycraftMod;
//? if >=26.1 {
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//?}
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
//? if >=26.1 {
import net.minecraft.network.chat.Component;
//?}
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
//? if >=26.1 {
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.TradeSet;
//?} else {
/*import net.minecraft.world.entity.npc.VillagerProfession;
*///?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Monk, a villager who works at a Prayer Altar: any wooden one, also of other mods' woods, or the Gilded one, but never the Dark one.
 * Before 26.1 its trades are in {@code MonkTrades}, and from 26.1 in {@code data/wildycraft/villager_trade/monk}.
 */
public final class MonkVillager {
    private static final String NAME = "monk";
    /** One Monk works at each altar, from right beside it, as at vanilla's job sites. */
    private static final int TICKETS = 1;
    private static final int RANGE = 1;

    /** The altars as job sites. The tag {@code #minecraft:acquirable_job_site} has it too, or no unemployed villager would look for one. */
    public static final ResourceKey<PoiType> JOB_SITE = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, WildycraftMod.id(NAME));

    private static final DeferredRegister<PoiType> JOB_SITES = DeferredRegister.create(WildycraftMod.MOD_ID, Registries.POINT_OF_INTEREST_TYPE);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(WildycraftMod.MOD_ID, Registries.VILLAGER_PROFESSION);

    private static final RegistrySupplier<VillagerProfession> MONK = PROFESSIONS.register(NAME, MonkVillager::create);

    private MonkVillager() {
    }

    public static void register() {
        // By now all blocks are there. On 1.20.1 that includes those of Every Compat. See NeoForgePrayer for later versions.
        JOB_SITES.register(NAME, () -> new PoiType(unclaimedAltars(), TICKETS, RANGE));
        JOB_SITES.register();
        PROFESSIONS.register();
    }

    public static VillagerProfession profession() {
        return MONK.get();
    }

    public static boolean isWorkplace(Block block) {
        return block instanceof PrayerAltarBlock altar && altar.tier() != PrayerAltarBlock.Tier.DARK;
    }

    /** All states of the altars that are no job site yet. The game does not start if a state is one of two kinds. */
    public static Set<BlockState> unclaimedAltars() {
        Set<BlockState> unclaimed = new HashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!isWorkplace(block)) {
                continue;
            }
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                Optional<Holder<PoiType>> claimed = PoiTypes.forState(state);
                if (claimed.isEmpty()) {
                    unclaimed.add(state);
                } else if (!claimed.get().is(JOB_SITE)) {
                    WildycraftMod.LOGGER.warn("No Monk can work at {}, which another mod has made a {}", state, claimed.get());
                }
            }
        }
        return unclaimed;
    }

    private static VillagerProfession create() {
        Predicate<Holder<PoiType>> altar = site -> site.is(JOB_SITE);
        //? if >=26.1 {
        return new VillagerProfession(Component.translatable("entity.minecraft.villager.wildycraft.monk"), altar, altar,
                ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC, tradeSets());
        //?} else {
        /*// The loader puts the mod's id into the key of its name: entity.minecraft.villager.wildycraft.monk.
        return new VillagerProfession(NAME, altar, altar, ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_CLERIC);
        *///?}
    }
    //? if >=26.1 {

    private static Int2ObjectMap<ResourceKey<TradeSet>> tradeSets() {
        Int2ObjectMap<ResourceKey<TradeSet>> sets = new Int2ObjectOpenHashMap<>();
        for (int level = 1; level <= 5; level++) {
            sets.put(level, ResourceKey.create(Registries.TRADE_SET, WildycraftMod.id(NAME + "/level_" + level)));
        }
        return sets;
    }
    //?}
}
