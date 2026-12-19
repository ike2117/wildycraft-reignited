package io.github.ike2117.wildycraft.registry;

import io.github.ike2117.wildycraft.entity.MonsterExamineSpellEntity;
import io.github.ike2117.wildycraft.entity.TabletSpellEntity;
import io.github.ike2117.wildycraft.WildycraftMod;
import io.github.ike2117.wildycraft.entity.BaitedFishHookEntity;
import io.github.ike2117.wildycraft.entity.ChinchompaProjectileEntity;
import io.github.ike2117.wildycraft.entity.MagicArrowEntity;
import io.github.ike2117.wildycraft.entity.RuneArrowEntity;
import io.github.ike2117.wildycraft.entity.SpellBlastEntity;
import io.github.ike2117.wildycraft.entity.SpellElement;
import io.github.ike2117.wildycraft.platform.PlatformServices;
import io.github.ike2117.wildycraft.entity.mob.*;
import io.github.ike2117.wildycraft.platform.SpawnPlacementKind;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Entity types ported from 1.7.10 Wildycraft. */
public final class ModEntities {
    public static final Supplier<EntityType<SpellBlastEntity>> MAGIC_BLAST = blast("magic_blast", () -> SpellElement.FIRE);
    public static final Supplier<EntityType<SpellBlastEntity>> ICE_BLAST = blast("ice_blast", () -> SpellElement.ICE);
    public static final Supplier<EntityType<SpellBlastEntity>> AIR_BLAST = blast("air_blast", () -> SpellElement.AIR);
    public static final Supplier<EntityType<SpellBlastEntity>> EARTH_BLAST = blast("earth_blast", () -> SpellElement.EARTH);
    public static final Supplier<EntityType<SpellBlastEntity>> WEAKEN_BLAST = blast("weaken_blast", () -> SpellElement.WEAKEN);
    public static final Supplier<EntityType<SpellBlastEntity>> DEATH_BLAST = blast("death_blast", () -> SpellElement.DEATH);
    public static final Supplier<EntityType<SpellBlastEntity>> POLYPORE_BLAST = blast("polypore_blast", () -> SpellElement.POLYPORE);
    public static final Supplier<EntityType<SpellBlastEntity>> BLOOD_BLAST = blast("blood_blast", () -> SpellElement.BLOOD);

    // Stage 5: ranged combat and fishing. Like the spell blasts, these are not saved: a saved modded entity type has
    // no data fixer, which vanilla reports as an error.
    public static final Supplier<EntityType<RuneArrowEntity>> RUNE_ARROW =
            projectile("rune_arrow", RuneArrowEntity::new, 0.5F, 20);
    public static final Supplier<EntityType<MagicArrowEntity>> MAGIC_ARROW =
            projectile("magic_arrow", MagicArrowEntity::new, 0.5F, 20);
    public static final Supplier<EntityType<ChinchompaProjectileEntity>> CHINCHOMPA_PROJECTILE =
            projectile("chinchompa_projectile", ChinchompaProjectileEntity::new, 0.5F, 20);
    // Matches the vanilla bobber: tracked within 4 chunks, updated every 5 ticks.
    public static final Supplier<EntityType<BaitedFishHookEntity>> BAITED_FISH_HOOK =
            projectile("baited_fish_hook", BaitedFishHookEntity::new, 0.25F, 5);

    private ModEntities() {
    }

