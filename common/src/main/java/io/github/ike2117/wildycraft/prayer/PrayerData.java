package io.github.ike2117.wildycraft.prayer;

import net.minecraft.world.damagesource.DamageSource;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * One player's Prayer state, stored in a per-player attachment that survives death. The server owns it; the client
 * keeps a copy on its own player that only the sync packet writes. Fields after {@code presetMasks} are runtime state
 * and are never saved.
 */
public final class PrayerData {
    public static final int PRESETS = 5;
    public static final int MAX_NAME_LENGTH = 20;

    /** A saved preset: its name and its 16-bit prayer mask. */
    public record Preset(String name, int mask) {
        public static final Codec<Preset> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(Preset::name),
                Codec.INT.fieldOf("mask").forGetter(Preset::mask)
        ).apply(i, Preset::new));
    }

    public static final MapCodec<PrayerData> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("xp", 0.0).forGetter(PrayerData::xp),
            Codec.INT.optionalFieldOf("points", 1).forGetter(PrayerData::points),
            Codec.DOUBLE.optionalFieldOf("drain", 0.0).forGetter(PrayerData::drainAccumulator),
            Codec.INT.optionalFieldOf("selected", 0).forGetter(PrayerData::selectedPreset),
            Preset.CODEC.listOf().optionalFieldOf("presets", List.of()).forGetter(PrayerData::presets)
    ).apply(i, PrayerData::fromSaved));
    public static final Codec<PrayerData> CODEC = MAP_CODEC.codec();

    private int level = PrayerRules.MIN_LEVEL;
    private double xp;
    private int points = 1;
    private double drainAccumulator;
    private boolean active;
    private int selectedPreset;
    private final String[] presetNames = new String[PRESETS];
    private final int[] presetMasks = new int[PRESETS];

    // Runtime state, never saved.
    private boolean bookEquipped;
    private int rapidHealTicks;
    private int buryCooldownTicks;
    private int overhead;
    private boolean synced;
    private int critScopes;
    private int critBlocks;
    private DamageSource retributionSource;
    private double mirroredArmorCrit;
    private final MainHandDamage mainHandDamage = new MainHandDamage();
    private final CritModifier prayerCrit = new CritModifier(PrayerCombat.APOTHIC_CRIT_MODIFIER);
    private final CritModifier armorCrit = new CritModifier(PrayerCombat.ARMOR_CRIT_MODIFIER);

    public PrayerData() {
        for (int i = 0; i < PRESETS; i++) {
            presetNames[i] = defaultName(i);
        }
    }

    public static PrayerData createDefault() {
        return new PrayerData();
    }

    private static PrayerData fromSaved(double xp, int points, double drain, int selected, List<Preset> presets) {
        PrayerData data = new PrayerData();
        data.setXp(xp);
        data.points = Math.max(0, Math.min(data.level, points));
        data.drainAccumulator = drain >= 0.0 && drain < 1.0 ? drain : 0.0;
        data.selectedPreset = Math.floorMod(selected, PRESETS);
        for (int i = 0; i < Math.min(PRESETS, presets.size()); i++) {
            Preset preset = presets.get(i);
            data.presetNames[i] = sanitizeName(preset.name(), i);
            data.presetMasks[i] = preset.mask() & PrayerSlot.ALL_BITS;
        }
        return data;
    }

    public static String defaultName(int index) {
        return "Preset " + (index + 1);
    }

    /** Keeps printable characters only, at most {@link #MAX_NAME_LENGTH}; a blank name becomes the default. */
    public static String sanitizeName(String name, int index) {
        if (name == null) {
            return defaultName(index);
        }
        StringBuilder out = new StringBuilder(MAX_NAME_LENGTH);
        for (int i = 0; i < name.length() && out.length() < MAX_NAME_LENGTH; i++) {
            char c = name.charAt(i);
            if (c >= ' ' && c != 127 && c != '\u00a7' && !Character.isISOControl(c)) {
                out.append(c);
            }
        }
        String trimmed = out.toString().strip();
        return trimmed.isEmpty() ? defaultName(index) : trimmed;
    }

    /** Copies every saved and synced field (not runtime timers) from another instance. */
    public void copyFrom(PrayerData other) {
        level = other.level;
        xp = other.xp;
        points = other.points;
        drainAccumulator = other.drainAccumulator;
        active = other.active;
        selectedPreset = other.selectedPreset;
        bookEquipped = other.bookEquipped;
        System.arraycopy(other.presetNames, 0, presetNames, 0, PRESETS);
        System.arraycopy(other.presetMasks, 0, presetMasks, 0, PRESETS);
    }

    public List<Preset> presets() {
        List<Preset> list = new ArrayList<>(PRESETS);
        for (int i = 0; i < PRESETS; i++) {
            list.add(new Preset(presetNames[i], presetMasks[i]));
        }
        return list;
    }

    public int level() {
        return level;
    }

    public double xp() {
        return xp;
    }

    /** Sets XP (clamped to the curve) and the level that goes with it. */
    public void setXp(double value) {
        xp = Double.isFinite(value) ? Math.max(0.0, Math.min(PrayerXp.MAX_XP, value)) : 0.0;
        level = PrayerXp.levelForXp(xp);
        points = Math.min(points, level);
    }

    public int points() {
        return points;
    }

    public void setPoints(int value) {
        points = Math.max(0, Math.min(level, value));
    }

    public double drainAccumulator() {
        return drainAccumulator;
    }

    public void setDrainAccumulator(double value) {
        drainAccumulator = value >= 0.0 && value < 1.0 ? value : 0.0;
    }

    public boolean active() {
        return active;
    }

    public void setActive(boolean value) {
        active = value;
    }

    public int selectedPreset() {
        return selectedPreset;
    }

    public void setSelectedPreset(int index) {
        selectedPreset = Math.floorMod(index, PRESETS);
    }

    public String presetName(int index) {
        return presetNames[index];
    }

    public int presetMask(int index) {
        return presetMasks[index];
    }

    public void setPreset(int index, String name, int mask) {
        presetNames[index] = sanitizeName(name, index);
        presetMasks[index] = mask & PrayerSlot.ALL_BITS;
    }

    /** The selected preset's mask, sanitized for the current level. */
    public int activeMask() {
        return PrayerRules.sanitizeMask(presetMasks[selectedPreset], level);
    }

    /** The mask whose effects apply right now: the selected preset while active, otherwise nothing. */
    public int effectiveMask() {
        return active ? activeMask() : 0;
    }

    public boolean bookEquipped() {
        return bookEquipped;
    }

    public void setBookEquipped(boolean value) {
        bookEquipped = value;
    }

    /** Counts the Rapid Heal timer up and returns its new value. */
    public int tickRapidHeal() {
        return ++rapidHealTicks;
    }

    public void resetRapidHeal() {
        rapidHealTicks = 0;
    }

    public int buryCooldownTicks() {
        return buryCooldownTicks;
    }

    public void setBuryCooldownTicks(int ticks) {
        buryCooldownTicks = Math.max(0, ticks);
    }

    /** The overhead icon last sent to watching players (server) or received (client). */
    public int overhead() {
        return overhead;
    }

    public void setOverhead(int value) {
        overhead = value;
    }

    /** On the client: whether this holds what the server sent. Until then it is only a default, not the player's data. */
    public boolean synced() {
        return synced;
    }

    public void markSynced() {
        synced = true;
    }

    /**
     * Enters a damage event caused by this player (see PrayerCombat#beginCritScope). Damage can cause more damage, so
     * these are stacks with one bit per nested event, the innermost lowest: suspended means no prayer or
     * armor crit bonus, blocked means no crit at all.
     */
    public void pushCritScope(boolean suspended, boolean blocked) {
        critScopes = critScopes << 1 | (suspended ? 1 : 0);
        critBlocks = critBlocks << 1 | (blocked ? 1 : 0);
    }

    public void popCritScope() {
        critScopes >>>= 1;
        critBlocks >>>= 1;
    }

    /** Whether the damage being resolved right now must not get the prayer and armor crit bonus. */
    public boolean critSuspended() {
        return (critScopes & 1) != 0;
    }

    /** Whether the damage being resolved right now must not crit at all. */
    public boolean critBlocked() {
        return (critBlocks & 1) != 0;
    }

    /** The source Retribution is dealing damage with right now, or null. */
    public DamageSource retributionSource() {
        return retributionSource;
    }

    public void setRetributionSource(DamageSource source) {
        retributionSource = source;
    }

    /** The melee crit chance from armor that is on Apothic's crit chance right now. */
    public double mirroredArmorCrit() {
        return mirroredArmorCrit;
    }

    public void setMirroredArmorCrit(double value) {
        mirroredArmorCrit = value;
    }

    MainHandDamage mainHandDamage() {
        return mainHandDamage;
    }

    CritModifier prayerCrit() {
        return prayerCrit;
    }

    CritModifier armorCrit() {
        return armorCrit;
    }

    /** Drops scopes left behind by a damage event that never finished; returns whether there were any. */
    public boolean clearCritScopes() {
        boolean stale = critScopes != 0 || critBlocks != 0;
        critScopes = 0;
        critBlocks = 0;
        return stale;
    }
}