    public static final Supplier<EntityType<ImpEntity>> IMP = mob("imp", ImpEntity::new,
            MobCategory.MONSTER, 0.5F, 0.5F, false, ImpEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<ImpHunterEntity>> IMP_HUNTER = mob("imp_hunter", ImpHunterEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, ImpHunterEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<TopHatCreeperEntity>> TOP_HAT_CREEPER = mob("top_hat_creeper", TopHatCreeperEntity::new,
            MobCategory.MONSTER, 0.6F, 1.7F, false, TopHatCreeperEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<WhiteKnightEntity>> WHITE_KNIGHT = mob("white_knight", WhiteKnightEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, WhiteKnightEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<GreenDragonEntity>> GREEN_DRAGON = mob("green_dragon", GreenDragonEntity::new,
            MobCategory.MONSTER, 1.5F, 2F, true, GreenDragonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<TurtleEntity>> TURTLE = mob("turtle", TurtleEntity::new,
            MobCategory.CREATURE, 0.9F, 0.9F, false, TurtleEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<UnicornEntity>> UNICORN = mob("unicorn", UnicornEntity::new,
            MobCategory.CREATURE, 0.9F, 1.3F, false, UnicornEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<ChinchompaEntity>> CHINCHOMPA = mob("chinchompa", ChinchompaEntity::new,
            MobCategory.CREATURE, 0.3F, 0.2F, false, ChinchompaEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<ScorpionEntity>> SCORPION = mob("scorpion", ScorpionEntity::new,
            MobCategory.MONSTER, 1.4F, 0.9F, false, ScorpionEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<CamelEntity>> UGTHANKI_CAMEL = mob("ugthanki_camel", CamelEntity::new,
            MobCategory.CREATURE, 0.9F, 1.3F, false, CamelEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<MummyEntity>> RS_MUMMY = mob("rs_mummy", MummyEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, MummyEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<ScarabSwarmEntity>> SCARAB_SWARM = mob("scarab_swarm", ScarabSwarmEntity::new,
            MobCategory.MONSTER, 0.8F, 1F, false, ScarabSwarmEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DesertWolfEntity>> DESERT_WOLF = mob("desert_wolf", DesertWolfEntity::new,
            MobCategory.MONSTER, 1F, 1.6F, false, DesertWolfEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DesertLizardEntity>> DESERT_LIZARD = mob("desert_lizard", DesertLizardEntity::new,
            MobCategory.MONSTER, 1F, 0.8F, true, DesertLizardEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<GhoulEntity>> RS_GHOUL = mob("rs_ghoul", GhoulEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, GhoulEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<WerewolfEntity>> WEREWOLF = mob("werewolf", WerewolfEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, WerewolfEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<LesserDemonEntity>> LESSER_DEMON = mob("lesser_demon", LesserDemonEntity::new,
            MobCategory.MONSTER, 1F, 4F, false, LesserDemonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<GreaterDemonEntity>> GREATER_DEMON = mob("greater_demon", GreaterDemonEntity::new,
            MobCategory.MONSTER, 1F, 4F, false, GreaterDemonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<BlackDemonEntity>> BLACK_DEMON = mob("black_demon", BlackDemonEntity::new,
            MobCategory.MONSTER, 1F, 4F, false, BlackDemonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<HellhoundEntity>> HELLHOUND = mob("hellhound", HellhoundEntity::new,
            MobCategory.MONSTER, 1F, 1.2F, true, HellhoundEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<RSGhastEntity>> RS_GHAST = mob("rs_ghast", RSGhastEntity::new,
            MobCategory.MONSTER, 4F, 4F, true, RSGhastEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<BlackKnightEntity>> BLACK_KNIGHT = mob("black_knight", BlackKnightEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, BlackKnightEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DarkArcherEntity>> DARK_ARCHER = mob("dark_archer", DarkArcherEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, DarkArcherEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<PlayerKillerEntity>> PLAYER_KILLER = mob("player_killer", PlayerKillerEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, PlayerKillerEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DarkMageEntity>> DARK_MAGE = mob("dark_mage", DarkMageEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, DarkMageEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<MaxedPlayerEntity>> MAXED_PLAYER = mob("maxed_player", MaxedPlayerEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, MaxedPlayerEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<RogueArcherEntity>> ROGUE_ARCHER = mob("rogue_archer", RogueArcherEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, RogueArcherEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<AbyssalDemonEntity>> ABYSSAL_DEMON = mob("abyssal_demon", AbyssalDemonEntity::new,
            MobCategory.MONSTER, 0.6F, 2.9F, false, AbyssalDemonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<TormentedDemonEntity>> TORMENTED_DEMON = mob("tormented_demon", TormentedDemonEntity::new,
            MobCategory.MONSTER, 1.5F, 5F, true, TormentedDemonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DagannothMotherEntity>> DAGANNOTH_MOTHER = mob("dagannoth_mother", DagannothMotherEntity::new,
            MobCategory.MONSTER, 2.6F, 3.3F, true, DagannothMotherEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<GeneralGraardorEntity>> GENERAL_GRAARDOR = mob("general_graardor", GeneralGraardorEntity::new,
            MobCategory.MONSTER, 2.6F, 3.3F, true, GeneralGraardorEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<KrilTsutsarothEntity>> KRIL_TSUTSAROTH = mob("kril_tsutsaroth", KrilTsutsarothEntity::new,
            MobCategory.MONSTER, 2.6F, 6.2F, true, KrilTsutsarothEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DelrithEntity>> DELRITH = mob("delrith", DelrithEntity::new,
            MobCategory.MONSTER, 1.0F, 4.0F, false, DelrithEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<InadequacyEntity>> THE_INADEQUACY = mob("the_inadequacy", InadequacyEntity::new,
            MobCategory.MONSTER, 3.5F, 8.3F, true, InadequacyEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<ADoubtEntity>> A_DOUBT = mob("a_doubt", ADoubtEntity::new,
            MobCategory.MONSTER, 1.5F, 2.8F, true, ADoubtEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<EverlastingEntity>> THE_EVERLASTING = mob("the_everlasting", EverlastingEntity::new,
            MobCategory.MONSTER, 2.0F, 3.0F, false, EverlastingEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<UntouchableEntity>> THE_UNTOUCHABLE = mob("the_untouchable", UntouchableEntity::new,
            MobCategory.MONSTER, 2.0F, 3.0F, false, UntouchableEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<IllusiveEntity>> THE_ILLUSIVE = mob("the_illusive", IllusiveEntity::new,
            MobCategory.MONSTER, 1.0F, 0.6F, true, IllusiveEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<SpiritWolfEntity>> SPIRIT_WOLF = mob("spirit_wolf", SpiritWolfEntity::new,
            MobCategory.CREATURE, 0.6F, 0.8F, false, SpiritWolfEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<DreadFowlEntity>> DREADFOWL = mob("dreadfowl", DreadFowlEntity::new,
            MobCategory.CREATURE, 0.6F, 0.8F, false, DreadFowlEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<SpiritBeaverEntity>> SPIRIT_BEAVER = mob("spirit_beaver", SpiritBeaverEntity::new,
            MobCategory.CREATURE, 0.6F, 1.4F, false, SpiritBeaverEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<PyrelordEntity>> PYRELORD = mob("pyrelord", PyrelordEntity::new,
            MobCategory.CREATURE, 0.6F, 2.0F, true, PyrelordEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<WarTortoiseEntity>> WAR_TORTOISE = mob("war_tortoise", WarTortoiseEntity::new,
            MobCategory.CREATURE, 2.0F, 2.0F, false, WarTortoiseEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<PackYakEntity>> PACK_YAK = mob("pack_yak", PackYakEntity::new,
            MobCategory.CREATURE, 0.6F, 1.4F, false, PackYakEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<InadequacyBlastEntity>> INADEQUACY_BLAST = projectile("inadequacy_blast", InadequacyBlastEntity::new, 0.5F, 1);
    public static final Supplier<EntityType<DagannothEntity>> DAGANNOTH = mob("dagannoth", DagannothEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, DagannothEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<RockCrabEntity>> ROCK_CRAB = mob("rock_crab", RockCrabEntity::new,
            MobCategory.MONSTER, 1.4F, 0.9F, false, RockCrabEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<BlueDragonEntity>> BLUE_DRAGON = mob("blue_dragon", BlueDragonEntity::new,
            MobCategory.MONSTER, 1.5F, 2F, true, BlueDragonEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<YakEntity>> YAK = mob("yak", YakEntity::new,
            MobCategory.CREATURE, 0.9F, 1.3F, false, YakEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<FremennikVillagerEntity>> FREMENNIK_VILLAGER = mob("fremennik_villager", FremennikVillagerEntity::new,
            MobCategory.CREATURE, 0.6F, 1.8F, false, FremennikVillagerEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<CrawlingHandEntity>> CRAWLING_HAND = mob("crawling_hand", CrawlingHandEntity::new,
            MobCategory.MONSTER, 0.8F, 1.3F, false, CrawlingHandEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<BansheeEntity>> BANSHEE = mob("banshee", BansheeEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, BansheeEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<InfernalMageEntity>> INFERNAL_MAGE = mob("infernal_mage", InfernalMageEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, InfernalMageEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<BloodveldEntity>> BLOODVELD = mob("bloodveld", BloodveldEntity::new,
            MobCategory.MONSTER, 1.2F, 1.2F, false, BloodveldEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<AberrantSpectreEntity>> ABERRANT_SPECTRE = mob("aberrant_spectre", AberrantSpectreEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, AberrantSpectreEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<GargoyleEntity>> GARGOYLE = mob("gargoyle", GargoyleEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, GargoyleEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<NechryaelEntity>> NECHRYAEL = mob("nechryael", NechryaelEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, NechryaelEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DeathSpawnEntity>> DEATH_SPAWN = mob("death_spawn", DeathSpawnEntity::new,
            MobCategory.MONSTER, 0.4F, 0.9F, false, DeathSpawnEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<DarkWizardEntity>> DARK_WIZARD = mob("dark_wizard", DarkWizardEntity::new,
            MobCategory.MONSTER, 0.6F, 1.8F, false, DarkWizardEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<SuqahEntity>> SUQAH = mob("suqah", SuqahEntity::new,
            MobCategory.MONSTER, 1.5F, 3F, true, SuqahEntity::attributes, WildyMonster::checkWildyMonsterSpawnRules);
    public static final Supplier<EntityType<LunarVillagerEntity>> LUNAR_VILLAGER = mob("lunar_villager", LunarVillagerEntity::new,
            MobCategory.CREATURE, 0.6F, 1.8F, false, LunarVillagerEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<CyrisusEntity>> CYRISUS = mob("cyrisus", CyrisusEntity::new,
            MobCategory.CREATURE, 0.6F, 1.8F, false, CyrisusEntity::attributes, WildyAnimal::checkWildyAnimalSpawnRules);
    public static final Supplier<EntityType<TabletSpellEntity>> TABLET_SPELL = projectile("tablet_spell", TabletSpellEntity::new, 0.25F, 1);
    public static final Supplier<EntityType<MonsterExamineSpellEntity>> MONSTER_EXAMINE_SPELL = projectile("monster_examine_spell", MonsterExamineSpellEntity::new, 0.25F, 1);
    public static final Supplier<EntityType<RSFireballEntity>> RS_FIREBALL = projectile("rs_fireball", RSFireballEntity::new, 1F, 1);
    public static final Supplier<EntityType<TDSplashEntity>> TD_SPLASH = projectile("td_splash", TDSplashEntity::new, 0.5F, 1);
    public static final Supplier<EntityType<DragonfireEntity>> DRAGONFIRE = projectile("dragonfire", DragonfireEntity::new, 0.5F, 1);

    private static <T extends Mob> Supplier<EntityType<T>> mob(String path, EntityType.EntityFactory<T> factory,
            MobCategory category, float width, float height, boolean fireImmune,
            Supplier<AttributeSupplier.Builder> attributes, SpawnPlacements.SpawnPredicate<T> placement) {
        PlatformServices platform = PlatformServices.INSTANCE;
        Supplier<EntityType<T>> type = platform.registerEntityType(path, () -> {
            EntityType.Builder<T> builder = EntityType.Builder.of(factory, category).sized(width, height);
            if (fireImmune) builder.fireImmune();
            //? if >=1.21.2 {
            return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path)));
            //?} else {
            /*return builder.build(WildycraftMod.id(path).toString());
            *///?}
        });
        platform.registerEntityAttributes(type, attributes);
        platform.registerSpawnPlacement(type, path.equals("rs_ghast") ? SpawnPlacementKind.NO_RESTRICTIONS : SpawnPlacementKind.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, placement);
        return type;
    }

    /** Loads this class, which registers its entity types. */
    public static void register() {
    }

    public static List<Supplier<EntityType<SpellBlastEntity>>> spellBlasts() {
        return List.of(MAGIC_BLAST, ICE_BLAST, AIR_BLAST, EARTH_BLAST, WEAKEN_BLAST, DEATH_BLAST, POLYPORE_BLAST, BLOOD_BLAST);
    }

    private static <T extends Entity> Supplier<EntityType<T>> projectile(String path, EntityType.EntityFactory<T> factory,
                                                                         float size, int updateInterval) {
        return PlatformServices.INSTANCE.registerEntityType(path, () -> {
            EntityType.Builder<T> builder = EntityType.Builder.of(factory, MobCategory.MISC)
                    .sized(size, size)
                    .clientTrackingRange(4)
                    .updateInterval(updateInterval)
                    .noSave();
            //? if >=1.21.2 {
            return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path)));
            //?} else {
            /*return builder.build(WildycraftMod.id(path).toString());
            *///?}
        });
    }

    private static Supplier<EntityType<SpellBlastEntity>> blast(String path, Supplier<SpellElement> element) {
        return PlatformServices.INSTANCE.registerEntityType(path, () -> {
            EntityType.Builder<SpellBlastEntity> builder = EntityType.Builder
                    .<SpellBlastEntity>of((type, level) -> new SpellBlastEntity(type, level, element.get()), MobCategory.MISC)
                    .sized(0.5F, 0.5F)
                    .clientTrackingRange(4)
                    .updateInterval(20)
                    .noSave();
            //? if >=1.21.2 {
            return builder.build(ResourceKey.create(Registries.ENTITY_TYPE, WildycraftMod.id(path)));
            //?} else {
            /*return builder.build(WildycraftMod.id(path).toString());
            *///?}
        });
    }
}
